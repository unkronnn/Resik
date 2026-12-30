package com.resik.api.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "role", discriminatorType = DiscriminatorType.STRING)
public abstract class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nama;

    @Column(nullable = false, unique = true)
    private String email;

    @JsonIgnore
    @Column(nullable = false)
    private String password;

    private String alamat;
    private String noTelp;

    @Column(name = "nip")
    private String nip;
    @Column(name = "shift")
    private String shift;
    @Column(name = "area_tugas")
    private String areaTugas;

    @Column(name = "saldo_dompet", precision = 15, scale = 2)
    private BigDecimal saldoDompet = BigDecimal.ZERO;

    @Column(name = "poin_reward")
    private Integer poinReward = 0;

    private BigDecimal latitude;
    private BigDecimal longitude;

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

    @Column(name = "is_active", nullable = false)
    private boolean aktif = true;

    @Column(name = "wajib_ganti_password", nullable = false)
    private boolean wajibGantiPassword = false;

    /** Dinaikkan saat password berubah agar semua token lama langsung tidak berlaku. */
    @JsonIgnore
    @Column(name = "versi_token", nullable = false)
    private int versiToken = 0;

    @Column(name = "reset_diminta_at")
    private LocalDateTime resetDimintaAt;

    @Column(name = "foto_id")
    private java.util.UUID fotoId;

    @Column(length = 30, unique = true)
    private String username;

    /** Nomor telepon dalam bentuk 62xxx untuk login; kosong bila nomornya dipakai akun lain. */
    @JsonIgnore
    @Column(name = "telp_login", length = 20, unique = true)
    private String telpLogin;

    @JsonIgnore
    @Column(name = "google_sub", length = 64, unique = true)
    private String googleSub;

    @Column(name = "tanpa_password", nullable = false)
    private boolean tanpaPassword = false;

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getTelpLogin() { return telpLogin; }
    public void setTelpLogin(String telpLogin) { this.telpLogin = telpLogin; }
    public String getGoogleSub() { return googleSub; }
    public void setGoogleSub(String googleSub) { this.googleSub = googleSub; }
    public boolean isGoogleTerhubung() { return googleSub != null; }
    public boolean isTanpaPassword() { return tanpaPassword; }
    public void setTanpaPassword(boolean tanpaPassword) { this.tanpaPassword = tanpaPassword; }

    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
    public boolean isWajibGantiPassword() { return wajibGantiPassword; }
    public void setWajibGantiPassword(boolean wajibGantiPassword) { this.wajibGantiPassword = wajibGantiPassword; }
    public int getVersiToken() { return versiToken; }
    public void setVersiToken(int versiToken) { this.versiToken = versiToken; }
    public LocalDateTime getResetDimintaAt() { return resetDimintaAt; }
    public void setResetDimintaAt(LocalDateTime resetDimintaAt) { this.resetDimintaAt = resetDimintaAt; }
    public java.util.UUID getFotoId() { return fotoId; }
    public void setFotoId(java.util.UUID fotoId) { this.fotoId = fotoId; }

    public abstract String getRole();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getAlamat() { return alamat; }
    public void setAlamat(String alamat) { this.alamat = alamat; }
    public String getNoTelp() { return noTelp; }
    public void setNoTelp(String noTelp) { this.noTelp = noTelp; }
    public String getNip() { return nip; }
    public void setNip(String nip) { this.nip = nip; }
    public String getShift() { return shift; }
    public void setShift(String shift) { this.shift = shift; }
    public String getAreaTugas() { return areaTugas; }
    public void setAreaTugas(String areaTugas) { this.areaTugas = areaTugas; }
    public BigDecimal getSaldoDompet() { return saldoDompet; }
    public void setSaldoDompet(BigDecimal saldoDompet) { this.saldoDompet = saldoDompet; }
    public Integer getPoinReward() { return poinReward; }
    public void setPoinReward(Integer poinReward) { this.poinReward = poinReward; }
    public BigDecimal getLatitude() { return latitude; }
    public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
