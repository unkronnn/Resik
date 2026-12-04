package com.resik.api.controller;

import com.resik.api.entity.AuditLog;
import com.resik.api.service.AuditLogService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/audit")
public class AuditLogController {

    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public List<AuditLog> getRecent() {
        return auditLogService.getRecent();
    }
}
