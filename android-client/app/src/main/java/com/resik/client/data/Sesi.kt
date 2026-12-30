package com.resik.client.data

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Akun yang sedang masuk. Token disimpan terenkripsi dengan kunci yang tidak bisa keluar dari perangkat. */
object Sesi {
    private const val KUNCI = "resik_sesi"
    private lateinit var prefs: SharedPreferences

    var akun by mutableStateOf<Akun?>(null)
        private set
    var wajibGanti by mutableStateOf(false)

    /** Alasan sesi berakhir, ditampilkan sekali di layar masuk. */
    var pesan by mutableStateOf<String?>(null)
    var tema by mutableStateOf("SISTEM")
        private set

    @Volatile
    var token: String? = null
        private set

    fun mulai(c: Context) {
        if (::prefs.isInitialized) return
        prefs = c.applicationContext.getSharedPreferences("resik", Context.MODE_PRIVATE)
        tema = prefs.getString("tema", "SISTEM") ?: "SISTEM"
        // Versi lama menyimpan token tanpa enkripsi.
        c.deleteSharedPreferences("resik_session"); c.deleteSharedPreferences("resik_local"); c.deleteSharedPreferences("resik_prefs")
        val t = prefs.getString("token", null)?.let { runCatching { buka(it) }.getOrNull() } ?: return
        token = t
        wajibGanti = prefs.getBoolean("ganti", false)
        akun = Akun(prefs.getLong("id", 0), prefs.getString("nama", "") ?: "", prefs.getString("email", "") ?: "", prefs.getString("role", "") ?: "")
    }

    fun masuk(j: JawabanMasuk) {
        val t = j.token ?: return
        token = t
        val a = Akun(j.userId, j.nama.orEmpty(), j.email.orEmpty(), j.role.orEmpty())
        val e = prefs.edit().putLong("id", a.id).putString("nama", a.nama).putString("email", a.email)
            .putString("role", a.role).putBoolean("ganti", j.wajibGantiPassword)
        // Bila Keystore perangkat rusak, sesi tetap jalan tetapi tidak disimpan.
        runCatching { kunci(t) }.onSuccess { e.putString("token", it) }.onFailure { e.remove("token") }
        e.apply()
        pesan = null
        wajibGanti = j.wajibGantiPassword
        akun = a
    }

    fun gantiNama(nama: String) {
        prefs.edit().putString("nama", nama).apply()
        akun = akun?.copy(nama = nama)
    }

    fun gantiTema(t: String) {
        tema = t
        prefs.edit().putString("tema", t).apply()
    }

    fun keluar(alasan: String? = null) {
        if (akun == null) return
        token = null
        Simpanan.kosongkan()
        prefs.edit().clear().putString("tema", tema).apply()
        pesan = alasan
        wajibGanti = false
        akun = null
    }

    private fun kunciPerangkat(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(KUNCI, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(
                KeyGenParameterSpec.Builder(KUNCI, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build()
            )
        }.generateKey()
    }

    private fun kunci(teks: String): String {
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, kunciPerangkat()) }
        return Base64.encodeToString(c.iv + c.doFinal(teks.toByteArray()), Base64.NO_WRAP)
    }

    private fun buka(sandi: String): String {
        val b = Base64.decode(sandi, Base64.NO_WRAP)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, kunciPerangkat(), GCMParameterSpec(128, b, 0, 12))
        return String(c.doFinal(b, 12, b.size - 12))
    }
}

/** Data terakhir tiap layar, supaya kembali ke layar tidak menampilkan kerangka lagi. Hanya di memori. */
object Simpanan {
    private val isi = java.util.concurrent.ConcurrentHashMap<String, Any>()

    @Suppress("UNCHECKED_CAST")
    fun <T> ambil(kunci: String): T? = isi[kunci] as T?
    fun taruh(kunci: String, nilai: Any) { isi[kunci] = nilai }
    fun kosongkan() = isi.clear()
}
