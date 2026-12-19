package com.companionai.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.companionai.app.core.model.EmotionType
import com.companionai.app.core.model.GestureType
import com.companionai.app.ui.theme.AccentAmber
import com.companionai.app.ui.theme.AccentCyan
import com.companionai.app.ui.theme.InkPrimary
import com.companionai.app.ui.theme.InkSecondary
import com.companionai.app.ui.theme.StudioBorder
import com.companionai.app.ui.theme.StudioObsidian
import com.companionai.app.ui.theme.StudioSurfaceElevated

@Composable
fun RigTestPanel(
    currentEmotion: EmotionType,
    onSetEmotion: (EmotionType, Float) -> Unit,
    onTriggerGesture: (GestureType) -> Unit,
    onPickTestAudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    var intensity by remember { mutableFloatStateOf(0.8f) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = StudioSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, StudioBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "UJI EKSPRESI, GESTUR & LIP-SYNC",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary
                )
                Text(
                    text = "Intensitas ${String.format("%.2f", intensity)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AccentCyan
                )
            }

            Slider(
                value = intensity,
                onValueChange = {
                    intensity = it
                    onSetEmotion(currentEmotion, it)
                },
                valueRange = 0.1f..1.0f,
                colors = SliderDefaults.colors(
                    thumbColor = AccentCyan,
                    activeTrackColor = AccentCyan
                )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EmotionType.entries.forEach { emo ->
                    val selected = emo == currentEmotion
                    Surface(
                        onClick = { onSetEmotion(emo, intensity) },
                        color = if (selected) AccentCyan.copy(alpha = 0.18f) else StudioObsidian,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (selected) AccentCyan else StudioBorder)
                    ) {
                        Text(
                            text = emo.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) AccentCyan else InkSecondary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GestureType.entries.filter { it != GestureType.NONE }.forEach { gesture ->
                    Surface(
                        onClick = { onTriggerGesture(gesture) },
                        color = AccentAmber.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, AccentAmber.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = gesture.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = InkPrimary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = onPickTestAudio,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.dp, StudioBorder)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AudioFile,
                    contentDescription = "Uji Audio",
                    tint = AccentCyan,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Putar Audio Tes Lokal (Lip-Sync PCM)", style = MaterialTheme.typography.labelMedium, color = InkPrimary)
            }
        }
    }
}
