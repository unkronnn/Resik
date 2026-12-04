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
        log.setAdminNama(adminNama != null && !adminNama.isBlank() ? adminNama : "System");
        log.setAksi(aksi != null ? aksi.toUpperCase() : "INFO");
        log.setDetail(detail != null ? detail : "-");
        return auditLogRepo.save(log);
    }

    public List<AuditLog> getRecent() {
        return auditLogRepo.findTop100ByOrderByCreatedAtDesc();
    }
}
