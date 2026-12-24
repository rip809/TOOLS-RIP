package com.example.gameboosterdashboard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Dashboard()
                }
            }
        }
    }
}

@Composable
fun Dashboard() {
    var ram by remember { mutableIntStateOf(62) }
    var cpu by remember { mutableIntStateOf(48) }
    var boosting by remember { mutableStateOf(false) }
    var logs by remember { mutableStateOf(listOf("System ready", "Waiting for boost...")) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0F19))
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("GAME BOOSTER", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("Dashboard", color = Color(0xFF00E5FF), fontSize = 16.sp)

        StatusLogCard("RAM Usage", "$ram%")
        LinearProgressIndicator(progress = { ram / 100f }, modifier = Modifier.fillMaxWidth())
        StatusLogCard("CPU Usage", "$cpu%")
        LinearProgressIndicator(progress = { cpu / 100f }, modifier = Modifier.fillMaxWidth())

        Button(
            onClick = {
                if (!boosting) {
                    boosting = true
                    logs = logs + "Boosting started..."
                    scope.launch {
                        delay(1200)
                        ram = 34
                        cpu = 27
                        logs = logs + "RAM cleaned" + "Boost complete"
                        boosting = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853))
        ) {
            Text(if (boosting) "BOOSTING..." else "BOOST NOW", fontWeight = FontWeight.Bold)
        }

        Text("Status Log", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        logs.forEach { LogLine(it) }
    }
}

@Composable
fun StatusLogCard(title: String, value: String) {
    Surface(color = Color(0xFF151B2D), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, color = Color.White)
            Text(value, color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun LogLine(text: String) {
    Text("> $text", color = Color(0xFFB0BEC5), fontSize = 14.sp)
}
