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
