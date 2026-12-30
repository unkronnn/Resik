package com.resik.api.service;

import com.resik.api.entity.KuisHasil;
import com.resik.api.entity.User;
import com.resik.api.repository.KuisHasilRepository;
import com.resik.api.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

/**
 * Kuis pemilahan. Server yang menilai dan memberi poin, paling banyak {@value #POIN_MAKS} poin sehari,
 * sehingga kuis menjadi alasan membuka aplikasi tanpa menggantikan setoran sebagai sumber poin.
 */
@Service
public class KuisService {

    public static final int JUMLAH_SOAL = 10;
    public static final int POIN_MAKS = 2;

    public record Soal(String benda, String kategori, String alasan) { }
    public record Jawaban(Map<String, String> jawaban) { }

    private static final List<Soal> BANK = List.of(
            new Soal("Kulit pisang", "ORGANIK", "Sisa buah membusuk alami dan bisa jadi kompos."),
            new Soal("Botol air mineral", "ANORGANIK", "Plastik PET bisa didaur ulang. Kosongkan dan pipihkan dulu."),
            new Soal("Baterai bekas", "B3", "Baterai mengandung logam berat, jadi termasuk B3."),
            new Soal("Popok sekali pakai", "RESIDU", "Bahannya campuran dan kotor, belum bisa didaur ulang."),
            new Soal("Kardus kering", "ANORGANIK", "Kardus kering laku di bank sampah. Jaga supaya tidak basah."),
            new Soal("Daun gugur", "ORGANIK", "Daun kering bagus untuk kompos."),
            new Soal("Lampu neon", "B3", "Lampu neon mengandung merkuri. Bungkus supaya tidak pecah."),
            new Soal("Tisu bekas pakai", "RESIDU", "Serat tisu kotor tidak bisa didaur ulang."),
            new Soal("Kaleng minuman", "ANORGANIK", "Aluminium bisa didaur ulang berkali-kali."),
            new Soal("Obat kedaluwarsa", "B3", "Obat mencemari air dan tanah, jadi pisahkan sebagai B3."),
            new Soal("Nasi sisa", "ORGANIK", "Sisa makanan bisa jadi kompos atau pakan maggot."),
            new Soal("Puntung rokok", "RESIDU", "Filternya plastik campuran dan beracun, masuk residu."),
            new Soal("Botol kaca", "ANORGANIK", "Kaca bisa dilebur ulang. Pisahkan bila pecah."),
            new Soal("Kaleng cat semprot", "B3", "Kaleng bertekanan mudah meledak, masuk B3."),
            new Soal("Ampas kopi", "ORGANIK", "Ampas kopi menyuburkan tanah dan mudah terurai."),
            new Soal("Kabel rusak", "B3", "Kabel dan alat elektronik termasuk limbah elektronik, tangani seperti B3."),
            new Soal("Koran bekas", "ANORGANIK", "Kertas kering dan bersih diterima bank sampah."),
            new Soal("Pembalut bekas", "RESIDU", "Bahannya campuran dan kotor. Bungkus rapat sebelum dibuang."),
            new Soal("Cangkang telur", "ORGANIK", "Cangkang telur menambah kalsium pada kompos."),
            new Soal("Botol racun serangga", "B3", "Sisa racunnya berbahaya, jangan dicampur dengan plastik lain."));

    private final KuisHasilRepository repo;
    private final UserRepository userRepo;

    public KuisService(KuisHasilRepository repo, UserRepository userRepo) {
        this.repo = repo;
        this.userRepo = userRepo;
    }

    private static LocalDate hariIni() { return LocalDate.now(ZoneId.of("Asia/Jakarta")); }

    public Map<String, Object> mulai(Long userId) {
        return Map.of("soal", BANK, "poinMaks", POIN_MAKS, "poinHariIni", repo.findByUserIdAndTanggal(userId, hariIni()).map(KuisHasil::getPoin).orElse(0));
    }

    /** Main berulang boleh; poin bertambah hanya bila nilai hari ini membaik. */
    @Transactional
    public Map<String, Object> nilai(Long userId, Jawaban j) {
        if (j == null || j.jawaban() == null || j.jawaban().size() != JUMLAH_SOAL) throw new IllegalArgumentException("Kuis harus dijawab lengkap");
        int benar = 0;
        for (Map.Entry<String, String> e : j.jawaban().entrySet()) {
            Soal s = BANK.stream().filter(x -> x.benda().equals(e.getKey())).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Soal kuis tidak dikenal. Muat ulang kuisnya."));
            if (s.kategori().equals(e.getValue())) benar++;
        }
        User u = userRepo.findByIdForUpdate(userId).orElseThrow(() -> new IllegalArgumentException("User tidak ditemukan"));
        KuisHasil h = repo.findByUserIdAndTanggal(userId, hariIni()).orElseGet(() -> new KuisHasil(userId, hariIni()));
        int hak = benar == JUMLAH_SOAL ? POIN_MAKS : benar >= 7 ? 1 : 0;
        int tambah = Math.max(0, hak - h.getPoin());
        h.setPoin(h.getPoin() + tambah);
        h.setBenar(Math.max(h.getBenar(), benar));
        repo.save(h);
        if (tambah > 0) u.setPoinReward((u.getPoinReward() == null ? 0 : u.getPoinReward()) + tambah);
        return Map.of("benar", benar, "poin", tambah, "poinHariIni", h.getPoin(), "poinMaks", POIN_MAKS);
    }
}
