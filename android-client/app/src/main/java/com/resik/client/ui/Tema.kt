package com.resik.client.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Abu, putih, hitam, dan satu aksen lime. Warna tong hanya dipakai untuk menandai kategori sampah. */
class Palet(
    val gelap: Boolean, val kanvas: Color, val kartu: Color, val kartu2: Color, val garis: Color,
    val teks: Color, val redup: Color, val samar: Color, val aksen: Color, val diAksen: Color, val aksenTeks: Color,
    val bahaya: Color, val peringatan: Color, val info: Color, val berhasil: Color, val hitam: Color,
)

val PaletTerang = Palet(
    false, Color(0xFFE8E8E9), Color(0xFFFFFFFF), Color(0xFFECECED), Color(0xFFDADADC),
    Color(0xFF1C1C1E), Color(0xFF57575C), Color(0xFF6A6A70), Color(0xFF1C1C1E), Color(0xFFFFFFFF), Color(0xFF1C1C1E),
    Color(0xFFBE2B26), Color(0xFF8A5300), Color(0xFF2B5C9E), Color(0xFF2C6E1F), Color(0xFF1C1C1E),
)
val PaletGelap = Palet(
    true, Color(0xFF111112), Color(0xFF1E1E20), Color(0xFF2B2B2E), Color(0xFF38383C),
    Color(0xFFF3F3F4), Color(0xFFB7B7BC), Color(0xFF9C9CA2), Color(0xFFC6F221), Color(0xFF1C1C1E), Color(0xFFC6F221),
    Color(0xFFFF8F89), Color(0xFFF2B65A), Color(0xFF9CC2F5), Color(0xFF9BDC7F), Color(0xFF2B2B2E),
)
val Lime = Color(0xFFC6F221)
val Tinta = Color(0xFF1C1C1E)

val Sudut = RoundedCornerShape(20.dp)
val Pil = RoundedCornerShape(50)
val LocalPalet = staticCompositionLocalOf { PaletTerang }
val P: Palet @Composable get() = LocalPalet.current

fun warnaKategori(k: String?): Color = when (k) {
    "ORGANIK" -> Color(0xFF1F9D45)
    "ANORGANIK" -> Color(0xFFFFC400)
    "B3" -> Color(0xFFD9302C)
    "RESIDU" -> Color(0xFF737D88)
    else -> Color(0xFF1C1C1E)
}

private val HURUF = androidx.compose.material3.Typography().let { t ->
    val nol = 0.sp
    t.copy(bodyLarge = t.bodyLarge.copy(letterSpacing = nol), bodyMedium = t.bodyMedium.copy(letterSpacing = nol), bodySmall = t.bodySmall.copy(letterSpacing = nol), labelLarge = t.labelLarge.copy(letterSpacing = nol), labelMedium = t.labelMedium.copy(letterSpacing = nol))
}

@Composable
fun TemaResik(gelap: Boolean, isi: @Composable () -> Unit) {
    val p = if (gelap) PaletGelap else PaletTerang
    val skema = if (gelap) darkColorScheme(
        primary = p.aksenTeks, onPrimary = Color(0xFF1C1C1E), background = p.kanvas, onBackground = p.teks, surface = p.kartu, onSurface = p.teks,
        surfaceVariant = p.kartu2, onSurfaceVariant = p.redup, outline = p.garis, error = p.bahaya, surfaceTint = p.kartu,
    ) else lightColorScheme(
        primary = p.aksen, onPrimary = Color.White, background = p.kanvas, onBackground = p.teks, surface = p.kartu, onSurface = p.teks,
        surfaceVariant = p.kartu2, onSurfaceVariant = p.redup, outline = p.garis, error = p.bahaya, surfaceTint = p.kartu,
    )
    CompositionLocalProvider(LocalPalet provides p) { MaterialTheme(colorScheme = skema, typography = HURUF, content = isi) }
}
