package com.resik.api.service;

import com.resik.api.entity.Pengumuman;
import com.resik.api.repository.PengumumanRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class PengumumanService {

    private static final Map<String, List<String>> PERAN = Map.of(
            "SEMUA", List.of("MASYARAKAT", "PETUGAS", "ADMIN"), "WARGA", List.of("MASYARAKAT"), "PETUGAS", List.of("PETUGAS"));

    private final PengumumanRepository repo;
    private final AuditLogService auditLog;

    public PengumumanService(PengumumanRepository repo, AuditLogService auditLog) {
        this.repo = repo;
        this.auditLog = auditLog;
    }

    public record Permintaan(String judul, String isi, String sasaran) { }

    public List<Pengumuman> riwayat() { return repo.findTop50ByOrderByIdDesc(); }

    @Transactional
    public Pengumuman kirim(Permintaan r, String pembuat) {
        if (r == null || r.judul() == null || r.judul().isBlank()) throw new IllegalArgumentException("Judul pengumuman wajib diisi");
        if (r.isi() == null || r.isi().isBlank()) throw new IllegalArgumentException("Isi pengumuman wajib diisi");
        if (r.judul().trim().length() > 100) throw new IllegalArgumentException("Judul maksimal 100 karakter");
        if (r.isi().trim().length() > 1000) throw new IllegalArgumentException("Isi pengumuman maksimal 1000 karakter");
        String sasaran = r.sasaran() == null ? "WARGA" : r.sasaran().trim().toUpperCase();
        if (!PERAN.containsKey(sasaran)) throw new IllegalArgumentException("Sasaran pengumuman tidak valid");
        int n = repo.kirimKe(r.judul().trim(), r.isi().trim(), PERAN.get(sasaran));
        Pengumuman p = repo.save(new Pengumuman(r.judul().trim(), r.isi().trim(), sasaran, n, pembuat));
        auditLog.record("Admin", "KIRIM_PENGUMUMAN", "\"" + p.getJudul() + "\" ke " + n + " akun");
        return p;
    }
}
