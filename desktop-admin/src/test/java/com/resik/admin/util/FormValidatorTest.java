package com.resik.admin.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class FormValidatorTest {

    @Test
    void parseWeightKg_validasiBatasPositifDanFormatSalah() {
        assertEquals(0, new BigDecimal("2.5").compareTo(FormValidator.parseWeightKg("2,5 kg", "Berat timbangan")));
        assertEquals(0, new BigDecimal("0.1").compareTo(FormValidator.parseWeightKg("0.1", "Berat timbangan")));

        assertThrows(IllegalArgumentException.class, () -> FormValidator.parseWeightKg("", "Berat timbangan"));
        assertThrows(IllegalArgumentException.class, () -> FormValidator.parseWeightKg("abc", "Berat timbangan"));
        assertThrows(IllegalArgumentException.class, () -> FormValidator.parseWeightKg("0", "Berat timbangan"));
        assertThrows(IllegalArgumentException.class, () -> FormValidator.parseWeightKg("-3.5", "Berat timbangan"));
    }

    @Test
    void parseNonNegativeDecimalDanPositiveDecimal_menolakTeksDanNilaiTidakSah() {
        assertEquals(0, BigDecimal.ZERO.compareTo(FormValidator.parseNonNegativeDecimal("0", "Harga")));
        assertEquals(0, new BigDecimal("2500").compareTo(FormValidator.parseNonNegativeDecimal("2500", "Harga")));

        assertThrows(IllegalArgumentException.class, () -> FormValidator.parseNonNegativeDecimal("", "Harga"));
        assertThrows(IllegalArgumentException.class, () -> FormValidator.parseNonNegativeDecimal("dua ribu", "Harga"));
        assertThrows(IllegalArgumentException.class, () -> FormValidator.parseNonNegativeDecimal("-100", "Harga"));

        assertThrows(IllegalArgumentException.class, () -> FormValidator.parsePositiveDecimal("0", "Top-up"));
        assertThrows(IllegalArgumentException.class, () -> FormValidator.parsePositiveDecimal("-50000", "Top-up"));
        assertEquals(0, new BigDecimal("50000").compareTo(FormValidator.parsePositiveDecimal("50000", "Top-up")));
    }

    @Test
    void parseKategoriTanggalEmailDanStatusTimbang() {
        assertEquals("ANORGANIK", FormValidator.parseKategoriSampah(" anorganik "));
        assertThrows(IllegalArgumentException.class, () -> FormValidator.parseKategoriSampah("PLASTIK"));
        assertThrows(IllegalArgumentException.class, () -> FormValidator.parseKategoriSampah(""));

        assertEquals(LocalDate.of(2026, 12, 18), FormValidator.parseIsoDate("2026-12-18", "Tanggal"));
        assertThrows(IllegalArgumentException.class, () -> FormValidator.parseIsoDate("18-12-2026", "Tanggal"));
        assertThrows(IllegalArgumentException.class, () -> FormValidator.parseIsoDate("2026-99-99", "Tanggal"));

        assertEquals("admin@resik.id", FormValidator.validateEmail(" admin@resik.id "));
        assertThrows(IllegalArgumentException.class, () -> FormValidator.validateEmail("bukan-email"));

        assertTrue(FormValidator.canTimbangStatus("DIPROSES"));
        assertFalse(FormValidator.canTimbangStatus("SELESAI"));
        assertFalse(FormValidator.canTimbangStatus("DIBATALKAN"));
        assertNull(FormValidator.parseOptionalLongId("bukan-angka"));
        assertEquals(42L, FormValidator.parseOptionalLongId("42"));
    }
}
