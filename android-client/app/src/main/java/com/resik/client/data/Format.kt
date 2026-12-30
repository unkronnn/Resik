package com.resik.client.data

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Format Indonesia. Memakai kelas java.text karena aplikasi masih mendukung Android 7. */
object Format {
    val ID = Locale("id", "ID")

    fun rp(v: Double): String = (if (v < 0) "-" else "") + "Rp " + angka(kotlin.math.abs(v))
    fun angka(v: Double): String = NumberFormat.getIntegerInstance(ID).format(Math.round(v))
    fun kg(v: Double): String = NumberFormat.getNumberInstance(ID).apply { maximumFractionDigits = 1 }.format(v) + " kg"

    private fun baca(s: String?, pola: String): Date? =
        s?.takeIf { it.length >= pola.replace("'", "").length }?.let { runCatching { SimpleDateFormat(pola, Locale.US).apply { isLenient = false }.parse(it) }.getOrNull() }

    fun tanggal(iso: String?): String = baca(iso?.take(10), "yyyy-MM-dd")?.let { SimpleDateFormat("EEEE, d MMM yyyy", ID).format(it) } ?: "Belum ditentukan"
    fun pendek(iso: String?): String = baca(iso?.take(10), "yyyy-MM-dd")?.let { SimpleDateFormat("d MMM yyyy", ID).format(it) } ?: "Belum ditentukan"
    fun waktu(iso: String?): String = baca(iso?.take(16), "yyyy-MM-dd'T'HH:mm")?.let { SimpleDateFormat("d MMM, HH.mm", ID).format(it) } ?: ""
    fun jam(s: String?): String = s?.replace(":", ".")?.replace("-", " sampai ") ?: "Jam bebas"

    /** Beberapa hari ke depan sebagai pasangan (yyyy-MM-dd, "Sen 4"). */
    fun hariKeDepan(n: Int): List<Triple<String, String, String>> = (0 until n).map { i ->
        val d = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, i) }.time
        Triple(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(d), if (i == 0) "Hari ini" else SimpleDateFormat("EEE", ID).format(d), SimpleDateFormat("d MMM", ID).format(d))
    }

    val HARI = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")

    fun tambahHari(iso: String, n: Int): String {
        val d = Calendar.getInstance().apply { time = baca(iso, "yyyy-MM-dd") ?: Date(); add(Calendar.DAY_OF_YEAR, n) }.time
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(d)
    }

    fun hariIni(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun selang(minggu: Int): String = if (minggu <= 1) "Tiap minggu" else "Tiap $minggu minggu"

    fun rapi(kode: String?): String = when (kode) {
        null, "" -> ""
        "B3" -> kode
        else -> kode.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
    }

    /** Menerima koma maupun titik sebagai tanda desimal. */
    fun desimal(s: String): Double? = s.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
}
