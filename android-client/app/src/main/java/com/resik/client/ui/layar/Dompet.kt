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
import com.resik.client.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.resik.client.ui.*
/** @param isi langsung membuka lembar isi saldo. */
@Composable
fun DompetLayar(isi: Boolean) {
    val aksi = rememberAksi()
    val saldo = rememberMuat("saldo") { Api.ambil<Saldo>("/dompet/saldo") }
    val m = rememberMuat("mutasi") { Api.ambil<List<Mutasi>>("/dompet/riwayat") }
    var buka by rememberSaveable { mutableStateOf(isi) }
    var batal by remember { mutableStateOf<Mutasi?>(null) }
    val kurang = (saldo.data?.saldo ?: 0.0) < 0
    Layar("Dompet") {
        item { Bidang {
            Text(if (kurang) "Saldo kurang" else "Saldo", color = Color.White, fontSize = 15.sp)
            Angka(saldo.data?.saldo?.let { kotlin.math.abs(it) }, 40.sp, Color.White) { Format.rp(it) }
            if (kurang) Text("Lunasi dulu sebelum meminta jemput lagi.", color = Color(0xFFC9C9CE), fontSize = 14.sp)
            Spacer(Modifier.height(14.dp))
            Tombol("Isi saldo", Modifier.fillMaxWidth(), Jenis.LIME, ikon = Icons.Rounded.Add) { buka = true }
        } }
        item { Judul("Riwayat") }
        dari(m) { d ->
            if (d.isEmpty()) item { Kosong(Icons.Rounded.AccountBalanceWallet, "Belum ada transaksi", "Isi saldo dan biaya setoran tercatat di sini.") }
            itemsIndexed(d, key = { _, x -> x.id }) { i, x ->
                val keluar = x.jenis == "DEBIT" || x.jenis == "REVERSAL"
                // Isi saldo yang belum diterima belum mengubah saldo, jadi angkanya diredupkan.
                val sah = x.jenis != "DEPOSIT" || x.statusPencairan == "DITERIMA"
                Kartu(Modifier.masuk(i), jarak = 15.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.padding(end = 12.dp).weight(1f)) { Teks(x.keterangan.orEmpty(), ukuran = 16.sp, baris = 2); Redup(Format.waktu(x.createdAt), ukuran = 12.5.sp) }
                        Column(horizontalAlignment = Alignment.End) {
                            Text((if (!sah) "" else if (keluar) "-" else "+") + Format.rp(x.jumlah), color = if (sah) P.teks else P.redup, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                            if (x.statusPencairan != null) { Spacer(Modifier.height(4.dp)); Lencana(x.statusPencairan) }
                        }
                    }
                    if (x.menungguDeposit) LanjutanDeposit(x, aksi, { batal = x }) { m.segarkan() }
                }
            }
        }
    }
    // Sepulang dari halaman bayar, hasilnya ditanyakan ke server beberapa kali karena kabar bank bisa telat beberapa detik.
    val online = m.data.orEmpty().filter { it.menungguDeposit && it.metode == "ONLINE" }.map { it.id }
    val lingkup = rememberCoroutineScope()
    androidx.lifecycle.compose.LifecycleResumeEffect(online) {
        val j = lingkup.launch {
            for (putaran in 0 until if (online.isEmpty()) 0 else 4) {
                val lunas = online.count { id ->
                    try { Api.kirim<Mutasi>("POST", "/dompet/deposit/$id/periksa").statusPencairan != "MENUNGGU" } catch (e: ApiGalat) { false }
                }
                if (lunas > 0) { m.segarkan(); saldo.segarkan(); break }
                delay(5000)
            }
        }
        onPauseOrDispose { j.cancel() }
    }
    if (buka) IsiSaldoLembar(-(saldo.data?.saldo ?: 0.0), { buka = false }, aksi) { m.segarkan() }
    batal?.let { x -> Tanya("Batalkan isi saldo?", "Jangan batalkan bila ${Format.rp(x.jumlah)} sudah Anda bayar.", "Ya, batalkan", true, { batal = null }) {
        aksi.jalan("Isi saldo dibatalkan.") { try { Api.teks("PUT", "/dompet/deposit/${x.id}/batal") } finally { m.segarkan(); saldo.segarkan() } }
    } }
}

/** Langkah berikutnya untuk isi saldo yang belum masuk, sesuai cara bayarnya. */
@Composable
private fun LanjutanDeposit(x: Mutasi, aksi: Aksi, batal: () -> Unit, selesai: () -> Unit) {
    val c = LocalContext.current
    val kabar = LocalKabar.current
    val bukti = rememberPilihFoto { uri -> aksi.jalan("Bukti terkirim. Admin akan memeriksanya.") { Api.teks("PUT", "/dompet/deposit/${x.id}/bukti", mapOf("berkasId" to Api.unggah(c, uri))); selesai() } }
    Column(Modifier.padding(top = 10.dp)) {
        Redup(when {
            x.metode == "ONLINE" -> "Belum dibayar. Tagihan berlaku 24 jam."
            x.metode == "TUNAI" -> "Serahkan uangnya ke petugas atau ke unit."
            x.buktiId != null -> "Bukti terkirim, menunggu admin memeriksa."
            else -> "Transfer tepat ${Format.rp(x.jumlah)} ke ${x.rekening}."
        })
        Row(Modifier.padding(top = 4.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            if (x.metode == "ONLINE" && x.urlBayar != null) Tombol("Lanjut bayar") { bukaLuar(c, kabar, x.urlBayar) }
            if (x.metode == "TRANSFER") Tombol(if (x.buktiId == null) "Kirim bukti" else "Ganti bukti", jenis = if (x.buktiId == null) Jenis.UTAMA else Jenis.KEDUA, sibuk = aksi.sibuk) { bukti() }
            Spacer(Modifier.weight(1f))
            TextButton(batal) { Text("Batalkan", color = P.bahaya) }
        }
    }
}

@Composable
private fun Salin(label: String, nilai: String, salin: String = nilai) {
    val papan = LocalClipboardManager.current
    val kabar = LocalKabar.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Redup(label); Teks(nilai, tebal = true, ukuran = 17.sp) }
        IconButton({ papan.setText(androidx.compose.ui.text.AnnotatedString(salin)); kabar.tampil("$label tersalin.") }) { Icon(Icons.Rounded.ContentCopy, "Salin ${label.lowercase()}", tint = P.teks) }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun IsiSaldoLembar(kurang: Double, tutup: () -> Unit, aksi: Aksi, selesai: () -> Unit) {
    val c = LocalContext.current
    val kabar = LocalKabar.current
    val rekening = rememberMuat("rekening") { Api.ambil<Rekening>("/dompet/rekening") }
    val atur = rememberMuat("pengaturan") { Api.ambil<Pengaturan>("/pengaturan/publik") }
    var jumlah by rememberSaveable { mutableStateOf("") }
    var pilihan by rememberSaveable { mutableStateOf("") }
    var galat by remember { mutableStateOf<String?>(null) }
    var transfer by remember { mutableStateOf<Mutasi?>(null) }
    val online = atur.data?.pembayaranOnline == true
    val cara = pilihan.ifEmpty { if (online) "ONLINE" else "TRANSFER" }
    val n = jumlah.toLongOrNull() ?: 0
    val tujuan = rekening.data?.rekening.orEmpty()
    val salah = n > 0 && n !in 10_000L..10_000_000L
    val bukti = rememberPilihFoto { uri -> aksi.jalan("Bukti terkirim. Admin akan memeriksanya.", { galat = it }) { Api.teks("PUT", "/dompet/deposit/${transfer?.id}/bukti", mapOf("berkasId" to Api.unggah(c, uri))); tutup(); selesai() } }
    ModalBottomSheet(tutup, sheetState = rememberModalBottomSheetState(true), containerColor = P.kanvas, windowInsets = WindowInsets(0, 0, 0, 0)) {
        Column(Modifier.verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding().padding(20.dp, 0.dp, 20.dp, 20.dp), Arrangement.spacedBy(14.dp)) {
            val x = transfer
            if (x != null) {
                Teks("Transfer tepat sejumlah ini", tebal = true, ukuran = 21.sp)
                Kartu(jarak = 16.dp) {
                    Salin("Jumlah", Format.rp(x.jumlah), x.jumlah.toLong().toString())
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = P.garis)
                    Salin("Rekening", x.rekening.orEmpty())
                }
                Redup("Tiga angka terakhir membantu admin mengenali transfer Anda. Semuanya tetap masuk ke saldo.", ukuran = 14.5.sp)
                galat?.let { Text(it, color = P.bahaya) }
                Tombol("Kirim bukti transfer", Modifier.fillMaxWidth(), sibuk = aksi.sibuk, ikon = Icons.Rounded.AddAPhoto) { galat = null; bukti() }
                Tombol("Nanti saja", Modifier.fillMaxWidth(), Jenis.KEDUA) { tutup() }
            } else {
                Teks("Isi saldo", tebal = true, ukuran = 21.sp)
                if (kurang > 0) Redup("Saldo Anda kurang ${Format.rp(kurang)}.", ukuran = 14.5.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(20_000L, 50_000L, 100_000L).forEach { v -> Pilihan(Format.rp(v.toDouble()), n == v) { jumlah = "$v" } }
                }
                Isian("Jumlah lain (Rp)", jumlah, { s -> jumlah = s.filter(Char::isDigit).trimStart('0') }, jenis = KeyboardType.Number, maks = 8,
                    galat = if (salah) "Mulai Rp 10.000 sampai Rp 10.000.000." else null, bantuan = if (n > 0) Format.rp(n.toDouble()) else null)
                Judul("Cara bayar")
                BarisPilihan(listOfNotNull(if (online) "ONLINE" to "Online" else null, "TRANSFER" to "Transfer", "TUNAI" to "Tunai"), cara) { pilihan = it }
                Redup(when {
                    cara == "ONLINE" -> "QRIS, e-wallet, atau virtual account lewat Midtrans. Saldo bertambah otomatis setelah dibayar."
                    cara == "TUNAI" -> "Serahkan uangnya ke petugas saat menjemput, atau langsung ke unit."
                    rekening.data != null && tujuan.isEmpty() -> "Rekening unit belum tersedia. Pilih cara lain dulu."
                    else -> "Jumlah persis dan nomor rekeningnya muncul setelah ini. Admin memeriksa uang yang masuk."
                }, ukuran = 14.5.sp)
                galat?.let { Text(it, color = P.bahaya) }
                Tombol(when (cara) { "ONLINE" -> "Bayar sekarang"; "TUNAI" -> "Ajukan isi saldo"; else -> "Lanjut" }, Modifier.fillMaxWidth(), aktif = n > 0 && !salah && (cara != "TRANSFER" || tujuan.isNotEmpty()), sibuk = aksi.sibuk) {
                    galat = null
                    aksi.jalan(if (cara == "TUNAI") "Serahkan uangnya ke petugas atau unit." else null, { galat = it }) {
                        val baru = Api.kirim<Mutasi>("POST", "/dompet/deposit", mapOf("jumlah" to n, "metode" to cara))
                        selesai()
                        if (cara == "TRANSFER") transfer = baru else tutup()
                        if (cara == "ONLINE") baru.urlBayar?.let { bukaLuar(c, kabar, it) }
                    }
                }
            }
        }
    }
}
@Composable
fun VoucherLayar() {
    val aksi = rememberAksi()
    val saldo = rememberMuat("saldo") { Api.ambil<Saldo>("/dompet/saldo") }
    val v = rememberMuat("voucher") { Api.ambil<List<Voucher>>("/voucher") }
    val saya = rememberMuat("vouchersaya") { Api.ambil<List<Penukaran>>("/voucher/penukaran/saya") }
    var tab by rememberSaveable { mutableStateOf("KATALOG") }
    var pilih by remember { mutableStateOf<Voucher?>(null) }
    var buka by rememberSaveable { mutableLongStateOf(0L) }
    val poin = saldo.data?.poinReward ?: 0
    Layar("Voucher") {
        item { Row(Modifier.masuk(0), verticalAlignment = Alignment.Bottom) { Angka(saldo.data?.poinReward?.toDouble(), 40.sp, P.teks) { Format.angka(it) }; Redup(" poin tersedia", Modifier.padding(bottom = 7.dp), 15.sp) } }
        item { BarisPilihan(listOf("KATALOG" to "Bisa ditukar", "SAYA" to "Milik saya"), tab) { tab = it } }
        if (tab == "KATALOG") dari(v) { d ->
            if (d.isEmpty()) item { Kosong(Icons.Rounded.CardGiftcard, "Belum ada hadiah", "Poin Anda tetap tersimpan sampai ada hadiah baru.") }
            itemsIndexed(d, key = { _, x -> x.id }) { i, x ->
                Kartu(Modifier.masuk(i + 1)) {
                    Teks(x.nama.orEmpty(), tebal = true, ukuran = 17.sp)
                    if (!x.deskripsi.isNullOrBlank()) Redup(x.deskripsi)
                    Kemajuan(poin / x.poin.coerceAtLeast(1).toFloat(), Modifier.padding(vertical = 14.dp), tinggi = 14.dp, tunda = 90 * i)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Teks("${x.poin} poin", tebal = true); Redup(if (x.stok <= 0) "Stok habis" else if (poin < x.poin) "Kurang ${x.poin - poin} poin lagi" else "Sisa ${x.stok}") }
                        Tombol("Tukar", aktif = x.stok > 0 && poin >= x.poin, sibuk = aksi.sibuk) { pilih = x }
                    }
                }
            }
        } else dari(saya) { d ->
            if (d.isEmpty()) item { Kosong(Icons.Rounded.CardGiftcard, "Belum punya voucher", "Tukarkan poin, lalu tunjukkan kodenya di unit bank sampah.") }
            itemsIndexed(d, key = { _, x -> "p${x.id}" }) { i, x ->
                Column(Modifier.masuk(i)) {
                    Kartu(klik = { buka = if (buka == x.id) 0 else x.id }) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Teks(x.voucher?.nama.orEmpty(), tebal = true); Redup("Ditukar ${Format.waktu(x.createdAt)}") }; Lencana(x.status) } }
                    AnimatedVisibility(buka == x.id && x.status == "AKTIF" && x.kode != null) { KartuQr(x.kode.orEmpty(), "Tunjukkan ke petugas unit", Modifier.padding(top = 8.dp)) }
                }
            }
        }
    }
    pilih?.let { x -> Tanya("Tukar ${x.poin} poin?", "Anda mendapat ${x.nama}. Poin yang sudah ditukar tidak bisa dikembalikan.", "Tukar", tutup = { pilih = null }) {
        aksi.jalan("Voucher jadi milik Anda.") { val p = Api.kirim<Penukaran>("POST", "/voucher/${x.id}/tukar"); saldo.segarkan(); v.segarkan(); saya.segarkan(); tab = "SAYA"; buka = p.id }
    } }
}
