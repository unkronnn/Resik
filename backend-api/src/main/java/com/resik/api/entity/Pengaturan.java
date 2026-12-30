package com.resik.api.entity;

import jakarta.persistence.*;

/** Satu pengaturan yang bisa diubah admin tanpa memasang ulang server. */
@Entity
@Table(name = "pengaturan")
public class Pengaturan {

    @Id
    @Column(length = 50)
    private String kunci;

    @Column(nullable = false, length = 255)
    private String nilai;

    protected Pengaturan() { }

    public Pengaturan(String kunci, String nilai) {
        this.kunci = kunci;
        this.nilai = nilai;
    }

    public String getNilai() { return nilai; }
}