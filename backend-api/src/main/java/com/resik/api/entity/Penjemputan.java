package com.resik.api.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "penjemputan")
public class Penjemputan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler", "saldoDompet", "poinReward", "nip", "wajibGantiPassword", "username", "googleTerhubung", "tanpaPassword", "resetDimintaAt", "latitude", "longitude", "createdAt", "updatedAt"})
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "petugas_id")
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler", "saldoDompet", "poinReward", "nip", "wajibGantiPassword", "username", "googleTerhubung", "tanpaPassword", "resetDimintaAt", "latitude", "longitude", "createdAt", "updatedAt", "email", "alamat"})
    private User petugas;

    @Column(name = "tanggal_jemput", nullable = false)
    private LocalDate tanggalJemput;

    @Column(name = "waktu_jemput")
    private String waktuJemput;

    @Column(nullable = false)
    private String alamat;

    @Column(columnDefinition = "TEXT")
    private String catatan;

    @Enumerated(EnumType.STRING)
    private PenjemputanStatus status = PenjemputanStatus.MENUNGGU;

    private BigDecimal latitude;
    private BigDecimal longitude;

    @Column(name = "qr_code", unique = true)
    private String qrCode;

    @OneToMany(mappedBy = "penjemputan", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetailPenjemputan> detailList = new ArrayList<>();

    @OneToOne(mappedBy = "penjemputan", cascade = CascadeType.ALL)
    @JsonIgnoreProperties({"penjemputan", "hibernateLazyInitializer", "handler"})
    private Transaksi transaksi;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lokasi_id")
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler", "rekening", "komisiPersen", "kapasitasHarian", "pengelola", "createdAt", "updatedAt"})
    private LokasiBankSampah lokasi;

    @Column(name = "foto_id")
    private java.util.UUID fotoId;

    @Column(name = "foto_bukti_id")
    private java.util.UUID fotoBuktiId;

    /** Dua petugas yang menimbang bersamaan: yang kedua ditolak, saldo tidak dipotong dua kali. */
    @Version
    @com.fasterxml.jackson.annotation.JsonIgnore
    @Column(name = "versi", nullable = false)
    private Long versi;

    /** SESUAI atau KEBERATAN; null selama warga belum memeriksa hasil timbang. */
    private String konfirmasi;

    @Column(name = "konfirmasi_at")
    private LocalDateTime konfirmasiAt;

    private Integer nilai;
    private String ulasan;
    private String tanggapan;

    /** JEMPUT atau LANGSUNG (warga datang sendiri ke unit). */
    @Column(nullable = false)
    private String jenis = "JEMPUT";

    @com.fasterxml.jackson.annotation.JsonIgnore
    @Column(name = "kunci_setoran", unique = true)
    private String kunciSetoran;

    @Column(name = "jadwal_rutin_id")
    private Long jadwalRutinId;

    @com.fasterxml.jackson.annotation.JsonIgnore
    @Column(name = "pengingat_at")
    private LocalDateTime pengingatAt;

    public String getKonfirmasi() { return konfirmasi; }
    public void setKonfirmasi(String konfirmasi) { this.konfirmasi = konfirmasi; }
    public LocalDateTime getKonfirmasiAt() { return konfirmasiAt; }
    public void setKonfirmasiAt(LocalDateTime konfirmasiAt) { this.konfirmasiAt = konfirmasiAt; }
    public Integer getNilai() { return nilai; }
    public void setNilai(Integer nilai) { this.nilai = nilai; }
    public String getUlasan() { return ulasan; }
    public void setUlasan(String ulasan) { this.ulasan = ulasan; }
    public String getTanggapan() { return tanggapan; }
    public void setTanggapan(String tanggapan) { this.tanggapan = tanggapan; }
    public String getJenis() { return jenis; }
    public void setJenis(String jenis) { this.jenis = jenis; }
    public String getKunciSetoran() { return kunciSetoran; }
    public void setKunciSetoran(String kunciSetoran) { this.kunciSetoran = kunciSetoran; }
    public Long getJadwalRutinId() { return jadwalRutinId; }
    public void setJadwalRutinId(Long jadwalRutinId) { this.jadwalRutinId = jadwalRutinId; }
    public LocalDateTime getPengingatAt() { return pengingatAt; }
    public void setPengingatAt(LocalDateTime pengingatAt) { this.pengingatAt = pengingatAt; }

    public LokasiBankSampah getLokasi() { return lokasi; }
    public void setLokasi(LokasiBankSampah lokasi) { this.lokasi = lokasi; }
    public java.util.UUID getFotoId() { return fotoId; }
    public void setFotoId(java.util.UUID fotoId) { this.fotoId = fotoId; }
    public java.util.UUID getFotoBuktiId() { return fotoBuktiId; }
    public void setFotoBuktiId(java.util.UUID fotoBuktiId) { this.fotoBuktiId = fotoBuktiId; }

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public User getPetugas() { return petugas; }
    public void setPetugas(User petugas) { this.petugas = petugas; }
    public LocalDate getTanggalJemput() { return tanggalJemput; }
    public void setTanggalJemput(LocalDate tanggalJemput) { this.tanggalJemput = tanggalJemput; }
    public String getWaktuJemput() { return waktuJemput; }
    public void setWaktuJemput(String waktuJemput) { this.waktuJemput = waktuJemput; }
    public String getAlamat() { return alamat; }
    public void setAlamat(String alamat) { this.alamat = alamat; }
    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }
    public PenjemputanStatus getStatus() { return status; }
    public void setStatus(PenjemputanStatus status) { this.status = status; }
    public BigDecimal getLatitude() { return latitude; }
    public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }
    public String getQrCode() { return qrCode; }
    public void setQrCode(String qrCode) { this.qrCode = qrCode; }
    public List<DetailPenjemputan> getDetailList() { return detailList; }
    public void setDetailList(List<DetailPenjemputan> detailList) { this.detailList = detailList; }
    public Transaksi getTransaksi() { return transaksi; }
    public void setTransaksi(Transaksi transaksi) { this.transaksi = transaksi; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public enum PenjemputanStatus {
        MENUNGGU, DIJADWALKAN, DIPROSES, SELESAI, DIBATALKAN
    }
}
