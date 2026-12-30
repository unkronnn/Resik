package com.resik.admin.ui.halaman;

import com.fasterxml.jackson.databind.JsonNode;
import com.resik.admin.model.Penjemputan;
import com.resik.admin.service.LaporanService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Pembacaan JSON dan format teks Indonesia untuk semua halaman. */
final class F {

    static final Locale ID = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter TGL = DateTimeFormatter.ofPattern("d MMM yyyy", ID);
    private static final DateTimeFormatter TGL_JAM = DateTimeFormatter.ofPattern("d MMM, HH.mm", ID);

    private F() { }

    static String s(JsonNode n, String kunci) {
        String v = n.path(kunci).asText("");
        return v.isBlank() || "null".equals(v) ? "" : v;
    }

    static String s(JsonNode n, String kunci, String kosong) {
        String v = s(n, kunci);
        return v.isEmpty() ? kosong : v;
    }

    static String rp(double v) { return LaporanService.formatRupiah(BigDecimal.valueOf(v)); }

    static String rp(BigDecimal v) { return LaporanService.formatRupiah(v == null ? BigDecimal.ZERO : v); }

    static String kg(double v) { return String.format(ID, "%,.1f kg", v); }

    static String bulat(double v) { return String.format(ID, "%,.0f", v); }

    static String tgl(LocalDate d) { return d == null ? "Belum ada" : TGL.format(d); }

    static String waktu(String iso) {
        if (iso == null || iso.length() < 16) return "";
        return TGL_JAM.format(LocalDateTime.parse(iso));
    }

    /** "DIJADWALKAN" menjadi "Dijadwalkan"; "BANK_SAMPAH" menjadi "Bank sampah". */
    static String rapi(String kode) {
        if (kode == null || kode.isBlank()) return "";
        if (kode.equals("B3")) return kode;
        String t = kode.replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(t.charAt(0)) + t.substring(1);
    }

    static String warga(Penjemputan p) {
        return p.getUser() != null && p.getUser().getNama() != null ? p.getUser().getNama() : "Tanpa nama";
    }

    static double berat(Penjemputan p) {
        if (p.getDetailList() == null) return 0;
        double t = 0;
        for (var d : p.getDetailList()) {
            BigDecimal b = d.getBeratAktual() != null ? d.getBeratAktual() : d.getEstimasiBerat();
            if (b != null) t += b.doubleValue();
        }
        return t;
    }
}
