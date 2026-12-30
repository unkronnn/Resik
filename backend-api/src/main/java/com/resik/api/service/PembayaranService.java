package com.resik.api.service;

import com.resik.api.entity.DompetTransaksi;
import com.resik.api.entity.User;
import com.resik.api.repository.DompetTransaksiRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Isi saldo lewat Midtrans. Saldo hanya bertambah dari jawaban API status Midtrans, bukan dari isi webhook atau klaim aplikasi.
 * Panggilan jaringan selalu di luar transaksi database.
 */
@Service
public class PembayaranService {

    private static final Logger log = LoggerFactory.getLogger(PembayaranService.class);
    private static final String AWALAN = "RESIK-";
    private static final Set<String> UANG_KEMBALI = Set.of("refund", "partial_refund", "chargeback", "partial_chargeback", "cancel");
    private static final String CATATAN_KEMBALI = " (uang ditarik kembali di Midtrans)";

    private final Midtrans midtrans;
    private final DompetService dompet;
    private final DompetTransaksiRepository repo;
    private final AuditLogService audit;
    private final TransactionTemplate tx;

    public PembayaranService(Midtrans midtrans, DompetService dompet, DompetTransaksiRepository repo, AuditLogService audit, PlatformTransactionManager tm) {
        this.midtrans = midtrans;
        this.dompet = dompet;
        this.repo = repo;
        this.audit = audit;
        this.tx = new TransactionTemplate(tm);
    }

    private record Baru(Long id, String orderId, String nama) { }

    public Map<String, Object> buat(Long userId, BigDecimal jumlah) {
        if (!midtrans.aktif()) throw new IllegalStateException("Pembayaran online belum tersedia. Pilih transfer atau tunai dulu.");
        Baru b = tx.execute(s -> {
            DompetTransaksi t = repo.save(dompet.depositBaru(userId, jumlah, "ONLINE"));
            t.setOrderId(AWALAN + t.getId() + "-" + UUID.randomUUID().toString().substring(0, 8));
            t.setKedaluwarsaAt(LocalDateTime.now().plusHours(Midtrans.JAM_BERLAKU));
            User u = t.getDompet().getUser();
            audit.record(u.getNama(), "AJUKAN_DEPOSIT", "Isi saldo #" + t.getId() + " Rp " + jumlah.toPlainString() + " ONLINE");
            return new Baru(t.getId(), t.getOrderId(), u.getNama());
        });
        String url;
        try {
            url = midtrans.buatHalaman(b.orderId(), jumlah.longValueExact(), b.nama());
        } catch (IOException | RuntimeException e) {
            log.error("Pembayaran {} gagal dibuat: {}", b.orderId(), e.toString());
            tx.executeWithoutResult(s -> repo.findByIdForUpdate(b.id()).ifPresent(t -> t.setStatusPencairan("DIBATALKAN")));
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Layanan pembayaran sedang bermasalah. Coba lagi, atau pilih transfer.");
        }
        return tx.execute(s -> {
            DompetTransaksi t = repo.findByIdForUpdate(b.id()).orElseThrow();
            t.setUrlBayar(url);
            return dompet.petakanUntukStaf(t);
        });
    }

    /** Dipanggil aplikasi saat warga kembali dari halaman pembayaran. */
    public Map<String, Object> periksa(Long id, Long userId) {
        String order = tx.execute(s -> milik(id, userId).getOrderId());
        try {
            segarkan(order);
        } catch (IOException e) {
            log.warn("Status {} belum bisa diperiksa: {}", order, e.toString());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Status pembayaran belum bisa diperiksa. Coba lagi sebentar.");
        }
        return tx.execute(s -> dompet.petakanUntukStaf(milik(id, userId)));
    }

    private DompetTransaksi milik(Long id, Long userId) {
        return repo.findById(id).filter(t -> "ONLINE".equals(t.getMetode()) && t.getDompet().getUser().getId().equals(userId))
                .orElseThrow(() -> new IllegalArgumentException("Pembayaran tidak ditemukan"));
    }

    public void terimaNotifikasi(Map<String, Object> n) {
        String order = teks(n, "order_id");
        if (!midtrans.tandaTanganSah(order, teks(n, "status_code"), teks(n, "gross_amount"), teks(n, "signature_key"))) {
            log.warn("Notifikasi pembayaran ditolak: tanda tangan tidak cocok");
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Tanda tangan tidak cocok");
        }
        // Tombol uji di dashboard Midtrans memakai pesanan contoh yang tidak ada di sini.
        if (!order.startsWith(AWALAN) || repo.idDariOrder(order).isEmpty()) return;
        try {
            segarkan(order);
        } catch (IOException e) {
            log.error("Status {} gagal diperiksa setelah notifikasi: {}", order, e.toString());
            // 503 membuat Midtrans mengirim ulang; pemeriksaan berkala tetap menjadi cadangan.
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Coba kirim lagi");
        }
    }

    /** Cadangan bila notifikasi Midtrans tidak pernah sampai. */
    @Scheduled(fixedDelayString = "${resik.midtrans.jeda-periksa:PT10M}", initialDelayString = "PT1M")
    public void periksaBerkala() {
        if (!midtrans.aktif()) return;
        LocalDateTime kini = LocalDateTime.now();
        for (String order : repo.onlineBelumPasti(kini.minusMinutes(2), kini.minusDays(1))) {
            try {
                segarkan(order);
            } catch (IOException | RuntimeException e) {
                log.warn("Pemeriksaan berkala {} gagal: {}", order, e.toString());
            }
        }
    }

    private void segarkan(String order) throws IOException {
        Midtrans.Status st = midtrans.status(order);
        tx.executeWithoutResult(s -> terapkan(order, st));
    }

    private void terapkan(String order, Midtrans.Status st) {
        DompetTransaksi t = repo.idDariOrder(order).flatMap(repo::findByIdForUpdate).orElseThrow();
        boolean diterima = "DITERIMA".equals(t.getStatusPencairan());
        if (st.lunas()) {
            // Pembayaran yang terlambat tetap dihitung: uangnya sudah masuk walau tagihannya sempat ditutup.
            if (diterima) return;
            if (!"IDR".equals(st.matauang()) || st.jumlah() == null || new BigDecimal(st.jumlah()).compareTo(t.getJumlah()) != 0) {
                log.error("Jumlah {} tidak cocok dengan catatan Midtrans", order);
                sekali(t, " (jumlah tidak cocok)", "Pembayaran " + order + " jumlahnya berbeda dengan tagihan. Periksa di dashboard Midtrans.");
                return;
            }
            t.setDeskripsi("Isi saldo, online" + (st.cara() == null ? "" : " (" + st.cara().replace('_', ' ') + ")"));
            User u = dompet.terima(t);
            audit.record("Midtrans", "TERIMA_DEPOSIT", "Isi saldo #" + t.getId() + " Rp " + t.getJumlah().toPlainString() + " milik " + u.getNama() + ", " + order);
            if (!u.isAktif()) dompet.beriTahuAdmin("Pembayaran untuk akun nonaktif", DompetService.rupiah(t.getJumlah()) + " masuk ke akun #" + u.getId() + " yang sudah nonaktif.");
            return;
        }
        if (st.status() != null && UANG_KEMBALI.contains(st.status()) && diterima) {
            sekali(t, CATATAN_KEMBALI, "Isi saldo #" + t.getId() + " " + DompetService.rupiah(t.getJumlah()) + " ditarik kembali di Midtrans, tetapi saldo warga belum dikurangi. Periksa dashboard Midtrans.");
            return;
        }
        if (!"MENUNGGU".equals(t.getStatusPencairan())) return;
        // "deny" dan "failure" dibiarkan: warga masih bisa memilih cara bayar lain di halaman yang sama.
        boolean lewat = t.getKedaluwarsaAt() != null && t.getKedaluwarsaAt().plusMinutes(10).isBefore(LocalDateTime.now());
        if ("cancel".equals(st.status())) t.setStatusPencairan("DIBATALKAN");
        else if ("expire".equals(st.status()) || (lewat && !"pending".equals(st.status()))) t.setStatusPencairan("KEDALUWARSA");
    }

    private void sekali(DompetTransaksi t, String catatan, String pesan) {
        String lama = t.getDeskripsi() == null ? "" : t.getDeskripsi();
        if (lama.contains(catatan)) return;
        t.setDeskripsi(lama + catatan);
        dompet.beriTahuAdmin("Periksa pembayaran online", pesan);
        audit.record("Midtrans", "PERIKSA_PEMBAYARAN", pesan);
    }

    private static String teks(Map<String, Object> n, String k) {
        return n.get(k) == null ? null : n.get(k).toString();
    }
}
