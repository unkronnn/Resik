package com.resik.client.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import com.resik.client.R
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resik.client.ui.theme.*

@Composable
fun WelcomeScreen(onGetStarted: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(CanvasTop, ObsidianCard, CanvasBottom)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Spacer(modifier = Modifier.weight(1f))
            // Logo
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(ObsidianSurface2),
                contentAlignment = Alignment.Center
            ) {
                Image(painter = painterResource(R.drawable.ic_logo), contentDescription = "Resik Logo", modifier = Modifier.size(68.dp))
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text("RESIK", fontSize = 38.sp, fontWeight = FontWeight.Bold, color = TextPrimary, letterSpacing = 1.5.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text("Bank Sampah Digital", fontSize = 15.sp, color = GreenLight, fontWeight = FontWeight.SemiBold)

            Spacer(modifier = Modifier.weight(1f))

            Text(
                "Kelola sampah, pantau GPS real-time,\ndapatkan saldo dan poin reward",
                fontSize = 13.5.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = onGetStarted,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary)
            ) {
                Text("Mulai", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = BgWhite)
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
