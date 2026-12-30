package com.resik.api.entity;

import jakarta.persistence.*;

import java.time.LocalDate;

/** Nilai kuis terbaik seorang warga pada satu hari, beserta poin yang sudah diberikan. */
@Entity
@Table(name = "kuis_hasil")
public class KuisHasil {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    private LocalDate tanggal;

    @Column(nullable = false)
    private Integer benar = 0;

    @Column(nullable = false)
    private Integer poin = 0;

    protected KuisHasil() { }

    public KuisHasil(Long userId, LocalDate tanggal) {
        this.userId = userId;
        this.tanggal = tanggal;
    }

    public Integer getBenar() { return benar; }
    public void setBenar(Integer benar) { this.benar = benar; }
    public Integer getPoin() { return poin; }
    public void setPoin(Integer poin) { this.poin = poin; }
}
