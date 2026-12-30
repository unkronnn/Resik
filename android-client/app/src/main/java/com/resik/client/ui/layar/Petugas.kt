package com.resik.client.ui.layar

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.activity.compose.rememberLauncherForActivityResult
import com.journeyapps.barcodescanner.*
import com.resik.client.data.*
import com.resik.client.ui.*
@Composable
fun TugasLayar() {
    val nav = LocalNav.current
    val aksi = rememberAksi()
    var saring by rememberSaveable { mutableStateOf("SAYA") }
    val m = rememberMuat("tugas") { Api.ambil<List<Penjemputan>>("/penjemputan") }
    val kas = if (Sesi.akun?.role == "PETUGAS") rememberMuat("kas") { Api.ambil<KasPetugas>("/dompet/kas/saya") } else null
    val pindai = rememberLauncherForActivityResult(ScanContract()) { h -> h.contents?.let { k -> aksi.jalan { nav.buka("detail/${Api.ambil<Penjemputan>("/penjemputan/qr/${Api.enkode(k.trim())}").id}") } } }
    Layar("Tugas", kembali = false, aksi = { TombolBulat(Icons.Rounded.Notifications, "Pemberitahuan") { nav.buka("notifikasi") } }) {
        item { Bidang {
            val saya = m.data?.count { !it.selesai && it.petugas?.id == Sesi.akun?.id }
            Text("Tugas Anda yang belum selesai", color = Color.White, fontSize = 15.sp)
            Angka(saya?.toDouble(), 48.sp, Color.White) { Format.angka(it) }
            Spacer(Modifier.height(12.dp))
            Tombol("Pindai QR warga", Modifier.fillMaxWidth(), Jenis.LIME, sibuk = aksi.sibuk, ikon = Icons.Rounded.QrCodeScanner) { pindai.launch(ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE).setPrompt("Arahkan ke kode QR di ponsel warga").setBeepEnabled(false).setOrientationLocked(false)) }
        } }
        kas?.data?.takeIf { it.total > 0 }?.let { k -> item(key = "kas") { Kartu(Modifier.masuk(1)) {
            Redup("Uang tunai warga yang Anda pegang", ukuran = 14.5.sp); Angka(k.total, 26.sp, P.teks) { Format.rp(it) }
            Redup("${k.isi.orEmpty().size} pembayaran. Setor ke admin, lalu admin menandainya lunas.")
        } } }
        item { BarisPilihan(listOf("SAYA" to "Tugas saya", "MENUNGGU" to "Belum diambil", "SEMUA" to "Semua berjalan", "SELESAI" to "Selesai"), saring) { saring = it } }
        dari(m) { semua ->
            val d = semua.filter { when (saring) { "SAYA" -> !it.selesai && it.petugas?.id == Sesi.akun?.id; "MENUNGGU" -> it.status == "MENUNGGU"; "SELESAI" -> it.status == "SELESAI"; else -> !it.selesai } }
                .let { d -> if (saring == "SELESAI") d.take(50) else d.sortedBy { it.tanggalJemput + it.waktuJemput } }
            if (d.isEmpty()) item { Kosong(Icons.Rounded.TaskAlt, "Tidak ada tugas", if (saring == "SAYA") "Lihat daftar yang belum diambil untuk mulai menjemput." else "Belum ada penjemputan di daftar ini.") }
            itemsIndexed(d, key = { _, p -> p.id }) { i, p -> KartuJemput(p, Modifier.masuk(i), true) { nav.buka("detail/${p.id}") } }
        }
    }
}

@Composable
fun TimbangLayar(id: Long) {
    val nav = LocalNav.current
    val c = LocalContext.current
    val aksi = rememberAksi()
    val m = rememberMuat("detail$id") { Api.ambil<List<Penjemputan>>("/penjemputan").firstOrNull { it.id == id } ?: throw ApiGalat(404, "Penjemputan ini tidak ditemukan.") }
    val sampah = rememberMuat("sampah") { Api.ambil<List<Sampah>>("/sampah") }
    // Kunci "d12" untuk rincian yang sudah ada, "s3" untuk jenis yang ditambahkan di lokasi.
    val berat = rememberSaveable(saver = mapSaver({ it.toMap() }, { x -> mutableStateMapOf<String, String>().apply { x.forEach { (k, v) -> put(k, v as String) } } })) { mutableStateMapOf<String, String>() }
    var foto by rememberSaveable { mutableStateOf<android.net.Uri?>(null) }
    var tanya by remember { mutableStateOf(false) }
    var tambah by remember { mutableStateOf(false) }
    val pilih = rememberPilihFoto { foto = it }
    val rinci = m.data?.detailList.orEmpty()
    val harga = { k: String -> if (k[0] == 'd') rinci.firstOrNull { "d${it.id}" == k }?.sampah?.hargaPerKg ?: 0.0 else sampah.data.orEmpty().firstOrNull { "s${it.id}" == k }?.hargaPerKg ?: 0.0 }
    val angka = berat.mapValues { Format.desimal(it.value) ?: 0.0 }.filterValues { it > 0 }
    val salah = berat.values.any { it.isNotBlank() && (Format.desimal(it) == null || Format.desimal(it)!! < 0) }
    val total = angka.entries.sumOf { it.value * harga(it.key) }
    Layar("Timbang", bawah = {
        Row(Modifier.padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) { Redup("Biaya dari saldo warga", Modifier.weight(1f), 14.sp); Angka(total, 24.sp, P.teks) { Format.rp(it) } }
        Tombol("Simpan timbangan", Modifier.fillMaxWidth(), aktif = angka.isNotEmpty() && !salah, sibuk = aksi.sibuk) { tanya = true }
    }) {
        dari(m) { p ->
            item { Teks(p.user?.nama.orEmpty(), tebal = true, ukuran = 19.sp); Redup("Isi berat sebenarnya. Kosongkan jenis yang ternyata tidak ada.") }
            itemsIndexed(rinci, key = { _, r -> "d${r.id}" }) { i, r -> BarisTimbang(r.sampah, "sekitar ${Format.kg(r.estimasiBerat ?: 0.0)}", berat["d${r.id}"].orEmpty(), Modifier.masuk(i)) { berat["d${r.id}"] = it } }
            val tambahan = sampah.data.orEmpty().filter { "s${it.id}" in berat }
            items(tambahan, key = { "s${it.id}" }) { s -> BarisTimbang(s, "ditambahkan di lokasi", berat["s${s.id}"].orEmpty(), Modifier.masuk()) { berat["s${s.id}"] = it } }
            item { Tombol("Tambah jenis sampah", Modifier.fillMaxWidth(), Jenis.KEDUA, ikon = Icons.Rounded.Add) { tambah = true } }
            item {
                foto?.let { coil.compose.AsyncImage(it, "Bukti timbang", Modifier.fillMaxWidth().height(180.dp).clip(Sudut), contentScale = androidx.compose.ui.layout.ContentScale.Crop); Spacer(Modifier.height(10.dp)) }
                Tombol(if (foto == null) "Foto bukti timbang" else "Ganti foto", Modifier.fillMaxWidth(), Jenis.KEDUA, ikon = Icons.Rounded.AddAPhoto) { pilih() }
            }
        }
    }
    if (tambah) AlertDialog({ tambah = false }, containerColor = P.kartu, title = { Text("Tambah jenis sampah") }, confirmButton = { TextButton({ tambah = false }) { Text("Tutup") } }, text = {
        LazyColumn { items(sampah.data.orEmpty().filter { "s${it.id}" !in berat }) { s -> Row(Modifier.fillMaxWidth().clip(Sudut).clickable { berat["s${s.id}"] = ""; tambah = false }.padding(8.dp, 13.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(12.dp).clip(Sudut).background(warnaKategori(s.kategori))); Teks(s.nama.orEmpty(), Modifier.padding(start = 12.dp)) } } }
    })
    if (tanya) Tanya("Simpan timbangan?", "${Format.kg(angka.values.sum())} dengan biaya ${Format.rp(total)} dipotong dari saldo ${m.data?.user?.nama}. Hanya admin yang bisa membatalkannya.", "Simpan", tutup = { tanya = false }) {
        aksi.jalan("Timbangan tersimpan.") {
            val f = foto?.let { Api.unggah(c, it) }
            Api.teks("POST", "/penjemputan/timbang", mapOf("penjemputanId" to id, "fotoBuktiId" to f, "details" to angka.map { (k, v) -> mapOf((if (k[0] == 'd') "detailId" else "sampahId") to k.drop(1).toLong(), "beratAktual" to v) }))
            nav.kembali()
        }
    }
}

@Composable
private fun BarisTimbang(s: Sampah?, ket: String, nilai: String, modifier: Modifier, ubah: (String) -> Unit) {
    Kartu(modifier, jarak = 14.dp) { Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).clip(Sudut).background(warnaKategori(s?.kategori)))
        Column(Modifier.padding(horizontal = 12.dp).weight(1f)) { Teks(s?.nama.orEmpty(), tebal = true); Redup("${Format.rp(s?.hargaPerKg ?: 0.0)}/kg, $ket", ukuran = 12.5.sp) }
        Isian("kg", nilai, ubah, Modifier.width(104.dp), KeyboardType.Decimal, maks = 7)
    } }
}

/** Warga membayar tunai saat dijemput: saldonya langsung bertambah dan uangnya tercatat dipegang petugas. */
@Composable
fun KartuTunai(p: Penjemputan, modifier: Modifier) {
    val aksi = rememberAksi()
    var jumlah by rememberSaveable { mutableStateOf("") }
    // Kunci tetap sama selama belum berhasil, jadi kirim ulang karena sinyal putus tidak menambah saldo dua kali.
    var kunci by rememberSaveable { mutableStateOf(java.util.UUID.randomUUID().toString()) }
    var tanya by remember { mutableStateOf(false) }
    val n = jumlah.toLongOrNull() ?: 0
    val salah = n > 0 && n !in 1_000L..2_000_000L
    Kartu(modifier) {
        Teks("Terima uang tunai", tebal = true)
        Redup("Untuk isi saldo ${p.user?.nama}.")
        Row(Modifier.padding(top = 10.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            Isian("Jumlah (Rp)", jumlah, { s -> jumlah = s.filter(Char::isDigit).trimStart('0'); kunci = java.util.UUID.randomUUID().toString() }, Modifier.weight(1f), KeyboardType.Number, maks = 7, galat = if (salah) "Rp 1.000 sampai Rp 2.000.000" else null)
            Tombol("Terima", aktif = n > 0 && !salah, sibuk = aksi.sibuk) { tanya = true }
        }
    }
    if (tanya) Tanya("Sudah menerima ${Format.rp(n.toDouble())}?", "Saldo ${p.user?.nama} langsung bertambah. Anda bertanggung jawab menyetor uangnya ke admin.", "Ya, sudah diterima", tutup = { tanya = false }) {
        aksi.jalan("Saldo ${p.user?.nama} bertambah ${Format.rp(n.toDouble())}.") {
            Api.teks("POST", "/dompet/tunai", mapOf("penjemputanId" to p.id, "jumlah" to n, "kunci" to kunci))
            jumlah = ""; kunci = java.util.UUID.randomUUID().toString()
        }
    }
}
