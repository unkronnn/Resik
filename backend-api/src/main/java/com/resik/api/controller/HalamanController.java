package com.resik.api.controller;

import com.resik.api.service.AkunGoogle;
import com.resik.api.service.Midtrans;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

import java.util.Map;

/** Halaman dan pengaturan yang boleh dibuka tanpa login. */
@RestController
public class HalamanController {

    private final AkunGoogle google;
    private final Midtrans midtrans;
    private final String kontak;

    public HalamanController(AkunGoogle google, Midtrans midtrans, @Value("${resik.kontak:}") String kontak) {
        this.google = google;
        this.midtrans = midtrans;
        this.kontak = kontak.isBlank() ? "admin lewat menu Pesan di aplikasi" : HtmlUtils.htmlEscape(kontak.trim());
    }

    /** Aplikasi hanya menampilkan tombol yang memang sudah bisa dipakai. */
    @GetMapping("/api/pengaturan/publik")
    public Map<String, Object> pengaturan() {
        return Map.of("googleClientId", google.clientId(), "pembayaranOnline", midtrans.aktif());
    }

    @GetMapping(value = "/privasi", produces = MediaType.TEXT_HTML_VALUE + ";charset=UTF-8")
    public String privasi() {
        return halaman("Kebijakan privasi", """
            <p>Halaman ini menjelaskan data yang disimpan aplikasi Resik dan untuk apa data itu dipakai.</p>
            <h2>Data yang disimpan</h2>
            <ul>
              <li>Nama, email, nomor telepon, username, alamat, dan foto profil yang Anda isi sendiri.</li>
              <li>Titik lokasi penjemputan, hanya saat Anda memilihnya di formulir jemput.</li>
              <li>Riwayat setoran, saldo, poin, bukti transfer, dan pesan Anda dengan admin.</li>
              <li>Jika masuk dengan Google: nama, email, dan nomor pengenal akun Google. Password Google tidak pernah kami terima.</li>
            </ul>
            <h2>Siapa yang bisa melihat</h2>
            <p>Admin dan petugas bank sampah melihat data yang diperlukan untuk menjemput dan mencatat setoran. Untuk pembayaran online,
            nama depan dan jumlah pembayaran dikirim ke Midtrans sebagai pemroses pembayaran. Peta memuat gambar dari OpenStreetMap.
            Kami tidak menjual data Anda.</p>
            <h2>Menghapus data</h2>
            <p>Anda bisa menghapus akun kapan saja. Caranya ada di <a href="/hapus-akun">halaman hapus akun</a>.</p>
            <h2>Pertanyaan</h2>
            <p>Hubungi %s.</p>""".formatted(kontak));
    }

    @GetMapping(value = "/hapus-akun", produces = MediaType.TEXT_HTML_VALUE + ";charset=UTF-8")
    public String hapusAkun() {
        return halaman("Hapus akun Resik", """
            <ol>
              <li>Buka aplikasi Resik, lalu masuk ke Profil.</li>
              <li>Pilih Hapus akun.</li>
              <li>Jika masih ada saldo, tulis rekening tujuan pengembaliannya.</li>
              <li>Masukkan password, lalu tekan Hapus akun.</li>
            </ol>
            <p>Yang dihapus: nama, email, nomor telepon, username, alamat, lokasi, foto, bukti transfer, pesan, pemberitahuan, dan jadwal rutin.</p>
            <p>Yang tetap disimpan tanpa identitas Anda: berat setoran dan catatan uang untuk pembukuan. Jika ada saldo yang dikembalikan,
            rekening tujuannya tetap tersimpan sebagai bukti pembayaran. Catatan pemeriksaan milik admin bisa memuat nama Anda pada transaksi lama.</p>
            <p>Tidak bisa membuka aplikasi? Hubungi %s.</p>""".formatted(kontak));
    }

    @GetMapping(value = "/pembayaran/selesai", produces = MediaType.TEXT_HTML_VALUE + ";charset=UTF-8")
    public String selesai() {
        return halaman("Kembali ke Resik", """
            <p>Saldo bertambah setelah pembayaran Anda dikonfirmasi, biasanya dalam beberapa detik.</p>
            <p><a class="tombol" href="resik://dompet">Buka aplikasi Resik</a></p>""");
    }

    private static String halaman(String judul, String isi) {
        return """
            <!doctype html><html lang="id"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
            <title>%1$s</title><style>
            body{font:16px/1.65 system-ui,sans-serif;color:#141512;background:#fff;max-width:640px;margin:0 auto;padding:40px 20px}
            h1{font-size:28px;line-height:1.2}h2{font-size:18px;margin-top:32px}a{color:inherit}
            .tombol{display:inline-block;background:#c6f221;padding:12px 20px;border-radius:999px;text-decoration:none;font-weight:600}
            </style></head><body><h1>%1$s</h1>%2$s</body></html>""".formatted(judul, isi);
    }
}
