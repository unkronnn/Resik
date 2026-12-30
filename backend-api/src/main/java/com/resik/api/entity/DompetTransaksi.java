package com.resik.api.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "dompet_transaksi")
public class DompetTransaksi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dompet_id", nullable = false)
    @JsonIgnore
    private DompetDigital dompet;

    @Column(nullable = false, length = 20)
    private String jenis;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal jumlah;

    @Column(length = 500)
    private String deskripsi;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaksi_id")
    @JsonIgnoreProperties({"penjemputan", "hibernateLazyInitializer", "handler"})
    private Transaksi transaksi;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    /** Penarikan (DEBIT): MENUNGGU, DIBAYAR, DITOLAK. Isi saldo (DEPOSIT): MENUNGGU, DITERIMA, DITOLAK, DIBATALKAN, KEDALUWARSA. */
    @Column(name = "status_pencairan", length = 20)
    private String statusPencairan;

    @Column(length = 255)
    private String rekening;

    /** Cara isi saldo: TRANSFER, TUNAI, atau ONLINE. */
    @Column(length = 20)
    private String metode;
    @Column(name = "kode_unik")
    private Integer kodeUnik;
    @Column(name = "bukti_id")
    private java.util.UUID buktiId;
    @Column(name = "order_id", length = 64, unique = true)
    private String orderId;
    @Column(name = "url_bayar", length = 500)
    private String urlBayar;
    @Column(name = "kedaluwarsa_at")
    private LocalDateTime kedaluwarsaAt;
    /** Petugas yang menerima uang tunainya. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "penerima_id")
    @JsonIgnore
    private User penerima;
    @Column(name = "disetor_at")
    private LocalDateTime disetorAt;

    public String getMetode() { return metode; }
    public void setMetode(String metode) { this.metode = metode; }
    public Integer getKodeUnik() { return kodeUnik; }
    public void setKodeUnik(Integer kodeUnik) { this.kodeUnik = kodeUnik; }
    public java.util.UUID getBuktiId() { return buktiId; }
    public void setBuktiId(java.util.UUID buktiId) { this.buktiId = buktiId; }
    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }
    public String getUrlBayar() { return urlBayar; }
    public void setUrlBayar(String urlBayar) { this.urlBayar = urlBayar; }
    public LocalDateTime getKedaluwarsaAt() { return kedaluwarsaAt; }
    public void setKedaluwarsaAt(LocalDateTime kedaluwarsaAt) { this.kedaluwarsaAt = kedaluwarsaAt; }
    public User getPenerima() { return penerima; }
    public void setPenerima(User penerima) { this.penerima = penerima; }
    public LocalDateTime getDisetorAt() { return disetorAt; }
    public void setDisetorAt(LocalDateTime disetorAt) { this.disetorAt = disetorAt; }

    public String getStatusPencairan() { return statusPencairan; }
    public void setStatusPencairan(String statusPencairan) { this.statusPencairan = statusPencairan; }
    public String getRekening() { return rekening; }
    public void setRekening(String rekening) { this.rekening = rekening; }
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public DompetDigital getDompet() { return dompet; }
    public void setDompet(DompetDigital dompet) { this.dompet = dompet; }
    public String getJenis() { return jenis; }
    public void setJenis(String jenis) { this.jenis = jenis; }
    public BigDecimal getJumlah() { return jumlah; }
    public void setJumlah(BigDecimal jumlah) { this.jumlah = jumlah; }
    public String getDeskripsi() { return deskripsi; }
    public void setDeskripsi(String deskripsi) { this.deskripsi = deskripsi; }
    public Transaksi getTransaksi() { return transaksi; }
    public void setTransaksi(Transaksi transaksi) { this.transaksi = transaksi; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
