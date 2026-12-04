package com.resik.api.service;

import com.resik.api.dto.PenjemputanDtos;
import com.resik.api.entity.*;
import com.resik.api.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PenjemputanServiceTest {

    @Mock private PenjemputanRepository penjemputanRepo;
    @Mock private DetailPenjemputanRepository detailRepo;
    @Mock private SampahRepository sampahRepo;
    @Mock private UserRepository userRepo;
    @Mock private TransaksiRepository transaksiRepo;
    @Mock private NotifikasiRepository notifRepo;
    @Mock private DompetService dompetService;
    @Mock private AuditLogService auditLogService;

    private PenjemputanService service;

    @BeforeEach
    void setUp() {
        service = new PenjemputanService(
                penjemputanRepo, detailRepo, sampahRepo, userRepo,
                transaksiRepo, notifRepo, dompetService, auditLogService
        );
    }

    @Test
    void timbangSampah_berhasilKreditSaldoPoinDanCatatLedger() {
        Masyarakat warga = new Masyarakat();
        warga.setId(10L);
        warga.setNama("Budi");
        warga.setSaldoDompet(new BigDecimal("5000"));
        warga.setPoinReward(5);

        Sampah plastik = new Sampah();
        plastik.setId(3L);
        plastik.setNama("Plastik Botol");
        plastik.setHargaPerKg(new BigDecimal("2500"));

        Penjemputan p = new Penjemputan();
        p.setId(1L);
        p.setUser(warga);
        p.setStatus(Penjemputan.PenjemputanStatus.DIPROSES);

        DetailPenjemputan dp = new DetailPenjemputan();
        dp.setId(100L);
        dp.setPenjemputan(p);
        dp.setSampah(plastik);

        when(penjemputanRepo.findById(1L)).thenReturn(Optional.of(p));
        when(detailRepo.findById(100L)).thenReturn(Optional.of(dp));
        when(penjemputanRepo.save(any(Penjemputan.class))).thenAnswer(inv -> inv.getArgument(0));
        when(transaksiRepo.save(any(Transaksi.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepo.findByIdForUpdate(10L)).thenReturn(Optional.of(warga));

        var req = new PenjemputanDtos.TimbangRequest(
                1L,
                List.of(new PenjemputanDtos.TimbangDetail(100L, new BigDecimal("4.0")))
        );

        Transaksi trx = service.timbangSampah(req);

        assertEquals(0, new BigDecimal("10000.0").compareTo(trx.getTotalHarga()));
        assertEquals(Transaksi.TransaksiStatus.BERHASIL, trx.getStatus());
        assertEquals(Penjemputan.PenjemputanStatus.SELESAI, p.getStatus());
        assertEquals(0, new BigDecimal("15000.0").compareTo(warga.getSaldoDompet()));
        assertEquals(15, warga.getPoinReward());
        verify(dompetService).recordSetoranCredit(eq(warga), any(BigDecimal.class), eq(trx), contains("#1"));
        verify(notifRepo).save(any(Notifikasi.class));
    }

    @Test
    void timbangSampah_menolakDoubleCreditJikaSudahSelesai() {
        Penjemputan p = new Penjemputan();
        p.setId(2L);
        p.setStatus(Penjemputan.PenjemputanStatus.SELESAI);

        when(penjemputanRepo.findById(2L)).thenReturn(Optional.of(p));

        var req = new PenjemputanDtos.TimbangRequest(2L, List.of());
        assertThrows(IllegalStateException.class, () -> service.timbangSampah(req));
        verify(transaksiRepo, never()).save(any());
        verify(userRepo, never()).save(any());
    }

    @Test
    void batalkanTransaksi_voidAtomikMembalikSaldoPoinDanStatus() {
        Masyarakat warga = new Masyarakat();
        warga.setId(10L);
        warga.setNama("Siti");
        warga.setSaldoDompet(new BigDecimal("20000"));
        warga.setPoinReward(25);

        Transaksi trx = new Transaksi();
        trx.setId(50L);
        trx.setTotalHarga(new BigDecimal("12000"));
        trx.setStatus(Transaksi.TransaksiStatus.BERHASIL);

        Penjemputan p = new Penjemputan();
        p.setId(5L);
        p.setUser(warga);
        p.setStatus(Penjemputan.PenjemputanStatus.SELESAI);
        p.setTransaksi(trx);

        when(penjemputanRepo.findById(5L)).thenReturn(Optional.of(p));
        when(userRepo.findByIdForUpdate(10L)).thenReturn(Optional.of(warga));
        when(penjemputanRepo.save(any(Penjemputan.class))).thenAnswer(inv -> inv.getArgument(0));

        Penjemputan result = service.batalkanTransaksi(5L, "admin@resik.id");

        assertEquals(Penjemputan.PenjemputanStatus.DIBATALKAN, result.getStatus());
        assertEquals(Transaksi.TransaksiStatus.GAGAL, trx.getStatus());
        assertEquals(0, new BigDecimal("8000").compareTo(warga.getSaldoDompet()));
        assertEquals(13, warga.getPoinReward());
        verify(dompetService).recordReversal(eq(warga), eq(new BigDecimal("12000")), eq(trx), contains("#5"));
        verify(auditLogService).record(eq("admin@resik.id"), eq("VOID"), contains("#5"));
    }
}
