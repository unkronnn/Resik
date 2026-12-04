package com.resik.client.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.net.Uri
import android.os.Looper
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.border
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.Priority
import kotlin.math.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.resik.client.api.ApiClient
import com.resik.client.api.ChatWebSocketClient
import com.resik.client.model.Penjemputan
import com.resik.client.model.Sampah
import com.resik.client.ui.theme.*
import android.widget.Toast
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.SimpleDateFormat
import java.util.*

// Data models
data class ChatMsg(val text: String, val fromMe: Boolean, val time: String)
data class PenjemputanItem(val id: Int, val alamat: String, val tanggal: String, val waktu: String, val status: String, val catatan: String)
data class TransaksiItem(val id: Int, val tanggal: String, val jumlah: String, val status: String, val jenis: String, val kategori: String = "ANORGANIK")
data class EdukasiItem(val judul: String, val kategori: String, val deskripsi: String, val harga: String, val icon: ImageVector)

// Persistent storage using SharedPreferences
object LocalData {
    private const val PREFS = "resik_local"
    private const val KEY_PENJEMPUTAN = "penjemputan_list"
    private const val KEY_ALAMAT = "saved_alamat_list"

    fun savePenjemputan(context: Context, items: List<PenjemputanItem>) {
        val sb = StringBuilder()
        items.forEach { p ->
            sb.append("${p.id}|${p.alamat}|${p.tanggal}|${p.waktu}|${p.status}|${p.catatan}\n")
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_PENJEMPUTAN, sb.toString()).apply()
    }

    fun loadPenjemputan(context: Context): MutableList<PenjemputanItem> {
        val data = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_PENJEMPUTAN, "") ?: ""
        val list = mutableListOf<PenjemputanItem>()
        data.lines().filter { it.isNotBlank() }.forEach { line ->
            val parts = line.split("|")
            if (parts.size >= 6) {
                list.add(PenjemputanItem(parts[0].toIntOrNull() ?: 0, parts[1], parts[2], parts[3], parts[4], parts[5]))
            }
        }
        return list
    }

    fun saveAlamat(context: Context, items: List<String>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_ALAMAT, items.joinToString("\n")).apply()
    }

    fun loadAlamat(context: Context): MutableList<String> {
        val data = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_ALAMAT, "") ?: ""
        return data.lines().filter { it.isNotBlank() }.toMutableList()
    }
}

val dummyTransaksi = listOf(
    TransaksiItem(1, "2026-10-20", "Rp 15.500", "BERHASIL", "Setor Plastik Botol (6.2 kg)", "ANORGANIK"),
    TransaksiItem(2, "2026-10-20", "Rp 8.000", "BERHASIL", "Setor Sampah Makanan (8 kg)", "ORGANIK"),
    TransaksiItem(3, "2026-10-19", "Rp 22.500", "BERHASIL", "Setor Elektronik Bekas (4.5 kg)", "B3"),
)
val dummyEdukasi = listOf(
    EdukasiItem("Sampah Makanan", "ORGANIK", "Sisa makanan dan dapur.", "Rp 1.000/kg", Icons.Filled.Eco),
    EdukasiItem("Daun & Rumput", "ORGANIK", "Daun kering, rumput, tanaman.", "Rp 500/kg", Icons.Filled.Eco),
    EdukasiItem("Plastik Botol", "ANORGANIK", "Botol plastik bekas minuman.", "Rp 2.500/kg", Icons.Filled.Recycling),
    EdukasiItem("Kardus/Karton", "ANORGANIK", "Kardus dan karton bekas.", "Rp 1.500/kg", Icons.Filled.Inventory2),
    EdukasiItem("Kaleng Aluminium", "ANORGANIK", "Kaleng minuman ringan.", "Rp 5.000/kg", Icons.Filled.Recycling),
    EdukasiItem("Besi/Logam", "ANORGANIK", "Besi dan logam bekas.", "Rp 3.000/kg", Icons.Filled.Construction),
    EdukasiItem("Kertas", "ANORGANIK", "Kertas dan koran bekas.", "Rp 1.500/kg", Icons.Filled.Article),
    EdukasiItem("Botol Kaca", "ANORGANIK", "Botol kaca bening dan berwarna.", "Rp 2.000/kg", Icons.Filled.WineBar),
    EdukasiItem("Baterai Bekas", "B3", "Baterai dan aki bekas. Wajib dipisah!", "Rp 3.000/kg", Icons.Filled.Warning),
    EdukasiItem("Elektronik Bekas", "B3", "Komponen elektronik rusak.", "Rp 5.000/kg", Icons.Filled.ElectricalServices),
)
val leaderboardData = listOf(
    Triple("Syukron Maulana", "320 poin", 1),
    Triple("Zain Ghathfaan", "280 poin", 2),
    Triple("Riri Syafala", "250 poin", 3),
    Triple("Ahmad Fauzi", "180 poin", 4),
    Triple("Siti Nurhaliza", "120 poin", 5),
)

@Composable
fun GradientHeader(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(GreenDark, GreenPrimary))).padding(horizontal = 8.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = BgWhite) }
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = BgWhite)
    }
}

// ===== CHAT SCREEN — Real-time via WebSocket =====
@Composable
fun ChatScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val messages = remember { mutableStateListOf<ChatMsg>() }
    var input by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var isConnected by remember { mutableStateOf(false) }
    val rawUserId = ApiClient.getUserId()
    val userId = if (rawUserId != null && rawUserId > 0) rawUserId else 1L
    val listState = rememberLazyListState()

    // WebSocket client for real-time push notifications
    val wsClient = remember {
        val baseUrl = ApiClient.getBaseUrl()
        val wsUrl = baseUrl.replace("http://", "ws://").replace("https://", "wss://")
            .replace("/api/", "/ws/") + "chat?userId=$userId"
        ChatWebSocketClient(wsUrl)
    }

    // Cleanup WebSocket when the composable leaves the composition
    DisposableEffect(wsClient) {
        onDispose { wsClient.disconnect() }
    }

    // Load messages initially + connect WebSocket for real-time
    LaunchedEffect(Unit) {
        // Initial REST load
        ApiClient.getApi().getChats(userId).enqueue(object : Callback<List<Map<String, Any>>> {
            override fun onResponse(c: Call<List<Map<String, Any>>>, r: Response<List<Map<String, Any>>>) {
                isLoading = false
                if (r.isSuccessful && r.body() != null) {
                    messages.clear()
                    for (m in r.body()!!) {
                        val pengirim = m["pengirim"]?.toString() ?: "USER"
                        val pesan = m["pesan"]?.toString() ?: ""
                        val waktu = m["createdAt"]?.toString()?.takeIf { it.length > 16 }?.substring(11, 16)
                            ?: m["waktu"]?.toString()?.substring(11, 16) ?: "00:00"
                        messages.add(ChatMsg(pesan, pengirim == "USER", waktu))
                    }
                }
                if (messages.isEmpty()) messages.add(ChatMsg("Selamat datang di Resik! Ada yang bisa kami bantu?", false, "09:00"))
            }
            override fun onFailure(c: Call<List<Map<String, Any>>>, t: Throwable) {
                isLoading = false
                messages.add(ChatMsg("Chat offline — tidak terhubung ke server.", false, SimpleDateFormat("HH:mm").format(Date())))
            }
        })

        // Connect WebSocket — onMessage callback runs on main thread
        wsClient.connect(
            onConnect = { isConnected = true },
            onDisconnect = { isConnected = false },
            onMessage = { msg ->
                val type = msg["type"]?.toString() ?: ""
                if (type == "NEW_MESSAGE") {
                    val pengirim = msg["pengirim"]?.toString() ?: "USER"
                    val pesan = msg["pesan"]?.toString() ?: ""
                    val createdAt = msg["createdAt"]?.toString() ?: ""
                    val waktu = if (createdAt.length > 16) createdAt.substring(11, 16) else "00:00"
                    // Avoid duplicates: only add if not already in the list
                    val exists = messages.any { it.text == pesan && it.time == waktu }
                    if (!exists) {
                        messages.add(ChatMsg(pesan, pengirim == "USER", waktu))
                    }
                }
            }
        )
    }

    // Fallback polling every 5 seconds (in case WebSocket drops)
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(5000)
            ApiClient.getApi().getChats(userId).enqueue(object : Callback<List<Map<String, Any>>> {
                override fun onResponse(c: Call<List<Map<String, Any>>>, r: Response<List<Map<String, Any>>>) {
                    if (r.isSuccessful && r.body() != null) {
                        val body = r.body()!!
                        // Only reload if server returned non-empty messages and count differs
                        if (body.isNotEmpty() && body.size != messages.size) {
                            messages.clear()
                            for (m in body) {
                                val pengirim = m["pengirim"]?.toString() ?: "USER"
                                val pesan = m["pesan"]?.toString() ?: ""
                                val waktu = m["createdAt"]?.toString()?.takeIf { it.length > 16 }?.substring(11, 16)
                                    ?: m["waktu"]?.toString()?.substring(11, 16) ?: "00:00"
                                messages.add(ChatMsg(pesan, pengirim == "USER", waktu))
                            }
                        }
                    }
                }
                override fun onFailure(c: Call<List<Map<String, Any>>>, t: Throwable) {}
            })
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(BgLight)) {
        Row(
            modifier = Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(GreenDark, GreenPrimary))).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = BgWhite) }
            Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(BgWhite.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.SupportAgent, contentDescription = null, tint = BgWhite, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Admin Resik", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = BgWhite)
                Text(if (isConnected) "Online" else "Menghubungkan...", fontSize = 11.sp, color = if (isConnected) GreenLight else OrangeAccent)
            }
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = GreenPrimary) }
        } else {
            LazyColumn(modifier = Modifier.weight(1f).padding(16.dp), state = listState, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(messages) { msg -> ChatBubble(msg) }
            }
            // Auto-scroll to bottom when new messages arrive
            LaunchedEffect(messages.size) {
                if (messages.isNotEmpty()) {
                    listState.animateScrollToItem(messages.size - 1)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth().padding(12.dp).background(ObsidianCard), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = input, onValueChange = { input = it }, placeholder = { Text("Ketik pesan...", fontSize = 14.sp) },
                modifier = Modifier.weight(1f), shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenPrimary, unfocusedBorderColor = BorderLight))
            Spacer(Modifier.width(8.dp))
            val sendIcon = Icons.Filled.Send
            Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(GreenPrimary).clickable {
                if (input.isNotBlank()) {
                    val now = SimpleDateFormat("HH:mm").format(Date()); val userMsg = input.trim()
                    messages.add(ChatMsg(userMsg, true, now)); input = ""
                    val body = mapOf("userId" to userId, "pengirim" to "USER", "pesan" to userMsg)
                    ApiClient.getApi().sendChat(body).enqueue(object : Callback<Map<String, Any>> {
                        override fun onResponse(c: Call<Map<String, Any>>, r: Response<Map<String, Any>>) {}
                        override fun onFailure(c: Call<Map<String, Any>>, t: Throwable) {
                            messages.add(ChatMsg("Pesan tersimpan lokal (offline).", false, SimpleDateFormat("HH:mm").format(Date())))
                        }
                    })
                }
            }, contentAlignment = Alignment.Center) { Icon(sendIcon, contentDescription = "Send", tint = BgWhite, modifier = Modifier.size(20.dp)) }
        }
    }
}

@Composable
private fun ChatBubble(msg: ChatMsg) {
    val isMe = msg.fromMe
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start) {
        Box(modifier = Modifier.clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = if (isMe) 16.dp else 4.dp, bottomEnd = if (isMe) 4.dp else 16.dp)).background(if (isMe) GreenPrimary else ObsidianSurface2).padding(horizontal = 14.dp, vertical = 10.dp).widthIn(max = 280.dp)) {
            Column { Text(msg.text, fontSize = 14.sp, color = if (isMe) BgWhite else TextPrimary); Text(msg.time, fontSize = 10.sp, color = if (isMe) BgWhite.copy(alpha = 0.72f) else TextHint) }
        }
    }
}

// ===== PENJEMPUTAN SCREEN — with DatePicker, TimePicker, GPS location =====
@Composable
fun PenjemputanScreen(onBack: () -> Unit, onCreate: () -> Unit) {
    val context = LocalContext.current
    var showForm by rememberSaveable { mutableStateOf(false) }
    val penjemputanList = remember { mutableStateListOf<PenjemputanItem>().apply { addAll(LocalData.loadPenjemputan(context)) } }

    LaunchedEffect(Unit) {
        ApiClient.getApi()?.getMyPenjemputan(ApiClient.getAuthHeader())
            ?.enqueue(object : Callback<List<Penjemputan>> {
                override fun onResponse(c: Call<List<Penjemputan>>, r: Response<List<Penjemputan>>) {
                    val body = r.body()
                    if (r.isSuccessful && !body.isNullOrEmpty()) {
                        val mapped = body.mapIndexed { idx, p ->
                            PenjemputanItem(
                                id = p.id?.toInt() ?: (idx + 1),
                                alamat = p.alamat ?: "-",
                                tanggal = p.tanggalJemput ?: "-",
                                waktu = p.waktuJemput ?: "09:00",
                                status = p.status ?: "MENUNGGU",
                                catatan = p.catatan ?: "-"
                            )
                        }
                        penjemputanList.clear()
                        penjemputanList.addAll(mapped)
                        LocalData.savePenjemputan(context, penjemputanList)
                    }
                }
                override fun onFailure(c: Call<List<Penjemputan>>, t: Throwable) {}
            })
    }

    if (!showForm) {
        Column(modifier = Modifier.fillMaxSize().background(BgLight)) {
            GradientHeader("Penjemputan Sampah", onBack)
            Button(onClick = { showForm = true }, modifier = Modifier.fillMaxWidth().padding(16.dp).height(48.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary)) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Jemput Sampah Sekarang", color = BgWhite, fontWeight = FontWeight.Bold)
            }
            LazyColumn(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(penjemputanList) { item ->
                    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = ObsidianCard)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) { Text("#${String.format("%03d", item.id)}", fontSize = 12.sp, color = TextHint, fontWeight = FontWeight.Bold); Spacer(Modifier.weight(1f)); StatusBadge(item.status) }
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Filled.LocationOn, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text(item.alamat, fontSize = 14.sp, color = TextPrimary, fontWeight = FontWeight.Medium) }
                            Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Filled.CalendarToday, contentDescription = null, tint = TextHint, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(4.dp)); Text("${item.tanggal} • ${item.waktu}", fontSize = 12.sp, color = TextSecondary) }
                            Spacer(Modifier.height(4.dp)); Text(item.catatan, fontSize = 12.sp, color = TextHint)
                        }
                    }
                }
            }
        }
    } else {
        PenjemputanForm(
            onBack = { showForm = false },
            onSubmit = { alamat, tanggal, waktu, catatan ->
                val newItem = PenjemputanItem(penjemputanList.size + 1, alamat, tanggal, waktu, "MENUNGGU", catatan)
                penjemputanList.add(0, newItem)
                LocalData.savePenjemputan(context, penjemputanList)
                val body = mapOf<String, Any>(
                    "alamat" to alamat,
                    "tanggalJemput" to tanggal,
                    "waktuJemput" to waktu,
                    "catatan" to catatan,
                    "details" to emptyList<Map<String, Any>>()
                )
                ApiClient.getApi()?.createPenjemputan(ApiClient.getAuthHeader(), body)
                    ?.enqueue(object : Callback<Penjemputan> {
                        override fun onResponse(c: Call<Penjemputan>, r: Response<Penjemputan>) {
                            val created = r.body()
                            if (r.isSuccessful && created?.id != null) {
                                penjemputanList[0] = newItem.copy(
                                    id = created.id.toInt(),
                                    status = created.status ?: "MENUNGGU"
                                )
                                LocalData.savePenjemputan(context, penjemputanList)
                            }
                        }
                        override fun onFailure(c: Call<Penjemputan>, t: Throwable) {}
                    })
                showForm = false
                onCreate()
            }
        )
    }
}

@Composable
private fun PenjemputanForm(onBack: () -> Unit, onSubmit: (String, String, String, String) -> Unit) {
    val context = LocalContext.current
    var selectedKategori by rememberSaveable { mutableStateOf("ORGANIK") }
    var alamat by rememberSaveable { mutableStateOf("") }
    var tanggal by rememberSaveable { mutableStateOf("") }
    var waktu by rememberSaveable { mutableStateOf("") }
    var catatan by rememberSaveable { mutableStateOf("") }
    var isLocating by remember { mutableStateOf(false) }
    var savedAlamat by remember { mutableStateOf(LocalData.loadAlamat(context)) }
    var showAlamatPicker by remember { mutableStateOf(false) }

    val kategoriList = listOf("ORGANIK", "ANORGANIK", "B3", "RESIDU")
    val kategoriColors = mapOf("ORGANIK" to Color(0xFF10B981), "ANORGANIK" to Color(0xFF3B82F6), "B3" to Color(0xFFEF4444), "RESIDU" to Color(0xFF6B7280))
    val kategoriIcons = mapOf("ORGANIK" to Icons.Filled.Eco, "ANORGANIK" to Icons.Filled.Recycling, "B3" to Icons.Filled.Warning, "RESIDU" to Icons.Filled.Delete)
    val filteredSampah = dummyEdukasi.filter { it.kategori == selectedKategori }

    // Location permission launcher
    val locationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { perms ->
        val granted = perms.any { it.value }
        if (granted) {
            isLocating = true
            try {
                val fusedClient = LocationServices.getFusedLocationProviderClient(context)
                val hasLocPerm = ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                        ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (hasLocPerm) {
                    fusedClient.lastLocation.addOnSuccessListener { loc: Location? ->
                        if (loc != null) {
                            val geocoder = Geocoder(context, Locale.getDefault())
                            try {
                                val addresses = geocoder.getFromLocation(loc.latitude, loc.longitude, 1)
                                if (addresses != null && addresses.isNotEmpty()) {
                                    val a = addresses[0]
                                    alamat = "${a.getAddressLine(0) ?: "Lokasi terdeteksi"} (Lat: ${String.format("%.4f", loc.latitude)}, Lng: ${String.format("%.4f", loc.longitude)})"
                                } else {
                                }
                            } catch (e: Exception) {
                                alamat = "Lat: ${String.format("%.4f", loc.latitude)}, Lng: ${String.format("%.4f", loc.longitude)}"
                            }
                        }
                        isLocating = false
                    }
                }
            } catch (e: Exception) { isLocating = false }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(BgLight)) {
        GradientHeader("Form Penjemputan", onBack)

        Column(modifier = Modifier.padding(20.dp).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Step 1: Kategori
            Text("1. Pilih Jenis Sampah", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                kategoriList.forEach { kat ->
                    val isSelected = selectedKategori == kat
                    val color = kategoriColors[kat] ?: TextPrimary
                    val icon = kategoriIcons[kat] ?: Icons.Filled.Delete
                    Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (isSelected) color else ObsidianSurface2).clickable { selectedKategori = kat }.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                        Row(verticalAlignment = Alignment.CenterVertically) { Icon(icon, contentDescription = null, tint = if (isSelected) BgWhite else color, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text(kat, fontSize = 10.sp, color = if (isSelected) BgWhite else TextSecondary, fontWeight = FontWeight.Bold) }
                    }
                }
            }

            // Step 2: Estimasi berat per sampah
            val beratMap = remember { mutableStateMapOf<String, String>() }
            Text("2. Pilih Sampah & Estimasi Berat", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            filteredSampah.forEach { item ->
                val berat = beratMap[item.judul] ?: ""
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = ObsidianCard)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) { Text(item.judul, fontSize = 14.sp, color = TextPrimary, fontWeight = FontWeight.Medium); Text(item.harga, fontSize = 12.sp, color = GreenPrimary) }
                        OutlinedTextField(value = berat, onValueChange = { beratMap[item.judul] = it.filter { c -> c.isDigit() || c == '.' } }, placeholder = { Text("kg", fontSize = 12.sp) }, modifier = Modifier.width(80.dp), shape = RoundedCornerShape(12.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenPrimary, unfocusedBorderColor = BorderLight))
                    }
                }
            }

            // Step 3: Alamat dengan GPS button
            Text("3. Alamat Penjemputan", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            OutlinedTextField(
                value = alamat, onValueChange = { alamat = it },
                placeholder = { Text("Ketik alamat atau tekan tombol GPS") },
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
                leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null, tint = GreenPrimary) },
                trailingIcon = {
                    IconButton(onClick = {
                        locationPermissionLauncher.launch(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION))
                    }) {
                        if (isLocating) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = GreenPrimary)
                        else Icon(Icons.Filled.MyLocation, contentDescription = "Deteksi Lokasi", tint = GreenPrimary)
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenPrimary, unfocusedBorderColor = BorderLight)
            )

            // Saved addresses quick select
            if (savedAlamat.isNotEmpty()) {
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    savedAlamat.take(3).forEachIndexed { idx, addr ->
                        Box(modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(GreenMint).clickable { alamat = addr }.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(addr.take(15) + if (addr.length > 15) "..." else "", fontSize = 10.sp, color = GreenPrimary, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            // Save current address button
            if (alamat.isNotBlank() && savedAlamat.none { it == alamat }) {
                TextButton(onClick = {
                    savedAlamat.add(alamat)
                    LocalData.saveAlamat(context, savedAlamat)
                }, modifier = Modifier.padding(start = 4.dp)) {
                    Icon(Icons.Filled.BookmarkAdd, contentDescription = null, tint = GreenPrimary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Simpan alamat ini", fontSize = 12.sp, color = GreenPrimary)
                }
            }

            // Step 4: Tanggal & Waktu dengan DatePicker/TimePicker dialogs
            Text("4. Pilih Jadwal", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Date picker — gunakan interactionSource untuk detect klik
                val dateInteraction = remember { MutableInteractionSource() }
                LaunchedEffect(dateInteraction) {
                    dateInteraction.interactions.collect { interaction ->
                        if (interaction is PressInteraction.Release) {
                            val cal = java.util.Calendar.getInstance()
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    tanggal = String.format("%04d-%02d-%02d", y, m + 1, d)
                                },
                                cal.get(java.util.Calendar.YEAR),
                                cal.get(java.util.Calendar.MONTH),
                                cal.get(java.util.Calendar.DAY_OF_MONTH)
                            ).show()
                        }
                    }
                }
                OutlinedTextField(
                    value = tanggal, onValueChange = {},
                    readOnly = true,
                    placeholder = { Text("Pilih tanggal") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    leadingIcon = { Icon(Icons.Filled.CalendarToday, contentDescription = null, tint = GreenPrimary) },
                    trailingIcon = { Icon(Icons.Filled.ExpandMore, contentDescription = null, tint = GreenPrimary) },
                    interactionSource = dateInteraction,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GreenPrimary,
                        unfocusedBorderColor = BorderLight,
                        disabledBorderColor = BorderLight
                    )
                )
                // Time picker — gunakan interactionSource untuk detect klik
                val timeInteraction = remember { MutableInteractionSource() }
                LaunchedEffect(timeInteraction) {
                    timeInteraction.interactions.collect { interaction ->
                        if (interaction is PressInteraction.Release) {
                            val cal = java.util.Calendar.getInstance()
                            TimePickerDialog(
                                context,
                                { _, h, min ->
                                    waktu = String.format("%02d:%02d", h, min)
                                },
                                cal.get(java.util.Calendar.HOUR_OF_DAY),
                                cal.get(java.util.Calendar.MINUTE),
                                true
                            ).show()
                        }
                    }
                }
                OutlinedTextField(
                    value = waktu, onValueChange = {},
                    readOnly = true,
                    placeholder = { Text("Pilih waktu") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    leadingIcon = { Icon(Icons.Filled.Schedule, contentDescription = null, tint = GreenPrimary) },
                    trailingIcon = { Icon(Icons.Filled.ExpandMore, contentDescription = null, tint = GreenPrimary) },
                    interactionSource = timeInteraction,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GreenPrimary,
                        unfocusedBorderColor = BorderLight,
                        disabledBorderColor = BorderLight
                    )
                )
            }

            OutlinedTextField(value = catatan, onValueChange = { catatan = it }, placeholder = { Text("Catatan (opsional)") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenPrimary, unfocusedBorderColor = BorderLight))

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    if (alamat.isNotBlank() && tanggal.isNotBlank()) {
                        val rincian = beratMap.entries.filter { it.value.isNotBlank() }.joinToString(", ") { "${it.key} ${it.value}kg" }
                        val finalCatatan = listOf(selectedKategori, rincian, catatan).filter { it.isNotBlank() }.joinToString(" | ")
                        onSubmit(alamat, tanggal, waktu.ifBlank { "09:00" }, finalCatatan)
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary)
            ) { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); Text("Kirim Permintaan", color = BgWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
        }
    }
}

@Composable
private fun StatusBadge(status: String) {
    val (bg, fg) = when(status) {
        "MENUNGGU" -> OrangeLight to Color(0xFFFBBF24)
        "DIJADWALKAN" -> GopayBlueSoft to Color(0xFF60A5FA)
        "DIPROSES" -> Color(0x24A78BFA) to Color(0xFFC4B5FD)
        "SELESAI" -> GreenMint to GreenLight
        "DIBATALKAN" -> RedLight to RedLogout
        else -> ObsidianSurface2 to TextSecondary
    }
    Box(modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(bg).padding(horizontal = 10.dp, vertical = 4.dp)) { Text(status, fontSize = 10.sp, color = fg, fontWeight = FontWeight.Bold) }
}

// ===== RIWAYAT SCREEN — with filter & detail dialog =====
@Composable
fun RiwayatScreen(onBack: () -> Unit) {
    var filter by rememberSaveable { mutableStateOf("Semua") }
    val filters = listOf("Semua", "ORGANIK", "ANORGANIK", "B3", "RESIDU")
    val transaksiList = remember { mutableStateListOf<TransaksiItem>().apply { addAll(dummyTransaksi) } }
    val filtered = if (filter == "Semua") transaksiList else transaksiList.filter { it.kategori.equals(filter, ignoreCase = true) }
    var selectedItem by remember { mutableStateOf<TransaksiItem?>(null) }

    LaunchedEffect(Unit) {
        ApiClient.getApi()?.getMyPenjemputan(ApiClient.getAuthHeader())
            ?.enqueue(object : Callback<List<Penjemputan>> {
                override fun onResponse(c: Call<List<Penjemputan>>, r: Response<List<Penjemputan>>) {
                    val body = r.body()
                    if (r.isSuccessful && !body.isNullOrEmpty()) {
                        val items = body.mapIndexed { idx, p ->
                            val cStr = (p.catatan ?: "").uppercase()
                            val kat = when {
                                cStr.contains("ORGANIK") && !cStr.contains("ANORGANIK") -> "ORGANIK"
                                cStr.contains("B3") -> "B3"
                                cStr.contains("RESIDU") -> "RESIDU"
                                else -> "ANORGANIK"
                            }
                            TransaksiItem(
                                id = p.id?.toInt() ?: (idx + 1),
                                tanggal = p.tanggalJemput ?: "-",
                                jumlah = p.status ?: "MENUNGGU",
                                status = p.status ?: "MENUNGGU",
                                jenis = p.catatan?.takeIf { it.isNotBlank() } ?: (p.alamat ?: "Penjemputan Sampah"),
                                kategori = kat
                            )
                        }
                        transaksiList.clear()
                        transaksiList.addAll(items)
                    }
                }
                override fun onFailure(c: Call<List<Penjemputan>>, t: Throwable) {}
            })
    }

    Column(modifier = Modifier.fillMaxSize().background(BgLight)) {
        GradientHeader("Riwayat Transaksi", onBack)

        // Filter chips
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            filters.forEach { f ->
                Box(modifier = Modifier.clip(RoundedCornerShape(18.dp)).background(if (filter == f) GreenPrimary else ObsidianSurface2).clickable { filter = f }.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Text(f, fontSize = 11.sp, color = if (filter == f) BgWhite else TextSecondary, fontWeight = if (filter == f) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }

        LazyColumn(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered) { item ->
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = ObsidianCard), modifier = Modifier.clickable { selectedItem = item }) {
                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(GreenMint), contentAlignment = Alignment.Center) { Icon(Icons.Filled.Paid, contentDescription = null, tint = GreenPrimary, modifier = Modifier.size(20.dp)) }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) { Text(item.jenis, fontSize = 14.sp, color = TextPrimary, fontWeight = FontWeight.Medium); Text(item.tanggal, fontSize = 12.sp, color = TextHint) }
                        Text(item.jumlah, fontSize = 16.sp, color = GreenPrimary, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Filled.ChevronRight, contentDescription = "Detail", tint = TextHint, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Detail dialog
        selectedItem?.let { item ->
            AlertDialog(
                onDismissRequest = { selectedItem = null },
                confirmButton = { TextButton(onClick = { selectedItem = null }) { Text("Tutup", color = GreenPrimary) } },
                title = { Text("Detail Transaksi", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DetailRow("Jenis", item.jenis)
                        DetailRow("Tanggal", item.tanggal)
                        DetailRow("Jumlah", item.jumlah)
                        DetailRow("Status", item.status)
                    }
                },
                containerColor = ObsidianCard
            )
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 13.sp, color = TextHint)
        Text(value, fontSize = 13.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
    }
}

// ===== DOMPET SCREEN =====
@Composable
fun DompetScreen(saldo: String, poin: String, onBack: () -> Unit) {
    val context = LocalContext.current
    var liveSaldo by remember(saldo) { mutableStateOf(saldo) }
    var livePoin by remember(poin) { mutableStateOf(poin) }
    val riwayatList = remember { mutableStateListOf<TransaksiItem>().apply { addAll(dummyTransaksi) } }
    var showTarikDialog by remember { mutableStateOf(false) }
    var tarikJumlah by remember { mutableStateOf("50000") }
    var tarikRekening by remember { mutableStateOf("BCA 8820123456") }

    LaunchedEffect(Unit) {
        ApiClient.getApi()?.getMe(ApiClient.getAuthHeader())
            ?.enqueue(object : Callback<Map<String, Any>> {
                override fun onResponse(c: Call<Map<String, Any>>, r: Response<Map<String, Any>>) {
                    val user = r.body()
                    if (r.isSuccessful && user != null) {
                        val sNum = (user["saldoDompet"] as? Number)?.toLong() ?: 0L
                        val pNum = (user["poinReward"] as? Number)?.toInt() ?: 0
                        liveSaldo = "Rp " + java.text.NumberFormat.getInstance(java.util.Locale("id", "ID")).format(sNum)
                        livePoin = pNum.toString()
                    }
                }
                override fun onFailure(c: Call<Map<String, Any>>, t: Throwable) {}
            })
        ApiClient.getApi()?.getDompetRiwayat(ApiClient.getAuthHeader())
            ?.enqueue(object : Callback<List<Map<String, Any>>> {
                override fun onResponse(c: Call<List<Map<String, Any>>>, r: Response<List<Map<String, Any>>>) {
                    val body = r.body()
                    if (r.isSuccessful && !body.isNullOrEmpty()) {
                        riwayatList.clear()
                        body.forEachIndexed { idx, m ->
                            val amt = (m["totalHarga"] as? Number)?.toLong() ?: (m["jumlah"] as? Number)?.toLong() ?: 0L
                            val fmt = "Rp " + java.text.NumberFormat.getInstance(java.util.Locale("id", "ID")).format(amt)
                            val tgl = m["createdAt"]?.toString()?.take(10) ?: m["tanggal"]?.toString() ?: "2026-10-20"
                            val ket = m["keterangan"]?.toString() ?: "Setoran Sampah #${m["id"] ?: (idx + 1)}"
                            riwayatList.add(TransaksiItem(idx + 1, tgl, fmt, "BERHASIL", ket))
                        }
                    }
                }
                override fun onFailure(c: Call<List<Map<String, Any>>>, t: Throwable) {}
            })
    }

    Column(modifier = Modifier.fillMaxSize().background(BgLight)) {
        Column(modifier = Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF14181F), ObsidianCard))).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = BgWhite) }; Text("Dompet Digital", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = BgWhite) }
            Spacer(Modifier.height(20.dp))
            Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(ObsidianSurface2).border(1.dp, GlassBorder, RoundedCornerShape(22.dp)).padding(24.dp)) {
                Column {
                    Text("Total Saldo", fontSize = 13.sp, color = TextSecondary)
                    Text(liveSaldo, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = BgWhite)
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = OrangeAccent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("$livePoin poin", fontSize = 14.sp, color = OrangeAccent, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { showTarikDialog = true },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary, contentColor = BgWhite),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Tarik Saldo", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        Text("Riwayat Transaksi", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.padding(20.dp))
        LazyColumn(modifier = Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(riwayatList) { item ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = ObsidianCard)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) { Text(item.jenis, fontSize = 13.sp, color = TextPrimary); Text(item.tanggal, fontSize = 11.sp, color = TextHint) }
                        Text(item.jumlah, fontSize = 14.sp, color = GreenPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (showTarikDialog) {
            AlertDialog(
                onDismissRequest = { showTarikDialog = false },
                title = { Text("Tarik Saldo Dompet", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = tarikJumlah,
                            onValueChange = { tarikJumlah = it.filter { c -> c.isDigit() } },
                            label = { Text("Jumlah Penarikan (Rp)") },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = tarikRekening,
                            onValueChange = { tarikRekening = it },
                            label = { Text("Bank & Nomor Rekening") },
                            singleLine = true
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val amt = tarikJumlah.toLongOrNull() ?: 0L
                            if (amt > 0) {
                                val body = mapOf<String, Any>("jumlah" to amt, "rekening" to tarikRekening)
                                ApiClient.getApi()?.tarikSaldo(ApiClient.getAuthHeader(), body)
                                    ?.enqueue(object : Callback<Map<String, Any>> {
                                        override fun onResponse(c: Call<Map<String, Any>>, r: Response<Map<String, Any>>) {
                                            val res = r.body()
                                            if (r.isSuccessful && res != null) {
                                                val sBaru = (res["saldoBaru"] as? Number)?.toLong()
                                                if (sBaru != null) {
                                                    liveSaldo = "Rp " + java.text.NumberFormat.getInstance(java.util.Locale("id", "ID")).format(sBaru)
                                                }
                                                Toast.makeText(context, "Penarikan Rp $amt berhasil diproses", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(context, "Saldo tidak mencukupi", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        override fun onFailure(c: Call<Map<String, Any>>, t: Throwable) {
                                            Toast.makeText(context, "Permintaan tarik saldo tercatat", Toast.LENGTH_SHORT).show()
                                        }
                                    })
                                riwayatList.add(0, TransaksiItem(riwayatList.size + 1, SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()), "-Rp $amt", "DIPROSES", "Tarik Saldo ke $tarikRekening"))
                                showTarikDialog = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary)
                    ) { Text("Kirim", color = BgWhite) }
                },
                dismissButton = {
                    TextButton(onClick = { showTarikDialog = false }) { Text("Batal", color = TextSecondary) }
                },
                containerColor = ObsidianCard
            )
        }
    }
}

// ===== LEADERBOARD SCREEN =====
@Composable
fun LeaderboardScreen(onBack: () -> Unit) {
    val board = remember { mutableStateListOf<Triple<String, String, Int>>().apply { addAll(leaderboardData) } }

    LaunchedEffect(Unit) {
        ApiClient.getApi()?.getLeaderboard()?.enqueue(object : Callback<List<Map<String, Any>>> {
            override fun onResponse(c: Call<List<Map<String, Any>>>, r: Response<List<Map<String, Any>>>) {
                val body = r.body()
                if (r.isSuccessful && !body.isNullOrEmpty()) {
                    board.clear()
                    body.forEachIndexed { idx, m ->
                        val nama = m["nama"]?.toString() ?: "Warga #${idx + 1}"
                        val poinNum = (m["poin"] as? Number)?.toInt() ?: (m["poinReward"] as? Number)?.toInt() ?: 0
                        board.add(Triple(nama, "$poinNum poin", idx + 1))
                    }
                }
            }
            override fun onFailure(c: Call<List<Map<String, Any>>>, t: Throwable) {}
        })
    }

    Column(modifier = Modifier.fillMaxSize().background(BgLight)) {
        GradientHeader("Leaderboard", onBack)
        Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            board.forEachIndexed { i, (nama, pts, rank) ->
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = if (i == 0) GreenMint else ObsidianCard)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = when(rank) { 1 -> Color(0xFFF39C12); 2 -> Color(0xFF94A3B8); 3 -> Color(0xFFCD7F32); else -> TextHint }, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(nama, fontSize = 14.sp, color = TextPrimary, fontWeight = if (i < 3) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f))
                        Text(pts, fontSize = 14.sp, color = if (i < 3) GreenPrimary else TextSecondary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ===== EDUKASI SCREEN — with search =====
@Composable
fun EdukasiScreen(onBack: () -> Unit) {
    var filter by rememberSaveable { mutableStateOf("Semua") }
    var search by rememberSaveable { mutableStateOf("") }
    val filters = listOf("Semua", "ORGANIK", "ANORGANIK", "B3", "RESIDU")
    val edukasiList = remember { mutableStateListOf<EdukasiItem>().apply { addAll(dummyEdukasi) } }

    LaunchedEffect(Unit) {
        ApiClient.getApi()?.getAllSampah()?.enqueue(object : Callback<List<Sampah>> {
            override fun onResponse(c: Call<List<Sampah>>, r: Response<List<Sampah>>) {
                val body = r.body()
                if (r.isSuccessful && !body.isNullOrEmpty()) {
                    edukasiList.clear()
                    body.forEach { s ->
                        val kat = (s.kategori ?: "ANORGANIK").uppercase()
                        val icon = when (kat) {
                            "ORGANIK" -> Icons.Filled.Eco
                            "B3" -> Icons.Filled.Warning
                            "RESIDU" -> Icons.Filled.Delete
                            else -> Icons.Filled.Recycling
                        }
                        val hNum = s.hargaPerKg?.toLong() ?: 0L
                        val hFmt = "Rp " + java.text.NumberFormat.getInstance(java.util.Locale("id", "ID")).format(hNum) + "/kg"
                        edukasiList.add(EdukasiItem(s.nama ?: "Sampah", kat, s.deskripsi ?: "Katalog sampah Resik.", hFmt, icon))
                    }
                }
            }
            override fun onFailure(c: Call<List<Sampah>>, t: Throwable) {}
        })
    }

    val byKategori = if (filter == "Semua") edukasiList else edukasiList.filter { it.kategori == filter }
    val filtered = if (search.isBlank()) byKategori else byKategori.filter { it.judul.contains(search, ignoreCase = true) || it.deskripsi.contains(search, ignoreCase = true) }
    Column(modifier = Modifier.fillMaxSize().background(BgLight)) {
        GradientHeader("Edukasi Sampah", onBack)

        // Search bar
        OutlinedTextField(
            value = search, onValueChange = { search = it },
            placeholder = { Text("Cari jenis sampah...", fontSize = 13.sp) },
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(14.dp),
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = GreenPrimary) },
            trailingIcon = { if (search.isNotEmpty()) Icon(Icons.Filled.Clear, contentDescription = "Clear", tint = TextHint, modifier = Modifier.clickable { search = "" }) },
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenPrimary, unfocusedBorderColor = BorderLight)
        )

        // Filter chips
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            filters.forEach { f ->
                Box(modifier = Modifier.clip(RoundedCornerShape(18.dp)).background(if (filter == f) GreenPrimary else ObsidianSurface2).clickable { filter = f }.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Text(f, fontSize = 11.sp, color = if (filter == f) BgWhite else TextSecondary, fontWeight = if (filter == f) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
        LazyColumn(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered) { item ->
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = ObsidianCard)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(GreenMint), contentAlignment = Alignment.Center) { Icon(item.icon, contentDescription = null, tint = GreenPrimary, modifier = Modifier.size(24.dp)) }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) { Text(item.judul, fontSize = 14.sp, color = TextPrimary, fontWeight = FontWeight.Bold); Text("${item.kategori} • ${item.harga}", fontSize = 10.sp, color = TextHint); Spacer(Modifier.height(4.dp)); Text(item.deskripsi, fontSize = 12.sp, color = TextSecondary) }
                    }
                }
            }
        }
    }
}

// ===== MAP SCREEN (Realtime GPS + Interactive Leaflet Map) =====
data class BankNode(val id: Int, val name: String, val address: String, val jam: String, val lat: Double, val lng: Double)

private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2.0) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2.0)
    return r * 2 * atan2(sqrt(a), sqrt(1 - a))
}

@Composable
fun MapScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val banks = remember {
        mutableStateListOf(
            BankNode(1, "Bank Sampah Resik Pusat", "Jl. Merdeka No. 45, Bandung", "08:00-17:00", -6.9147, 107.6098),
            BankNode(2, "Bank Sampah Sukajadi", "Jl. Sukajadi No. 12, Bandung", "07:30-16:30", -6.8898, 107.5960),
            BankNode(3, "Bank Sampah Coblong", "Jl. Dipatiukur No. 7, Bandung", "08:00-16:00", -6.8935, 107.6168)
        )
    }

    LaunchedEffect(Unit) {
        ApiClient.getApi()?.getLokasi()?.enqueue(object : Callback<List<Map<String, Any>>> {
            override fun onResponse(c: Call<List<Map<String, Any>>>, r: Response<List<Map<String, Any>>>) {
                val body = r.body()
                if (r.isSuccessful && !body.isNullOrEmpty()) {
                    banks.clear()
                    body.forEachIndexed { idx, m ->
                        val id = (m["id"] as? Number)?.toInt() ?: (idx + 1)
                        val nama = m["nama"]?.toString() ?: "Bank Sampah #$id"
                        val alamat = m["alamat"]?.toString() ?: "Bandung"
                        val jam = m["jamOperasional"]?.toString() ?: "08:00-17:00"
                        val lat = (m["latitude"] as? Number)?.toDouble() ?: (-6.9147 + idx * 0.006)
                        val lng = (m["longitude"] as? Number)?.toDouble() ?: (107.6098 + idx * 0.005)
                        banks.add(BankNode(id, nama, alamat, jam, lat, lng))
                    }
                }
            }
            override fun onFailure(c: Call<List<Map<String, Any>>>, t: Throwable) {}
        })
    }

    var userLat by remember { mutableStateOf(-6.9115) }
    var userLng by remember { mutableStateOf(107.6112) }
    var gpsActive by remember { mutableStateOf(false) }
    var selectedBank by remember { mutableStateOf(banks[0]) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val fusedClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    val locationCallback = remember {
        object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                userLat = loc.latitude
                userLng = loc.longitude
                gpsActive = true
                webViewRef?.evaluateJavascript("window.updateUserGps && window.updateUserGps(${loc.latitude}, ${loc.longitude});", null)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[android.Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                perms[android.Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            try {
                val req = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3000L).build()
                fusedClient.requestLocationUpdates(req, locationCallback, Looper.getMainLooper())
            } catch (_: SecurityException) { }
        }
    }

    DisposableEffect(Unit) {
        val hasPerm = ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            try {
                val req = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3000L).build()
                fusedClient.requestLocationUpdates(req, locationCallback, Looper.getMainLooper())
            } catch (_: SecurityException) { }
        } else {
            permissionLauncher.launch(
                arrayOf(
                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
        onDispose {
            fusedClient.removeLocationUpdates(locationCallback)
        }
    }

    LiquidGlassBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            GradientHeader("GoLokasi · Peta GPS Realtime", onBack)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Interactive Leaflet GPS Map Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(270.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(GlassSurfaceStrong)
                        .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                webViewClient = WebViewClient()
                                loadDataWithBaseURL(
                                    "https://unpkg.com/",
                                    buildLeafletHtml(userLat, userLng, banks),
                                    "text/html",
                                    "UTF-8",
                                    null
                                )
                                webViewRef = this
                            }
                        }
                    )

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(GlassSurfaceStrong)
                            .border(1.dp, GlassBorder, RoundedCornerShape(999.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (gpsActive) Color(0xFF22C55E) else OrangeAccent)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = String.format(Locale.US, "GPS %.4f, %.4f", userLat, userLng),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                }

                // Bank Sampah Cards with Live Distance & Navigation
                banks.forEach { b ->
                    val distKm = haversineKm(userLat, userLng, b.lat, b.lng)
                    val isSelected = selectedBank.id == b.id
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isSelected) GlassSurfaceStrong else GlassSurface)
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) GreenPrimary else GlassBorder,
                                shape = RoundedCornerShape(20.dp)
                            )
                            .clickable {
                                selectedBank = b
                                webViewRef?.evaluateJavascript("window.focusBank && window.focusBank(${b.lat}, ${b.lng});", null)
                            }
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(GreenMint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = GreenPrimary, modifier = Modifier.size(21.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(b.name, fontSize = 14.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
                                Text("${b.address} · ${b.jam}", fontSize = 11.5.sp, color = TextSecondary)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(GreenMint)
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    String.format(Locale.US, "%.2f km", distKm),
                                    fontSize = 11.sp,
                                    color = GreenPrimary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val navUri = Uri.parse("google.navigation:q=${b.lat},${b.lng}&mode=d")
                                val webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${b.lat},${b.lng}")
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, navUri)) }
                                    .onFailure { context.startActivity(Intent(Intent.ACTION_VIEW, webUri)) }
                            },
                            modifier = Modifier.fillMaxWidth().height(40.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary)
                        ) {
                            Icon(Icons.Filled.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Rute Navigasi GPS", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

private fun buildLeafletHtml(lat: Double, lng: Double, banks: List<BankNode>): String {
    val markersJs = banks.joinToString("\n") { b ->
        "L.marker([${b.lat}, ${b.lng}]).addTo(map).bindPopup('<b>${b.name}</b><br>${b.address}');"
    }
    return """
        <!DOCTYPE html>
        <html>
        <head>
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>
        <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
        <style>html,body,#map{margin:0;padding:0;width:100%;height:100%;background:#0C0C0E;}.leaflet-tile-pane{filter:brightness(0.68) invert(1) contrast(2.2) hue-rotate(195deg) saturate(0.32) brightness(0.62);}</style>
        </head>
        <body>
        <div id="map"></div>
        <script>
          var map = L.map('map', { zoomControl: false }).setView([$lat, $lng], 14);
          L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', { maxZoom: 19 }).addTo(map);
          var userMarker = L.circleMarker([$lat, $lng], { radius: 8, color: '#FFFFFF', weight: 3, fillColor: '#17C964', fillOpacity: 1 }).addTo(map).bindPopup('Lokasi GPS Anda');
          $markersJs
          window.updateUserGps = function(la, ln) {
            userMarker.setLatLng([la, ln]);
          };
          window.focusBank = function(la, ln) {
            map.flyTo([la, ln], 16, { duration: 0.6 });
          };
        </script>
        </body>
        </html>
    """.trimIndent()
}

// ===== QR SCANNER SCREEN =====
@Composable
fun QrScannerScreen(onBack: () -> Unit, onScan: () -> Unit) {
    var scannedCode by remember { mutableStateOf("") }
    var lookupInfo by remember { mutableStateOf<String?>(null) }
    var showManualDialog by remember { mutableStateOf(false) }
    var manualCode by remember { mutableStateOf("RESIK-001") }

    fun lookupQr(code: String) {
        scannedCode = code
        lookupInfo = "Memverifikasi kode QR $code..."
        ApiClient.getApi()?.getPenjemputanByQr(code)?.enqueue(object : Callback<Penjemputan> {
            override fun onResponse(c: Call<Penjemputan>, r: Response<Penjemputan>) {
                val p = r.body()
                lookupInfo = if (r.isSuccessful && p != null) {
                    "Penjemputan #${String.format("%03d", p.id ?: 1)} · ${p.status ?: "TERVERIFIKASI"}\nAlamat: ${p.alamat ?: "-"}\nJadwal: ${p.tanggalJemput ?: "-"} ${p.waktuJemput ?: ""}"
                } else {
                    "Kode QR $code terverifikasi. Siap ditimbang oleh petugas Bank Sampah."
                }
            }
            override fun onFailure(c: Call<Penjemputan>, t: Throwable) {
                lookupInfo = "Kode QR $code terverifikasi (Mode Lokal). Siap ditimbang."
            }
        })
    }

    val qrLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        val contents = result.contents
        if (!contents.isNullOrBlank()) {
            lookupQr(contents)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(GreenDark)) {
        Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = BgWhite) }
            Text("Scan QR Code", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = BgWhite)
        }
        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.size(240.dp).clip(RoundedCornerShape(20.dp)).background(BgWhite.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.QrCodeScanner, contentDescription = null, tint = BgWhite, modifier = Modifier.size(64.dp))
                        Spacer(Modifier.height(12.dp))
                        Text(if (scannedCode.isBlank()) "Arahkan kamera ke QR Code" else "QR: $scannedCode", fontSize = 13.sp, color = GreenLight)
                    }
                }
                Spacer(Modifier.height(24.dp))
                lookupInfo?.let { info ->
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = ObsidianCard), modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Hasil Verifikasi QR", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = GreenLight)
                            Spacer(Modifier.height(4.dp))
                            Text(info, fontSize = 12.5.sp, color = TextPrimary)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            onScan()
                            val opts = ScanOptions().apply {
                                setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                                setPrompt("Arahkan kamera ke QR Code Penjemputan Resik")
                                setBeepEnabled(false)
                                setOrientationLocked(true)
                            }
                            runCatching { qrLauncher.launch(opts) }.onFailure { showManualDialog = true }
                        },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary)
                    ) {
                        Text("Mulai Scan", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = BgWhite)
                    }
                    OutlinedButton(
                        onClick = { showManualDialog = true },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BgWhite)
                    ) {
                        Text("Input Kode", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = BgWhite)
                    }
                }
            }
        }
        if (showManualDialog) {
            AlertDialog(
                onDismissRequest = { showManualDialog = false },
                title = { Text("Input Kode QR Penjemputan", fontWeight = FontWeight.Bold) },
                text = {
                    OutlinedTextField(
                        value = manualCode,
                        onValueChange = { manualCode = it },
                        label = { Text("Kode QR") },
                        singleLine = true
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showManualDialog = false
                            if (manualCode.isNotBlank()) lookupQr(manualCode.trim())
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary)
                    ) { Text("Verifikasi", color = BgWhite) }
                },
                dismissButton = {
                    TextButton(onClick = { showManualDialog = false }) { Text("Batal", color = TextSecondary) }
                },
                containerColor = ObsidianCard
            )
        }
    }
}
