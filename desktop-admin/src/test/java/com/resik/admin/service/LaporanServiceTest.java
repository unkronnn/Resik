package com.resik.admin.service;

import com.resik.admin.dao.TransaksiDAO;
import com.resik.admin.model.Penjemputan;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LaporanServiceTest {

    private final LaporanService service = new LaporanService();
    private final TransaksiDAO dao = new TransaksiDAO();

    @Test
    void validasiPeriode_menolakKosongFormatSalahDanTanggalTerbalik() {
        assertThrows(IllegalArgumentException.class, () -> service.validasiPeriode("", "2026-10-20"));
        assertThrows(IllegalArgumentException.class, () -> service.validasiPeriode("31-10-2026", "2026-10-20"));
        assertThrows(IllegalArgumentException.class, () -> service.validasiPeriode("2026-10-25", "2026-10-20"));

        LocalDate[] batasSatuHari = service.validasiPeriode("2026-10-20", "2026-10-20");
        assertEquals(LocalDate.of(2026, 10, 20), batasSatuHari[0]);
        assertEquals(LocalDate.of(2026, 10, 20), batasSatuHari[1]);
    }

    @Test
    void eksporLaporanCsvDanPdf_berhasilDenganDataValid(@TempDir Path tempDir) throws Exception {
        Penjemputan p = new Penjemputan();
        p.setId(4L);
        p.setAlamat("Jl. Dipatiukur No. 7, Bandung");
        p.setTanggalJemput(LocalDate.of(2026, 10, 20));
        p.setStatus("SELESAI");
        Penjemputan.Transaksi trx = new Penjemputan.Transaksi();
        trx.setTotalHarga(new BigDecimal("5750"));
        p.setTransaksi(trx);

        List<Penjemputan> data = List.of(p);
        TransaksiDAO.RingkasanPeriode ringkasan = dao.getRingkasanPeriode(data);

        File csvFile = tempDir.resolve("laporan.csv").toFile();
        service.eksporLaporanCsv(data, ringkasan, LocalDate.of(2026, 10, 19), LocalDate.of(2026, 10, 22), "Semua Bank Sampah", csvFile);
        byte[] csvBytes = Files.readAllBytes(csvFile.toPath());
        assertTrue(csvBytes.length > 3);
        assertEquals((byte) 0xEF, csvBytes[0]);
        assertEquals((byte) 0xBB, csvBytes[1]);
        assertEquals((byte) 0xBF, csvBytes[2]);
        String csvText = new String(csvBytes, 3, csvBytes.length - 3, StandardCharsets.UTF_8);
        assertTrue(csvText.contains("Jl. Dipatiukur No. 7, Bandung"));
        assertTrue(csvText.contains("Total Pembayaran (Rp),5750"));

        File pdfFile = tempDir.resolve("laporan.pdf").toFile();
        service.eksporLaporanPdf(data, ringkasan, LocalDate.of(2026, 10, 19), LocalDate.of(2026, 10, 22), "Semua Bank Sampah", pdfFile);
        byte[] pdfBytes = Files.readAllBytes(pdfFile.toPath());
        assertTrue(pdfBytes.length > 500);
        assertEquals("%PDF-", new String(pdfBytes, 0, 5, StandardCharsets.US_ASCII));
    }

    @Test
    void eksporLaporan_amanSaatRingkasanNullAtauDataMengandungNull(@TempDir Path tempDir) throws Exception {
        File csvFile = tempDir.resolve("kosong.csv").toFile();
        File pdfFile = tempDir.resolve("kosong.pdf").toFile();

        assertDoesNotThrow(() -> service.eksporLaporanCsv(
                Arrays.asList((Penjemputan) null), null, null, null, null, csvFile));
        assertDoesNotThrow(() -> service.eksporLaporanPdf(
                Arrays.asList((Penjemputan) null), null, null, null, null, pdfFile));
        assertTrue(csvFile.length() > 0);
        assertTrue(pdfFile.length() > 100);
    }

    @Test
    void eksporLaporan_menolakTargetFileNullAtauPeriodeTerbalik(@TempDir Path tempDir) {
        assertThrows(IllegalArgumentException.class,
                () -> service.eksporLaporanCsv(List.of(), null, null, null, null, null));
        assertThrows(IllegalArgumentException.class,
                () -> service.eksporLaporanPdf(List.of(), null,
                        LocalDate.of(2026, 10, 25), LocalDate.of(2026, 10, 20),
                        null, tempDir.resolve("bad.pdf").toFile()));
    }
}
