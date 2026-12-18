package com.resik.admin.dao;

import com.resik.admin.model.Penjemputan;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TransaksiDAOTest {

    private final TransaksiDAO dao = new TransaksiDAO();

    @Test
    void getRingkasanPeriode_klasifikasiCatatanAnorganikTidakSalahJadiOrganik() {
        Penjemputan pAnorganik = new Penjemputan();
        pAnorganik.setId(1L);
        pAnorganik.setStatus("SELESAI");
        pAnorganik.setCatatan("ANORGANIK - 3.5 kg | Botol plastik");

        Penjemputan pOrganik = new Penjemputan();
        pOrganik.setId(2L);
        pOrganik.setStatus("MENUNGGU");
        pOrganik.setCatatan("ORGANIK - 2.0 kg | Sisa sayur");

        Penjemputan pB3 = new Penjemputan();
        pB3.setId(3L);
        pB3.setStatus("DIPROSES");
        pB3.setCatatan("B3 - 1.0 kg | Baterai bekas");

        TransaksiDAO.RingkasanPeriode ringkasan = dao.getRingkasanPeriode(List.of(pAnorganik, pOrganik, pB3));

        assertEquals(1, ringkasan.perKategori().get("ANORGANIK"),
                "Catatan ANORGANIK harus dihitung ke ANORGANIK, bukan salah masuk ORGANIK");
        assertEquals(1, ringkasan.perKategori().get("ORGANIK"));
        assertEquals(1, ringkasan.perKategori().get("B3"));
        assertEquals(0, ringkasan.perKategori().get("RESIDU"));
    }

    @Test
    void getRingkasanPeriode_amanTerhadapElemenNullDanListKosong() {
        Penjemputan valid = new Penjemputan();
        valid.setId(10L);
        valid.setStatus("SELESAI");
        Penjemputan.Transaksi trx = new Penjemputan.Transaksi();
        trx.setTotalHarga(new BigDecimal("12500"));
        valid.setTransaksi(trx);

        TransaksiDAO.RingkasanPeriode ringkasan = assertDoesNotThrow(
                () -> dao.getRingkasanPeriode(Arrays.asList(valid, null))
        );
        assertEquals(1, ringkasan.totalTransaksi());
        assertEquals(1, ringkasan.totalSelesai());
        assertEquals(0, new BigDecimal("12500").compareTo(ringkasan.totalPembayaran()));

        TransaksiDAO.RingkasanPeriode empty = assertDoesNotThrow(() -> dao.getRingkasanPeriode(null));
        assertEquals(0, empty.totalTransaksi());
        assertEquals(0, BigDecimal.ZERO.compareTo(empty.totalPembayaran()));
    }

    @Test
    void getByPeriode_menyaringRentangInklusifBatasSatuHariDanUrutTerbaru() {
        Penjemputan p1 = new Penjemputan();
        p1.setId(1L);
        p1.setTanggalJemput(LocalDate.of(2026, 10, 19));

        Penjemputan p2 = new Penjemputan();
        p2.setId(2L);
        p2.setTanggalJemput(LocalDate.of(2026, 10, 20));

        Penjemputan p3 = new Penjemputan();
        p3.setId(3L);
        p3.setTanggalJemput(LocalDate.of(2026, 10, 22));

        List<Penjemputan> satuHari = dao.getByPeriode(
                Arrays.asList(p1, p2, p3, null),
                LocalDate.of(2026, 10, 20),
                LocalDate.of(2026, 10, 20),
                null
        );
        assertEquals(1, satuHari.size());
        assertEquals(2L, satuHari.get(0).getId());

        List<Penjemputan> semua = dao.getByPeriode(
                List.of(p1, p2, p3),
                LocalDate.of(2026, 10, 19),
                LocalDate.of(2026, 10, 22),
                null
        );
        assertEquals(3, semua.size());
        assertEquals(3L, semua.get(0).getId());
        assertEquals(1L, semua.get(2).getId());
    }
}
