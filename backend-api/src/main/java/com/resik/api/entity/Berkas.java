package com.resik.api.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "berkas")
public class Berkas {

    @Id
    private UUID id;

    @Column(name = "pemilik_id", nullable = false)
    private Long pemilikId;

    @Column(name = "tipe_konten", nullable = false, length = 50)
    private String tipeKonten;

    @Column(nullable = false)
    private byte[] data;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    protected Berkas() { }

    public Berkas(UUID id, Long pemilikId, String tipeKonten, byte[] data) {
        this.id = id;
        this.pemilikId = pemilikId;
        this.tipeKonten = tipeKonten;
        this.data = data;
    }

    public UUID getId() { return id; }
    public Long getPemilikId() { return pemilikId; }
    public String getTipeKonten() { return tipeKonten; }
    public byte[] getData() { return data; }
}
