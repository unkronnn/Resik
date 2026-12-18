# Laporan Pengujian Singkat, Perbaikan Bug & Implementasi Auth/RBAC

**Universitas Harapan Bangsa** — Program Studi S1 Informatika · Fakultas Sains dan Teknologi · Pemrograman Berorientasi Objek (PBO)

| Identitas Proyek | Keterangan | Tim Pengembang (S1 Informatika) | NIM |
| :--- | :--- | :--- | :--- |
| **Nama Aplikasi** | Resik — Bank Sampah Digital (`v3.8.5`) | **Syukron Maulana** *(Ketua)* | `250111032` |
| **Repositori** | `https://github.com/unkronnn/Resik` | **Muhamad Dafa N. Al Mubarok** | `250111018` |
| **Dosen Pengampu 1** | Rian Ardianto, S.Kom., M.Kom. | **Riri Syafala Ghofaro Jamal** | `250111027` |
| **Dosen Pengampu 2** | Makmur Setianama, S.Kom., M.Kom. | **Zain Ghathfaan Kiesa** | `250111035` |
| **Tanggal Penyusunan** | 18 Desember 2026 | **Hasil Suite JUnit 5** | **55 / 55 Lulus** *(40 Backend + 15 Desktop)* |

---

## 1. Pemetaan Target Praktikum (Auth/RBAC & Risk-Based Testing)

| Modul Target (Slide) | Target Praktikum | Implementasi Aktual pada Proyek **Resik (`v3.8.5`)** | Status |
| :--- | :--- | :--- | :---: |
| **Tabel Pengguna & Akun Bawaan Ter-Hash** | Tabel pengguna + akun default ter-hash (`admin` & `kasir`) | Tabel `users` PostgreSQL + migrasi Flyway `V4__default_hashed_accounts.sql` menyemai akun `ADMIN` (`admin@resik.id`) & `PETUGAS` (`petugas@resik.id`) ber-hash **BCrypt**, ditambah akun seed PBKDF2 di `PenggunaDAO`. | **TERPENUHI** |
| **Utilitas, Model, DAO & Service Auth** | `util/PasswordUtil.java`, `model/Pengguna.java`, `dao/PenggunaDAO.java`, `service/AuthService.java` | Seluruh 4 kelas dibangun bersih di `desktop-admin` (`com.resik.admin.util/model/dao/service`) dengan PBKDF2-HMAC-SHA256 + constant-time verify & sinkronisasi JWT backend. | **TERPENUHI** |
| **Gerbang Login & Pembatasan Tombol Peran** | `FormLogin` + pembatasan tombol di `FormKasir` berdasarkan peran | `LoginView.java` terhubung ke `AuthService.login(...)`; `DashboardView.java` & seluruh panel (`SampahPanel`, `PenjemputanPanel`, `DompetPanel`, `UsersLokasiPanel`) mengunci tombol khusus `ADMIN` saat login sebagai `PETUGAS`, diperkuat `@PreAuthorize("hasRole('ADMIN')")` di REST API. | **TERPENUHI** |
| **Black-Box Testing** | Minimal **10–12 skenario** (*Happy Path*, *Negative Case*, *Boundary Value*) untuk CRUD, Transaksi, Void, CSV/PDF | **15 skenario Black-Box** teruji penuh (`BB-01` s.d. `BB-15`) mencakup autentikasi, RBAC, CRUD, penimbangan, dompet, void, serta laporan CSV/PDF. | **TERPENUHI (15/15)** |
| **White-Box Testing (JUnit 5)** | Minimal **3–5 metode uji** fokus *Branch*, *Loop*, *Exception/Rollback* | **55 metode uji JUnit 5** tersebar di 12 kelas uji (`40` backend + `15` desktop). | **TERPENUHI (55/55)** |
| **Bukti Perbaikan Bug & Anti-Crash** | Minimal **2 bug** (tampilkan *sebelum* & *sesudah*) + verifikasi **bebas crash** | **5 bug nyata + perbaikan RBAC tombol** lengkap dengan **10 screenshot asli JavaFX (Sebelum vs Sesudah)**, log kegagalan empiris, serta **0 unhandled exception / 0 HTTP 500**. | **TERPENUHI (0 Crash)** |

---

## 2. Arsitektur Autentikasi, Password Hashing & Matriks Pembatasan Tombol (RBAC)

| Modul / Fitur | Tombol / Aksi | Peran `ADMIN` | Peran `PETUGAS` (Kasir/Operator) | Penegakan Backend |
| :--- | :--- | :---: | :---: | :--- |
| **Data Sampah (`SampahPanel`)** | `+ Tambah Sampah`, `Edit`, `Hapus`, klik-ganda ubah tarif | **AKTIF** | **TERKUNCI** *(Read-Only + ikon gembok)* | `@PreAuthorize("hasRole('ADMIN')")` |
| **Edukasi Sampah (`SampahPanel`)** | `+ Upload Artikel`, `Edit`, `Hapus` | **AKTIF** | **TERKUNCI** | `@PreAuthorize("hasRole('ADMIN')")` |
| **Penjemputan (`PenjemputanPanel`)** | `+ Tambah`, `Tugaskan Petugas`, `Proses`, `Detail`, `Input Timbangan` | **AKTIF** | **AKTIF** *(operasional utama)* | `hasAnyRole('ADMIN', 'PETUGAS')` |
| **Penjemputan (`PenjemputanPanel`)** | **`Void / Batalkan`** *(reversal saldo & poin)* | **AKTIF** | **TERKUNCI** *(badge `Void Khusus Admin`)* | `@PreAuthorize("hasRole('ADMIN')")` |
| **Dompet Digital (`DompetPanel`)** | Monitoring Saldo & Leaderboard | **AKTIF** | **AKTIF** *(monitoring)* | `hasAnyRole('ADMIN', 'PETUGAS')` |
| **Dompet Digital (`DompetPanel`)** | **`Top-up`** *(kredit saldo manual)* | **AKTIF** | **TERKUNCI** *(badge `Top-up Khusus Admin`)* | `@PreAuthorize("hasRole('ADMIN')")` |
| **Lokasi Bank (`UsersLokasiPanel`)** | `+ Tambah Lokasi`, `Edit`, `Hapus`, Context Menu Hapus | **AKTIF** | **TERKUNCI** *(hanya `Detail` & `Refresh`)* | `@PreAuthorize("hasRole('ADMIN')")` |
| **Menu Sistem (`DashboardView`)** | `Manajemen User`, `Audit Log`, `Verifikasi & Approval`, `Bank Sampah` | **AKTIF** | **DISEMBUNYIKAN + ROUTE GUARD** | `@PreAuthorize("hasRole('ADMIN')")` |

---

## 3. Bukti Visual Screenshot Sebelum vs Sesudah Perbaikan

Seluruh tangkapan layar berikut direkam langsung dari aplikasi **Resik Desktop Admin** (`1280×800`) yang terhubung ke server produksi VPS (`http://43.157.243.87:8081/api`):

### A. Bukti Perbaikan BUG-02 — Klasifikasi Kategori `ANORGANIK` vs `ORGANIK` (`TransaksiDAO` & `LaporanPanel`)
- **Sebelum (`commit 34cc056`):** ![Sebelum BUG-02](../screenshots-pengujian/before-04-bug-anorganik-laporan.png) — 3 setoran `ANORGANIK` + 1 `ORGANIK` seluruhnya salah masuk ke **`Organik: 4 · 100%`** dan `Anorganik: 0` karena `"ANORGANIK".contains("ORGANIK") == true`.
- **Sesudah (`v3.8.5`):** ![Sesudah BUG-02](../screenshots-pengujian/after-06-laporan-anorganik-fixed.png) — Klasifikasi akurat **`Anorganik: 3 · 75%`** dan **`Organik: 1 · 25%`**.

### B. Bukti RBAC Pembatasan Tombol — Panel Data Sampah (`PETUGAS`)
- **Sebelum:** ![Sebelum RBAC Sampah](../screenshots-pengujian/before-01-petugas-sampah-no-rbac.png) — Peran `PETUGAS` masih dapat menekan `+ Tambah Sampah`, `Edit`, dan `Hapus`.
- **Sesudah:** ![Sesudah RBAC Sampah](../screenshots-pengujian/after-03-petugas-sampah-rbac.png) — Seluruh tombol mutasi tarif terkunci (`Icon.LOCK` + `setDisable(true)`) dengan badge `Mode Petugas · Read-Only`.

### C. Bukti RBAC Pembatasan Tombol — Panel Penjemputan (`Void / Batalkan`)
- **Sebelum:** ![Sebelum RBAC Void](../screenshots-pengujian/before-02-petugas-penjemputan-no-rbac.png) — Tombol `Void / Batalkan` masih terbuka bagi `PETUGAS`.
- **Sesudah:** ![Sesudah RBAC Void](../screenshots-pengujian/after-04-petugas-penjemputan-rbac.png) — Tombol operasional tetap aktif, sedangkan `Void / Batalkan` terkunci dengan badge `Void Khusus Admin`.

### D. Bukti RBAC Pembatasan Tombol — Panel Dompet Digital (`Top-up`)
- **Sebelum:** ![Sebelum RBAC Topup](../screenshots-pengujian/before-03-petugas-dompet-no-rbac.png) — Tombol `Top-up` pada setiap baris nasabah masih aktif untuk `PETUGAS`.
- **Sesudah:** ![Sesudah RBAC Topup](../screenshots-pengujian/after-05-petugas-dompet-rbac.png) — Seluruh tombol `Top-up` terkunci dengan badge `Top-up Khusus Admin`.

### E. Gerbang Masuk (`LoginView` v3.8.5) & Perbandingan Akses Penuh `ADMIN`
- **Gerbang Login (`FormLogin`):** ![FormLogin v3.8.5](../screenshots-pengujian/after-01-login-form.png)
- **Akses Penuh `ADMIN`:** ![Admin Full Access](../screenshots-pengujian/after-02-admin-sampah-full.png)

---

## 4. Tabel Pengujian Black-Box Testing (15 Skenario)

| ID | Modul / Fitur | Tipe Kasus | Skenario & Data Uji | Hasil Diharapkan | Hasil Aktual | Status |
| :--- | :--- | :--- | :--- | :--- | :--- | :---: |
| **BB-01** | Login (`LoginView` & `AuthService`) | *Happy Path* | Masuk sebagai `ADMIN` (`admin2@resik.id`) & `PETUGAS` (`petugas@resik.id`). | JWT diterbitkan, sesi tersimpan, menu & tombol mengikuti peran. | Login sukses untuk kedua peran, UI menyesuaikan otomatis. | **LULUS** |
| **BB-02** | Login (`LoginView` & `AuthService`) | *Negative Case* | Email kosong `""`, password kosong, password salah, atau akun `MASYARAKAT`. | Ditolak dengan pesan validasi/akses jelas tanpa crash. | Banner error tampil; API mengembalikan HTTP 400/401; `MASYARAKAT` ditolak. | **LULUS** |
| **BB-03** | CRUD Sampah (`SampahPanel` & `SampahService`) | *Happy Path* | Sebagai `ADMIN`: tambah `Botol PET` (`ANORGANIK`, Rp 3.500), edit ke Rp 2.000, hapus. | Data tersimpan, kategori uppercase, audit log tercatat. | Create, Update, Delete sukses + audit log (`SampahServiceTest`). | **LULUS** |
| **BB-04** | CRUD Sampah + RBAC | *Negative Case* | Nama kosong, kategori `"LAINNYA"`, harga `"dua ribu"`; login `PETUGAS` mencoba edit/hapus. | Input cacat ditolak `FormValidator`; tombol ubah/hapus terkunci & API 403 untuk `PETUGAS`. | Validasi menolak tanpa korup tabel; tombol terkunci & API menolak 403. | **LULUS** |
| **BB-05** | CRUD Sampah | *Boundary Value* | Tarif `hargaPerKg = 0` (Residu) vs `hargaPerKg = -1`. | `0` diterima; `-1` ditolak HTTP 400. | `0` tersimpan valid; `-1` ditolak (`SampahServiceTest`, `FormValidatorTest`). | **LULUS** |
| **BB-06** | CRUD Penjemputan | *Happy Path* | Buat penjemputan valid (`ORGANIK`, `5 kg`, `2026-12-18`) & tugaskan petugas. | Status `MENUNGGU` + QR unik → `DIJADWALKAN`. | QR `RESIK-*` terbuat & penugasan petugas sinkron. | **LULUS** |
| **BB-07** | CRUD Penjemputan | *Negative Case* | Alamat kosong, tanggal `"18-12-2026"` / `"2026-99-99"`, estimasi `"-2.5"`. | Seluruh input cacat ditolak tanpa substitusi diam-diam. | Dialog validasi & backend menolak tepat. | **LULUS** |
| **BB-08** | Transaksi & Timbangan | *Happy Path* | Timbang `4.0 kg` Plastik (Rp 2.500/kg) pada status `DIPROSES`. | Transaksi Rp 10.000, saldo +10.000, poin +10, status `SELESAI`, ledger `KREDIT`. | Seluruh mutasi atomik & sinkron (`PenjemputanServiceTest`). | **LULUS** |
| **BB-09** | Transaksi & Timbangan | *Boundary Value* | Berat `0` / `-3.5`, detail kosong, timbang ulang `SELESAI` vs batas `0.1 kg`. | `<= 0`, detail kosong, dan *double-credit* ditolak; `0.1 kg` diterima (`Rp 300`). | Pelanggaran ditolak; `0.1 kg` terhitung tepat Rp 300. | **LULUS** |
| **BB-10** | Dompet (Top-up & Tarik) + RBAC | *Boundary Value & Negative* | Tarik pas saldo (`15.000` → `0`); tarik berlebih (409); top-up `0`/`-50000`/`"abc"`; `PETUGAS` buka Dompet. | Tarik pas sukses; berlebih 409; non-positif/teks 400; `Top-up` terkunci bagi `PETUGAS`. | Seluruh aturan batas & RBAC terpenuhi (`DompetServiceTest`, `after-05`). | **LULUS** |
| **BB-11** | Void Transaksi | *Happy Path* | Sebagai `ADMIN`: void setoran `SELESAI` Rp 12.000 (saldo Rp 20.000, poin 25). | Status `DIBATALKAN`, transaksi `GAGAL`, saldo Rp 8.000, poin 13, ledger `REVERSAL`. | Reversal saldo/poin & audit `VOID` berjalan atomik. | **LULUS** |
| **BB-12** | Void Transaksi + RBAC | *Negative & Boundary* | Double-void, void saat saldo < transaksi, serta akses tombol `Void` oleh `PETUGAS`. | Double-void & saldo kurang ditolak 409; `Void` terkunci di GUI & 403 di API untuk `PETUGAS`. | State konsisten; tombol `Void` terkunci pada `after-04`. | **LULUS** |
| **BB-13** | Laporan & Filter | *Happy & Boundary* | Filter `2026-10-19 s.d. 2026-10-22`, batas 1 hari, dan klasifikasi 3 `ANORGANIK` + 1 `ORGANIK`. | Rentang inklusif akurat & `ANORGANIK` terpisah tepat dari `ORGANIK`. | `Anorganik: 3 (75%)`, `Organik: 1 (25%)` akurat (`after-06`, `TransaksiDAOTest`). | **LULUS** |
| **BB-14** | Ekspor CSV & PDF | *Negative Case* | Tanggal kosong, `"31-10-2026"`, rentang terbalik; ekspor periode kosong / elemen `null`. | Tanggal cacat ditolak dialog validasi; ekspor kosong menghasilkan CSV BOM & PDF valid. | Validasi aktif; file CSV (`0xEF 0xBB 0xBF`) & OpenPDF (`%PDF-`) valid. | **LULUS** |
| **BB-15** | User & Lokasi + RBAC | *Negative Case* | Email `"bukan-email"`, password `"123"`, nama/alamat lokasi kosong; akses `Users`/`Audit` oleh `PETUGAS`. | Input cacat ditolak; rute admin & tombol CRUD Lokasi diblokir untuk `PETUGAS`. | Validasi & route guard berjalan tanpa crash (`AuthServiceTest`). | **LULUS** |

---

## 5. Ringkasan White-Box Testing (55/55 JUnit 5 Lulus) & Rekapitulasi Bug

| Modul | Kelas Uji JUnit 5 | Jumlah Uji | Fokus White-Box | Hasil |
| :--- | :--- | :---: | :--- | :---: |
| `backend-api` | `PenjemputanServiceTest` | 12 | Loop 3 item, rollback di tengah loop, guard detail kosong/cross-pickup, bypass `SELESAI`, reversal void | **12/12 LULUS** |
| `backend-api` | `SampahServiceTest` | 6 | Branch CRUD, normalisasi kategori, payload null, batas harga `0` vs `-1`, cek ID hapus | **6/6 LULUS** |
| `backend-api` | `ResikControllerBlackBoxTest` | 6 | MockMvc HTTP JSON rusak, angka teks, tanggal salah, enum ilegal, ID non-angka, void 409 | **6/6 LULUS** |
| `backend-api` | `DompetServiceTest` | 5 | Branch & boundary tarik penuh hingga `0`, saldo kurang 409, top-up positif/negatif/null | **5/5 LULUS** |
| `backend-api` | `AuthServiceTest` | 4 | Branch registrasi/login: null, blank, regex email, panjang password, BCrypt | **4/4 LULUS** |
| `backend-api` | `LaporanServiceTest` | 4 | Agregasi SQL `BETWEEN`, validasi tanggal terbalik & parsial kosong | **4/4 LULUS** |
| `backend-api` | `GlobalExceptionHandlerTest` | 3 | Pemetaan JSON rusak, type mismatch, missing param, FK integrity, fallback 500 aman | **3/3 LULUS** |
| `desktop-admin` | `LaporanServiceTest` | 4 | Validasi periode string, CSV UTF-8 BOM, OpenPDF 1.3.30, null-safety `ringkasan`/list | **4/4 LULUS** |
| `desktop-admin` | `TransaksiDAOTest` | 3 | Resolusi kategori `ANORGANIK` vs `ORGANIK`, elemen null, filter batas 1 hari | **3/3 LULUS** |
| `desktop-admin` | `FormValidatorTest` | 3 | Parsing berat (`kg`/koma/`0`/negatif/teks), tarif, top-up, tanggal ISO, email, status timbang | **3/3 LULUS** |
| `desktop-admin` | `AuthServiceTest` | 3 | Seed akun ter-hash `PenggunaDAO`, matriks izin `ADMIN` vs `PETUGAS`, tolak `MASYARAKAT` | **3/3 LULUS** |
| `desktop-admin` | `PasswordUtilTest` | 2 | PBKDF2-HMAC-SHA256 salt unik, verifikasi constant-time, deteksi BCrypt & tolak input kosong | **2/2 LULUS** |
| **TOTAL** | **12 Kelas Uji (`backend-api` + `desktop-admin`)** | **55** | **Branch · Loop · Boundary · Exception/Rollback · Auth/RBAC · Anti-Crash** | **55/55 LULUS** |

### Lima Bug Utama yang Diperbaiki (Ringkasan Sebelum → Sesudah)
1. **BUG-01 (`PenjemputanService.java`):** Sebelumnya `timbangSampah()` menerima `details` kosong (`Rp 0`), tidak mengecek `detailId == null` / kepemilikan lintas penjemputan, `updateStatus(..., SELESAI)` bypass penimbangan, `createPenjemputan()` meloloskan alamat kosong & berat negatif → seluruh guard ditambahkan (**12/12 lulus**; sebelum perbaikan 5 gagal).
2. **BUG-02 (`TransaksiDAO.java` & `LaporanPanel.java`):** Sebelumnya `"ANORGANIK".contains("ORGANIK") == true` membuat grafik salah menampilkan `Organik 4 · 100%, Anorganik 0` (`before-04`), dan elemen `null` memicu NPE → diperbaiki via `resolveKategoriFromCatatan()` & null-guard (`after-06`: `Anorganik 3 · 75%, Organik 1 · 25%`).
3. **BUG-03 (`PenjemputanPanel.java`):** Sebelumnya `showTimbangan()` menerima berat `<= 0` & status `SELESAI`/`DIBATALKAN`, memutasi tabel dulu, lalu menelan error API dengan `catch (Exception ignored) {}` → divalidasi via `FormValidator`, UI diperbarui setelah API sukses, error ditampilkan eksplisit.
4. **BUG-04 (`SampahPanel`, `DompetPanel`, `LaporanPanel`, `UsersLokasiPanel`):** Sebelumnya raw `NumberFormatException(null)`, mutasi baris `editSampah()` sebelum validasi/API, top-up `<= 0` lolos di klien, dan `DatePicker` membaca nilai lama → disatukan ke `FormValidator` & `getEditor().getText()`.
5. **BUG-05 (`GlobalExceptionHandler`, `AuthService`, `SampahService`, `DompetController`, `PenjemputanController`, `desktop/LaporanService`) + RBAC:** Sebelumnya NPE/unhandled exception pada input cacat/null dan tidak ada pembatasan tombol peran `PETUGAS` (`before-01..03`) → 10 handler global + PBKDF2/BCrypt Auth + pembatasan tombol GUI & `@PreAuthorize("hasRole('ADMIN')")` (`after-01..05`).
