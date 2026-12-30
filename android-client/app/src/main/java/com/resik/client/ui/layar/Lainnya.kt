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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.resik.client.data.*
import com.resik.client.ui.*
@Composable
fun EdukasiLayar() {
    val nav = LocalNav.current
    val m = rememberMuat("edukasi") { Api.ambil<List<Artikel>>("/edukasi") }
    Layar("Edukasi", kembali = false) {
        item { Bidang {
            Pemilahan(Modifier.fillMaxWidth().height(170.dp).clipToBounds())
            Row(Modifier.padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Kuis pilah", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                    Text("Sampai 2 poin tiap hari.", color = Color.White, fontSize = 15.sp)
                }
                Tombol("Main", jenis = Jenis.LIME) { nav.buka("kuis") }
            }
        } }
        dari(m) { d ->
            if (d.isEmpty()) item { Kosong(Icons.AutoMirrored.Rounded.MenuBook, "Belum ada artikel", "Panduan memilah dari admin muncul di sini.") }
            itemsIndexed(d, key = { _, a -> a.id }) { i, a -> Kartu(Modifier.masuk(i + 1), klik = { nav.buka("artikel/${a.id}") }) {
                Row(verticalAlignment = Alignment.CenterVertically) { val w = warnaKategori(a.kategori); Canvas(Modifier.size(16.dp, 19.dp)) { tongKecil(w, 1f) }; Redup(Format.rapi(a.kategori), Modifier.padding(start = 8.dp)) }
                Text(a.judul.orEmpty(), Modifier.padding(top = 4.dp, bottom = 4.dp), color = P.teks, fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium)
                Redup(a.konten.orEmpty(), baris = 2, ukuran = 14.sp)
            } }
        }
    }
}

@Composable
fun ArtikelLayar(id: Long) {
    val m = rememberMuat("edukasi") { Api.ambil<List<Artikel>>("/edukasi") }
    Layar("Artikel") {
        dari(m) { d ->
            val a = d.firstOrNull { it.id == id }
            if (a == null) item { Kosong(Icons.AutoMirrored.Rounded.MenuBook, "Artikel tidak ada", "Mungkin admin sudah menghapusnya.") }
            else {
                item { Text(Format.rapi(a.kategori), color = P.redup, fontSize = 14.sp); Text(a.judul.orEmpty(), color = P.teks, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Medium) }
                if (a.imageUrl?.startsWith("https://") == true) item { coil.compose.AsyncImage(a.imageUrl, null, Modifier.fillMaxWidth().heightIn(max = 240.dp).clip(Sudut), contentScale = androidx.compose.ui.layout.ContentScale.Crop) }
                item { Text(a.konten.orEmpty(), Modifier.masuk(1), color = P.teks, fontSize = 17.sp, lineHeight = 27.sp) }
                item { Redup("Diperbarui ${Format.waktu(a.createdAt)}") }
            }
        }
    }
}

data class Soal(val benda: String, val kategori: Int, val alasan: String)

val SOAL = listOf(
    Soal("Kulit pisang", 0, "Sisa buah membusuk alami dan bisa jadi kompos."), Soal("Botol air mineral", 1, "Plastik PET bisa didaur ulang. Kosongkan dan pipihkan dulu."),
    Soal("Baterai bekas", 2, "Baterai mengandung logam berat, jadi termasuk B3."), Soal("Popok sekali pakai", 3, "Bahannya campuran dan kotor, belum bisa didaur ulang."),
    Soal("Kardus kering", 1, "Kardus kering laku di bank sampah. Jaga supaya tidak basah."), Soal("Daun gugur", 0, "Daun kering bagus untuk kompos."),
    Soal("Lampu neon", 2, "Lampu neon mengandung merkuri. Bungkus supaya tidak pecah."), Soal("Tisu bekas pakai", 3, "Serat tisu kotor tidak bisa didaur ulang."),
    Soal("Kaleng minuman", 1, "Aluminium bisa didaur ulang berkali-kali."), Soal("Obat kedaluwarsa", 2, "Obat mencemari air dan tanah, jadi pisahkan sebagai B3."),
    Soal("Nasi sisa", 0, "Sisa makanan bisa jadi kompos atau pakan maggot."), Soal("Puntung rokok", 3, "Filternya plastik campuran dan beracun, masuk residu."),
    Soal("Botol kaca", 1, "Kaca bisa dilebur ulang. Pisahkan bila pecah."), Soal("Kaleng cat semprot", 2, "Kaleng bertekanan mudah meledak, masuk B3."),
)

private val KODE_KATEGORI = listOf("ORGANIK", "ANORGANIK", "B3", "RESIDU")

@Composable
fun KuisLayar() {
    val m = rememberMuat("kuis") { Api.ambil<Kuis>("/kuis") }
    if (m.data == null && m.galat == null) { Layar("Kuis pilah") { items(2) { Kerangka(Modifier.fillMaxWidth().height(if (it == 0) 80.dp else 290.dp)) } }; return }
    // Tanpa koneksi kuis tetap bisa dimainkan dengan soal bawaan, hanya tanpa poin.
    val daring = rememberSaveable { m.data?.soal.orEmpty().size >= 10 }
    val bank = remember(daring) { m.data?.soal?.takeIf { daring }?.map { Soal(it.benda, KODE_KATEGORI.indexOf(it.kategori), it.alasan) }?.filter { it.kategori >= 0 } ?: SOAL }
    KuisMain(bank, daring && Sesi.akun?.staf == false)
}

@Composable
private fun KuisMain(bank: List<Soal>, berpoin: Boolean) {
    var jawaban by rememberSaveable { mutableStateOf("") }
    var hasil by remember { mutableStateOf<HasilKuis?>(null) }
    var gagal by remember { mutableStateOf<String?>(null) }
    var coba by remember { mutableIntStateOf(0) }
    var acak by rememberSaveable { mutableLongStateOf(System.nanoTime()) }
    val soal = remember(acak) { bank.shuffled(kotlin.random.Random(acak)).take(10) }
    var ke by rememberSaveable { mutableIntStateOf(0) }
    var benar by rememberSaveable { mutableIntStateOf(0) }
    var jawab by rememberSaveable { mutableIntStateOf(-1) }
    val jatuh = remember { Animatable(0f) }
    val getar = remember { Animatable(0f) }
    LaunchedEffect(ke, coba) {
        if (ke < 10 || !berpoin || hasil != null) return@LaunchedEffect
        gagal = null
        try { hasil = Api.kirim<HasilKuis>("POST", "/kuis/hasil", mapOf("jawaban" to soal.mapIndexed { i, s -> s.benda to KODE_KATEGORI[jawaban[i].digitToInt()] }.toMap())) }
        catch (e: ApiGalat) { gagal = e.message }
    }
    LaunchedEffect(ke, jawab) {
        if (jawab < 0) { jatuh.snapTo(0f); getar.snapTo(0f) }
        else if (jawab == soal[ke.coerceAtMost(9)].kategori) jatuh.animateTo(1f, tween(520, easing = FastOutLinearInEasing))
        else getar.animateTo(0f, keyframes { durationMillis = 420; -14f at 60; 12f at 140; -9f at 220; 6f at 310; 0f at 420 })
    }
    Layar("Kuis pilah", bawah = if (ke < 10 && jawab >= 0) ({ Tombol(if (ke == 9) "Lihat hasil" else "Berikutnya", Modifier.fillMaxWidth()) { jawab = -1; ke++ } }) else null) {
        if (ke >= 10) {
            item { Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                Angka(benar.toDouble(), 96.sp, P.teks) { Format.angka(it) }
                Teks("dari 10 benar", ukuran = 18.sp)
                Text(when { benar == 10 -> "Sempurna. Semua sampah masuk tempat yang benar."; benar >= 7 -> "Hampir semua tepat. Coba sekali lagi untuk nilai penuh."; else -> "Baca artikel di Edukasi, lalu coba lagi." }, Modifier.padding(top = 6.dp, bottom = 22.dp), color = P.redup, fontSize = 16.sp)
                if (berpoin) Kartu(Modifier.padding(bottom = 16.dp)) { val h = hasil; when {
                    h != null && h.poin > 0 -> { Angka(h.poin.toDouble(), 34.sp, P.teks) { "+${Format.angka(it)} poin" }; Redup("Sudah masuk. Hari ini ${h.poinHariIni} dari ${h.poinMaks} poin.", ukuran = 15.sp) }
                    h != null -> Teks(if (h.poinHariIni >= h.poinMaks) "Poin kuis hari ini sudah penuh. Besok ada lagi." else "Jawab 7 benar untuk 1 poin, 10 benar untuk ${h.poinMaks} poin.")
                    gagal != null -> { Teks(gagal.orEmpty()); Tombol("Kirim ulang hasil", Modifier.padding(top = 10.dp), Jenis.KEDUA) { coba++ } }
                    else -> Redup("Menghitung poin...", ukuran = 15.sp)
                } }
                Tombol("Main lagi", Modifier.fillMaxWidth()) { acak = System.nanoTime(); benar = 0; jawaban = ""; hasil = null; ke = 0 }
            } }
            return@Layar
        }
        val s = soal[ke]
        item { Kemajuan((ke + if (jawab >= 0) 1 else 0) / 10f, tinggi = 18.dp) }
        item { Text(s.benda, color = P.teks, fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Medium); Redup("Masuk ke tong yang mana?", ukuran = 16.sp) }
        item {
            val ukur = androidx.compose.ui.text.rememberTextMeasurer()
            Box(Modifier.fillMaxWidth().height(290.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    val kolom = size.width / 4; val lebar = kolom * 0.86f; val atas = size.height - lebar * 1.15f
                    val tujuan = kolom * s.kategori + kolom / 2
                    val x = size.width / 2 + (tujuan - size.width / 2) * jatuh.value + getar.value.dp.toPx()
                    val y = 62.dp.toPx() + (atas + lebar * 0.45f - 62.dp.toPx()) * jatuh.value
                    if (jatuh.value < 1f) benda(-1, 0, Offset(x, y), 42.dp.toPx() * (1 - jatuh.value * 0.55f))
                    repeat(4) { k ->
                        val pudar = if (jawab >= 0 && k != s.kategori && k != jawab) 0.35f else 1f
                        drawContext.canvas.saveLayer(Rect(0f, 0f, size.width, size.height), Paint().apply { alpha = pudar })
                        tempat(k, kolom * k + (kolom - lebar) / 2, atas, lebar, lebar * 1.15f, ukur, if (jawab >= 0 && k == s.kategori) kotlin.math.sin(jatuh.value * Math.PI).toFloat() else 0f)
                        drawContext.canvas.restore()
                    }
                }
                Row(Modifier.fillMaxWidth().fillMaxHeight(0.45f).align(Alignment.BottomCenter)) { repeat(4) { k ->
                    Box(Modifier.weight(1f).fillMaxHeight().clip(Sudut).semantics { contentDescription = "Tempat ${NAMA_KATEGORI[k]}" }.clickable(jawab < 0) { jawab = k; jawaban += k; if (k == s.kategori) benar++ })
                } }
            }
        }
        item { AnimatedVisibility(jawab >= 0, enter = fadeIn() + expandVertically()) {
            val tepat = jawab == s.kategori
            Kartu { Text(if (tepat) "Benar" else "Seharusnya ${NAMA_KATEGORI[s.kategori]}", color = if (tepat) P.berhasil else P.bahaya, fontSize = 18.sp, fontWeight = FontWeight.Medium); Teks(s.alasan, ukuran = 16.sp) }
        } }
    }
}

@Composable
fun ChatLayar() {
    val nav = LocalNav.current
    val aksi = rememberAksi()
    val lingkup = rememberCoroutineScope()
    val id = Sesi.akun?.id ?: return
    var tersambung by remember { mutableStateOf(false) }
    var tulis by rememberSaveable { mutableStateOf("") }
    val m = rememberMuat("chat") { Api.ambil<List<PesanChat>>("/chat/$id") }
    val gulir = rememberLazyListState()
    val d = m.data.orEmpty()
    DisposableEffect(id) { val s = SoketChat(lingkup, { tersambung = it }) { m.segarkan() }; s.sambung(); onDispose { s.berhenti() } }
    LaunchedEffect(d.size) { if (d.isNotEmpty()) { gulir.animateScrollToItem(0); runCatching { Api.teks("PUT", "/chat/$id/read") } } }
    val p = P
    IkonStatus(p.gelap)
    val atas = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val sisa = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(Modifier.fillMaxSize().imePadding()) {
        LazyColumn(Modifier.fillMaxSize().background(p.kanvas), gulir, PaddingValues(16.dp, atas + 76.dp, 16.dp, sisa + 104.dp), true, Arrangement.spacedBy(8.dp)) {
            if (m.data == null) dari(m) { }
            else if (d.isEmpty()) item { Kosong(Icons.AutoMirrored.Rounded.Chat, "Ada yang ingin ditanyakan?", "Tulis soal jadwal, biaya, atau saldo Anda.") }
            items(d.asReversed(), key = { it.id }) { c ->
                val saya = c.pengirim == "USER"
                Column(Modifier.fillMaxWidth().masuk(), horizontalAlignment = if (saya) Alignment.End else Alignment.Start) {
                    Text(c.pesan.orEmpty(), Modifier.widthIn(max = 290.dp).clip(Sudut).background(if (saya) P.aksen else P.kartu).padding(14.dp, 10.dp), color = if (saya) P.diAksen else P.teks, fontSize = 15.sp, lineHeight = 21.sp)
                    Text(Format.waktu(c.createdAt), Modifier.padding(6.dp, 3.dp), color = P.redup, fontSize = 11.5.sp)
                }
            }
        }
        Row(Modifier.fillMaxWidth().background(p.kanvas).drawBehind { drawLine(p.garis, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) }.padding(top = atas).height(64.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            TombolKembali { nav.kembali() }
            Column(Modifier.padding(start = 12.dp)) { Teks("Admin bank sampah", tebal = true, ukuran = 18.sp); Redup(if (tersambung) "Tersambung" else "Menyambungkan...", ukuran = 12.5.sp) }
        }
        Row(Modifier.align(Alignment.BottomCenter).background(p.kanvas).navigationBarsPadding().padding(12.dp, 8.dp).clip(Pil).background(p.kartu).padding(5.dp), verticalAlignment = Alignment.CenterVertically) {
            TextField(tulis, { if (it.length <= 1000) tulis = it }, Modifier.weight(1f), placeholder = { Text("Tulis pesan", color = P.redup) }, maxLines = 4,
                colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent))
            FilledIconButton({ val t = tulis.trim(); aksi.jalan { Api.teks("POST", "/chat", mapOf("userId" to id, "pesan" to t)); tulis = ""; m.segarkan() } }, Modifier.size(48.dp), shape = CircleShape, enabled = tulis.isNotBlank() && !aksi.sibuk, colors = IconButtonDefaults.filledIconButtonColors(P.aksen, P.diAksen)) { Icon(Icons.AutoMirrored.Rounded.Send, "Kirim") }
        }
    }
}

/** Aturan peta OpenStreetMap: aplikasi harus mengenalkan diri. */
private fun android.webkit.WebView.siapkanPeta() {
    @android.annotation.SuppressLint("SetJavaScriptEnabled")
    settings.javaScriptEnabled = true
    settings.allowFileAccess = false
    settings.allowContentAccess = false
    settings.userAgentString = "${settings.userAgentString} Resik/${com.resik.client.BuildConfig.VERSION_NAME}"
    setBackgroundColor(0)
}

/** Peta digeser di bawah penanda yang diam di tengah; lebih mudah dengan satu jari daripada menyeret penandanya. */
@Composable
fun PilihTitik(awal: Pair<Double, Double>?, sudahAda: Boolean, tutup: () -> Unit, pilih: (Pair<Double, Double>) -> Unit) {
    val gelap = P.gelap
    val kabar = LocalKabar.current
    var peta by remember { mutableStateOf<android.webkit.WebView?>(null) }
    val pusat = awal ?: (-6.2 to 106.816)
    val html = remember { kerangkaPeta(gelap, "m.setView([${pusat.first},${pusat.second}],${if (sudahAda) 18 else 14});function pusat(){var c=m.getCenter();return c.lat+','+c.lng}") }
    androidx.compose.ui.window.Dialog(tutup, androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(P.kanvas).statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.padding(16.dp, 9.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { TombolKembali(tutup); Teks("Titik penjemputan", Modifier.weight(1f), true, 20.sp) }
            Box(Modifier.fillMaxWidth().weight(1f)) {
                androidx.compose.ui.viewinterop.AndroidView({ k -> android.webkit.WebView(k).apply {
                    siapkanPeta()
                    webViewClient = object : android.webkit.WebViewClient() { override fun shouldOverrideUrlLoading(view: android.webkit.WebView, r: android.webkit.WebResourceRequest) = true }
                    loadDataWithBaseURL("https://unpkg.com/", html, "text/html", "UTF-8", null)
                    peta = this
                } }, Modifier.fillMaxSize(), onRelease = { it.destroy(); peta = null })
                // Ujung bawah penanda tepat di tengah peta.
                Icon(Icons.Rounded.LocationOn, "Titik penjemputan", Modifier.align(Alignment.Center).offset(y = (-22).dp).size(48.dp), P.teks)
            }
            Column(Modifier.padding(16.dp), Arrangement.spacedBy(12.dp)) {
                Redup("Geser peta sampai ujung penanda tepat di depan rumah Anda.", ukuran = 14.5.sp)
                Tombol("Pakai titik ini", Modifier.fillMaxWidth()) {
                    peta?.evaluateJavascript("window.pusat?pusat():''") { s ->
                        val t = s.trim('"').split(',').mapNotNull { it.toDoubleOrNull() }
                        if (t.size == 2 && t[0] in -90.0..90.0 && t[1] in -180.0..180.0) pilih(t[0] to t[1]) else kabar.tampil("Peta belum termuat. Periksa koneksi internet.")
                    }
                }
            }
        }
    }
}

private fun halamanPeta(d: List<Lokasi>, gelap: Boolean, saya: Pair<Double, Double>?): String {
    // Gson mengubah < dan > menjadi kode unicode, jadi nama unit tidak bisa menyisipkan skrip.
    val data = Api.gson.toJson(d.filter { it.latitude != null && it.longitude != null }.map { mapOf("id" to it.id, "lat" to it.latitude, "lng" to it.longitude, "nama" to it.nama) })
    val titik = saya?.let { "[${it.first},${it.second}]" } ?: "null"
    return kerangkaPeta(gelap, """var d=$data,s=$titik,b=[];d.forEach(function(u){b.push([u.lat,u.lng]);L.marker([u.lat,u.lng],{title:u.nama,icon:L.divIcon({className:'',html:'<div class="t"></div>',iconSize:[26,26],iconAnchor:[13,30]})}).addTo(m).on('click',function(){location.href='resik://unit/'+u.id})});
if(s){b.push(s);L.marker(s,{icon:L.divIcon({className:'',html:'<div class="s"></div>',iconSize:[18,18]})}).addTo(m)}
if(b.length)m.fitBounds(b,{padding:[40,40],maxZoom:15});else m.setView([-6.2,106.8],10);function ke(a,o){m.flyTo([a,o],16)}""")
}

private fun kerangkaPeta(gelap: Boolean, isi: String): String {
    return """<!DOCTYPE html><html><head><meta name="viewport" content="width=device-width,initial-scale=1"><meta http-equiv="Content-Security-Policy" content="default-src 'none'; script-src https://unpkg.com 'unsafe-inline'; style-src https://unpkg.com 'unsafe-inline'; img-src https://tile.openstreetmap.org https://unpkg.com data:">
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" integrity="sha256-p4NxAoJBhIIN+hmNHrzRCf9tD/miZyoHS5obTRR9BMY=" crossorigin="">
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js" integrity="sha256-20nQCchB9co0qIjJZRGuk2/Z9VM+kNiyxNV1lvTlZBo=" crossorigin=""></script>
<style>html,body,#p{margin:0;height:100%;background:${if (gelap) "#2B2B2E" else "#ECECED"}}${if (gelap) ".leaflet-tile-pane{filter:invert(1) hue-rotate(180deg) brightness(.85) contrast(.9)}" else ""}
.t{width:26px;height:26px;border-radius:50% 50% 50% 0;transform:rotate(-45deg);background:#1C1C1E;border:3px solid #fff;box-sizing:border-box}.s{width:18px;height:18px;border-radius:50%;background:#C6F221;border:3px solid #fff;box-sizing:border-box}</style></head><body><div id="p"></div><script>
var m=L.map('p',{zoomControl:false});L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19,attribution:'OpenStreetMap'}).addTo(m);
$isi</script></body></html>"""
}

@android.annotation.SuppressLint("SetJavaScriptEnabled")
@Composable
fun PetaLayar() {
    val c = LocalContext.current
    val kabar = LocalKabar.current
    val m = rememberMuat("lokasi") { Api.ambil<List<Lokasi>>("/lokasi") }
    var saya by rememberSaveable { mutableStateOf<Pair<Double, Double>?>(null) }
    var pilih by rememberSaveable { mutableLongStateOf(0L) }
    var peta by remember { mutableStateOf<android.webkit.WebView?>(null) }
    val gelap = P.gelap
    val cari = { cariLokasi(c) { h, _ -> if (h != null) saya = h else kabar.tampil("Lokasi belum ditemukan. Nyalakan GPS.") } }
    val izin = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()) { if (it.values.any { x -> x }) cari() }
    fun jauh(l: Lokasi): Float? { val s = saya ?: return null; val h = FloatArray(1); android.location.Location.distanceBetween(s.first, s.second, l.latitude ?: return null, l.longitude ?: return null, h); return h[0] / 1000 }
    val d = m.data.orEmpty().sortedBy { jauh(it) ?: 0f }
    val gulir = rememberLazyListState()
    LaunchedEffect(pilih) { val i = d.indexOfFirst { it.id == pilih }; if (i >= 0) gulir.animateScrollToItem(i) }
    Column(Modifier.fillMaxSize().background(P.kanvas)) {
        val nav = LocalNav.current
        IkonStatus(P.gelap)
        Row(Modifier.statusBarsPadding().padding(12.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
            TombolKembali { nav.kembali() }
            Teks("Unit bank sampah", Modifier.padding(start = 12.dp).weight(1f), true, 19.sp)
            IconButton({ if (adaIzinLokasi(c)) cari() else izin.launch(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION)) }) { Icon(Icons.Rounded.MyLocation, "Urutkan dari yang terdekat", tint = P.aksenTeks) }
        }
        val html = remember(m.data, gelap, saya) { halamanPeta(m.data.orEmpty(), gelap, saya) }
        androidx.compose.ui.viewinterop.AndroidView({ k -> android.webkit.WebView(k).apply {
            siapkanPeta()
            webViewClient = object : android.webkit.WebViewClient() {
                override fun shouldOverrideUrlLoading(view: android.webkit.WebView, r: android.webkit.WebResourceRequest): Boolean { if (r.url.scheme == "resik") pilih = r.url.lastPathSegment?.toLongOrNull() ?: 0; return true }
            }
            peta = this
        } }, Modifier.fillMaxWidth().padding(horizontal = TEPI).weight(1f).clip(Sudut), onRelease = { it.destroy(); peta = null }) { w -> if (w.tag != html) { w.tag = html; w.loadDataWithBaseURL("https://unpkg.com/", html, "text/html", "UTF-8", null) } }
        LazyColumn(Modifier.weight(1f), gulir, PaddingValues(20.dp, 16.dp, 20.dp, 40.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            dari(m) { itemsIndexed(d, key = { _, l -> l.id }) { i, l ->
                Kartu(Modifier.masuk(i), P.kartu, klik = { pilih = l.id; if (l.latitude != null && l.longitude != null) peta?.evaluateJavascript("ke(${l.latitude},${l.longitude})", null) }) {
                    Row { Teks(l.nama.orEmpty(), Modifier.weight(1f), true); jauh(l)?.let { Redup("%.1f km".format(Format.ID, it)) } }
                    Redup(l.alamat.orEmpty()); if (!l.jamOperasional.isNullOrBlank()) Redup("Buka ${Format.jam(l.jamOperasional)}")
                    AnimatedVisibility(pilih == l.id) { Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(10.dp)) {
                        Tombol("Petunjuk arah", Modifier.weight(1f), ikon = Icons.Rounded.Navigation) { bukaLuar(c, kabar, "geo:0,0?q=${l.latitude},${l.longitude}(${android.net.Uri.encode(l.nama)})") }
                        if (!l.telepon.isNullOrBlank()) Tombol("Telepon", jenis = Jenis.KEDUA) { bukaLuar(c, kabar, "tel:" + l.telepon.filter { it.isDigit() || it == '+' }) }
                    } }
                }
            } }
        }
    }
}
