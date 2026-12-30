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
import com.resik.client.ui.*
@Composable
fun SambutanLayar() {
    val nav = LocalNav.current
    IkonStatus(true)
    Column(Modifier.fillMaxSize().background(Tinta).statusBarsPadding().navigationBarsPadding().padding(24.dp)) {
        Text("Resik", Modifier.masuk(0), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Medium)
        Pemilahan(Modifier.fillMaxWidth().weight(1f).clipToBounds())
        Spacer(Modifier.height(28.dp))
        Text("Pilah di rumah,\nkami yang jemput.", Modifier.masuk(1), color = Color.White, fontSize = 36.sp, lineHeight = 42.sp, fontWeight = FontWeight.Medium)
        Text("Isi saldo sekali, lalu biaya tiap setoran dipotong sesuai timbangan.", Modifier.masuk(2).padding(top = 10.dp, bottom = 24.dp), color = Color.White, fontSize = 17.sp, lineHeight = 24.sp)
        Box(Modifier.masuk(3).fillMaxWidth().clip(Sudut).background(Lime).clickable { nav.buka("daftar") }.padding(16.dp), Alignment.Center) { Text("Buat akun", color = Tinta, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
        Box(Modifier.masuk(4).fillMaxWidth().padding(top = 6.dp).clip(Sudut).clickable { nav.buka("masuk") }.padding(16.dp), Alignment.Center) { Text("Saya sudah punya akun", color = Color.White, fontSize = 16.sp) }
    }
}

@Composable
private fun Peringatan(teks: String?) {
    AnimatedVisibility(teks != null, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
        val t = remember { mutableStateOf("") }
        if (teks != null) t.value = teks
        Text(t.value, Modifier.fillMaxWidth(), color = P.bahaya, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CatatanKoneksi() {
    if (!Api.terenkripsi) Redup("Koneksi ke server belum terenkripsi. Hindari masuk lewat Wi-Fi umum.", ukuran = 12.5.sp)
}

private fun rapikanUsername(s: String) = s.lowercase(java.util.Locale.ROOT).filter { it in 'a'..'z' || it in '0'..'9' || it == '.' || it == '_' }

private fun emailSah(s: String) = android.util.Patterns.EMAIL_ADDRESS.matcher(s.trim()).matches()

/** Tombol Google hanya muncul bila server sudah punya Client ID. */
@Composable
private fun TombolGoogle(aksi: Aksi, galat: (String?) -> Unit) {
    val c = LocalContext.current
    val id = rememberMuat("pengaturan") { Api.ambil<Pengaturan>("/pengaturan/publik") }.data?.googleClientId.orEmpty()
    if (id.isNotEmpty()) Column(Modifier.masuk()) {
        Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { HorizontalDivider(Modifier.weight(1f), color = P.garis); Redup("atau", Modifier.padding(horizontal = 12.dp)); HorizontalDivider(Modifier.weight(1f), color = P.garis) }
        Spacer(Modifier.height(8.dp))
        Tombol("Masuk dengan Google", Modifier.fillMaxWidth(), Jenis.KEDUA, aktif = !aksi.sibuk) {
            galat(null)
            aksi.jalan(gagal = { galat(it) }) { Sesi.masuk(Api.kirim("POST", "/auth/google", mapOf("idToken" to MasukGoogle.token(c, id)))) }
        }
    }
}

@Composable
fun MasukLayar() {
    val nav = LocalNav.current
    val aksi = rememberAksi()
    var email by rememberSaveable { mutableStateOf("") }
    var sandi by remember { mutableStateOf("") }
    var galat by remember { mutableStateOf(Sesi.pesan) }
    var lupa by rememberSaveable { mutableStateOf(false) }
    val kirim = {
        galat = when { email.isBlank() -> "Tulis email, nomor WA, atau username Anda."; sandi.isEmpty() -> "Tulis password Anda."; else -> null }
        if (galat == null) aksi.jalan(gagal = { galat = it }) { Sesi.masuk(Api.kirim("POST", "/auth/login", mapOf("email" to email.trim(), "password" to sandi))) }
    }
    Layar("Masuk", kembali = nav.tumpukan.size > 1) {
        item { Isian("Email, nomor WA, atau username", email, { email = it }, Modifier.masuk(0), KeyboardType.Email) }
        item { Isian("Password", sandi, { sandi = it }, Modifier.masuk(1), KeyboardType.Password, aksi = KeyboardActions(onDone = { kirim() })) }
        item { Peringatan(galat) }
        item { Tombol("Masuk", Modifier.fillMaxWidth().masuk(2), sibuk = aksi.sibuk) { kirim() } }
        item { TombolGoogle(aksi) { galat = it } }
        item { Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { TextButton({ lupa = true }) { Text("Lupa password") }; TextButton({ nav.ganti("daftar") }) { Text("Buat akun") } } }
        item { CatatanKoneksi() }
    }
    if (lupa) {
        var e by rememberSaveable { mutableStateOf(email) }
        val kabar = rememberAksi()
        AlertDialog({ lupa = false }, containerColor = P.kartu, title = { Text("Lupa password") },
            text = { Column { Redup("Admin bank sampah akan menerima permintaan Anda dan memberi password sementara lewat telepon atau langsung di unit."); Spacer(Modifier.height(12.dp)); Isian("Email, nomor WA, atau username", e, { e = it }, jenis = KeyboardType.Email) } },
            confirmButton = { TextButton({ kabar.jalan("Permintaan terkirim ke admin.") { Api.teks("POST", "/auth/lupa-password", mapOf("email" to e.trim())); lupa = false } }, enabled = e.isNotBlank() && !kabar.sibuk) { Text("Kirim permintaan") } },
            dismissButton = { TextButton({ lupa = false }) { Text("Batal") } })
    }
}

@Composable
fun DaftarLayar() {
    val nav = LocalNav.current
    val aksi = rememberAksi()
    var nama by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var telp by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var alamat by rememberSaveable { mutableStateOf("") }
    var sandi by remember { mutableStateOf("") }
    var galat by remember { mutableStateOf<String?>(null) }
    Layar("Buat akun") {
        item { Isian("Nama lengkap", nama, { nama = it }, Modifier.masuk(0), maks = 100) }
        item { Isian("Email", email, { email = it }, Modifier.masuk(1), KeyboardType.Email, maks = 150) }
        item { Isian("Nomor WA", telp, { telp = it }, Modifier.masuk(2), KeyboardType.Phone, bantuan = "Untuk masuk, dan dihubungi petugas saat menjemput.", maks = 20) }
        item { Isian("Username (boleh kosong)", username, { username = rapikanUsername(it) }, Modifier.masuk(3), bantuan = "Cara masuk yang mudah diingat, misalnya rina.marlina", maks = 30) }
        item { Isian("Alamat rumah", alamat, { alamat = it }, Modifier.masuk(3), baris = 2) }
        item { Isian("Password", sandi, { sandi = it }, Modifier.masuk(4), KeyboardType.Password, bantuan = "Minimal 8 karakter.", maks = 72) }
        item { Peringatan(galat) }
        item {
            Tombol("Buat akun", Modifier.fillMaxWidth().masuk(5), sibuk = aksi.sibuk) {
                galat = when {
                    nama.isBlank() -> "Tulis nama Anda."
                    !emailSah(email) -> "Tulis alamat email yang benar."
                    sandi.length < 8 -> "Password minimal 8 karakter."
                    else -> null
                }
                if (galat == null) aksi.jalan(gagal = { galat = it }) {
                    Sesi.masuk(Api.kirim("POST", "/auth/register", mapOf("nama" to nama.trim(), "email" to email.trim(), "noTelp" to telp.trim(), "username" to username, "alamat" to alamat.trim(), "password" to sandi)))
                }
            }
        }
        item { TombolGoogle(aksi) { galat = it } }
        item { TextButton({ nav.ganti("masuk") }) { Text("Sudah punya akun? Masuk") } }
        item { CatatanKoneksi() }
    }
}

@Composable
fun SandiLayar() {
    val nav = LocalNav.current
    val aksi = rememberAksi()
    val kabar = LocalKabar.current
    val wajib = Sesi.wajibGanti
    // Akun yang dibuat lewat Google belum punya password lama untuk ditanyakan.
    val pertama = !wajib && rememberMuat("profil") { Api.ambil<Pengguna>("/profil") }.data?.tanpaPassword == true
    var lama by remember { mutableStateOf("") }
    var baru by remember { mutableStateOf("") }
    var ulang by remember { mutableStateOf("") }
    var galat by remember { mutableStateOf<String?>(null) }
    Layar(if (pertama) "Buat password" else "Ganti password", kembali = !wajib) {
        item { Redup(if (wajib) "Akun ini masih memakai password sementara. Buat password sendiri sebelum melanjutkan." else "Perangkat lain yang memakai akun ini akan keluar otomatis.", ukuran = 15.sp) }
        if (!pertama) item { Isian("Password sekarang", lama, { lama = it }, jenis = KeyboardType.Password) }
        item { Isian("Password baru", baru, { baru = it }, jenis = KeyboardType.Password, bantuan = "Minimal 8 karakter.", maks = 72) }
        item { Isian("Ulangi password baru", ulang, { ulang = it }, jenis = KeyboardType.Password, maks = 72) }
        item { Peringatan(galat) }
        item {
            Tombol(if (pertama) "Simpan password" else "Ganti password", Modifier.fillMaxWidth(), sibuk = aksi.sibuk) {
                galat = when { baru.length < 8 -> "Password baru minimal 8 karakter."; baru != ulang -> "Password baru dan pengulangannya tidak sama."; else -> null }
                if (galat == null) aksi.jalan(gagal = { galat = it }) {
                    val j = Api.kirim<JawabanMasuk>("PUT", "/profil/password", mapOf("passwordLama" to lama, "passwordBaru" to baru))
                    if (!wajib) nav.kembali()
                    kabar.tampil(if (pertama) "Password tersimpan." else "Password berhasil diganti.")
                    Sesi.masuk(j)
                }
            }
        }
        if (wajib) item { TextButton({ Sesi.keluar() }) { Text("Keluar dari akun ini") } }
    }
}

@Composable
fun ProfilLayar() {
    val nav = LocalNav.current
    val m = rememberMuat("profil") { Api.ambil<Pengguna>("/profil") }
    val kabar = LocalKabar.current
    val d = rememberMuat("dampak") { Api.ambil<Dampak>("/laporan/lingkungan") }
    val atur = rememberMuat("pengaturan") { Api.ambil<Pengaturan>("/pengaturan/publik") }
    val aksi = rememberAksi()
    val c = LocalContext.current
    var keluar by remember { mutableStateOf(false) }
    var google by remember { mutableStateOf<Pengguna?>(null) }
    val staf = Sesi.akun?.staf == true
    Layar("Profil", kembali = false) {
        dari(m) { p ->
            item {
                Kartu(Modifier.masuk(0)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(p.nama, 64.dp, p.fotoId)
                        Column(Modifier.padding(start = 16.dp).weight(1f)) { Teks(p.nama.orEmpty(), tebal = true, ukuran = 19.sp); Redup(p.email.orEmpty()) }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (!p.username.isNullOrBlank()) Data("Username", p.username)
                    Data("Nomor WA", p.noTelp); Data("Alamat", p.alamat)
                    if (staf) { Data("Shift", Format.rapi(p.shift)); Data("Area tugas", p.areaTugas) }
                }
            }
            item {
                Kartu(Modifier.masuk(1), jarak = 18.dp) {
                    Menu(Icons.Rounded.Edit, "Ubah profil dan foto") { nav.buka("ubahprofil") }
                    Menu(Icons.Rounded.Lock, if (p.tanpaPassword) "Buat password" else "Ganti password") { nav.buka("sandi") }
                    if (atur.data?.googleClientId.orEmpty().isNotEmpty()) Menu(Icons.Rounded.Link, if (p.googleTerhubung) "Putuskan akun Google" else "Hubungkan akun Google") { google = p }
                    if (!staf) {
                        Menu(Icons.Rounded.EventRepeat, "Jemput rutin") { nav.buka("rutin") }
                        Menu(Icons.Rounded.PictureAsPdf, "Laporan setoran") { nav.buka("laporan") }
                        Menu(Icons.Rounded.AccountBalanceWallet, "Dompet") { nav.buka("dompet") }
                        Menu(Icons.Rounded.CardGiftcard, "Voucher saya") { nav.buka("voucher") }
                        Menu(Icons.AutoMirrored.Rounded.Chat, "Hubungi admin") { nav.buka("chat") }
                    }
                    Menu(Icons.Rounded.Notifications, "Pemberitahuan") { nav.buka("notifikasi") }
                }
            }
        }
        item {
            Kartu(Modifier.masuk(2)) {
                Teks("Tema", tebal = true)
                Spacer(Modifier.height(10.dp))
                BarisPilihan(listOf("SISTEM" to "Ikut perangkat", "TERANG" to "Terang", "GELAP" to "Gelap"), Sesi.tema) { Sesi.gantiTema(it) }
            }
        }
        d.data?.let { x ->
            item {
                Kartu(Modifier.masuk(3)) {
                    Redup("Terkumpul bersama semua warga Resik", ukuran = 15.sp)
                    Angka(x.totalSampahKg, 36.sp, P.teks) { Format.kg(it) }
                    Redup("sampah terpilah, setara mencegah ${Format.kg(x.estimasiCO2Reduction)} CO2.", ukuran = 15.sp)
                }
            }
        }
        item { Tombol("Keluar", Modifier.fillMaxWidth(), Jenis.BAHAYA) { keluar = true } }
        item { Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Redup("Resik ${com.resik.client.BuildConfig.VERSION_NAME}", Modifier.weight(1f), 12.5.sp)
            TextButton({ bukaLuar(c, kabar, Api.dasar.removeSuffix("/api") + "/privasi") }) { Text("Privasi", color = P.redup) }
            if (!staf) TextButton({ nav.buka("hapusakun") }) { Text("Hapus akun", color = P.redup) }
        } }
    }
    google?.let { p ->
        if (p.googleTerhubung) Tanya("Putuskan akun Google?", "Setelah ini Anda masuk dengan password.", "Putuskan", true, { google = null }) { aksi.jalan("Akun Google diputus.") { Api.teks("DELETE", "/profil/google"); m.segarkan() } }
        else {
            var sandi by remember { mutableStateOf("") }
            AlertDialog({ google = null }, containerColor = P.kartu, shape = Sudut, title = { Text("Hubungkan akun Google") },
                text = { Column { Redup("Tulis password Resik Anda dulu, lalu pilih akun Google.", ukuran = 15.sp); Spacer(Modifier.height(12.dp)); Isian("Password", sandi, { sandi = it }, jenis = KeyboardType.Password) } },
                confirmButton = { TextButton({
                    aksi.jalan("Akun Google terhubung.") {
                        val t = MasukGoogle.token(c, atur.data?.googleClientId.orEmpty())
                        Api.teks("POST", "/profil/google", mapOf("idToken" to t, "password" to sandi)); google = null; m.segarkan()
                    }
                }, enabled = sandi.isNotEmpty() && !aksi.sibuk) { Text("Pilih akun Google") } },
                dismissButton = { TextButton({ google = null }) { Text("Batal") } })
        }
    }
    if (keluar) Tanya("Keluar dari akun?", "Anda perlu masuk lagi untuk memakai aplikasi ini.", "Keluar", true, { keluar = false }) { Sesi.keluar() }
}

@Composable
private fun Menu(ikon: ImageVector, teks: String, klik: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(Sudut).clickable(onClick = klik).padding(0.dp, 13.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(ikon, null, Modifier.size(22.dp), P.teks)
        Teks(teks, Modifier.padding(start = 14.dp).weight(1f))
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = P.samar)
    }
}

@Composable
fun UbahProfilLayar() {
    val nav = LocalNav.current
    val c = LocalContext.current
    val aksi = rememberAksi()
    val m = rememberMuat("profil") { Api.ambil<Pengguna>("/profil") }
    Layar("Ubah profil") {
        dari(m) { p ->
            item {
                var nama by rememberSaveable { mutableStateOf(p.nama.orEmpty()) }
                var telp by rememberSaveable { mutableStateOf(p.noTelp.orEmpty()) }
                var username by rememberSaveable { mutableStateOf(p.username.orEmpty()) }
                var alamat by rememberSaveable { mutableStateOf(p.alamat.orEmpty()) }
                var foto by rememberSaveable { mutableStateOf(p.fotoId) }
                val pilih = rememberPilihFoto { uri -> aksi.jalan { foto = Api.unggah(c, uri) } }
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Avatar(nama, 76.dp, foto); Spacer(Modifier.width(16.dp)); Tombol("Ganti foto", jenis = Jenis.KEDUA, sibuk = aksi.sibuk) { pilih() } }
                    Isian("Nama", nama, { nama = it }, maks = 100)
                    Isian("Username", username, { username = rapikanUsername(it) }, bantuan = "Bisa dipakai untuk masuk. Boleh kosong.", maks = 30)
                    Isian("Nomor WA", telp, { telp = it }, jenis = KeyboardType.Phone, bantuan = "Bisa dipakai untuk masuk.", maks = 20)
                    Isian("Alamat", alamat, { alamat = it }, baris = 2)
                    Tombol("Simpan", Modifier.fillMaxWidth(), aktif = nama.isNotBlank(), sibuk = aksi.sibuk) {
                        aksi.jalan("Profil tersimpan.") {
                            Api.teks("PUT", "/profil", mapOf("nama" to nama.trim(), "noTelp" to telp.trim(), "username" to username, "alamat" to alamat.trim(), "fotoId" to foto))
                            Sesi.gantiNama(nama.trim())
                            nav.kembali()
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HapusAkunLayar() {
    val c = LocalContext.current
    val aksi = rememberAksi()
    val m = rememberMuat("profil") { Api.ambil<Pengguna>("/profil") }
    val saldo = rememberMuat("saldo") { Api.ambil<Saldo>("/dompet/saldo") }
    val atur = rememberMuat("pengaturan") { Api.ambil<Pengaturan>("/pengaturan/publik") }
    var sandi by remember { mutableStateOf("") }
    var rekening by rememberSaveable { mutableStateOf("") }
    var galat by remember { mutableStateOf<String?>(null) }
    var tanya by remember { mutableStateOf(false) }
    Layar("Hapus akun") {
        dari(m) { p ->
            val sisa = saldo.data?.saldo ?: 0.0
            item { Teks("Nama, nomor, alamat, foto, pesan, dan jadwal rutin Anda dihapus. Poin dan voucher hangus. Ini tidak bisa dibatalkan.") }
            item { Redup("Berat setoran dan catatan uang tetap disimpan tanpa identitas Anda untuk pembukuan bank sampah.") }
            if (sisa > 0) item { Isian("Rekening untuk sisa saldo ${Format.rp(sisa)}", rekening, { rekening = it }, bantuan = "Bank, nomor, dan nama pemilik. Admin yang mentransfernya.") }
            if (!p.tanpaPassword) item { Isian("Password", sandi, { sandi = it }, jenis = KeyboardType.Password) }
            item { Peringatan(galat) }
            item { Tombol("Hapus akun saya", Modifier.fillMaxWidth(), Jenis.BAHAYA, aktif = saldo.data != null && (p.tanpaPassword || sandi.isNotEmpty()) && (sisa <= 0 || rekening.isNotBlank()), sibuk = aksi.sibuk) { galat = null; tanya = true } }
        }
    }
    if (tanya) Tanya("Hapus akun selamanya?", "Data Anda tidak bisa dikembalikan.", "Hapus akun", true, { tanya = false }) {
        aksi.jalan(gagal = { galat = it }) {
            val t = if (m.data?.tanpaPassword == true) MasukGoogle.token(c, atur.data?.googleClientId.orEmpty()) else null
            Api.teks("POST", "/profil/hapus", mapOf("password" to sandi, "idToken" to t, "rekening" to rekening.trim()))
            Sesi.keluar("Akun Anda sudah dihapus.")
        }
    }
}
