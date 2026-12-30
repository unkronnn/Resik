package com.resik.api.controller;

import com.resik.api.entity.Masyarakat;
import com.resik.api.repository.UserRepository;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/leaderboard")
public class LeaderboardController {

    private final UserRepository userRepo;
    private final com.resik.api.repository.TransaksiRepository transaksiRepo;

    public LeaderboardController(UserRepository userRepo, com.resik.api.repository.TransaksiRepository transaksiRepo) {
        this.transaksiRepo = transaksiRepo;
        this.userRepo = userRepo;
    }

    @GetMapping
    public List<Map<String, Object>> getLeaderboard(@org.springframework.web.bind.annotation.RequestParam(defaultValue = "SEMUA") String periode,
                                                    org.springframework.security.core.Authentication auth) {
        java.time.LocalDate hariIni = java.time.LocalDate.now();
        java.time.LocalDate sejak = switch (periode.toUpperCase()) {
            case "HARIAN" -> hariIni;
            case "MINGGUAN" -> hariIni.minusDays(6);
            case "BULANAN" -> hariIni.minusDays(29);
            case "TAHUNAN" -> hariIni.minusDays(364);
            case "SEMUA" -> null;
            default -> throw new IllegalArgumentException("Periode tidak dikenal: " + periode);
        };
        List<Map<String, Object>> result = new ArrayList<>();
        int rank = 1;
        if (sejak != null) {
            for (Object[] r : transaksiRepo.peringkatSejak(sejak.atStartOfDay())) {
                java.math.BigDecimal nilai = (java.math.BigDecimal) r[2];
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("rank", rank++);
                if (auth != null) m.put("userId", r[0]);
                m.put("nama", auth != null ? r[1] : samarkan((String) r[1]));
                m.put("poin", nilai.divideToIntegralValue(java.math.BigDecimal.valueOf(1000)).intValue());
                result.add(m);
            }
            return result;
        }
        for (Masyarakat u : userRepo.findLeaderboardOrderByPoinDesc()) {
            if (!u.isAktif()) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("rank", rank++);
            if (auth != null) m.put("userId", u.getId());
            m.put("nama", auth != null ? u.getNama() : samarkan(u.getNama()));
            m.put("poin", u.getPoinReward() != null ? u.getPoinReward() : 0);
            // Saldo adalah data keuangan pribadi: hanya untuk staf.
            if (com.resik.api.security.Akses.staf(auth)) m.put("saldo", u.getSaldoDompet());
            result.add(m);
        }
        return result;
    }

    /** "Budi Santoso" menjadi "Budi S." bagi pengunjung tanpa login. */
    private static String samarkan(String nama) {
        String[] kata = nama.trim().split("\\s+");
        return kata.length < 2 ? kata[0] : kata[0] + " " + kata[1].charAt(0) + ".";
    }
}
