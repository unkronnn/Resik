package com.resik.api.service;

import com.resik.api.entity.ArtikelEdukasi;
import com.resik.api.repository.ArtikelEdukasiRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

@Service
public class EdukasiService {

    private final ArtikelEdukasiRepository repo;
    private final AuditLogService auditLogService;

    public EdukasiService(ArtikelEdukasiRepository repo, AuditLogService auditLogService) {
        this.repo = repo;
        this.auditLogService = auditLogService;
    }

    public List<ArtikelEdukasi> list(String kategori, String keyword) {
        if (keyword != null && !keyword.isBlank()) {
            return repo.searchByKeyword(keyword.trim());
        }
        if (kategori != null && !kategori.isBlank() && !"Semua".equalsIgnoreCase(kategori)) {
            return repo.findByKategoriOrderByCreatedAtDesc(kategori.toUpperCase());
        }
        return repo.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public ArtikelEdukasi create(ArtikelEdukasi artikel) {
        if (artikel.getJudul() == null || artikel.getJudul().isBlank()) {
            throw new IllegalArgumentException("Judul artikel wajib diisi");
        }
        if (artikel.getKategori() == null || artikel.getKategori().isBlank()) {
            artikel.setKategori("ORGANIK");
        }
        if (artikel.getKonten() == null || artikel.getKonten().isBlank()) {
            throw new IllegalArgumentException("Isi artikel wajib diisi");
        }
        artikel.setId(null);
        ArtikelEdukasi saved = repo.save(artikel);
        auditLogService.record("Admin", "CREATE_EDUKASI", "Buat artikel edukasi: " + saved.getJudul());
        return saved;
    }

    @Transactional
    public Optional<ArtikelEdukasi> update(Long id, ArtikelEdukasi req) {
        return repo.findById(id).map(a -> {
            if (req.getJudul() != null) a.setJudul(req.getJudul());
            if (req.getKategori() != null) a.setKategori(req.getKategori());
            if (req.getImageUrl() != null) a.setImageUrl(req.getImageUrl());
            if (req.getKonten() != null) a.setKonten(req.getKonten());
            ArtikelEdukasi saved = repo.save(a);
            auditLogService.record("Admin", "UPDATE_EDUKASI", "Perbarui artikel #" + id + ": " + saved.getJudul());
            return saved;
        });
    }

    @Transactional
    public void delete(Long id) {
        repo.deleteById(id);
        auditLogService.record("Admin", "DELETE_EDUKASI", "Hapus artikel edukasi #" + id);
    }
}
