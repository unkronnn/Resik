package com.resik.client.ui

import androidx.compose.ui.graphics.drawscope.clipPath
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val KATEGORI = listOf("ORGANIK", "ANORGANIK", "B3", "RESIDU")
val NAMA_KATEGORI = listOf("Organik", "Anorganik", "B3", "Residu")

/** Mengikuti setelan "hapus animasi" di perangkat. */
@Composable
fun gerakMati(): Boolean {
    val c = LocalContext.current
    return remember { Settings.Global.getFloat(c.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}

/** Sampah berjatuhan dan selalu masuk ke tempat yang benar. */
@Composable
fun Pemilahan(modifier: Modifier) {
    val diam = gerakMati()
    var t by remember { mutableFloatStateOf(1.35f) }
    if (!diam) LaunchedEffect(Unit) { val awal = withFrameNanos { it }; while (true) withFrameNanos { t = 1.35f + (it - awal) / 1e9f } }
    val ukur = rememberTextMeasurer()
    Canvas(modifier) {
        val kolom = size.width / 4
        val lebar = kolom * 0.84f
        val tinggi = lebar * 1.0f
        val atas = size.height - tinggi
        repeat(6) { i ->
            val putaran = t / 3.6f + i / 6f
            val ke = putaran.toInt()
            val f = putaran - ke
            val kat = Math.floorMod(i * 3 + ke * 5 + ke / 4, 4)
            val tujuan = kolom * kat + kolom / 2
            val mulai = size.width * (0.2f + 0.6f * ((i * 37 + ke * 17) % 100) / 100f)
            val y = -0.1f * size.height + f * f * (atas + tinggi * 0.35f + 0.1f * size.height)
            val g = ((f - 0.25f) / 0.6f).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
            rotate(f * 300f * (if (i % 2 == 0) 1 else -1) + i * 40, Offset(mulai + (tujuan - mulai) * g, y)) {
                benda(kat, i, Offset(mulai + (tujuan - mulai) * g, y), lebar * 0.2f)
            }
        }
        repeat(4) { k -> tempat(k, kolom * k + (kolom - lebar) / 2, atas, lebar, tinggi, ukur) }
    }
}

fun DrawScope.tempat(k: Int, x: Float, y: Float, w: Float, h: Float, ukur: TextMeasurer, buka: Float = 0f) {
    val warna = warnaKategori(KATEGORI[k])
    val badan = Path().apply {
        moveTo(x + w * 0.05f, y + h * 0.13f); lineTo(x + w * 0.95f, y + h * 0.13f)
        lineTo(x + w * 0.85f, y + h); lineTo(x + w * 0.15f, y + h); close()
    }
    drawPath(badan, warna)
    rotate(-34f * buka, Offset(x, y + h * 0.13f)) { drawRoundRect(lerp(warna, Color.White, 0.22f), Offset(x, y), Size(w, h * 0.14f), CornerRadius(h * 0.05f)) }
    val teks = ukur.measure(NAMA_KATEGORI[k], TextStyle(color = if (k == 1) Color(0xFF2C2103) else Color.White, fontSize = (w * 0.155f / density / fontScale).sp, fontWeight = FontWeight.SemiBold))
    drawText(teks, topLeft = Offset(x + (w - teks.size.width) / 2, y + h * 0.56f - teks.size.height / 2))
}

fun DrawScope.benda(kat: Int, ragam: Int, p: Offset, r: Float) {
    val dasar = warnaKategori(KATEGORI.getOrNull(kat))
    val terang = lerp(dasar, Color.White, 0.3f)
    val gelap = lerp(dasar, Color.Black, 0.25f)
    when (kat) {
        0 -> { // daun
            drawPath(Path().apply { moveTo(p.x, p.y - r); quadraticBezierTo(p.x + r * 1.1f, p.y, p.x, p.y + r); quadraticBezierTo(p.x - r * 1.1f, p.y, p.x, p.y - r); close() }, terang)
            drawLine(gelap, Offset(p.x, p.y - r * 0.7f), Offset(p.x, p.y + r * 1.25f), r * 0.13f)
        }
        1 -> if (ragam % 2 == 0) { // botol
            drawRoundRect(terang, Offset(p.x - r * 0.42f, p.y - r * 0.5f), Size(r * 0.84f, r * 1.5f), CornerRadius(r * 0.2f))
            drawRect(terang, Offset(p.x - r * 0.17f, p.y - r), Size(r * 0.34f, r * 0.6f))
            drawRect(Color.White.copy(alpha = 0.85f), Offset(p.x - r * 0.42f, p.y), Size(r * 0.84f, r * 0.42f))
        } else { // kaleng
            drawRoundRect(terang, Offset(p.x - r * 0.5f, p.y - r * 0.75f), Size(r, r * 1.5f), CornerRadius(r * 0.18f))
            drawRect(gelap, Offset(p.x - r * 0.5f, p.y - r * 0.15f), Size(r, r * 0.35f))
        }
        2 -> { // baterai
            drawRect(terang, Offset(p.x - r * 0.18f, p.y - r), Size(r * 0.36f, r * 0.25f))
            drawRoundRect(terang, Offset(p.x - r * 0.42f, p.y - r * 0.8f), Size(r * 0.84f, r * 1.7f), CornerRadius(r * 0.14f))
            drawRect(gelap, Offset(p.x - r * 0.42f, p.y + r * 0.1f), Size(r * 0.84f, r * 0.65f))
        }
        -1 -> { // kantong netral untuk kuis, supaya tidak membocorkan jawabannya
            drawPath(Path().apply {
                moveTo(p.x - r * 0.22f, p.y - r * 0.55f)
                cubicTo(p.x - r * 1.25f, p.y + r * 0.1f, p.x - r * 0.95f, p.y + r, p.x, p.y + r)
                cubicTo(p.x + r * 0.95f, p.y + r, p.x + r * 1.25f, p.y + r * 0.1f, p.x + r * 0.22f, p.y - r * 0.55f); close()
            }, dasar)
            drawPath(Path().apply { moveTo(p.x, p.y - r * 0.6f); lineTo(p.x - r * 0.5f, p.y - r); lineTo(p.x + r * 0.5f, p.y - r); close() }, terang)
            drawRoundRect(gelap, Offset(p.x - r * 0.3f, p.y - r * 0.66f), Size(r * 0.6f, r * 0.18f), CornerRadius(r * 0.09f))
        }
        else -> { // tisu kusut
            drawCircle(terang, r * 0.62f, p)
            drawCircle(lerp(dasar, Color.White, 0.5f), r * 0.4f, Offset(p.x + r * 0.3f, p.y - r * 0.25f))
            drawCircle(gelap, r * 0.2f, Offset(p.x - r * 0.25f, p.y + r * 0.2f))
        }
    }
}

/** Tong mungil penanda kategori; [isi] 0 kosong sampai 1 penuh. */
fun DrawScope.tongKecil(warna: Color, isi: Float) {
    val t = 1.6f * density
    val badan = Path().apply { moveTo(t, size.height * 0.26f); lineTo(size.width - t, size.height * 0.26f); lineTo(size.width * 0.84f, size.height - t / 2); lineTo(size.width * 0.16f, size.height - t / 2); close() }
    drawRoundRect(warna, size = Size(size.width, size.height * 0.16f), cornerRadius = CornerRadius(t))
    if (isi < 1f) drawPath(badan, warna, style = androidx.compose.ui.graphics.drawscope.Stroke(t))
    clipPath(badan) { drawRect(warna, Offset(0f, size.height * (1 - 0.8f * isi)), size) }
}

/** Truk Resik tampak samping, menghadap kanan. [x] tepi kiri, [dasar] permukaan jalan, [h] tinggi truk. */
fun DrawScope.truk(x: Float, dasar: Float, h: Float, boks: Color, kabin: Color, putar: Float, ukur: TextMeasurer? = null) {
    val roda = h * 0.15f
    val y = dasar - h
    val bawah = dasar - roda * 0.9f
    drawRoundRect(boks, Offset(x, y), Size(h * 1.42f, bawah - y - h * 0.05f), CornerRadius(h * 0.06f))
    drawRect(lerp(boks, Color.Black, 0.28f), Offset(x, bawah - h * 0.13f), Size(h * 1.42f, h * 0.08f))
    drawPath(Path().apply {
        moveTo(x + h * 1.48f, bawah - h * 0.05f); lineTo(x + h * 1.48f, y + h * 0.2f); lineTo(x + h * 1.8f, y + h * 0.2f)
        quadraticBezierTo(x + h * 1.9f, y + h * 0.2f, x + h * 1.95f, y + h * 0.34f); lineTo(x + h * 2.03f, y + h * 0.54f)
        lineTo(x + h * 2.1f, y + h * 0.6f); lineTo(x + h * 2.1f, bawah - h * 0.05f); close()
    }, kabin)
    drawPath(Path().apply { moveTo(x + h * 1.63f, y + h * 0.29f); lineTo(x + h * 1.8f, y + h * 0.29f); lineTo(x + h * 1.92f, y + h * 0.53f); lineTo(x + h * 1.63f, y + h * 0.53f); close() }, Color(0xFF39393D))
    drawRect(Color(0xFF77777D), Offset(x + h * 0.04f, bawah - h * 0.05f), Size(h * 2.04f, h * 0.05f))
    listOf(0.32f, 0.68f, 1.76f).forEach { k ->
        val p = Offset(x + h * k, dasar - roda)
        drawCircle(Color(0xFF0C0C0D), roda, p); drawCircle(Color(0xFFB9B9BE), roda * 0.5f, p)
        rotate(putar, p) { drawLine(Color(0xFF3B3B3F), Offset(p.x - roda * 0.45f, p.y), Offset(p.x + roda * 0.45f, p.y), roda * 0.16f) }
    }
    if (ukur != null) {
        val t = ukur.measure("Resik", TextStyle(color = Color(0xFF1C1C1E), fontSize = (h * 0.34f / density / fontScale).sp, fontWeight = FontWeight.Bold))
        drawText(t, topLeft = Offset(x + (h * 1.42f - t.size.width) / 2, y + (h * 0.72f - t.size.height) / 2))
    }
}