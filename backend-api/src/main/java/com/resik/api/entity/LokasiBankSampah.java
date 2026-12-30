package com.resik.api.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "lokasi_bank_sampah")
public class LokasiBankSampah {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nama;

    @Column(nullable = false)
    private String alamat;

    @Column(name = "jam_operasional")
    private String jamOperasional;

    @Column(name = "telepon")
    private String telepon;

    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();

    /** MENUNGGU (pengajuan petugas), AKTIF, NONAKTIF, atau DITOLAK. */
    @Column(nullable = false, length = 20)
    private String status = "AKTIF";

    private String pengelola;

    private String rekening;

    @Column(name = "komisi_persen", nullable = false, precision = 5, scale = 2)
    private java.math.BigDecimal komisiPersen = java.math.BigDecimal.ZERO;

    @Column(name = "kapasitas_harian", nullable = false)
    private Integer kapasitasHarian = 0;

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getPengelola() { return pengelola; }
    public void setPengelola(String pengelola) { this.pengelola = pengelola; }
    public String getRekening() { return rekening; }
    public void setRekening(String rekening) { this.rekening = rekening; }
    public java.math.BigDecimal getKomisiPersen() { return komisiPersen; }
    public void setKomisiPersen(java.math.BigDecimal komisiPersen) { this.komisiPersen = komisiPersen; }
    public Integer getKapasitasHarian() { return kapasitasHarian; }
    public void setKapasitasHarian(Integer kapasitasHarian) { this.kapasitasHarian = kapasitasHarian; }
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }
    public String getAlamat() { return alamat; }
    public void setAlamat(String alamat) { this.alamat = alamat; }
    public String getJamOperasional() { return jamOperasional; }
    public void setJamOperasional(String jamOperasional) { this.jamOperasional = jamOperasional; }
    public String getTelepon() { return telepon; }
    public void setTelepon(String telepon) { this.telepon = telepon; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
