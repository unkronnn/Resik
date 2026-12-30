package com.resik.api.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "penjualan_stok")
public class PenjualanStok {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String kategori;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal berat;

    @Column(name = "harga_per_kg", nullable = false, precision = 12, scale = 2)
    private BigDecimal hargaPerKg;

    @Column(nullable = false)
    private String pengepul;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    protected PenjualanStok() { }

    public PenjualanStok(String kategori, BigDecimal berat, BigDecimal hargaPerKg, String pengepul) {
        this.kategori = kategori;
        this.berat = berat;
        this.hargaPerKg = hargaPerKg;
        this.pengepul = pengepul;
    }

    public Long getId() { return id; }
    public String getKategori() { return kategori; }
    public BigDecimal getBerat() { return berat; }
    public BigDecimal getHargaPerKg() { return hargaPerKg; }
    public String getPengepul() { return pengepul; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
