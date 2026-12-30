package com.resik.api.service;

import com.resik.api.dto.PenjemputanDtos;
import com.resik.api.entity.*;
import com.resik.api.repository.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

/** Setoran langsung di unit, serta pemeriksaan hasil timbang oleh warga. */
@Service
public class SetoranService {

    private static final ZoneId ZONA = ZoneId.of("Asia/Jakarta");

    private final PenjemputanRepository penjemputanRepo;
    private final PenjemputanService penjemputanService;
    private final LokasiBankSampahRepository lokasiRepo;
    private final UserRepository userRepo;
    private final NotifikasiRepository notifRepo;
    private final AuditLogService auditLog;

    public SetoranService(PenjemputanRepository penjemputanRepo, PenjemputanService penjemputanService, LokasiBankSampahRepository lokasiRepo,
                          UserRepository userRepo, NotifikasiRepository notifRepo, AuditLogService auditLog) {
        this.penjemputanRepo = penjemputanRepo;
        this.penjemputanService = penjemputanService;
        this.lokasiRepo = lokasiRepo;
        this.userRepo = userRepo;
        this.notifRepo = notifRepo;
        this.auditLog = auditLog;
    }

    public record IsiLangsung(Long sampahId, BigDecimal berat) { }

    /** @param kunci dibuat klien sekali per formulir; permintaan ulang dengan kunci sama tidak menagih lagi. */
    public record LangsungRequest(Long userId, Long lokasiId, List<IsiLangsung> details, UUID fotoBuktiId, String kunci) { }

    public record KonfirmasiRequest(Boolean sesuai, Integer nilai, String ulasan) { }

    @Transactional
    public Penjemputan langsung(LangsungRequest req, Long petugasId) {
        if (req == null || req.userId() == null) throw new IllegalArgumentException("Warga wajib dipilih");
        if (req.details() == null || req.details().isEmpty()) throw new IllegalArgumentException("Minimal satu jenis sampah wajib diisi");
        if (req.details().stream().anyMatch(d -> d == null || d.sampahId() == null)) throw new IllegalArgumentException("Jenis sampah wajib dipilih");
        String kunci = req.kunci() == null || req.kunci().isBlank() ? null : req.kunci().trim();
        if (kunci != null && kunci.length() > 64) throw new IllegalArgumentException("Kunci setoran terlalu panjang");
        if (kunci != null) {
            Optional<Penjemputan> ada = penjemputanRepo.findByKunciSetoran(kunci);
            if (ada.isPresent()) return ada.get();
        }
        User warga = userRepo.findById(req.userId()).filter(u -> "MASYARAKAT".equals(u.getRole()) && u.isAktif())
                .orElseThrow(() -> new IllegalArgumentException("Warga tidak ditemukan atau akunnya nonaktif"));
        LokasiBankSampah unit = req.lokasiId() == null ? null : lokasiRepo.findById(req.lokasiId())
                .filter(l -> Boolean.TRUE.equals(l.getIsActive())).orElseThrow(() -> new IllegalArgumentException("Unit bank sampah tidak tersedia"));

        Penjemputan p = new Penjemputan();
        p.setUser(warga);
        p.setPetugas(userRepo.findById(petugasId).orElseThrow(() -> new IllegalArgumentException("Petugas tidak ditemukan")));
        p.setJenis("LANGSUNG");
        p.setKunciSetoran(kunci);
        p.setTanggalJemput(LocalDate.now(ZONA));
        p.setAlamat(unit == null ? "Setoran langsung" : unit.getNama());
        p.setLokasi(unit);
        p.setQrCode("RESIK-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase());
        p.setStatus(Penjemputan.PenjemputanStatus.DIPROSES);
        p = penjemputanRepo.saveAndFlush(p);

        penjemputanService.timbangSampah(new PenjemputanDtos.TimbangRequest(p.getId(),
                req.details().stream().map(d -> new PenjemputanDtos.TimbangDetail(null, d.berat(), d.sampahId())).toList(), req.fotoBuktiId()));
        auditLog.record("Petugas", "SETORAN_LANGSUNG", "Setoran langsung #" + p.getId() + " milik " + warga.getNama());
        return p;
    }

    /** Warga memeriksa hasil timbang sekali. Biaya sudah dipotong saat ditimbang; keberatan ditangani admin. */
    @Transactional
    public Penjemputan konfirmasi(Long id, Long userId, KonfirmasiRequest req) {
        if (req == null || req.sesuai() == null) throw new IllegalArgumentException("Pilih sesuai atau tidak sesuai");
        Penjemputan p = penjemputanRepo.findById(id).filter(x -> x.getUser() != null && Objects.equals(x.getUser().getId(), userId))
                .orElseThrow(() -> new IllegalArgumentException("Penjemputan tidak ditemukan"));
        if (p.getStatus() != Penjemputan.PenjemputanStatus.SELESAI) throw new IllegalStateException("Hasil timbang belum tersedia untuk setoran ini");
        if (p.getKonfirmasi() != null) throw new IllegalStateException("Setoran ini sudah Anda periksa");
        String ulasan = teks(req.ulasan(), "Ulasan");
        if (req.sesuai()) {
            if (req.nilai() != null && (req.nilai() < 1 || req.nilai() > 5)) throw new IllegalArgumentException("Nilai harus antara 1 dan 5");
            p.setNilai(req.nilai());
        } else if (ulasan == null) {
            throw new IllegalArgumentException("Jelaskan apa yang tidak sesuai");
        }
        p.setKonfirmasi(req.sesuai() ? "SESUAI" : "KEBERATAN");
        p.setKonfirmasiAt(LocalDateTime.now());
        p.setUlasan(ulasan);
        if (!req.sesuai()) {
            for (Admin a : userRepo.findAdminAktif()) notif(a, "Warga keberatan", p.getUser().getNama() + " keberatan atas timbangan #" + id + ": " + ulasan);
            auditLog.record(p.getUser().getNama(), "KEBERATAN", "Keberatan atas timbangan #" + id);
        }
        return penjemputanRepo.save(p);
    }

    @Transactional
    public Map<String, Object> tanggapi(Long id, String tanggapan) {
        String isi = teks(tanggapan, "Tanggapan");
        if (isi == null) throw new IllegalArgumentException("Tanggapan wajib diisi");
        Penjemputan p = penjemputanRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Penjemputan tidak ditemukan"));
        if (p.getKonfirmasi() == null) throw new IllegalStateException("Warga belum memeriksa setoran ini");
        p.setTanggapan(isi);
        notif(p.getUser(), "Tanggapan dari admin", "Setoran #" + id + ": " + isi);
        auditLog.record("Admin", "TANGGAPI_ULASAN", "Tanggapi ulasan setoran #" + id);
        return ringkas(penjemputanRepo.save(p));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> ulasan() {
        return penjemputanRepo.findUlasan(PageRequest.of(0, 300)).stream().map(SetoranService::ringkas).toList();
    }

    private static Map<String, Object> ringkas(Penjemputan p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("warga", p.getUser().getNama());
        m.put("petugas", p.getPetugas() == null ? null : p.getPetugas().getNama());
        m.put("konfirmasi", p.getKonfirmasi());
        m.put("konfirmasiAt", p.getKonfirmasiAt());
        m.put("nilai", p.getNilai());
        m.put("ulasan", p.getUlasan());
        m.put("tanggapan", p.getTanggapan());
        m.put("status", p.getStatus());
        m.put("total", p.getTransaksi() == null ? null : p.getTransaksi().getTotalHarga());
        return m;
    }

    private static String teks(String s, String nama) {
        if (s == null || s.isBlank()) return null;
        if (s.trim().length() > 500) throw new IllegalArgumentException(nama + " maksimal 500 karakter");
        return s.trim();
    }

    private void notif(User u, String judul, String pesan) {
        Notifikasi n = new Notifikasi();
        n.setUser(u);
        n.setJudul(judul);
        n.setPesan(pesan);
        notifRepo.save(n);
    }
}
