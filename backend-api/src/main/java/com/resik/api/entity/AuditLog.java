package com.resik.api.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "audit_log")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "admin_nama", nullable = false)
    private String adminNama;

    @Column(nullable = false, length = 64)
    private String aksi;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String detail;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getAdminNama() { return adminNama; }
    public void setAdminNama(String adminNama) { this.adminNama = adminNama; }
    public String getAksi() { return aksi; }
    public void setAksi(String aksi) { this.aksi = aksi; }
    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
