package com.pulsetrack.app

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

class PulseTrackWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PulseTrackWidget()
}

class AddWaterAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        PulseTrackStorage.addWaterCup(context, 1)
        PulseTrackWidget().updateAll(context)
    }
}

class MinusWaterAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        PulseTrackStorage.addWaterCup(context, -1)
        PulseTrackWidget().updateAll(context)
    }
}

class ToggleWorkoutAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        PulseTrackStorage.toggleWorkoutDone(context)
        PulseTrackWidget().updateAll(context)
    }
}

class PulseTrackWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = PulseTrackStorage.loadDay(context)
        provideContent {
            WidgetContent(state)
        }
    }

    @Composable
    private fun WidgetContent(state: DayState) {
        val bg = ColorProvider(Color(0xFF090D16))
        val cardBg = ColorProvider(Color(0xFF111827))
        val cyanBg = ColorProvider(Color(0xFF083344))
        val cyanText = ColorProvider(Color(0xFF67E8F9))
        val emeraldBg = ColorProvider(Color(0xFF064E3B))
        val emeraldText = ColorProvider(Color(0xFF6EE7B7))
        val slateText = ColorProvider(Color(0xFFF8FAFC))
        val mutedText = ColorProvider(Color(0xFF94A3B8))

        val workoutLabel = if (state.workoutTypes.isEmpty()) "Treino" else state.workoutTypes.joinToString(" + ")

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(bg)
                .cornerRadius(16.dp)
                .padding(12.dp)
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PulseTrack",
                    style = TextStyle(color = slateText, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = "${state.waterCups}/${state.waterGoal} copos",
                    style = TextStyle(color = cyanText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                )
            }

            Spacer(modifier = GlanceModifier.height(10.dp))

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // -1 Cup
                Box(
                    modifier = GlanceModifier
                        .background(cardBg)
                        .cornerRadius(10.dp)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .clickable(actionRunCallback<MinusWaterAction>()),
                    contentAlignment = Alignment.Center
                ) {
                    Text("-1", style = TextStyle(color = mutedText, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                }

                Spacer(modifier = GlanceModifier.width(6.dp))

                // +1 Cup
                Box(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .background(cyanBg)
                        .cornerRadius(10.dp)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .clickable(actionRunCallback<AddWaterAction>()),
                    contentAlignment = Alignment.Center
                ) {
                    Text("+1 Copo", style = TextStyle(color = cyanText, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                }

                Spacer(modifier = GlanceModifier.width(6.dp))

                // Workout Toggle
                Box(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .background(if (state.workoutDone) emeraldBg else cardBg)
                        .cornerRadius(10.dp)
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                        .clickable(actionRunCallback<ToggleWorkoutAction>()),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (state.workoutDone) "$workoutLabel OK" else workoutLabel,
                        style = TextStyle(
                            color = if (state.workoutDone) emeraldText else mutedText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
