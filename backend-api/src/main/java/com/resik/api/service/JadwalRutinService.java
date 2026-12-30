package com.resik.api.service;

import com.resik.api.dto.PenjemputanDtos;
import com.resik.api.entity.*;
import com.resik.api.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

/** Jemput rutin milik warga, penerbitan penjemputannya, dan pengingat sehari sebelum penjemputan. */
@Service
public class JadwalRutinService {

    private static final Logger LOG = LoggerFactory.getLogger(JadwalRutinService.class);
    private static final ZoneId ZONA = ZoneId.of("Asia/Jakarta");
    private static final DateTimeFormatter TGL = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.forLanguageTag("id-ID"));
    private static final int MAKS_JADWAL = 5;
    /** Penjemputan dibuat sekian hari sebelumnya, supaya admin sempat menugaskan petugas. */
    private static final int HARI_TERBIT = 2;

    private final JadwalRutinRepository repo;
    private final PenjemputanRepository penjemputanRepo;
    private final PenjemputanService penjemputanService;
    private final SampahRepository sampahRepo;
    private final UserRepository userRepo;
    private final NotifikasiRepository notifRepo;
    private final TransactionTemplate transaksi;

    public JadwalRutinService(JadwalRutinRepository repo, PenjemputanRepository penjemputanRepo, PenjemputanService penjemputanService,
                              SampahRepository sampahRepo, UserRepository userRepo, NotifikasiRepository notifRepo, PlatformTransactionManager tm) {
        this.repo = repo;
        this.penjemputanRepo = penjemputanRepo;
        this.penjemputanService = penjemputanService;
        this.sampahRepo = sampahRepo;
        this.userRepo = userRepo;
        this.notifRepo = notifRepo;
        this.transaksi = new TransactionTemplate(tm);
    }

    /** @param mulai tanggal penjemputan pertama; bila kosong dipakai {@code hari} terdekat berikutnya. */
    public record Permintaan(Integer hari, LocalDate mulai, Integer selangMinggu, String waktuJemput, String alamat, String catatan,
                             BigDecimal latitude, BigDecimal longitude, List<PenjemputanDtos.DetailRequest> details) { }

    public List<JadwalRutin> milik(Long userId) { return repo.findByUserIdOrderByIdDesc(userId); }

    @Transactional
    public JadwalRutin buat(Long userId, Permintaan r) {
        if (r == null) throw new IllegalArgumentException("Data jadwal wajib diisi");
        LocalDate hariIni = LocalDate.now(ZONA);
        if (r.mulai() != null && (!r.mulai().isAfter(hariIni) || r.mulai().isAfter(hariIni.plusDays(60)))) throw new IllegalArgumentException("Tanggal mulai harus antara besok dan 60 hari ke depan");
        Integer hari = r.mulai() != null ? Integer.valueOf(r.mulai().getDayOfWeek().getValue()) : r.hari();
        if (hari == null || hari < 1 || hari > 7) throw new IllegalArgumentException("Pilih hari penjemputan");
        int selang = r.selangMinggu() == null ? 1 : r.selangMinggu();
        if (!Set.of(1, 2, 4).contains(selang)) throw new IllegalArgumentException("Selang harus 1, 2, atau 4 minggu");
        if (r.alamat() == null || r.alamat().isBlank()) throw new IllegalArgumentException("Alamat penjemputan wajib diisi");
        if (r.alamat().trim().length() > 255) throw new IllegalArgumentException("Alamat penjemputan maksimal 255 karakter");
        if (r.catatan() != null && r.catatan().length() > 500) throw new IllegalArgumentException("Catatan maksimal 500 karakter");
        if (r.waktuJemput() != null && r.waktuJemput().length() > 50) throw new IllegalArgumentException("Jam penjemputan tidak valid");
        if (r.details() == null || r.details().isEmpty() || r.details().size() > 30) throw new IllegalArgumentException("Pilih jenis sampah yang disetor");
        User u = userRepo.findByIdForUpdate(userId).orElseThrow(() -> new IllegalArgumentException("User tidak ditemukan"));
        if (repo.countByUserId(userId) >= MAKS_JADWAL) throw new IllegalStateException("Maksimal " + MAKS_JADWAL + " jemput rutin. Hapus salah satu dulu.");
        JadwalRutin j = new JadwalRutin();
        for (PenjemputanDtos.DetailRequest d : r.details()) {
            if (d == null || d.sampahId() == null || !sampahRepo.existsById(d.sampahId())) throw new IllegalArgumentException("Sampah tidak ditemukan");
            if (d.estimasiBerat() == null || d.estimasiBerat().signum() <= 0 || d.estimasiBerat().compareTo(new BigDecimal("5000")) > 0) {
                throw new IllegalArgumentException("Perkiraan berat harus lebih dari 0 dan paling banyak 5000 kg");
            }
            j.getDetails().add(new JadwalRutin.Isi(d.sampahId(), d.estimasiBerat()));
        }
        j.setUser(u);
        j.setHari(hari);
        j.setSelangMinggu(selang);
        j.setWaktuJemput(r.waktuJemput());
        j.setAlamat(r.alamat().trim());
        j.setCatatan(r.catatan() == null || r.catatan().isBlank() ? null : r.catatan().trim());
        j.setLatitude(r.latitude());
        j.setLongitude(r.longitude());
        j.setBerikutnya(r.mulai() != null ? r.mulai() : hariBerikut(hari));
        return repo.save(j);
    }

    @Transactional
    public JadwalRutin ubahStatus(Long id, Long userId, boolean aktif) {
        JadwalRutin j = punya(id, userId);
        if (aktif && !j.isAktif() && j.getBerikutnya().isBefore(LocalDate.now(ZONA).plusDays(1))) j.setBerikutnya(hariBerikut(j.getHari()));
        j.setAktif(aktif);
        return repo.save(j);
    }

    @Transactional
    public void hapus(Long id, Long userId) { repo.delete(punya(id, userId)); }

    private JadwalRutin punya(Long id, Long userId) {
        return repo.findByIdForUpdate(id).filter(j -> j.getUser().getId().equals(userId))
                .orElseThrow(() -> new IllegalArgumentException("Jadwal rutin tidak ditemukan"));
    }

    private static LocalDate hariBerikut(int hari) { return LocalDate.now(ZONA).with(TemporalAdjusters.next(DayOfWeek.of(hari))); }

    /** Tiap jam supaya server yang baru menyala tidak melewatkan apa pun; menjalankannya dua kali tidak membuat data ganda. */
    @Scheduled(cron = "0 5 * * * *", zone = "Asia/Jakarta")
    public void jalankan() {
        terbitkan();
        int jam = LocalTime.now(ZONA).getHour();
        if (jam >= 7 && jam < 21) ingatkan();
    }

    /** Membuat penjemputan untuk semua jadwal yang sudah dekat. Satu jadwal yang gagal tidak menghentikan yang lain. */
    public int terbitkan() {
        int dibuat = 0;
        for (Long id : repo.findJatuhTempo(LocalDate.now(ZONA).plusDays(HARI_TERBIT))) {
            try {
                if (Boolean.TRUE.equals(transaksi.execute(t -> terbitkanSatu(id)))) dibuat++;
            } catch (IllegalArgumentException | IllegalStateException e) {
                transaksi.executeWithoutResult(t -> repo.findByIdForUpdate(id).ifPresent(j -> {
                    kirim(j.getUser(), "Jemput rutin dilewati", "Jemput rutin " + TGL.format(j.getBerikutnya()) + " tidak bisa dibuat: " + e.getMessage());
                    maju(j);
                }));
            } catch (RuntimeException e) {
                LOG.error("Jemput rutin #{} gagal diterbitkan", id, e);
            }
        }
        return dibuat;
    }

    private boolean terbitkanSatu(Long id) {
        JadwalRutin j = repo.findByIdForUpdate(id).orElse(null);
        LocalDate hariIni = LocalDate.now(ZONA);
        if (j == null || !j.isAktif() || j.getBerikutnya().isAfter(hariIni.plusDays(HARI_TERBIT))) return false;
        if (!j.getUser().isAktif()) { j.setAktif(false); return false; }
        if (j.getBerikutnya().isBefore(hariIni)) {
            while (j.getBerikutnya().isBefore(hariIni)) maju(j);
            if (j.getBerikutnya().isAfter(hariIni.plusDays(HARI_TERBIT))) return false;
        }
        Penjemputan p = penjemputanService.createPenjemputan(j.getUser().getId(), new PenjemputanDtos.CreateRequest(j.getBerikutnya(), j.getWaktuJemput(),
                j.getAlamat(), j.getCatatan(), j.getLatitude(), j.getLongitude(),
                j.getDetails().stream().map(d -> new PenjemputanDtos.DetailRequest(d.getSampahId(), d.getEstimasiBerat())).toList()));
        p.setJadwalRutinId(j.getId());
        penjemputanRepo.save(p);
        maju(j);
        return true;
    }

    private void maju(JadwalRutin j) { j.setBerikutnya(j.getBerikutnya().plusWeeks(j.getSelangMinggu())); }

    /** Pengingat sehari sebelumnya. Permintaan yang baru saja dibuat tidak perlu diingatkan. */
    public int ingatkan() {
        Integer n = transaksi.execute(t -> {
            List<Penjemputan> besok = penjemputanRepo.findPerluDiingatkan(LocalDate.now(ZONA).plusDays(1), LocalDateTime.now().minusHours(6));
            for (Penjemputan p : besok) {
                String jam = p.getWaktuJemput() == null ? "" : " pukul " + p.getWaktuJemput().replace(':', '.').replace("-", " sampai ");
                kirim(p.getUser(), "Besok sampah dijemput", "Siapkan sampah yang sudah dipilah. Petugas datang " + TGL.format(p.getTanggalJemput()) + jam + ".");
                if (p.getPetugas() != null) kirim(p.getPetugas(), "Tugas besok", "Penjemputan #" + p.getId() + jam + " di " + p.getAlamat() + ".");
                p.setPengingatAt(LocalDateTime.now());
            }
            return besok.size();
        });
        return n == null ? 0 : n;
    }

    private void kirim(User u, String judul, String pesan) {
        Notifikasi n = new Notifikasi();
        n.setUser(u);
        n.setJudul(judul);
        n.setPesan(pesan);
        notifRepo.save(n);
    }
}
