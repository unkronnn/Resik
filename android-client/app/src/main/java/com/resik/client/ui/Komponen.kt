package com.resik.client.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import coil.ImageLoader
import coil.compose.AsyncImage
import com.resik.client.data.Api
import com.resik.client.data.Format
import com.resik.client.data.Simpanan
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ---- Data ----

class Muat<T>(private val kunci: String, private val lingkup: CoroutineScope, private val kerja: suspend () -> T) {
    var data by mutableStateOf<T?>(Simpanan.ambil(kunci))
    var galat by mutableStateOf<String?>(null)
    private var tugas: Job? = null

    fun segarkan() {
        tugas?.cancel()
        tugas = lingkup.launch {
            try {
                val d = kerja()
                data = d
                galat = null
                Simpanan.taruh(kunci, d as Any)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                galat = e.message ?: "Data tidak bisa dibaca."
            }
        }
    }
}

/** Memuat saat layar tampil dan setiap kali aplikasi dibuka lagi. */
@Composable
fun <T> rememberMuat(kunci: String, kerja: suspend () -> T): Muat<T> {
    val l = rememberCoroutineScope()
    val m = remember(kunci) { Muat(kunci, l, kerja) }
    LifecycleResumeEffect(kunci) { m.segarkan(); onPauseOrDispose { } }
    return m
}

/** Menjalankan satu tindakan dan menahan ketukan ganda selama masih berjalan. */
class Aksi(private val lingkup: CoroutineScope, private val kabar: Kabar) {
    var sibuk by mutableStateOf(false)
        private set

    fun jalan(sukses: String? = null, gagal: ((String) -> Unit)? = null, kerja: suspend () -> Unit) {
        if (sibuk) return
        sibuk = true
        lingkup.launch {
            try {
                kerja()
                sukses?.let { kabar.tampil(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val m = e.message ?: "Terjadi kesalahan."
                if (gagal != null) gagal(m) else kabar.tampil(m)
            } finally {
                sibuk = false
            }
        }
    }
}

class Kabar(private val lingkup: CoroutineScope, val host: SnackbarHostState) {
    fun tampil(s: String) { lingkup.launch { host.currentSnackbarData?.dismiss(); host.showSnackbar(s) } }
}

val LocalKabar = staticCompositionLocalOf<Kabar> { error("Kabar belum dipasang") }

@Composable
fun rememberAksi(): Aksi { val l = rememberCoroutineScope(); val k = LocalKabar.current; return remember { Aksi(l, k) } }

// ---- Gerak ----

/** Naik sedikit saat pertama tampil. Hanya sekali, tidak berulang saat digulir. */
fun Modifier.masuk(urutan: Int = 0): Modifier = composed {
    var sudah by rememberSaveable { mutableStateOf(false) }
    val a = remember { Animatable(if (sudah) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!sudah) {
            delay(minOf(urutan, 6) * 25L)
            sudah = true
            a.animateTo(1f, tween(260, easing = LinearOutSlowInEasing))
        }
    }
    graphicsLayer { alpha = a.value; translationY = (1 - a.value) * 10.dp.toPx() }
}

val TEPI = 16.dp
@Composable
fun rememberTekan(sumber: MutableInteractionSource): Float {
    val ditekan by sumber.collectIsPressedAsState()
    return animateFloatAsState(if (ditekan) 0.98f else 1f, spring(0.6f, 900f), label = "tekan").value
}

@Composable
fun Angka(nilai: Double?, ukuran: TextUnit, warna: Color, modifier: Modifier = Modifier, format: (Double) -> String) {
    // Selama belum ada data, jangan tampilkan nol yang menyesatkan.
    if (nilai == null) { Kerangka(modifier.padding(vertical = 6.dp).size(150.dp, (ukuran.value * 0.95f).dp).graphicsLayer { alpha = 0.25f }); return }
    val a = remember { Animatable(0f) }
    LaunchedEffect(nilai) { a.animateTo(nilai.toFloat(), tween(900, easing = FastOutSlowInEasing)) }
    // Pada akhir animasi tampilkan nilai asli, bukan hasil pembulatan float.
    val v = if (a.isRunning || a.value != nilai.toFloat()) a.value.toDouble() else nilai
    Text(format(v), modifier.semantics { contentDescription = format(nilai) }, color = warna, fontSize = ukuran, fontWeight = FontWeight.Medium,
        style = TextStyle(fontFeatureSettings = "tnum"), maxLines = 1, softWrap = false)
}

@Composable
fun Kerangka(modifier: Modifier) {
    val a by rememberInfiniteTransition(label = "tunggu").animateFloat(1f, 0.45f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "a")
    Box(modifier.graphicsLayer { alpha = a }.clip(Sudut).background(P.kartu))
}

// ---- Susunan ----

/** Kepala menyatu dengan dasar; isi bergulir di bawahnya. */
@Composable
fun Layar(
    judul: String, kembali: Boolean = true, kepala: (@Composable RowScope.() -> Unit)? = null, aksi: (@Composable RowScope.() -> Unit)? = null,
    bawah: (@Composable () -> Unit)? = null, isi: LazyListScope.() -> Unit,
) {
    val nav = LocalNav.current
    val gulir = rememberLazyListState()
    val dasar = remember { nav.tumpukan.size == 1 }
    val digulir by remember { derivedStateOf { gulir.firstVisibleItemIndex > 0 || gulir.firstVisibleItemScrollOffset > 0 } }
    val sisa = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val p = P
    IkonStatus(p.gelap)
    Column(Modifier.fillMaxSize().background(p.kanvas).imePadding()) {
        Row(
            Modifier.fillMaxWidth().drawBehind { if (digulir) drawLine(p.garis, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) }
                .statusBarsPadding().height(66.dp).padding(horizontal = TEPI),
            Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
        ) {
            if (kembali) TombolKembali { nav.kembali() }
            if (kepala != null) kepala()
            else Text(judul, Modifier.weight(1f).semantics { heading() }, color = p.teks, fontSize = if (kembali) 20.sp else 28.sp, fontWeight = if (kembali) FontWeight.Medium else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
            aksi?.invoke(this)
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(), gulir,
            contentPadding = PaddingValues(TEPI, 4.dp, TEPI, if (bawah != null) 18.dp else sisa + if (dasar) 104.dp else 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp), content = isi,
        )
        if (bawah != null) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).background(p.kartu).navigationBarsPadding().padding(TEPI, 16.dp)) { bawah() }
    }
}

@Composable
fun IkonStatus(putih: Boolean) {
    val v = LocalView.current
    SideEffect { (v.context as? android.app.Activity)?.window?.let { androidx.core.view.WindowCompat.getInsetsController(it, v).isAppearanceLightStatusBars = !putih } }
}

/** Tombol ikon bulat di atas dasar abu. */
@Composable
fun TombolBulat(ikon: ImageVector, ket: String, latar: Color = P.kartu, depan: Color = P.teks, klik: () -> Unit) {
    IconButton(klik, Modifier.size(48.dp).clip(CircleShape).background(latar)) { Icon(ikon, ket, Modifier.size(22.dp), depan) }
}

@Composable
fun TombolKembali(klik: () -> Unit) = TombolBulat(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali", klik = klik)

/** Kartu hitam: satu per layar, untuk hal yang paling penting. */
@Composable
fun Bidang(modifier: Modifier = Modifier, klik: (() -> Unit)? = null, isi: @Composable ColumnScope.() -> Unit) = Kartu(modifier, P.hitam, 20.dp, klik, isi)
/** Isi layar yang bergantung pada data: kerangka, pesan gagal, atau hasilnya. */
fun <T> LazyListScope.dari(m: Muat<T>, isi: LazyListScope.(T) -> Unit) {
    val d = m.data
    when {
        d != null -> isi(d)
        m.galat != null -> item { Kosong(Icons.Rounded.CloudOff, "Belum bisa dimuat", m.galat.orEmpty(), "Coba lagi") { m.galat = null; m.segarkan() } }
        else -> items(4) { Kerangka(Modifier.fillMaxWidth().height(if (it == 0) 130.dp else 78.dp)) }
    }
}

@Composable
fun Kartu(modifier: Modifier = Modifier, warna: Color = P.kartu, jarak: Dp = 18.dp, klik: (() -> Unit)? = null, isi: @Composable ColumnScope.() -> Unit) {
    val s = remember { MutableInteractionSource() }
    val skala = if (klik != null) rememberTekan(s) else 1f
    Column(
        modifier.fillMaxWidth().graphicsLayer { scaleX = skala; scaleY = skala }.clip(Sudut).background(warna)
            .then(if (klik != null) Modifier.clickable(s, ripple(), role = Role.Button, onClick = klik) else Modifier).padding(jarak),
        content = isi,
    )
}
@Composable
private fun ripple() = LocalIndication.current

enum class Jenis { UTAMA, KEDUA, BAHAYA, LIME }

@Composable
fun Tombol(teks: String, modifier: Modifier = Modifier, jenis: Jenis = Jenis.UTAMA, aktif: Boolean = true, sibuk: Boolean = false, ikon: ImageVector? = null, klik: () -> Unit) {
    val s = remember { MutableInteractionSource() }
    val skala = rememberTekan(s)
    val (latar, depan) = when (jenis) {
        Jenis.UTAMA -> P.aksen to P.diAksen
        Jenis.LIME -> Lime to Tinta
        Jenis.KEDUA -> P.kartu2 to P.teks
        Jenis.BAHAYA -> P.kartu to P.bahaya
    }
    val nyala = aktif && !sibuk
    Row(
        modifier.graphicsLayer { scaleX = skala; scaleY = skala; alpha = if (aktif) 1f else 0.45f }.defaultMinSize(minHeight = 50.dp)
            .clip(Pil).background(latar).clickable(s, ripple(), nyala, role = Role.Button, onClick = klik).padding(horizontal = 18.dp, vertical = 12.dp),
        Arrangement.Center, Alignment.CenterVertically,
    ) {
        AnimatedContent(sibuk, label = "sibuk") { x ->
            if (x) CircularProgressIndicator(Modifier.size(20.dp), depan, 2.dp)
            else Row(verticalAlignment = Alignment.CenterVertically) {
                if (ikon != null) { Icon(ikon, null, Modifier.size(19.dp), depan); Spacer(Modifier.width(8.dp)) }
                Text(teks, color = depan, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
fun Isian(
    label: String, nilai: String, ubah: (String) -> Unit, modifier: Modifier = Modifier, jenis: KeyboardType = KeyboardType.Text,
    baris: Int = 1, galat: String? = null, bantuan: String? = null, aktif: Boolean = true, maks: Int = 255, aksi: KeyboardActions = KeyboardActions.Default,
) {
    val rahasia = jenis == KeyboardType.Password
    var tampil by remember { mutableStateOf(false) }
    val b = galat ?: bantuan
    OutlinedTextField(
        nilai, { if (it.length <= maks) ubah(it) }, modifier.fillMaxWidth(), enabled = aktif, label = { Text(label) }, isError = galat != null,
        supportingText = b?.let { { Text(it) } }, singleLine = baris == 1, minLines = baris, maxLines = maxOf(baris, 5), shape = Sudut,
        visualTransformation = if (rahasia && !tampil) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = jenis), keyboardActions = aksi,
        trailingIcon = if (rahasia) ({ IconButton({ tampil = !tampil }) { Icon(if (tampil) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, if (tampil) "Sembunyikan password" else "Tampilkan password") } }) else null,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = P.kartu, unfocusedContainerColor = P.kartu, disabledContainerColor = P.kartu2, errorContainerColor = P.kartu,
            unfocusedBorderColor = P.garis, focusedBorderColor = P.aksenTeks, focusedLabelColor = P.aksenTeks, unfocusedLabelColor = P.samar,
        ),
    )
}

@Composable
fun Pilihan(teks: String, terpilih: Boolean, modifier: Modifier = Modifier, bawah: String? = null, klik: () -> Unit) {
    val latar by animateColorAsState(if (terpilih) P.aksen else P.kartu, label = "latar")
    val depan by animateColorAsState(if (terpilih) P.diAksen else P.teks, label = "depan")
    Column(
        modifier.clip(Sudut).background(latar)
            .selectableOnce(terpilih, klik).defaultMinSize(minHeight = 44.dp).padding(horizontal = 14.dp, vertical = 9.dp),
        Arrangement.Center, Alignment.CenterHorizontally,
    ) {
        Text(teks, color = depan, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        if (bawah != null) Text(bawah, color = depan.copy(alpha = 0.8f), fontSize = 12.sp, maxLines = 1)
    }
}

private fun Modifier.selectableOnce(terpilih: Boolean, klik: () -> Unit) =
    this.semantics { this[androidx.compose.ui.semantics.SemanticsProperties.Selected] = terpilih }.clickable(role = Role.RadioButton, onClick = klik)

/** Pilihan bersegmen: satu penanda meluncur dan meregang ke pilihan baru. */
@Composable
fun BarisPilihan(opsi: List<Pair<String, String>>, dipilih: String, modifier: Modifier = Modifier, ubah: (String) -> Unit) {
    val letak = remember { mutableStateMapOf<String, Pair<Float, Float>>() }
    val kiri = remember { Animatable(-1f) }
    val kanan = remember { Animatable(-1f) }
    val tujuan = letak[dipilih]
    LaunchedEffect(tujuan) {
        val (a, b) = tujuan ?: return@LaunchedEffect
        if (kiri.value < 0) { kiri.snapTo(a); kanan.snapTo(b); return@LaunchedEffect }
        val maju = a > kiri.value
        launch { kiri.animateTo(a, spring(0.76f, if (maju) 230f else 700f)) }
        launch { kanan.animateTo(b, spring(0.76f, if (maju) 700f else 230f)) }
    }
    val p = P
    Row(modifier.clip(Pil).background(p.kartu).horizontalScroll(rememberScrollState()).padding(4.dp).drawBehind {
        if (kanan.value > kiri.value) drawRoundRect(p.aksen, Offset(kiri.value, 0f), Size(kanan.value - kiri.value, size.height), CornerRadius(size.height / 2))
    }) {        opsi.forEach { (k, t) ->
            val warna by animateColorAsState(if (k == dipilih) P.diAksen else P.redup, label = "warna")
            Box(Modifier.onPlaced { val x = it.positionInParent().x; letak[k] = x to x + it.size.width }.clip(Pil).selectableOnce(k == dipilih) { ubah(k) }.heightIn(min = 44.dp).padding(horizontal = 16.dp), Alignment.Center) {
                Text(t, color = warna, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            }
        }
    }
}

@Composable
fun Lencana(status: String?) {
    val w = when (status) {
        "SELESAI", "AKTIF", "DIBAYAR", "DITERIMA" -> P.berhasil
        "MENUNGGU" -> P.peringatan
        "DIJADWALKAN", "DIPROSES" -> P.info
        "DIBATALKAN", "DITOLAK" -> P.bahaya
        else -> P.samar
    }
    Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(8.dp).clip(CircleShape).background(w)); Text(Format.rapi(status), Modifier.padding(start = 6.dp), color = P.teks, fontSize = 14.sp, maxLines = 1) }
}

@Composable
fun Judul(teks: String, modifier: Modifier = Modifier, aksi: String? = null, klik: () -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(teks, Modifier.weight(1f).semantics { heading() }, color = P.teks, fontSize = 18.sp, fontWeight = FontWeight.Medium)
        if (aksi != null) TextButton(klik) { Text(aksi, color = P.aksenTeks) }
    }
}

@Composable fun Teks(t: String, modifier: Modifier = Modifier, tebal: Boolean = false, ukuran: TextUnit = 15.sp, baris: Int = Int.MAX_VALUE) =
    Text(t, modifier, color = P.teks, fontSize = ukuran, fontWeight = if (tebal) FontWeight.SemiBold else FontWeight.Normal, maxLines = baris, overflow = TextOverflow.Ellipsis, lineHeight = ukuran * 1.45f)

@Composable fun Redup(t: String, modifier: Modifier = Modifier, ukuran: TextUnit = 13.5.sp, baris: Int = Int.MAX_VALUE) =
    Text(t, modifier, color = P.redup, fontSize = ukuran, maxLines = baris, overflow = TextOverflow.Ellipsis, lineHeight = ukuran * 1.45f)

@Composable
fun Data(label: String, nilai: String?) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Redup(label, Modifier.width(96.dp))
        Teks(nilai?.takeIf { it.isNotBlank() } ?: "Belum diisi", Modifier.weight(1f), ukuran = 14.sp)
    }
}

@Composable
fun Kosong(ikon: ImageVector, judul: String, ket: String, tombol: String? = null, klik: () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().padding(4.dp, 28.dp).masuk()) {
        Icon(ikon, null, Modifier.size(36.dp), P.samar)
        Text(judul, Modifier.padding(top = 12.dp), color = P.teks, fontSize = 24.sp, fontWeight = FontWeight.Medium)
        Text(ket, Modifier.padding(top = 4.dp), color = P.redup, fontSize = 15.sp, lineHeight = 22.sp)
        if (tombol != null) { Spacer(Modifier.height(18.dp)); Tombol(tombol, klik = klik) }
    }
}

@Composable
fun Tanya(judul: String, isi: String, ya: String, bahaya: Boolean = false, tutup: () -> Unit, lanjut: () -> Unit) {
    AlertDialog(tutup, containerColor = P.kartu, shape = Sudut,
        title = { Text(judul, color = P.teks, fontSize = 19.sp, fontWeight = FontWeight.SemiBold) }, text = { Text(isi, color = P.redup, fontSize = 15.sp, lineHeight = 21.sp) },
        confirmButton = { TextButton({ tutup(); lanjut() }) { Text(ya, color = if (bahaya) P.bahaya else P.aksenTeks, fontWeight = FontWeight.SemiBold) } },
        dismissButton = { TextButton(tutup) { Text("Batal", color = P.redup) } })
}

@Composable
fun Avatar(nama: String?, ukuran: Dp, fotoId: String? = null) {
    Box(Modifier.size(ukuran).clip(CircleShape).background(P.garis), Alignment.Center) {
        Text((nama ?: "?").split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase() }, color = P.teks, fontWeight = FontWeight.SemiBold, fontSize = (ukuran.value * 0.36f).sp)
        if (fotoId != null) Foto(fotoId, "Foto profil", Modifier.fillMaxSize())
    }
}

private var pemuatFoto: ImageLoader? = null

/** Foto dari server; klien HTTP yang sama menyertakan token. */
@Composable
fun Foto(id: String, ket: String, modifier: Modifier) {
    val c = LocalContext.current.applicationContext
    val pemuat = pemuatFoto ?: ImageLoader.Builder(c).okHttpClient(Api.klien).crossfade(true).diskCache(null).build().also { pemuatFoto = it }
    AsyncImage(Api.alamatBerkas(id), ket, pemuat, modifier, contentScale = ContentScale.Crop)
}
