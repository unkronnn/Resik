-- V8: login dengan nomor WA, username, atau Google; pembayaran online, kode unik, bukti transfer, dan kas petugas.

ALTER TABLE users ADD COLUMN IF NOT EXISTS username VARCHAR(30);
ALTER TABLE users ADD COLUMN IF NOT EXISTS telp_login VARCHAR(20);
ALTER TABLE users ADD COLUMN IF NOT EXISTS google_sub VARCHAR(64);
-- Akun yang dibuat lewat Google belum punya password sampai pemiliknya membuat sendiri.
ALTER TABLE users ADD COLUMN IF NOT EXISTS tanpa_password BOOLEAN NOT NULL DEFAULT FALSE;

-- Nomor lama disamakan bentuknya menjadi 62xxx. Nomor yang dipakai lebih dari satu akun tidak bisa dipakai login.
WITH rapi AS (
    SELECT id, regexp_replace(regexp_replace(COALESCE(no_telp, ''), '[^0-9]', '', 'g'), '^(0|(?=8))', '62') AS nomor FROM users
), tunggal AS (
    SELECT nomor, MIN(id) AS id FROM rapi WHERE nomor ~ '^[1-9][0-9]{8,14}$' GROUP BY nomor HAVING COUNT(*) = 1
)
UPDATE users u SET telp_login = t.nomor FROM tunggal t WHERE t.id = u.id;

CREATE UNIQUE INDEX IF NOT EXISTS uq_users_username ON users(username);
CREATE UNIQUE INDEX IF NOT EXISTS uq_users_telp_login ON users(telp_login);
CREATE UNIQUE INDEX IF NOT EXISTS uq_users_google_sub ON users(google_sub);

ALTER TABLE dompet_transaksi ADD COLUMN IF NOT EXISTS metode VARCHAR(20);
ALTER TABLE dompet_transaksi ADD COLUMN IF NOT EXISTS kode_unik INT;
ALTER TABLE dompet_transaksi ADD COLUMN IF NOT EXISTS bukti_id UUID REFERENCES berkas(id);
ALTER TABLE dompet_transaksi ADD COLUMN IF NOT EXISTS order_id VARCHAR(64);
ALTER TABLE dompet_transaksi ADD COLUMN IF NOT EXISTS url_bayar VARCHAR(500);
ALTER TABLE dompet_transaksi ADD COLUMN IF NOT EXISTS kedaluwarsa_at TIMESTAMP;
-- Uang tunai yang diterima petugas, sampai admin mencatatnya sudah disetor.
ALTER TABLE dompet_transaksi ADD COLUMN IF NOT EXISTS penerima_id BIGINT REFERENCES users(id);
ALTER TABLE dompet_transaksi ADD COLUMN IF NOT EXISTS disetor_at TIMESTAMP;
UPDATE dompet_transaksi SET metode = CASE WHEN rekening IS NULL THEN 'TUNAI' ELSE 'TRANSFER' END WHERE jenis = 'DEPOSIT' AND metode IS NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_dompet_transaksi_order ON dompet_transaksi(order_id);
CREATE UNIQUE INDEX IF NOT EXISTS uq_transfer_menunggu ON dompet_transaksi(jumlah) WHERE kode_unik IS NOT NULL AND status_pencairan = 'MENUNGGU';
CREATE INDEX IF NOT EXISTS idx_kas_petugas ON dompet_transaksi(penerima_id) WHERE disetor_at IS NULL;
