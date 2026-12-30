package com.resik.client.data

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.io.OutputStream

/** Riwayat setoran sebagai PDF A4, dibuat di perangkat tanpa mengirim data ke mana pun. */
object RiwayatPdf {
    private const val LEBAR = 595
    private const val TINGGI = 842
    private const val TEPI = 40f

    /** @param periode BULAN, TAHUN, atau SEMUA, dihitung dari [hariIni] (yyyy-MM-dd). */
    fun saring(semua: List<Penjemputan>, periode: String, hariIni: String): List<Penjemputan> {
        val awalan = when (periode) { "BULAN" -> hariIni.take(7); "TAHUN" -> hariIni.take(4); else -> "" }
        return semua.filter { it.status == "SELESAI" && it.tanggalJemput.orEmpty().startsWith(awalan) }.sortedByDescending { it.tanggalJemput }
    }

    fun tulis(keluaran: OutputStream, nama: String, periode: String, data: List<Penjemputan>) {
        val pdf = PdfDocument()
        try {
            var hal: PdfDocument.Page? = null
            susun(nama, periode, data, { n -> pdf.startPage(PdfDocument.PageInfo.Builder(LEBAR, TINGGI, n).create()).also { hal = it }.canvas }) { pdf.finishPage(hal) }
            pdf.writeTo(keluaran)
        } finally {
            pdf.close()
        }
    }

    /** Menata isi ke halaman demi halaman; [buka] memberi kanvas kosong untuk halaman bernomor itu. */
    fun susun(nama: String, periode: String, data: List<Penjemputan>, buka: (Int) -> Canvas, selesai: () -> Unit) {
        val tebal = kuas(10f, true); val biasa = kuas(10f, false); val redup = kuas(9f, false).apply { color = 0xFF6B6B70.toInt() }
        val garis = Paint().apply { color = 0xFFDADADD.toInt(); strokeWidth = 0.8f }
        var nomor = 0
        var hal: Canvas? = null
        var y = 0f

        fun kepalaTabel(k: Canvas) {
            k.drawText("Tanggal", TEPI, y, tebal); k.drawText("Isi setoran", 140f, y, tebal)
            kanan(k, "Berat", 445f, y, tebal); kanan(k, "Biaya", LEBAR - TEPI, y, tebal)
            y += 8f; k.drawLine(TEPI, y, LEBAR - TEPI, y, garis); y += 16f
        }
        fun tutup() { hal?.let { kanan(it, "Halaman $nomor", LEBAR - TEPI, TINGGI - 26f, redup); selesai() }; hal = null }
        fun baru(): Canvas {
            tutup()
            nomor++
            return buka(nomor).also { hal = it; y = 56f }
        }

        var k = baru()
        k.drawText("Riwayat setoran Resik", TEPI, y, kuas(20f, true)); y += 22f
        k.drawText("$nama, $periode", TEPI, y, kuas(12f, false)); y += 16f
        k.drawText("Dibuat ${Format.pendek(Format.hariIni())}", TEPI, y, redup); y += 30f
        listOf("Setoran" to "${data.size}", "Berat" to Format.kg(data.sumOf { it.berat }), "Biaya" to Format.rp(data.sumOf { it.biaya })).forEachIndexed { i, (l, v) ->
            val x = TEPI + i * 172f
            k.drawText(l, x, y, redup); k.drawText(v, x, y + 20f, kuas(15f, true))
        }
        y += 56f
        kepalaTabel(k)
        for (p in data) {
            val isi = p.detailList.orEmpty().filter { (it.beratAktual ?: 0.0) > 0 }.joinToString(", ") { "${it.sampah?.nama.orEmpty()} ${Format.kg(it.beratAktual ?: 0.0)}" }.ifEmpty { "Tidak dirinci" }
            val kolom = StaticLayout.Builder.obtain(isi, 0, isi.length, biasa, 245).setAlignment(Layout.Alignment.ALIGN_NORMAL).build()
            if (y + kolom.height > TINGGI - 60f) { k = baru(); kepalaTabel(k) }
            k.drawText(Format.pendek(p.tanggalJemput), TEPI, y, biasa)
            k.save(); k.translate(140f, y - 10f); kolom.draw(k); k.restore()
            kanan(k, Format.kg(p.berat), 445f, y, biasa); kanan(k, Format.rp(p.biaya), LEBAR - TEPI, y, biasa)
            y += maxOf(14f, kolom.height.toFloat()) + 4f
            k.drawLine(TEPI, y - 6f, LEBAR - TEPI, y - 6f, garis); y += 10f
        }
        tutup()
    }

    private fun kuas(ukuran: Float, tebal: Boolean) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = ukuran; color = 0xFF1C1C1E.toInt(); typeface = Typeface.create(Typeface.SANS_SERIF, if (tebal) Typeface.BOLD else Typeface.NORMAL)
    }

    private fun kanan(k: Canvas, t: String, x: Float, y: Float, p: Paint) = k.drawText(t, x - p.measureText(t), y, p)
}
