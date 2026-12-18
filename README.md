<div align="center">

<img src="assets/Resik.png" width="132" height="132" alt="Resik Logo">

# Resik — Bank Sampah Digital

**Platform digital pengelolaan sampah yang menghubungkan masyarakat dengan bank sampah secara transparan dan real-time**

[![Release](https://img.shields.io/github/v/release/unkronnn/Resik?style=for-the-badge&label=Latest%20Release&color=006FEE)](https://github.com/unkronnn/Resik/releases/latest)
[![Tests](https://img.shields.io/badge/JUnit%205-55%2F55%20Passed-16A34A?style=for-the-badge)](#-pengujian-otomatis--integritas-transaksi)
[![License](https://img.shields.io/badge/License-MIT-18181B?style=for-the-badge)](LICENSE)
[![Platform](https://img.shields.io/badge/Platform-Windows%20%7C%20macOS%20%7C%20Android-2563EB?style=for-the-badge)](#-download-rilis-terbaru-v384)
[![Backend](https://img.shields.io/badge/Backend-Spring%20Boot%203.2.5-6DB33F?style=for-the-badge)](#-tech-stack)
[![Database](https://img.shields.io/badge/Database-PostgreSQL%2016-336791?style=for-the-badge)](#-tech-stack)

</div>

---

## Tentang Resik

**Resik** (*Resik = Bersih*) adalah ekosistem **Bank Sampah Digital** berbasis ekosistem Java profesional (`Spring Boot` + `JavaFX` + `Kotlin/Jetpack Compose`) yang dibangun untuk mengatasi dua permasalahan utama pengelolaan sampah:

1. **Minimnya edukasi pemilahan sampah** — masyarakat belum memahami kategori sampah dan nilai ekonomisnya per kilogram.
2. **Belum terintegrasinya pencatatan bank sampah** — pencatatan setoran, penimbangan, pembayaran saldo, dan pelaporan periode masih manual.

Resik menghubungkan masyarakat sebagai penyetor sampah dengan pengelola bank sampah sebagai verifikator, sehingga seluruh siklus — mulai dari permintaan penjemputan, penimbangan aktual, pembayaran saldo dompet digital, hingga ekspor laporan periode CSV & PDF — tercatat secara digital dan konsisten.

### Tiga Pilar Resik

| Pilar | Deskripsi |
| :--- | :--- |
| **Edukasi** | Panduan pemilahan 4 kategori sampah (`Organik`, `Anorganik`, `B3`, `Residu`) lengkap dengan tarif per kg |
| **Transparansi** | Riwayat transaksi real-time, buku besar dompet digital, audit log, dan ekspor laporan resmi CSV/PDF |
| **Insentif** | Pembayaran langsung ke dompet digital, poin loyalitas, dan podium leaderboard kontributor |

---

## Galeri Antarmuka Aplikasi (`v3.8.4`)

Seluruh tangkapan layar berikut diambil langsung dari build **Resik Desktop Admin `v3.8.4`** yang terhubung ke server produksi VPS (`http://43.157.243.87:8081/api`).

### 1. Layar Masuk, Dashboard Analitik & Responsivitas Layar

<table>
  <tr>
    <td width="50%">
      <img src="docs/screenshots/desktop-login.png" alt="Login Resik Desktop v3.8.4" width="100%" />
      <p align="center"><strong>Login (`LoginView v3.8.4`)</strong> — Frameless 44px titlebar, indikator <code>VPS Live</code>, &amp; mode Gelap/Terang</p>
    </td>
    <td width="50%">
      <img src="docs/screenshots/desktop-dashboard.png" alt="Dashboard Analitik Dark Mode" width="100%" />
      <p align="center"><strong>Dashboard Analitik (Mode Gelap)</strong> — KPI sparkline, <code>SmoothAreaChart</code> interaktif, &amp; aktivitas terbaru</p>
    </td>
  </tr>
  <tr>
    <td width="50%">
      <img src="docs/screenshots/desktop-dashboard-light.png" alt="Dashboard Analitik Light Mode" width="100%" />
      <p align="center"><strong>Dashboard Analitik (Mode Terang)</strong> — Pergantian tema live real-time tanpa restart aplikasi</p>
    </td>
    <td width="50%">
      <img src="docs/screenshots/desktop-responsive.png" alt="Tata Letak Responsif Compact 900x680" width="100%" />
      <p align="center"><strong>Responsif Compact (<code>900×680</code>)</strong> — Auto-collapse sidebar 68px &amp; grid KPI 2×2 adaptif</p>
    </td>
  </tr>
</table>

### 2. Laporan Periode, Filter `YYYY-MM-DD` & Ekspor CSV / PDF (Sub-CPMK0845)

<table>
  <tr>
    <td width="50%">
      <img src="docs/screenshots/desktop-laporan.png" alt="Laporan Periode Semua Data" width="100%" />
      <p align="center"><strong>Laporan Periode (Semua Data)</strong> — Strip KPI 4 kolom, grafik kategori, diagram Donut, &amp; tombol CSV/PDF</p>
    </td>
    <td width="50%">
      <img src="docs/screenshots/desktop-laporan-filtered.png" alt="Laporan Filter Aktif YYYY-MM-DD" width="100%" />
      <p align="center"><strong>Filter Aktif ISO <code>YYYY-MM-DD</code></strong> — Rentang <code>2026-10-19 s.d. 2026-10-22</code> via <code>TransaksiDAO</code> &amp; <code>LaporanService</code></p>
    </td>
  </tr>
  <tr>
    <td width="50%">
      <img src="docs/screenshots/desktop-laporan-light.png" alt="Laporan Periode Mode Terang" width="100%" />
      <p align="center"><strong>Laporan Periode (Mode Terang)</strong> — Kontras tinggi untuk presentasi dan pelaporan</p>
    </td>
    <td width="50%">
      <img src="docs/screenshots/desktop-penjemputan.png" alt="Manajemen Penjemputan" width="100%" />
      <p align="center"><strong>Manajemen Penjemputan (<code>PenjemputanPanel</code>)</strong> — Pencarian, filter status pill, &amp; kontrol operasional</p>
    </td>
  </tr>
</table>

### 3. Panel Operasional, Keuangan & Master Data Live VPS

<table>
  <tr>
    <td width="50%">
      <img src="docs/screenshots/desktop-sampah.png" alt="Katalog Data Sampah Live VPS" width="100%" />
      <p align="center"><strong>Data Sampah (<code>SampahPanel</code>)</strong> — Katalog tarif per kg &amp; filter 4 kategori langsung dari PostgreSQL VPS</p>
    </td>
    <td width="50%">
      <img src="docs/screenshots/desktop-chat.png" alt="Chat Client WebSocket Real-Time" width="100%" />
      <p align="center"><strong>Chat Client (<code>ChatPanel</code>)</strong> — Komunikasi real-time WebSocket + REST dengan status baca</p>
    </td>
  </tr>
  <tr>
    <td width="50%">
      <img src="docs/screenshots/desktop-dompet.png" alt="Dompet Digital Live VPS" width="100%" />
      <p align="center"><strong>Dompet Digital (<code>DompetPanel</code>)</strong> — Monitoring saldo &amp; poin reward akun masyarakat live VPS</p>
    </td>
    <td width="50%">
      <img src="docs/screenshots/desktop-leaderboard.png" alt="Leaderboard Kontribusi Top-3 Podium" width="100%" />
      <p align="center"><strong>Leaderboard Kontribusi</strong> — Kartu podium Top-3 &amp; peringkat kontributor per periode</p>
    </td>
  </tr>
  <tr>
    <td width="50%">
      <img src="docs/screenshots/desktop-users.png" alt="Manajemen User Live VPS" width="100%" />
      <p align="center"><strong>Manajemen User (<code>UsersLokasiPanel</code>)</strong> — Daftar akun terdaftar real-time di server VPS</p>
    </td>
    <td width="50%">
      <img src="docs/screenshots/desktop-lokasi.png" alt="Lokasi Bank Sampah Live VPS" width="100%" />
      <p align="center"><strong>Lokasi Bank Sampah</strong> — Data cabang tersinkronisasi antara aplikasi Android dan Desktop</p>
    </td>
  </tr>
</table>

---

## Fitur Utama

### Aplikasi Desktop Admin (`desktop-admin` — `v3.8.4`)

| Modul / Panel | Kelas Modular | Deskripsi Fitur |
| :--- | :--- | :--- |
| **Koordinator Workspace** | `DashboardView.java` (16 KB) | Frameless titlebar 44px, tombol ganti tema Gelap/Terang, sidebar responsif 240px↔68px, & router 14 rute |
| **Dashboard Analitik** | `ui/panels/DashboardOverviewPanel.java` | 4 kartu KPI dengan sparkline halus, grafik tren kubik monoton interaktif (`AnalyticsCharts`), & feed aktivitas |
| **Penjemputan & Timbangan** | `ui/panels/PenjemputanPanel.java` | CRUD penjemputan, jadwal, penugasan petugas, input timbangan aktual, verifikasi bayar, & void transaksi |
| **Laporan Periode & Ekspor** | `ui/panels/LaporanPanel.java` | Filter rentang tanggal ISO `YYYY-MM-DD`, grafik batang kategori, diagram Donut, serta ekspor **CSV (UTF-8 BOM)** & **PDF A4 (OpenPDF 1.3.30)** melalui `TransaksiDAO` & `LaporanService` |
| **Data Sampah & Edukasi** | `ui/panels/SampahPanel.java` | Manajemen katalog jenis sampah & harga/kg, artikel edukasi 4 kategori, dan monitoring stok sampah |
| **Dompet & Leaderboard** | `ui/panels/DompetPanel.java` | Monitoring saldo dompet digital per segmen, top-up admin, dan podium leaderboard Top-3 |
| **Chat Client Real-Time** | `ui/panels/ChatPanel.java` | Komunikasi dua arah dengan pengguna via WebSocket + REST dengan badge unread sinkron |
| **Users, Lokasi & Audit** | `ui/panels/UsersLokasiPanel.java` | Manajemen user VPS, lokasi bank sampah, verifikasi mitra bank, audit log, & profil admin |

### Aplikasi Mobile Masyarakat (`android-client`)

| Fitur | Deskripsi |
| :--- | :--- |
| **Registrasi & Login JWT** | Autentikasi berbasis peran (`MASYARAKAT`, `PETUGAS`, `ADMIN`) dengan BCrypt & token JWT |
| **Penjemputan Sampah** | Pilih kategori (`Organik`/`Anorganik`/`B3`/`Residu`), estimasi berat, tanggal, jadwal, & alamat GPS |
| **Dompet Digital & Riwayat** | Pantau saldo, poin reward, dan histori setoran secara real-time |
| **Edukasi, Lokasi & Leaderboard** | Panduan pemilahan sampah, peta lokasi bank sampah terdekat, dan peringkat kontribusi |
| **Chat Admin & Scan QR** | Chat langsung via WebSocket dan pemindaian QR Code untuk verifikasi penjemputan |

---

## Arsitektur Sistem & Modularitas

```text
┌──────────────────────┐        ┌──────────────────────────────────────────┐
│   Android Client     │        │        Desktop Admin (v3.8.4)            │
│ Kotlin · Compose M3  │        │ JavaFX 21 · OpenPDF 1.3.30 · ui/panels/* │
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
- **Pemecahan God View (`desktop-admin`):** `DashboardView.java` disusutkan **91%** dari ~185 KB (3.665 baris) menjadi koordinator ramping **16 KB (381 baris)** dengan 8 kelas panel terpisah di `com.resik.admin.ui.panels`.
- **Separation of Concerns (Sub-CPMK0845):** Filter & agregasi periode ditempatkan di `dao/TransaksiDAO.java`, sedangkan validasi tanggal serta pembuatan file CSV & PDF ditempatkan di `service/LaporanService.java` (terpisah penuh dari layer UI `LaporanPanel.java`).
- **Mode Live VPS Ketat:** `AppConfig.DEMO_MODE = false` menjamin seluruh data yang tampil saat demonstrasi berasal langsung dari database PostgreSQL VPS melalui `ApiService` tanpa fallback diam-diam ke `DummyData.java`.
- **OOP Inti:** *Inheritance* (`User` abstract → `Admin`, `Petugas`, `Masyarakat` dengan strategi `SINGLE_TABLE`), *Encapsulation*, *Polymorphism* (`getRole()`, state enum), serta relasi JPA `@OneToMany`, `@OneToOne`, `@ManyToOne`.

### Pengujian Otomatis & Integritas Transaksi
- Seluruh mutasi saldo dan poin reward pada `PenjemputanService.java` dan `DompetService.java` (dipanggil oleh `DompetController.java`) dibungkus `@Transactional` dengan penguncian baris basis data (`findByIdForUpdate`) dan pencegahan *double-credit*.
- Suite unit & integrasi **JUnit 5** lulus **55/55** (40 di `backend-api` + 15 di `desktop-admin`):
  - `backend-api`: `PenjemputanServiceTest` (12), `SampahServiceTest` (6), `ResikControllerBlackBoxTest` (6), `DompetServiceTest` (5), `AuthServiceTest` (4), `LaporanServiceTest` (4), `GlobalExceptionHandlerTest` (3)
  - `desktop-admin`: `LaporanServiceTest` (4), `TransaksiDAOTest` (3), `FormValidatorTest` (3), `AuthServiceTest` (3), `PasswordUtilTest` (2)

---

## Tech Stack

| Komponen | Teknologi |
| :--- | :--- |
| **Backend API** | Spring Boot 3.2.5, Java 17, PostgreSQL 16, Flyway, JWT (`jjwt 0.12.5`), BCrypt, JUnit 5 |
| **Desktop Admin** | Java 17, JavaFX 21, OpenPDF 1.3.30, Jackson, WebSocket Client, Maven Shade, `jpackage`, NSIS |
| **Android Client** | Kotlin, Jetpack Compose, Material 3, MVVM, Coroutines, Gradle |
| **Deployment & CI/CD** | Docker Compose pada VPS (`43.157.243.87:8081`) & GitHub Actions |

---

## Struktur Repositori

```text
Resik/
├── .github/workflows/            # CI/CD (deploy VPS & build Windows EXE)
├── backend-api/                  # Spring Boot 3.2.5 REST API + PostgreSQL + Flyway + JUnit 5 Tests
├── desktop-admin/                # JavaFX 21 Desktop Admin App (dao/, service/, ui/panels/, packaging/)
├── android-client/               # Kotlin + Jetpack Compose Android Client (Gradle)
├── assets/                       # Logo resmi (Resik, mark R, Universitas Harapan Bangsa)
├── docs/
│   ├── DEPLOY.md                 # Panduan deployment VPS & Docker Compose
│   ├── PRD-Bank-Sampah-Digital.md
│   ├── laporan/                  # Laporan PBO, Praktikum Pertemuan 12 & Evaluasi v3.8.4 (PDF)
│   ├── presentasi/               # Slide presentasi PBO (PDF)
│   ├── previews/                 # Interactive web preview (Desktop & Android)
│   ├── screenshots/              # 14 screenshot aktual antarmuka Desktop v3.8.4
│   ├── screenshots-pengujian/    # 10 bukti screenshot Sebelum & Sesudah perbaikan (RBAC & Bug Fix)
│   └── screenshots-pertemuan/    # Dokumentasi praktikum Pertemuan 9–12
├── scripts/deploy.sh             # Script deployment otomatis ke VPS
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

## Akun Demo (Production VPS)

| Role | Email | Password |
| :--- | :--- | :--- |
| **Admin** | `admin2@resik.id` | `admin123` |
| **Admin (Default V4)** | `admin@resik.id` | `admin123` |
| **Petugas / Kasir** | `petugas@resik.id` | `petugas123` |
| **Masyarakat** | `test@resik.id` | `test123` |

---

## Build & Pengujian dari Source

### Backend API & Unit Test (JUnit 5)
```bash
cd backend-api
./mvnw test                        # Menjalankan 40/40 unit test JUnit 5
./mvnw clean package -DskipTests   # Output: target/resik-api-1.0.0.jar
```

### Desktop Admin (Fat JAR & Windows Installer EXE)
```bash
cd desktop-admin
mvn test                           # Menjalankan 15/15 unit test JUnit 5 (Auth, RBAC, DAO, Laporan, Validator)
mvn clean package -DskipTests      # Output: target/resik-desktop-1.0.0.jar
# Packaging Windows EXE (jpackage + NSIS):
# Lihat instruksi header pada desktop-admin/packaging/resik-installer.nsi
```

### Android APK
```bash
cd android-client
./gradlew assembleRelease          # Output: app/build/outputs/apk/release/app-release.apk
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
