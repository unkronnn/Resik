package com.resik.api.service;

import com.resik.api.entity.Sampah;
import com.resik.api.repository.SampahRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class SampahService {

    private static final Set<String> ALLOWED_KATEGORI = Set.of("ORGANIK", "ANORGANIK", "B3", "RESIDU");

    private final SampahRepository sampahRepo;
    private final AuditLogService auditLogService;

    public SampahService(SampahRepository sampahRepo, AuditLogService auditLogService) {
        this.sampahRepo = sampahRepo;
        this.auditLogService = auditLogService;
    }

    public List<Sampah> getAllActive() {
        return sampahRepo.findByIsActiveTrue();
    }

    public Optional<Sampah> getById(Long id) {
        return sampahRepo.findById(id);
    }

    public List<Sampah> getByKategori(String kategori) {
        return sampahRepo.findByKategori(kategori);
    }

    public List<Sampah> search(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return sampahRepo.findByIsActiveTrue();
        }
        return sampahRepo.searchByKeyword(keyword.trim());
    }

    @Transactional
    public Sampah create(Sampah sampah) {
        validateSampah(sampah);
        sampah.setId(null);
        if (sampah.getIsActive() == null) sampah.setIsActive(true);
        Sampah saved = sampahRepo.save(sampah);
        auditLogService.record("Admin", "CREATE_SAMPAH", "Tambah jenis sampah: " + saved.getNama() + " (Rp " + saved.getHargaPerKg() + "/kg)");
        return saved;
    }

    @Transactional
    public Optional<Sampah> update(Long id, Sampah req) {
        validateSampah(req);
        return sampahRepo.findById(id).map(s -> {
            s.setKategori(req.getKategori());
            s.setNama(req.getNama());
            s.setHargaPerKg(req.getHargaPerKg());
            s.setDeskripsi(req.getDeskripsi());
            if (req.getIsActive() != null) s.setIsActive(req.getIsActive());
            Sampah saved = sampahRepo.save(s);
            auditLogService.record("Admin", "UPDATE_SAMPAH", "Perbarui sampah #" + id + " (" + saved.getNama() + " -> Rp " + saved.getHargaPerKg() + "/kg)");
            return saved;
        });
    }

    @Transactional
    public void delete(Long id) {
        if (id == null || !sampahRepo.existsById(id)) {
            throw new IllegalArgumentException("Sampah #" + id + " tidak ditemukan");
        }
        sampahRepo.deleteById(id);
        auditLogService.record("Admin", "DELETE_SAMPAH", "Hapus sampah #" + id);
    }

    private void validateSampah(Sampah s) {
        if (s == null) {
            throw new IllegalArgumentException("Data sampah wajib diisi");
        }
        if (s.getNama() == null || s.getNama().isBlank()) {
            throw new IllegalArgumentException("Nama sampah wajib diisi");
        }
        if (s.getKategori() == null || s.getKategori().isBlank()) {
            throw new IllegalArgumentException("Kategori sampah wajib diisi");
        }
        String normalizedKategori = s.getKategori().trim().toUpperCase();
        if (!ALLOWED_KATEGORI.contains(normalizedKategori)) {
            throw new IllegalArgumentException("Kategori sampah harus salah satu dari: ORGANIK, ANORGANIK, B3, RESIDU");
        }
        if (s.getHargaPerKg() == null || s.getHargaPerKg().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Harga per kg tidak boleh kosong atau negatif");
        }
        s.setNama(s.getNama().trim());
        s.setKategori(normalizedKategori);
    }
}
