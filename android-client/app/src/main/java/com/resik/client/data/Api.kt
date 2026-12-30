package com.resik.client.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.reflect.TypeToken
import com.resik.client.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/** Pesan galat yang sudah layak dibaca pengguna. */
class ApiGalat(val kode: Int, pesan: String) : IOException(pesan)

object Api {
    var dasar: String = BuildConfig.API_URL.trimEnd('/')
    val terenkripsi get() = dasar.startsWith("https://")
    private val json = "application/json; charset=utf-8".toMediaType()
    val gson = Gson()

    val klien: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS)
        .addInterceptor { rantai ->
            val r = rantai.request()
            val t = Sesi.token
            // Token hanya boleh pergi ke server Resik.
            if (t != null && r.url.toString().startsWith("$dasar/")) rantai.proceed(r.newBuilder().header("Authorization", "Bearer $t").build())
            else rantai.proceed(r)
        }.build()

    suspend fun teks(metode: String, path: String, badan: Any? = null): String {
        val b: RequestBody? = when {
            badan is RequestBody -> badan
            badan != null -> gson.toJson(badan).toRequestBody(json)
            metode == "GET" || metode == "DELETE" -> null
            else -> "{}".toRequestBody(json)
        }
        return withContext(Dispatchers.IO) {
            val tokenAwal = Sesi.token
            try {
                klien.newCall(Request.Builder().url("$dasar$path").method(metode, b).build()).execute().use { r ->
                    val isi = r.body?.string().orEmpty()
                    if (r.isSuccessful) return@withContext isi
                    val o = runCatching { gson.fromJson(isi, JsonObject::class.java) }.getOrNull()
                    val kode = o?.get("kode")?.takeIf { it.isJsonPrimitive }?.asString
                    val pesan = o?.get("error")?.takeIf { it.isJsonPrimitive }?.asString
                    if (r.code == 401 && tokenAwal != null && tokenAwal == Sesi.token) withContext(Dispatchers.Main) { Sesi.keluar("Sesi Anda berakhir. Silakan masuk lagi.") }
                    if (r.code == 403 && kode == "WAJIB_GANTI_PASSWORD") withContext(Dispatchers.Main) { Sesi.wajibGanti = true }
                    throw ApiGalat(r.code, pesan ?: when (r.code) {
                        401 -> "Email atau password salah, atau sesi sudah berakhir."
                        403 -> "Akun Anda tidak punya akses ke bagian ini."
                        404 -> "Data tidak ditemukan."
                        413 -> "Foto terlalu besar."
                        429 -> "Terlalu banyak percobaan. Tunggu sebentar."
                        else -> "Server sedang bermasalah (${r.code}). Coba lagi nanti."
                    })
                }
            } catch (e: ApiGalat) {
                throw e
            } catch (e: IOException) {
                throw ApiGalat(0, "Tidak bisa terhubung ke server. Periksa koneksi internet Anda.")
            }
        }
    }

    suspend inline fun <reified T> ambil(path: String): T = urai(teks("GET", path))
    suspend inline fun <reified T> kirim(metode: String, path: String, badan: Any? = null): T = urai(teks(metode, path, badan))
    inline fun <reified T> urai(s: String): T = gson.fromJson(s, object : TypeToken<T>() {}.type)

    fun enkode(s: String): String = URLEncoder.encode(s, "UTF-8")
    fun alamatBerkas(id: String) = "$dasar/berkas/$id"

    /** Mengecilkan foto sebelum diunggah; penyandian ulang juga membuang lokasi GPS dari berkasnya. */
    suspend fun unggah(c: Context, uri: Uri): String {
        val jpeg = withContext(Dispatchers.IO) {
            val ukuran = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, ukuran) }
            if (ukuran.outWidth <= 0) throw ApiGalat(0, "Berkas ini bukan foto yang bisa dibaca.")
            var bagi = 1
            while (maxOf(ukuran.outWidth, ukuran.outHeight) / (bagi * 2) >= 1280) bagi *= 2
            val gambar = c.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = bagi })
            } ?: throw ApiGalat(0, "Foto tidak bisa dibuka.")
            val putar = c.contentResolver.openInputStream(uri)?.use { rotasi(it) } ?: 0f
            val tegak = if (putar == 0f) gambar else Bitmap.createBitmap(gambar, 0, 0, gambar.width, gambar.height, android.graphics.Matrix().apply { postRotate(putar) }, true)
            ByteArrayOutputStream().also { tegak.compress(Bitmap.CompressFormat.JPEG, 85, it) }.toByteArray()
        }
        val badan = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("file", "foto.jpg", jpeg.toRequestBody("image/jpeg".toMediaType())).build()
        return kirim<IdBerkas>("POST", "/berkas", badan).id ?: throw ApiGalat(0, "Foto gagal diunggah.")
    }

    private fun rotasi(s: java.io.InputStream): Float = when (runCatching {
        android.media.ExifInterface(s).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1)
    }.getOrDefault(1)) { 6 -> 90f; 3 -> 180f; 8 -> 270f; else -> 0f }
}

/** Kabar pesan baru dari server; menyambung ulang sendiri dengan jeda yang makin panjang. */
class SoketChat(private val lingkup: CoroutineScope, private val status: (Boolean) -> Unit, private val baru: () -> Unit) {
    private var ws: WebSocket? = null
    private var tutup = false
    private var gagal = 0
    private var ulang: Job? = null

    fun sambung() {
        if (tutup || Sesi.token == null) return
        val alamat = Api.dasar.removeSuffix("/api") + "/ws/chat"
        ws = Api.klien.newWebSocket(
            Request.Builder().url(alamat).header("Authorization", "Bearer ${Sesi.token}").build(),
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    gagal = 0
                    lingkup.launch(Dispatchers.Main) { status(true); baru() }
                }
                override fun onMessage(webSocket: WebSocket, text: String) {
                    if ("NEW_MESSAGE" in text) lingkup.launch(Dispatchers.Main) { baru() }
                }
                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) { webSocket.close(1000, null); putus() }
                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) = putus()
            },
        )
    }

    private fun putus() {
        if (tutup) return
        lingkup.launch(Dispatchers.Main) { status(false) }
        ulang?.cancel()
        ulang = lingkup.launch { delay(minOf(30_000L, 1500L shl minOf(gagal++, 5))); sambung() }
    }

    fun berhenti() { tutup = true; ulang?.cancel(); ws?.close(1000, null) }
}
