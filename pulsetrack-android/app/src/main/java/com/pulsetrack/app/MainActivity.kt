package com.pulsetrack.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val notifPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (PulseTrackStorage.isAlarmEnabled(this)) {
            AlarmScheduler.scheduleDaily(
                this,
                PulseTrackStorage.getAlarmHour(this),
                PulseTrackStorage.getAlarmMinute(this)
            )
        }

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Color(0xFF090D16),
                    surface = Color(0xFF111827),
                    primary = Color(0xFF22D3EE),
                    secondary = Color(0xFF10B981)
                )
            ) {
                PulseTrackScreen()
            }
        }
    }
}

@Composable
fun PulseTrackScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val today = remember { PulseTrackStorage.todayKey() }
    var state by remember { mutableStateOf(PulseTrackStorage.loadDay(context, today)) }
    var alarmEnabled by remember { mutableStateOf(PulseTrackStorage.isAlarmEnabled(context)) }
    var alarmHour by remember { mutableStateOf(PulseTrackStorage.getAlarmHour(context)) }

    fun sync() {
        state = PulseTrackStorage.loadDay(context, today)
        scope.launch { PulseTrackWidget().updateAll(context) }
    }

    val bg = Color(0xFF090D16)
    val cardBg = Color(0xFF111827)
    val border = Color(0xFF1E293B)
    val cyan = Color(0xFF22D3EE)
    val emerald = Color(0xFF10B981)
    val amber = Color(0xFFF59E0B)
    val violet = Color(0xFFA78BFA)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("PulseTrack", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("Checklist diário sincronizado com o widget", color = Color(0xFF94A3B8), fontSize = 13.sp)

        // Hidratação
        CardBlock(cardBg, border) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Hidratação", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Text("${state.waterCups}/${state.waterGoal} copos", color = cyan, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (state.waterCups.toFloat() / state.waterGoal.coerceAtLeast(1)).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp)),
                color = cyan,
                trackColor = Color(0xFF1E293B)
            )
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { PulseTrackStorage.addWaterCup(context, -1); sync() },
                    modifier = Modifier.weight(1f)
                ) { Text("- 1 copo", color = Color.White) }
                Button(
                    onClick = { PulseTrackStorage.addWaterCup(context, 1); sync() },
                    modifier = Modifier.weight(1.5f),
                    colors = ButtonDefaults.buttonColors(containerColor = cyan, contentColor = Color(0xFF042F2E))
                ) { Text("+ Beber água", fontWeight = FontWeight.Bold) }
            }
        }

        // Treino & Alimentação
        CardBlock(cardBg, border) {
            Text("Treino do Dia", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Musculação", "Corrida", "Descanso").forEach { type ->
                    val selected = state.workoutTypes.contains(type)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) Color(0xFF064E3B) else Color(0xFF0D1320))
                            .border(1.dp, if (selected) emerald else border, RoundedCornerShape(10.dp))
                            .clickable { PulseTrackStorage.toggleWorkoutType(context, type); sync() }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(type, color = if (selected) Color(0xFF6EE7B7) else Color(0xFF94A3B8), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { PulseTrackStorage.toggleWorkoutDone(context); sync() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (state.workoutDone) emerald else Color(0xFF1E293B),
                    contentColor = if (state.workoutDone) Color(0xFF022C22) else Color.White
                )
            ) {
                Text(if (state.workoutDone) "Treino concluído!" else "Marcar treino como concluído", fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(12.dp))
            Text("Alimentação do Dia", color = Color(0xFFCBD5E1), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TogglePill("Alimentação boa", state.dietGood, amber, Modifier.weight(1f)) {
                    PulseTrackStorage.setBool(context, "diet_good_$today", !state.dietGood); sync()
                }
                TogglePill("Fast food / Delivery", state.dietFastFood, Color(0xFFF87171), Modifier.weight(1f)) {
                    PulseTrackStorage.setBool(context, "diet_fast_$today", !state.dietFastFood); sync()
                }
            }
        }

        // Bem-Estar
        CardBlock(cardBg, border) {
            Text("Bem-Estar & Lazer", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = state.sleepHours,
                onValueChange = { PulseTrackStorage.setString(context, "sleep_$today", it); sync() },
                label = { Text("Horas de sono") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(Modifier.height(8.dp))
            val habits = listOf(
                Triple("Leitura", "wb_reading_$today", state.reading),
                Triple("Estudo de Vietnamita", "wb_vietnamese_$today", state.vietnamese),
                Triple("Videogame", "wb_videogame_$today", state.videogame),
                Triple("TV (Filmes / Shows)", "wb_tv_$today", state.tv)
            )
            habits.forEach { (label, key, checked) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { PulseTrackStorage.setBool(context, key, !checked); sync() }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { PulseTrackStorage.setBool(context, key, it); sync() },
                        colors = CheckboxDefaults.colors(checkedColor = violet)
                    )
                    Text(label, color = Color.White, fontSize = 14.sp)
                }
            }
        }

        // Alarme 21:00
        CardBlock(cardBg, border) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Lembrete diário (${String.format("%02d:00", alarmHour)})", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("Notificação para inserir dados do dia", color = Color(0xFF94A3B8), fontSize = 12.sp)
                }
                Switch(
                    checked = alarmEnabled,
                    onCheckedChange = { enabled ->
                        alarmEnabled = enabled
                        PulseTrackStorage.saveAlarm(context, enabled, alarmHour, 0)
                        if (enabled) AlarmScheduler.scheduleDaily(context, alarmHour, 0)
                        else AlarmScheduler.cancelDaily(context)
                    }
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { DailyReminderReceiver.showNotification(context) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Testar notificação agora", color = amber) }
        }
    }
}

@Composable
private fun CardBlock(bg: Color, border: Color, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(16.dp))
            .padding(16.dp),
        content = content
    )
}

@Composable
private fun TogglePill(label: String, active: Boolean, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) color.copy(alpha = 0.2f) else Color(0xFF0D1320))
            .border(1.dp, if (active) color else Color(0xFF1E293B), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (active) color else Color(0xFF94A3B8), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
