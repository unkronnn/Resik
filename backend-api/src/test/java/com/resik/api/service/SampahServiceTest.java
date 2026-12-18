package com.resik.api.service;

import com.resik.api.entity.Sampah;
import com.resik.api.repository.SampahRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SampahServiceTest {

    @Mock private SampahRepository sampahRepo;
    @Mock private AuditLogService auditLogService;

    private SampahService service;

    @BeforeEach
    void setUp() {
        service = new SampahService(sampahRepo, auditLogService);
    }

    @Test
    void create_berhasilSimpanSampahValidDanCatatAudit() {
        Sampah req = new Sampah();
        req.setNama("Botol PET Bening");
        req.setKategori("ANORGANIK");
        req.setHargaPerKg(new BigDecimal("3500"));

        when(sampahRepo.save(any(Sampah.class))).thenAnswer(inv -> {
            Sampah s = inv.getArgument(0);
            s.setId(1L);
            return s;
        });

        Sampah saved = service.create(req);

        assertEquals(1L, saved.getId());
        assertEquals("ANORGANIK", saved.getKategori());
        assertEquals(Boolean.TRUE, saved.getIsActive());
        verify(auditLogService).record(eq("Admin"), eq("CREATE_SAMPAH"), contains("Botol PET Bening"));
    }

    @Test
    void create_menolakPayloadNullAtauNamaKosong() {
        assertThrows(IllegalArgumentException.class, () -> service.create(null));

        Sampah kosong = new Sampah();
        kosong.setNama("   ");
        kosong.setKategori("ORGANIK");
        kosong.setHargaPerKg(new BigDecimal("1000"));
        assertThrows(IllegalArgumentException.class, () -> service.create(kosong));
        verify(sampahRepo, never()).save(any());
    }

    @Test
    void create_menolakKategoriTidakValid() {
        Sampah invalidKat = new Sampah();
        invalidKat.setNama("Ban Bekas");
        invalidKat.setKategori("LAINNYA_INVALID");
        invalidKat.setHargaPerKg(new BigDecimal("1500"));

        assertThrows(IllegalArgumentException.class, () -> service.create(invalidKat));
        verify(sampahRepo, never()).save(any());
    }

    @Test
    void create_menolakHargaNegatifDanMenerimaBatasNol() {
        Sampah negatif = new Sampah();
        negatif.setNama("Residu");
        negatif.setKategori("RESIDU");
        negatif.setHargaPerKg(new BigDecimal("-1"));
        assertThrows(IllegalArgumentException.class, () -> service.create(negatif));

        Sampah nol = new Sampah();
        nol.setNama("Residu Umum");
        nol.setKategori("RESIDU");
        nol.setHargaPerKg(BigDecimal.ZERO);
        when(sampahRepo.save(any(Sampah.class))).thenAnswer(inv -> inv.getArgument(0));

        Sampah saved = service.create(nol);
        assertEquals(0, BigDecimal.ZERO.compareTo(saved.getHargaPerKg()));
    }

    @Test
    void delete_menolakJikaIdTidakDitemukan() {
        when(sampahRepo.existsById(999L)).thenReturn(false);

        assertThrows(IllegalArgumentException.class, () -> service.delete(999L));
        verify(sampahRepo, never()).deleteById(any());
    }

    @Test
    void update_berhasilPerbaruiDataExisting() {
        Sampah existing = new Sampah();
        existing.setId(5L);
        existing.setNama("Kardus");
        existing.setKategori("ANORGANIK");
        existing.setHargaPerKg(new BigDecimal("1500"));

        Sampah req = new Sampah();
        req.setNama("Kardus Tebal");
        req.setKategori("anorganik");
        req.setHargaPerKg(new BigDecimal("2000"));

        when(sampahRepo.findById(5L)).thenReturn(Optional.of(existing));
        when(sampahRepo.save(any(Sampah.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<Sampah> updated = service.update(5L, req);

        assertTrue(updated.isPresent());
        assertEquals("Kardus Tebal", updated.get().getNama());
        assertEquals("ANORGANIK", updated.get().getKategori());
        assertEquals(0, new BigDecimal("2000").compareTo(updated.get().getHargaPerKg()));
    }
}
