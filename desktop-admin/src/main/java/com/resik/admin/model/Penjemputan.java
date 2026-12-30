package com.resik.admin.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Penjemputan {
    private Long id;
    private User user;
    private User petugas;
    private String alamat;
    private LocalDate tanggalJemput;
    private String waktuJemput;
    private String status;
    private String qrCode;
    private String catatan;
    private List<DetailPenjemputan> detailList;
    private Transaksi transaksi;
    private Lokasi lokasi;
    private String fotoId;
    private String fotoBuktiId;
    private String jenis;
    private String konfirmasi;
    private Integer nilai;
    private String ulasan;
    private String tanggapan;

    public String getJenis() { return jenis; }
    /** Warga mengantar sendiri, jadi tidak masuk rute dan jadwal jemput. */
    public boolean diantar() { return "LANGSUNG".equals(jenis); }

    /** Biaya yang dibayar warga; nol bila belum ditimbang atau setoran lama yang dulu dibayarkan ke warga. */
    public BigDecimal biaya() {
        return transaksi == null || !transaksi.isDitagih() || transaksi.getTotalHarga() == null ? BigDecimal.ZERO : transaksi.getTotalHarga();
    }
    public void setJenis(String jenis) { this.jenis = jenis; }
    /** SESUAI, KEBERATAN, atau null bila warga belum memeriksa. */
    public String getKonfirmasi() { return konfirmasi; }
    public void setKonfirmasi(String konfirmasi) { this.konfirmasi = konfirmasi; }
    public Integer getNilai() { return nilai; }
    public void setNilai(Integer nilai) { this.nilai = nilai; }
    public String getUlasan() { return ulasan; }
    public void setUlasan(String ulasan) { this.ulasan = ulasan; }
    public String getTanggapan() { return tanggapan; }
    public void setTanggapan(String tanggapan) { this.tanggapan = tanggapan; }

    public Lokasi getLokasi() { return lokasi; }
    public void setLokasi(Lokasi lokasi) { this.lokasi = lokasi; }
    public String getFotoId() { return fotoId; }
    public void setFotoId(String fotoId) { this.fotoId = fotoId; }
    public String getFotoBuktiId() { return fotoBuktiId; }
    public void setFotoBuktiId(String fotoBuktiId) { this.fotoBuktiId = fotoBuktiId; }

    /** Unit bank sampah yang melayani penjemputan ini. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Lokasi(Long id, String nama) { }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public User getPetugas() { return petugas; }
    public void setPetugas(User petugas) { this.petugas = petugas; }
    public String getAlamat() { return alamat; }
    public void setAlamat(String alamat) { this.alamat = alamat; }
    public LocalDate getTanggalJemput() { return tanggalJemput; }
    public void setTanggalJemput(LocalDate tanggalJemput) { this.tanggalJemput = tanggalJemput; }
    public String getWaktuJemput() { return waktuJemput; }
    public void setWaktuJemput(String waktuJemput) { this.waktuJemput = waktuJemput; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getQrCode() { return qrCode; }
    public void setQrCode(String qrCode) { this.qrCode = qrCode; }
    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }
    public List<DetailPenjemputan> getDetailList() { return detailList; }
    public void setDetailList(List<DetailPenjemputan> detailList) { this.detailList = detailList; }
    public Transaksi getTransaksi() { return transaksi; }
    public void setTransaksi(Transaksi transaksi) { this.transaksi = transaksi; }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DetailPenjemputan {
        private Long id;
        private Sampah sampah;
        private BigDecimal estimasiBerat;
        private BigDecimal beratAktual;
        private BigDecimal subtotal;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Sampah getSampah() { return sampah; }
        public void setSampah(Sampah sampah) { this.sampah = sampah; }
        public BigDecimal getEstimasiBerat() { return estimasiBerat; }
        public void setEstimasiBerat(BigDecimal estimasiBerat) { this.estimasiBerat = estimasiBerat; }
        public BigDecimal getBeratAktual() { return beratAktual; }
        public void setBeratAktual(BigDecimal beratAktual) { this.beratAktual = beratAktual; }
        public BigDecimal getSubtotal() { return subtotal; }
        public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Transaksi {
        private Long id;
        private BigDecimal totalHarga;
        private String status;
        private boolean ditagih = true;

        /** Salah untuk setoran lama yang dulu dibayarkan ke warga. */
        public boolean isDitagih() { return ditagih; }
        public void setDitagih(boolean ditagih) { this.ditagih = ditagih; }

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public BigDecimal getTotalHarga() { return totalHarga; }
        public void setTotalHarga(BigDecimal totalHarga) { this.totalHarga = totalHarga; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }
}
