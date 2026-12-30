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
@Composable
fun rememberPilihFoto(hasil: (Uri) -> Unit): () -> Unit {
    val l = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) hasil(it) }
    return { l.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
}

private val JAM = listOf("08:00-10:00", "10:00-12:00", "13:00-15:00", "15:00-17:00")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JemputLayar() {
    val nav = LocalNav.current
    val c = LocalContext.current
    val aksi = rememberAksi()
    val kabar = LocalKabar.current
    val sampah = rememberMuat("sampah") { Api.ambil<List<Sampah>>("/sampah") }
    val unit = rememberMuat("lokasi") { Api.ambil<List<Lokasi>>("/lokasi") }
    val profil = rememberMuat("profil") { Api.ambil<Pengguna>("/profil") }
    val saldo = rememberMuat("saldo") { Api.ambil<Saldo>("/dompet/saldo") }
    val hari = remember { Format.hariKeDepan(14) }
    var langkah by rememberSaveable { mutableIntStateOf(0) }
    // "id=berat;id=berat", dalam setengah kilogram, supaya bertahan saat layar diputar.
    var isi by rememberSaveable { mutableStateOf("") }
    val berat = remember(isi) { isi.split(';').filter { '=' in it }.associate { it.substringBefore('=').toLong() to it.substringAfter('=').toInt() } }
    var alamat by rememberSaveable { mutableStateOf<String?>(null) }
    var titik by rememberSaveable { mutableStateOf<Pair<Double, Double>?>(null) }
    var tanggal by rememberSaveable { mutableStateOf(hari[1].first) }
    var jam by rememberSaveable { mutableStateOf(JAM[0]) }
    var lokasi by rememberSaveable { mutableLongStateOf(0L) }
    var catatan by rememberSaveable { mutableStateOf("") }
    var ulang by rememberSaveable { mutableIntStateOf(0) }
    var foto by rememberSaveable { mutableStateOf<Uri?>(null) }
    var mencari by remember { mutableStateOf(false) }
    var peta by rememberSaveable { mutableStateOf(false) }
    val tempat = alamat ?: profil.data?.alamat.orEmpty()
    val total = sampah.data.orEmpty().sumOf { it.hargaPerKg * (berat[it.id] ?: 0) / 2.0 }
    val kg = berat.values.sum() / 2.0
    val pilih = rememberPilihFoto { foto = it }
    val cari: () -> Unit = {
        mencari = true
        cariLokasi(c) { hasil, teks ->
            mencari = false
            if (hasil == null) kabar.tampil("Lokasi belum ditemukan. Nyalakan GPS atau tulis alamatnya.") else { titik = hasil; if (teks != null) alamat = teks }
        }
    }
    val izin = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { if (it.values.any { x -> x }) cari() else kabar.tampil("Izin lokasi ditolak. Anda tetap bisa menulis alamat sendiri.") }
    androidx.activity.compose.BackHandler(langkah > 0) { langkah-- }
    if (peta) PilihTitik(titik ?: unit.data.orEmpty().firstNotNullOfOrNull { l -> l.latitude?.let { a -> l.longitude?.let { a to it } } }, titik != null, { peta = false }) { t ->
        titik = t
        peta = false
        // Alamat yang sudah ditulis warga lebih tepat daripada tebakan geocoder, jadi hanya yang kosong yang diisi.
        if (tempat.isBlank()) MainScope().launch { alamatDari(c, t.first, t.second)?.let { alamat = it } }
    }

    Layar(listOf("Apa yang disetor?", "Di mana dan kapan?", "Periksa lagi")[langkah], bawah = {
        if (kg > 0) Row(Modifier.padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) {
            Redup("Perkiraan biaya, ${Format.kg(kg)}", ukuran = 14.sp)
            saldo.data?.let { s -> Text(if (s.saldo < total) "Saldo ${Format.rp(s.saldo)}, belum cukup" else "Saldo ${Format.rp(s.saldo)}", color = if (s.saldo < total) P.bahaya else P.redup, fontSize = 13.5.sp) }
        }; Angka(total, 24.sp, P.teks) { Format.rp(it) } }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (langkah > 0) Tombol("Kembali", jenis = Jenis.KEDUA) { langkah-- }
            Tombol(if (langkah < 2) "Lanjut" else "Kirim permintaan", Modifier.weight(1f), aktif = (saldo.data?.saldo ?: 0.0) >= 0 && when (langkah) { 0 -> kg > 0; 1 -> tempat.isNotBlank(); else -> true }, sibuk = aksi.sibuk) {
                if (langkah < 2) langkah++ else aksi.jalan {
                    val fotoId = foto?.let { Api.unggah(c, it) }
                    val p = Api.kirim<Penjemputan>("POST", "/penjemputan", mapOf(
                        "tanggalJemput" to tanggal, "waktuJemput" to jam, "alamat" to tempat.trim(), "catatan" to catatan.trim(), "latitude" to titik?.first, "longitude" to titik?.second,
                        "lokasiId" to lokasi.takeIf { it > 0 }, "fotoId" to fotoId, "details" to berat.filterValues { it > 0 }.map { mapOf("sampahId" to it.key, "estimasiBerat" to it.value / 2.0) }))
                    // Permintaannya sudah terkirim; kegagalan jadwal tidak boleh membuat orang mengirim dua kali.
                    if (ulang > 0) runCatching { Api.teks("POST", "/jadwal-rutin", mapOf(
                        "mulai" to Format.tambahHari(tanggal, 7 * ulang), "selangMinggu" to ulang, "waktuJemput" to jam, "alamat" to tempat.trim(), "catatan" to catatan.trim(), "latitude" to titik?.first, "longitude" to titik?.second,
                        "details" to berat.filterValues { it > 0 }.map { mapOf("sampahId" to it.key, "estimasiBerat" to it.value / 2.0) })) }
                        .onFailure { if (it is CancellationException) throw it; kabar.tampil("Jemput rutin belum tersimpan: ${it.message}") }
                    nav.ganti("berhasil/${p.id}")
                }
            }
        }
    }) {
        item(key = "maju") {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { repeat(3) { i ->
                Kemajuan(if (i <= langkah) 1f else 0f, Modifier.weight(1f), tinggi = 12.dp)
            } }
        }
        saldo.data?.let { s -> if (s.saldo < 0 || (langkah == 2 && s.saldo < total)) item(key = "kurang") { Kartu {
            Teks(if (s.saldo < 0) "Lunasi dulu ${Format.rp(-s.saldo)}" else "Saldo belum cukup", tebal = true, ukuran = 17.sp)
            Redup(if (s.saldo < 0) "Biaya setoran terakhir melebihi saldo Anda. Isi saldo untuk meminta jemput lagi." else "Permintaan tetap bisa dikirim. Isi saldo sebelum petugas datang.")
            Tombol("Isi saldo", Modifier.padding(top = 12.dp), Jenis.LIME) { nav.buka("isisaldo") }
        } } }
        when (langkah) {
            0 -> dari(sampah) { d -> itemsIndexed(d, key = { _, s -> s.id }) { i, s ->
                PilihBerat(s, berat[s.id] ?: 0, Modifier.masuk(i)) { n -> isi = (berat + (s.id to n)).filterValues { it > 0 }.entries.joinToString(";") { "${it.key}=${it.value}" } }
            } }
            1 -> {
                item(key = "alamat") { Isian("Alamat penjemputan", tempat, { alamat = it }, Modifier.masuk(0), baris = 2, bantuan = if (titik != null) "Titik di peta ikut dikirim ke petugas." else "Tambahkan titik di peta supaya petugas tidak tersasar.") }
                item(key = "gps") { Row(Modifier.masuk(1), Arrangement.spacedBy(10.dp)) {
                    Tombol(if (titik == null) "Pilih di peta" else "Ubah titik", Modifier.weight(1f), if (titik == null) Jenis.UTAMA else Jenis.KEDUA, ikon = Icons.Rounded.PinDrop) { peta = true }
                    Tombol("Lokasi saya", Modifier.weight(1f), Jenis.KEDUA, sibuk = mencari, ikon = Icons.Rounded.MyLocation) {
                        if (adaIzinLokasi(c)) cari() else izin.launch(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION))
                    }
                } }
                item(key = "hari") { Column(Modifier.masuk(2)) { Judul("Tanggal"); Spacer(Modifier.height(8.dp)); LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(hari) { (k, a, b) -> Pilihan(a, tanggal == k, bawah = b) { tanggal = k } } } } }
                item(key = "jam") { Column(Modifier.masuk(3)) { Judul("Jam"); Spacer(Modifier.height(8.dp)); FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { JAM.forEach { j -> Pilihan(Format.jam(j), jam == j) { jam = j } } } } }
                item(key = "ulang") { Column(Modifier.masuk(4)) { Judul("Ulangi"); Spacer(Modifier.height(8.dp)); BarisPilihan(listOf("0" to "Sekali saja", "1" to "Tiap minggu", "2" to "Tiap 2 minggu", "4" to "Tiap 4 minggu"), "$ulang") { ulang = it.toInt() } } }
                unit.data?.takeIf { it.isNotEmpty() }?.let { d -> item(key = "unit") { Column(Modifier.masuk(4)) { Judul("Unit bank sampah"); Spacer(Modifier.height(8.dp)); BarisPilihan(listOf("0" to "Pilihkan untuk saya") + d.map { "${it.id}" to it.nama.orEmpty() }, "$lokasi") { lokasi = it.toLong() } } } }
            }
            else -> {
                item(key = "ringkas") { Kartu(Modifier.masuk(0)) {
                    sampah.data.orEmpty().filter { (berat[it.id] ?: 0) > 0 }.forEach { Data(Format.kg(berat.getValue(it.id) / 2.0), it.nama) }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp), color = P.garis)
                    Data("Alamat", tempat); Data("Jadwal", "${Format.tanggal(tanggal)}\n${Format.jam(jam)}" + if (ulang > 0) "\n${Format.selang(ulang)}" else "")
                    Data("Unit", unit.data?.firstOrNull { it.id == lokasi }?.nama ?: "Dipilihkan admin")
                } }
                item(key = "catatan") { Isian("Catatan untuk petugas", catatan, { catatan = it }, Modifier.masuk(1), baris = 2, bantuan = "Misalnya warna pagar atau patokan.") }
                item(key = "foto") { Column(Modifier.masuk(2)) {
                    foto?.let { coil.compose.AsyncImage(it, "Foto sampah", Modifier.fillMaxWidth().height(180.dp).clip(Sudut), contentScale = androidx.compose.ui.layout.ContentScale.Crop); Spacer(Modifier.height(10.dp)) }
                    Tombol(if (foto == null) "Tambah foto (opsional)" else "Ganti foto", Modifier.fillMaxWidth(), Jenis.KEDUA, ikon = Icons.Rounded.AddAPhoto) { pilih() }
                } }
                item(key = "info") { Redup("Biaya akhir mengikuti hasil timbang petugas, lalu dipotong dari saldo.") }
            }
        }
    }
}

@Composable
private fun PilihBerat(s: Sampah, n: Int, modifier: Modifier, ubah: (Int) -> Unit) {
    val w = warnaKategori(s.kategori)
    val terisi by animateFloatAsState(if (n > 0) 1f else 0f, spring(0.7f, 300f), label = "isi")
    Row(modifier.fillMaxWidth().height(IntrinsicSize.Min).clip(Sudut).background(P.kartu).padding(start = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        // Tong kecil yang terisi begitu jenisnya dipilih.
        Canvas(Modifier.size(24.dp, 28.dp)) { tongKecil(w, terisi) }
        Column(Modifier.weight(1f).padding(14.dp, 13.dp, 8.dp, 13.dp)) { Teks(s.nama.orEmpty(), tebal = true); Redup("${Format.rp(s.hargaPerKg)} per kg") }
        AnimatedVisibility(n > 0) { Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton({ ubah(n - 1) }) { Icon(Icons.Rounded.Remove, "Kurangi ${s.nama}", tint = P.teks) }
            AnimatedContent(n, transitionSpec = { (slideInVertically { if (targetState > initialState) it else -it } + fadeIn()) togetherWith (slideOutVertically { if (targetState > initialState) -it else it } + fadeOut()) }, label = "n") { Text(Format.kg(it / 2.0), Modifier.widthIn(min = 52.dp), color = P.teks, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center) }
        } }
        IconButton({ if (n < 1000) ubah(n + 1) }, Modifier.padding(end = 6.dp)) { Icon(Icons.Rounded.Add, "Tambah ${s.nama}", tint = P.aksenTeks) }
    }
}

fun adaIzinLokasi(c: android.content.Context) = listOf(android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION)
    .any { androidx.core.content.ContextCompat.checkSelfPermission(c, it) == android.content.pm.PackageManager.PERMISSION_GRANTED }

@Suppress("DEPRECATION")
private suspend fun alamatDari(c: android.content.Context, lat: Double, lng: Double): String? =
    withContext(Dispatchers.IO) { runCatching { android.location.Geocoder(c, Format.ID).getFromLocation(lat, lng, 1)?.firstOrNull()?.getAddressLine(0) }.getOrNull() }

/** Lokasi sekali baca, lalu alamatnya bila layanan geocoder tersedia. */
@android.annotation.SuppressLint("MissingPermission")
fun cariLokasi(c: android.content.Context, hasil: (Pair<Double, Double>?, String?) -> Unit) {
    com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(c)
        .getCurrentLocation(com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY, null)
        .addOnFailureListener { hasil(null, null) }
        .addOnSuccessListener { l ->
            if (l == null) hasil(null, null) else MainScope().launch {
                hasil(l.latitude to l.longitude, alamatDari(c, l.latitude, l.longitude))
            }
        }
}

@Composable
fun RiwayatLayar() {
    val nav = LocalNav.current
    var saring by rememberSaveable { mutableStateOf("AKTIF") }
    val m = rememberMuat("jemput") { Api.ambil<List<Penjemputan>>("/penjemputan/my") }
    Layar("Penjemputan", kembali = false) {
        item { BarisPilihan(listOf("AKTIF" to "Berjalan", "SELESAI" to "Selesai", "DIBATALKAN" to "Batal"), saring) { saring = it } }
        dari(m) { semua ->
            val d = semua.filter { if (saring == "AKTIF") !it.selesai else it.status == saring }
            if (d.isEmpty()) item { if (saring == "AKTIF") Kosong(Icons.Rounded.LocalShipping, "Belum ada penjemputan", "Pilih jenis sampah dan waktunya, petugas akan datang.", "Minta penjemputan") { nav.buka("jemput") } else Kosong(Icons.Rounded.Inventory2, "Masih kosong", "Belum ada penjemputan dengan status ini.") }
            itemsIndexed(d, key = { _, p -> p.id }) { i, p -> KartuJemput(p, Modifier.masuk(i)) { nav.buka("detail/${p.id}") } }
        }
    }
}

@Composable
fun KartuJemput(p: Penjemputan, modifier: Modifier, warga: Boolean = false, klik: () -> Unit) {
    Kartu(modifier, klik = klik) {
        Row(verticalAlignment = Alignment.CenterVertically) { Teks(if (warga) p.user?.nama.orEmpty() else Format.tanggal(p.tanggalJemput), Modifier.weight(1f), true, baris = 1); Lencana(p.status) }
        val waktu = if (p.langsung) "Diantar sendiri" else Format.jam(p.waktuJemput)
        Redup(if (warga) "${Format.pendek(p.tanggalJemput)}, $waktu" else waktu)
        Redup(p.alamat.orEmpty(), baris = 2)
        val jenis = p.detailList.orEmpty()
        if (jenis.isNotEmpty()) {
            Komposisi(jenis.map { warnaKategori(it.sampah?.kategori) to (it.beratAktual ?: it.estimasiBerat ?: 0.0) }, Modifier.padding(top = 12.dp))
            Row(Modifier.padding(top = 8.dp)) { Redup(Format.kg(p.berat), Modifier.weight(1f)); p.transaksi?.let { Teks(Format.rp(it.totalHarga), tebal = true, ukuran = 14.sp) } }
        }
    }
}

@Composable
fun DetailLayar(id: Long, baru: Boolean) {
    val nav = LocalNav.current
    val c = LocalContext.current
    val aksi = rememberAksi()
    val kabar = LocalKabar.current
    val staf = Sesi.akun?.staf == true
    val m = rememberMuat("detail$id") { Api.ambil<List<Penjemputan>>(if (staf) "/penjemputan" else "/penjemputan/my").firstOrNull { it.id == id } ?: throw ApiGalat(404, "Penjemputan ini tidak ditemukan.") }
    var batal by remember { mutableStateOf(false) }
    Layar(if (baru) "Permintaan terkirim" else "Penjemputan $id", bawah = m.data?.takeIf { staf && !it.selesai }?.let { p -> {
        val milik = p.petugas?.id == Sesi.akun?.id
        when {
            !milik && Sesi.akun?.role == "PETUGAS" -> Tombol(if (p.petugas == null) "Ambil tugas ini" else "Ambil alih tugas", Modifier.fillMaxWidth(), sibuk = aksi.sibuk) { aksi.jalan("Tugas masuk ke daftar Anda.") { Api.teks("PUT", "/penjemputan/$id/assign/${Sesi.akun?.id}"); m.segarkan() } }
            p.status == "DIJADWALKAN" -> Tombol("Berangkat menjemput", Modifier.fillMaxWidth(), sibuk = aksi.sibuk, ikon = Icons.Rounded.LocalShipping) { aksi.jalan("Warga sudah diberi tahu.") { Api.teks("PUT", "/penjemputan/$id/status", mapOf("status" to "DIPROSES")); m.segarkan() } }
            else -> Tombol("Timbang sekarang", Modifier.fillMaxWidth(), ikon = Icons.Rounded.Scale) { nav.buka("timbang/$id") }
        }
    } }) {
        dari(m) { p ->
            item { Kartu(Modifier.masuk(0)) {
                if (p.status == "DIBATALKAN") Row(verticalAlignment = Alignment.CenterVertically) { Teks("Penjemputan ini batal", Modifier.weight(1f), true); Lencana(p.status) }
                else if (p.langsung) Row(verticalAlignment = Alignment.CenterVertically) { Teks("Diantar sendiri ke unit", Modifier.weight(1f), true); Lencana(p.status) }
                else Perjalanan(p.status)
            } }
            if (baru) item { KartuIzinKabar(Modifier.masuk(1)) }
            if (p.status == "SELESAI") item { KartuPeriksa(p, staf, Modifier.masuk(1)) { m.segarkan() } }
            if (Sesi.akun?.role == "PETUGAS" && p.petugas?.id == Sesi.akun?.id && !p.langsung && (p.status == "DIPROSES" || p.status == "SELESAI")) item { KartuTunai(p, Modifier.masuk(1)) }
            if (!staf && !p.selesai && p.qrCode != null) item { KartuQr(p.qrCode, "Tunjukkan ke petugas saat ia datang", Modifier.masuk(1)) }
            item { Kartu(Modifier.masuk(2)) {
                if (staf) { Data("Warga", p.user?.nama); Data("Telepon", p.user?.noTelp) } else Data("Petugas", p.petugas?.nama ?: "Menunggu penugasan")
                Data("Jadwal", Format.tanggal(p.tanggalJemput) + if (p.langsung) "" else "\n${Format.jam(p.waktuJemput)}"); Data("Alamat", p.alamat)
                p.lokasi?.let { Data("Unit", it.nama) }
                if (!p.catatan.isNullOrBlank()) Data("Catatan", p.catatan)
                val telp = if (staf) p.user?.noTelp else p.petugas?.noTelp
                Row(Modifier.padding(top = 10.dp), Arrangement.spacedBy(10.dp)) {
                    if (!telp.isNullOrBlank() && !p.selesai) Tombol("Telepon", Modifier.weight(1f), Jenis.KEDUA, ikon = Icons.Rounded.Call) { bukaLuar(c, kabar, "tel:" + telp.filter { it.isDigit() || it == '+' }) }
                    if (staf) Tombol("Buka peta", Modifier.weight(1f), Jenis.KEDUA, ikon = Icons.Rounded.Navigation) { bukaLuar(c, kabar, "geo:0,0?q=" + if (p.latitude != null && p.longitude != null) "${p.latitude},${p.longitude}" else Uri.encode(p.alamat.orEmpty())) }
                }
            } }
            item { Kartu(Modifier.masuk(3)) {
                Teks("Isi setoran", tebal = true)
                p.detailList.orEmpty().forEach { r -> Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(12.dp).clip(Sudut).background(warnaKategori(r.sampah?.kategori)))
                    Teks(r.sampah?.nama.orEmpty(), Modifier.padding(start = 10.dp).weight(1f), ukuran = 14.sp)
                    if (r.beratAktual != null) Teks("${Format.kg(r.beratAktual)}   ${Format.rp(r.subtotal ?: 0.0)}", tebal = true, ukuran = 14.sp) else Redup("sekitar ${Format.kg(r.estimasiBerat ?: 0.0)}")
                } }
                p.transaksi?.let { HorizontalDivider(Modifier.padding(vertical = 12.dp), color = P.garis); Row(verticalAlignment = Alignment.CenterVertically) { Redup(if (it.ditagih) "Biaya" else "Dibayarkan ke Anda", Modifier.weight(1f)); Angka(it.totalHarga, 24.sp, P.teks) { v -> Format.rp(v) } } }
            } }
            listOf("Foto dari warga" to p.fotoId, "Bukti timbang" to p.fotoBuktiId).forEach { (t, f) -> if (f != null) item { Judul(t); Spacer(Modifier.height(8.dp)); Foto(f, t, Modifier.fillMaxWidth().height(220.dp).clip(Sudut).background(P.kartu)) } }
            if (!staf && (p.status == "MENUNGGU" || p.status == "DIJADWALKAN")) item { Tombol("Batalkan penjemputan", Modifier.fillMaxWidth(), Jenis.BAHAYA, sibuk = aksi.sibuk) { batal = true } }
        }
    }
    if (batal) Tanya("Batalkan penjemputan?", "Petugas akan diberi tahu. Anda bisa membuat permintaan baru kapan saja.", "Ya, batalkan", true, { batal = false }) { aksi.jalan("Penjemputan dibatalkan.") { Api.teks("POST", "/penjemputan/$id/batal"); m.segarkan() } }
}

fun bukaLuar(c: android.content.Context, kabar: Kabar, alamat: String) {
    runCatching { c.startActivity(android.content.Intent(if (alamat.startsWith("tel:")) android.content.Intent.ACTION_DIAL else android.content.Intent.ACTION_VIEW, Uri.parse(alamat))) }
        .onFailure { kabar.tampil("Tidak ada aplikasi untuk membukanya.") }
}

@Composable
fun KartuQr(kode: String, ket: String, modifier: Modifier = Modifier) {
    val q = remember(kode) { com.google.zxing.qrcode.QRCodeWriter().encode(kode, com.google.zxing.BarcodeFormat.QR_CODE, 0, 0, mapOf(com.google.zxing.EncodeHintType.MARGIN to 0)) }
    val muncul = remember { Animatable(0f) }
    LaunchedEffect(kode) { muncul.animateTo(1f, tween(750, 150, LinearOutSlowInEasing)) }
    Kartu(modifier) { Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        // Selalu hitam di atas putih supaya terbaca pemindai, juga di tema gelap.
        Box(Modifier.clip(Sudut).background(Color.White).padding(16.dp)) { Canvas(Modifier.size(190.dp)) {
            val s = size.width / q.width; val tengah = q.width / 2f
            for (y in 0 until q.height) for (x in 0 until q.width) if (q[x, y]) {
                val jauh = kotlin.math.hypot(x - tengah, y - tengah) / (tengah * 1.42f)
                val a = ((muncul.value * 1.6f - jauh) / 0.6f).coerceIn(0f, 1f)
                drawRect(Color(0xFF07150E), Offset(x * s, y * s), Size(s * a + 0.4f * a, s * a + 0.4f * a))
            }
        } }
        androidx.compose.foundation.text.selection.SelectionContainer { Text(kode, Modifier.padding(top = 12.dp), color = P.teks, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
        Redup(ket)
    } }
}
