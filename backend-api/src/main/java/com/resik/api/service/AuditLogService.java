package com.resik.api.service;

import com.resik.api.entity.AuditLog;
import com.resik.api.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepo;

    public AuditLogService(AuditLogRepository auditLogRepo) {
        this.auditLogRepo = auditLogRepo;
    }

    @Transactional
    public AuditLog record(String adminNama, String aksi, String detail) {
        AuditLog log = new AuditLog();
        log.setAdminNama(pelaku(adminNama));
        log.setAksi(aksi != null ? aksi.toUpperCase() : "INFO");
        log.setDetail(detail != null ? detail : "-");
        return auditLogRepo.save(log);
    }

    /** Label umum "Admin"/"Petugas" diganti email akun yang sedang login supaya jejak audit menunjuk orangnya. */
    private String pelaku(String label) {
        boolean umum = label == null || label.isBlank() || "Admin".equals(label) || "Petugas".equals(label);
        if (umum) {
            var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getCredentials() instanceof String email && !email.isBlank()) return email;
        }
        return label != null && !label.isBlank() ? label : "System";
    }

    public List<AuditLog> getRecent() {
        return auditLogRepo.findTop100ByOrderByCreatedAtDesc();
    }
}
