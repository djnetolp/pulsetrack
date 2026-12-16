package com.pulsetrack.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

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
                PulseTrackApp()
            }
        }
    }
}

private val BgColor = Color(0xFF090D16)
private val CardBg = Color(0xFF111827)
private val LowBg = Color(0xFF0D1320)
private val BorderColor = Color(0xFF1E293B)
private val Cyan = Color(0xFF22D3EE)
private val Emerald = Color(0xFF10B981)
private val Amber = Color(0xFFF59E0B)
private val Violet = Color(0xFFA78BFA)
private val ErrorRed = Color(0xFFF87171)
private val Muted = Color(0xFF94A3B8)

@Composable
fun PulseTrackApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableIntStateOf(0) }
    var selectedDate by remember { mutableStateOf(PulseTrackStorage.todayKey()) }
    var refreshTick by remember { mutableIntStateOf(0) }

    val dayState = remember(selectedDate, refreshTick) {
        PulseTrackStorage.loadDay(context, selectedDate)
    }

    fun sync() {
        refreshTick++
        scope.launch { PulseTrackWidget().updateAll(context) }
    }

    Scaffold(
        containerColor = BgColor,
        bottomBar = {
            NavigationBar(containerColor = CardBg) {
                val items = listOf(
                    "Checklist" to Icons.Default.CheckCircle,
                    "Evolução" to Icons.Default.TrendingUp,
                    "Histórico" to Icons.Default.CalendarMonth,
                    "Metas" to Icons.Default.Tune
                )
                items.forEachIndexed { idx, (label, icon) ->
                    NavigationBarItem(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Cyan,
                            selectedTextColor = Cyan,
                            indicatorColor = Color(0xFF083344),
                            unselectedIconColor = Muted,
                            unselectedTextColor = Muted
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(BgColor)
        ) {
            // Top Bar with Date Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CardBg)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("PulseTrack", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SmallNavBtn("<") {
                        selectedDate = LocalDate.parse(selectedDate).minusDays(1).toString()
                    }
                    Text(
                        text = LocalDate.parse(selectedDate).format(DateTimeFormatter.ofPattern("dd/MM")),
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    SmallNavBtn(">") {
                        selectedDate = LocalDate.parse(selectedDate).plusDays(1).toString()
                    }
                    SmallNavBtn("Hoje") {
                        selectedDate = PulseTrackStorage.todayKey()
                    }
                }
            }

            when (activeTab) {
                0 -> ChecklistTab(dayState, selectedDate, onSync = { sync() })
                1 -> EvolutionTab(selectedDate, refreshTick, onOpenDate = { d ->
                    selectedDate = d
                    activeTab = 0
                }, onSync = { sync() })
                2 -> HistoryTab(refreshTick, onOpenDate = { d ->
                    selectedDate = d
                    activeTab = 0
                })
                3 -> SettingsTab(dayState, onSync = { sync() })
            }
        }
    }
}

@Composable
private fun SmallNavBtn(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(LowBg)
            .border(1.dp, BorderColor, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ChecklistTab(state: DayState, date: String, onSync: () -> Unit) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hidratação
        CardBlock {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Hidratação", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("${state.waterCups}/${state.waterGoal} copos (${state.waterCups * state.cupMl} ml)", color = Cyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (state.waterCups.toFloat() / state.waterGoal.coerceAtLeast(1)).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp)),
                color = Cyan,
                trackColor = BorderColor
            )
            Spacer(Modifier.height(10.dp))
            // Clickable cup pills
            val displayCups = maxOf(state.waterGoal, state.waterCups)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..displayCups).chunked(5).forEach { rowCups ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowCups.forEach { cup ->
                            val filled = cup <= state.waterCups
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (filled) Color(0xFF083344) else LowBg)
                                    .border(1.dp, if (filled) Cyan else BorderColor, RoundedCornerShape(8.dp))
                                    .clickable {
                                        val next = if (state.waterCups == cup) cup - 1 else cup
                                        PulseTrackStorage.setWaterCups(context, next, date)
                                        onSync()
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("$cup", color = if (filled) Cyan else Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        repeat(5 - rowCups.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { PulseTrackStorage.addWaterCup(context, -1, date); onSync() },
                    modifier = Modifier.weight(1f)
                ) { Text("- 1 copo", color = Color.White) }
                Button(
                    onClick = { PulseTrackStorage.addWaterCup(context, 1, date); onSync() },
                    modifier = Modifier.weight(1.5f),
                    colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Color(0xFF042F2E))
                ) { Text("+ Beber água", fontWeight = FontWeight.Bold) }
            }
        }

        // Treino do Dia + Alimentação
        CardBlock {
            Text("Treino do Dia", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Musculação", "Corrida", "Descanso").forEach { type ->
                    val selected = state.workoutTypes.contains(type)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) Color(0xFF064E3B) else LowBg)
                            .border(1.dp, if (selected) Emerald else BorderColor, RoundedCornerShape(10.dp))
                            .clickable { PulseTrackStorage.toggleWorkoutType(context, type, date); onSync() }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(type, color = if (selected) Color(0xFF6EE7B7) else Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (state.workoutTypes.contains("Musculação")) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.strengthTime,
                    onValueChange = { PulseTrackStorage.setString(context, "strength_time_$date", it, date); onSync() },
                    label = { Text("Musculação — Tempo (min)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }

            if (state.workoutTypes.contains("Corrida")) {
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Esteira", "Rua").forEach { loc ->
                        val active = state.runLocation == loc
                        TogglePill(loc, active, Emerald, Modifier.weight(1f)) {
                            PulseTrackStorage.setString(context, "run_loc_$date", if (active) "" else loc, date)
                            onSync()
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.runTime,
                        onValueChange = { PulseTrackStorage.setString(context, "run_time_$date", it, date); onSync() },
                        label = { Text("Tempo (min)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = state.runKm,
                        onValueChange = { PulseTrackStorage.setString(context, "run_km_$date", it, date); onSync() },
                        label = { Text("Distância (km)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { PulseTrackStorage.toggleWorkoutDone(context, date); onSync() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (state.workoutDone) Emerald else BorderColor,
                    contentColor = if (state.workoutDone) Color(0xFF022C22) else Color.White
                )
            ) {
                Text(if (state.workoutDone) "Treino concluído!" else "Marcar treino como concluído", fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(12.dp))
            Text("Alimentação do Dia", color = Color(0xFFCBD5E1), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TogglePill("Alimentação boa", state.dietGood, Amber, Modifier.weight(1f)) {
                    PulseTrackStorage.setBool(context, "diet_good_$date", !state.dietGood, date); onSync()
                }
                TogglePill("Fast food / Delivery", state.dietFastFood, ErrorRed, Modifier.weight(1f)) {
                    PulseTrackStorage.setBool(context, "diet_fast_$date", !state.dietFastFood, date); onSync()
                }
            }
        }

        // Bem-Estar & Lazer
        CardBlock {
            Text("Bem-Estar & Lazer", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = state.sleepHours,
                onValueChange = { PulseTrackStorage.setString(context, "sleep_$date", it, date); onSync() },
                label = { Text("Horas de sono") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(Modifier.height(8.dp))
            val habits = listOf(
                Triple("Leitura", "wb_reading_$date", state.reading to state.readingNote),
                Triple("Estudo de Vietnamita", "wb_vietnamese_$date", state.vietnamese to state.vietnameseNote),
                Triple("Videogame", "wb_videogame_$date", state.videogame to state.videogameNote),
                Triple("TV (Filmes / Shows)", "wb_tv_$date", state.tv to state.tvNote)
            )
            habits.forEach { (label, key, pair) ->
                val (checked, noteVal) = pair
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { PulseTrackStorage.setBool(context, key, it, date); onSync() },
                        colors = CheckboxDefaults.colors(checkedColor = Violet)
                    )
                    Text(label, color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    OutlinedTextField(
                        value = noteVal,
                        onValueChange = { PulseTrackStorage.setString(context, "${key}_note", it, date); onSync() },
                        modifier = Modifier.width(105.dp),
                        singleLine = true
                    )
                }
            }
        }

        // Anotações
        CardBlock {
            Text("Anotações do dia / treino", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = state.notes,
                onValueChange = { PulseTrackStorage.setString(context, "notes_$date", it, date); onSync() },
                modifier = Modifier.fillMaxWidth().heightIn(min = 90.dp)
            )
        }
    }
}

@Composable
private fun EvolutionTab(selectedDate: String, refreshTick: Int, onOpenDate: (String) -> Unit, onSync: () -> Unit) {
    val context = LocalContext.current
    val monday = remember(selectedDate) { PulseTrackStorage.mondayKey(selectedDate) }
    val weeklyGoal = PulseTrackStorage.getWeeklyWorkoutGoal(context)
    val weekDays = remember(monday, refreshTick) {
        val mDate = LocalDate.parse(monday)
        (0..6).map { PulseTrackStorage.loadDay(context, mDate.plusDays(it.toLong()).toString()) }
    }

    val workoutsCount = weekDays.count { it.isWorkoutSession() }
    val avgWater = weekDays.sumOf { it.waterCups } / 7.0
    val goodDietDays = weekDays.count { it.dietGood }
    val fastFoodDays = weekDays.count { it.dietFastFood }
    val effWeight = remember(monday, refreshTick) { PulseTrackStorage.getEffectiveWeeklyWeight(context, monday) }
    var weightInput by remember(monday, refreshTick) { mutableStateOf(effWeight?.first ?: "") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Evolução Semanal", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("Semana de $monday", color = Muted, fontSize = 13.sp)

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiCard("Treinos", "$workoutsCount/$weeklyGoal", "Meta ${weeklyGoal}x/sem", Emerald, Modifier.weight(1f))
            KpiCard("Média Água", "${"%.1f".format(avgWater)} copos", "Por dia na semana", Cyan, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiCard("Alim. Boa", "$goodDietDays dias", "$fastFoodDays fast food", Amber, Modifier.weight(1f))
            KpiCard(
                "Peso Semanal",
                effWeight?.let { "${it.first} kg" } ?: "—",
                if (effWeight?.second == true) "Repetido da sem. ant." else "1x por semana",
                Violet,
                Modifier.weight(1f)
            )
        }

        // Weekly Weight Bar
        CardBlock {
            Text("Atualizar Peso da Semana", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = weightInput,
                    onValueChange = { weightInput = it },
                    label = { Text("Peso (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Button(
                    onClick = {
                        PulseTrackStorage.saveWeeklyWeight(context, monday, weightInput)
                        onSync()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Violet, contentColor = Color.White)
                ) { Text("Salvar") }
            }
        }

        // 7-Day Consistency Grid
        CardBlock {
            Text("Consistência (Seg–Dom)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(Modifier.height(10.dp))
            val labels = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                weekDays.forEachIndexed { idx, d ->
                    val waterOk = d.waterCups >= (d.waterGoal * 0.8)
                    val trainOk = d.isWorkoutSession()
                    val dietOk = d.dietGood
                    val wbOk = d.sleepHours.isNotBlank() || d.reading || d.vietnamese || d.videogame || d.tv

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (d.date == selectedDate) Color(0xFF162032) else LowBg)
                            .border(1.dp, if (d.date == selectedDate) Cyan else BorderColor, RoundedCornerShape(10.dp))
                            .clickable { onOpenDate(d.date) }
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(labels[idx], color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Dot(if (waterOk) Cyan else BorderColor)
                            Dot(if (trainOk) Emerald else BorderColor)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Dot(if (dietOk) Amber else BorderColor)
                            Dot(if (wbOk) Violet else BorderColor)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryTab(refreshTick: Int, onOpenDate: (String) -> Unit) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf("Todos") }
    val allDates = remember(refreshTick) {
        PulseTrackStorage.getAllRecordedDates(context)
            .map { PulseTrackStorage.loadDay(context, it) }
            .filter { it.hasActivity() }
    }
    val filtered = allDates.filter { filter == "Todos" || it.workoutTypes.contains(filter) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Histórico", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Todos", "Musculação", "Corrida", "Descanso").forEach { f ->
                TogglePill(f, filter == f, Cyan, Modifier.weight(1f)) { filter = f }
            }
        }

        if (filtered.isEmpty()) {
            CardBlock {
                Text("Nenhum registro encontrado ainda.", color = Muted, fontSize = 14.sp)
            }
        } else {
            filtered.forEach { d ->
                CardBlock {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(d.date, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        TextButton(onClick = { onOpenDate(d.date) }) {
                            Text("Abrir", color = Cyan)
                        }
                    }
                    Text(
                        text = buildString {
                            append("Água: ${d.waterCups}/${d.waterGoal}")
                            if (d.workoutTypes.isNotEmpty()) append(" • ${d.workoutTypes.joinToString("+")}${if (d.workoutDone) " OK" else ""}")
                            if (d.dietGood) append(" • Alim. boa")
                            if (d.dietFastFood) append(" • Fast food")
                            if (d.sleepHours.isNotBlank()) append(" • Sono ${d.sleepHours}h")
                        },
                        color = Muted,
                        fontSize = 13.sp
                    )
                    if (d.notes.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(d.notes, color = Color.White, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsTab(state: DayState, onSync: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var waterGoal by remember { mutableStateOf(state.waterGoal.toString()) }
    var cupMl by remember { mutableStateOf(state.cupMl.toString()) }
    var weeklyGoal by remember { mutableStateOf(PulseTrackStorage.getWeeklyWorkoutGoal(context).toString()) }
    var alarmEnabled by remember { mutableStateOf(PulseTrackStorage.isAlarmEnabled(context)) }
    var alarmHour by remember { mutableStateOf(PulseTrackStorage.getAlarmHour(context).toString()) }
    var statusMsg by remember { mutableStateOf("") }

    val saveJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val json = PulseTrackStorage.exportAllAsJson(context)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                statusMsg = "Arquivo JSON salvo!"
            }.onFailure {
                statusMsg = "Erro ao salvar: ${it.message}"
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Metas & Configurações", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)

        CardBlock {
            Text("Metas Diárias & Semanais", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = waterGoal,
                    onValueChange = { waterGoal = it },
                    label = { Text("Copos/dia") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = cupMl,
                    onValueChange = { cupMl = it },
                    label = { Text("ml/copo") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = weeklyGoal,
                onValueChange = { weeklyGoal = it },
                label = { Text("Meta de treinos/semana") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    PulseTrackStorage.saveSettings(
                        context,
                        waterGoal.toIntOrNull() ?: 8,
                        cupMl.toIntOrNull() ?: 250,
                        weeklyGoal.toIntOrNull() ?: 5
                    )
                    statusMsg = "Metas salvas!"
                    onSync()
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = Color(0xFF022C22))
            ) { Text("Salvar Metas", fontWeight = FontWeight.Bold) }
        }

        // Alarme
        CardBlock {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Lembrete diário", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Switch(
                    checked = alarmEnabled,
                    onCheckedChange = {
                        alarmEnabled = it
                        val h = alarmHour.toIntOrNull() ?: 21
                        PulseTrackStorage.saveAlarm(context, it, h, 0)
                        if (it) AlarmScheduler.scheduleDaily(context, h, 0) else AlarmScheduler.cancelDaily(context)
                    }
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = alarmHour,
                    onValueChange = {
                        alarmHour = it
                        val h = it.toIntOrNull()
                        if (h != null && alarmEnabled) {
                            PulseTrackStorage.saveAlarm(context, true, h, 0)
                            AlarmScheduler.scheduleDaily(context, h, 0)
                        }
                    },
                    label = { Text("Hora (0–23)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedButton(onClick = { DailyReminderReceiver.showNotification(context) }) {
                    Text("Testar aviso", color = Amber)
                }
            }
        }

        // Exportar JSON para análise no Gemini
        CardBlock {
            Text("Exportar Dados (JSON)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                "Exporte seu histórico completo em JSON para enviar ao Gemini e analisar sua evolução.",
                color = Muted,
                fontSize = 12.sp
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    saveJsonLauncher.launch("pulsetrack_export_${LocalDate.now()}.json")
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Color(0xFF042F2E))
            ) { Text("Salvar arquivo .json", fontWeight = FontWeight.Bold) }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val json = PulseTrackStorage.exportAllAsJson(context)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "PulseTrack Export (${LocalDate.now()})")
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        context.startActivity(Intent.createChooser(intent, "Compartilhar JSON"))
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Compartilhar", color = Color.White) }
                OutlinedButton(
                    onClick = {
                        val json = PulseTrackStorage.exportAllAsJson(context)
                        clipboard.setText(AnnotatedString(json))
                        statusMsg = "JSON copiado para a área de transferência!"
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Copiar JSON", color = Cyan) }
            }
            if (statusMsg.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(statusMsg, color = Emerald, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun KpiCard(title: String, value: String, sub: String, accent: Color, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(CardBg)
            .border(1.dp, BorderColor, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Text(title, color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(4.dp))
        Text(value, color = accent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(sub, color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun Dot(color: Color) {
    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
}

@Composable
private fun CardBlock(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardBg)
            .border(1.dp, BorderColor, RoundedCornerShape(16.dp))
            .padding(16.dp),
        content = content
    )
}

@Composable
private fun TogglePill(label: String, active: Boolean, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) color.copy(alpha = 0.2f) else LowBg)
            .border(1.dp, if (active) color else BorderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (active) color else Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
