package com.resik.client.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resik.client.ui.theme.*

data class QuickMenuItem(
    val label: String,
    val icon: ImageVector,
    val bgColor: Color,
    val iconTint: Color,
    val onClick: () -> Unit
)

@Composable
fun LiquidGlassBackground(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(CanvasTop, CanvasBottom)))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GreenLight.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(w * 0.1f, h * 0.08f),
                    radius = w * 0.65f
                ),
                center = Offset(w * 0.1f, h * 0.08f),
                radius = w * 0.65f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GopayBlue.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(w * 0.92f, h * 0.22f),
                    radius = w * 0.55f
                ),
                center = Offset(w * 0.92f, h * 0.22f),
                radius = w * 0.55f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GreenPrimary.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(w * 0.35f, h * 0.88f),
                    radius = w * 0.6f
                ),
                center = Offset(w * 0.35f, h * 0.88f),
                radius = w * 0.6f
            )
        }
        content()
    }
}

@Composable
fun HomeScreen(
    userName: String,
    saldo: String,
    poin: String,
    onLogout: () -> Unit,
    onNavEdukasi: () -> Unit,
    onNavPenjemputan: () -> Unit,
    onNavRiwayat: () -> Unit,
    onNavChat: () -> Unit,
    onNavMap: () -> Unit,
    onNavQr: () -> Unit,
    onNavDompet: () -> Unit,
    onNavLeaderboard: () -> Unit,
    onNavProfil: () -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "gps_radar")
    val courierProgress by infiniteTransition.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "courier_pos"
    )

    LiquidGlassBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            // ===== Floating Frosted Top Search & Profile Bar =====
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(GlassSurfaceStrong)
                    .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(19.dp))
                        .background(GreenPale.copy(alpha = 0.85f))
                        .border(1.dp, BorderLight, RoundedCornerShape(19.dp))
                        .clickable { onNavEdukasi() }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Search, contentDescription = "Cari", tint = TextSecondary, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        "Cari sampah, harga, titik GPS...",
                        fontSize = 12.5.sp,
                        color = TextHint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(GreenMint)
                        .border(1.dp, GlassBorder, CircleShape)
                        .clickable { onNavProfil() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Person, contentDescription = "Profil", tint = GreenPrimary, modifier = Modifier.size(19.dp))
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(RedLight.copy(alpha = 0.85f))
                        .clickable { onLogout() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Logout, contentDescription = "Keluar", tint = RedLogout, modifier = Modifier.size(17.dp))
                }
            }

            // ===== Scrollable Liquid-Glass Body =====
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // ===== Obsidian UI Atomic Wallet Card (ResikPay) =====
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF14181F), ObsidianCard, Color(0xFF121814))
                            )
                        )
                        .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
                        .padding(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Halo, $userName", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BgWhite)
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(GreenMint)
                                    .border(1.dp, GreenLight.copy(alpha = 0.28f), RoundedCornerShape(999.dp))
                                    .padding(horizontal = 10.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(GreenLight))
                                Spacer(Modifier.width(5.dp))
                                Text("GPS Aktif", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = GreenLight)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1.15f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(ObsidianSurface2)
                                    .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                                    .clickable { onNavDompet() }
                                    .padding(horizontal = 13.dp, vertical = 10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Filled.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = GreenLight,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text("resikpay", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = GreenLight)
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    saldo,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "$poin pts reward",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextSecondary
                                )
                            }

                            Spacer(Modifier.width(8.dp))

                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                WalletGlassAction("Setor", Icons.Filled.ArrowUpward, onNavPenjemputan)
                                WalletGlassAction("Tarik", Icons.Filled.AccountBalance, onNavDompet)
                                WalletGlassAction("Scan", Icons.Filled.QrCodeScanner, onNavQr)
                            }
                        }
                    }
                }

                // ===== Gojek 2x4 Liquid Glass Service Grid =====
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(GlassSurface)
                        .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
                        .padding(horizontal = 10.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val row1 = listOf(
                        QuickMenuItem("GoJemput", Icons.Filled.LocalShipping, GreenMint, GreenPrimary, onNavPenjemputan),
                        QuickMenuItem("GoLokasi", Icons.Filled.LocationOn, GopayBlueSoft, GopayBlue, onNavMap),
                        QuickMenuItem("GoKatalog", Icons.Filled.MenuBook, GreenMint, GreenPrimary, onNavEdukasi),
                        QuickMenuItem("GoDompet", Icons.Filled.AccountBalanceWallet, GopayBlueSoft, GopayBlue, onNavDompet),
                    )
                    val row2 = listOf(
                        QuickMenuItem("GoScan", Icons.Filled.QrCodeScanner, GreenMint, GreenPrimary, onNavQr),
                        QuickMenuItem("GoRank", Icons.Filled.EmojiEvents, OrangeLight, OrangeAccent, onNavLeaderboard),
                        QuickMenuItem("GoChat", Icons.Filled.Chat, GreenMint, GreenPrimary, onNavChat),
                        QuickMenuItem("GoRiwayat", Icons.Filled.ReceiptLong, Color(0x24A78BFA), Color(0xFFA78BFA), onNavRiwayat),
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        row1.forEach { item -> GlassServiceTile(item, Modifier.weight(1f)) }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        row2.forEach { item -> GlassServiceTile(item, Modifier.weight(1f)) }
                    }
                }

                // ===== Realtime GPS Map Radar Card (Gojek Active Tracking) =====
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(GlassSurfaceStrong)
                        .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
                        .clickable { onNavMap() }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.MyLocation, contentDescription = null, tint = GreenPrimary, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text("Radar GPS & Armada Terdekat", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                Text("Bank Sampah Resik Pusat · 0.5 km (3 mnt)", fontSize = 11.sp, color = TextSecondary)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(GreenMint)
                                .border(1.dp, GreenPrimary.copy(alpha = 0.25f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Buka Peta", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GreenPrimary)
                        }
                    }

                    // Mini Realtime Vector GPS Map Canvas (Obsidian Dark Radar)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(118.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF101216))
                            .border(1.dp, BorderLight, RoundedCornerShape(16.dp))
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            // Road grid lines
                            val gridColor = Color(0xFF1E222A)
                            for (i in 1..5) {
                                drawLine(gridColor, Offset(w * i / 6f, 0f), Offset(w * i / 6f, h), strokeWidth = 2f)
                            }
                            for (i in 1..3) {
                                drawLine(gridColor, Offset(0f, h * i / 4f), Offset(w, h * i / 4f), strokeWidth = 2f)
                            }
                            // Main road artery
                            val start = Offset(w * 0.14f, h * 0.72f)
                            val end = Offset(w * 0.84f, h * 0.28f)
                            drawLine(Color(0xFF282D37), start, end, strokeWidth = 14f)
                            drawLine(
                                color = GreenLight,
                                start = start,
                                end = end,
                                strokeWidth = 5f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                            )
                            // User GPS pulsing circle (destination)
                            drawCircle(GreenLight.copy(alpha = 0.22f), radius = 24f, center = end)
                            drawCircle(Color.White, radius = 10f, center = end)
                            drawCircle(GreenLight, radius = 7f, center = end)
                            // Bank Sampah origin node
                            drawCircle(GopayBlue, radius = 8f, center = start)
                            // Moving courier GPS dot
                            val cx = start.x + (end.x - start.x) * courierProgress
                            val cy = start.y + (end.y - start.y) * courierProgress
                            drawCircle(OrangeAccent.copy(alpha = 0.28f), radius = 18f, center = Offset(cx, cy))
                            drawCircle(Color.White, radius = 9f, center = Offset(cx, cy))
                            drawCircle(OrangeAccent, radius = 6.5f, center = Offset(cx, cy))
                        }
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(GlassSurfaceStrong)
                                .border(1.dp, GlassBorder, RoundedCornerShape(10.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("GPS: -6.9147, 107.6098 · Armada Aktif", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        }
                    }
                }

                // ===== Harga Sampah Hari Ini (Liquid Glass List) =====
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(GlassSurface)
                        .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Harga Beli Sampah Hari Ini", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Text("Nilai tukar langsung ke saldo ResikPay", fontSize = 11.5.sp, color = TextSecondary)
                        }
                        Text(
                            "Katalog",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = GreenPrimary,
                            modifier = Modifier.clickable { onNavEdukasi() }
                        )
                    }

                    val rates = listOf(
                        Triple("Kaleng Aluminium", "ANORGANIK", "Rp 5.000/kg"),
                        Triple("Elektronik Bekas", "B3", "Rp 5.000/kg"),
                        Triple("Plastik Botol Bersih", "ANORGANIK", "Rp 2.500/kg"),
                        Triple("Kardus & Karton", "ANORGANIK", "Rp 1.500/kg"),
                    )
                    rates.forEach { (title, category, price) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(GlassSurfaceStrong)
                                .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                                .clickable { onNavEdukasi() }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(GreenMint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Recycling, contentDescription = null, tint = GreenPrimary, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                Text(category, fontSize = 10.5.sp, color = TextSecondary)
                            }
                            Text(price, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = GreenPrimary)
                        }
                    }
                }
            }

            // ===== Liquid Glass Bottom Navigation Bar =====
            BottomNav(
                activeTab = "home",
                onHome = { },
                onRiwayat = onNavRiwayat,
                onChat = onNavChat,
                onProfil = onNavProfil,
            )
        }
    }
}

@Composable
private fun WalletGlassAction(label: String, icon: ImageVector, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clickable { onClick() }
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(ObsidianSurface2)
                .border(1.dp, GlassBorder, RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = BgWhite, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BgWhite)
    }
}

@Composable
private fun GlassServiceTile(item: QuickMenuItem, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clickable { item.onClick() }
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(17.dp))
                .background(item.bgColor.copy(alpha = 0.85f))
                .border(1.dp, GlassBorder, RoundedCornerShape(17.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(item.icon, contentDescription = item.label, tint = item.iconTint, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(5.dp))
        Text(
            item.label,
            fontSize = 11.sp,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
fun BottomNav(
    activeTab: String,
    onHome: () -> Unit,
    onRiwayat: () -> Unit,
    onChat: () -> Unit,
    onProfil: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(GlassSurfaceStrong)
            .border(1.dp, GlassBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tabs = listOf(
                Triple("home", Icons.Filled.Home, "Beranda"),
                Triple("riwayat", Icons.Filled.ReceiptLong, "Pesanan"),
                Triple("chat", Icons.Filled.Chat, "Chat"),
                Triple("profil", Icons.Filled.Person, "Akun"),
            )
            tabs.forEach { (id, icon, label) ->
                val isActive = activeTab == id
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable {
                            when (id) {
                                "home" -> onHome()
                                "riwayat" -> onRiwayat()
                                "chat" -> onChat()
                                "profil" -> onProfil()
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (isActive) GreenPrimary else Color.Transparent)
                    )
                    Spacer(Modifier.height(5.dp))
                    Icon(
                        icon,
                        contentDescription = label,
                        tint = if (isActive) GreenPrimary else TextHint,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        label,
                        fontSize = 10.5.sp,
                        color = if (isActive) GreenPrimary else TextSecondary,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}
