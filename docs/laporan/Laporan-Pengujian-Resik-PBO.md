# Laporan Pengujian Singkat — Risk-Based Testing & Perbaikan Bug

**Universitas Harapan Bangsa** — Program Studi S1 Informatika · Fakultas Sains dan Teknologi · Pemrograman Berorientasi Objek (PBO)

| Identitas Proyek | Keterangan | Tim Pengembang (S1 Informatika) | NIM |
| :--- | :--- | :--- | :--- |
| **Nama Aplikasi** | Resik — Bank Sampah Digital | **Syukron Maulana** *(Ketua)* | `250111032` |
| **Repositori** | `https://github.com/unkronnn/Resik` | **Muhamad Dafa N. Al Mubarok** | `250111018` |
| **Dosen Pengampu 1** | Rian Ardianto, S.Kom., M.Kom. | **Riri Syafala Ghofaro Jamal** | `250111027` |
| **Dosen Pengampu 2** | Makmur Setianama, S.Kom., M.Kom. | **Zain Ghathfaan Kiesa** | `250111035` |
| **Tanggal Pengujian** | 18 Desember 2026 | **Hasil Suite JUnit 5** | **50 / 50 Lulus** *(40 Backend + 10 Desktop)* |

---

## 1. Pemetaan Pendekatan Risk-Based Testing ke Proyek Resik

| Pendekatan | Target Praktikum (Slide) | Penerapan Aktual di Proyek **Resik** | Status |
| :--- | :--- | :--- | :--- |
| **Black-Box Testing** | Minimal **10–12 skenario** pada seluruh fitur utama via GUI (CRUD, Transaksi, Void, Laporan CSV/PDF) mencakup *Happy Path*, *Negative Case*, dan *Boundary Value*. | **15 skenario Black-Box** pada seluruh modul utama (`LoginView`, `SampahPanel`, `PenjemputanPanel`, `DompetPanel`, `LaporanPanel`, `UsersLokasiPanel`) serta endpoint REST API (`ResikControllerBlackBoxTest`). | **TERPENUHI (15/15)** |
| **White-Box Testing** | Minimal **3–5 metode uji** (JUnit 5) di logika bisnis paling berisiko, fokus pada *Branch*, *Loop*, dan *Exception/Rollback*. | **50 metode uji JUnit 5** tersebar di 10 kelas uji pada `backend-api` (`PenjemputanServiceTest`, `DompetServiceTest`, `SampahServiceTest`, `AuthServiceTest`, `LaporanServiceTest`, `GlobalExceptionHandlerTest`, `ResikControllerBlackBoxTest`) dan `desktop-admin` (`TransaksiDAOTest`, `LaporanServiceTest`, `FormValidatorTest`). | **TERPENUHI (50/50)** |
| **Bukti Perbaikan Bug** | Minimal **2 bug** yang ditemukan selama pengujian beserta bukti *sebelum* dan *sesudah* diperbaiki. | **5 bug nyata** ditemukan melalui reproduksi pengujian empiris (*15 kegagalan tes awal sebelum perbaikan*), diperbaiki secara menyeluruh, dan diverifikasi ulang hingga **50/50 lulus**. | **TERPENUHI (5 Bug)** |
| **Verifikasi Bebas Crash** | Aplikasi **bebas dari crash (*unhandled exception*)** saat pengguna memasukkan data kosong atau format yang salah. | Seluruh form Desktop dilindungi `FormValidator` + validasi `LaporanService`; seluruh endpoint REST dilindungi `GlobalExceptionHandler` untuk JSON rusak, tipe parameter salah, input kosong, dan pelanggaran FK. **0 unhandled exception / 0 HTTP 500 crash.** | **TERPENUHI (0 Crash)** |

---

## 2. Hasil Pengujian Black-Box Testing (15 Skenario)

Pengujian mencakup *Happy Path*, *Negative Case*, dan *Boundary Value* pada seluruh fitur utama **CRUD**, **Transaksi & Penimbangan**, **Dompet**, **Void**, dan **Laporan CSV/PDF**.

| ID | Modul / Fitur | Tipe Kasus | Skenario & Data Uji | Hasil yang Diharapkan | Hasil Aktual (Pasca Perbaikan) | Status |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **BB-01** | Autentikasi / Login (`LoginView` & `AuthService`) | *Happy Path* | Login dengan email & password admin valid (`admin2@resik.id` / `admin123`). | Token JWT diterbitkan, role `ADMIN` terverifikasi, masuk ke `DashboardView`. | Login berhasil, token JWT diterima, dashboard terbuka normal (`AuthServiceTest`). | **LULUS** |
| **BB-02** | Autentikasi / Login (`LoginView` & `AuthService`) | *Negative Case* | Login dengan email kosong `""`, password kosong `""`, atau password salah `"salah"`. | Aplikasi menolak dengan pesan validasi jelas tanpa crash (`IllegalArgumentException` / HTTP 401). | Banner error tampil rapi di GUI; backend mengembalikan 400/401 JSON tanpa exception tak tertangani. | **LULUS** |
| **BB-03** | CRUD Data Sampah (`SampahPanel` & `SampahService`) | *Happy Path* | Tambah jenis sampah baru (`Botol PET Bening`, `ANORGANIK`, `Rp 3.500`), lalu ubah harga menjadi `Rp 2.000` dan hapus item valid. | Data tersimpan, kategori dinormalisasi uppercase, audit log tercatat, dan tabel diperbarui. | Operasi Create, Update, Delete berjalan mulus dengan catatan audit (`SampahServiceTest`). | **LULUS** |
| **BB-04** | CRUD Data Sampah (`SampahPanel` & `SampahService`) | *Negative Case* | Input nama kosong `"   "`, kategori tidak valid `"LAINNYA_INVALID"`, atau harga teks `"dua ribu"`. | Ditolak sebelum mengirim ke server; dialog validasi muncul dan baris tabel tidak rusak. | `FormValidator` & `SampahService` menolak dengan pesan validasi spesifik; tidak ada `NumberFormatException(null)` atau mutasi tabel korup. | **LULUS** |
| **BB-05** | CRUD Data Sampah (`SampahPanel` & `SampahService`) | *Boundary Value* | Uji batas tarif: `hargaPerKg = 0` (batas bawah valid untuk residu) vs `hargaPerKg = -1` (di bawah batas). | `hargaPerKg = 0` diterima; `hargaPerKg = -1` ditolak dengan pesan tarif tidak boleh negatif. | Nilai `0` tersimpan valid; nilai `-1` ditolak dengan `IllegalArgumentException` (`SampahServiceTest`, `FormValidatorTest`). | **LULUS** |
| **BB-06** | CRUD Penjemputan (`PenjemputanPanel` & `PenjemputanService`) | *Happy Path* | Buat permintaan penjemputan valid (`ORGANIK`, `5 kg`, `Jl. Merdeka 1`, `2026-12-18`) lalu tugaskan petugas. | Penjemputan berstatus `MENUNGGU` dengan QR Code unik, lalu berubah menjadi `DIJADWALKAN`. | Penjemputan tersimpan dengan QR `RESIK-*` dan penugasan petugas berjalan normal. | **LULUS** |
| **BB-07** | CRUD Penjemputan (`PenjemputanPanel` & `PenjemputanService`) | *Negative Case* | Buat penjemputan dengan alamat kosong `"   "`, format tanggal `"18-12-2026"` / `"2026-99-99"`, atau estimasi berat `"-2.5"`. | Seluruh input cacat ditolak dengan pesan validasi yang jelas (tidak diam-diam diganti nilai default). | `PenjemputanPanel` dan `PenjemputanService` menolak alamat kosong, tanggal salah, dan berat negatif. | **LULUS** |
| **BB-08** | Transaksi & Penimbangan (`PenjemputanPanel.showTimbangan` & `PenjemputanService`) | *Happy Path* | Input timbangan aktual `4.0 kg` Plastik Botol (`Rp 2.500/kg`) pada penjemputan status `DIPROSES`. | Transaksi `BERHASIL` senilai `Rp 10.000`, status `SELESAI`, saldo +`Rp 10.000`, poin +`10`, ledger `KREDIT` tercatat. | Seluruh mutasi transaksi, saldo, poin, ledger, dan notifikasi sinkron 100% (`PenjemputanServiceTest`). | **LULUS** |
| **BB-09** | Transaksi & Penimbangan (`PenjemputanPanel` & `PenjemputanService`) | *Boundary Value* | Uji batas berat: `0.0 kg` & `-3.5 kg` vs batas minimum valid `0.1 kg`; serta uji timbang ulang pada status `SELESAI` & daftar detail kosong. | Berat `<= 0`, detail kosong, dan penimbangan ulang ditolak (anti *double-credit*); berat `0.1 kg` diterima (`Rp 300`). | `0.0`, `-3.5`, detail kosong, dan status `SELESAI` ditolak; `0.1 kg` terhitung tepat `Rp 300` (`PenjemputanServiceTest`, `FormValidatorTest`). | **LULUS** |
| **BB-10** | Dompet Digital: Top-up & Tarik Saldo (`DompetPanel` & `DompetService`) | *Boundary Value & Negative Case* | Tarik tepat seluruh saldo (`saldo = Rp 15.000`, `tarik = Rp 15.000`); tarik melebihi saldo (`Rp 25.000` dari `Rp 10.000`); top-up `0`, `-50000`, atau `"lima puluh ribu"`. | Tarik penuh sukses hingga saldo `Rp 0`; tarik berlebih ditolak `409 Conflict`; top-up `<= 0` atau teks ditolak `400 Bad Request`. | Seluruh batas & kasus negatif tertangani tepat (`DompetServiceTest`, `ResikControllerBlackBoxTest`, `FormValidatorTest`). | **LULUS** |
| **BB-11** | Void / Pembatalan Transaksi (`PenjemputanPanel` & `PenjemputanService`) | *Happy Path* | Void penjemputan `SELESAI` bernilai `Rp 12.000` saat saldo warga `Rp 20.000` dan poin `25`. | Status menjadi `DIBATALKAN`, transaksi `GAGAL`, saldo turun ke `Rp 8.000`, poin ke `13`, ledger `REVERSAL` & audit `VOID` tercatat. | Reversal saldo, poin, status, notifikasi, dan audit log berjalan atomik (`PenjemputanServiceTest`). | **LULUS** |
| **BB-12** | Void / Pembatalan Transaksi (`PenjemputanService.batalkanTransaksi`) | *Negative Case & Boundary Value* | Void dua kali (*double-void*) pada status `DIBATALKAN`, dan void transaksi `Rp 12.000` saat saldo warga tersisa `Rp 5.000`. | Keduanya ditolak `IllegalStateException` (HTTP 409) sehingga saldo tidak menjadi minus dan status tidak berubah. | Ditolak bersih, saldo tetap `Rp 5.000`, status tetap `SELESAI` (`PenjemputanServiceTest`, `ResikControllerBlackBoxTest`). | **LULUS** |
| **BB-13** | Laporan Periode & Filter Tanggal (`LaporanPanel` & `TransaksiDAO`) | *Happy Path & Boundary Value* | Filter rentang valid `2026-10-19 s.d. 2026-10-22` serta batas 1 hari `2026-10-20 s.d. 2026-10-20` pada data campuran `ANORGANIK`, `ORGANIK`, `B3`. | Penyaringan inklusif akurat, terurut terbaru dulu, dan kategori `ANORGANIK` tidak salah masuk `ORGANIK`. | Filter rentang dan batas 1 hari akurat; `ANORGANIK=1`, `ORGANIK=1`, `B3=1` (`TransaksiDAOTest`). | **LULUS** |
| **BB-14** | Laporan Periode & Ekspor CSV/PDF (`LaporanPanel` & `LaporanService`) | *Negative Case* | Ketik tanggal kosong `""`, format salah `"31-10-2026"`, atau rentang terbalik `2026-10-25 s.d. 2026-10-20`; uji ekspor CSV/PDF pada periode kosong. | Input tanggal cacat/terbalik ditolak dengan dialog validasi; ekspor data kosong menghasilkan CSV UTF-8 BOM & PDF A4 valid tanpa crash. | Validasi tanggal menolak seluruh format salah; CSV (`0xEF 0xBB 0xBF`) & PDF (`%PDF-`) terbentuk utuh (`LaporanServiceTest`). | **LULUS** |
| **BB-15** | Manajemen User & Lokasi (`UsersLokasiPanel`, `AuthService`, `LokasiController`) | *Negative Case* | Tambah user dengan email `"bukan-email"` atau password `"123"` (< 6 karakter); tambah/edit lokasi dengan nama atau alamat kosong. | Ditolak dengan pesan validasi di GUI & backend sebelum penyimpanan ke database. | Validasi email, panjang password, dan field wajib lokasi menolak input cacat tanpa crash (`AuthServiceTest`, `FormValidatorTest`). | **LULUS** |

---

## 3. Pengujian White-Box Testing (JUnit 5 — Branch, Loop & Exception/Rollback)

Fokus pengujian diarahkan pada kelas layanan logika bisnis paling berisiko (ekuivalen `KasirService.java` pada studi kasus Bank Sampah Digital Resik), mencakup percabangan (*Branch*), perulangan (*Loop*), serta penanganan pengecualian dan rollback transaksional (*Exception/Rollback*).

| Kelas Uji (JUnit 5) | Target Kelas Produksi | Fokus Risiko (White-Box) | Jumlah Uji | Hasil |
| :--- | :--- | :--- | :---: | :---: |
| `PenjemputanServiceTest` | `com.resik.api.service.PenjemputanService` | **Loop** multi-item penimbangan (`3 DetailPenjemputan`), **Exception/Rollback** saat item ke-2 dalam loop bernilai `0`, **Branch** validasi detail kosong/null, guard kepemilikan `detailId` lintas penjemputan, pencegahan *double-credit*, bypass status `SELESAI`, validasi `createPenjemputan`, dan *reversal/rollback* pada `batalkanTransaksi`. | 12 | **12/12 LULUS** |
| `DompetServiceTest` | `com.resik.api.service.DompetService` | **Branch & Boundary** tarik saldo (normal, saldo tepat habis `0`, saldo kurang `IllegalStateException`), nominal null/nol/negatif (`IllegalArgumentException`), dan top-up saldo dengan pencatatan ledger. | 5 | **5/5 LULUS** |
| `SampahServiceTest` | `com.resik.api.service.SampahService` | **Branch** CRUD katalog sampah, normalisasi kategori, penolakan payload `null`, kategori tidak sah, harga negatif, batas harga `0`, serta validasi eksistensi ID saat `delete()`. | 6 | **6/6 LULUS** |
| `AuthServiceTest` | `com.resik.api.service.AuthService` | **Branch** registrasi & login: payload `null`, field kosong, regex email, batas minimum password 6 karakter, dan verifikasi `BCrypt`. | 4 | **4/4 LULUS** |
| `LaporanServiceTest` *(Backend)* | `com.resik.api.service.LaporanService` | **Branch & Loop** agregasi SQL periode `BETWEEN`, unwrap hasil agregat, validasi rentang terbalik, serta penolakan satu tanggal kosong. | 4 | **4/4 LULUS** |
| `GlobalExceptionHandlerTest` | `com.resik.api.config.GlobalExceptionHandler` | **Exception** pemetaan `HttpMessageNotReadableException`, `MethodArgumentTypeMismatchException`, `MissingServletRequestParameterException`, `DataIntegrityViolationException`, dan fallback `Exception`. | 3 | **3/3 LULUS** |
| `ResikControllerBlackBoxTest` | Seluruh REST Controller + `GlobalExceptionHandler` | **HTTP Integration (MockMvc)** payload JSON rusak, angka teks, tanggal salah, enum status ilegal, ID non-numerik, dan konflik void (`400`/`409` JSON terstruktur, **0 HTTP 500**). | 6 | **6/6 LULUS** |
| `TransaksiDAOTest` *(Desktop)* | `com.resik.admin.dao.TransaksiDAO` | **Loop & Branch** klasifikasi catatan `ANORGANIK` vs `ORGANIK`, ketahanan terhadap elemen `null`, filter batas 1 hari inklusif, dan pengurutan terbaru dulu. | 3 | **3/3 LULUS** |
| `LaporanServiceTest` *(Desktop)* | `com.resik.admin.service.LaporanService` | **Branch & Exception** validasi periode string ISO, ekspor CSV UTF-8 BOM, ekspor PDF OpenPDF 1.3.30, serta null-safety saat `ringkasan == null` atau list mengandung `null`. | 4 | **4/4 LULUS** |
| `FormValidatorTest` *(Desktop)* | `com.resik.admin.util.FormValidator` | **Branch & Boundary** parsing berat (`kg`, koma desimal, `0`, negatif, teks), angka non-negatif/positif, kategori, tanggal ISO, email, dan guard status timbang. | 3 | **3/3 LULUS** |
| **TOTAL SUITE PENGUJIAN** | **`backend-api` + `desktop-admin`** | **Branch + Loop + Boundary + Exception/Rollback + Anti-Crash** | **50** | **50/50 LULUS** |

---

## 4. Bukti Perbaikan Bug (Sebelum vs Sesudah Diperbaiki)

Seluruh bug berikut ditemukan secara nyata pada kode repositori `unkronnn/Resik` (commit awal `34cc056`), direproduksi terlebih dahulu menggunakan unit test JUnit 5 hingga menghasilkan kegagalan empiris (*12 failure di `backend-api` dan 3 failure di `desktop-admin`*), lalu diperbaiki dan diverifikasi ulang hingga lulus 100%.

### BUG-01 (Critical): Integritas Transaksi pada `PenjemputanService.java`
- **Lokasi:** `backend-api/src/main/java/com/resik/api/service/PenjemputanService.java` (`timbangSampah`, `createPenjemputan`, `updateStatus`).
- **Temuan Sebelum Diperbaiki:**
  1. `timbangSampah()` hanya memeriksa `if (req.details() != null)` tanpa menolak list kosong (`List.of()`), sehingga penjemputan tanpa rincian tetap diselesaikan sebagai transaksi `BERHASIL` senilai `Rp 0`.
  2. `td.detailId() == null` tidak dicek sebelum memanggil `detailRepo.findById(...)`, dan kepemilikan `dp.getPenjemputan().getId().equals(p.getId())` tidak divalidasi (*cross-pickup tampering*).
  3. `updateStatus(id, SELESAI)` memungkinkan bypass penyelesaian transaksi tanpa melalui `timbangSampah()`.
  4. `createPenjemputan()` tidak menolak alamat kosong (`"   "`) dan estimasi berat negatif (`-2.5 kg`).
- **Bukti Log Kegagalan (Sebelum Diperbaiki):**
  ```text
  [ERROR] PenjemputanServiceTest.timbangSampah_menolakDetailKosongAtauNull:212
          Unexpected exception type thrown, expected: <IllegalArgumentException> but was: <NullPointerException>
  [ERROR] PenjemputanServiceTest.timbangSampah_menolakDetailMilikPenjemputanLain:244
          Unexpected exception type thrown, expected: <IllegalArgumentException> but was: <NullPointerException>
  [ERROR] PenjemputanServiceTest.updateStatus_menolakStatusNullDanBypassSelesaiTanpaTimbang:398
          Expected java.lang.IllegalStateException to be thrown, but nothing was thrown.
  [ERROR] PenjemputanServiceTest.createPenjemputan_menolakAlamatKosongDanEstimasiBeratTidakPositif:313
          Unexpected exception type thrown, expected: <IllegalArgumentException> but was: <NullPointerException>
  ```
- **Perbaikan (Sesudah Diperbaiki):**
  ```java
  if (req.details() == null || req.details().isEmpty()) {
      throw new IllegalArgumentException("Minimal satu rincian timbangan sampah wajib diisi");
  }
  for (PenjemputanDtos.TimbangDetail td : req.details()) {
      if (td == null || td.detailId() == null) {
          throw new IllegalArgumentException("ID rincian penjemputan wajib diisi");
      }
      if (td.beratAktual() == null || td.beratAktual().compareTo(BigDecimal.ZERO) <= 0) {
          throw new IllegalArgumentException("Berat aktual harus lebih besar dari 0");
      }
      DetailPenjemputan dp = detailRepo.findById(td.detailId())
              .orElseThrow(() -> new IllegalArgumentException("Detail penjemputan tidak ditemukan"));
      if (dp.getPenjemputan() == null || !Objects.equals(dp.getPenjemputan().getId(), p.getId())) {
          throw new IllegalArgumentException("Detail penjemputan #" + td.detailId() + " bukan milik penjemputan #" + p.getId());
      }
      ...
  }
  ```
  Ditambahkan pula guard wajib pada `createPenjemputan()` (alamat wajib & `estimasiBerat > 0`) dan `updateStatus()` (tolak `null` & tolak bypass `SELESAI`). **Hasil Sesudah:** `PenjemputanServiceTest` lulus **12/12**.

---

### BUG-02 (High): Misklasifikasi Kategori `ANORGANIK` → `ORGANIK` & NPE di `TransaksiDAO.java` & `LaporanPanel.java`
- **Lokasi:** `desktop-admin/src/main/java/com/resik/admin/dao/TransaksiDAO.java` dan `desktop-admin/src/main/java/com/resik/admin/ui/panels/LaporanPanel.java`.
- **Temuan Sebelum Diperbaiki:**
  1. Pada `getRingkasanPeriode()` dan `LaporanPanel.updateCharts()`, peta `LinkedHashMap` meletakkan kunci `"ORGANIK"` lebih dulu daripada `"ANORGANIK"`. Karena `"ANORGANIK".contains("ORGANIK")` bernilai `true` lalu langsung `break;`, seluruh setoran berbasis catatan `ANORGANIK` salah masuk ke kategori `ORGANIK`.
  2. Jika daftar `filtered` mengandung elemen `null`, `p.getStatus()` melempar `NullPointerException`. Selain itu `LaporanPanel.matchesBank()` rawan NPE/`ArrayIndexOutOfBoundsException` jika `p.getId()` bernilai `null` atau `<= 0`.
- **Bukti Log Kegagalan (Sebelum Diperbaiki):**
  ```text
  [ERROR] TransaksiDAOTest.getRingkasanPeriode_klasifikasiCatatanAnorganikTidakSalahJadiOrganik:36
          Catatan ANORGANIK harus dihitung ke ANORGANIK, bukan salah masuk ORGANIK ==> expected: <1> but was: <0>
  [ERROR] TransaksiDAOTest.getRingkasanPeriode_amanTerhadapElemenNullDanListKosong:52
          Caused by: java.lang.NullPointerException: Cannot invoke "Penjemputan.getStatus()" because "p" is null
          at com.resik.admin.dao.TransaksiDAO.getRingkasanPeriode(TransaksiDAO.java:84)
  ```
- **Perbaikan (Sesudah Diperbaiki):**
  ```java
  public static String resolveKategoriFromCatatan(String catatan) {
      if (catatan == null || catatan.isBlank()) return null;
      String upper = catatan.toUpperCase();
      if (upper.contains("ANORGANIK")) return "ANORGANIK";
      if (upper.contains("ORGANIK")) return "ORGANIK";
      if (upper.contains("B3")) return "B3";
      if (upper.contains("RESIDU")) return "RESIDU";
      return null;
  }
  ```
  Ditambahkan `if (p == null) continue;` di `TransaksiDAO.getRingkasanPeriode()`, dipakai ulang di `LaporanPanel.updateCharts()`, dan `matchesBank()` diamankan menggunakan null-check + `Math.floorMod`. **Hasil Sesudah:** `TransaksiDAOTest` lulus **3/3**.

---

### BUG-03 (High): Validasi Timbangan & *Silent Exception* pada `PenjemputanPanel.java`
- **Lokasi:** `desktop-admin/src/main/java/com/resik/admin/ui/panels/PenjemputanPanel.java` (`showTimbangan` & `addBtn`).
- **Temuan Sebelum Diperbaiki:**
  1. Pada dialog **Input Hasil Timbangan**, pengguna dapat memasukkan berat `0` atau negatif (`-5`), atau memilih baris yang sudah `SELESAI`/`DIBATALKAN`. GUI langsung mengubah status tabel menjadi `SELESAI` dan menampilkan dialog `"Berhasil"`, sementara exception HTTP 400/409 dari backend ditelan diam-diam oleh `catch (Exception ignored) { }`.
  2. Pada dialog **Tambah Penjemputan**, format tanggal salah (`"abc"`) atau berat tidak valid diam-diam diganti menjadi `LocalDate.now()` / `1 kg` tanpa peringatan kepada pengguna.
- **Perbaikan (Sesudah Diperbaiki):**
  - Menambahkan guard `FormValidator.canTimbangStatus(sel[5])` untuk memblokir penimbangan ulang pada status `SELESAI`/`DIBATALKAN`.
  - Memvalidasi berat wajib positif melalui `FormValidator.parseWeightKg(...)` sebelum memanggil API.
  - Memperbarui baris tabel dan menampilkan dialog `"Berhasil"` **hanya setelah** `ApiService.timbangSampah(...)` sukses; bila gagal, menampilkan dialog `"Error"` pada `Platform.runLater(...)`.
  - Memvalidasi kategori, alamat, tanggal ISO `YYYY-MM-DD`, dan estimasi berat positif pada form Tambah Penjemputan.

---

### BUG-04 (High): Crash `NumberFormatException`, Korup State Tabel, & Editor `DatePicker` pada Panel Desktop
- **Lokasi:** `SampahPanel.java`, `DompetPanel.java`, `LaporanPanel.java`, `UsersLokasiPanel.java`, dan kelas baru `FormValidator.java`.
- **Temuan Sebelum Diperbaiki:**
  1. `new BigDecimal(vals.get("harga"))` di `SampahPanel` dan `DompetPanel` melempar `NumberFormatException` dengan pesan `null` (`"Gagal tambah: null"`) saat input kosong/teks.
  2. Pada `SampahPanel.editSampah()`, properti objek baris tabel (`sel.setNama(...)`) sudah diubah **sebelum** validasi angka dan panggilan API berhasil, sehingga data tabel lokal terkorupsi saat input salah.
  3. `DompetPanel` tidak memvalidasi nominal top-up `<= 0` di sisi klien.
  4. `LaporanPanel` tombol **Filter** membaca `txtTglMulai.getValue()` (nilai lama) alih-alih teks aktual pada `getEditor().getText()`, sehingga input tanggal salah (`"31-10-2026"`) yang diketik manual tidak memicu pesan error format.
- **Perbaikan (Sesudah Diperbaiki):**
  - Seluruh form disatukan menggunakan `com.resik.admin.util.FormValidator` (teruji di `FormValidatorTest` 3/3 lulus).
  - `editSampah()` memvalidasi seluruh field ke variabel lokal dan objek payload terpisah terlebih dahulu, lalu hanya menyalin ke baris tabel setelah update API berhasil.
  - `LaporanPanel` memvalidasi `txtTglMulai.getEditor().getText()` dan `txtTglAkhir.getEditor().getText()` langsung melalui `laporanService.validasiPeriode(mulaiText, akhirText)`.

---

### BUG-05 (Medium): *Unhandled Exceptions* & Null-Safety pada Backend dan Ekspor Laporan
- **Lokasi:** `GlobalExceptionHandler.java`, `AuthService.java`, `SampahService.java`, `DompetController.java`, `PenjemputanController.java`, `LokasiController.java`, dan `desktop-admin/.../LaporanService.java`.
- **Temuan Sebelum Diperbaiki:**
  1. `AuthService.register/login(null)` dan `SampahService.create(null)` melempar `NullPointerException`; `SampahService.delete(999L)` tidak memvalidasi keberadaan ID.
  2. `GlobalExceptionHandler` belum menangani `HttpMessageNotReadableException` (JSON/angka rusak), `MethodArgumentTypeMismatchException` (tanggal/ID bukan tipe valid), `MissingServletRequestParameterException`, `DataIntegrityViolationException`, dan fallback `Exception`.
  3. `desktop-admin/LaporanService.eksporLaporanCsv/Pdf()` melempar `NullPointerException` apabila `ringkasan == null` atau `data` mengandung elemen `null`.
- **Bukti Log Kegagalan (Sebelum Diperbaiki):**
  ```text
  [ERROR] SampahServiceTest.create_menolakPayloadNullAtauNamaKosong:54
          Caused by: java.lang.NullPointerException: Cannot invoke "Sampah.getNama()" because "s" is null
  [ERROR] AuthServiceTest.login_menolakInputKosongAtauNull:56
          Caused by: java.lang.NullPointerException: Cannot invoke "LoginRequest.email()" because "req" is null
  [ERROR] LaporanServiceTest.eksporLaporan_amanSaatRingkasanNullAtauDataMengandungNull:72
          Caused by: java.lang.NullPointerException: Cannot invoke "Penjemputan.getTanggalJemput()" because "p" is null
  ```
- **Perbaikan (Sesudah Diperbaiki):**
  - Melengkapi `GlobalExceptionHandler` untuk 10 kategori exception dengan respons JSON konsisten `{"status": "GAGAL", "error": "..."}`.
  - Menambahkan validasi input lengkap pada `AuthService`, `SampahService`, `DompetController`, `PenjemputanController`, `LokasiController`, serta null-guard fallback ringkasan pada `desktop-admin/LaporanService`. **Hasil Sesudah:** Seluruh 50/50 unit & controller test lulus tanpa satu pun NPE atau HTTP 500 tak tertangani.

---

## 5. Verifikasi Aplikasi Bebas dari Crash (*Zero Unhandled Exception*)

| Skenario Input Ekstrem / Cacat | Komponen Diuji | Perilaku yang Diverifikasi | Bukti Otomatis | Status |
| :--- | :--- | :--- | :--- | :---: |
| Input string kosong (`""` / `"   "`) pada form Login, Sampah, Penjemputan, Top-up, User, Lokasi, Filter Tanggal | `FormValidator`, `AuthService`, `SampahService`, `PenjemputanService`, `LaporanService` | Ditolak dengan pesan validasi Bahasa Indonesia yang jelas; tidak ada `NullPointerException` atau `NumberFormatException`. | `FormValidatorTest`, `AuthServiceTest`, `SampahServiceTest`, `LaporanServiceTest` | **BEBAS CRASH** |
| Input format angka salah (`"abc"`, `"dua ribu"`, `"lima puluh ribu"`) pada Harga, Berat, dan Top-up | `FormValidator`, `DompetController`, `GlobalExceptionHandler` | GUI menampilkan dialog validasi; REST API mengembalikan HTTP `400 Bad Request` JSON terstruktur. | `FormValidatorTest`, `ResikControllerBlackBoxTest` | **BEBAS CRASH** |
| Input format tanggal salah (`"31-10-2026"`, `"2026-99-99"`) atau rentang terbalik | `LaporanPanel`, `LaporanService`, `LaporanController`, `GlobalExceptionHandler` | Ditolak dengan pesan format `YYYY-MM-DD` / rentang terbalik; HTTP `400` JSON tanpa crash. | `LaporanServiceTest`, `ResikControllerBlackBoxTest` | **BEBAS CRASH** |
| JSON body rusak, tipe path ID salah (`/api/sampah/bukan-id`), enum status ilegal (`STATUS_NGACO`), pelanggaran FK | `PenjemputanController`, `SampahController`, `GlobalExceptionHandler` | Seluruhnya tertangkap handler global menjadi HTTP `400`/`409` JSON rapi; **0 HTTP 500 stack trace**. | `GlobalExceptionHandlerTest`, `ResikControllerBlackBoxTest` | **BEBAS CRASH** |
| Daftar transaksi kosong, elemen `null`, atau `ringkasan == null` saat ringkasan & ekspor CSV/PDF | `TransaksiDAO`, `LaporanService` (Desktop) | Menghasilkan nilai agregat `0` serta file `.csv` (UTF-8 BOM) & `.pdf` (OpenPDF) valid tanpa crash. | `TransaksiDAOTest`, `LaporanServiceTest` | **BEBAS CRASH** |

---

## 6. Rekapitulasi Build & Eksekusi Pengujian Akhir

```text
$ mvn -f backend-api/pom.xml package
[INFO] Results:
[INFO] Tests run: 40, Failures: 0, Errors: 0, Skipped: 0
[INFO] Building jar: backend-api/target/resik-api-1.0.0.jar
[INFO] BUILD SUCCESS

$ mvn -f desktop-admin/pom.xml package
[INFO] Results:
[INFO] Tests run: 10, Failures: 0, Errors: 0, Skipped: 0
[INFO] Building jar: desktop-admin/target/resik-desktop-1.0.0.jar
[INFO] BUILD SUCCESS
```

> **Kesimpulan:** Seluruh target praktikum *Risk-Based Testing* dan *Target Praktikum* (minimal 10–12 skenario Black-Box → **15 skenario**, minimal 3–5 metode uji White-Box JUnit 5 → **50 metode uji**, bukti perbaikan minimal 2 bug → **5 bug nyata** lengkap dengan bukti sebelum & sesudah, serta verifikasi aplikasi **bebas crash / 0 unhandled exception**) telah terpenuhi sepenuhnya dan siap masuk ke tahap Finalisasi & Dokumentasi.
