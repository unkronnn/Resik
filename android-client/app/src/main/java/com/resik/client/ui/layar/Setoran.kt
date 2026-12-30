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
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.resik.client.data.*
import kotlinx.coroutines.*
import com.resik.client.ui.*

/** Warga memeriksa hasil timbang satu kali, atau melihat jawabannya bila sudah. */
@Composable
fun KartuPeriksa(p: Penjemputan, staf: Boolean, modifier: Modifier, berhasil: () -> Unit) {
    if (p.konfirmasi != null) {
        Kartu(modifier) {
            Teks(if (p.konfirmasi == "KEBERATAN") "Keberatan atas timbangan" else "Timbangan sudah diperiksa", tebal = true)
            if (p.nilai != null) Bintang(p.nilai, Modifier.padding(top = 6.dp))
            if (!p.ulasan.isNullOrBlank()) Redup(p.ulasan, Modifier.padding(top = 6.dp), 15.sp)
            if (!p.tanggapan.isNullOrBlank()) { HorizontalDivider(Modifier.padding(vertical = 12.dp), color = P.garis); Teks("Tanggapan admin", tebal = true, ukuran = 14.sp); Redup(p.tanggapan, ukuran = 15.sp) }
            else if (p.konfirmasi == "KEBERATAN") Redup("Menunggu tanggapan admin.", Modifier.padding(top = 6.dp))
        }
        return
    }
    if (staf) return
    val aksi = rememberAksi()
    var sesuai by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var nilai by rememberSaveable { mutableIntStateOf(0) }
    var ulasan by rememberSaveable { mutableStateOf("") }
    Kartu(modifier) {
        Teks("Timbangannya sesuai?", tebal = true, ukuran = 18.sp)
        Redup("Bandingkan dengan yang Anda lihat saat petugas menimbang.")
        Row(Modifier.padding(top = 14.dp), Arrangement.spacedBy(10.dp)) {
            Tombol("Sesuai", Modifier.weight(1f), if (sesuai == true) Jenis.UTAMA else Jenis.KEDUA) { sesuai = true }
            Tombol("Tidak sesuai", Modifier.weight(1f), if (sesuai == false) Jenis.UTAMA else Jenis.KEDUA) { sesuai = false }
        }
        AnimatedVisibility(sesuai != null, enter = expandVertically(spring(0.85f, 380f)) + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(Modifier.padding(top = 16.dp), Arrangement.spacedBy(12.dp)) {
                if (sesuai == true) Column { Redup("Bagaimana pelayanan petugas?"); Bintang(nilai) { nilai = it } }
                Isian(if (sesuai == true) "Komentar (opsional)" else "Apa yang tidak sesuai?", ulasan, { ulasan = it }, baris = 2, maks = 500,
                    bantuan = if (sesuai == true) null else "Admin memeriksa dan membalas lewat pemberitahuan.")
                Tombol(if (sesuai == true) "Kirim" else "Kirim keberatan", Modifier.fillMaxWidth(), aktif = if (sesuai == true) nilai > 0 else ulasan.isNotBlank(), sibuk = aksi.sibuk) {
                    aksi.jalan(if (sesuai == true) "Terima kasih atas penilaiannya." else "Keberatan terkirim ke admin.") {
                        Api.teks("POST", "/penjemputan/${p.id}/konfirmasi", mapOf("sesuai" to sesuai, "nilai" to nilai.takeIf { sesuai == true }, "ulasan" to ulasan.trim()))
                        berhasil()
                    }
                }
            }
        }
    }
}

@Composable
private fun Bintang(nilai: Int, modifier: Modifier = Modifier, pilih: ((Int) -> Unit)? = null) {
    Row(modifier) { for (i in 1..5) {
        val isi = i <= nilai
        val skala by animateFloatAsState(if (isi) 1f else 0.86f, spring(0.45f, 500f), label = "bintang")
        val gambar: @Composable () -> Unit = { Icon(if (isi) Icons.Rounded.Star else Icons.Rounded.StarBorder, if (pilih != null) "$i dari 5" else null, Modifier.size(if (pilih != null) 34.dp else 22.dp).graphicsLayer { scaleX = skala; scaleY = skala }, if (isi) P.teks else P.samar) }
        if (pilih != null) IconButton({ pilih(i) }, Modifier.size(48.dp)) { gambar() } else gambar()
    } }
}

@Composable
fun RutinLayar() {
    val nav = LocalNav.current
    val aksi = rememberAksi()
    val m = rememberMuat("rutin") { Api.ambil<List<JadwalRutin>>("/jadwal-rutin") }
    val sampah = rememberMuat("sampah") { Api.ambil<List<Sampah>>("/sampah") }
    var hapus by remember { mutableStateOf<JadwalRutin?>(null) }
    Layar("Jemput rutin", bawah = if (m.data.isNullOrEmpty()) null else ({ Tombol("Tambah jadwal", Modifier.fillMaxWidth()) { nav.buka("jemput") } })) {
        dari(m) { d ->
            if (d.isEmpty()) item { Kosong(Icons.Rounded.EventRepeat, "Belum ada jadwal", "Minta penjemputan, lalu pilih Tiap minggu di bagian Ulangi. Berikutnya dibuat otomatis.", "Minta penjemputan") { nav.buka("jemput") } }
            itemsIndexed(d, key = { _, r -> r.id }) { i, r -> Kartu(Modifier.masuk(i)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Teks(Format.HARI[(r.hari - 1).coerceIn(0, 6)], tebal = true, ukuran = 20.sp); Redup("${Format.selang(r.selangMinggu)}, ${Format.jam(r.waktuJemput)}") }
                    Switch(r.aktif, { ya -> aksi.jalan(if (ya) "Jadwal menyala lagi." else "Jadwal dijeda.") { Api.teks("PUT", "/jadwal-rutin/${r.id}/status", mapOf("aktif" to ya)); m.segarkan() } }, enabled = !aksi.sibuk,
                        colors = SwitchDefaults.colors(checkedTrackColor = Lime, checkedThumbColor = Tinta, checkedBorderColor = Lime, uncheckedTrackColor = P.kartu2, uncheckedThumbColor = P.samar, uncheckedBorderColor = P.garis))
                }
                HorizontalDivider(Modifier.padding(vertical = 12.dp), color = P.garis)
                Data("Isi", r.details.orEmpty().joinToString("\n") { x -> "${sampah.data?.firstOrNull { it.id == x.sampahId }?.nama ?: "Sampah"}, ${Format.kg(x.estimasiBerat)}" })
                Data("Alamat", r.alamat)
                Data("Berikutnya", if (r.aktif) Format.tanggal(r.berikutnya) else "Dijeda")
                Tombol("Hapus jadwal", Modifier.fillMaxWidth().padding(top = 6.dp), Jenis.BAHAYA, sibuk = false) { hapus = r }
            } }
            if (d.isNotEmpty()) item { Redup("Permintaan dibuat dua hari sebelum harinya. Anda tetap bisa membatalkannya satu per satu.") }
        }
    }
    hapus?.let { r -> Tanya("Hapus jemput rutin?", "Penjemputan yang sudah dibuat tetap berjalan.", "Hapus", true, { hapus = null }) { aksi.jalan("Jadwal dihapus.") { Api.teks("DELETE", "/jadwal-rutin/${r.id}"); m.segarkan() } } }
}

@Composable
fun LaporanLayar() {
    val c = LocalContext.current
    val aksi = rememberAksi()
    val m = rememberMuat("jemput") { Api.ambil<List<Penjemputan>>("/penjemputan/my") }
    var periode by rememberSaveable { mutableStateOf("BULAN") }
    val hariIni = remember { Format.hariIni() }
    val data = remember(m.data, periode) { RiwayatPdf.saring(m.data.orEmpty(), periode, hariIni) }
    val nama = when (periode) { "BULAN" -> "bulan ini"; "TAHUN" -> "tahun ${hariIni.take(4)}"; else -> "sejak awal" }
    val simpan = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) aksi.jalan("PDF tersimpan.") { withContext(Dispatchers.IO) {
            (c.contentResolver.openOutputStream(uri, "wt") ?: throw ApiGalat(0, "Berkas tidak bisa ditulis.")).use { RiwayatPdf.tulis(it, Sesi.akun?.nama.orEmpty(), nama, data) }
        } }
    }
    Layar("Laporan setoran", bawah = { Tombol("Simpan PDF", Modifier.fillMaxWidth(), aktif = data.isNotEmpty(), sibuk = aksi.sibuk, ikon = Icons.Rounded.PictureAsPdf) { simpan.launch("resik-setoran-${if (periode == "SEMUA") "semua" else hariIni.take(if (periode == "BULAN") 7 else 4)}.pdf") } }) {
        item { BarisPilihan(listOf("BULAN" to "Bulan ini", "TAHUN" to "Tahun ini", "SEMUA" to "Sejak awal"), periode) { periode = it } }
        dari(m) {
            item { Kartu(Modifier.masuk(0)) {
                Redup("Biaya setoran $nama", ukuran = 15.sp)
                Angka(data.sumOf { it.biaya }, 36.sp, P.teks) { Format.rp(it) }
                Redup("${data.size} setoran, ${Format.kg(data.sumOf { it.berat })}", ukuran = 15.sp)
            } }
            if (data.isEmpty()) item { Redup("Belum ada setoran selesai pada periode ini.", ukuran = 15.sp) }
            itemsIndexed(data, key = { _, p -> p.id }) { i, p -> Kartu(Modifier.masuk(i + 1), jarak = 16.dp) {
                Row { Teks(Format.pendek(p.tanggalJemput), Modifier.weight(1f), true); Teks(Format.rp(p.biaya), tebal = true) }
                Redup(p.detailList.orEmpty().mapNotNull { it.sampah?.nama }.distinct().joinToString(", ") + ", " + Format.kg(p.berat))
            } }
        }
    }
}

/** Tawaran menyalakan notifikasi HP; tidak tampil bila sudah diizinkan. */
@Composable
fun KartuIzinKabar(modifier: Modifier = Modifier) {
    val c = LocalContext.current
    var izin by remember { mutableStateOf(com.resik.client.KabarHp.diizinkan(c)) }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) { izin = com.resik.client.KabarHp.diizinkan(c); onPauseOrDispose { } }
    val pengaturan = {
        runCatching { c.startActivity(android.content.Intent("android.settings.APP_NOTIFICATION_SETTINGS").putExtra("android.provider.extra.APP_PACKAGE", c.packageName).putExtra("app_package", c.packageName).putExtra("app_uid", c.applicationInfo.uid)) }
        Unit
    }
    val minta = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) izin = true else pengaturan() }
    if (izin) return
    Kartu(modifier) {
        Teks("Kabari lewat notifikasi HP", tebal = true)
        Redup("Saat petugas berangkat, sehari sebelum penjemputan, dan saat isi saldo diterima.")
        Tombol("Nyalakan", Modifier.fillMaxWidth().padding(top = 12.dp), Jenis.KEDUA) { if (android.os.Build.VERSION.SDK_INT >= 33) minta.launch(android.Manifest.permission.POST_NOTIFICATIONS) else pengaturan() }
    }
}
