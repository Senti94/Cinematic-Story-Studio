package com.autocall.calculator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF0A1020)
private val Panel = Color(0xFF1C2940)
private val Blue = Color(0xFF168BFF)
private val Cyan = Color(0xFF00E5FF)
private val White = Color(0xFFF3F7FF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AutoCallApp() }
    }
}

@Composable
fun AutoCallApp() {
    var display by remember { mutableStateOf("0") }
    var codeBuffer by remember { mutableStateOf("") }
    var unlocked by remember { mutableStateOf(false) }
    var equation by remember { mutableStateOf("") }

    MaterialTheme {
        Surface(Modifier.fillMaxSize(), color = Navy) {
            if (unlocked) {
                AutoCallDashboard(onBack = { unlocked = false })
            } else {
                Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(42.dp).background(Blue, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                                Text("A", color = White, fontWeight = FontWeight.Black, fontSize = 25.sp)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("CALCULATOR", color = White, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                                Text("Everyday calculator", color = Color.Gray, fontSize = 12.sp)
                            }
                        }
                        Spacer(Modifier.height(28.dp))
                        Text(equation, color = Color.Gray, fontSize = 20.sp, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
                        Text(display, color = White, fontSize = 48.sp, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
                    }
                    val rows = listOf(listOf("AC","⌫","%","÷"),listOf("7","8","9","×"),listOf("4","5","6","−"),listOf("1","2","3","+"),listOf("00","0",".","="))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                row.forEach { key ->
                                    val special = key in listOf("÷","×","−","+","=")
                                    Box(Modifier.weight(1f).height(66.dp).background(if (special) Blue else Panel, RoundedCornerShape(20.dp)).clickable {
                                        when (key) {
                                            "AC" -> { display = "0"; equation = ""; codeBuffer = "" }
                                            "⌫" -> { display = if (display.length > 1) display.dropLast(1) else "0"; codeBuffer = codeBuffer.dropLast(1) }
                                            "=" -> { equation = display; display = eval(display); codeBuffer = "" }
                                            else -> {
                                                display = if (display == "0" && key !in listOf(".", "+","−","×","÷")) key else display + key
                                                codeBuffer += key
                                                if (codeBuffer.endsWith("75897589")) { unlocked = true; codeBuffer = "" }
                                            }
                                        }
                                    }, contentAlignment = Alignment.Center) {
                                        Text(key, color = White, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun eval(s: String): String = try {
    val op = listOf("+","−","×","÷","%").firstOrNull { s.contains(it) && s.indexOf(it) > 0 } ?: return s
    val p = s.split(op); if (p.size != 2) return s
    val a = p[0].toDouble(); val b = p[1].toDouble()
    val n = when(op) { "+" -> a+b; "−" -> a-b; "×" -> a*b; "÷" -> if (b==0.0) return "Error" else a/b; else -> a%b }
    if (!n.isFinite()) "Error" else if (n % 1.0 == 0.0) n.toLong().toString() else n.toString()
} catch (_: Exception) { s }

@Composable
fun AutoCallDashboard(onBack: () -> Unit) {
    var autoAnswer by remember { mutableStateOf(false) }
    var approvedOnly by remember { mutableStateOf(true) }
    Column(Modifier.fillMaxSize().background(Navy).padding(22.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("‹", color = Cyan, fontSize = 34.sp, modifier = Modifier.clickable { onBack() }.padding(end = 12.dp))
            Column {
                Text("AutoCall", color = White, fontSize = 29.sp, fontWeight = FontWeight.Bold)
                Text("Private calling dashboard", color = Color.Gray, fontSize = 13.sp)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
            Column(Modifier.padding(18.dp)) {
                Text("Auto-answer preferences", color = White, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) { Text("Auto-answer enabled", color = White, modifier = Modifier.weight(1f)); Switch(autoAnswer, { autoAnswer = it }) }
                Row(verticalAlignment = Alignment.CenterVertically) { Text("Approved contacts only", color = White, modifier = Modifier.weight(1f)); Switch(approvedOnly, { approvedOnly = it }) }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
            Column(Modifier.padding(18.dp)) {
                Text("Calling status", color = White, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp)); Text("Not connected", color = Color.Gray)
                Text("Calling engine not yet integrated in this prototype.", color = Color.Gray, fontSize = 13.sp)
            }
        }
        Text("Auto-answer is a local preference prototype. Real calls require a calling backend and explicit setup on each participating device. No hidden microphone or camera activation.", color = Color.Gray, fontSize = 13.sp)
        Spacer(Modifier.weight(1f))
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back to Calculator") }
    }
}