package com.resik.api.service;

import com.resik.api.entity.Transaksi;
import com.resik.api.repository.PenjemputanRepository;
import com.resik.api.repository.TransaksiRepository;
import com.resik.api.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LaporanServiceTest {

    @Mock private TransaksiRepository transaksiRepo;
    @Mock private PenjemputanRepository penjemputanRepo;
    @Mock private UserRepository userRepo;

    private LaporanService service;

    @BeforeEach
    void setUp() {
        service = new LaporanService(transaksiRepo, penjemputanRepo, userRepo);
    }

    @Test
    void getRingkasanPeriode_menggunakanAgregasiSqlDenganFilterPeriode() {
        LocalDate start = LocalDate.of(2026, 10, 1);
        LocalDate end = LocalDate.of(2026, 10, 31);

        when(transaksiRepo.aggregateBerhasilTotalsBetween(any(), any()))
                .thenReturn(new Object[]{12L, new BigDecimal("185000")});
        when(transaksiRepo.sumBeratAktualBerhasilBetween(any(), any()))
                .thenReturn(new BigDecimal("40.0"));
        when(penjemputanRepo.countByTanggalJemputBetween(start, end)).thenReturn(15L);
        when(userRepo.count()).thenReturn(24L);
        when(transaksiRepo.aggregateByKategoriBetween(any(), any())).thenReturn(List.<Object[]>of(
                new Object[]{"ANORGANIK", new BigDecimal("25.0"), new BigDecimal("125000")},
                new Object[]{"ORGANIK", new BigDecimal("15.0"), new BigDecimal("60000")}
        ));

        Map<String, Object> res = service.getRingkasanPeriode(start, end);

        assertEquals(12L, res.get("totalTransaksi"));
        assertEquals(0, new BigDecimal("185000").compareTo((BigDecimal) res.get("totalPembayaran")));
        assertEquals(0, new BigDecimal("40.0").compareTo((BigDecimal) res.get("totalSampahKg")));
        assertEquals(0, new BigDecimal("80.0").compareTo((BigDecimal) res.get("estimasiCO2Reduction")));
        assertEquals(0, new BigDecimal("4").compareTo((BigDecimal) res.get("estimasiPohon")));
        assertEquals(24L, res.get("totalUser"));
        assertEquals(15L, res.get("totalPenjemputan"));
        assertEquals("2026-10-01", res.get("startDate"));
        assertEquals("2026-10-31", res.get("endDate"));
        verify(transaksiRepo, never()).findAll();
    }

    @Test
    void validasiPeriode_menolakRentangTanggalTerbalik() {
        LocalDate start = LocalDate.of(2026, 10, 31);
        LocalDate end = LocalDate.of(2026, 10, 1);

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> service.getByPeriode(start, end)
        );
        assertTrue(ex.getMessage().contains("lebih besar"));
        verifyNoInteractions(transaksiRepo);
    }

    @Test
    void validasiPeriode_menolakSalahSatuTanggalKosong() {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> service.validasiPeriode(LocalDate.of(2026, 10, 1), null)
        );
        assertTrue(ex.getMessage().contains("bersamaan"));
    }

    @Test
    void getByPeriode_memanggilQueryBetweenPadaRepository() {
        LocalDate start = LocalDate.of(2026, 10, 10);
        LocalDate end = LocalDate.of(2026, 10, 20);
        Transaksi trx = new Transaksi();
        trx.setId(99L);
        trx.setTotalHarga(new BigDecimal("15000"));
        when(transaksiRepo.findByTanggalBetween(any(), any())).thenReturn(List.of(trx));

        List<Transaksi> hasil = service.getByPeriode(start, end);

        assertEquals(1, hasil.size());
        assertEquals(99L, hasil.get(0).getId());
        verify(transaksiRepo).findByTanggalBetween(any(), any());
    }
}
