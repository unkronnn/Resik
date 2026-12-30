-- V7: warga membayar biaya setoran dari saldo yang diisi lebih dulu.

-- Transaksi lama menambah saldo warga, transaksi baru memotongnya. Penanda ini dipakai saat transaksi dibatalkan.
ALTER TABLE transaksi ADD COLUMN IF NOT EXISTS ditagih BOOLEAN NOT NULL DEFAULT FALSE;

-- Pengaturan yang bisa diubah admin, misalnya rekening tujuan isi saldo.
CREATE TABLE IF NOT EXISTS pengaturan (
    kunci VARCHAR(50) PRIMARY KEY,
    nilai VARCHAR(255) NOT NULL
);