package com.resik.client.data

/** Bentuk data dari server. Semua punya nilai bawaan supaya field yang hilang tidak membuat aplikasi jatuh. */
data class Akun(val id: Long = 0, val nama: String = "", val email: String = "", val role: String = "") {
    val staf get() = role == "PETUGAS" || role == "ADMIN"
}

data class JawabanMasuk(
    val token: String? = null, val userId: Long = 0, val nama: String? = null, val email: String? = null,
    val role: String? = null, val wajibGantiPassword: Boolean = false,
)

data class Pengguna(
    val id: Long = 0, val nama: String? = null, val email: String? = null, val alamat: String? = null,
    val noTelp: String? = null, val shift: String? = null, val areaTugas: String? = null,
    val saldoDompet: Double = 0.0, val poinReward: Int = 0, val fotoId: String? = null,
    val username: String? = null, val googleTerhubung: Boolean = false, val tanpaPassword: Boolean = false,
)

/** Pilihan yang sudah diaktifkan pemilik server; tombolnya tidak ditampilkan bila belum. */
data class Pengaturan(val googleClientId: String = "", val pembayaranOnline: Boolean = false)
data class Nonce(val nonce: String = "")

data class Sampah(
    val id: Long = 0, val kategori: String? = null, val nama: String? = null,
    val hargaPerKg: Double = 0.0, val deskripsi: String? = null,
)

data class Rincian(
    val id: Long = 0, val sampah: Sampah? = null, val estimasiBerat: Double? = null,
    val beratAktual: Double? = null, val subtotal: Double? = null,
)

/** [ditagih] salah untuk setoran lama yang dulu dibayarkan ke warga. */
data class Setoran(val totalHarga: Double = 0.0, val ditagih: Boolean = true)

data class Lokasi(
    val id: Long = 0, val nama: String? = null, val alamat: String? = null, val jamOperasional: String? = null,
    val telepon: String? = null, val latitude: Double? = null, val longitude: Double? = null,
)

data class Penjemputan(
    val id: Long = 0, val user: Pengguna? = null, val petugas: Pengguna? = null, val lokasi: Lokasi? = null,
    val tanggalJemput: String? = null, val waktuJemput: String? = null, val alamat: String? = null,
    val catatan: String? = null, val status: String? = null, val latitude: Double? = null, val longitude: Double? = null,
    val qrCode: String? = null, val detailList: List<Rincian>? = null, val transaksi: Setoran? = null,
    val fotoId: String? = null, val fotoBuktiId: String? = null, val jenis: String? = null,
    val konfirmasi: String? = null, val nilai: Int? = null, val ulasan: String? = null, val tanggapan: String? = null,
) {
    /** Yang dibayar warga untuk setoran ini. */
    val biaya get() = transaksi?.takeIf { it.ditagih }?.totalHarga ?: 0.0
    val langsung get() = jenis == "LANGSUNG"
    val berat get() = detailList.orEmpty().sumOf { it.beratAktual ?: it.estimasiBerat ?: 0.0 }
    val selesai get() = status == "SELESAI" || status == "DIBATALKAN"
}

data class IsiRutin(val sampahId: Long = 0, val estimasiBerat: Double = 0.0)

data class JadwalRutin(
    val id: Long = 0, val hari: Int = 1, val selangMinggu: Int = 1, val waktuJemput: String? = null, val alamat: String? = null,
    val aktif: Boolean = false, val berikutnya: String? = null, val details: List<IsiRutin>? = null,
)

data class SoalServer(val benda: String = "", val kategori: String = "", val alasan: String = "")
data class Kuis(val soal: List<SoalServer>? = null, val poinHariIni: Int = 0, val poinMaks: Int = 0)
data class HasilKuis(val benar: Int = 0, val poin: Int = 0, val poinHariIni: Int = 0, val poinMaks: Int = 0)

data class Saldo(val saldo: Double = 0.0, val poinReward: Int = 0)

data class Rekening(val rekening: String? = null)

data class Mutasi(
    val id: Long = 0, val jenis: String? = null, val jumlah: Double = 0.0, val keterangan: String? = null,
    val rekening: String? = null, val statusPencairan: String? = null, val createdAt: String? = null,
    val metode: String? = null, val kodeUnik: Int? = null, val buktiId: String? = null, val urlBayar: String? = null, val nama: String? = null,
) {
    val menungguDeposit get() = jenis == "DEPOSIT" && statusPencairan == "MENUNGGU"
}

/** Uang tunai warga yang dipegang petugas dan belum disetor ke admin. */
data class KasPetugas(val total: Double = 0.0, val isi: List<Mutasi>? = null)

data class Voucher(
    val id: Long = 0, val nama: String? = null, val deskripsi: String? = null, val poin: Int = 0, val stok: Int = 0,
)

data class Penukaran(
    val id: Long = 0, val voucher: Voucher? = null, val poin: Int = 0, val kode: String? = null,
    val status: String? = null, val createdAt: String? = null,
)

data class Notifikasi(
    val id: Long = 0, val judul: String? = null, val pesan: String? = null, val status: String? = null,
    val createdAt: String? = null,
)

data class Artikel(
    val id: Long = 0, val judul: String? = null, val kategori: String? = null, val imageUrl: String? = null,
    val konten: String? = null, val createdAt: String? = null,
)

data class Peringkat(val rank: Int = 0, val userId: Long = 0, val nama: String? = null, val poin: Int = 0)

data class PesanChat(
    val id: Long = 0, val pengirim: String? = null, val pesan: String? = null, val createdAt: String? = null,
)

data class Dampak(val totalSampahKg: Double = 0.0, val estimasiCO2Reduction: Double = 0.0, val estimasiPohon: Double = 0.0)

data class JumlahBaru(val jumlah: Int = 0)
data class IdBerkas(val id: String? = null)
