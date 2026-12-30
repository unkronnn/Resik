package com.resik.client.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.floor

/** Deretan batang yang berdiri bergiliran dari kiri sampai nilainya tercapai. */
@Composable
fun Kemajuan(nilai: Float, modifier: Modifier = Modifier, warna: Color = P.aksen, tinggi: Dp = 12.dp, tunda: Int = 0, jalur: Color = P.garis) {
    val tujuan = nilai.coerceIn(0f, 1f)
    val isi = remember { Animatable(0f) }
    LaunchedEffect(tujuan) {
        if (isi.value == 0f && tunda > 0) kotlinx.coroutines.delay(tunda.toLong())
        isi.animateTo(tujuan, tween((250 + 900 * abs(tujuan - isi.value)).toInt(), easing = LinearEasing))
    }
    Canvas(modifier.fillMaxWidth().height(tinggi).semantics { progressBarRangeInfo = ProgressBarRangeInfo(tujuan, 0f..1f) }) {
        val sela = 3.dp.toPx()
        val l0 = 5.dp.toPx()
        val n = floor((size.width + sela) / (l0 + sela)).toInt().coerceAtLeast(1)
        val l = (size.width - sela * (n - 1)) / n
        val penuh = kotlin.math.round(tujuan * n).toInt()
        repeat(n) { i ->
            val x = i * (l + sela)
            drawRoundRect(jalur, Offset(x, 0f), Size(l, size.height), CornerRadius(l / 2))
            val maju = if (isi.value >= tujuan) 1f else ((isi.value * n - i) / 5f).coerceIn(0f, 1f)
            if (i < penuh && maju > 0f) { val h = size.height * maju; drawRoundRect(warna, Offset(x, size.height - h), Size(l, h), CornerRadius(l / 2)) }
        }
    }
}
/** Bagian tiap kategori dalam satu setoran, disusun dari kiri. */
@Composable
fun Komposisi(bagian: List<Pair<Color, Double>>, modifier: Modifier = Modifier) {
    val maju = remember { Animatable(0f) }
    LaunchedEffect(Unit) { maju.animateTo(1f, tween(520, easing = FastOutSlowInEasing)) }
    Canvas(modifier.fillMaxWidth().height(8.dp)) {
        val total = bagian.sumOf { it.second }.coerceAtLeast(0.01)
        var x = 0f
        bagian.forEach { (w, n) ->
            val l = (n / total).toFloat() * size.width * maju.value
            drawRoundRect(w, Offset(x, 0f), Size((l - 3.dp.toPx()).coerceAtLeast(1f), size.height), CornerRadius(3.dp.toPx()))
            x += l
        }
    }
}