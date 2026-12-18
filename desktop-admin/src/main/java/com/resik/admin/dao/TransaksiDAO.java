package com.resik.admin.dao;

import com.resik.admin.config.AppConfig;
import com.resik.admin.model.Penjemputan;
import com.resik.admin.service.ApiService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * DAO layer for transaction period queries and aggregate summaries.
 * Mirrors backend SQL BETWEEN + COUNT/SUM aggregation and seamlessly syncs with VPS API.
 */
public class TransaksiDAO {

    /** Immutable period summary returned by {@link #getRingkasanPeriode}. */
    public record RingkasanPeriode(
            int totalTransaksi,
            int totalSelesai,
            BigDecimal totalPembayaran,
            double totalKg,
            double estimasiCo2Kg,
            Map<String, Integer> perKategori
    ) {}

    /**
     * Filters pickup/transaction records within an optional date range [tglMulai, tglAkhir]
     * and optional bank predicate, sorted newest-first.
     */
    public List<Penjemputan> getByPeriode(
            List<Penjemputan> source,
            LocalDate tglMulai,
            LocalDate tglAkhir,
            Predicate<Penjemputan> bankMatcher) {
        List<Penjemputan> result = new ArrayList<>();
        if (source == null) return result;

        for (Penjemputan p : source) {
            if (p == null) continue;
            if (bankMatcher != null && !bankMatcher.test(p)) continue;

            if (tglMulai != null && tglAkhir != null) {
                LocalDate tgl = p.getTanggalJemput();
                if (tgl == null || tgl.isBefore(tglMulai) || tgl.isAfter(tglAkhir)) {
                    continue;
                }
            }
            result.add(p);
        }

        result.sort(Comparator.comparing(
                Penjemputan::getTanggalJemput,
                Comparator.nullsLast(Comparator.reverseOrder())
        ).thenComparing(
                Penjemputan::getId,
                Comparator.nullsLast(Comparator.reverseOrder())
        ));
        return result;
    }

    /**
     * Resolves a waste category label from free-text notes without substring collision
     * (checks ANORGANIK before ORGANIK because "ANORGANIK" contains "ORGANIK").
     */
    public static String resolveKategoriFromCatatan(String catatan) {
        if (catatan == null || catatan.isBlank()) return null;
        String upper = catatan.toUpperCase();
        if (upper.contains("ANORGANIK")) return "ANORGANIK";
        if (upper.contains("ORGANIK")) return "ORGANIK";
        if (upper.contains("B3")) return "B3";
        if (upper.contains("RESIDU")) return "RESIDU";
        return null;
    }

    /**
     * Computes aggregate metrics for the selected period directly from the filtered dataset.
     */
    public RingkasanPeriode getRingkasanPeriode(List<Penjemputan> filtered) {
        int totalTransaksi = 0;
        int totalSelesai = 0;
        BigDecimal totalPembayaran = BigDecimal.ZERO;
        double totalKg = 0.0;

        Map<String, Integer> kategoriCount = new LinkedHashMap<>();
        kategoriCount.put("ORGANIK", 0);
        kategoriCount.put("ANORGANIK", 0);
        kategoriCount.put("B3", 0);
        kategoriCount.put("RESIDU", 0);

        if (filtered != null) {
            for (Penjemputan p : filtered) {
                if (p == null) continue;
                totalTransaksi++;
                if ("SELESAI".equalsIgnoreCase(p.getStatus())) {
                    totalSelesai++;
                    if (p.getTransaksi() != null && p.getTransaksi().getTotalHarga() != null) {
                        totalPembayaran = totalPembayaran.add(p.getTransaksi().getTotalHarga());
                    }
                    if (p.getDetailList() != null) {
                        for (Penjemputan.DetailPenjemputan d : p.getDetailList()) {
                            if (d != null && d.getBeratAktual() != null) {
                                totalKg += d.getBeratAktual().doubleValue();
                            }
                        }
                    }
                }

                boolean matched = false;
                if (p.getDetailList() != null) {
                    for (Penjemputan.DetailPenjemputan d : p.getDetailList()) {
                        if (d != null && d.getSampah() != null && d.getSampah().getKategori() != null) {
                            String kat = d.getSampah().getKategori().trim().toUpperCase();
                            if (kategoriCount.containsKey(kat)) {
                                kategoriCount.put(kat, kategoriCount.get(kat) + 1);
                                matched = true;
                            }
                        }
                    }
                }
                if (!matched) {
                    String resolved = resolveKategoriFromCatatan(p.getCatatan());
                    if (resolved != null) {
                        kategoriCount.put(resolved, kategoriCount.get(resolved) + 1);
                    }
                }
            }
        }

        double estimasiCo2 = totalKg * 2.0;
        return new RingkasanPeriode(totalTransaksi, totalSelesai, totalPembayaran, totalKg, estimasiCo2, kategoriCount);
    }

    /**
     * Fetches server-side SQL aggregated period summary from VPS when online.
     */
    public Map<String, Object> fetchServerRingkasanPeriode(LocalDate tglMulai, LocalDate tglAkhir) {
        if (AppConfig.DEMO_MODE) return Map.of();
        return ApiService.getRingkasanPeriode(tglMulai, tglAkhir);
    }
}
