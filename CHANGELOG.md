# Catatan Perubahan

## Android 4.1.1 dan Desktop 3.8.6

Perubahan sejak v3.8.4. Server memakai database versi V8.

### Perubahan yang perlu diperhatikan

- **Biaya setoran sekarang dipotong dari saldo warga.** Sebelumnya setoran menambah saldo. Transaksi lama tidak dihitung ulang.
- **Aplikasi memakai alamat `https://resik.unkronnn.my.id`.** Alamat IP lama tidak lagi dipakai aplikasi versi ini.
- **Chat mewajibkan token.** Chat di aplikasi versi lama tidak berfungsi dengan server baru.
- **Server membutuhkan berkas `.env`** berisi `DB_PASSWORD` dan `JWT_SECRET`.
- **Akun bawaan wajib mengganti password** saat login berikutnya, karena password lamanya pernah tertulis di repositori.

### Ditambah

| Kategori | Yang baru |
| :--- | :--- |
| **Pembayaran** | Isi saldo online lewat Midtrans, transfer dengan jumlah unik dan foto bukti, tunai lewat petugas, kas petugas, rekening tujuan yang bisa diatur admin |
| **Login dan akun** | Login dengan email, nomor WA, username, atau Google; ganti password; permintaan reset password; hapus akun sendiri; akun petugas yang dibuat admin |
| **Penjemputan** | Jemput rutin, pengingat sehari sebelumnya, pilih titik di peta, foto sampah dan bukti timbang, unit tujuan |
| **Setoran dan stok** | Setoran langsung di unit, pemeriksaan hasil timbang oleh warga, ulasan dan keberatan, stok gudang, penjualan ke pengepul |
| **Poin dan informasi** | Voucher, kuis pilah harian, pengumuman |
| **Desktop** | Halaman terpisah untuk jadwal, stok, unit, voucher, edukasi, ulasan, pengumuman, peringkat, profil, dan audit; kartu pesan di pojok kanan bawah |
| **Android** | Notifikasi HP, layar petugas, laporan setoran PDF, pilihan tema terang, gelap, atau ikut HP |
| **Keamanan** | Batas percobaan login, pemeriksaan hak akses terpusat, token batal saat password diganti, token Android terenkripsi, kunci baris supaya pembayaran bersamaan tidak menambah saldo dua kali |
| **Server** | HTTPS, cadangan database harian, skrip pembaruan yang mencoba migrasi di salinan data dulu, halaman kebijakan privasi |
| **Pengujian** | Tes integrasi dengan PostgreSQL sungguhan, tes Android, server lokal dengan data contoh dan Midtrans tiruan |

### Diubah

| Kategori | Perubahan |
| :--- | :--- |
| **Desktop** | Login, kerangka jendela, beranda, dompet, laporan, dan grafik dibangun ulang dengan gaya baru |
| **Android** | Pindah ke satu activity dengan Jetpack Compose, beranda bergaya menu layanan, target SDK 36 |
| **Dompet** | Tombol Tarik untuk warga diganti Isi saldo |
| **Chat** | Warga hanya bisa berkirim pesan dengan admin |
| **Pesan kesalahan** | Kegagalan API ditampilkan dengan alasan yang bisa dimengerti |
| **Deploy** | GitHub Actions menjalankan tes, mencadangkan database, lalu memeriksa kesehatan API |
| **Dokumentasi** | README, panduan deploy, pratinjau, dan tangkapan layar diperbarui |

### Dihapus

| Kategori | Yang dihilangkan |
| :--- | :--- |
| **Rahasia di kode** | Password database dan kunci JWT di `docker-compose.yml` |
| **Akses terbuka** | Port database ke internet, CORS untuk semua alamat |
| **Desktop** | Data contoh `DummyData`, panel lama di `ui/panels`, `CrudDialog`, `GlassCanvas`, dan `ApiClient` lama |
| **Android** | Activity terpisah untuk tiap layar, klien API Java lama, dan tema lama |

### Belum tersedia

- Pembayaran online dan login Google baru tampil setelah pemilik server mengisi kuncinya.
- Nomor WA belum diverifikasi lewat OTP.
- Pengembalian dana di dashboard Midtrans tidak otomatis mengurangi saldo.
