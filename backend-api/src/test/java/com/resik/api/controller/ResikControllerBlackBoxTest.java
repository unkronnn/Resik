package com.resik.api.controller;

import com.resik.api.config.GlobalExceptionHandler;
import com.resik.api.service.AuthService;
import com.resik.api.service.DompetService;
import com.resik.api.service.LaporanService;
import com.resik.api.service.PenjemputanService;
import com.resik.api.service.SampahService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class ResikControllerBlackBoxTest {

    @Mock private PenjemputanService penjemputanService;
    @Mock private DompetService dompetService;
    @Mock private SampahService sampahService;
    @Mock private LaporanService laporanService;
    @Mock private AuthService authService;
    @Mock private com.resik.api.service.AkunService akunService;
    @Mock private com.resik.api.service.BerkasService berkasService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new PenjemputanController(penjemputanService, berkasService),
                        new DompetController(dompetService, null, null, null, new com.resik.api.security.PembatasPercobaan()),
                        new SampahController(sampahService),
                        new LaporanController(laporanService),
                        new AuthController(authService, akunService, new com.resik.api.security.PembatasPercobaan(), new com.resik.api.service.AkunGoogle("", "http://localhost"))
                )
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void malformedJsonBody_tidakCrashDanKembalikan400Json() throws Exception {
        mockMvc.perform(post("/api/sampah")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nama\":\"Plastik\",\"hargaPerKg\":\"bukan-angka\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("GAGAL"))
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void formatTanggalSalahDiLaporan_tidakCrashDanKembalikan400Json() throws Exception {
        mockMvc.perform(get("/api/laporan/ringkasan")
                        .param("startDate", "31-10-2026")
                        .param("endDate", "2026-10-20"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("GAGAL"))
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void topupNominalBukanAngka_tidakCrashDanKembalikan400Json() throws Exception {
        mockMvc.perform(put("/api/dompet/topup/7")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jumlah\":\"lima puluh ribu\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("GAGAL"))
                .andExpect(jsonPath("$.error").value("Format nominal tidak valid. Gunakan angka yang benar."));
    }

    @Test
    void statusPenjemputanTidakValidDanPathIdBukanAngka_tidakCrashDanKembalikan400Json() throws Exception {
        mockMvc.perform(put("/api/penjemputan/5/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"STATUS_NGACO\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("GAGAL"));

        mockMvc.perform(get("/api/sampah/bukan-id"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("GAGAL"));
    }

    @Test
    void tarikSaldoKosongDanVoidKonflik_kembalikanStatusHttpSesuaiTanpa500() throws Exception {
        when(dompetService.tarik(any(), any(), any()))
                .thenThrow(new IllegalArgumentException("Jumlah transaksi harus lebih besar dari 0"));
        when(penjemputanService.batalkanTransaksi(any(), any()))
                .thenThrow(new IllegalStateException("Void ditolak: saldo masyarakat kurang"));

        var auth = new UsernamePasswordAuthenticationToken(7L, "warga@resik.id", List.of());

        mockMvc.perform(put("/api/dompet/tarik")
                        .principal(auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jumlah\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("GAGAL"));

        mockMvc.perform(post("/api/penjemputan/5/void").principal(auth))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value("GAGAL"));
    }

    @Test
    void laporanPeriodeTerbalik_kembalikan400Json() throws Exception {
        when(laporanService.getRingkasanPeriode(LocalDate.of(2026, 10, 25), LocalDate.of(2026, 10, 20)))
                .thenThrow(new IllegalArgumentException("Tanggal mulai tidak boleh lebih besar dari tanggal akhir."));

        mockMvc.perform(get("/api/laporan/ringkasan")
                        .param("startDate", "2026-10-25")
                        .param("endDate", "2026-10-20"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("GAGAL"))
                .andExpect(jsonPath("$.error").value("Tanggal mulai tidak boleh lebih besar dari tanggal akhir."));
    }
}
