package com.example.gameboosterdashboard

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val BgDark = Color(0xFF0B0D12)
private val CardDark = Color(0xFF12161F)
private val AccentGreen = Color(0xFF34C759)
private val AccentPurple = Color(0xFF7C4DFF)
private val TextMuted = Color(0xFF8E95A5)

data class LogSection(val title: String, val status: String, val lines: List<String>)
data class DeviceSnapshot(val sections: List<LogSection>, val score: Int, val availableRamMb: Long, val batteryTempC: Float, val networkLabel: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = BgDark, surface = CardDark, primary = AccentGreen)) {
                Surface(modifier = Modifier.fillMaxSize(), color = BgDark) { BoosterDashboardScreen() }
            }
        }
    }
}

private fun readDeviceSnapshot(context: Context): DeviceSnapshot {
    val brightness = runCatching { Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS) }.getOrDefault(-1)
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val caps = cm.getNetworkCapabilities(cm.activeNetwork)
    val networkLabel = when {
        caps == null -> "offline"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "cellular"
        else -> "connected"
    }
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    am.getMemoryInfo(memInfo)
    val availMb = memInfo.availMem / (1024L * 1024L)
    val totalMb = memInfo.totalMem / (1024L * 1024L)
    val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val tempC = (batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
    var score = 70
    if (totalMb > 0 && availMb.toFloat() / totalMb.toFloat() >= 0.25f) score += 15
    if (tempC in 1f..40f) score += 10
    if (networkLabel != "offline") score += 5
    val sections = listOf(
        LogSection("Display", "Checked", listOf("reading system brightness value...", "screen brightness level: ${if (brightness >= 0) "$brightness / 255" else "unavailable"}", "display check finished")),
        LogSection("Network", "Checked", listOf("checking active transport...", "active interface: $networkLabel", "network status recorded")),
        LogSection("Game", "Ready", listOf("target packages: com.dts.freefireth / com.dts.freefiremax", "available memory: ${availMb}MB / ${totalMb}MB", "battery temperature: ${tempC}C"))
    )
    return DeviceSnapshot(sections, score.coerceIn(0, 100), availMb, tempC, networkLabel)
}

private fun launchFreeFire(context: Context): Boolean {
    for (pkg in listOf("com.dts.freefiremax",
"com.dts.freefireth")) {
        val intent = context.packageManager.getLaunchIntentForPackage(pkg)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return true
        }
    }
    return false
}

@Composable
fun BoosterDashboardScreen() {
    val context = LocalContext.current
    var runKey by remember { mutableIntStateOf(0) }
    val snapshot = remember(runKey) { readDeviceSnapshot(context) }
    var visibleLines by remember(runKey) { mutableIntStateOf(0) }
    var launchNote by remember { mutableStateOf<String?>(null) }
    val totalLines = snapshot.sections.sumOf { it.lines.size }
    LaunchedEffect(runKey) {
        for (i in 1..totalLines) { delay(220); visibleLines = i }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (visibleLines >= totalLines) "Done" else "Scanning", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Text("Scan ulang", color = AccentPurple, fontSize = 14.sp, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { runKey++ }.padding(horizontal = 8.dp, vertical = 4.dp))
        }
        LinearProgressIndicator(progress = { if (totalLines == 0) 1f else visibleLines.toFloat() / totalLines }, modifier = Modifier.fillMaxWidth().height(3.dp), color = AccentPurple, trackColor = CardDark)
        var consumed = 0
        snapshot.sections.forEach { section ->
            val count = (visibleLines - consumed).coerceIn(0, section.lines.size)
            consumed += section.lines.size
            StatusLogCard(section.title, section.status, section.lines.take(count))
        }
                Button(onClick = {
            launchNote = if (launchFreeFire(context)) null else "Free Fire teu kapanggih di HP ieu"
        }, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = AccentPurple)) {height(56.dp)) {
            Text("Launch Free Fire", fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
        launchNote?.let { Text(it, color = Color(0xFFFF8A80), fontSize = 14.sp) }
        Text("Catatan: aplikasi ieu ngan maca info HP jeung muka game. Teu ngarobah FPS, ping, atawa setting game.", color = Color.Gray, fontSize = 12.sp)
    }
}

@Composable
fun StatusLogCard(title: String, status: String, lines: List<String>) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(CardDark).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(status, color = AccentGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(Color(0xFF123524)).padding(horizontal = 10.dp, vertical = 4.dp))
        }
        lines.forEach { LogLine(it) }
    }
}

@Composable
fun LogLine(text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text("✓ ", color = AccentGreen, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(text, color = Color(0xFFD6D6E0), fontSize = 14.sp)
    }
}
import kotlinx.coroutines.delay
import androidx.compose.material3.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.*

class MainActivity : ComponentActivity() {
