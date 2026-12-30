package com.resik.api.service;

import com.resik.api.entity.DompetDigital;
import com.resik.api.entity.DompetTransaksi;
import com.resik.api.entity.Notifikasi;
import com.resik.api.entity.Pengaturan;
import com.resik.api.entity.Transaksi;
import com.resik.api.entity.User;
import com.resik.api.repository.DompetDigitalRepository;
import com.resik.api.repository.DompetTransaksiRepository;
import com.resik.api.repository.NotifikasiRepository;
import com.resik.api.repository.PengaturanRepository;
import com.resik.api.repository.TransaksiRepository;
import com.resik.api.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.*;

@Service
public class DompetService {

    private static final BigDecimal NOMINAL_MAKS = new BigDecimal("100000000");
    private static final BigDecimal DEPOSIT_MIN = new BigDecimal("10000");
    private static final BigDecimal DEPOSIT_MAKS = new BigDecimal("10000000");
    private static final int DEPOSIT_MENUNGGU_MAKS = 3;
    static final String AKUN_DIHAPUS = "@akun.invalid";
    private static final String KUNCI_REKENING = "rekening_isi_saldo";

    private final UserRepository userRepo;
    private final DompetDigitalRepository dompetRepo;
    private final DompetTransaksiRepository dompetTrxRepo;
    private final TransaksiRepository transaksiRepo;
    private final NotifikasiRepository notifRepo;
    private final PengaturanRepository pengaturanRepo;
    private final AuditLogService auditLogService;

    public DompetService(UserRepository userRepo,
                         DompetDigitalRepository dompetRepo,
                         DompetTransaksiRepository dompetTrxRepo,
                         TransaksiRepository transaksiRepo,
                         NotifikasiRepository notifRepo,
                         PengaturanRepository pengaturanRepo,
                         AuditLogService auditLogService) {
        this.userRepo = userRepo;
        this.dompetRepo = dompetRepo;
        this.dompetTrxRepo = dompetTrxRepo;
        this.transaksiRepo = transaksiRepo;
        this.notifRepo = notifRepo;
        this.pengaturanRepo = pengaturanRepo;
        this.auditLogService = auditLogService;
    }

    public Map<String, Object> getSaldo(Long userId) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User tidak ditemukan"));
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("saldo", safeAmount(user.getSaldoDompet()));
        res.put("poinReward", user.getPoinReward() != null ? user.getPoinReward() : 0);
        return res;
    }

    public List<Map<String, Object>> getAllSaldo() {
        List<User> users = userRepo.findAll();
        List<Map<String, Object>> result = new ArrayList<>();
        for (User u : users) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("userId", u.getId());
            m.put("nama", u.getNama());
            m.put("role", u.getRole());
            m.put("saldo", safeAmount(u.getSaldoDompet()));
            m.put("poin", u.getPoinReward() != null ? u.getPoinReward() : 0);
            result.add(m);
        }
        return result;
    }

    public List<Map<String, Object>> getRiwayat(Long userId) {
        List<DompetTransaksi> ledger = dompetTrxRepo.findByUserIdOrderByCreatedAtDesc(userId);
        if (!ledger.isEmpty()) {
            List<Map<String, Object>> out = new ArrayList<>();
            for (DompetTransaksi dt : ledger) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", dt.getId());
                m.put("jenis", dt.getJenis());
                m.put("jumlah", dt.getJumlah());
                m.put("totalHarga", dt.getJumlah());
                m.put("keterangan", dt.getDeskripsi());
                m.put("statusPencairan", dt.getStatusPencairan());
                lengkapiDeposit(m, dt);
                m.put("createdAt", dt.getCreatedAt() != null ? dt.getCreatedAt().toString() : "");
                out.add(m);
            }
            return out;
        }
        List<Transaksi> legacy = transaksiRepo.findByPenjemputanUserId(userId);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Transaksi t : legacy) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.getId());
            m.put("jenis", t.isDitagih() ? "DEBIT" : "KREDIT");
            m.put("jumlah", t.getTotalHarga());
            m.put("totalHarga", t.getTotalHarga());
            m.put("keterangan", "Setoran Sampah #" + (t.getPenjemputan() != null ? t.getPenjemputan().getId() : t.getId()));
            m.put("createdAt", t.getTanggal() != null ? t.getTanggal().toString() : "");
            out.add(m);
        }
        return out;
    }

    @Transactional
    public Map<String, Object> topup(Long userId, BigDecimal jumlah, String deskripsi) {
        validatePositiveAmount(jumlah);
        User user = userRepo.findByIdForUpdate(userId)
                .orElseThrow(() -> new IllegalArgumentException("User tidak ditemukan"));

        BigDecimal saldoBaru = safeAmount(user.getSaldoDompet()).add(jumlah);
        user.setSaldoDompet(saldoBaru);
        userRepo.save(user);

        DompetDigital dompet = getOrCreateDompetForUpdate(user);
        dompet.setSaldo(saldoBaru);
        dompetRepo.save(dompet);

        DompetTransaksi entry = new DompetTransaksi();
        entry.setDompet(dompet);
        entry.setJenis("KREDIT");
        entry.setJumlah(jumlah);
        entry.setDeskripsi(deskripsi != null && !deskripsi.isBlank() ? deskripsi : "Top-up saldo oleh Admin");
        dompetTrxRepo.save(entry);

        auditLogService.record("Admin", "TOPUP", "Top-up Rp " + jumlah + " ke user #" + userId + " (" + user.getNama() + ")");

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("status", "BERHASIL");
        res.put("saldoBaru", saldoBaru);
        return res;
    }

    @Transactional
    public Map<String, Object> tarik(Long userId, BigDecimal jumlah, String rekening) {
        validatePositiveAmount(jumlah);
        String tujuan = rekening == null ? "" : rekening.trim();
        if (tujuan.isEmpty()) {
            throw new IllegalArgumentException("Rekening atau e-wallet tujuan wajib diisi");
        }
        if (tujuan.length() > 255) {
            throw new IllegalArgumentException("Rekening tujuan maksimal 255 karakter");
        }
        User user = userRepo.findByIdForUpdate(userId)
                .orElseThrow(() -> new IllegalArgumentException("User tidak ditemukan"));

        BigDecimal current = safeAmount(user.getSaldoDompet());
        if (current.compareTo(jumlah) < 0) {
            throw new IllegalStateException("Saldo tidak mencukupi");
        }

        BigDecimal saldoBaru = current.subtract(jumlah);
        user.setSaldoDompet(saldoBaru);
        userRepo.save(user);

        DompetDigital dompet = getOrCreateDompetForUpdate(user);
        dompet.setSaldo(saldoBaru);
        dompetRepo.save(dompet);

        DompetTransaksi entry = new DompetTransaksi();
        entry.setDompet(dompet);
        entry.setJenis("DEBIT");
        entry.setJumlah(jumlah);
        entry.setStatusPencairan("MENUNGGU");
        entry.setRekening(tujuan);
        entry.setDeskripsi("Penarikan saldo ke " + tujuan);
        dompetTrxRepo.save(entry);

        auditLogService.record(user.getNama(), "TARIK_SALDO", "Tarik Rp " + jumlah + " oleh user #" + userId);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("status", "BERHASIL");
        res.put("saldoBaru", saldoBaru);
        return res;
    }

    /** Mutasi seluruh dompet untuk staf. */
    public List<Map<String, Object>> getMutasi() {
        return dompetTrxRepo.findMutasiTerbaru().stream().map(this::petakanUntukStaf).toList();
    }

    public List<Map<String, Object>> getPencairan() {
        return dompetTrxRepo.findPermintaan("DEBIT").stream().map(this::petakanUntukStaf).toList();
    }

    Map<String, Object> petakanUntukStaf(DompetTransaksi dt) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", dt.getId());
        m.put("userId", dt.getDompet().getUser().getId());
        m.put("nama", dt.getDompet().getUser().getNama());
        m.put("jenis", dt.getJenis());
        m.put("jumlah", dt.getJumlah());
        m.put("keterangan", dt.getDeskripsi());
        m.put("rekening", dt.getRekening());
        m.put("statusPencairan", dt.getStatusPencairan());
        lengkapiDeposit(m, dt);
        m.put("createdAt", dt.getCreatedAt() != null ? dt.getCreatedAt().toString() : "");
        return m;
    }

    private static void lengkapiDeposit(Map<String, Object> m, DompetTransaksi dt) {
        if (!"DEPOSIT".equals(dt.getJenis())) return;
        m.put("metode", dt.getMetode());
        m.put("kodeUnik", dt.getKodeUnik());
        m.put("buktiId", dt.getBuktiId());
        m.put("rekening", dt.getRekening());
        m.put("penerima", dt.getPenerima() == null ? null : dt.getPenerima().getNama());
        // Tautan bayar hanya berguna selama tagihannya masih terbuka.
        if ("MENUNGGU".equals(dt.getStatusPencairan())) m.put("urlBayar", dt.getUrlBayar());
    }

    /** Menandai penarikan sudah ditransfer, atau menolaknya dan mengembalikan saldo warga. */
    @Transactional
    public Map<String, Object> prosesPencairan(Long id, boolean dibayar) {
        DompetTransaksi trx = dompetTrxRepo.findByIdForUpdate(id)
                .orElseThrow(() -> new IllegalArgumentException("Pencairan tidak ditemukan"));
        if (!"DEBIT".equals(trx.getJenis())) throw new IllegalArgumentException("Pencairan tidak ditemukan");
        if (!"MENUNGGU".equals(trx.getStatusPencairan())) {
            throw new IllegalStateException("Pencairan #" + id + " sudah diproses sebelumnya");
        }
        if (!dibayar && trx.getDompet().getUser().getEmail() != null && trx.getDompet().getUser().getEmail().endsWith(AKUN_DIHAPUS)) {
            throw new IllegalStateException("Pemilik akun ini sudah menghapus akunnya, jadi sisa saldonya harus dibayarkan");
        }
        trx.setStatusPencairan(dibayar ? "DIBAYAR" : "DITOLAK");
        dompetTrxRepo.save(trx);
        if (!dibayar) {
            User user = userRepo.findByIdForUpdate(trx.getDompet().getUser().getId())
                    .orElseThrow(() -> new IllegalArgumentException("User tidak ditemukan"));
            user.setSaldoDompet(safeAmount(user.getSaldoDompet()).add(trx.getJumlah()));
            userRepo.save(user);
            recordKredit(user, trx.getJumlah(), null, "Pengembalian dana: pencairan #" + id + " ditolak");
        }
        auditLogService.record("Admin", dibayar ? "BAYAR_PENCAIRAN" : "TOLAK_PENCAIRAN",
                "Pencairan #" + id + " Rp " + trx.getJumlah().toPlainString() + " ke " + trx.getRekening());
        return petakanUntukStaf(trx);
    }

    // ---- Isi saldo oleh warga ----

    /** @param metode TRANSFER ke rekening unit, atau TUNAI lewat petugas. Saldo baru bertambah setelah admin menerima uangnya. */
    @Transactional
    public Map<String, Object> ajukanDeposit(Long userId, BigDecimal jumlah, String metode) {
        if (!"TRANSFER".equals(metode) && !"TUNAI".equals(metode)) throw new IllegalArgumentException("Pilih transfer atau tunai");
        String rekening = "TRANSFER".equals(metode) ? getRekening() : null;
        if ("TRANSFER".equals(metode) && rekening == null) throw new IllegalStateException("Rekening unit belum tersedia. Pilih tunai dulu.");
        DompetTransaksi entry = depositBaru(userId, jumlah, metode);
        if (rekening != null) {
            entry.setRekening(rekening);
            int kode = kodeUnik(jumlah);
            entry.setKodeUnik(kode);
            // Kode unik ikut masuk saldo, jadi warga menerima persis yang ia kirim.
            entry.setJumlah(jumlah.add(BigDecimal.valueOf(kode)));
        }
        entry = dompetTrxRepo.saveAndFlush(entry);
        String nama = entry.getDompet().getUser().getNama();
        beriTahuAdmin("Isi saldo menunggu", nama + " mengisi " + rupiah(entry.getJumlah()) + (rekening == null ? " secara tunai." : " lewat transfer."));
        auditLogService.record(nama, "AJUKAN_DEPOSIT", "Isi saldo #" + entry.getId() + " Rp " + entry.getJumlah().toPlainString() + " " + metode);
        return petakanUntukStaf(entry);
    }

    /** Baris isi saldo yang belum disimpan; baris warga dikunci sehingga batas tiga permintaan tidak bisa dilewati bersamaan. */
    DompetTransaksi depositBaru(Long userId, BigDecimal jumlah, String metode) {
        validatePositiveAmount(jumlah);
        if (jumlah.compareTo(DEPOSIT_MIN) < 0 || jumlah.compareTo(DEPOSIT_MAKS) > 0 || jumlah.stripTrailingZeros().scale() > 0) {
            throw new IllegalArgumentException("Isi saldo mulai Rp 10.000 sampai Rp 10.000.000, tanpa sen");
        }
        User user = userRepo.findByIdForUpdate(userId).orElseThrow(() -> new IllegalArgumentException("User tidak ditemukan"));
        if (dompetTrxRepo.countDepositMenunggu(userId) >= DEPOSIT_MENUNGGU_MAKS) {
            throw new IllegalStateException("Masih ada " + DEPOSIT_MENUNGGU_MAKS + " isi saldo yang menunggu. Selesaikan atau batalkan dulu.");
        }
        DompetTransaksi entry = new DompetTransaksi();
        entry.setDompet(getOrCreateDompetForUpdate(user));
        entry.setJenis("DEPOSIT");
        entry.setJumlah(jumlah);
        entry.setMetode(metode);
        entry.setStatusPencairan("MENUNGGU");
        entry.setDeskripsi("Isi saldo, " + metode.toLowerCase(Locale.ROOT));
        return entry;
    }

    /** Membuat jumlah transfer berbeda untuk tiap warga supaya admin tahu uang itu milik siapa. */
    private int kodeUnik(BigDecimal jumlah) {
        java.time.LocalDateTime sejak = java.time.LocalDateTime.now().minusDays(2);
        for (int i = 0; i < 60; i++) {
            int kode = java.util.concurrent.ThreadLocalRandom.current().nextInt(1, 1000);
            if (!dompetTrxRepo.jumlahTransferTerpakai(jumlah.add(BigDecimal.valueOf(kode)), sejak)) return kode;
        }
        throw new IllegalStateException("Terlalu banyak transfer dengan jumlah ini. Coba nominal lain.");
    }

    @Transactional
    public Map<String, Object> pasangBukti(Long id, Long userId, UUID buktiId) {
        DompetTransaksi trx = depositMenunggu(id);
        if (!trx.getDompet().getUser().getId().equals(userId)) throw new IllegalArgumentException("Isi saldo tidak ditemukan");
        if (!"TRANSFER".equals(trx.getMetode())) throw new IllegalArgumentException("Bukti hanya untuk isi saldo lewat transfer");
        boolean pertama = trx.getBuktiId() == null;
        trx.setBuktiId(buktiId);
        if (pertama) beriTahuAdmin("Bukti transfer masuk", trx.getDompet().getUser().getNama() + " mengirim bukti transfer " + rupiah(trx.getJumlah()) + ".");
        return petakanUntukStaf(dompetTrxRepo.save(trx));
    }

    /** Uang sudah pasti diterima: tandai lunas lalu tambahkan ke saldo. Pemanggil harus sudah mengunci barisnya. */
    User terima(DompetTransaksi trx) {
        trx.setStatusPencairan("DITERIMA");
        dompetTrxRepo.save(trx);
        User user = userRepo.findByIdForUpdate(trx.getDompet().getUser().getId())
                .orElseThrow(() -> new IllegalArgumentException("User tidak ditemukan"));
        user.setSaldoDompet(safeAmount(user.getSaldoDompet()).add(trx.getJumlah()));
        userRepo.save(user);
        DompetDigital dompet = getOrCreateDompetForUpdate(user);
        dompet.setSaldo(user.getSaldoDompet());
        dompetRepo.save(dompet);
        kirimNotif(user, "Saldo bertambah", rupiah(trx.getJumlah()) + " sudah masuk ke saldo Anda.");
        return user;
    }

    DompetDigital dompetMilik(Long userId) {
        return getOrCreateDompetForUpdate(userRepo.findByIdForUpdate(userId).orElseThrow(() -> new IllegalArgumentException("User tidak ditemukan")));
    }

    void beriTahuAdmin(String judul, String pesan) {
        for (User a : userRepo.findAdminAktif()) kirimNotif(a, judul, pesan);
    }

    public List<Map<String, Object>> getDeposit() {
        return dompetTrxRepo.findPermintaan("DEPOSIT").stream().map(this::petakanUntukStaf).toList();
    }

    @Transactional
    public Map<String, Object> batalkanDeposit(Long id, Long userId) {
        DompetTransaksi trx = depositMenunggu(id);
        if (!trx.getDompet().getUser().getId().equals(userId)) throw new IllegalArgumentException("Isi saldo tidak ditemukan");
        trx.setStatusPencairan("DIBATALKAN");
        return petakanUntukStaf(dompetTrxRepo.save(trx));
    }

    /** Admin mencocokkan uang yang masuk, lalu menerima atau menolak. */
    @Transactional
    public Map<String, Object> prosesDeposit(Long id, boolean diterima) {
        DompetTransaksi trx = depositMenunggu(id);
        if ("ONLINE".equals(trx.getMetode())) throw new IllegalStateException("Pembayaran online diperiksa otomatis, tidak perlu diproses admin");
        User user = trx.getDompet().getUser();
        if (diterima) terima(trx);
        else {
            trx.setStatusPencairan("DITOLAK");
            dompetTrxRepo.save(trx);
        }
        if (!diterima) kirimNotif(user, "Isi saldo ditolak", "Admin belum menemukan uang " + rupiah(trx.getJumlah()) + " Anda. Kirim pesan ke admin bila sudah membayar.");
        auditLogService.record("Admin", diterima ? "TERIMA_DEPOSIT" : "TOLAK_DEPOSIT", "Isi saldo #" + id + " Rp " + trx.getJumlah().toPlainString() + " milik " + user.getNama());
        return petakanUntukStaf(trx);
    }

    private DompetTransaksi depositMenunggu(Long id) {
        DompetTransaksi trx = dompetTrxRepo.findByIdForUpdate(id).filter(t -> "DEPOSIT".equals(t.getJenis()))
                .orElseThrow(() -> new IllegalArgumentException("Isi saldo tidak ditemukan"));
        if (!"MENUNGGU".equals(trx.getStatusPencairan())) throw new IllegalStateException("Isi saldo #" + id + " sudah diproses sebelumnya");
        return trx;
    }

    /** Rekening tujuan transfer warga, atau null bila admin belum mengisinya. */
    public String getRekening() {
        return pengaturanRepo.findById(KUNCI_REKENING).map(Pengaturan::getNilai).orElse(null);
    }

    @Transactional
    public void setRekening(String rekening) {
        String isi = rekening == null ? "" : rekening.trim();
        if (isi.length() > 255) throw new IllegalArgumentException("Rekening maksimal 255 karakter");
        if (isi.isEmpty()) pengaturanRepo.findById(KUNCI_REKENING).ifPresent(pengaturanRepo::delete);
        else pengaturanRepo.save(new Pengaturan(KUNCI_REKENING, isi));
        auditLogService.record("Admin", "UBAH_REKENING", isi.isEmpty() ? "Rekening isi saldo dikosongkan" : "Rekening isi saldo menjadi " + isi);
    }

    private void kirimNotif(User u, String judul, String pesan) {
        Notifikasi n = new Notifikasi();
        n.setUser(u);
        n.setJudul(judul);
        n.setPesan(pesan);
        notifRepo.save(n);
    }

    static String rupiah(BigDecimal n) {
        return "Rp " + String.format(Locale.forLanguageTag("id-ID"), "%,.0f", n);
    }

    // ---- Buku besar; saldo pengguna sudah diubah pemanggil ----

    /** Uang masuk, misalnya pengembalian biaya setoran yang dibatalkan. */
    @Transactional
    public void recordKredit(User user, BigDecimal amount, Transaksi transaksi, String deskripsi) { catat("KREDIT", user, amount, transaksi, deskripsi); }

    /** Biaya setoran yang dipotong dari saldo. */
    @Transactional
    public void recordBiaya(User user, BigDecimal amount, Transaksi transaksi, String deskripsi) { catat("DEBIT", user, amount, transaksi, deskripsi); }

    /** Penarikan kembali uang dari setoran lama yang dulu dibayarkan ke warga. */
    @Transactional
    public void recordReversal(User user, BigDecimal amount, Transaksi transaksi, String deskripsi) { catat("REVERSAL", user, amount, transaksi, deskripsi); }

    private void catat(String jenis, User user, BigDecimal amount, Transaksi transaksi, String deskripsi) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) return;
        DompetDigital dompet = getOrCreateDompetForUpdate(user);
        dompet.setSaldo(safeAmount(user.getSaldoDompet()));
        dompetRepo.save(dompet);

        DompetTransaksi entry = new DompetTransaksi();
        entry.setDompet(dompet);
        entry.setJenis(jenis);
        entry.setJumlah(amount);
        entry.setTransaksi(transaksi);
        entry.setDeskripsi(deskripsi);
        dompetTrxRepo.save(entry);
    }

    private DompetDigital getOrCreateDompetForUpdate(User user) {
        return dompetRepo.findByUserIdForUpdate(user.getId()).orElseGet(() -> {
            DompetDigital created = new DompetDigital();
            created.setUser(user);
            created.setSaldo(safeAmount(user.getSaldoDompet()));
            return dompetRepo.save(created);
        });
    }

    private void validatePositiveAmount(BigDecimal jumlah) {
        if (jumlah == null || jumlah.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Jumlah transaksi harus lebih besar dari 0");
        }
        if (jumlah.stripTrailingZeros().scale() > 2 || jumlah.compareTo(NOMINAL_MAKS) > 0) {
            throw new IllegalArgumentException("Jumlah transaksi tidak valid (maksimal Rp 100.000.000)");
        }
    }

    private BigDecimal safeAmount(BigDecimal val) {
        return val != null ? val : BigDecimal.ZERO;
    }
}
