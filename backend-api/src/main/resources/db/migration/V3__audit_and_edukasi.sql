-- Audit Log and Artikel Edukasi tables
CREATE TABLE IF NOT EXISTS audit_log (
    id BIGSERIAL PRIMARY KEY,
    admin_nama VARCHAR(255) NOT NULL,
    aksi VARCHAR(64) NOT NULL,
    detail TEXT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS artikel_edukasi (
    id BIGSERIAL PRIMARY KEY,
    judul VARCHAR(255) NOT NULL,
    kategori VARCHAR(50) NOT NULL,
    image_url VARCHAR(500),
    konten TEXT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_audit_log_created ON audit_log(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_artikel_edukasi_kategori ON artikel_edukasi(kategori);
CREATE INDEX IF NOT EXISTS idx_dompet_transaksi_dompet ON dompet_transaksi(dompet_id);
CREATE INDEX IF NOT EXISTS idx_transaksi_tanggal ON transaksi(tanggal);

INSERT INTO artikel_edukasi (judul, kategori, image_url, konten) VALUES
('Cara Memilah Sampah Organik Rumah Tangga', 'ORGANIK', '', 'Pisahkan sisa makanan, kulit buah, dan daun kering ke wadah tertutup agar dapat diolah menjadi kompos bernilai guna.'),
('Persiapan Botol Plastik PET Sebelum Dijemput', 'ANORGANIK', '', 'Kosongkan cairan, bilas ringan, lepas label bila memungkinkan, dan pipihkan botol plastik agar hemat ruang timbangan.'),
('Penanganan Aman Limbah B3 Rumah Tangga', 'B3', '', 'Simpan baterai bekas, lampu neon, dan komponen elektronik rusak dalam kotak kering terpisah dari sampah basah.');
