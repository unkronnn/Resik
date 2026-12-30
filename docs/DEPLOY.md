# Panduan Deploy Resik

Server membaca rahasianya dari berkas `.env` di `/opt/resik`. Berkas ini tidak pernah di-commit. Tanpa `DB_PASSWORD` dan `JWT_SECRET`, Docker Compose menolak berjalan.

## Memperbarui server yang sudah berjalan

Cara termudah: login ke server, lalu jalankan skrip di bawah. Skrip mencadangkan database, mencoba migrasi di salinannya, membuat `.env`, lalu mengganti versi. Bila gagal, versi dan data lama dikembalikan.

```bash
curl -fsSL https://raw.githubusercontent.com/unkronnn/Resik/main/scripts/perbarui-server.sh -o /tmp/perbarui-resik.sh
sudo bash /tmp/perbarui-resik.sh
```

Bila ingin mengerjakannya sendiri, lakukan langkah ini **sebelum** push ke `main`, karena push ke `main` langsung memicu deploy.

1. Cadangkan database. Migrasi V5 sampai V8 mengubah skema. Sejak V7 biaya setoran **dipotong** dari saldo warga, jadi periksa dulu biaya per kg di Jenis sampah dan isi rekening tujuan di halaman Dompet setelah deploy.
   ```bash
   cd /opt/resik
   docker exec resik_db pg_dump -U resik resik > ~/resik-cadangan.sql
   ```
2. Buat password baru dan catat hasilnya.
   ```bash
   openssl rand -hex 24
   ```
3. Pasang password itu di database. `DB_PASSWORD` hanya dipakai saat database pertama kali dibuat, jadi database lama harus diubah sendiri. API versi lama akan kehilangan koneksi baru sampai langkah 6 selesai.
   ```bash
   docker exec -it resik_db psql -U resik -c '\password resik'
   ```
4. Buat `.env`, lalu isi `DB_PASSWORD` dengan password yang sama dan `JWT_SECRET` dengan hasil `openssl rand -hex 48`.
   ```bash
   umask 077
   nano .env
   ```
5. Pastikan firewall tidak membuka port 5432 dan 5433.
6. Push ke `main`, atau jalankan `git pull origin main && docker compose build && docker compose up -d` di server.

Sesudahnya:

- Semua orang harus login ulang karena kunci JWT berganti.
- Akun bawaan yang password-nya pernah tertulis di repositori dipaksa mengganti password saat login berikutnya. Segera login dan ganti, sebab orang lain yang tahu password lamanya bisa mendahului.
- Aplikasi desktop dan Android versi lama tidak bisa memakai chat, karena WebSocket sekarang mewajibkan token. Bagikan versi baru.

## Pemasangan baru

```bash
git clone https://github.com/unkronnn/resik.git /opt/resik
cd /opt/resik
chmod +x scripts/deploy.sh
./scripts/deploy.sh
```

Skrip memasang Docker, membuat `.env` berisi rahasia acak, lalu menyalakan layanan di port 8081. Untuk membuat akun admin pertama, isi `ADMIN_EMAIL` dan `ADMIN_PASSWORD` di `.env` lalu jalankan `docker compose up -d`.

## Deploy otomatis dari GitHub

1. Buat kunci SSH di VPS:
   ```bash
   ssh-keygen -t ed25519 -f ~/.ssh/resik_deploy -N ""
   cat ~/.ssh/resik_deploy.pub >> ~/.ssh/authorized_keys
   ```
2. Di GitHub, buka Settings > Secrets and variables > Actions, lalu isi `VPS_HOST`, `VPS_USER`, dan `VPS_SSH_KEY` (isi berkas `~/.ssh/resik_deploy`).

Tes server dijalankan dulu. Bila ada yang gagal, deploy tidak jalan. Sebelum server diperbarui, database dicadangkan ke `/opt/resik/cadangan`.

## HTTPS

Wajib sebelum dipakai warga. Tanpa HTTPS, password dan token bisa dibaca orang di jaringan yang sama. Kabar pembayaran Midtrans dan syarat Google Play juga membutuhkannya.

Bila port 80 server sudah dipakai nginx untuk situs lain, jangan pakai Caddy. Arahkan DNS domain ke server, lalu jalankan skrip ini. Situs yang sudah ada tidak diubah.

```bash
sudo bash /opt/resik/scripts/pasang-https.sh api.contoh.id
```

Bila port 80 masih kosong, pakai Caddy bawaan:

1. Buat catatan DNS jenis A, misalnya `api.contoh.id`, yang menunjuk ke IP server.
2. Buka port 80 dan 443 di firewall.
3. Isi `.env`, lalu jalankan `docker compose up -d`. Caddy mengambil sertifikatnya sendiri.
   ```bash
   COMPOSE_PROFILES=https
   DOMAIN=api.contoh.id
   PUBLIC_URL=https://api.contoh.id
   FORWARD_HEADERS=native
   ```
4. Buka `https://api.contoh.id/privasi`. Bila tampil, HTTPS sudah jalan.
5. Bangun klien dengan alamat baru:
   - Android: `resikApiUrl=https://api.contoh.id/api` di `android-client/gradle.properties`, dan hapus blok `domain-config` di `res/xml/network_security_config.xml`
   - Desktop: variabel `RESIK_API_URL`, atau nilai bawaan di `AppConfig.java`
6. Setelah semua orang memakai versi baru, tambahkan `API_BIND=127.0.0.1` lalu `docker compose up -d`. Port 8081 tertutup dari internet dan aplikasi versi lama berhenti bekerja. Jangan lewati langkah ini: selama port 8081 terbuka bersama `FORWARD_HEADERS=native`, batas percobaan login lebih mudah diakali.

## Pembayaran online

1. Daftar di https://dashboard.midtrans.com. Mulai dari mode **Sandbox**, tidak ada uang sungguhan di sana.
2. Di Settings > Access Keys, buat Server Key dengan izin Snap Checkout (Write) dan Core API/Snap (Read). Kunci hanya ditampilkan sekali. Salin juga Signature Secret Key.
3. Isi `MIDTRANS_SERVER_KEY` dan `MIDTRANS_SIGNATURE_KEY` di `.env`, biarkan `MIDTRANS_PRODUCTION=false`, lalu `docker compose up -d`.
4. Server mengirim alamat kabar pembayarannya sendiri memakai `PUBLIC_URL`. Isi juga di dashboard sebagai cadangan: `https://api.contoh.id/api/pembayaran/midtrans`.
5. Coba isi saldo dari aplikasi dan bayar lewat simulator: https://simulator.sandbox.midtrans.com
6. Setelah akun bisnis disetujui Midtrans, ganti dengan kunci Production dan `MIDTRANS_PRODUCTION=true`.

Hal yang perlu diketahui:

- Potongan Midtrans ditanggung bank sampah. Warga membayar Rp 50.000 dan saldonya bertambah Rp 50.000, tetapi yang masuk ke rekening Anda lebih kecil.
- Pengembalian dana yang dilakukan di dashboard Midtrans tidak otomatis mengurangi saldo warga.
- Kartu kredit dan paylater sengaja tidak ditawarkan.

## Masuk dengan Google

1. Di https://console.cloud.google.com, buat proyek dan isi OAuth consent screen.
2. Buat OAuth Client ID jenis **Web application**. ID ini diisi ke `GOOGLE_CLIENT_ID`.
3. Di proyek yang sama, buat Client ID jenis **Android** dengan nama paket `com.resik.client` dan sidik jari SHA-1 kunci rilis. Bila aplikasi dipasang lewat Play Store, daftarkan juga SHA-1 dari Play Console > App signing.
   ```bash
   keytool -list -v -keystore resik-release-key.jks
   ```
4. `docker compose up -d`. Tombolnya muncul setelah aplikasi dibuka ulang.

## Cadangan database

Kontainer `cadangan` menyimpan salinan tiap hari di `/opt/resik/cadangan` selama 14 hari. Salinan ini ada di server yang sama, jadi salin berkala ke tempat lain. Isinya data pribadi warga.

```bash
docker compose logs cadangan
docker compose run --rm cadangan sekali
```

Memulihkan akan **mengganti isi database** dengan isi cadangan:

```bash
docker compose stop api
docker compose exec -T db pg_restore -U resik -d resik --clean --if-exists --single-transaction < cadangan/NAMA-BERKAS.dump
docker compose start api
```

## Rilis Android

1. Buat kunci rilis di komputer Anda. Anda mengetik sendiri password-nya.
   ```powershell
   .\scripts\buat-kunci-rilis.ps1
   ```
2. Simpan `resik-release-key.jks` dan password-nya di dua tempat. Kunci yang hilang membuat aplikasi di luar Play Store tidak bisa diperbarui.
3. Bangun berkasnya:
   ```powershell
   cd android-client
   .\gradlew.bat bundleRelease assembleRelease
   ```
   AAB untuk Play Store ada di `app/build/outputs/bundle/release`, APK di `app/build/outputs/apk/release`.
4. Di Play Console, isi alamat kebijakan privasi `https://api.contoh.id/privasi` dan halaman hapus akun `https://api.contoh.id/hapus-akun`.
## Perintah harian

```bash
docker compose logs -f api
curl http://localhost:8081/api/sampah
docker compose restart api
```