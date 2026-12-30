package com.resik.api.service;

import com.resik.api.entity.PenjualanStok;
import com.resik.api.repository.PenjualanStokRepository;
import com.resik.api.repository.TransaksiRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Stok dihitung dari hasil timbang nyata dikurangi penjualan ke pengepul, tanpa angka yang diketik manual. */
@Service
public class StokService {

    private static final List<String> KATEGORI = List.of("ORGANIK", "ANORGANIK", "B3", "RESIDU");

    private final TransaksiRepository transaksiRepo;
    private final PenjualanStokRepository penjualanRepo;
    private final AuditLogService auditLog;

    public StokService(TransaksiRepository transaksiRepo, PenjualanStokRepository penjualanRepo, AuditLogService auditLog) {
        this.transaksiRepo = transaksiRepo;
        this.penjualanRepo = penjualanRepo;
        this.auditLog = auditLog;
    }

    public record JualRequest(String kategori, BigDecimal berat, BigDecimal hargaPerKg, String pengepul) { }

    public List<Map<String, Object>> ringkasan() {
        Map<String, BigDecimal[]> masuk = petakan(transaksiRepo.aggregateByKategori());
        Map<String, BigDecimal[]> keluar = petakan(penjualanRepo.totalPerKategori());
        List<Map<String, Object>> hasil = new ArrayList<>();
        BigDecimal[] nol = {BigDecimal.ZERO, BigDecimal.ZERO};
        for (String k : KATEGORI) {
            BigDecimal[] m = masuk.getOrDefault(k, nol);
            BigDecimal[] j = keluar.getOrDefault(k, nol);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("kategori", k);
            item.put("masukKg", m[0]);
            item.put("terjualKg", j[0]);
            item.put("stokKg", m[0].subtract(j[0]));
            item.put("nilaiJual", j[1]);
            hasil.add(item);
        }
        return hasil;
    }

    public List<PenjualanStok> riwayat() {
        return penjualanRepo.findTop50ByOrderByCreatedAtDesc();
    }

    /** SERIALIZABLE: dua penjualan bersamaan tidak bisa membuat stok menjadi minus. */
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public PenjualanStok jual(JualRequest req) {
        if (req == null || req.kategori() == null) throw new IllegalArgumentException("Kategori wajib diisi");
        String kategori = req.kategori().trim().toUpperCase();
        if (!KATEGORI.contains(kategori)) throw new IllegalArgumentException("Kategori tidak dikenal: " + kategori);
        if (req.berat() == null || req.berat().signum() <= 0) throw new IllegalArgumentException("Berat harus lebih besar dari 0");
        if (req.hargaPerKg() == null || req.hargaPerKg().signum() < 0) throw new IllegalArgumentException("Harga jual tidak valid");
        if (req.pengepul() == null || req.pengepul().isBlank()) throw new IllegalArgumentException("Nama pengepul wajib diisi");
        BigDecimal tersedia = ringkasan().stream().filter(m -> kategori.equals(m.get("kategori")))
                .map(m -> (BigDecimal) m.get("stokKg")).findFirst().orElse(BigDecimal.ZERO);
        if (tersedia.compareTo(req.berat()) < 0) {
            throw new IllegalStateException("Stok " + kategori + " tidak cukup. Tersedia " + tersedia.toPlainString() + " kg.");
        }
        PenjualanStok p = penjualanRepo.save(new PenjualanStok(kategori, req.berat(), req.hargaPerKg(), req.pengepul().trim()));
        auditLog.record("Admin", "JUAL_STOK", "Jual " + req.berat().toPlainString() + " kg " + kategori + " ke " + p.getPengepul());
        return p;
    }

    private Map<String, BigDecimal[]> petakan(List<Object[]> rows) {
        Map<String, BigDecimal[]> map = new LinkedHashMap<>();
        for (Object[] r : rows) map.put(String.valueOf(r[0]).toUpperCase(), new BigDecimal[]{(BigDecimal) r[1], (BigDecimal) r[2]});
        return map;
    }
}
