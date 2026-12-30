package com.resik.api.service;

import com.resik.api.entity.DompetDigital;
import com.resik.api.entity.DompetTransaksi;
import com.resik.api.entity.Masyarakat;
import com.resik.api.repository.DompetDigitalRepository;
import com.resik.api.repository.DompetTransaksiRepository;
import com.resik.api.repository.NotifikasiRepository;
import com.resik.api.repository.PengaturanRepository;
import com.resik.api.repository.TransaksiRepository;
import com.resik.api.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DompetServiceTest {

    @Mock private UserRepository userRepo;
    @Mock private DompetDigitalRepository dompetRepo;
    @Mock private DompetTransaksiRepository dompetTrxRepo;
    @Mock private TransaksiRepository transaksiRepo;
    @Mock private NotifikasiRepository notifRepo;
    @Mock private PengaturanRepository pengaturanRepo;
    @Mock private AuditLogService auditLogService;

    private DompetService service;

    @BeforeEach
    void setUp() {
        service = new DompetService(userRepo, dompetRepo, dompetTrxRepo, transaksiRepo, notifRepo, pengaturanRepo, auditLogService);
    }

    @Test
    void tarikSaldo_berhasilMengurangiSaldoDanCatatDebitLedger() {
        Masyarakat warga = new Masyarakat();
        warga.setId(7L);
        warga.setNama("Rina");
        warga.setSaldoDompet(new BigDecimal("50000"));

        DompetDigital dompet = new DompetDigital();
        dompet.setId(1L);
        dompet.setUser(warga);
        dompet.setSaldo(new BigDecimal("50000"));

        when(userRepo.findByIdForUpdate(7L)).thenReturn(Optional.of(warga));
        when(dompetRepo.findByUserIdForUpdate(7L)).thenReturn(Optional.of(dompet));

        Map<String, Object> res = service.tarik(7L, new BigDecimal("20000"), "BCA 123456");

        assertEquals("BERHASIL", res.get("status"));
        assertEquals(0, new BigDecimal("30000").compareTo((BigDecimal) res.get("saldoBaru")));
        assertEquals(0, new BigDecimal("30000").compareTo(warga.getSaldoDompet()));
        assertEquals(0, new BigDecimal("30000").compareTo(dompet.getSaldo()));
        verify(dompetTrxRepo).save(any(DompetTransaksi.class));
    }

    @Test
    void tarikSaldo_ditolakJikaSaldoKurang() {
        Masyarakat warga = new Masyarakat();
        warga.setId(7L);
        warga.setSaldoDompet(new BigDecimal("10000"));
        when(userRepo.findByIdForUpdate(7L)).thenReturn(Optional.of(warga));

        assertThrows(IllegalStateException.class, () -> service.tarik(7L, new BigDecimal("25000"), "BCA"));
        verify(userRepo, never()).save(any());
        verify(dompetTrxRepo, never()).save(any());
    }

    @Test
    void tarikSaldo_ditolakJikaJumlahNegatifAtauNol() {
        assertThrows(IllegalArgumentException.class, () -> service.tarik(7L, new BigDecimal("-5000"), "BCA"));
        assertThrows(IllegalArgumentException.class, () -> service.tarik(7L, BigDecimal.ZERO, "BCA"));
        assertThrows(IllegalArgumentException.class, () -> service.tarik(7L, null, "BCA"));
        verifyNoInteractions(userRepo, dompetRepo, dompetTrxRepo);
    }

    @Test
    void tarikSaldo_batasTepatSeluruhSaldoMenjadiNol() {
        Masyarakat warga = new Masyarakat();
        warga.setId(8L);
        warga.setNama("Dedi");
        warga.setSaldoDompet(new BigDecimal("15000"));

        DompetDigital dompet = new DompetDigital();
        dompet.setId(2L);
        dompet.setUser(warga);
        dompet.setSaldo(new BigDecimal("15000"));

        when(userRepo.findByIdForUpdate(8L)).thenReturn(Optional.of(warga));
        when(dompetRepo.findByUserIdForUpdate(8L)).thenReturn(Optional.of(dompet));

        Map<String, Object> res = service.tarik(8L, new BigDecimal("15000"), "Mandiri");

        assertEquals("BERHASIL", res.get("status"));
        assertEquals(0, BigDecimal.ZERO.compareTo((BigDecimal) res.get("saldoBaru")));
        assertEquals(0, BigDecimal.ZERO.compareTo(warga.getSaldoDompet()));
        verify(dompetTrxRepo).save(any(DompetTransaksi.class));
    }

    @Test
    void topupSaldo_berhasilDanMenolakJumlahTidakPositif() {
        assertThrows(IllegalArgumentException.class, () -> service.topup(9L, BigDecimal.ZERO, "Test"));
        assertThrows(IllegalArgumentException.class, () -> service.topup(9L, new BigDecimal("-1000"), "Test"));
        assertThrows(IllegalArgumentException.class, () -> service.topup(9L, null, "Test"));

        Masyarakat warga = new Masyarakat();
        warga.setId(9L);
        warga.setNama("Lina");
        warga.setSaldoDompet(new BigDecimal("5000"));

        DompetDigital dompet = new DompetDigital();
        dompet.setId(3L);
        dompet.setUser(warga);
        dompet.setSaldo(new BigDecimal("5000"));

        when(userRepo.findByIdForUpdate(9L)).thenReturn(Optional.of(warga));
        when(dompetRepo.findByUserIdForUpdate(9L)).thenReturn(Optional.of(dompet));

        Map<String, Object> res = service.topup(9L, new BigDecimal("25000"), "Bonus");
        assertEquals("BERHASIL", res.get("status"));
        assertEquals(0, new BigDecimal("30000").compareTo((BigDecimal) res.get("saldoBaru")));
        verify(dompetTrxRepo).save(any(DompetTransaksi.class));
    }
}
