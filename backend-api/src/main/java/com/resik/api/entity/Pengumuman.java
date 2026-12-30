package com.resik.api.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "pengumuman")
public class Pengumuman {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String judul;

    @Column(nullable = false)
    private String isi;

    /** SEMUA, WARGA, atau PETUGAS. */
    @Column(nullable = false)
    private String sasaran;

    @Column(nullable = false)
    private Integer penerima = 0;

    private String pembuat;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    protected Pengumuman() { }

    public Pengumuman(String judul, String isi, String sasaran, int penerima, String pembuat) {
        this.judul = judul;
        this.isi = isi;
        this.sasaran = sasaran;
        this.penerima = penerima;
        this.pembuat = pembuat;
    }

    public Long getId() { return id; }
    public String getJudul() { return judul; }
    public String getIsi() { return isi; }
    public String getSasaran() { return sasaran; }
    public Integer getPenerima() { return penerima; }
    public String getPembuat() { return pembuat; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
