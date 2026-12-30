package com.resik.api.service;

import com.resik.api.dto.AuthDtos.HapusAkunRequest;
import com.resik.api.entity.User;
import com.resik.api.repository.UserRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

/** Menghapus data pribadi warga. Catatan uang dan berat tetap ada tanpa identitas supaya pembukuan tidak berubah. */
@Service
public class HapusAkunService {

    private final UserRepository userRepo;
    private final PasswordEncoder encoder;
    private final AkunGoogle google;
    private final DompetService dompet;
    private final AuditLogService audit;
    private final JdbcTemplate db;

    public HapusAkunService(UserRepository userRepo, PasswordEncoder encoder, AkunGoogle google, DompetService dompet,
                            AuditLogService audit, JdbcTemplate db) {
        this.userRepo = userRepo;
        this.encoder = encoder;
        this.google = google;
        this.dompet = dompet;
        this.audit = audit;
        this.db = db;
    }

    @Transactional
    public void hapus(Long id, HapusAkunRequest req) {
        User user = userRepo.findByIdForUpdate(id).orElseThrow(() -> new IllegalArgumentException("User tidak ditemukan"));
        if (!"MASYARAKAT".equals(user.getRole())) throw new IllegalStateException("Akun petugas dan admin dinonaktifkan oleh admin");
        boolean terbukti = user.isTanpaPassword()
                ? req.idToken() != null && google.periksa(req.idToken()).sub().equals(user.getGoogleSub())
                : req.password() != null && encoder.matches(req.password(), user.getPassword());
        if (!terbukti) throw new IllegalArgumentException(user.isTanpaPassword() ? "Pastikan dengan akun Google yang sama" : "Password tidak sesuai");
        if (hitung("SELECT COUNT(*) FROM penjemputan WHERE user_id = ? AND status IN ('MENUNGGU', 'DIJADWALKAN', 'DIPROSES')", id) > 0) {
            throw new IllegalStateException("Masih ada penjemputan yang berjalan. Selesaikan atau batalkan dulu.");
        }
        if (hitung("SELECT COUNT(*) FROM dompet_transaksi t JOIN dompet_digital d ON d.id = t.dompet_id WHERE d.user_id = ? AND t.jenis = 'DEPOSIT' AND (t.status_pencairan = 'MENUNGGU' OR (t.metode = 'ONLINE' AND t.status_pencairan = 'DIBATALKAN' AND t.url_bayar IS NOT NULL AND t.kedaluwarsa_at > ?))", id, java.time.LocalDateTime.now()) > 0) {
            throw new IllegalStateException("Masih ada isi saldo yang menunggu. Batalkan dulu; pembayaran online baru benar-benar tertutup 24 jam setelah dibuat.");
        }
        BigDecimal saldo = user.getSaldoDompet() == null ? BigDecimal.ZERO : user.getSaldoDompet();
        if (saldo.signum() < 0) throw new IllegalStateException("Saldo Anda masih kurang. Lunasi dulu, atau hubungi admin.");
        if (saldo.signum() > 0) {
            if (req.rekening() == null || req.rekening().isBlank()) throw new IllegalArgumentException("Tulis rekening tujuan untuk pengembalian sisa saldo");
            dompet.tarik(id, saldo, req.rekening());
        }

        user.setNama("Akun dihapus " + id);
        user.setEmail("dihapus-" + id + DompetService.AKUN_DIHAPUS);
        user.setPassword(encoder.encode(UUID.randomUUID().toString()));
        user.setAlamat(null);
        user.setNoTelp(null);
        user.setTelpLogin(null);
        user.setUsername(null);
        user.setGoogleSub(null);
        user.setTanpaPassword(false);
        user.setLatitude(null);
        user.setLongitude(null);
        user.setFotoId(null);
        user.setResetDimintaAt(null);
        user.setPoinReward(0);
        user.setAktif(false);
        user.setVersiToken(user.getVersiToken() + 1);
        userRepo.saveAndFlush(user);

        db.update("DELETE FROM notifikasi WHERE user_id = ?", id);
        db.update("DELETE FROM chat WHERE user_id = ?", id);
        db.update("DELETE FROM jadwal_rutin WHERE user_id = ?", id);
        db.update("DELETE FROM kuis_hasil WHERE user_id = ?", id);
        db.update("UPDATE penjemputan SET alamat = 'Dihapus', catatan = NULL, latitude = NULL, longitude = NULL, foto_id = NULL, ulasan = NULL, tanggapan = NULL WHERE user_id = ?", id);
        db.update("UPDATE dompet_transaksi SET bukti_id = NULL, url_bayar = NULL WHERE dompet_id IN (SELECT id FROM dompet_digital WHERE user_id = ?)", id);
        db.update("DELETE FROM berkas WHERE pemilik_id = ?", id);
        audit.record("Akun " + id, "HAPUS_AKUN", "Warga menghapus akun #" + id);
    }

    private int hitung(String sql, Object... isi) {
        Integer n = db.queryForObject(sql, Integer.class, isi);
        return n == null ? 0 : n;
    }
}
