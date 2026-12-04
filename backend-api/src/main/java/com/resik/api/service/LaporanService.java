package com.resik.api.service;

import com.resik.api.entity.Transaksi;
import com.resik.api.repository.PenjemputanRepository;
import com.resik.api.repository.TransaksiRepository;
import com.resik.api.repository.UserRepository;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

@Service
public class LaporanService {

    private final TransaksiRepository transaksiRepo;
    private final PenjemputanRepository penjemputanRepo;
    private final UserRepository userRepo;

    public LaporanService(TransaksiRepository transaksiRepo,
                          PenjemputanRepository penjemputanRepo,
                          UserRepository userRepo) {
        this.transaksiRepo = transaksiRepo;
        this.penjemputanRepo = penjemputanRepo;
        this.userRepo = userRepo;
    }

    public Map<String, Object> getLaporanLingkungan(LocalDate startDate, LocalDate endDate) {
        Object[] totalsRow;
        BigDecimal totalKg;
        long totalPenjemputan;

        if (startDate != null && endDate != null) {
            LocalDateTime start = startDate.atStartOfDay();
            LocalDateTime end = endDate.atTime(LocalTime.MAX);
            totalsRow = transaksiRepo.aggregateBerhasilTotalsBetween(start, end);
            totalKg = transaksiRepo.sumBeratAktualBerhasilBetween(start, end);
            totalPenjemputan = penjemputanRepo.countByTanggalJemputBetween(startDate, endDate);
        } else {
            totalsRow = transaksiRepo.aggregateBerhasilTotals();
            totalKg = transaksiRepo.sumBeratAktualBerhasil();
            totalPenjemputan = penjemputanRepo.count();
        }

        Object[] unwrapped = unwrapAggregateRow(totalsRow);
        long totalTransaksi = unwrapped.length > 0 && unwrapped[0] instanceof Number n ? n.longValue() : 0L;
        BigDecimal totalPembayaran = unwrapped.length > 1 && unwrapped[1] instanceof BigDecimal bd ? bd : BigDecimal.ZERO;
        if (totalKg == null) totalKg = BigDecimal.ZERO;

        BigDecimal co2Reduction = totalKg.multiply(new BigDecimal("2"));
        BigDecimal estimasiPohon = co2Reduction.compareTo(BigDecimal.ZERO) > 0
                ? co2Reduction.divide(new BigDecimal("20"), 0, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        List<Map<String, Object>> perKategori = new ArrayList<>();
        List<Object[]> katRows = transaksiRepo.aggregateByKategori();
        if (katRows != null) {
            for (Object[] row : katRows) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("kategori", row[0]);
                item.put("totalKg", row[1] != null ? row[1] : BigDecimal.ZERO);
                item.put("totalNilai", row[2] != null ? row[2] : BigDecimal.ZERO);
                perKategori.add(item);
            }
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("totalSampahKg", totalKg);
        res.put("totalPembayaran", totalPembayaran);
        res.put("estimasiCO2Reduction", co2Reduction);
        res.put("totalTransaksi", totalTransaksi);
        res.put("totalUser", userRepo.count());
        res.put("totalPenjemputan", totalPenjemputan);
        res.put("estimasiPohon", estimasiPohon);
        res.put("perKategori", perKategori);
        if (startDate != null && endDate != null) {
            res.put("startDate", startDate.toString());
            res.put("endDate", endDate.toString());
        }
        return res;
    }

    public List<Transaksi> getTransaksi(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null) {
            return transaksiRepo.findByTanggalBetween(startDate.atStartOfDay(), endDate.atTime(LocalTime.MAX));
        }
        return transaksiRepo.findAllWithPenjemputan();
    }

    private Object[] unwrapAggregateRow(Object[] row) {
        if (row == null || row.length == 0) return new Object[]{0L, BigDecimal.ZERO};
        if (row.length == 1 && row[0] instanceof Object[] inner) return inner;
        return row;
    }
}
