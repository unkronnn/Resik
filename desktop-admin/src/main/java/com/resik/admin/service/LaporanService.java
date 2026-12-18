package com.resik.admin.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.resik.admin.dao.TransaksiDAO;
import com.resik.admin.model.Penjemputan;

import java.awt.Color;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;

/**
 * Service layer for period validation and CSV / OpenPDF 1.3.30 report exports.
 * Keeps all validation and export formatting strictly separated from JavaFX GUI classes.
 */
public class LaporanService {

    private static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", Locale.forLanguageTag("id-ID"));
    private static final NumberFormat IDR_FMT = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"));

    /**
     * Validates a date-range filter [tglMulai, tglAkhir].
     * Throws {@link IllegalArgumentException} when inputs are incomplete or inverted.
     */
    public void validasiPeriode(LocalDate tglMulai, LocalDate tglAkhir) {
        if (tglMulai == null || tglAkhir == null) {
            throw new IllegalArgumentException("Tanggal mulai dan tanggal akhir wajib diisi.");
        }
        if (tglMulai.isAfter(tglAkhir)) {
            throw new IllegalArgumentException(
                    "Tanggal mulai (" + tglMulai + ") tidak boleh lebih besar dari tanggal akhir (" + tglAkhir + ").");
        }
    }

    /**
     * Parses and validates YYYY-MM-DD text inputs for period filtering.
     */
    public LocalDate[] validasiPeriode(String tglMulaiText, String tglAkhirText) {
        if (tglMulaiText == null || tglMulaiText.isBlank() || tglAkhirText == null || tglAkhirText.isBlank()) {
            throw new IllegalArgumentException("Tanggal mulai dan tanggal akhir wajib diisi (format YYYY-MM-DD).");
        }
        try {
            LocalDate mulai = LocalDate.parse(tglMulaiText.trim(), ISO_DATE);
            LocalDate akhir = LocalDate.parse(tglAkhirText.trim(), ISO_DATE);
            validasiPeriode(mulai, akhir);
            return new LocalDate[]{mulai, akhir};
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Format tanggal tidak valid. Gunakan format YYYY-MM-DD (contoh: 2026-10-20).");
        }
    }

    /**
     * Exports filtered period report and summary block into a UTF-8 CSV file (Excel-safe BOM).
     */
    public void eksporLaporanCsv(
            List<Penjemputan> data,
            TransaksiDAO.RingkasanPeriode ringkasan,
            LocalDate tglMulai,
            LocalDate tglAkhir,
            String bankFilter,
            File targetFile) throws Exception {
        if (targetFile == null) {
            throw new IllegalArgumentException("File tujuan ekspor CSV tidak boleh kosong.");
        }
        if (tglMulai != null || tglAkhir != null) {
            validasiPeriode(tglMulai, tglAkhir);
        }

        TransaksiDAO.RingkasanPeriode safeRingkasan = ringkasan != null
                ? ringkasan
                : new TransaksiDAO().getRingkasanPeriode(data);
        BigDecimal safeTotalPay = safeRingkasan.totalPembayaran() != null
                ? safeRingkasan.totalPembayaran()
                : BigDecimal.ZERO;

        String periodeLabel = formatPeriode(tglMulai, tglAkhir);
        try (FileOutputStream fos = new FileOutputStream(targetFile);
             PrintWriter pw = new PrintWriter(new OutputStreamWriter(fos, StandardCharsets.UTF_8))) {
            // UTF-8 BOM for clean Windows Excel import
            fos.write(0xEF);
            fos.write(0xBB);
            fos.write(0xBF);

            pw.println("LAPORAN TRANSAKSI BANK SAMPAH DIGITAL RESIK");
            pw.println("Periode," + escapeCsv(periodeLabel));
            pw.println("Unit Bank Sampah," + escapeCsv(bankFilter != null ? bankFilter : "Semua Bank Sampah"));
            pw.println("Dicetak Pada," + escapeCsv(LocalDateTime.now().format(TS_FMT)));
            pw.println();
            pw.println("Tanggal,ID,Nama Masyarakat,Alamat,Status,Berat Aktual (kg),Total Pembayaran (Rp)");

            if (data != null) {
                for (Penjemputan p : data) {
                    if (p == null) continue;
                    String tgl = p.getTanggalJemput() != null ? p.getTanggalJemput().toString() : "-";
                    String id = String.format("#%03d", p.getId() != null ? p.getId() : 0L);
                    String nama = (p.getUser() != null && p.getUser().getNama() != null && !p.getUser().getNama().isBlank())
                            ? p.getUser().getNama()
                            : "Masyarakat #" + (p.getId() != null ? p.getId() : 0L);
                    String alamat = p.getAlamat() != null ? p.getAlamat() : "-";
                    String status = p.getStatus() != null ? p.getStatus() : "-";
                    double kg = computeRowKg(p);
                    BigDecimal total = (p.getTransaksi() != null && p.getTransaksi().getTotalHarga() != null)
                            ? p.getTransaksi().getTotalHarga()
                            : BigDecimal.ZERO;

                    pw.println(String.join(",",
                            escapeCsv(tgl),
                            escapeCsv(id),
                            escapeCsv(nama),
                            escapeCsv(alamat),
                            escapeCsv(status),
                            String.format(Locale.US, "%.2f", kg),
                            total.toPlainString()
                    ));
                }
            }

            pw.println();
            pw.println("RINGKASAN PERIODE");
            pw.println("Total Transaksi," + safeRingkasan.totalTransaksi());
            pw.println("Setoran Selesai," + safeRingkasan.totalSelesai());
            pw.println("Total Pembayaran (Rp)," + safeTotalPay.toPlainString());
            pw.println("Total Sampah Terkumpul (kg)," + String.format(Locale.US, "%.2f", safeRingkasan.totalKg()));
            pw.println("Estimasi Reduksi CO2 (kg)," + String.format(Locale.US, "%.2f", safeRingkasan.estimasiCo2Kg()));
        }
    }

    /**
     * Exports filtered period report and summary block into a formatted A4 PDF via OpenPDF 1.3.30.
     */
    public void eksporLaporanPdf(
            List<Penjemputan> data,
            TransaksiDAO.RingkasanPeriode ringkasan,
            LocalDate tglMulai,
            LocalDate tglAkhir,
            String bankFilter,
            File targetFile) throws Exception {
        if (targetFile == null) {
            throw new IllegalArgumentException("File tujuan ekspor PDF tidak boleh kosong.");
        }
        if (tglMulai != null || tglAkhir != null) {
            validasiPeriode(tglMulai, tglAkhir);
        }

        TransaksiDAO.RingkasanPeriode safeRingkasan = ringkasan != null
                ? ringkasan
                : new TransaksiDAO().getRingkasanPeriode(data);
        String periodeLabel = formatPeriode(tglMulai, tglAkhir);
        String bankLabel = bankFilter != null ? bankFilter : "Semua Bank Sampah";

        Font titleFont = new Font(Font.HELVETICA, 16, Font.BOLD, new Color(12, 12, 14));
        Font subFont = new Font(Font.HELVETICA, 10, Font.NORMAL, new Color(90, 96, 106));
        Font sectionFont = new Font(Font.HELVETICA, 11, Font.BOLD, new Color(0, 111, 238));
        Font kpiLabelFont = new Font(Font.HELVETICA, 8, Font.BOLD, new Color(110, 116, 126));
        Font kpiValFont = new Font(Font.HELVETICA, 12, Font.BOLD, new Color(12, 12, 14));
        Font thFont = new Font(Font.HELVETICA, 9, Font.BOLD, Color.WHITE);
        Font tdFont = new Font(Font.HELVETICA, 8.5f, Font.NORMAL, new Color(24, 24, 27));
        Font tdBoldFont = new Font(Font.HELVETICA, 8.5f, Font.BOLD, new Color(24, 24, 27));

        Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
        try (FileOutputStream fos = new FileOutputStream(targetFile)) {
            PdfWriter.getInstance(doc, fos);
            doc.open();

            Paragraph title = new Paragraph("LAPORAN TRANSAKSI RESIK — BANK SAMPAH DIGITAL", titleFont);
            title.setSpacingAfter(4f);
            doc.add(title);

            Paragraph meta = new Paragraph(
                    "Periode: " + periodeLabel
                            + "   |   Unit: " + bankLabel
                            + "   |   Dicetak: " + LocalDateTime.now().format(TS_FMT),
                    subFont);
            meta.setSpacingAfter(14f);
            doc.add(meta);

            // Ringkasan KPI 4 kolom
            PdfPTable kpiTable = new PdfPTable(4);
            kpiTable.setWidthPercentage(100);
            kpiTable.setSpacingAfter(14f);
            addKpiCell(kpiTable, "TOTAL / SELESAI", safeRingkasan.totalTransaksi() + " / " + safeRingkasan.totalSelesai(), kpiLabelFont, kpiValFont);
            addKpiCell(kpiTable, "TOTAL PEMBAYARAN", formatRupiah(safeRingkasan.totalPembayaran()), kpiLabelFont, kpiValFont);
            addKpiCell(kpiTable, "TOTAL SAMPAH", String.format(Locale.US, "%.1f kg", safeRingkasan.totalKg()), kpiLabelFont, kpiValFont);
            addKpiCell(kpiTable, "REDUKSI CO2", String.format(Locale.US, "%.1f kg", safeRingkasan.estimasiCo2Kg()), kpiLabelFont, kpiValFont);
            doc.add(kpiTable);

            Paragraph tblHeading = new Paragraph("Rincian Transaksi Periode", sectionFont);
            tblHeading.setSpacingAfter(6f);
            doc.add(tblHeading);

            PdfPTable table = new PdfPTable(new float[]{1.1f, 1.5f, 2.2f, 3.2f, 1.4f, 1.2f, 1.8f});
            table.setWidthPercentage(100);
            table.setHeaderRows(1);

            String[] headers = {"ID", "Tanggal", "Masyarakat", "Alamat", "Status", "Berat", "Pembayaran"};
            Color headerBg = new Color(20, 20, 22);
            for (String h : headers) {
                PdfPCell cell = new PdfPCell(new Phrase(h, thFont));
                cell.setBackgroundColor(headerBg);
                cell.setPadding(6f);
                cell.setBorderColor(new Color(40, 40, 46));
                if ("Berat".equals(h) || "Pembayaran".equals(h)) {
                    cell.setHorizontalAlignment(Element.ALIGN_RIGHT);
                }
                table.addCell(cell);
            }

            boolean hasValidRow = false;
            if (data != null) {
                int idx = 0;
                for (Penjemputan p : data) {
                    if (p == null) continue;
                    hasValidRow = true;
                    Color rowBg = (idx++ % 2 == 0) ? Color.WHITE : new Color(246, 248, 250);
                    String idStr = String.format("#%03d", p.getId() != null ? p.getId() : 0L);
                    String tglStr = p.getTanggalJemput() != null ? p.getTanggalJemput().toString() : "-";
                    String namaStr = (p.getUser() != null && p.getUser().getNama() != null && !p.getUser().getNama().isBlank())
                            ? p.getUser().getNama()
                            : "Masyarakat #" + (p.getId() != null ? p.getId() : 0L);
                    String alamatStr = p.getAlamat() != null ? p.getAlamat() : "-";
                    String statusStr = p.getStatus() != null ? p.getStatus() : "-";
                    double kg = computeRowKg(p);
                    BigDecimal total = (p.getTransaksi() != null && p.getTransaksi().getTotalHarga() != null)
                            ? p.getTransaksi().getTotalHarga()
                            : BigDecimal.ZERO;

                    addDataCell(table, idStr, tdBoldFont, rowBg, Element.ALIGN_LEFT);
                    addDataCell(table, tglStr, tdFont, rowBg, Element.ALIGN_LEFT);
                    addDataCell(table, namaStr, tdFont, rowBg, Element.ALIGN_LEFT);
                    addDataCell(table, alamatStr, tdFont, rowBg, Element.ALIGN_LEFT);
                    addDataCell(table, statusStr, tdBoldFont, rowBg, Element.ALIGN_LEFT);
                    addDataCell(table, String.format(Locale.US, "%.1f kg", kg), tdFont, rowBg, Element.ALIGN_RIGHT);
                    addDataCell(table, formatRupiah(total), tdBoldFont, rowBg, Element.ALIGN_RIGHT);
                }
            }
            if (!hasValidRow) {
                PdfPCell emptyCell = new PdfPCell(new Phrase("Tidak ada data transaksi pada periode ini.", subFont));
                emptyCell.setColspan(7);
                emptyCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                emptyCell.setPadding(12f);
                emptyCell.setBorderColor(new Color(220, 224, 230));
                table.addCell(emptyCell);
            }
            doc.add(table);

            Paragraph footer = new Paragraph(
                    "Dokumen ini dihasilkan otomatis oleh Resik Desktop Admin (OpenPDF 1.3.30) dan diverifikasi terhadap data sumber.",
                    subFont);
            footer.setSpacingBefore(12f);
            doc.add(footer);

            doc.close();
        }
    }

    public static String formatPeriode(LocalDate mulai, LocalDate akhir) {
        if (mulai == null || akhir == null) return "Semua Periode";
        if (mulai.equals(akhir)) return mulai.toString();
        return mulai + " s.d. " + akhir;
    }

    public static String formatRupiah(BigDecimal amount) {
        BigDecimal safe = amount == null ? BigDecimal.ZERO : amount;
        return "Rp " + IDR_FMT.format(safe.longValue());
    }

    private static double computeRowKg(Penjemputan p) {
        double total = 0.0;
        if (p != null && p.getDetailList() != null) {
            for (Penjemputan.DetailPenjemputan d : p.getDetailList()) {
                if (d != null && d.getBeratAktual() != null) total += d.getBeratAktual().doubleValue();
            }
        }
        return total;
    }

    private static String escapeCsv(String raw) {
        if (raw == null) return "\"\"";
        String cleaned = raw.replace("\"", "\"\"").replace("\r", " ").replace("\n", " ");
        return "\"" + cleaned + "\"";
    }

    private static void addKpiCell(PdfPTable table, String label, String value, Font labelFont, Font valueFont) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(new Color(245, 247, 250));
        cell.setBorderColor(new Color(220, 224, 232));
        cell.setPadding(8f);
        Paragraph pLabel = new Paragraph(label, labelFont);
        pLabel.setSpacingAfter(2f);
        Paragraph pVal = new Paragraph(value, valueFont);
        cell.addElement(pLabel);
        cell.addElement(pVal);
        table.addCell(cell);
    }

    private static void addDataCell(PdfPTable table, String text, Font font, Color bg, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(bg);
        cell.setBorderColor(new Color(228, 231, 236));
        cell.setPadding(5.5f);
        cell.setHorizontalAlignment(align);
        table.addCell(cell);
    }
}
