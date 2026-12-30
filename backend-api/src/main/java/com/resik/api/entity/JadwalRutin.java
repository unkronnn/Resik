package com.resik.api.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Permintaan jemput yang berulang. Penjemputan dibuat otomatis beberapa hari sebelum harinya. */
@Entity
@Table(name = "jadwal_rutin")
public class JadwalRutin {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** 1 = Senin sampai 7 = Minggu. */
    @Column(nullable = false)
    private Integer hari;

    @Column(name = "selang_minggu", nullable = false)
    private Integer selangMinggu = 1;

    @Column(name = "waktu_jemput")
    private String waktuJemput;

    @Column(nullable = false)
    private String alamat;

    private String catatan;
    private BigDecimal latitude;
    private BigDecimal longitude;

    @Column(name = "is_active", nullable = false)
    private boolean aktif = true;

    @Column(nullable = false)
    private LocalDate berikutnya;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "jadwal_rutin_detail", joinColumns = @JoinColumn(name = "jadwal_id"))
    private List<Isi> details = new ArrayList<>();

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    @Embeddable
    public static class Isi {
        @Column(name = "sampah_id", nullable = false)
        private Long sampahId;
        @Column(name = "estimasi_berat", nullable = false)
        private BigDecimal estimasiBerat;

        protected Isi() { }

        public Isi(Long sampahId, BigDecimal estimasiBerat) {
            this.sampahId = sampahId;
            this.estimasiBerat = estimasiBerat;
        }

        public Long getSampahId() { return sampahId; }
        public BigDecimal getEstimasiBerat() { return estimasiBerat; }
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public Integer getHari() { return hari; }
    public void setHari(Integer hari) { this.hari = hari; }
    public Integer getSelangMinggu() { return selangMinggu; }
    public void setSelangMinggu(Integer selangMinggu) { this.selangMinggu = selangMinggu; }
    public String getWaktuJemput() { return waktuJemput; }
    public void setWaktuJemput(String waktuJemput) { this.waktuJemput = waktuJemput; }
    public String getAlamat() { return alamat; }
    public void setAlamat(String alamat) { this.alamat = alamat; }
    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }
    public BigDecimal getLatitude() { return latitude; }
    public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
    public LocalDate getBerikutnya() { return berikutnya; }
    public void setBerikutnya(LocalDate berikutnya) { this.berikutnya = berikutnya; }
    public List<Isi> getDetails() { return details; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
