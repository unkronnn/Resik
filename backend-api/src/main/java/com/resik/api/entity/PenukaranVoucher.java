package com.resik.api.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "penukaran_voucher")
public class PenukaranVoucher {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnoreProperties(value = {"hibernateLazyInitializer", "handler", "email", "alamat", "noTelp", "saldoDompet", "poinReward",
            "nip", "shift", "areaTugas", "latitude", "longitude", "wajibGantiPassword", "username", "googleTerhubung", "tanpaPassword", "resetDimintaAt", "createdAt", "updatedAt"})
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "voucher_id", nullable = false)
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    private Voucher voucher;

    @Column(nullable = false)
    private Integer poin;

    @Column(nullable = false, unique = true, length = 32)
    private String kode;

    /** AKTIF (belum dipakai) atau DIPAKAI. */
    @Column(nullable = false, length = 20)
    private String status = "AKTIF";

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public Voucher getVoucher() { return voucher; }
    public void setVoucher(Voucher voucher) { this.voucher = voucher; }
    public Integer getPoin() { return poin; }
    public void setPoin(Integer poin) { this.poin = poin; }
    public String getKode() { return kode; }
    public void setKode(String kode) { this.kode = kode; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
