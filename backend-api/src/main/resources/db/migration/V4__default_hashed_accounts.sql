-- Default BCrypt-hashed accounts for RBAC verification (ADMIN and PETUGAS)
INSERT INTO users (nama, email, password, alamat, no_telp, role, nip, shift, area_tugas)
VALUES (
    'Admin RESIK',
    'admin@resik.id',
    '$2a$10$Md4HzL.S7RxBaW/7.Tb4WuOYEm6GolDVq9oVjfi1OIkIBIxxx4woe',
    'Jl. Resik Pusat No. 1, Bandung',
    '0812-0000-0001',
    'ADMIN',
    'ADM001',
    'PAGI',
    'ALL'
)
ON CONFLICT (email) DO NOTHING;

INSERT INTO users (nama, email, password, alamat, no_telp, role, nip, shift, area_tugas)
VALUES (
    'Petugas Bank Sampah',
    'petugas@resik.id',
    '$2a$10$MKuCTx317pEUfCr1Kh1Lp.5D2NL018BER9QoqXk7DiCzhIQgg7dP.',
    'Jl. Resik Operasional No. 2, Bandung',
    '0812-8888-9999',
    'PETUGAS',
    'PTG001',
    'PAGI',
    'Bandung Pusat'
)
ON CONFLICT (email) DO NOTHING;
