package com.pulsetrack.app

import android.content.Context
import java.time.LocalDate

data class DayState(
    val date: String,
    val waterCups: Int,
    val waterGoal: Int,
    val workoutTypes: Set<String>,
    val workoutDone: Boolean,
    val dietGood: Boolean,
    val dietFastFood: Boolean,
    val sleepHours: String,
    val reading: Boolean,
    val vietnamese: Boolean,
    val videogame: Boolean,
    val tv: Boolean
)

object PulseTrackStorage {
    private const val PREFS = "pulsetrack_prefs"

    fun todayKey(): String = LocalDate.now().toString()

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun loadDay(context: Context, date: String = todayKey()): DayState {
        val p = prefs(context)
        return DayState(
            date = date,
            waterCups = p.getInt("water_$date", 0),
            waterGoal = p.getInt("water_goal", 8),
            workoutTypes = p.getStringSet("workout_types_$date", emptySet()) ?: emptySet(),
            workoutDone = p.getBoolean("workout_done_$date", false),
            dietGood = p.getBoolean("diet_good_$date", false),
            dietFastFood = p.getBoolean("diet_fast_$date", false),
            sleepHours = p.getString("sleep_$date", "") ?: "",
            reading = p.getBoolean("wb_reading_$date", false),
            vietnamese = p.getBoolean("wb_vietnamese_$date", false),
            videogame = p.getBoolean("wb_videogame_$date", false),
            tv = p.getBoolean("wb_tv_$date", false)
        )
    }

    fun addWaterCup(context: Context, delta: Int, date: String = todayKey()) {
        val p = prefs(context)
        val current = p.getInt("water_$date", 0)
        p.edit().putInt("water_$date", (current + delta).coerceAtLeast(0)).apply()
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
    }

    fun setBool(context: Context, key: String, value: Boolean) {
        prefs(context).edit().putBoolean(key, value).apply()
    }

    fun setString(context: Context, key: String, value: String) {
        prefs(context).edit().putString(key, value).apply()
    }

    fun setWaterGoal(context: Context, goal: Int) {
        prefs(context).edit().putInt("water_goal", goal.coerceIn(1, 30)).apply()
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
            .putInt("alarm_hour", hour)
            .putInt("alarm_minute", minute)
            .apply()
    }
}
