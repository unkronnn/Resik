package com.resik.api.service;

import com.resik.api.entity.DompetTransaksi;
import com.resik.api.entity.Penjemputan;
import com.resik.api.entity.Penjemputan.PenjemputanStatus;
import com.resik.api.entity.User;
import com.resik.api.repository.DompetTransaksiRepository;
import com.resik.api.repository.PenjemputanRepository;
import com.resik.api.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/** Uang tunai dari warga yang dipegang petugas: masuk saldo warga saat itu juga, dan tercatat sampai disetor ke admin. */
@Service
public class KasPetugasService {

    private static final BigDecimal MIN = new BigDecimal("1000");
    private static final BigDecimal MAKS = new BigDecimal("2000000");
    private static final BigDecimal PEGANG_MAKS = new BigDecimal("5000000");

    private final UserRepository userRepo;
    private final PenjemputanRepository jemputRepo;
    private final DompetTransaksiRepository trxRepo;
    private final DompetService dompet;
    private final AuditLogService audit;

    public KasPetugasService(UserRepository userRepo, PenjemputanRepository jemputRepo, DompetTransaksiRepository trxRepo,
                             DompetService dompet, AuditLogService audit) {
        this.userRepo = userRepo;
        this.jemputRepo = jemputRepo;
        this.trxRepo = trxRepo;
        this.dompet = dompet;
        this.audit = audit;
    }

    /** @param kunci UUID dari aplikasi; permintaan yang terkirim dua kali tidak menambah saldo dua kali. */
    @Transactional
    public Map<String, Object> terimaTunai(Long petugasId, Long penjemputanId, BigDecimal jumlah, String kunci) {
        if (jumlah == null || jumlah.compareTo(MIN) < 0 || jumlah.compareTo(MAKS) > 0 || jumlah.stripTrailingZeros().scale() > 0) {
            throw new IllegalArgumentException("Uang tunai mulai Rp 1.000 sampai Rp 2.000.000, tanpa sen");
        }
        if (penjemputanId == null) throw new IllegalArgumentException("Pilih penjemputannya");
        String order;
        try {
            order = "TUNAI-" + UUID.fromString(String.valueOf(kunci));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Kunci permintaan tidak valid");
        }
        // Mengunci baris petugas membuat permintaan kembar diproses bergantian.
        User petugas = userRepo.findByIdForUpdate(petugasId).orElseThrow(() -> new IllegalArgumentException("User tidak ditemukan"));
        Optional<DompetTransaksi> lama = trxRepo.findByOrderId(order);
        if (lama.isPresent()) {
            if (lama.get().getPenerima() == null || !lama.get().getPenerima().getId().equals(petugasId)) throw new IllegalArgumentException("Kunci permintaan tidak valid");
            return dompet.petakanUntukStaf(lama.get());
        }
        Penjemputan p = jemputRepo.findById(penjemputanId)
                .filter(x -> x.getPetugas() != null && x.getPetugas().getId().equals(petugasId))
                .orElseThrow(() -> new IllegalArgumentException("Penjemputan ini bukan tugas Anda"));
        boolean baruSelesai = p.getStatus() == PenjemputanStatus.SELESAI && !p.getTanggalJemput().isBefore(LocalDate.now().minusDays(7));
        if (p.getStatus() != PenjemputanStatus.DIPROSES && !baruSelesai) {
            throw new IllegalStateException("Uang tunai hanya bisa dicatat saat penjemputan berjalan atau baru selesai");
        }
        BigDecimal dipegang = total(trxRepo.kasBelumDisetorOleh(petugasId));
        if (dipegang.add(jumlah).compareTo(PEGANG_MAKS) > 0) {
            throw new IllegalStateException("Uang yang Anda pegang sudah " + DompetService.rupiah(dipegang) + ". Setor ke admin dulu.");
        }

        Long wargaId = p.getUser().getId();
        // Warga mungkin sudah mengajukan isi saldo tunai dengan jumlah ini: pakai baris itu, jangan membuat yang kedua.
        DompetTransaksi trx = trxRepo.tunaiMenunggu(wargaId, jumlah).stream().map(trxRepo::findByIdForUpdate).flatMap(Optional::stream)
                .filter(t -> "MENUNGGU".equals(t.getStatusPencairan())).findFirst().orElse(null);
        if (trx == null) {
            trx = new DompetTransaksi();
            trx.setDompet(dompet.dompetMilik(wargaId));
            trx.setJenis("DEPOSIT");
            trx.setMetode("TUNAI");
            trx.setJumlah(jumlah);
        }
        trx.setDeskripsi("Isi saldo, tunai lewat " + petugas.getNama());
        trx.setOrderId(order);
        trx.setPenerima(petugas);
        dompet.terima(trx);
        audit.record(petugas.getNama(), "TERIMA_TUNAI", "Isi saldo #" + trx.getId() + " Rp " + jumlah.toPlainString() + " dari " + p.getUser().getNama() + ", penjemputan #" + penjemputanId);
        return dompet.petakanUntukStaf(trx);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> milik(Long petugasId) {
        List<DompetTransaksi> isi = trxRepo.kasBelumDisetorOleh(petugasId);
        return Map.of("total", total(isi), "isi", isi.stream().map(dompet::petakanUntukStaf).toList());
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> semua() {
        Map<Long, List<DompetTransaksi>> per = new LinkedHashMap<>();
        for (DompetTransaksi t : trxRepo.kasBelumDisetor()) per.computeIfAbsent(t.getPenerima().getId(), k -> new ArrayList<>()).add(t);
        List<Map<String, Object>> hasil = new ArrayList<>();
        per.forEach((id, isi) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("petugasId", id);
            m.put("nama", isi.get(0).getPenerima().getNama());
            m.put("total", total(isi));
            m.put("transaksi", isi.size());
            m.put("sejak", isi.get(isi.size() - 1).getCreatedAt().toString());
            hasil.add(m);
        });
        return hasil;
    }

    /** @param jumlah total yang dilihat admin; ditolak bila petugas baru saja menerima uang lagi. */
    @Transactional
    public Map<String, Object> setor(Long petugasId, BigDecimal jumlah) {
        User petugas = userRepo.findByIdForUpdate(petugasId).orElseThrow(() -> new IllegalArgumentException("Petugas tidak ditemukan"));
        List<DompetTransaksi> isi = trxRepo.kasBelumDisetorOleh(petugasId);
        BigDecimal total = total(isi);
        if (isi.isEmpty()) throw new IllegalStateException("Tidak ada uang yang perlu disetor");
        if (jumlah == null || total.compareTo(jumlah) != 0) {
            throw new IllegalStateException("Jumlahnya sudah berubah menjadi " + DompetService.rupiah(total) + ". Muat ulang lalu periksa lagi.");
        }
        LocalDateTime kini = LocalDateTime.now();
        isi.forEach(t -> t.setDisetorAt(kini));
        trxRepo.saveAll(isi);
        audit.record("Admin", "SETOR_KAS", petugas.getNama() + " menyetor Rp " + total.toPlainString() + " dari " + isi.size() + " transaksi");
        return Map.of("status", "DISETOR", "total", total);
    }

    private static BigDecimal total(List<DompetTransaksi> isi) {
        return isi.stream().map(DompetTransaksi::getJumlah).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
