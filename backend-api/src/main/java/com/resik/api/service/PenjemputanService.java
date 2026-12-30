package com.resik.api.service;

import com.resik.api.dto.PenjemputanDtos;
import com.resik.api.entity.*;
import com.resik.api.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Service
public class PenjemputanService {

    private static final java.time.ZoneId ZONA = java.time.ZoneId.of("Asia/Jakarta");
    private static final BigDecimal BERAT_MAKS = new BigDecimal("5000");

    private final PenjemputanRepository penjemputanRepo;
    private final DetailPenjemputanRepository detailRepo;
    private final SampahRepository sampahRepo;
    private final UserRepository userRepo;
    private final TransaksiRepository transaksiRepo;
    private final NotifikasiRepository notifRepo;
    private final DompetService dompetService;
    private final AuditLogService auditLogService;
    private final LokasiService lokasiService;

    public PenjemputanService(PenjemputanRepository penjemputanRepo,
                              DetailPenjemputanRepository detailRepo,
                              SampahRepository sampahRepo,
                              UserRepository userRepo,
                              TransaksiRepository transaksiRepo,
                              NotifikasiRepository notifRepo,
                              DompetService dompetService,
                              AuditLogService auditLogService,
                              LokasiService lokasiService) {
        this.penjemputanRepo = penjemputanRepo;
        this.detailRepo = detailRepo;
        this.sampahRepo = sampahRepo;
        this.userRepo = userRepo;
        this.transaksiRepo = transaksiRepo;
        this.notifRepo = notifRepo;
        this.dompetService = dompetService;
        this.auditLogService = auditLogService;
        this.lokasiService = lokasiService;
    }

    @Transactional
    public Penjemputan createPenjemputan(Long userId, PenjemputanDtos.CreateRequest req) {
        if (req == null) {
            throw new IllegalArgumentException("Data penjemputan wajib diisi");
        }
        if (req.alamat() == null || req.alamat().isBlank()) {
            throw new IllegalArgumentException("Alamat penjemputan wajib diisi");
        }
        if (req.details() != null) {
            for (PenjemputanDtos.DetailRequest dr : req.details()) {
                if (dr == null) continue;
                if (dr.estimasiBerat() != null && dr.estimasiBerat().compareTo(BigDecimal.ZERO) <= 0) {
                    throw new IllegalArgumentException("Estimasi berat sampah harus lebih besar dari 0 kg");
                }
                pastikanBeratWajar(dr.estimasiBerat());
            }
        }
        if (req.alamat().trim().length() > 255) {
            throw new IllegalArgumentException("Alamat penjemputan maksimal 255 karakter");
        }
        LocalDate hariIni = LocalDate.now(ZONA);
        if (req.tanggalJemput() != null && (req.tanggalJemput().isBefore(hariIni) || req.tanggalJemput().isAfter(hariIni.plusDays(90)))) {
            throw new IllegalArgumentException("Tanggal penjemputan harus antara hari ini dan 90 hari ke depan");
        }

        User user = userRepo.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User tidak ditemukan"));
        if (user.getSaldoDompet() != null && user.getSaldoDompet().signum() < 0) {
            throw new IllegalStateException("Saldo Anda kurang " + rupiah(user.getSaldoDompet().negate()) + ". Isi saldo dulu sebelum meminta jemput lagi.");
        }

        Penjemputan p = new Penjemputan();
        p.setUser(user);
        p.setTanggalJemput(req.tanggalJemput() != null ? req.tanggalJemput() : hariIni);
        p.setWaktuJemput(req.waktuJemput());
        p.setAlamat(req.alamat().trim());
        p.setCatatan(req.catatan());
        p.setLatitude(req.latitude());
        p.setLongitude(req.longitude());
        p.setLokasi(lokasiService.pilihUntukPenjemputan(req.lokasiId(), req.latitude(), req.longitude(), p.getTanggalJemput()));
        p.setFotoId(req.fotoId());
        p.setQrCode("RESIK-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase());
        p.setStatus(Penjemputan.PenjemputanStatus.MENUNGGU);

        p = penjemputanRepo.save(p);

        if (req.details() != null) {
            for (PenjemputanDtos.DetailRequest dr : req.details()) {
                if (dr == null || dr.sampahId() == null) continue;
                Sampah s = sampahRepo.findById(dr.sampahId())
                        .orElseThrow(() -> new IllegalArgumentException("Sampah tidak ditemukan"));
                DetailPenjemputan dp = new DetailPenjemputan();
                dp.setPenjemputan(p);
                dp.setSampah(s);
                dp.setEstimasiBerat(dr.estimasiBerat());
                detailRepo.save(dp);
                p.getDetailList().add(dp);
            }
        }

        Notifikasi n = new Notifikasi();
        n.setUser(user);
        n.setJudul("Penjemputan Dibuat");
        n.setPesan("Permintaan penjemputan Anda tercatat untuk tanggal " + tanggal(p.getTanggalJemput()));
        notifRepo.save(n);

        auditLogService.record(user.getNama(), "CREATE_PENJEMPUTAN", "Penjemputan #" + p.getId() + " di " + p.getAlamat());
        return p;
    }

    /** Penjemputan yang belum ditugaskan menjadi milik petugas yang mengerjakannya, supaya uang dan timbangannya jelas siapa yang pegang. */
    @Transactional
    public void ambilTugas(Long id, Long petugasId) {
        Penjemputan p = penjemputanRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Penjemputan tidak ditemukan"));
        if (p.getPetugas() != null || p.getStatus() == Penjemputan.PenjemputanStatus.SELESAI || p.getStatus() == Penjemputan.PenjemputanStatus.DIBATALKAN) return;
        p.setPetugas(userRepo.findById(petugasId).orElseThrow(() -> new IllegalArgumentException("Petugas tidak ditemukan")));
        penjemputanRepo.save(p);
    }

    /** Warga hanya boleh membatalkan permintaannya sendiri selama petugas belum berangkat. */
    @Transactional
    public Penjemputan batalkanOlehPemilik(Long id, Long userId) {
        Penjemputan p = penjemputanRepo.findById(id)
                .filter(x -> x.getUser() != null && Objects.equals(x.getUser().getId(), userId))
                .orElseThrow(() -> new IllegalArgumentException("Penjemputan tidak ditemukan"));
        if (p.getStatus() != Penjemputan.PenjemputanStatus.MENUNGGU && p.getStatus() != Penjemputan.PenjemputanStatus.DIJADWALKAN) {
            throw new IllegalStateException("Penjemputan berstatus " + p.getStatus() + " tidak bisa dibatalkan");
        }
        p.setStatus(Penjemputan.PenjemputanStatus.DIBATALKAN);
        Penjemputan saved = penjemputanRepo.save(p);
        if (p.getPetugas() != null) {
            kirimNotif(p.getPetugas(), "Penjemputan Dibatalkan", "Warga membatalkan penjemputan #" + id + " di " + p.getAlamat());
        }
        auditLogService.record(p.getUser().getNama(), "BATAL_PENJEMPUTAN", "Warga membatalkan penjemputan #" + id);
        return saved;
    }

    private DetailPenjemputan rincianBaru(Penjemputan p, Long sampahId) {
        Sampah s = sampahRepo.findById(sampahId)
                .orElseThrow(() -> new IllegalArgumentException("Sampah tidak ditemukan"));
        DetailPenjemputan dp = new DetailPenjemputan();
        dp.setPenjemputan(p);
        dp.setSampah(s);
        p.getDetailList().add(dp);
        return dp;
    }

    private static final java.util.Locale ID = java.util.Locale.forLanguageTag("id-ID");

    private static String tanggal(java.time.LocalDate t) {
        return java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy", ID).format(t);
    }

    private static String rupiah(java.math.BigDecimal n) {
        return "Rp " + String.format(ID, "%,.0f", n);
    }

    private void kirimNotif(User penerima, String judul, String pesan) {
        if (penerima == null) return;
        Notifikasi n = new Notifikasi();
        n.setUser(penerima);
        n.setJudul(judul);
        n.setPesan(pesan);
        notifRepo.save(n);
    }

    private static void pastikanBeratWajar(BigDecimal kg) {
        if (kg != null && kg.compareTo(BERAT_MAKS) > 0) {
            throw new IllegalArgumentException("Berat maksimal " + BERAT_MAKS + " kg per rincian");
        }
    }

    public List<Penjemputan> getByUser(Long userId) {
        return penjemputanRepo.findByUserId(userId);
    }

    public List<Penjemputan> getByStatus(Penjemputan.PenjemputanStatus status) {
        return penjemputanRepo.findByStatus(status);
    }

    public List<Penjemputan> getAll() {
        return penjemputanRepo.findAllWithRelations();
    }

    public List<Penjemputan> search(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return penjemputanRepo.findAllWithRelations();
        }
        return penjemputanRepo.searchByKeyword(keyword.trim());
    }

    public Optional<Penjemputan> getByQrCode(String qrCode) {
        return penjemputanRepo.findByQrCode(qrCode);
    }

    @Transactional
    public Penjemputan updateStatus(Long id, Penjemputan.PenjemputanStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Status penjemputan wajib diisi");
        }
        if (status == Penjemputan.PenjemputanStatus.DIBATALKAN) {
            return batalkanTransaksi(id, "Admin");
        }
        if (status == Penjemputan.PenjemputanStatus.SELESAI) {
            throw new IllegalStateException("Status SELESAI hanya dapat diproses melalui penimbangan aktual (timbangSampah)");
        }
        Penjemputan p = penjemputanRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Penjemputan tidak ditemukan"));
        if (p.getStatus() == Penjemputan.PenjemputanStatus.SELESAI
                || p.getStatus() == Penjemputan.PenjemputanStatus.DIBATALKAN) {
            throw new IllegalStateException("Status penjemputan #" + id + " sudah final (" + p.getStatus() + ")");
        }
        if (status.ordinal() <= p.getStatus().ordinal()) {
            throw new IllegalStateException("Status tidak bisa mundur dari " + p.getStatus() + " ke " + status);
        }
        p.setStatus(status);
        Penjemputan saved = penjemputanRepo.save(p);
        if (status == Penjemputan.PenjemputanStatus.DIPROSES) {
            kirimNotif(p.getUser(), "Petugas Menuju Lokasi", "Penjemputan #" + id + " sedang diproses. Siapkan QR Anda untuk dipindai petugas.");
        }
        auditLogService.record("Admin", "UPDATE_STATUS", "Status penjemputan #" + id + " -> " + status);
        return saved;
    }

    @Transactional
    public Penjemputan assignPetugas(Long penjemputanId, Long petugasId) {
        Penjemputan p = penjemputanRepo.findById(penjemputanId)
                .orElseThrow(() -> new IllegalArgumentException("Penjemputan tidak ditemukan"));
        if (p.getStatus() == Penjemputan.PenjemputanStatus.SELESAI
                || p.getStatus() == Penjemputan.PenjemputanStatus.DIBATALKAN) {
            throw new IllegalStateException("Penjemputan #" + penjemputanId + " tidak dapat ditugaskan ulang");
        }
        User petugas = userRepo.findById(petugasId)
                .orElseThrow(() -> new IllegalArgumentException("Petugas tidak ditemukan"));
        if ("MASYARAKAT".equals(petugas.getRole()) || !petugas.isAktif()) {
            throw new IllegalArgumentException("Akun tersebut bukan petugas aktif");
        }

        p.setPetugas(petugas);
        // Penjemputan yang sudah berjalan boleh berganti petugas tanpa mengulang status.
        if (p.getStatus() == Penjemputan.PenjemputanStatus.MENUNGGU) p.setStatus(Penjemputan.PenjemputanStatus.DIJADWALKAN);
        p = penjemputanRepo.save(p);

        Notifikasi n = new Notifikasi();
        n.setUser(p.getUser());
        n.setJudul("Petugas Ditugaskan");
        n.setPesan(petugas.getNama() + " akan menjemput sampah Anda pada " + tanggal(p.getTanggalJemput()));
        notifRepo.save(n);

        auditLogService.record("Admin", "ASSIGN_PETUGAS", "Tugaskan " + petugas.getNama() + " ke penjemputan #" + penjemputanId);
        return p;
    }

    @Transactional
    public Transaksi timbangSampah(PenjemputanDtos.TimbangRequest req) {
        if (req == null || req.penjemputanId() == null) {
            throw new IllegalArgumentException("ID penjemputan wajib diisi");
        }
        Penjemputan p = penjemputanRepo.findById(req.penjemputanId())
                .orElseThrow(() -> new IllegalArgumentException("Penjemputan tidak ditemukan"));

        if (p.getStatus() == Penjemputan.PenjemputanStatus.SELESAI) {
            throw new IllegalStateException("Penjemputan #" + p.getId() + " sudah selesai ditimbang (tagihan ganda dicegah)");
        }
        if (p.getStatus() == Penjemputan.PenjemputanStatus.DIBATALKAN) {
            throw new IllegalStateException("Penjemputan #" + p.getId() + " sudah dibatalkan");
        }
        if (p.getTransaksi() != null && p.getTransaksi().getStatus() == Transaksi.TransaksiStatus.BERHASIL) {
            throw new IllegalStateException("Transaksi untuk penjemputan #" + p.getId() + " sudah tercatat");
        }

        if (req.details() == null || req.details().isEmpty()) {
            throw new IllegalArgumentException("Minimal satu rincian timbangan sampah wajib diisi");
        }

        p.setStatus(Penjemputan.PenjemputanStatus.DIPROSES);

        if (req.fotoBuktiId() != null) p.setFotoBuktiId(req.fotoBuktiId());
        BigDecimal total = BigDecimal.ZERO;
        java.util.Set<Long> sudahDihitung = new java.util.HashSet<>();
        for (PenjemputanDtos.TimbangDetail td : req.details()) {
            if (td == null || (td.detailId() == null && td.sampahId() == null)) {
                throw new IllegalArgumentException("ID rincian penjemputan wajib diisi");
            }
            if (td.beratAktual() == null || td.beratAktual().compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Berat aktual harus lebih besar dari 0");
            }
            pastikanBeratWajar(td.beratAktual());
            DetailPenjemputan dp = td.detailId() != null
                    ? detailRepo.findById(td.detailId())
                            .orElseThrow(() -> new IllegalArgumentException("Detail penjemputan tidak ditemukan"))
                    : rincianBaru(p, td.sampahId());
            if (td.detailId() != null && !sudahDihitung.add(td.detailId())) {
                throw new IllegalArgumentException("Rincian #" + td.detailId() + " dikirim dua kali");
            }
            if (dp.getPenjemputan() == null || !Objects.equals(dp.getPenjemputan().getId(), p.getId())) {
                throw new IllegalArgumentException("Detail penjemputan #" + td.detailId() + " bukan milik penjemputan #" + p.getId());
            }
            if (dp.getSampah() == null || dp.getSampah().getHargaPerKg() == null) {
                throw new IllegalStateException("Data tarif sampah pada detail #" + dp.getId() + " tidak lengkap");
            }
            dp.setBeratAktual(td.beratAktual());
            BigDecimal subtotal = td.beratAktual().multiply(dp.getSampah().getHargaPerKg());
            dp.setSubtotal(subtotal);
            detailRepo.save(dp);
            total = total.add(subtotal);
        }

        if (p.getUser() == null) {
            throw new IllegalStateException("Data masyarakat pada penjemputan #" + p.getId() + " tidak ditemukan");
        }

        p = penjemputanRepo.save(p);

        Transaksi t = new Transaksi();
        t.setPenjemputan(p);
        t.setTotalHarga(total);
        t.setDitagih(true);
        t.setStatus(Transaksi.TransaksiStatus.BERHASIL);
        t = transaksiRepo.save(t);

        p.setStatus(Penjemputan.PenjemputanStatus.SELESAI);
        p.setTransaksi(t);
        penjemputanRepo.save(p);

        User masyarakat = userRepo.findByIdForUpdate(p.getUser().getId())
                .orElse(p.getUser());
        BigDecimal currentSaldo = masyarakat.getSaldoDompet() != null ? masyarakat.getSaldoDompet() : BigDecimal.ZERO;
        int currentPoin = masyarakat.getPoinReward() != null ? masyarakat.getPoinReward() : 0;
        int poinBaru = total.divideToIntegralValue(BigDecimal.valueOf(1000)).intValue();
        // Sampah sudah terlanjur diangkut, jadi saldo yang kurang dicatat minus dan dilunasi lewat isi saldo.
        BigDecimal sisa = currentSaldo.subtract(total);
        masyarakat.setSaldoDompet(sisa);
        masyarakat.setPoinReward(currentPoin + poinBaru);
        userRepo.save(masyarakat);

        dompetService.recordBiaya(masyarakat, total, t, "Biaya setoran #" + p.getId());

        Notifikasi n = new Notifikasi();
        n.setUser(masyarakat);
        n.setJudul("Setoran Selesai");
        n.setPesan("Biaya " + rupiah(total) + " dipotong dari saldo Anda."
                + (sisa.signum() < 0 ? " Saldo kurang " + rupiah(sisa.negate()) + ", isi dulu sebelum meminta jemput lagi." : ""));
        notifRepo.save(n);

        auditLogService.record("Petugas", "TIMBANG", "Timbang penjemputan #" + p.getId() + " total Rp " + total);
        return t;
    }

    @Transactional
    public Penjemputan batalkanTransaksi(Long penjemputanId, String actor) {
        if (penjemputanId == null) {
            throw new IllegalArgumentException("ID penjemputan wajib diisi");
        }
        Penjemputan p = penjemputanRepo.findById(penjemputanId)
                .orElseThrow(() -> new IllegalArgumentException("Penjemputan tidak ditemukan"));
        if (p.getStatus() == Penjemputan.PenjemputanStatus.DIBATALKAN) {
            throw new IllegalStateException("Penjemputan #" + penjemputanId + " sudah dibatalkan sebelumnya");
        }

        Transaksi trx = p.getTransaksi();
        if (trx != null && trx.getStatus() == Transaksi.TransaksiStatus.BERHASIL) {
            if (p.getUser() == null) {
                throw new IllegalStateException("Data masyarakat pada penjemputan #" + penjemputanId + " tidak ditemukan");
            }
            BigDecimal total = trx.getTotalHarga() != null ? trx.getTotalHarga() : BigDecimal.ZERO;
            User masyarakat = userRepo.findByIdForUpdate(p.getUser().getId())
                    .orElse(p.getUser());
            BigDecimal currentSaldo = masyarakat.getSaldoDompet() != null ? masyarakat.getSaldoDompet() : BigDecimal.ZERO;
            // Setoran lama dulu menambah saldo warga; pembatalannya menarik uang itu kembali.
            boolean ditagih = trx.isDitagih();
            if (!ditagih && currentSaldo.compareTo(total) < 0) {
                throw new IllegalStateException("Void ditolak: saldo masyarakat kurang dari nilai transaksi Rp " + total);
            }
            int poinReversal = total.divideToIntegralValue(BigDecimal.valueOf(1000)).intValue();
            int currentPoin = masyarakat.getPoinReward() != null ? masyarakat.getPoinReward() : 0;

            masyarakat.setSaldoDompet(ditagih ? currentSaldo.add(total) : currentSaldo.subtract(total));
            masyarakat.setPoinReward(Math.max(0, currentPoin - poinReversal));
            userRepo.save(masyarakat);

            trx.setStatus(Transaksi.TransaksiStatus.GAGAL);
            transaksiRepo.save(trx);

            if (ditagih) dompetService.recordKredit(masyarakat, total, trx, "Pengembalian biaya setoran #" + p.getId());
            else dompetService.recordReversal(masyarakat, total, trx, "Reversal / Void Penjemputan #" + p.getId());

            Notifikasi n = new Notifikasi();
            n.setUser(masyarakat);
            n.setJudul("Transaksi Dibatalkan");
            n.setPesan("Setoran #" + p.getId() + " dibatalkan. " + rupiah(total) + (ditagih ? " dikembalikan ke saldo Anda." : " ditarik kembali dari saldo Anda."));
            notifRepo.save(n);
        }

        p.setStatus(Penjemputan.PenjemputanStatus.DIBATALKAN);
        Penjemputan saved = penjemputanRepo.save(p);
        auditLogService.record(actor != null ? actor : "Admin", "VOID", "Void / batalkan penjemputan #" + penjemputanId);
        return saved;
    }
}
