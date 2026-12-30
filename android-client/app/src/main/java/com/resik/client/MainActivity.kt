package com.resik.client

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.resik.client.data.Sesi
import com.resik.client.ui.*
import com.resik.client.ui.layar.*

class MainActivity : ComponentActivity() {
    private var tujuan by mutableStateOf<String?>(null)

    override fun onNewIntent(intent: android.content.Intent?) {
        super.onNewIntent(intent)
        rute(intent)?.let { tujuan = it }
    }

    /** Dari pemberitahuan, atau dari halaman selesai bayar (resik://dompet). Tautan lain diabaikan. */
    private fun rute(i: android.content.Intent?): String? = when {
        i?.getBooleanExtra(KabarHp.BUKA, false) == true -> "notifikasi"
        i?.data?.scheme == "resik" && i.data?.host == "dompet" -> "dompet"
        else -> null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Sesi.mulai(this)
        if (savedInstanceState == null) tujuan = rute(intent)
        enableEdgeToEdge()
        setContent {
            val gelap = when (Sesi.tema) { "GELAP" -> true; "TERANG" -> false; else -> isSystemInDarkTheme() }
            val tampilan = LocalView.current
            SideEffect { WindowCompat.getInsetsController(window, tampilan).isAppearanceLightNavigationBars = !gelap }
            val akun = Sesi.akun?.id
            LaunchedEffect(akun) { if (akun != null) KabarHp.pasang(this@MainActivity) else KabarHp.lepas(this@MainActivity) }
            TemaResik(gelap) { Aplikasi(tujuan = tujuan) { tujuan = null } }
        }
    }
}

private data class Tab(val rute: String, val nama: String, val ikon: ImageVector)

private val TAB_WARGA = listOf(
    Tab("beranda", "Beranda", Icons.Rounded.Home), Tab("riwayat", "Jemput", Icons.Rounded.LocalShipping),
    Tab("edukasi", "Edukasi", Icons.AutoMirrored.Rounded.MenuBook), Tab("profil", "Profil", Icons.Rounded.Person),
)
private val TAB_STAF = listOf(Tab("tugas", "Tugas", Icons.Rounded.LocalShipping), Tab("edukasi", "Edukasi", Icons.AutoMirrored.Rounded.MenuBook), Tab("profil", "Profil", Icons.Rounded.Person))

@Composable
fun Aplikasi(ruteAwal: String? = null, tujuan: String? = null, dibuka: () -> Unit = {}) {
    val akun = Sesi.akun
    val tab = when { akun == null || Sesi.wajibGanti -> emptyList(); akun.staf -> TAB_STAF; else -> TAB_WARGA }
    val awal = ruteAwal ?: when { akun == null -> if (Sesi.pesan != null) "masuk" else "sambutan"; Sesi.wajibGanti -> "sandi"; else -> tab.first().rute }
    val lingkup = rememberCoroutineScope()
    val kabar = remember { Kabar(lingkup, SnackbarHostState()) }
    key(akun?.id, Sesi.wajibGanti) {
        val nav = rememberNavigasi(akun?.id, awal)
        val penyimpan = rememberSaveableStateHolder()
        BackHandler(nav.tumpukan.size > 1 || (tab.isNotEmpty() && nav.puncak != "0|${tab.first().rute}")) {
            if (nav.tumpukan.size > 1) nav.kembali() else nav.tab(tab.first().rute)
        }
        val adaTab = tab.isNotEmpty() && nav.tumpukan.size == 1
        LaunchedEffect(tujuan) {
            if (tujuan == null) return@LaunchedEffect
            val kini = nav.puncak.substringAfter('|').replace("isisaldo", "dompet")
            if (tab.isNotEmpty() && kini != tujuan && !(tujuan == "dompet" && akun?.staf == true)) nav.buka(tujuan)
            dibuka()
        }
        CompositionLocalProvider(LocalNav provides nav, LocalKabar provides kabar) {
            Surface(Modifier.fillMaxSize(), color = P.kanvas, contentColor = P.teks) { Box {
                AnimatedContent(
                    nav.puncak, Modifier.fillMaxSize(),
                    transitionSpec = {
                        when (nav.gerak) {
                            Navigasi.Gerak.MASUK -> slideInHorizontally(spring(0.86f, 320f)) { it } togetherWith (slideOutHorizontally(spring(1f, 320f)) { -it / 4 } + fadeOut(tween(260)))
                            Navigasi.Gerak.KEMBALI -> ((slideInHorizontally(spring(1f, 320f)) { -it / 4 } + fadeIn(tween(200))) togetherWith slideOutHorizontally(spring(1f, 320f)) { it }).apply { targetContentZIndex = -1f }
                            Navigasi.Gerak.TAB -> fadeIn(tween(140)) togetherWith fadeOut(tween(90))
                        }
                    }, label = "layar",
                ) { entri -> penyimpan.SaveableStateProvider(entri) { Rute(entri.substringAfter('|')) } }
                AnimatedVisibility(adaTab, Modifier.align(Alignment.BottomCenter), enter = slideInVertically(spring(0.72f, 300f)) { it } + fadeIn(), exit = slideOutVertically(tween(200)) { it } + fadeOut()) {
                    BilahTab(tab, nav, akun?.staf == false)
                }
                SnackbarHost(kabar.host, Modifier.align(Alignment.BottomCenter).imePadding().navigationBarsPadding().padding(bottom = if (adaTab) 84.dp else 4.dp)) {
                    Snackbar(it, containerColor = Tinta, contentColor = Color.White, shape = Sudut)
                }
            } }
        }
    }
}

/** Pil putih mengambang. Tab aktif melebar menjadi pil hitam bernama, yang lain cukup ikon. */
@Composable
private fun BilahTab(tab: List<Tab>, nav: Navigasi, bisaMinta: Boolean) {
    val pilih = tab.indexOfFirst { it.rute == nav.puncak.substringAfter('|') }.coerceAtLeast(0)
    Row(Modifier.navigationBarsPadding().padding(TEPI, 10.dp).fillMaxWidth().shadow(14.dp, Pil, spotColor = Color.Black.copy(alpha = 0.35f)).clip(Pil).background(P.kartu).padding(7.dp), Arrangement.spacedBy(6.dp)) {
        tab.forEachIndexed { i, t ->
            val ya = i == pilih
            val lebar by animateFloatAsState(if (ya) 2.1f else 1f, spring(0.8f, 380f), label = "lebar")
            val latar by animateColorAsState(if (ya) Tinta else P.kartu2, tween(180), label = "latar")
            Row(Modifier.weight(lebar).height(52.dp).clip(Pil).background(if (ya && P.gelap) Lime else latar).selectable(ya, role = Role.Tab) { nav.tab(t.rute) }.semantics { contentDescription = t.nama }, Arrangement.Center, Alignment.CenterVertically) {
                val depan = if (!ya) P.teks else if (P.gelap) Tinta else Lime
                Icon(t.ikon, null, Modifier.size(23.dp), depan)
                AnimatedVisibility(ya, enter = fadeIn(tween(200, 80)) + expandHorizontally(), exit = fadeOut(tween(60)) + shrinkHorizontally()) { Text(t.nama, Modifier.padding(start = 7.dp), color = if (P.gelap) Tinta else Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false) }
            }
            if (bisaMinta && i == 1) Box(Modifier.size(52.dp).clip(CircleShape).background(Lime).clickable(role = Role.Button) { nav.buka("jemput") }, Alignment.Center) { Icon(Icons.Rounded.Add, "Minta penjemputan", Modifier.size(27.dp), Tinta) }
        }
    }
}
@Composable
private fun Rute(rute: String) {
    val nama = rute.substringBefore('/')
    val arg = rute.substringAfter('/', "")
    when (nama) {
        "sambutan" -> SambutanLayar()
        "masuk" -> MasukLayar()
        "daftar" -> DaftarLayar()
        "sandi" -> SandiLayar()
        "beranda" -> BerandaLayar()
        "riwayat" -> RiwayatLayar()
        "jemput" -> JemputLayar()
        "detail" -> DetailLayar(arg.toLong(), false)
        "berhasil" -> DetailLayar(arg.toLong(), true)
        "rutin" -> RutinLayar()
        "laporan" -> LaporanLayar()
        "peta" -> PetaLayar()
        "dompet" -> DompetLayar(false)
        "isisaldo" -> DompetLayar(true)
        "tarif" -> TarifLayar()
        "voucher" -> VoucherLayar()
        "peringkat" -> PeringkatLayar()
        "notifikasi" -> NotifikasiLayar()
        "chat" -> ChatLayar()
        "edukasi" -> EdukasiLayar()
        "artikel" -> ArtikelLayar(arg.toLong())
        "kuis" -> KuisLayar()
        "profil" -> ProfilLayar()
        "ubahprofil" -> UbahProfilLayar()
        "hapusakun" -> HapusAkunLayar()
        "tugas" -> TugasLayar()
        "timbang" -> TimbangLayar(arg.toLong())
    }
}
