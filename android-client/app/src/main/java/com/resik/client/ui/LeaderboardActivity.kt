package com.resik.client.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.resik.client.api.ApiClient
import com.resik.client.ui.screens.*
import com.resik.client.ui.theme.ResikTheme

class LeaderboardActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ApiClient.ensureInit(this)
        setContent {
            ResikTheme {
                LeaderboardScreen(onBack = { finish() })
            }
        }
    }
}
