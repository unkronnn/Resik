package com.resik.client.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/** Tumpukan layar. Tiap entri "nomor|rute" supaya membuka layar yang sama dua kali tidak berbagi isi formulir. */
class Navigasi(awal: List<String>) {
    val tumpukan = mutableStateListOf<String>().apply { addAll(awal) }
    private var nomor by mutableIntStateOf(awal.maxOfOrNull { it.substringBefore('|').toInt() } ?: 0)

    enum class Gerak { MASUK, KEMBALI, TAB }

    var gerak by mutableStateOf(Gerak.TAB)
        private set
    val puncak get() = tumpukan.last()

    fun buka(rute: String) { gerak = Gerak.MASUK; tumpukan.add("${++nomor}|$rute") }
    fun tab(rute: String) { gerak = Gerak.TAB; tumpukan.clear(); tumpukan.add("0|$rute") }

    /** Mengganti layar teratas, dipakai setelah formulir selesai supaya tombol kembali tidak membukanya lagi. */
    fun ganti(rute: String) { gerak = Gerak.MASUK; tumpukan.add("${++nomor}|$rute"); tumpukan.removeAt(tumpukan.size - 2) }
    fun kembali() { if (tumpukan.size > 1) { gerak = Gerak.KEMBALI; tumpukan.removeAt(tumpukan.size - 1) } }
}

val LocalNav = staticCompositionLocalOf<Navigasi> { error("Navigasi belum dipasang") }

@Composable
fun rememberNavigasi(kunci: Any?, awal: String): Navigasi = rememberSaveable(
    kunci, saver = listSaver<Navigasi, String>(save = { it.tumpukan.toList() }, restore = { Navigasi(it) }),
) { Navigasi(awal.split('>').mapIndexed { i, r -> "$i|$r" }) }
