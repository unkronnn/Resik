package com.resik.client

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.resik.client.data.Api
import com.resik.client.data.Notifikasi
import com.resik.client.data.Sesi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Pemberitahuan di layar HP. Aplikasi memeriksa server sekitar tiap 15 menit lewat penjadwal Android,
 * jadi tidak perlu Firebase. Kabar bisa terlambat saat HP lama diam karena Android menghemat baterai.
 */
object KabarHp {
    const val BUKA = "buka_pemberitahuan"
    private const val SALURAN = "kabar"
    private const val TUGAS = 71
    private const val MAKS_TAMPIL = 5

    private fun catatan(c: Context) = c.getSharedPreferences("resik_kabar", Context.MODE_PRIVATE)

    fun pasang(c: Context) {
        if (Build.VERSION.SDK_INT >= 26) c.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(SALURAN, "Penjemputan dan saldo", NotificationManager.IMPORTANCE_DEFAULT))
        val s = c.getSystemService(JobScheduler::class.java)
        if (s.allPendingJobs.any { it.id == TUGAS }) return
        s.schedule(JobInfo.Builder(TUGAS, ComponentName(c, KabarJob::class.java))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(15 * 60 * 1000L).setPersisted(true).build())
    }

    fun lepas(c: Context) {
        c.getSystemService(JobScheduler::class.java).cancel(TUGAS)
        NotificationManagerCompat.from(c).cancelAll()
        catatan(c).edit().clear().apply()
    }

    fun diizinkan(c: Context) = NotificationManagerCompat.from(c).areNotificationsEnabled()

    /** Yang belum dibaca dan belum pernah ditampilkan, dari yang paling lama. */
    fun yangBaru(semua: List<Notifikasi>, terakhir: Long): List<Notifikasi> =
        semua.filter { it.status != "DIBACA" && it.id > terakhir }.sortedBy { it.id }.takeLast(MAKS_TAMPIL)

    @SuppressLint("MissingPermission")
    suspend fun periksa(c: Context) {
        val semua = Api.ambil<List<Notifikasi>>("/notifikasi")
        val puncak = semua.maxOfOrNull { it.id } ?: 0
        val terakhir = catatan(c).getLong("terakhir", -1)
        catatan(c).edit().putLong("terakhir", maxOf(puncak, terakhir)).apply()
        // Pemeriksaan pertama setelah masuk hanya mencatat posisi, supaya kabar lama tidak berbunyi sekaligus.
        if (terakhir < 0 || !diizinkan(c)) return
        val buka = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java).putExtra(BUKA, true).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        for (n in yangBaru(semua, terakhir)) NotificationManagerCompat.from(c).notify(n.id.toInt(), NotificationCompat.Builder(c, SALURAN)
            .setSmallIcon(R.drawable.ic_kabar).setContentTitle(n.judul).setContentText(n.pesan).setStyle(NotificationCompat.BigTextStyle().bigText(n.pesan))
            .setContentIntent(buka).setAutoCancel(true).build())
    }
}

class KabarJob : JobService() {
    private val lingkup = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var tugas: Job? = null

    override fun onStartJob(p: JobParameters): Boolean {
        Sesi.mulai(this)
        if (Sesi.token == null) return false
        tugas = lingkup.launch {
            runCatching { KabarHp.periksa(this@KabarJob) }
            jobFinished(p, false)
        }
        return true
    }

    override fun onStopJob(p: JobParameters): Boolean {
        tugas?.cancel()
        return false
    }
}
