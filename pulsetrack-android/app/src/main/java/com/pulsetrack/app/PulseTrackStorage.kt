package com.pulsetrack.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class DayState(
    val date: String,
    val waterCups: Int,
    val waterGoal: Int,
    val cupMl: Int,
    val workoutTypes: Set<String>,
    val workoutDone: Boolean,
    val strengthTime: String,
    val runLocation: String,
    val runTime: String,
    val runKm: String,
    val dietGood: Boolean,
    val dietFastFood: Boolean,
    val sleepHours: String,
    val reading: Boolean,
    val readingNote: String,
    val vietnamese: Boolean,
    val vietnameseNote: String,
    val videogame: Boolean,
    val videogameNote: String,
    val tv: Boolean,
    val tvNote: String,
    val notes: String
) {
    fun hasActivity(): Boolean =
        waterCups > 0 || workoutTypes.isNotEmpty() || workoutDone ||
            dietGood || dietFastFood || sleepHours.isNotBlank() ||
            reading || vietnamese || videogame || tv || notes.isNotBlank()

    fun isWorkoutSession(): Boolean =
        workoutDone && workoutTypes.any { it != "Descanso" }
}

object PulseTrackStorage {
    private const val PREFS = "pulsetrack_prefs"

    fun todayKey(): String = LocalDate.now().toString()

    fun mondayKey(dateStr: String): String {
        val d = LocalDate.parse(dateStr)
        return d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toString()
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun registerDate(context: Context, date: String) {
        val p = prefs(context)
        val set = p.getStringSet("recorded_dates", emptySet())?.toMutableSet() ?: mutableSetOf()
        if (!set.contains(date)) {
            set.add(date)
            p.edit().putStringSet("recorded_dates", set).apply()
        }
    }

    fun getAllRecordedDates(context: Context): List<String> {
        val p = prefs(context)
        val set = p.getStringSet("recorded_dates", emptySet()) ?: emptySet()
        return set.sortedDescending()
    }

    fun loadDay(context: Context, date: String = todayKey()): DayState {
        val p = prefs(context)
        return DayState(
            date = date,
            waterCups = p.getInt("water_$date", 0),
            waterGoal = p.getInt("water_goal", 8),
            cupMl = p.getInt("cup_ml", 250),
            workoutTypes = p.getStringSet("workout_types_$date", emptySet()) ?: emptySet(),
            workoutDone = p.getBoolean("workout_done_$date", false),
            strengthTime = p.getString("strength_time_$date", "") ?: "",
            runLocation = p.getString("run_loc_$date", "") ?: "",
            runTime = p.getString("run_time_$date", "") ?: "",
            runKm = p.getString("run_km_$date", "") ?: "",
            dietGood = p.getBoolean("diet_good_$date", false),
            dietFastFood = p.getBoolean("diet_fast_$date", false),
            sleepHours = p.getString("sleep_$date", "") ?: "",
            reading = p.getBoolean("wb_reading_$date", false),
            readingNote = p.getString("wb_reading_note_$date", "") ?: "",
            vietnamese = p.getBoolean("wb_vietnamese_$date", false),
            vietnameseNote = p.getString("wb_vietnamese_note_$date", "") ?: "",
            videogame = p.getBoolean("wb_videogame_$date", false),
            videogameNote = p.getString("wb_videogame_note_$date", "") ?: "",
            tv = p.getBoolean("wb_tv_$date", false),
            tvNote = p.getString("wb_tv_note_$date", "") ?: "",
            notes = p.getString("notes_$date", "") ?: ""
        )
    }

    fun addWaterCup(context: Context, delta: Int, date: String = todayKey()) {
        val p = prefs(context)
        val current = p.getInt("water_$date", 0)
        p.edit().putInt("water_$date", (current + delta).coerceAtLeast(0)).apply()
        registerDate(context, date)
    }

    fun setWaterCups(context: Context, cups: Int, date: String = todayKey()) {
        prefs(context).edit().putInt("water_$date", cups.coerceAtLeast(0)).apply()
        registerDate(context, date)
    }

    fun toggleWorkoutDone(context: Context, date: String = todayKey()) {
        val p = prefs(context)
        val current = p.getBoolean("workout_done_$date", false)
        val types = p.getStringSet("workout_types_$date", emptySet())?.toMutableSet() ?: mutableSetOf()
        if (!current && types.isEmpty()) {
            types.add("Musculação")
            p.edit().putStringSet("workout_types_$date", types).apply()
        }
        p.edit().putBoolean("workout_done_$date", !current).apply()
        registerDate(context, date)
    }

    fun toggleWorkoutType(context: Context, type: String, date: String = todayKey()) {
        val p = prefs(context)
        val current = p.getStringSet("workout_types_$date", emptySet())?.toMutableSet() ?: mutableSetOf()
        if (type == "Descanso") {
            if (current.contains("Descanso")) current.clear() else {
                current.clear()
                current.add("Descanso")
            }
        } else {
            current.remove("Descanso")
            if (current.contains(type)) current.remove(type) else current.add(type)
        }
        p.edit().putStringSet("workout_types_$date", current).apply()
        registerDate(context, date)
    }

    fun toggleDietGood(context: Context, date: String = todayKey()) {
        val p = prefs(context)
        val cur = p.getBoolean("diet_good_$date", false)
        p.edit().putBoolean("diet_good_$date", !cur).apply()
        registerDate(context, date)
    }

    fun setBool(context: Context, key: String, value: Boolean, date: String = todayKey()) {
        prefs(context).edit().putBoolean(key, value).apply()
        registerDate(context, date)
    }

    fun setString(context: Context, key: String, value: String, date: String = todayKey()) {
        prefs(context).edit().putString(key, value).apply()
        registerDate(context, date)
    }

    fun getWeeklyWorkoutGoal(context: Context): Int =
        prefs(context).getInt("weekly_workout_goal", 5)

    fun saveSettings(context: Context, waterGoal: Int, cupMl: Int, weeklyGoal: Int) {
        prefs(context).edit()
            .putInt("water_goal", waterGoal.coerceIn(1, 30))
            .putInt("cup_ml", cupMl.coerceIn(50, 1000))
            .putInt("weekly_workout_goal", weeklyGoal.coerceIn(1, 7))
            .apply()
    }

    fun saveWeeklyWeight(context: Context, monday: String, weight: String) {
        prefs(context).edit().putString("weight_$monday", weight.trim()).apply()
    }

    // Returns Pair(weightString, isInheritedFromPreviousWeek)
    fun getEffectiveWeeklyWeight(context: Context, monday: String): Pair<String, Boolean>? {
        val p = prefs(context)
        val direct = p.getString("weight_$monday", "") ?: ""
        if (direct.isNotBlank()) return direct to false

        val prev = p.all.entries
            .filter { it.key.startsWith("weight_") && it.key.removePrefix("weight_") < monday }
            .mapNotNull { entry ->
                val v = entry.value as? String
                if (!v.isNullOrBlank()) entry.key.removePrefix("weight_") to v else null
            }
            .maxByOrNull { it.first }
        return prev?.let { it.second to true }
    }

    fun isAlarmEnabled(context: Context): Boolean =
        prefs(context).getBoolean("alarm_enabled", true)

    fun getAlarmHour(context: Context): Int =
        prefs(context).getInt("alarm_hour", 21)

    fun getAlarmMinute(context: Context): Int =
        prefs(context).getInt("alarm_minute", 0)

    fun saveAlarm(context: Context, enabled: Boolean, hour: Int, minute: Int) {
        prefs(context).edit()
            .putBoolean("alarm_enabled", enabled)
            .putInt("alarm_hour", hour.coerceIn(0, 23))
            .putInt("alarm_minute", minute.coerceIn(0, 59))
            .apply()
    }


    fun exportAllAsJson(context: Context): String {
        val p = prefs(context)
        val root = JSONObject()
        root.put("exportedAt", todayKey())

        val goals = JSONObject().apply {
            put("waterGoalCups", p.getInt("water_goal", 8))
            put("cupMl", p.getInt("cup_ml", 250))
            put("weeklyWorkoutGoal", getWeeklyWorkoutGoal(context))
        }
        root.put("goals", goals)

        val weightsObj = JSONObject()
        p.all.entries
            .filter { it.key.startsWith("weight_") }
            .sortedBy { it.key }
            .forEach { entry ->
                val v = (entry.value as? String)?.trim() ?: ""
                if (v.isNotEmpty()) {
                    weightsObj.put(entry.key.removePrefix("weight_"), v)
                }
            }
        root.put("weeklyWeightsKg", weightsObj)

        val dates = (p.getStringSet("recorded_dates", emptySet()) ?: emptySet()).sorted()
        val daysArr = JSONArray()
        for (date in dates) {
            val d = loadDay(context, date)
            val obj = JSONObject().apply {
                put("date", d.date)
                put("waterCups", d.waterCups)
                put("waterLiters", (d.waterCups * d.cupMl) / 1000.0)
                put("workoutTypes", JSONArray(d.workoutTypes.toList()))
                put("workoutDone", d.workoutDone)
                if (d.strengthTime.isNotBlank()) put("strengthTimeMin", d.strengthTime)
                if (d.runLocation.isNotBlank()) put("runLocation", d.runLocation)
                if (d.runTime.isNotBlank()) put("runTimeMin", d.runTime)
                if (d.runKm.isNotBlank()) put("runKm", d.runKm)
                put("dietGood", d.dietGood)
                put("dietFastFood", d.dietFastFood)
                if (d.sleepHours.isNotBlank()) put("sleepHours", d.sleepHours)
                put("reading", d.reading)
                if (d.readingNote.isNotBlank()) put("readingNote", d.readingNote)
                put("vietnamese", d.vietnamese)
                if (d.vietnameseNote.isNotBlank()) put("vietnameseNote", d.vietnameseNote)
                put("videogame", d.videogame)
                if (d.videogameNote.isNotBlank()) put("videogameNote", d.videogameNote)
                put("tv", d.tv)
                if (d.tvNote.isNotBlank()) put("tvNote", d.tvNote)
                if (d.notes.isNotBlank()) put("notes", d.notes)
            }
            daysArr.put(obj)
        }
        root.put("days", daysArr)
        return root.toString(2)
    }

    fun clearAll(context: Context) {
        prefs(context).edit().clear().apply()
    }
}
