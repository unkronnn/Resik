package com.resik.api.service;

import com.resik.api.entity.DompetDigital;
import com.resik.api.entity.DompetTransaksi;
import com.resik.api.entity.Transaksi;
import com.resik.api.entity.User;
import com.resik.api.repository.DompetDigitalRepository;
import com.resik.api.repository.DompetTransaksiRepository;
import com.resik.api.repository.TransaksiRepository;
import com.resik.api.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.*;

@Service
public class DompetService {

    private final UserRepository userRepo;
    private final DompetDigitalRepository dompetRepo;
    private final DompetTransaksiRepository dompetTrxRepo;
    private final TransaksiRepository transaksiRepo;
    private final AuditLogService auditLogService;

    public DompetService(UserRepository userRepo,
                         DompetDigitalRepository dompetRepo,
                         DompetTransaksiRepository dompetTrxRepo,
                         TransaksiRepository transaksiRepo,
                         AuditLogService auditLogService) {
        this.userRepo = userRepo;
        this.dompetRepo = dompetRepo;
        this.dompetTrxRepo = dompetTrxRepo;
        this.transaksiRepo = transaksiRepo;
        this.auditLogService = auditLogService;
    }

    public Map<String, Object> getSaldo(Long userId) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User tidak ditemukan"));
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("saldo", safeAmount(user.getSaldoDompet()));
        res.put("poinReward", user.getPoinReward() != null ? user.getPoinReward() : 0);
        return res;
    }

    public List<Map<String, Object>> getAllSaldo() {
        List<User> users = userRepo.findAll();
        List<Map<String, Object>> result = new ArrayList<>();
        for (User u : users) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("userId", u.getId());
            m.put("nama", u.getNama());
            m.put("saldo", safeAmount(u.getSaldoDompet()));
            m.put("poin", u.getPoinReward() != null ? u.getPoinReward() : 0);
            result.add(m);
        }
        return result;
    }

    public List<Map<String, Object>> getRiwayat(Long userId) {
        List<DompetTransaksi> ledger = dompetTrxRepo.findByUserIdOrderByCreatedAtDesc(userId);
        if (!ledger.isEmpty()) {
            List<Map<String, Object>> out = new ArrayList<>();
            for (DompetTransaksi dt : ledger) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", dt.getId());
                m.put("jenis", dt.getJenis());
                m.put("jumlah", dt.getJumlah());
                m.put("totalHarga", dt.getJumlah());
                m.put("keterangan", dt.getDeskripsi());
                m.put("createdAt", dt.getCreatedAt() != null ? dt.getCreatedAt().toString() : "");
                out.add(m);
            }
            return out;
        }
        List<Transaksi> legacy = transaksiRepo.findByPenjemputanUserId(userId);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Transaksi t : legacy) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.getId());
            m.put("jenis", "KREDIT");
            m.put("jumlah", t.getTotalHarga());
            m.put("totalHarga", t.getTotalHarga());
            m.put("keterangan", "Setoran Sampah #" + (t.getPenjemputan() != null ? t.getPenjemputan().getId() : t.getId()));
            m.put("createdAt", t.getTanggal() != null ? t.getTanggal().toString() : "");
            out.add(m);
        }
        return out;
    }

    @Transactional
    public Map<String, Object> topup(Long userId, BigDecimal jumlah, String deskripsi) {
        validatePositiveAmount(jumlah);
        User user = userRepo.findByIdForUpdate(userId)
                .orElseThrow(() -> new IllegalArgumentException("User tidak ditemukan"));

        BigDecimal saldoBaru = safeAmount(user.getSaldoDompet()).add(jumlah);
        user.setSaldoDompet(saldoBaru);
        userRepo.save(user);

        DompetDigital dompet = getOrCreateDompetForUpdate(user);
        dompet.setSaldo(saldoBaru);
        dompetRepo.save(dompet);

        DompetTransaksi entry = new DompetTransaksi();
        entry.setDompet(dompet);
        entry.setJenis("KREDIT");
        entry.setJumlah(jumlah);
        entry.setDeskripsi(deskripsi != null && !deskripsi.isBlank() ? deskripsi : "Top-up saldo oleh Admin");
        dompetTrxRepo.save(entry);

        auditLogService.record("Admin", "TOPUP", "Top-up Rp " + jumlah + " ke user #" + userId + " (" + user.getNama() + ")");

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("status", "BERHASIL");
        res.put("saldoBaru", saldoBaru);
        return res;
    }

    @Transactional
    public Map<String, Object> tarik(Long userId, BigDecimal jumlah, String rekening) {
        validatePositiveAmount(jumlah);
        User user = userRepo.findByIdForUpdate(userId)
                .orElseThrow(() -> new IllegalArgumentException("User tidak ditemukan"));

        BigDecimal current = safeAmount(user.getSaldoDompet());
        if (current.compareTo(jumlah) < 0) {
            throw new IllegalStateException("Saldo tidak mencukupi");
        }

        BigDecimal saldoBaru = current.subtract(jumlah);
        user.setSaldoDompet(saldoBaru);
        userRepo.save(user);

        DompetDigital dompet = getOrCreateDompetForUpdate(user);
        dompet.setSaldo(saldoBaru);
        dompetRepo.save(dompet);

        DompetTransaksi entry = new DompetTransaksi();
        entry.setDompet(dompet);
        entry.setJenis("DEBIT");
        entry.setJumlah(jumlah);
        entry.setDeskripsi(rekening != null && !rekening.isBlank()
                ? "Penarikan saldo ke " + rekening
                : "Penarikan saldo dompet digital");
        dompetTrxRepo.save(entry);

        auditLogService.record(user.getNama(), "TARIK_SALDO", "Tarik Rp " + jumlah + " oleh user #" + userId);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("status", "BERHASIL");
        res.put("saldoBaru", saldoBaru);
        return res;
    }

    @Transactional
    public void recordSetoranCredit(User user, BigDecimal amount, Transaksi transaksi, String deskripsi) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) return;
        DompetDigital dompet = getOrCreateDompetForUpdate(user);
        dompet.setSaldo(safeAmount(user.getSaldoDompet()));
        dompetRepo.save(dompet);

        DompetTransaksi entry = new DompetTransaksi();
        entry.setDompet(dompet);
        entry.setJenis("KREDIT");
        entry.setJumlah(amount);
        entry.setTransaksi(transaksi);
        entry.setDeskripsi(deskripsi);
        dompetTrxRepo.save(entry);
    }

    @Transactional
    public void recordReversal(User user, BigDecimal amount, Transaksi transaksi, String deskripsi) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) return;
        DompetDigital dompet = getOrCreateDompetForUpdate(user);
        dompet.setSaldo(safeAmount(user.getSaldoDompet()));
        dompetRepo.save(dompet);

        DompetTransaksi entry = new DompetTransaksi();
        entry.setDompet(dompet);
        entry.setJenis("REVERSAL");
        entry.setJumlah(amount);
        entry.setTransaksi(transaksi);
        entry.setDeskripsi(deskripsi);
        dompetTrxRepo.save(entry);
    }

    private DompetDigital getOrCreateDompetForUpdate(User user) {
        return dompetRepo.findByUserIdForUpdate(user.getId()).orElseGet(() -> {
            DompetDigital created = new DompetDigital();
            created.setUser(user);
            created.setSaldo(safeAmount(user.getSaldoDompet()));
            return dompetRepo.save(created);
        });
    }

    private void validatePositiveAmount(BigDecimal jumlah) {
        if (jumlah == null || jumlah.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Jumlah transaksi harus lebih besar dari 0");
        }
    }

    private BigDecimal safeAmount(BigDecimal val) {
        return val != null ? val : BigDecimal.ZERO;
    }
}
