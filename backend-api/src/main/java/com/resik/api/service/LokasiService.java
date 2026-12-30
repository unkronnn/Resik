package com.resik.api.service;

import com.resik.api.entity.LokasiBankSampah;
import com.resik.api.repository.LokasiBankSampahRepository;
import com.resik.api.repository.PenjemputanRepository;
import com.resik.api.repository.TransaksiRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class LokasiService {

    private static final double RADIUS_LAYANAN_KM = 50;
    private static final Set<String> STATUS = Set.of("MENUNGGU", "AKTIF", "NONAKTIF", "DITOLAK");

    private final LokasiBankSampahRepository repo;
    private final PenjemputanRepository penjemputanRepo;
    private final TransaksiRepository transaksiRepo;
    private final AuditLogService auditLog;

    public LokasiService(LokasiBankSampahRepository repo, PenjemputanRepository penjemputanRepo,
                         TransaksiRepository transaksiRepo, AuditLogService auditLog) {
        this.repo = repo;
        this.penjemputanRepo = penjemputanRepo;
        this.transaksiRepo = transaksiRepo;
        this.auditLog = auditLog;
    }

    public List<LokasiBankSampah> aktif() {
        return repo.findByIsActiveTrue();
    }

    public List<LokasiBankSampah> semua() {
        return repo.findAllByOrderByIdAsc();
    }

    /** Petugas hanya mengajukan (MENUNGGU persetujuan); unit buatan admin langsung aktif. */
    @Transactional
    public LokasiBankSampah buat(LokasiBankSampah l, boolean olehAdmin) {
        validasi(l);
        l.setId(null);
        l.setStatus(olehAdmin ? "AKTIF" : "MENUNGGU");
        l.setIsActive(olehAdmin);
        if (!olehAdmin) l.setKomisiPersen(BigDecimal.ZERO);
        LokasiBankSampah saved = repo.save(l);
        auditLog.record("Petugas", olehAdmin ? "CREATE_LOKASI" : "AJUKAN_LOKASI", "Unit #" + saved.getId() + " " + saved.getNama());
        return saved;
    }

    /** Field yang tidak dikirim (null) dibiarkan, sehingga klien lama tidak menghapus koordinat atau rekening. */
    @Transactional
    public Optional<LokasiBankSampah> ubah(Long id, LokasiBankSampah req, Set<String> dikirim) {
        validasi(req);
        return repo.findById(id).map(l -> {
            l.setNama(req.getNama());
            l.setAlamat(req.getAlamat());
            if (dikirim.contains("jamOperasional")) l.setJamOperasional(req.getJamOperasional());
            if (dikirim.contains("telepon")) l.setTelepon(req.getTelepon());
            if (req.getLatitude() != null) l.setLatitude(req.getLatitude());
            if (req.getLongitude() != null) l.setLongitude(req.getLongitude());
            if (dikirim.contains("pengelola")) l.setPengelola(req.getPengelola());
            if (dikirim.contains("rekening")) l.setRekening(req.getRekening());
            if (dikirim.contains("komisiPersen")) l.setKomisiPersen(req.getKomisiPersen());
            if (dikirim.contains("kapasitasHarian")) l.setKapasitasHarian(req.getKapasitasHarian());
            l.setUpdatedAt(LocalDateTime.now());
            auditLog.record("Admin", "UPDATE_LOKASI", "Ubah unit #" + id + " " + l.getNama());
            return repo.save(l);
        });
    }

    @Transactional
    public LokasiBankSampah ubahStatus(Long id, String status) {
        String baru = status == null ? "" : status.trim().toUpperCase();
        if (!STATUS.contains(baru)) throw new IllegalArgumentException("Status unit tidak valid: " + status);
        LokasiBankSampah l = repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Lokasi #" + id + " tidak ditemukan"));
        l.setStatus(baru);
        l.setIsActive("AKTIF".equals(baru));
        l.setUpdatedAt(LocalDateTime.now());
        auditLog.record("Admin", "STATUS_LOKASI", "Unit #" + id + " " + l.getNama() + " -> " + baru);
        return repo.save(l);
    }

    @Transactional
    public void hapus(Long id) {
        if (!repo.existsById(id)) throw new IllegalArgumentException("Lokasi #" + id + " tidak ditemukan");
        repo.deleteById(id);
        repo.flush();
        auditLog.record("Admin", "DELETE_LOKASI", "Hapus unit #" + id);
    }

    /**
     * Unit pilihan warga, atau unit aktif terdekat yang kuotanya masih ada.
     * Null bila koordinat tidak dikirim atau tidak ada unit dalam jangkauan.
     */
    public LokasiBankSampah pilihUntukPenjemputan(Long lokasiId, BigDecimal lat, BigDecimal lng, LocalDate tanggal) {
        if (lokasiId != null) {
            LokasiBankSampah l = repo.findById(lokasiId).filter(x -> Boolean.TRUE.equals(x.getIsActive()))
                    .orElseThrow(() -> new IllegalArgumentException("Bank sampah pilihan tidak tersedia"));
            if (penuh(l, tanggal)) {
                throw new IllegalStateException("Kuota " + l.getNama() + " pada " + tanggal + " sudah penuh. Pilih tanggal atau unit lain.");
            }
            return l;
        }
        if (lat == null || lng == null) return null;
        return repo.findByIsActiveTrue().stream()
                .filter(l -> l.getLatitude() != null && l.getLongitude() != null)
                .filter(l -> jarakKm(lat.doubleValue(), lng.doubleValue(), l.getLatitude(), l.getLongitude()) <= RADIUS_LAYANAN_KM)
                .sorted(Comparator.comparingDouble(l -> jarakKm(lat.doubleValue(), lng.doubleValue(), l.getLatitude(), l.getLongitude())))
                .filter(l -> !penuh(l, tanggal))
                .findFirst().orElse(null);
    }

    public List<Map<String, Object>> performa(LocalDate sejak) {
        Map<Long, Object[]> data = new HashMap<>();
        for (Object[] r : transaksiRepo.performaUnitSejak(sejak.atStartOfDay())) data.put((Long) r[0], r);
        List<Map<String, Object>> hasil = new ArrayList<>();
        for (LokasiBankSampah l : semua()) {
            Object[] r = data.get(l.getId());
            BigDecimal nilai = r == null ? BigDecimal.ZERO : (BigDecimal) r[3];
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("lokasiId", l.getId());
            m.put("nama", l.getNama());
            m.put("status", l.getStatus());
            m.put("setoran", r == null ? 0L : r[1]);
            m.put("totalKg", r == null ? BigDecimal.ZERO : r[2]);
            m.put("totalNilai", nilai);
            m.put("komisi", nilai.multiply(l.getKomisiPersen()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP));
            hasil.add(m);
        }
        return hasil;
    }

    private boolean penuh(LokasiBankSampah l, LocalDate tanggal) {
        return l.getKapasitasHarian() != null && l.getKapasitasHarian() > 0
                && penjemputanRepo.countAktif(l.getId(), tanggal) >= l.getKapasitasHarian();
    }

    private void validasi(LokasiBankSampah l) {
        if (l == null) throw new IllegalArgumentException("Data lokasi wajib diisi");
        if (l.getNama() == null || l.getNama().isBlank()) throw new IllegalArgumentException("Nama lokasi bank sampah wajib diisi");
        if (l.getAlamat() == null || l.getAlamat().isBlank()) throw new IllegalArgumentException("Alamat lokasi bank sampah wajib diisi");
        if (l.getKomisiPersen() == null) l.setKomisiPersen(BigDecimal.ZERO);
        if (l.getKapasitasHarian() == null) l.setKapasitasHarian(0);
        if (l.getKomisiPersen().signum() < 0 || l.getKomisiPersen().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Komisi harus antara 0 dan 100 persen");
        }
        if (l.getKapasitasHarian() < 0) throw new IllegalArgumentException("Kapasitas harian tidak boleh negatif");
        if (l.getLatitude() != null && Math.abs(l.getLatitude()) > 90 || l.getLongitude() != null && Math.abs(l.getLongitude()) > 180) {
            throw new IllegalArgumentException("Koordinat lokasi tidak valid");
        }
        l.setNama(l.getNama().trim());
        l.setAlamat(l.getAlamat().trim());
    }

    static double jarakKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.pow(Math.sin(dLng / 2), 2);
        return 6371 * 2 * Math.asin(Math.min(1, Math.sqrt(a)));
    }
}
