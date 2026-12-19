package com.companionai.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.companionai.app.core.model.TtsMode
import com.companionai.app.ui.theme.AccentAmber
import com.companionai.app.ui.theme.AccentCrimson
import com.companionai.app.ui.theme.AccentCyan
import com.companionai.app.ui.theme.AccentEmerald
import com.companionai.app.ui.theme.InkMuted
import com.companionai.app.ui.theme.InkPrimary
import com.companionai.app.ui.theme.InkSecondary
import com.companionai.app.ui.theme.StudioBorder
import com.companionai.app.ui.theme.StudioObsidian
import com.companionai.app.ui.theme.StudioSurface
import com.companionai.app.ui.theme.StudioSurfaceElevated
import org.koin.androidx.compose.koinViewModel

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = koinViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val maskedKeys by viewModel.maskedKeys.collectAsStateWithLifecycle()
    val testStatus by viewModel.testStatus.collectAsStateWithLifecycle()
    val diagnostics by viewModel.diagnostics.collectAsStateWithLifecycle()

    val keyDrafts = remember { mutableStateMapOf<String, String>() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioObsidian)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column {
            Text("Setelan & Diagnostik", style = MaterialTheme.typography.headlineSmall)
            Text(
                "BYOK Free Tier API, rantai fallback, suara, dan kalibrasi avatar",
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
        }

        // Security note
        Surface(
            color = AccentEmerald.copy(alpha = 0.08f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, AccentEmerald.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = AccentEmerald, modifier = Modifier.size(16.dp))
                Text(
                    text = "Semua API key dienkripsi lokal lewat Android Keystore AES-256-GCM dan tidak di-backup ke cloud.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }
        }

        // LLM Provider Priority & API Keys
        Text("RANTAI FALLBACK LLM", style = MaterialTheme.typography.labelSmall, color = InkSecondary)

        settings.providerOrder.forEachIndexed { index, provider ->
            val draft = keyDrafts[provider.name] ?: ""
            val masked = maskedKeys[provider].orEmpty()
            val status = testStatus[provider]

            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StudioBorder)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                color = if (index == 0) AccentCyan.copy(alpha = 0.16f) else StudioSurfaceElevated,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "#${index + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (index == 0) AccentCyan else InkSecondary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                            Column {
                                Text(provider.displayName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (masked.isNotBlank()) "Tersimpan: $masked" else "Belum diisi",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (masked.isNotBlank()) AccentEmerald else InkMuted
                                )
                            }
                        }

                        Row {
                            if (index > 0) {
                                IconButton(onClick = { viewModel.moveProviderUp(provider) }) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Naikkan Prioritas", tint = InkSecondary)
                                }
                            }
                            if (index < settings.providerOrder.lastIndex) {
                                IconButton(onClick = { viewModel.moveProviderDown(provider) }) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Turunkan Prioritas", tint = InkSecondary)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = draft,
                        onValueChange = { keyDrafts[provider.name] = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        placeholder = {
                            Text(
                                "Masukkan API Key ${provider.displayName}...",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentCyan,
                            unfocusedBorderColor = StudioBorder,
                            focusedContainerColor = StudioObsidian,
                            unfocusedContainerColor = StudioObsidian,
                            focusedTextColor = InkPrimary,
                            unfocusedTextColor = InkPrimary
                        )
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (draft.isNotBlank()) {
                                    viewModel.saveApiKey(provider, draft)
                                    keyDrafts[provider.name] = ""
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, StudioBorder)
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Simpan")
                        }

                        OutlinedButton(
                            onClick = { viewModel.testProvider(provider, draft) },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.45f))
                        ) {
                            Icon(Icons.Rounded.NetworkCheck, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Tes Koneksi", color = AccentCyan)
                        }
                    }

                    if (!status.isNullOrBlank()) {
                        Text(
                            text = status,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (status.startsWith("Gagal") || status.startsWith("Kunci")) AccentCrimson else AccentEmerald
                        )
                    }
                }
            }
        }

        // TTS Mode Selector
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioBorder)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("MODE VOICE ENGINE (TTS)", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TtsMode.entries.forEach { mode ->
                        val active = settings.ttsMode == mode
                        Surface(
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.setTtsMode(mode) },
                            color = if (active) AccentCyan.copy(alpha = 0.16f) else StudioSurfaceElevated,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (active) AccentCyan else StudioBorder)
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) AccentCyan else InkSecondary,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        }

        // Avatar Calibration
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioBorder)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("KALIBRASI AVATAR & LIP-SYNC", style = MaterialTheme.typography.labelSmall, color = InkSecondary)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Batas Frame Rate", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(30, 60).forEach { fps ->
                            val active = settings.targetFps == fps
                            Surface(
                                onClick = { viewModel.setTargetFps(fps) },
                                color = if (active) AccentAmber.copy(alpha = 0.16f) else StudioSurfaceElevated,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (active) AccentAmber else StudioBorder)
                            ) {
                                Text(
                                    text = "$fps FPS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) AccentAmber else InkSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Bayangan Real-Time", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = settings.shadowsEnabled,
                        onCheckedChange = viewModel::setShadowsEnabled,
                        colors = SwitchDefaults.colors(checkedTrackColor = AccentCyan)
                    )
                }

                Text(
                    "Gain Sensitivitas Lip-Sync: ${String.format("%.2f", settings.lipSyncGain)}",
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = settings.lipSyncGain,
                    onValueChange = { viewModel.setLipSyncCalibration(it, settings.lipSyncThreshold) },
                    valueRange = 0.5f..3.0f,
                    colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = AccentCyan)
                )

                Text(
                    "Noise Gate Threshold: ${String.format("%.3f", settings.lipSyncThreshold)}",
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = settings.lipSyncThreshold,
                    onValueChange = { viewModel.setLipSyncCalibration(settings.lipSyncGain, it) },
                    valueRange = 0.005f..0.12f,
                    colors = SliderDefaults.colors(thumbColor = AccentAmber, activeTrackColor = AccentAmber)
                )

                Text(
                    "Cooldown Antrean Respons: ${settings.responseCooldownMs} ms",
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = settings.responseCooldownMs.toFloat(),
                    onValueChange = { viewModel.setCooldownMs(it.toLong()) },
                    valueRange = 0f..5000f,
                    colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = AccentCyan)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Posisi Subtitle Stage", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        com.companionai.app.core.model.SubtitlePosition.entries.forEach { pos ->
                            val active = settings.subtitlePosition == pos
                            Surface(
                                onClick = { viewModel.setSubtitlePosition(pos) },
                                color = if (active) AccentCyan.copy(alpha = 0.16f) else StudioSurfaceElevated,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (active) AccentCyan else StudioBorder)
                            ) {
                                Text(
                                    text = pos.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) AccentCyan else InkSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Diagnostic Log
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioBorder)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("LOG DIAGNOSTIK TERAKHIR", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                    Row {
                        OutlinedButton(
                            onClick = viewModel::clearChatHistory,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, StudioBorder)
                        ) {
                            Text("Reset Chat", style = MaterialTheme.typography.labelSmall)
                        }
                        IconButton(onClick = viewModel::clearDiagnostics) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = "Bersihkan Log", tint = InkMuted)
                        }
                    }
                }

                if (diagnostics.isEmpty()) {
                    Text("Belum ada event atau error tercatat.", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                } else {
                    diagnostics.take(8).forEach { event ->
                        Text(
                            text = "[${event.source}] ${event.message}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (event.isError) AccentCrimson else InkSecondary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
