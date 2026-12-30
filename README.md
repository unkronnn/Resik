<div align="center">

<img src="assets/Resik.png" width="132" height="132" alt="Resik Logo">

# Resik — Bank Sampah Digital

**Platform digital pengelolaan sampah yang menghubungkan masyarakat dengan bank sampah secara transparan dan real-time**

[![Release](https://img.shields.io/github/v/release/unkronnn/Resik?style=for-the-badge&label=Latest%20Release&color=006FEE)](https://github.com/unkronnn/Resik/releases/latest)
[![Tests](https://img.shields.io/badge/Tes%20otomatis-92-16A34A?style=for-the-badge)](#-pengujian-otomatis--integritas-transaksi)
[![License](https://img.shields.io/badge/License-MIT-18181B?style=for-the-badge)](LICENSE)
[![Platform](https://img.shields.io/badge/Platform-Windows%20%7C%20macOS%20%7C%20Android-2563EB?style=for-the-badge)](#-download-rilis-terbaru-v384)
[![Backend](https://img.shields.io/badge/Backend-Spring%20Boot%203.2.5-6DB33F?style=for-the-badge)](#-tech-stack)
[![Database](https://img.shields.io/badge/Database-PostgreSQL%2016-336791?style=for-the-badge)](#-tech-stack)

</div>

---

## Tentang Resik

**Resik** (*Resik = Bersih*) adalah ekosistem **Bank Sampah Digital** berbasis ekosistem Java profesional (`Spring Boot` + `JavaFX` + `Kotlin/Jetpack Compose`) yang dibangun untuk mengatasi dua permasalahan utama pengelolaan sampah:

1. **Minimnya edukasi pemilahan sampah** — masyarakat belum memahami kategori sampah dan biaya penanganannya per kilogram.
2. **Belum terintegrasinya pencatatan bank sampah** — pencatatan setoran, penimbangan, pembayaran warga, dan pelaporan periode masih manual.

Resik menghubungkan masyarakat sebagai penyetor sampah dengan pengelola bank sampah sebagai verifikator, sehingga seluruh siklus — mulai dari permintaan penjemputan, penimbangan aktual, pemotongan biaya dari saldo, hingga ekspor laporan periode CSV & PDF — tercatat secara digital dan konsisten.

### Tiga Pilar Resik

| Pilar | Deskripsi |
| :--- | :--- |
| **Edukasi** | Panduan pemilahan 4 kategori sampah (`Organik`, `Anorganik`, `B3`, `Residu`) lengkap dengan tarif per kg |
| **Transparansi** | Riwayat transaksi real-time, buku besar dompet digital, audit log, dan ekspor laporan resmi CSV/PDF |
| **Insentif** | Poin dari setiap setoran dan kuis, voucher hadiah, dan podium leaderboard kontributor |

---

## Galeri Antarmuka

Diambil dari kode terbaru dengan data contoh di server lokal. Tangkapan layar versi 3.8.4 tetap ada di [`docs/screenshots`](docs/screenshots).

### Desktop

| Beranda | Penjemputan |
| :---: | :---: |
| ![Beranda](docs/screenshots/terbaru/desktop-beranda.png) | ![Penjemputan](docs/screenshots/terbaru/desktop-penjemputan.png) |
| **Jadwal harian** | **Stok gudang** |
| ![Jadwal](docs/screenshots/terbaru/desktop-jadwal.png) | ![Stok](docs/screenshots/terbaru/desktop-stok.png) |
| **Dompet warga** | **Laporan, tema gelap** |
| ![Dompet](docs/screenshots/terbaru/desktop-dompet.png) | ![Laporan](docs/screenshots/terbaru/desktop-laporan-gelap.png) |
| **Pesan warga** | **Peringkat** |
| ![Pesan](docs/screenshots/terbaru/desktop-pesan.png) | ![Peringkat](docs/screenshots/terbaru/desktop-peringkat.png) |
| **Setoran langsung** | **Ulasan warga** |
| ![Setoran langsung](docs/screenshots/terbaru/desktop-setoran-langsung.png) | ![Ulasan](docs/screenshots/terbaru/desktop-ulasan.png) |

### Android

| Beranda | Permintaan jemput | Dompet | Voucher | Kuis pilah |
| :---: | :---: | :---: | :---: | :---: |
| ![Beranda](docs/screenshots/terbaru/android-beranda.png) | ![Jemput](docs/screenshots/terbaru/android-jemput.png) | ![Dompet](docs/screenshots/terbaru/android-dompet.png) | ![Voucher](docs/screenshots/terbaru/android-voucher.png) | ![Kuis](docs/screenshots/terbaru/android-kuis.png) |

| Isi saldo | Periksa timbangan | Jemput rutin | Laporan setoran |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/terbaru/android-isi-saldo.png" width="240" alt="Isi saldo"> | <img src="docs/screenshots/terbaru/android-periksa.png" width="240" alt="Periksa timbangan"> | <img src="docs/screenshots/terbaru/android-rutin.png" width="240" alt="Jemput rutin"> | <img src="docs/screenshots/terbaru/android-laporan.png" width="240" alt="Laporan setoran"> |

---

## Fitur Utama

### Desktop, untuk admin dan petugas

| Halaman | Yang bisa dilakukan |
| :--- | :--- |
| **Beranda** | Melihat stok gudang, daftar hal yang perlu ditindak, dan setoran 14 hari terakhir |
| **Penjemputan dan jadwal** | Menugaskan petugas, menimbang, memindai kode QR, membatalkan, dan melihat jadwal per minggu |
| **Setoran langsung** | Mencatat warga yang mengantar sampahnya sendiri ke unit; biayanya langsung dipotong dari saldo |
| **Ulasan warga** | Membaca nilai pelayanan dan menanggapi keberatan atas hasil timbang |
| **Stok gudang** | Mencatat penjualan ke pengepul dan melihat sisa stok serta hasil jual |
| **Dompet** | Memeriksa bukti transfer, menerima atau menolak isi saldo, mencatat setoran uang tunai dari petugas, mengatur rekening tujuan, dan menelusuri mutasi |
| **Voucher dan peringkat** | Mengatur penukaran poin dan melihat kontributor teratas |
| **Laporan** | Menyaring per periode dan unit, lalu mengekspor CSV atau PDF |
| **Pesan** | Membalas chat warga secara langsung |
| **Pengumuman** | Mengirim satu pesan ke semua warga atau petugas |
| **Pengguna dan audit** | Membuat akun petugas, menonaktifkan akun, mereset password, dan membaca catatan aktivitas |

### Android, untuk warga dan petugas

| Peran | Yang bisa dilakukan |
| :--- | :--- |
| **Warga** | Meminta penjemputan, menunjukkan kode QR, menggeser peta ke titik rumahnya, mengisi saldo lewat pembayaran online, transfer, atau tunai, menukar poin, chat dengan admin, belajar memilah lewat kuis, dan mencari unit di peta |
| **Warga, setelah ditimbang** | Memeriksa hasil timbang, memberi nilai, atau menyampaikan keberatan |
| **Warga, sehari-hari** | Mengatur jemput rutin tiap 1, 2, atau 4 minggu, mendapat paling banyak 2 poin kuis per hari, dan menyimpan laporan setoran sebagai PDF |
| **Notifikasi HP** | Kabar penjemputan, pengingat sehari sebelumnya, dan isi saldo yang diterima. Diperiksa sekitar tiap 15 menit tanpa Firebase, jadi bisa terlambat |
| **Petugas** | Mengambil tugas, memindai QR warga, menimbang, melampirkan foto bukti, dan menerima uang tunai yang langsung masuk ke saldo warga |
| **Akun** | Masuk dengan email, nomor WA, username, atau Google, dan menghapus akun sendiri |

Pembayaran online (Midtrans) dan masuk dengan Google baru tampil setelah pemilik server mengisi kuncinya. Caranya ada di [`docs/DEPLOY.md`](docs/DEPLOY.md).

### Keamanan

- Password disimpan dengan BCrypt, percobaan login dibatasi, dan token langsung tidak berlaku saat password diganti atau akun dinonaktifkan.
- Setiap pengguna hanya bisa membuka datanya sendiri. Aturan ini diuji lewat tes integrasi dengan PostgreSQL sungguhan.
- Token di Android dienkripsi dengan kunci dari Android Keystore, dan chat WebSocket mewajibkan token.
- Rahasia server dibaca dari `.env`, tidak ditulis di kode.
- Kabar pembayaran diperiksa tanda tangannya, lalu statusnya ditanyakan lagi ke Midtrans. Satu tagihan hanya bisa menambah saldo sekali, juga bila kabarnya datang bersamaan.
- Nomor WA belum diverifikasi lewat OTP. Nomor yang sudah dipakai akun lain tidak bisa dipakai untuk masuk.

---

## Arsitektur Sistem & Modularitas

```text
┌──────────────────────┐        ┌──────────────────────────────────────────┐
│   Android Client     │        │        Desktop Admin                     │
│ Kotlin · Compose M3  │        │ JavaFX 21 · OpenPDF 1.3.30 · halaman/*   │
└──────────┬───────────┘        └────────────────────┬─────────────────────┘
           │            HTTP / REST + WebSocket      │
           │               (JSON + JWT Auth)         │
           ▼                                         ▼
┌──────────────────────────────────────────────────────────────────────────┐
│                 Backend API — Spring Boot 3.2.5 (Java 17)                │
│     @Transactional + Pessimistic Row Lock · Port 8081 · 43.157.243.87    │
└────────────────────────────────────┬─────────────────────────────────────┘
                                     ▼
┌──────────────────────────────────────────────────────────────────────────┐
│                       PostgreSQL 16 (Docker · Flyway)                    │
└──────────────────────────────────────────────────────────────────────────┘
```

### Pemisahan Lapisan & Prinsip OOP
- **Satu kelas per halaman:** setiap halaman desktop ada di `com.resik.admin.ui.halaman`, sedangkan komponen, tabel, dan animasi bersama ada di `ui.design`.
- **Pemisahan tugas:** filter dan agregasi periode ada di `dao/TransaksiDAO.java`, validasi tanggal serta ekspor CSV dan PDF ada di `service/LaporanService.java`.
- **OOP Inti:** *Inheritance* (`User` abstract → `Admin`, `Petugas`, `Masyarakat` dengan strategi `SINGLE_TABLE`), *Encapsulation*, *Polymorphism* (`getRole()`, state enum), serta relasi JPA `@OneToMany`, `@OneToOne`, `@ManyToOne`.

### Pengujian Otomatis & Integritas Transaksi
- Seluruh mutasi saldo dan poin reward pada `PenjemputanService.java` dan `DompetService.java` (dipanggil oleh `DompetController.java`) dibungkus `@Transactional` dengan penguncian baris basis data (`findByIdForUpdate`) dan pencegahan tagihan ganda.
- Warga mengisi saldo lebih dulu. Pembayaran online masuk otomatis, transfer dan tunai dicocokkan orang, lalu biaya setoran dipotong saat ditimbang. Bila saldonya kurang, selisihnya dicatat minus dan harus dilunasi sebelum meminta jemput lagi.
- Tes otomatis: 69 di `backend-api` (termasuk 28 tes integrasi keamanan dan alur), 15 di `desktop-admin`, dan 8 di `android-client`.

---

## Tech Stack

| Komponen | Teknologi |
| :--- | :--- |
| **Backend API** | Spring Boot 3.2.5, Java 17, PostgreSQL 16, Flyway, JWT (`jjwt 0.12.5`), BCrypt, JUnit 5 |
| **Desktop Admin** | Java 17, JavaFX 21, OpenPDF 1.3.30, Jackson, WebSocket Client, Maven Shade, `jpackage`, NSIS |
| **Android Client** | Kotlin, Jetpack Compose, Material 3, OkHttp, Coroutines, Gradle |
| **Deployment & CI/CD** | Docker Compose pada VPS (`resik.unkronnn.my.id`) & GitHub Actions |

---

## Struktur Repositori

```text
Resik/
├── .github/workflows/            # CI/CD (deploy VPS & build Windows EXE)
├── backend-api/                  # Spring Boot 3.2.5 REST API + PostgreSQL + Flyway + JUnit 5 Tests
├── desktop-admin/                # JavaFX 21 Desktop Admin App (dao/, service/, ui/halaman/, packaging/)
├── android-client/               # Kotlin + Jetpack Compose Android Client (Gradle)
├── assets/                       # Logo resmi (Resik, mark R, Universitas Harapan Bangsa)
├── docs/
│   ├── DEPLOY.md                 # Panduan deployment VPS & Docker Compose
│   ├── PRD-Bank-Sampah-Digital.md
│   ├── laporan/                  # Laporan PBO, Praktikum Pertemuan 12 & Evaluasi v3.8.4 (PDF)
│   ├── presentasi/               # Slide presentasi PBO (PDF)
│   ├── previews/                 # android-preview.html: preview Android interaktif; desktop-preview.html: desain lama
│   ├── screenshots/              # Tangkapan layar; yang terbaru di terbaru/
│   ├── screenshots-pengujian/    # 10 bukti screenshot Sebelum & Sesudah perbaikan (RBAC & Bug Fix)
│   └── screenshots-pertemuan/    # Dokumentasi praktikum Pertemuan 9–12
├── scripts/                      # deploy.sh, cadangkan.sh (cadangan database), buat-kunci-rilis.ps1
├── Caddyfile                     # HTTPS otomatis, menyala bila diaktifkan di .env
├── Dockerfile & docker-compose.yml
├── .gitignore                    # Mengabaikan *.dmg, *.exe, *.msi, *.apk, *.jar agar repo ringan
└── README.md
```

---

## Dokumentasi & Laporan PDF

- [**Laporan Pengujian, Auth/RBAC & Perbaikan Bug (6 Hal. PDF)**](docs/laporan/Laporan-Pengujian-Resik-PBO.pdf) | [**Versi Tabel Markdown**](docs/laporan/Laporan-Pengujian-Resik-PBO.md)
- [**Laporan Tindak Lanjut Evaluasi Bimbingan & Rilis v3.8.4 (8 Hal. PDF)**](docs/laporan/Laporan-Evaluasi-Bimbingan-v3.8.4-Resik-PBO.pdf)
- [**Laporan Praktikum Pertemuan 12 — Ekspor CSV/PDF & Analitik (6 Hal. PDF)**](docs/laporan/Laporan-Praktikum-Pertemuan-12-Resik-PBO.pdf)
- [**Laporan Utama Proyek Resik PBO (PDF)**](docs/laporan/Laporan-Resik-PBO.pdf)
- [**Product Requirements Document (PRD)**](docs/PRD-Bank-Sampah-Digital.md)

---

## Download Rilis Terbaru (`v3.8.4`)

| Platform | File | Ukuran | Kebutuhan Sistem |
| :--- | :--- | :--- | :--- |
| **Windows (Installer)** | `Resik-Admin-Setup-v3.8.4.exe` | 38,20 MB | Windows 10/11 (x64), bundle **JRE 17 + OpenJFX 21 + OpenPDF 1.3.30** (tanpa install Java) |
| **Desktop (Fat JAR)** | `Resik-Admin-v3.8.4.jar` | 13,77 MB | Windows / macOS / Linux dengan Java 17+ (`java -jar Resik-Admin-v3.8.4.jar`) |
| **Android (APK)** | `Resik-Android-v3.8.1.apk` | 12,36 MB | Android 7.0+ (API 24–34, signed release APK) |
| **Backend API** | Build dari `backend-api/` atau Docker | — | Java 17+, PostgreSQL 16, Docker Compose |

> Seluruh binary release (`.exe`, `.jar`, `.apk`) didistribusikan secara eksklusif melalui [**GitHub Releases**](https://github.com/unkronnn/Resik/releases/latest) dan tidak di-commit ke cabang kode sumber `main`.

---

## Mencoba di komputer sendiri

Perintah ini menyalakan API di `http://127.0.0.1:8081/api` dengan database sementara dan data contoh. Tidak perlu memasang PostgreSQL. Pembayaran online di sana memakai Midtrans tiruan, tanpa uang sungguhan. Akun contohnya ada di [`ServerLokal.java`](backend-api/src/test/java/com/resik/api/lokal/ServerLokal.java) dan hanya berlaku di sana.

```bash
cd backend-api
mvn test-compile exec:java
```

Lalu jalankan desktop dengan `RESIK_API_URL=http://127.0.0.1:8081/api`, atau bangun aplikasi Android dengan `./gradlew assembleDebug -PresikApiUrl=http://10.0.2.2:8081/api` untuk emulator.

---

## Build dan Tes

### Backend
```bash
cd backend-api
mvn test
mvn clean package -DskipTests      # target/resik-api-1.0.0.jar
```

### Desktop
```bash
cd desktop-admin
mvn test
mvn clean package -DskipTests      # target/resik-desktop-1.0.0.jar
```
Cara membuat installer Windows ada di kepala berkas `desktop-admin/packaging/resik-installer.nsi`.

### Android
Salin `keystore.properties.example` menjadi `keystore.properties` lalu isi kunci penandatanganan Anda. Skrip `scripts/buat-kunci-rilis.ps1` bisa membuatkan keduanya. Butuh Android SDK 36. Tanpa berkas itu, APK rilis keluar tanpa tanda tangan dan tidak bisa dipasang.
```bash
cd android-client
./gradlew testDebugUnitTest assembleRelease
```

---

## Tim Pengembang

**Universitas Harapan Bangsa — Program Studi S1 Informatika**

| Nama | NIM | Peran |
| :--- | :--- | :--- |
| **Syukron Maulana** | `250111032` | Ketua Kelompok — Full-Stack Developer (Backend, Android, Desktop, Deployment) |
| **Muhamad Dafa Nuruzzufar Al Mubarok** | `250111018` | Anggota — Dokumentasi & Penyusunan Laporan |
| **Riri Syafala Ghofaro Jamal** | `250111027` | Anggota — Review Dokumentasi & Pengujian Aplikasi |
| **Zain Ghathfaan Kiesa** | `250111035` | Anggota — Quality Assurance & Presentasi |

**Kontak:** `s.ssyukronmaulana@gmail.com`

---

## License

MIT License — bebas digunakan untuk keperluan edukasi dan non-komersial.

<div align="center">

**Resik — Bersihkan Bumi, Mulai dari Sampahmu**

</div>
