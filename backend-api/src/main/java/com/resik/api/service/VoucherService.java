package com.resik.api.service;

import com.resik.api.entity.Notifikasi;
import com.resik.api.entity.PenukaranVoucher;
import com.resik.api.entity.User;
import com.resik.api.entity.Voucher;
import com.resik.api.repository.NotifikasiRepository;
import com.resik.api.repository.PenukaranVoucherRepository;
import com.resik.api.repository.UserRepository;
import com.resik.api.repository.VoucherRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class VoucherService {

    private final VoucherRepository voucherRepo;
    private final PenukaranVoucherRepository penukaranRepo;
    private final UserRepository userRepo;
    private final NotifikasiRepository notifRepo;
    private final AuditLogService auditLog;

    public VoucherService(VoucherRepository voucherRepo, PenukaranVoucherRepository penukaranRepo, UserRepository userRepo,
                          NotifikasiRepository notifRepo, AuditLogService auditLog) {
        this.voucherRepo = voucherRepo;
        this.penukaranRepo = penukaranRepo;
        this.userRepo = userRepo;
        this.notifRepo = notifRepo;
        this.auditLog = auditLog;
    }

    public record VoucherRequest(String nama, String deskripsi, Integer poin, Integer stok, Boolean aktif) { }

    public List<Voucher> katalog() {
        return voucherRepo.findByAktifTrueOrderByPoinAsc();
    }

    public List<Voucher> semua() {
        return voucherRepo.findAll();
    }

    @Transactional
    public Voucher simpan(Long id, VoucherRequest req) {
        if (req == null || req.nama() == null || req.nama().isBlank()) throw new IllegalArgumentException("Nama voucher wajib diisi");
        if (req.poin() == null || req.poin() <= 0) throw new IllegalArgumentException("Harga poin harus lebih besar dari 0");
        if (req.stok() == null || req.stok() < 0) throw new IllegalArgumentException("Stok voucher tidak boleh negatif");
        Voucher v = id == null ? new Voucher()
                : voucherRepo.findByIdForUpdate(id).orElseThrow(() -> new IllegalArgumentException("Voucher tidak ditemukan"));
        v.setNama(req.nama().trim());
        v.setDeskripsi(req.deskripsi() == null ? "" : req.deskripsi().trim());
        v.setPoin(req.poin());
        v.setStok(req.stok());
        if (req.aktif() != null) v.setAktif(req.aktif());
        Voucher saved = voucherRepo.save(v);
        auditLog.record("Admin", id == null ? "CREATE_VOUCHER" : "UPDATE_VOUCHER", "Voucher #" + saved.getId() + " " + saved.getNama());
        return saved;
    }

    /** Voucher yang pernah ditukar hanya disembunyikan supaya riwayat warga tetap utuh. */
    @Transactional
    public void hapus(Long id) {
        Voucher v = voucherRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Voucher tidak ditemukan"));
        if (penukaranRepo.existsByVoucherId(id)) {
            v.setAktif(false);
            voucherRepo.save(v);
        } else {
            voucherRepo.delete(v);
        }
        auditLog.record("Admin", "DELETE_VOUCHER", "Hapus voucher #" + id + " " + v.getNama());
    }

    @Transactional
    public PenukaranVoucher tukar(Long voucherId, Long userId) {
        User user = userRepo.findByIdForUpdate(userId).orElseThrow(() -> new IllegalArgumentException("User tidak ditemukan"));
        Voucher v = voucherRepo.findByIdForUpdate(voucherId).filter(Voucher::isAktif)
                .orElseThrow(() -> new IllegalArgumentException("Voucher tidak tersedia"));
        if (v.getStok() <= 0) throw new IllegalStateException("Stok voucher sudah habis");
        int poin = user.getPoinReward() != null ? user.getPoinReward() : 0;
        if (poin < v.getPoin()) throw new IllegalStateException("Poin tidak cukup. Dibutuhkan " + v.getPoin() + " poin.");
        user.setPoinReward(poin - v.getPoin());
        userRepo.save(user);
        v.setStok(v.getStok() - 1);
        voucherRepo.save(v);
        PenukaranVoucher p = new PenukaranVoucher();
        p.setUser(user);
        p.setVoucher(v);
        p.setPoin(v.getPoin());
        p.setKode("VCR-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase());
        p = penukaranRepo.save(p);
        Notifikasi n = new Notifikasi();
        n.setUser(user);
        n.setJudul("Voucher Berhasil Ditukar");
        n.setPesan(v.getNama() + " ditukar dengan " + v.getPoin() + " poin. Kode: " + p.getKode());
        notifRepo.save(n);
        return p;
    }

    public List<PenukaranVoucher> milik(Long userId) {
        return penukaranRepo.findMilik(userId);
    }

    public List<PenukaranVoucher> semuaPenukaran() {
        return penukaranRepo.findSemua();
    }

    @Transactional
    public PenukaranVoucher tandaiDipakai(Long id) {
        PenukaranVoucher p = penukaranRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Penukaran tidak ditemukan"));
        if (!"AKTIF".equals(p.getStatus())) throw new IllegalStateException("Voucher ini sudah dipakai");
        p.setStatus("DIPAKAI");
        auditLog.record("Petugas", "PAKAI_VOUCHER", "Voucher " + p.getKode() + " ditandai dipakai");
        return penukaranRepo.save(p);
    }
}
