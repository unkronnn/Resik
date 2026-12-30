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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.resik.client.data.*
import com.resik.client.ui.*
private class Layanan(val nama: String, val ikon: ImageVector, val rute: String)

private val LAYANAN = listOf(
    Layanan("Jemput", Icons.Rounded.LocalShipping, "jemput"), Layanan("Jemput rutin", Icons.Rounded.EventRepeat, "rutin"),
    Layanan("Biaya", Icons.Rounded.Scale, "tarif"), Layanan("Peta unit", Icons.Rounded.Map, "peta"),
    Layanan("Kuis", Icons.Rounded.Quiz, "kuis"), Layanan("Peringkat", Icons.Rounded.Leaderboard, "peringkat"),
    Layanan("Laporan", Icons.Rounded.PictureAsPdf, "laporan"), Layanan("Bantuan", Icons.AutoMirrored.Rounded.Chat, "chat"),
)

/** Urutannya: cari, dompet, layanan, penjemputan yang berjalan, lalu bacaan dan hadiah. */
@Composable
fun BerandaLayar() {
    val nav = LocalNav.current
    val saldo = rememberMuat("saldo") { Api.ambil<Saldo>("/dompet/saldo") }
    val jemput = rememberMuat("jemput") { Api.ambil<List<Penjemputan>>("/penjemputan/my") }
    val baru = rememberMuat("notifbaru") { Api.ambil<JumlahBaru>("/notifikasi/belum-dibaca") }
    val voucher = rememberMuat("voucher") { Api.ambil<List<Voucher>>("/voucher") }
    val artikel = rememberMuat("edukasi") { Api.ambil<List<Artikel>>("/edukasi") }
    val profil = rememberMuat("profil") { Api.ambil<Pengguna>("/profil") }
    Layar("Beranda", kembali = false, kepala = {
        Row(Modifier.weight(1f).height(48.dp).clip(Pil).background(P.kartu).clickable(role = androidx.compose.ui.semantics.Role.Button) { nav.buka("tarif") }.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Search, null, Modifier.size(21.dp), P.teks)
            Redup("Cari jenis sampah", Modifier.padding(start = 10.dp), 15.sp, 1)
        }
        val n = baru.data?.jumlah ?: 0
        Box { TombolBulat(Icons.Rounded.Notifications, "$n pemberitahuan baru") { nav.buka("notifikasi") }; if (n > 0) Box(Modifier.align(Alignment.TopEnd).padding(11.dp).size(10.dp).clip(CircleShape).background(P.kartu).padding(1.5.dp).clip(CircleShape).background(P.bahaya)) }
        Box(Modifier.clip(CircleShape).clickable(onClickLabel = "Buka profil") { nav.tab("profil") }) { Avatar(Sesi.akun?.nama, 48.dp, profil.data?.fotoId) }
    }) {
        item(key = "dompet") { KartuDompet(saldo.data, nav::buka) }
        item(key = "layanan") { Kartu(Modifier.masuk(1), jarak = 0.dp) { Column(Modifier.padding(6.dp, 14.dp), Arrangement.spacedBy(8.dp)) {
            LAYANAN.chunked(4).forEach { baris -> Row { baris.forEach { x -> IkonLayanan(x, x.rute == "jemput", Modifier.weight(1f)) { nav.buka(x.rute) } } } }
        } } }
        item(key = "aktif") { KartuRute(jemput.data, { nav.buka("detail/$it") }) { nav.buka("jemput") } }
        item(key = "judul") { Judul("Untuk Anda") }
        item(key = "geser") { LazyRow(Modifier.lebarPenuh(), contentPadding = PaddingValues(horizontal = TEPI), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            item { KartuKuis { nav.buka("kuis") } }
            item { KartuPoin(saldo.data, voucher.data) { nav.buka("voucher") } }
            items(artikel.data.orEmpty().take(4), key = { it.id }) { a -> KartuGeser({ nav.buka("artikel/${a.id}") }) {
                Row(verticalAlignment = Alignment.CenterVertically) { val w = warnaKategori(a.kategori); Canvas(Modifier.size(16.dp, 19.dp)) { tongKecil(w, 1f) }; Redup(Format.rapi(a.kategori), Modifier.padding(start = 8.dp)) }
                Spacer(Modifier.weight(1f))
                Teks(a.judul.orEmpty(), tebal = true, ukuran = 16.sp, baris = 3)
            } }
        } }
    }
}

/** Mengabaikan tepi layar supaya baris yang digeser menyentuh sisi ponsel. */
private fun Modifier.lebarPenuh() = layout { ukur, batas ->
    val tepi = TEPI.roundToPx()
    val p = ukur.measure(batas.copy(minWidth = 0, maxWidth = batas.maxWidth + 2 * tepi))
    layout(batas.maxWidth, p.height) { p.place(-tepi, 0) }
}

@Composable
private fun KartuDompet(s: Saldo?, buka: (String) -> Unit) {
    val kurang = (s?.saldo ?: 0.0) < 0
    Kartu(Modifier.masuk(0), P.hitam, 0.dp) {
        Row(Modifier.padding(start = 20.dp, end = 10.dp, top = 16.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).clickable(onClickLabel = "Buka dompet") { buka("dompet") }) {
                Text(if (kurang) "Saldo kurang" else "Saldo", color = Color(0xFFC9C9CE), fontSize = 14.sp)
                Angka(s?.saldo?.let { kotlin.math.abs(it) }, 23.sp, Color.White) { Format.rp(it) }
                Text(if (s == null) "" else "${Format.angka(s.poinReward.toDouble())} poin", color = Color(0xFFC9C9CE), fontSize = 14.sp)
            }
            AksiDompet(Icons.Rounded.Add, "Isi saldo", true) { buka("isisaldo") }
            AksiDompet(Icons.Rounded.History, "Riwayat") { buka("dompet") }
            AksiDompet(Icons.Rounded.CardGiftcard, "Tukar") { buka("voucher") }
        }
    }
}

@Composable
private fun AksiDompet(ikon: ImageVector, nama: String, utama: Boolean = false, klik: () -> Unit) {
    Column(Modifier.width(62.dp).clip(Sudut).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = klik).padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(if (utama) Lime else Color(0xFF39393D)), Alignment.Center) { Icon(ikon, null, Modifier.size(21.dp), if (utama) Tinta else Color.White) }
        Text(nama, Modifier.padding(top = 6.dp), color = Color.White, fontSize = 12.5.sp, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun IkonLayanan(x: Layanan, utama: Boolean, modifier: Modifier, klik: () -> Unit) {
    Column(modifier.clip(Sudut).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = klik).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(18.dp)).background(if (utama) Lime else P.kartu2), Alignment.Center) { Icon(x.ikon, null, Modifier.size(25.dp), if (utama) Tinta else P.teks) }
        Text(x.nama, Modifier.padding(top = 7.dp), color = P.teks, fontSize = 13.sp, maxLines = 1, softWrap = false)
    }
}

/** Truk di garis rute menuju selesai, atau ajakan menyetor. */
@Composable
private fun KartuRute(semua: List<Penjemputan>?, detail: (Long) -> Unit, minta: () -> Unit) {
    val p = semua.orEmpty().filter { !it.selesai }.minByOrNull { it.tanggalJemput + it.waktuJemput }
    if (semua == null) Kerangka(Modifier.fillMaxWidth().height(150.dp))
    else if (p == null) Kartu(Modifier.masuk(2)) { Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) { Teks("Belum ada penjemputan", tebal = true, ukuran = 16.sp); Redup("Pilih sampahnya, petugas yang datang.") }
        Tombol("Jemput", klik = minta)
    } } else Kartu(Modifier.masuk(2), klik = { detail(p.id) }) {
        Row {
            Column(Modifier.weight(1f)) { Redup("Penjemputan berikutnya", ukuran = 14.sp); Teks(Format.tanggal(p.tanggalJemput), tebal = true, ukuran = 17.sp) }
            Column(horizontalAlignment = Alignment.End) { Redup("Jam", ukuran = 14.sp); Teks(Format.jam(p.waktuJemput).replace(" sampai ", "-"), ukuran = 15.5.sp) }
        }
        Spacer(Modifier.height(16.dp))
        Perjalanan(p.status)
    }
}

@Composable
private fun KartuGeser(klik: () -> Unit, isi: @Composable ColumnScope.() -> Unit) = Kartu(Modifier.width(232.dp).height(148.dp), jarak = 16.dp, klik = klik, isi = isi)

@Composable
private fun KartuKuis(klik: () -> Unit) = Kartu(Modifier.width(262.dp).height(148.dp), jarak = 0.dp, klik = klik) {
    Row(Modifier.fillMaxSize().padding(start = 16.dp, end = 12.dp)) {
        Column(Modifier.width(92.dp).padding(vertical = 16.dp).fillMaxHeight(), Arrangement.SpaceBetween) { Teks("Kuis pilah", tebal = true, ukuran = 16.sp); Redup("Sampai 2 poin tiap hari") }
        Pemilahan(Modifier.weight(1f).fillMaxHeight().padding(bottom = 14.dp).clipToBounds())
    }
}

@Composable
private fun KartuPoin(s: Saldo?, voucher: List<Voucher>?, klik: () -> Unit) {
    val poin = s?.poinReward ?: 0
    val ada = voucher.orEmpty().filter { it.stok > 0 && it.poin > 0 }
    val target = ada.filter { it.poin > poin }.minByOrNull { it.poin }
    KartuGeser(klik) {
        Teks(if (ada.isEmpty()) "Tukar poin" else target?.nama ?: "Semua hadiah bisa ditukar", tebal = true, ukuran = 16.sp, baris = 2)
        Spacer(Modifier.weight(1f))
        if (s != null && ada.isNotEmpty()) {
            Kemajuan(if (target == null) 1f else poin / target.poin.toFloat(), tinggi = 20.dp)
            Redup(if (target == null) "$poin poin tersedia" else "$poin dari ${target.poin} poin", Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
fun TarifLayar() {
    val sampah = rememberMuat("sampah") { Api.ambil<List<Sampah>>("/sampah") }
    var cari by rememberSaveable { mutableStateOf("") }
    val fokus = LocalFocusManager.current
    Layar("Biaya setoran") {
        item(key = "cari") { TextField(cari, { cari = it.take(40) }, Modifier.fillMaxWidth(), placeholder = { Text("Cari jenis sampah", color = P.samar) }, leadingIcon = { Icon(Icons.Rounded.Search, null, tint = P.teks) },
            trailingIcon = if (cari.isEmpty()) null else ({ IconButton({ cari = ""; fokus.clearFocus() }) { Icon(Icons.Rounded.Close, "Hapus pencarian", tint = P.teks) } }), singleLine = true, shape = Pil,
            colors = TextFieldDefaults.colors(focusedContainerColor = P.kartu, unfocusedContainerColor = P.kartu, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent)) }
        dari(sampah) { d ->
            val cocok = d.filter { cari.isBlank() || it.nama.orEmpty().contains(cari.trim(), true) || Format.rapi(it.kategori).contains(cari.trim(), true) }
            item(key = "biaya") { if (cocok.isEmpty()) Kosong(Icons.Rounded.Search, "Tidak ketemu", "\"${cari.trim()}\" belum ada di daftar. Tanyakan ke admin lewat pesan.") else PapanBiaya(cocok) }
            item(key = "ket") { Redup("Biaya dihitung dari hasil timbang, lalu dipotong dari saldo.") }
        }
    }
}

/** Biaya per kategori, seperti papan di unit bank sampah. */
@Composable
private fun PapanBiaya(d: List<Sampah>) {
    Kartu(Modifier.masuk(1)) {
        Row(verticalAlignment = Alignment.Bottom) { Teks("Biaya hari ini", Modifier.weight(1f), true, 18.sp); Redup("Rp per kg") }
        KATEGORI.forEachIndexed { k, kat ->
            val isi = d.filter { it.kategori == kat }.sortedByDescending { it.hargaPerKg }
            if (isi.isNotEmpty()) {
                Row(Modifier.padding(top = 16.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) { Canvas(Modifier.size(16.dp, 19.dp)) { tongKecil(warnaKategori(kat), 1f) }; Redup(NAMA_KATEGORI[k], Modifier.padding(start = 9.dp), 14.sp) }
                isi.forEachIndexed { i, s ->
                    if (i > 0) HorizontalDivider(Modifier.padding(start = 25.dp), color = P.garis)
                    Row(Modifier.fillMaxWidth().padding(start = 25.dp, top = 10.dp, bottom = 10.dp)) { Teks(s.nama.orEmpty(), Modifier.weight(1f)); Teks(Format.angka(s.hargaPerKg), tebal = true, ukuran = 16.sp) }
                }
            }
        }
    }
}

/** Truk berjalan di garis rute sampai perhentian sesuai status. */
@Composable
fun Perjalanan(status: String?, diHitam: Boolean = false) {
    val langkah = listOf("MENUNGGU", "DIJADWALKAN", "DIPROSES", "SELESAI")
    val nama = listOf("Menunggu", "Terjadwal", "Diproses", "Selesai")
    val di = langkah.indexOf(status).coerceAtLeast(0)
    val maju = remember { Animatable(0f) }
    LaunchedEffect(di) { maju.animateTo(di / 3f, tween(300 + 500 * di, 200, FastOutSlowInEasing)) }
    val p = P
    val gelap = diHitam || p.gelap
    val teks = if (diHitam) Color.White else p.teks
    val redup = if (diHitam) Color(0xFFB9B9BF) else p.samar
    val ukur = androidx.compose.ui.text.rememberTextMeasurer()
    Column {
        Canvas(Modifier.fillMaxWidth().height(50.dp)) {
            val h = 34.dp.toPx()
            val y = size.height - 7.dp.toPx()
            val m = 6.dp.toPx()
            val ujung = m + (size.width - 2 * m) * maju.value
            drawLine(if (diHitam) Color(0xFF56565B) else p.garis, Offset(m, y), Offset(size.width - m, y), 2.dp.toPx())
            drawLine(if (gelap) Lime else p.teks, Offset(m, y), Offset(ujung, y), 2.dp.toPx())
            repeat(4) { i -> val x = m + (size.width - 2 * m) * i / 3f; drawCircle(if (x <= ujung + 1f) (if (gelap) Lime else p.teks) else if (diHitam) Color(0xFF8A8A90) else p.samar, 4.5.dp.toPx(), Offset(x, y)) }
            truk((ujung - h * 1.05f).coerceIn(0f, size.width - h * 2.1f), y - 6.dp.toPx(), h, Lime, if (gelap) Color.White else Color(0xFF8E8E94), maju.value * 2200f, ukur)
        }
        Row(Modifier.fillMaxWidth().padding(top = 5.dp), Arrangement.SpaceBetween) { nama.forEachIndexed { i, t -> Text(t, color = if (i == di) teks else redup, fontSize = 13.sp, fontWeight = if (i == di) FontWeight.Medium else FontWeight.Normal) } }
    }
}
@Composable
fun NotifikasiLayar() {
    val m = rememberMuat("notif") {
        val d = Api.ambil<List<Notifikasi>>("/notifikasi")
        // Penanda "baru" tetap terlihat di layar ini; server mencatatnya sudah dibaca.
        if (d.any { it.status != "DIBACA" }) runCatching { Api.teks("PUT", "/notifikasi/baca-semua") }
        d
    }
    Layar("Pemberitahuan") {
        item(key = "izin") { KartuIzinKabar() }
        dari(m) { d ->
            if (d.isEmpty()) item { Kosong(Icons.Rounded.Notifications, "Belum ada kabar", "Perkembangan penjemputan dan saldo Anda muncul di sini.") }
            itemsIndexed(d, key = { _, n -> n.id }) { i, n ->
                Kartu(Modifier.masuk(i), jarak = 16.dp) {
                    Row { Teks(n.judul.orEmpty(), Modifier.weight(1f), n.status != "DIBACA"); if (n.status != "DIBACA") Box(Modifier.padding(top = 7.dp).size(9.dp).clip(CircleShape).background(P.bahaya)) }
                    Redup(n.pesan.orEmpty(), ukuran = 14.sp)
                    Text(Format.waktu(n.createdAt), Modifier.padding(top = 5.dp), color = P.samar, fontSize = 12.5.sp)
                }
            }
        }
    }
}

@Composable
fun PeringkatLayar() {
    var periode by rememberSaveable { mutableStateOf("BULANAN") }
    val m = rememberMuat("peringkat$periode") { Api.ambil<List<Peringkat>>("/leaderboard?periode=$periode") }
    Layar("Peringkat") {
        item { BarisPilihan(listOf("MINGGUAN" to "7 hari", "BULANAN" to "30 hari", "TAHUNAN" to "Setahun", "SEMUA" to "Sejak awal"), periode) { periode = it } }
        dari(m) { semua ->
            val d = semua.filter { it.poin > 0 }
            if (d.isEmpty()) item { Kosong(Icons.Rounded.Leaderboard, "Belum ada setoran", "Setor sampah terpilah pertama Anda untuk memimpin periode ini.") }
            else {
                item(key = periode) { Podium(d.take(3)) }
                itemsIndexed(d.drop(3), key = { _, r -> "$periode${r.rank}" }) { i, r ->
                    val saya = r.userId == Sesi.akun?.id
                    Kartu(Modifier.masuk(i + 2), P.kartu, 14.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) { Teks("${r.rank}", Modifier.width(30.dp), true); Avatar(r.nama, 38.dp)
                            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                                Row { Teks(if (saya) "${r.nama} (Anda)" else r.nama.orEmpty(), Modifier.weight(1f), baris = 1); Teks("${Format.angka(r.poin.toDouble())} poin", tebal = true, ukuran = 14.sp) }
                                Kemajuan(r.poin / d.first().poin.toFloat(), Modifier.padding(top = 8.dp), tinggi = 8.dp, tunda = 120 * i)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Podium(d: List<Peringkat>) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(8.dp), Alignment.Bottom) {
        listOf(1, 0, 2).forEach { i ->
            val r = d.getOrNull(i)
            if (r == null) Spacer(Modifier.weight(1f)) else {
                val naik = remember { Animatable(0f) }
                LaunchedEffect(Unit) { kotlinx.coroutines.delay((2 - i) * 160L); naik.animateTo(1f, spring(0.62f, 130f)) }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Avatar(r.nama, if (i == 0) 58.dp else 46.dp)
                    Teks(if (r.userId == Sesi.akun?.id) "Anda" else r.nama.orEmpty().substringBefore(' '), Modifier.padding(top = 6.dp), true, 14.sp, 1)
                    Redup("${Format.angka(r.poin.toDouble())} poin", Modifier.padding(bottom = 6.dp), 12.5.sp)
                    Box(Modifier.fillMaxWidth().height((listOf(132, 98, 74)[i] * naik.value).coerceAtLeast(0f).dp).clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)).background(if (i == 0) Lime else P.hitam), Alignment.TopCenter) {
                        Text("${r.rank}", Modifier.padding(top = 4.dp), color = if (i == 0) Tinta else Color.White, fontSize = 32.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}
