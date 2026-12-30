-- V5: perbaikan tipe kolom, keamanan akun, dan tabel untuk fitur yang sebelumnya hanya data contoh.

-- 1) Enum native PostgreSQL menolak nilai VARCHAR yang dikirim JPA, sehingga di database baru
--    penjemputan/notifikasi/transaksi gagal disimpan. USING ::text aman walau kolom sudah VARCHAR.
ALTER TABLE users ALTER COLUMN role DROP DEFAULT;
ALTER TABLE users ALTER COLUMN role TYPE VARCHAR(20) USING role::text;
ALTER TABLE users ALTER COLUMN role SET DEFAULT 'MASYARAKAT';

ALTER TABLE penjemputan ALTER COLUMN status DROP DEFAULT;
ALTER TABLE penjemputan ALTER COLUMN status TYPE VARCHAR(20) USING status::text;
ALTER TABLE penjemputan ALTER COLUMN status SET DEFAULT 'MENUNGGU';

ALTER TABLE transaksi ALTER COLUMN status DROP DEFAULT;
ALTER TABLE transaksi ALTER COLUMN status TYPE VARCHAR(20) USING status::text;
ALTER TABLE transaksi ALTER COLUMN status SET DEFAULT 'PENDING';

ALTER TABLE notifikasi ALTER COLUMN status DROP DEFAULT;
ALTER TABLE notifikasi ALTER COLUMN status TYPE VARCHAR(20) USING status::text;
ALTER TABLE notifikasi ALTER COLUMN status SET DEFAULT 'TERKIRIM';

-- 2) Keamanan akun
ALTER TABLE users ADD COLUMN IF NOT EXISTS is_active BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE users ADD COLUMN IF NOT EXISTS wajib_ganti_password BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE users ADD COLUMN IF NOT EXISTS versi_token INT NOT NULL DEFAULT 0;
ALTER TABLE users ADD COLUMN IF NOT EXISTS reset_diminta_at TIMESTAMP;

-- Akun bawaan memakai password yang tertulis di repositori: paksa ganti saat login berikutnya.
UPDATE users SET wajib_ganti_password = TRUE
WHERE password IN (
    '$2a$10$Md4HzL.S7RxBaW/7.Tb4WuOYEm6GolDVq9oVjfi1OIkIBIxxx4woe',
    '$2a$10$MKuCTx317pEUfCr1Kh1Lp.5D2NL018BER9QoqXk7DiCzhIQgg7dP.'
)
-- Dua akun ini dibuat manual di server, tetapi password-nya juga pernah tertulis di README.
OR LOWER(email) IN ('admin2@resik.id', 'test@resik.id');

-- 3) Berkas gambar (foto profil, foto sampah, bukti timbangan)
CREATE TABLE IF NOT EXISTS berkas (
    id UUID PRIMARY KEY,
    pemilik_id BIGINT NOT NULL REFERENCES users(id),
    tipe_konten VARCHAR(50) NOT NULL,
    data BYTEA NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_berkas_pemilik ON berkas(pemilik_id);
ALTER TABLE users ADD COLUMN IF NOT EXISTS foto_id UUID REFERENCES berkas(id);

-- 4) Unit bank sampah: verifikasi, komisi, kapasitas, rekening
ALTER TABLE lokasi_bank_sampah ADD COLUMN IF NOT EXISTS status VARCHAR(20) NOT NULL DEFAULT 'AKTIF';
ALTER TABLE lokasi_bank_sampah ADD COLUMN IF NOT EXISTS pengelola VARCHAR(255);
ALTER TABLE lokasi_bank_sampah ADD COLUMN IF NOT EXISTS rekening VARCHAR(255);
ALTER TABLE lokasi_bank_sampah ADD COLUMN IF NOT EXISTS komisi_persen DECIMAL(5,2) NOT NULL DEFAULT 0;
ALTER TABLE lokasi_bank_sampah ADD COLUMN IF NOT EXISTS kapasitas_harian INT NOT NULL DEFAULT 0;
UPDATE lokasi_bank_sampah SET status = 'NONAKTIF' WHERE is_active = FALSE;

-- 5) Penjemputan: unit tujuan, foto, dan versi untuk mencegah kredit saldo ganda saat akses bersamaan
ALTER TABLE penjemputan ADD COLUMN IF NOT EXISTS lokasi_id BIGINT REFERENCES lokasi_bank_sampah(id);
ALTER TABLE penjemputan ADD COLUMN IF NOT EXISTS foto_id UUID REFERENCES berkas(id);
ALTER TABLE penjemputan ADD COLUMN IF NOT EXISTS foto_bukti_id UUID REFERENCES berkas(id);
ALTER TABLE penjemputan ADD COLUMN IF NOT EXISTS versi BIGINT NOT NULL DEFAULT 0;
CREATE INDEX IF NOT EXISTS idx_penjemputan_lokasi ON penjemputan(lokasi_id);

-- 6) Pencairan saldo: MENUNGGU -> DIBAYAR / DITOLAK (saldo dikembalikan)
ALTER TABLE dompet_transaksi ADD COLUMN IF NOT EXISTS status_pencairan VARCHAR(20);
ALTER TABLE dompet_transaksi ADD COLUMN IF NOT EXISTS rekening VARCHAR(255);
CREATE INDEX IF NOT EXISTS idx_dompet_transaksi_pencairan ON dompet_transaksi(status_pencairan);

-- 7) Voucher & penukaran poin
CREATE TABLE IF NOT EXISTS voucher (
    id BIGSERIAL PRIMARY KEY,
    nama VARCHAR(255) NOT NULL,
    deskripsi TEXT,
    poin INT NOT NULL CHECK (poin > 0),
    stok INT NOT NULL CHECK (stok >= 0),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS penukaran_voucher (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    voucher_id BIGINT NOT NULL REFERENCES voucher(id),
    poin INT NOT NULL,
    kode VARCHAR(32) NOT NULL UNIQUE,
    status VARCHAR(20) NOT NULL DEFAULT 'AKTIF',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_penukaran_user ON penukaran_voucher(user_id);

-- 8) Penjualan stok ke pengepul (stok = berat hasil timbang - berat terjual)
CREATE TABLE IF NOT EXISTS penjualan_stok (
    id BIGSERIAL PRIMARY KEY,
    kategori VARCHAR(50) NOT NULL,
    berat DECIMAL(12,2) NOT NULL CHECK (berat > 0),
    harga_per_kg DECIMAL(12,2) NOT NULL CHECK (harga_per_kg >= 0),
    pengepul VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
