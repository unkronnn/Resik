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

    private final PenjemputanRepository penjemputanRepo;
    private final DetailPenjemputanRepository detailRepo;
    private final SampahRepository sampahRepo;
    private final UserRepository userRepo;
    private final TransaksiRepository transaksiRepo;
    private final NotifikasiRepository notifRepo;
    private final DompetService dompetService;
    private final AuditLogService auditLogService;

    public PenjemputanService(PenjemputanRepository penjemputanRepo,
                              DetailPenjemputanRepository detailRepo,
                              SampahRepository sampahRepo,
                              UserRepository userRepo,
                              TransaksiRepository transaksiRepo,
                              NotifikasiRepository notifRepo,
                              DompetService dompetService,
                              AuditLogService auditLogService) {
        this.penjemputanRepo = penjemputanRepo;
        this.detailRepo = detailRepo;
        this.sampahRepo = sampahRepo;
        this.userRepo = userRepo;
        this.transaksiRepo = transaksiRepo;
        this.notifRepo = notifRepo;
        this.dompetService = dompetService;
        this.auditLogService = auditLogService;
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
            }
        }
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User tidak ditemukan"));

        Penjemputan p = new Penjemputan();
        p.setUser(user);
        p.setTanggalJemput(req.tanggalJemput() != null ? req.tanggalJemput() : LocalDate.now());
        p.setWaktuJemput(req.waktuJemput());
        p.setAlamat(req.alamat().trim());
        p.setCatatan(req.catatan());
        p.setLatitude(req.latitude());
        p.setLongitude(req.longitude());
        p.setQrCode("RESIK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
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
        n.setPesan("Penjemputan sampah Anda telah dijadwalkan pada " + p.getTanggalJemput());
        notifRepo.save(n);

        auditLogService.record(user.getNama(), "CREATE_PENJEMPUTAN", "Penjemputan #" + p.getId() + " di " + p.getAlamat());
        return p;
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
        p.setStatus(status);
        Penjemputan saved = penjemputanRepo.save(p);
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

        p.setPetugas(petugas);
        p.setStatus(Penjemputan.PenjemputanStatus.DIJADWALKAN);
        p = penjemputanRepo.save(p);

        Notifikasi n = new Notifikasi();
        n.setUser(p.getUser());
        n.setJudul("Petugas Ditugaskan");
        n.setPesan("Petugas " + petugas.getNama() + " akan menjemput sampah Anda pada " + p.getTanggalJemput());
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
            throw new IllegalStateException("Penjemputan #" + p.getId() + " sudah selesai ditimbang (double-credit dicegah)");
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

        BigDecimal total = BigDecimal.ZERO;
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
        masyarakat.setSaldoDompet(currentSaldo.add(total));
        masyarakat.setPoinReward(currentPoin + poinBaru);
        userRepo.save(masyarakat);

        dompetService.recordSetoranCredit(masyarakat, total, t, "Setoran Sampah #" + p.getId());

        Notifikasi n = new Notifikasi();
        n.setUser(masyarakat);
        n.setJudul("Setoran Selesai");
        n.setPesan("Setoran sampah Anda selesai. Total: Rp" + total + " telah masuk ke dompet digital.");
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
            if (currentSaldo.compareTo(total) < 0) {
                throw new IllegalStateException("Void ditolak: saldo masyarakat kurang dari nilai transaksi Rp " + total);
            }
            int poinReversal = total.divideToIntegralValue(BigDecimal.valueOf(1000)).intValue();
            int currentPoin = masyarakat.getPoinReward() != null ? masyarakat.getPoinReward() : 0;

            masyarakat.setSaldoDompet(currentSaldo.subtract(total));
            masyarakat.setPoinReward(Math.max(0, currentPoin - poinReversal));
            userRepo.save(masyarakat);

            trx.setStatus(Transaksi.TransaksiStatus.GAGAL);
            transaksiRepo.save(trx);

            dompetService.recordReversal(masyarakat, total, trx, "Reversal / Void Penjemputan #" + p.getId());

            Notifikasi n = new Notifikasi();
            n.setUser(masyarakat);
            n.setJudul("Transaksi Dibatalkan");
            n.setPesan("Setoran #" + p.getId() + " dibatalkan (void). Saldo Rp" + total + " disesuaikan kembali.");
            notifRepo.save(n);
        }

        p.setStatus(Penjemputan.PenjemputanStatus.DIBATALKAN);
        Penjemputan saved = penjemputanRepo.save(p);
        auditLogService.record(actor != null ? actor : "Admin", "VOID", "Void / batalkan penjemputan #" + penjemputanId);
        return saved;
    }
}
