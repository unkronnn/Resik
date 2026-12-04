package com.resik.client.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.resik.client.api.ApiClient
import com.resik.client.ui.screens.*
import com.resik.client.ui.theme.ResikTheme
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class MainActivity : ComponentActivity() {
    private var userName by mutableStateOf("Warga Resik")
    private var saldo by mutableStateOf("Rp 0")
    private var poin by mutableStateOf("0")
    private var role by mutableStateOf("MASYARAKAT")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ApiClient.ensureInit(this)
        role = ApiClient.getRole() ?: "MASYARAKAT"
        refreshProfile()

        setContent {
            ResikTheme {
                if (role.equals("BANK_SAMPAH", ignoreCase = true) || role.equals("PETUGAS", ignoreCase = true)) {
                    BankSampahHomeScreen(
                        userName = userName,
                        onLogout = {
                            ApiClient.logout()
                            startActivity(Intent(this, WelcomeActivity::class.java))
                            finish()
                        },
                        onNavChat = { startActivity(Intent(this, ChatActivity::class.java)) },
                        onNavProfil = { startActivity(Intent(this, ProfilActivity::class.java)) },
                        onNavRiwayat = { startActivity(Intent(this, RiwayatActivity::class.java)) },
                    )
                } else {
                    HomeScreen(
                        userName = userName,
                        saldo = saldo,
                        poin = poin,
                        onLogout = {
                            ApiClient.logout()
                            startActivity(Intent(this, WelcomeActivity::class.java))
                            finish()
                        },
                        onNavEdukasi = { startActivity(Intent(this, EdukasiActivity::class.java)) },
                        onNavPenjemputan = { startActivity(Intent(this, PenjemputanActivity::class.java)) },
                        onNavRiwayat = { startActivity(Intent(this, RiwayatActivity::class.java)) },
                        onNavChat = { startActivity(Intent(this, ChatActivity::class.java)) },
                        onNavMap = { startActivity(Intent(this, MapActivity::class.java)) },
                        onNavQr = { startActivity(Intent(this, QrScannerActivity::class.java)) },
                        onNavDompet = { startActivity(Intent(this, DompetActivity::class.java)) },
                        onNavLeaderboard = { startActivity(Intent(this, LeaderboardActivity::class.java)) },
                        onNavProfil = { startActivity(Intent(this, ProfilActivity::class.java)) },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshProfile()
    }

    private fun refreshProfile() {
        ApiClient.ensureInit(this)
        ApiClient.getApi().getMe(ApiClient.getAuthHeader())
            .enqueue(object : Callback<Map<String, Any>> {
                override fun onResponse(c: Call<Map<String, Any>>, r: Response<Map<String, Any>>) {
                    if (r.code() == 401) {
                        ApiClient.logout()
                        startActivity(Intent(this@MainActivity, WelcomeActivity::class.java))
                        finish()
                        return
                    }
                    if (r.isSuccessful && r.body() != null) {
                        val user = r.body()!!
                        userName = user["nama"]?.toString() ?: "User"
                        val saldoNum = (user["saldoDompet"] as? Number)?.toLong() ?: 0L
                        val poinNum = (user["poinReward"] as? Number)?.toInt() ?: 0
                        saldo = "Rp " + java.text.NumberFormat.getInstance(java.util.Locale("id", "ID")).format(saldoNum)
                        poin = poinNum.toString()
                        role = user["role"]?.toString() ?: role
                        ApiClient.saveRole(role)
                    }
                }
                override fun onFailure(c: Call<Map<String, Any>>, t: Throwable) { }
            })
    }
}
