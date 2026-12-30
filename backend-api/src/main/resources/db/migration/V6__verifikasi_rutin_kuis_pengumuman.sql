-- V6: verifikasi timbangan oleh warga, setoran langsung, jemput rutin, kuis berpoin, dan pengumuman.

-- 1) Verifikasi hasil timbang dan ulasan
ALTER TABLE penjemputan ADD COLUMN IF NOT EXISTS konfirmasi VARCHAR(20);
ALTER TABLE penjemputan ADD COLUMN IF NOT EXISTS konfirmasi_at TIMESTAMP;
ALTER TABLE penjemputan ADD COLUMN IF NOT EXISTS nilai INT CHECK (nilai BETWEEN 1 AND 5);
ALTER TABLE penjemputan ADD COLUMN IF NOT EXISTS ulasan VARCHAR(500);
ALTER TABLE penjemputan ADD COLUMN IF NOT EXISTS tanggapan VARCHAR(500);

-- 2) Setoran langsung di unit. Kunci mencegah saldo masuk dua kali bila permintaan yang sama dikirim ulang.
ALTER TABLE penjemputan ADD COLUMN IF NOT EXISTS jenis VARCHAR(20) NOT NULL DEFAULT 'JEMPUT';
ALTER TABLE penjemputan ADD COLUMN IF NOT EXISTS kunci_setoran VARCHAR(64) UNIQUE;

-- 3) Jemput rutin dan pengingat sehari sebelumnya
CREATE TABLE IF NOT EXISTS jadwal_rutin (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    hari INT NOT NULL CHECK (hari BETWEEN 1 AND 7),
    selang_minggu INT NOT NULL DEFAULT 1 CHECK (selang_minggu IN (1, 2, 4)),
    waktu_jemput VARCHAR(50),
    alamat VARCHAR(255) NOT NULL,
    catatan VARCHAR(500),
    latitude DECIMAL(10,7),
    longitude DECIMAL(10,7),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    berikutnya DATE NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_jadwal_rutin_berikutnya ON jadwal_rutin(berikutnya) WHERE is_active;
CREATE INDEX IF NOT EXISTS idx_jadwal_rutin_user ON jadwal_rutin(user_id);
CREATE TABLE IF NOT EXISTS jadwal_rutin_detail (
    jadwal_id BIGINT NOT NULL REFERENCES jadwal_rutin(id) ON DELETE CASCADE,
    sampah_id BIGINT NOT NULL REFERENCES sampah(id) ON DELETE CASCADE,
    estimasi_berat DECIMAL(10,2) NOT NULL CHECK (estimasi_berat > 0)
);
ALTER TABLE penjemputan ADD COLUMN IF NOT EXISTS jadwal_rutin_id BIGINT REFERENCES jadwal_rutin(id) ON DELETE SET NULL;
ALTER TABLE penjemputan ADD COLUMN IF NOT EXISTS pengingat_at TIMESTAMP;
CREATE UNIQUE INDEX IF NOT EXISTS uq_penjemputan_rutin ON penjemputan(jadwal_rutin_id, tanggal_jemput);

-- 4) Hasil kuis harian yang berhadiah poin
CREATE TABLE IF NOT EXISTS kuis_hasil (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    tanggal DATE NOT NULL,
    benar INT NOT NULL,
    poin INT NOT NULL,
    UNIQUE (user_id, tanggal)
);

-- 5) Pengumuman yang pernah dikirim admin
CREATE TABLE IF NOT EXISTS pengumuman (
    id BIGSERIAL PRIMARY KEY,
    judul VARCHAR(100) NOT NULL,
    isi VARCHAR(1000) NOT NULL,
    sasaran VARCHAR(20) NOT NULL,
    penerima INT NOT NULL DEFAULT 0,
    pembuat VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
