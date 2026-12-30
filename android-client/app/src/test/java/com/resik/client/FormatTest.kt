package com.resik.client

import com.resik.client.data.Api
import com.resik.client.data.Format
import com.resik.client.data.Notifikasi
import com.resik.client.data.Penjemputan
import com.resik.client.data.RiwayatPdf
import com.resik.client.ui.layar.SOAL
import org.junit.Assert.*
import org.junit.Test

class FormatTest {
    @Test fun `rupiah memakai titik ribuan`() {
        assertEquals("Rp 42.000", Format.rp(42000.0))
        assertEquals("-Rp 9.000", Format.rp(-9000.0))
    }

    @Test fun `desimal menerima koma dan menolak yang bukan angka`() {
        assertEquals(2.5, Format.desimal("2,5")!!, 0.0)
        assertNull(Format.desimal("dua"))
        assertNull(Format.desimal("NaN"))
    }

    @Test fun `tanggal rusak tidak membuat aplikasi jatuh`() {
        assertEquals("Belum ditentukan", Format.pendek(null))
        assertEquals("Belum ditentukan", Format.pendek("2026-13-40"))
        assertEquals("", Format.waktu("x"))
    }

    @Test fun `penjemputan dengan field kosong tetap terbaca`() {
        val p = Api.urai<List<Penjemputan>>("""[{"id":7,"status":"MENUNGGU","detailList":[{"id":1,"estimasiBerat":2.5}]}]""").single()
        assertEquals(2.5, p.berat, 0.0)
        assertFalse(p.selesai)
    }

    @Test fun `notifikasi hp hanya untuk kabar yang belum dibaca dan belum tampil`() {
        val n = listOf(Notifikasi(9, status = "TERKIRIM"), Notifikasi(8, status = "DIBACA"), Notifikasi(7, status = "TERKIRIM"), Notifikasi(5, status = "TERKIRIM"))
        assertEquals(listOf(7L, 9L), KabarHp.yangBaru(n, 5).map { it.id })
        assertTrue(KabarHp.yangBaru(n, 9).isEmpty())
    }

    @Test fun `laporan hanya memuat setoran selesai pada periodenya`() {
        val d = listOf(Penjemputan(1, tanggalJemput = "2026-12-02", status = "SELESAI"), Penjemputan(2, tanggalJemput = "2026-12-20", status = "SELESAI"),
            Penjemputan(3, tanggalJemput = "2026-12-21", status = "MENUNGGU"), Penjemputan(4, tanggalJemput = "2026-01-05", status = "SELESAI"), Penjemputan(5, tanggalJemput = "2025-12-05", status = "SELESAI"))
        assertEquals(listOf(2L, 1L), RiwayatPdf.saring(d, "BULAN", "2026-12-30").map { it.id })
        assertEquals(3, RiwayatPdf.saring(d, "TAHUN", "2026-12-30").size)
        assertEquals(4, RiwayatPdf.saring(d, "SEMUA", "2026-12-30").size)
    }

    @Test fun `tambah hari melewati pergantian tahun`() = assertEquals("2027-01-06", Format.tambahHari("2026-12-30", 7))

    @Test fun `setiap soal kuis punya kategori yang sah`() {
        assertTrue(SOAL.size >= 10 && SOAL.all { it.kategori in 0..3 })
    }
}
