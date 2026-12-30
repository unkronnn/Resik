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
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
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
    @Mock private LokasiService lokasiService;

    private PenjemputanService service;

    @BeforeEach
    void setUp() {
        service = new PenjemputanService(
                penjemputanRepo, detailRepo, sampahRepo, userRepo,
                transaksiRepo, notifRepo, dompetService, auditLogService, lokasiService
        );
    }

    @Test
    void timbangSampah_memotongSaldoMenambahPoinDanCatatLedger() {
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
        assertEquals(0, new BigDecimal("-5000.0").compareTo(warga.getSaldoDompet()), "kekurangan dicatat minus");
        assertTrue(trx.isDitagih());
        assertEquals(15, warga.getPoinReward());
        verify(dompetService).recordBiaya(eq(warga), any(BigDecimal.class), eq(trx), contains("#1"));
        verify(notifRepo).save(any(Notifikasi.class));
    }

    @Test
    void timbangSampah_loopMultiItemMenjumlahkanTotalDanPoinDenganBenar() {
        Masyarakat warga = new Masyarakat();
        warga.setId(11L);
        warga.setNama("Ani");
        warga.setSaldoDompet(new BigDecimal("1000"));
        warga.setPoinReward(2);

        Sampah plastik = new Sampah();
        plastik.setId(3L);
        plastik.setNama("Plastik Botol");
        plastik.setHargaPerKg(new BigDecimal("2500"));

        Sampah kardus = new Sampah();
        kardus.setId(4L);
        kardus.setNama("Kardus");
        kardus.setHargaPerKg(new BigDecimal("1500"));

        Sampah kaleng = new Sampah();
        kaleng.setId(5L);
        kaleng.setNama("Kaleng Aluminium");
        kaleng.setHargaPerKg(new BigDecimal("5000"));

        Penjemputan p = new Penjemputan();
        p.setId(12L);
        p.setUser(warga);
        p.setStatus(Penjemputan.PenjemputanStatus.DIPROSES);

        DetailPenjemputan dp1 = new DetailPenjemputan();
        dp1.setId(101L);
        dp1.setPenjemputan(p);
        dp1.setSampah(plastik);

        DetailPenjemputan dp2 = new DetailPenjemputan();
        dp2.setId(102L);
        dp2.setPenjemputan(p);
        dp2.setSampah(kardus);

        DetailPenjemputan dp3 = new DetailPenjemputan();
        dp3.setId(103L);
        dp3.setPenjemputan(p);
        dp3.setSampah(kaleng);

        when(penjemputanRepo.findById(12L)).thenReturn(Optional.of(p));
        when(detailRepo.findById(101L)).thenReturn(Optional.of(dp1));
        when(detailRepo.findById(102L)).thenReturn(Optional.of(dp2));
        when(detailRepo.findById(103L)).thenReturn(Optional.of(dp3));
        when(penjemputanRepo.save(any(Penjemputan.class))).thenAnswer(inv -> inv.getArgument(0));
        when(transaksiRepo.save(any(Transaksi.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepo.findByIdForUpdate(11L)).thenReturn(Optional.of(warga));

        var req = new PenjemputanDtos.TimbangRequest(12L, List.of(
                new PenjemputanDtos.TimbangDetail(101L, new BigDecimal("2.0")), // 5000
                new PenjemputanDtos.TimbangDetail(102L, new BigDecimal("3.0")), // 4500
                new PenjemputanDtos.TimbangDetail(103L, new BigDecimal("1.5"))  // 7500
        ));

        Transaksi trx = service.timbangSampah(req);

        assertEquals(0, new BigDecimal("17000.0").compareTo(trx.getTotalHarga()));
        assertEquals(0, new BigDecimal("-16000.0").compareTo(warga.getSaldoDompet()));
        assertEquals(19, warga.getPoinReward());
        verify(detailRepo, times(3)).save(any(DetailPenjemputan.class));
    }

    @Test
    void timbangSampah_exceptionDiTengahLoopMencegahTransaksiDanPotongSaldo() {
        Masyarakat warga = new Masyarakat();
        warga.setId(10L);
        warga.setSaldoDompet(new BigDecimal("5000"));

        Sampah plastik = new Sampah();
        plastik.setId(3L);
        plastik.setHargaPerKg(new BigDecimal("2500"));

        Penjemputan p = new Penjemputan();
        p.setId(13L);
        p.setUser(warga);
        p.setStatus(Penjemputan.PenjemputanStatus.DIPROSES);

        DetailPenjemputan dp1 = new DetailPenjemputan();
        dp1.setId(201L);
        dp1.setPenjemputan(p);
        dp1.setSampah(plastik);

        when(penjemputanRepo.findById(13L)).thenReturn(Optional.of(p));
        lenient().when(detailRepo.findById(201L)).thenReturn(Optional.of(dp1));

        var req = new PenjemputanDtos.TimbangRequest(13L, List.of(
                new PenjemputanDtos.TimbangDetail(201L, new BigDecimal("2.0")),
                new PenjemputanDtos.TimbangDetail(202L, BigDecimal.ZERO)
        ));

        assertThrows(IllegalArgumentException.class, () -> service.timbangSampah(req));
        verify(transaksiRepo, never()).save(any());
        verify(userRepo, never()).save(any());
        verify(dompetService, never()).recordBiaya(any(), any(), any(), any());
        assertEquals(0, new BigDecimal("5000").compareTo(warga.getSaldoDompet()));
    }

    @Test
    void timbangSampah_menolakTagihanGandaJikaSudahSelesai() {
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
    void timbangSampah_menolakDetailKosongAtauNull() {
        Penjemputan p = new Penjemputan();
        p.setId(3L);
        p.setStatus(Penjemputan.PenjemputanStatus.DIPROSES);

        when(penjemputanRepo.findById(3L)).thenReturn(Optional.of(p));

        assertThrows(IllegalArgumentException.class,
                () -> service.timbangSampah(new PenjemputanDtos.TimbangRequest(3L, List.of())));
        assertThrows(IllegalArgumentException.class,
                () -> service.timbangSampah(new PenjemputanDtos.TimbangRequest(3L, null)));
        verify(transaksiRepo, never()).save(any());
    }

    @Test
    void timbangSampah_menolakDetailMilikPenjemputanLain() {
        Penjemputan pTarget = new Penjemputan();
        pTarget.setId(20L);
        pTarget.setStatus(Penjemputan.PenjemputanStatus.DIPROSES);

        Penjemputan pLain = new Penjemputan();
        pLain.setId(99L);

        Sampah plastik = new Sampah();
        plastik.setId(3L);
        plastik.setHargaPerKg(new BigDecimal("2500"));

        DetailPenjemputan dpMilikLain = new DetailPenjemputan();
        dpMilikLain.setId(500L);
        dpMilikLain.setPenjemputan(pLain);
        dpMilikLain.setSampah(plastik);

        when(penjemputanRepo.findById(20L)).thenReturn(Optional.of(pTarget));
        when(detailRepo.findById(500L)).thenReturn(Optional.of(dpMilikLain));

        var req = new PenjemputanDtos.TimbangRequest(20L, List.of(
                new PenjemputanDtos.TimbangDetail(500L, new BigDecimal("3.0"))
        ));

        assertThrows(IllegalArgumentException.class, () -> service.timbangSampah(req));
        verify(transaksiRepo, never()).save(any());
        verify(userRepo, never()).save(any());
    }

    @Test
    void timbangSampah_menolakDetailIdNull() {
        Penjemputan p = new Penjemputan();
        p.setId(21L);
        p.setStatus(Penjemputan.PenjemputanStatus.DIPROSES);

        when(penjemputanRepo.findById(21L)).thenReturn(Optional.of(p));

        var req = new PenjemputanDtos.TimbangRequest(21L, List.of(
                new PenjemputanDtos.TimbangDetail(null, new BigDecimal("2.0"))
        ));

        assertThrows(IllegalArgumentException.class, () -> service.timbangSampah(req));
        verify(detailRepo, never()).findById(any());
        verify(transaksiRepo, never()).save(any());
    }

    @Test
    void timbangSampah_batasMinimumBeratPositifDiterima() {
        Masyarakat warga = new Masyarakat();
        warga.setId(15L);
        warga.setSaldoDompet(BigDecimal.ZERO);
        warga.setPoinReward(0);

        Sampah besi = new Sampah();
        besi.setId(6L);
        besi.setHargaPerKg(new BigDecimal("3000"));

        Penjemputan p = new Penjemputan();
        p.setId(22L);
        p.setUser(warga);
        p.setStatus(Penjemputan.PenjemputanStatus.DIPROSES);

        DetailPenjemputan dp = new DetailPenjemputan();
        dp.setId(220L);
        dp.setPenjemputan(p);
        dp.setSampah(besi);

        when(penjemputanRepo.findById(22L)).thenReturn(Optional.of(p));
        when(detailRepo.findById(220L)).thenReturn(Optional.of(dp));
        when(penjemputanRepo.save(any(Penjemputan.class))).thenAnswer(inv -> inv.getArgument(0));
        when(transaksiRepo.save(any(Transaksi.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepo.findByIdForUpdate(15L)).thenReturn(Optional.of(warga));

        var req = new PenjemputanDtos.TimbangRequest(22L, List.of(
                new PenjemputanDtos.TimbangDetail(220L, new BigDecimal("0.1"))
        ));

        Transaksi trx = service.timbangSampah(req);

        assertEquals(0, new BigDecimal("300.0").compareTo(trx.getTotalHarga()));
        assertEquals(0, new BigDecimal("-300.0").compareTo(warga.getSaldoDompet()));
    }

    @Test
    void createPenjemputan_menolakAlamatKosongDanEstimasiBeratTidakPositif() {
        Masyarakat warga = new Masyarakat();
        warga.setId(10L);
        warga.setNama("Budi");
        lenient().when(userRepo.findById(10L)).thenReturn(Optional.of(warga));

        var reqAlamatKosong = new PenjemputanDtos.CreateRequest(
                LocalDate.of(2026, 12, 18), "09:00-11:00", "   ", "Catatan", null, null, List.of()
        );
        assertThrows(IllegalArgumentException.class, () -> service.createPenjemputan(10L, reqAlamatKosong));

        var reqBeratNegatif = new PenjemputanDtos.CreateRequest(
                LocalDate.of(2026, 12, 18), "09:00-11:00", "Jl. Merdeka 1", "Catatan", null, null,
                List.of(new PenjemputanDtos.DetailRequest(1L, new BigDecimal("-2.5")))
        );
        assertThrows(IllegalArgumentException.class, () -> service.createPenjemputan(10L, reqBeratNegatif));
        verify(penjemputanRepo, never()).save(any());
    }

    @Test
    void batalkanTransaksi_lamaMenarikKembaliSaldoPoinDanStatus() {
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

    @Test
    void batalkanTransaksi_mengembalikanBiayaSetoranBaru() {
        Masyarakat warga = new Masyarakat();
        warga.setId(10L);
        warga.setSaldoDompet(new BigDecimal("-2000"));
        warga.setPoinReward(12);
        Transaksi trx = new Transaksi();
        trx.setTotalHarga(new BigDecimal("12000"));
        trx.setStatus(Transaksi.TransaksiStatus.BERHASIL);
        trx.setDitagih(true);
        Penjemputan p = new Penjemputan();
        p.setId(5L);
        p.setUser(warga);
        p.setStatus(Penjemputan.PenjemputanStatus.SELESAI);
        p.setTransaksi(trx);
        when(penjemputanRepo.findById(5L)).thenReturn(Optional.of(p));
        when(userRepo.findByIdForUpdate(10L)).thenReturn(Optional.of(warga));
        when(penjemputanRepo.save(any(Penjemputan.class))).thenAnswer(inv -> inv.getArgument(0));

        service.batalkanTransaksi(5L, "admin@resik.id");

        assertEquals(0, new BigDecimal("10000").compareTo(warga.getSaldoDompet()));
        assertEquals(0, warga.getPoinReward());
        verify(dompetService).recordKredit(eq(warga), eq(new BigDecimal("12000")), eq(trx), contains("#5"));
        verify(dompetService, never()).recordReversal(any(), any(), any(), any());
    }

    @Test
    void batalkanTransaksi_menolakVoidJikaSaldoKurangDanMencegahDoubleVoid() {
        Masyarakat warga = new Masyarakat();
        warga.setId(10L);
        warga.setSaldoDompet(new BigDecimal("5000"));

        Transaksi trx = new Transaksi();
        trx.setId(51L);
        trx.setTotalHarga(new BigDecimal("12000"));
        trx.setStatus(Transaksi.TransaksiStatus.BERHASIL);

        Penjemputan p = new Penjemputan();
        p.setId(6L);
        p.setUser(warga);
        p.setStatus(Penjemputan.PenjemputanStatus.SELESAI);
        p.setTransaksi(trx);

        when(penjemputanRepo.findById(6L)).thenReturn(Optional.of(p));
        when(userRepo.findByIdForUpdate(10L)).thenReturn(Optional.of(warga));

        assertThrows(IllegalStateException.class, () -> service.batalkanTransaksi(6L, "admin@resik.id"));
        assertEquals(Penjemputan.PenjemputanStatus.SELESAI, p.getStatus());
        assertEquals(0, new BigDecimal("5000").compareTo(warga.getSaldoDompet()));
        verify(transaksiRepo, never()).save(any());

        Penjemputan sudahBatal = new Penjemputan();
        sudahBatal.setId(7L);
        sudahBatal.setStatus(Penjemputan.PenjemputanStatus.DIBATALKAN);
        when(penjemputanRepo.findById(7L)).thenReturn(Optional.of(sudahBatal));

        assertThrows(IllegalStateException.class, () -> service.batalkanTransaksi(7L, "admin@resik.id"));
    }

    @Test
    void updateStatus_menolakStatusNullDanBypassSelesaiTanpaTimbang() {
        assertThrows(IllegalArgumentException.class, () -> service.updateStatus(1L, null));

        Penjemputan p = new Penjemputan();
        p.setId(8L);
        p.setStatus(Penjemputan.PenjemputanStatus.DIPROSES);
        lenient().when(penjemputanRepo.findById(8L)).thenReturn(Optional.of(p));

        assertThrows(IllegalStateException.class,
                () -> service.updateStatus(8L, Penjemputan.PenjemputanStatus.SELESAI));
        verify(penjemputanRepo, never()).save(any());
    }
}
