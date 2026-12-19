package com.companionai.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.companionai.app.core.model.AvatarLifecycleState
import com.companionai.app.core.model.StageBgMode
import com.companionai.app.core.model.SubtitlePosition
import com.companionai.app.ui.components.PersonaQuickChip
import com.companionai.app.ui.components.PersonaStatusBadge
import com.companionai.app.ui.components.RigTestPanel
import com.companionai.app.ui.components.SimulatorPanel
import com.companionai.app.ui.components.SubtitleOverlayCard
import com.companionai.app.ui.components.VrmStageView
import com.companionai.app.ui.theme.AccentAmber
import com.companionai.app.ui.theme.AccentCrimson
import com.companionai.app.ui.theme.AccentCyan
import com.companionai.app.ui.theme.InkMuted
import com.companionai.app.ui.theme.InkPrimary
import com.companionai.app.ui.theme.InkSecondary
import com.companionai.app.ui.theme.StudioBorder
import com.companionai.app.ui.theme.StudioObsidian
import com.companionai.app.ui.theme.StudioSurface
import com.companionai.app.ui.theme.StudioSurfaceElevated
import com.companionai.app.ui.theme.parseHexColor
import org.koin.androidx.compose.koinViewModel

@Composable
fun StageScreen(
    cleanStage: Boolean,
    onToggleCleanStage: () -> Unit,
    viewModel: StageViewModel = koinViewModel()
) {
    val context = LocalContext.current
    val stageState by viewModel.stageState.collectAsStateWithLifecycle()
    val personas by viewModel.personas.collectAsStateWithLifecycle()
    val recentTurns by viewModel.recentTurns.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val sttPartial by viewModel.sttPartial.collectAsStateWithLifecycle()

    var inputText by remember { mutableStateOf("") }
    var showSimulator by remember { mutableStateOf(false) }
    var showRigTest by remember { mutableStateOf(false) }
    var viewerName by remember { mutableStateOf("Budi") }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.toggleListening()
    }

    val testAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.playTestAudio(uri.toString())
    }

    val activePersona = stageState.activePersona ?: personas.firstOrNull()
    val accent = parseHexColor(activePersona?.accentColorHex ?: "#2BD4E0")
    val subtitleAlignment = when (settings.subtitlePosition) {
        SubtitlePosition.TOP -> Alignment.TopCenter
        SubtitlePosition.CENTER -> Alignment.Center
        SubtitlePosition.BOTTOM -> Alignment.BottomCenter
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioObsidian)
    ) {
        // Stage Area (65-70% height normally, 100% in Clean Stage Mode)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (cleanStage) 1f else 0.66f)
        ) {
            VrmStageView(
                controller = viewModel.avatarController,
                modifier = Modifier.fillMaxSize()
            )

            // Top overlay controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!cleanStage) {
                    PersonaStatusBadge(
                        personaName = activePersona?.displayName ?: "Kala",
                        state = stageState.lifecycleState,
                        emotion = stageState.emotion,
                        accentColor = accent
                    )
                } else {
                    // Compact Chroma Key selector in Clean Stage mode
                    Surface(
                        onClick = viewModel::cycleBgMode,
                        color = Color(0x990B0E14),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, StudioBorder)
                    ) {
                        Text(
                            text = "BG: ${settings.stageBgMode.label.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!cleanStage) {
                        Surface(
                            onClick = {
                                showRigTest = !showRigTest
                                if (showRigTest) showSimulator = false
                            },
                            color = if (showRigTest) AccentCyan.copy(alpha = 0.2f) else StudioSurface.copy(alpha = 0.85f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, if (showRigTest) AccentCyan else StudioBorder)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Face,
                                contentDescription = "Uji Ekspresi",
                                tint = if (showRigTest) AccentCyan else InkPrimary,
                                modifier = Modifier
                                    .padding(7.dp)
                                    .size(18.dp)
                            )
                        }
                    }

                    if (stageState.lifecycleState == AvatarLifecycleState.SPEAKING) {
                        Surface(
                            onClick = viewModel::stopSpeaking,
                            color = StudioSurface.copy(alpha = 0.85f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, AccentCrimson.copy(alpha = 0.55f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = "Stop Suara",
                                tint = AccentCrimson,
                                modifier = Modifier
                                    .padding(7.dp)
                                    .size(18.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = onToggleCleanStage,
                        color = StudioSurface.copy(alpha = 0.85f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, StudioBorder)
                    ) {
                        Icon(
                            imageVector = if (cleanStage) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                            contentDescription = "Clean Stage Mode",
                            tint = if (cleanStage) AccentCyan else InkPrimary,
                            modifier = Modifier
                                .padding(7.dp)
                                .size(18.dp)
                        )
                    }
                }
            }

            // Subtitle overlay positioned per user setting (Top / Center / Bottom)
            Column(
                modifier = Modifier
                    .align(subtitleAlignment)
                    .fillMaxWidth()
                    .padding(
                        start = 14.dp,
                        end = 14.dp,
                        top = if (settings.subtitlePosition == SubtitlePosition.TOP) 58.dp else 12.dp,
                        bottom = 12.dp
                    )
            ) {
                if (isListening && sttPartial.isNotBlank()) {
                    Surface(
                        color = AccentCrimson.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, AccentCrimson.copy(alpha = 0.55f)),
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        Text(
                            text = "Mendengarkan: $sttPartial",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                SubtitleOverlayCard(
                    speakerName = activePersona?.displayName ?: "Companion",
                    text = stageState.subtitle,
                    accentColor = accent
                )
            }
        }

        // Control Dock (hidden in Clean Stage Mode)
        AnimatedVisibility(
            visible = !cleanStage,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = StudioSurface,
                border = BorderStroke(1.dp, StudioBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Quick Persona Switcher Row + Provider Indicator
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            personas.forEach { persona ->
                                PersonaQuickChip(
                                    name = persona.displayName,
                                    role = persona.roleLabel,
                                    selected = persona.id == activePersona?.id,
                                    accentColor = parseHexColor(persona.accentColorHex),
                                    onClick = { viewModel.selectPersona(persona) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Surface(
                            color = StudioSurfaceElevated,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, StudioBorder)
                        ) {
                            Text(
                                text = stageState.lastProviderLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                            )
                        }
                    }

                    // Compact 2-3 recent turns strip
                    if (recentTurns.isNotEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = StudioObsidian,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, StudioBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                recentTurns.takeLast(3).forEach { turn ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = if (turn.isUser) turn.senderName else (turn.personaName ?: "AI"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (turn.isUser) AccentAmber else accent,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = turn.content,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (turn.isUser) InkSecondary else InkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Collapsible Viewer/Gift Simulator Panel
                    AnimatedVisibility(visible = showSimulator) {
                        SimulatorPanel(
                            viewerName = viewerName,
                            onViewerNameChange = { viewerName = it },
                            onJoin = { viewModel.simulateJoin(viewerName) },
                            onTapTap = { viewModel.simulateTapTap(viewerName) },
                            onSmallGift = { viewModel.simulateGift(viewerName, big = false) },
                            onBigGift = { viewModel.simulateGift(viewerName, big = true) }
                        )
                    }

                    // Collapsible Manual Expression, Gesture & Lip-Sync Test Panel (PRD Fase 1)
                    AnimatedVisibility(visible = showRigTest) {
                        RigTestPanel(
                            currentEmotion = stageState.emotion,
                            onSetEmotion = { emo, intensity -> viewModel.previewEmotion(emo, intensity) },
                            onTriggerGesture = { gesture -> viewModel.previewGesture(gesture) },
                            onPickTestAudio = { testAudioPicker.launch(arrayOf("audio/*")) }
                        )
                    }

                    // Input Bar: Simulator toggle, Rig test toggle, Text Field, STT Mic, Send
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            onClick = {
                                showSimulator = !showSimulator
                                if (showSimulator) showRigTest = false
                            },
                            color = if (showSimulator) AccentAmber.copy(alpha = 0.16f) else StudioSurfaceElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (showSimulator) AccentAmber else StudioBorder
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Simulator Event",
                                tint = if (showSimulator) AccentAmber else InkSecondary,
                                modifier = Modifier
                                    .padding(10.dp)
                                    .size(20.dp)
                            )
                        }

                        Surface(
                            onClick = {
                                showRigTest = !showRigTest
                                if (showRigTest) showSimulator = false
                            },
                            color = if (showRigTest) AccentCyan.copy(alpha = 0.16f) else StudioSurfaceElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (showRigTest) AccentCyan else StudioBorder
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Face,
                                contentDescription = "Uji Ekspresi & Gestur",
                                tint = if (showRigTest) AccentCyan else InkSecondary,
                                modifier = Modifier
                                    .padding(10.dp)
                                    .size(20.dp)
                            )
                        }

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            placeholder = {
                                Text(
                                    text = "Sapa ${activePersona?.displayName ?: "bot"} atau sebut nama...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accent,
                                unfocusedBorderColor = StudioBorder,
                                focusedContainerColor = StudioObsidian,
                                unfocusedContainerColor = StudioObsidian,
                                focusedTextColor = InkPrimary,
                                unfocusedTextColor = InkPrimary
                            )
                        )

                        // STT Push-to-Talk (hold) & Toggle (tap) Mic Button
                        Surface(
                            modifier = Modifier.pointerInput(Unit) {
                                var startedByLongPress = false
                                detectTapGestures(
                                    onTap = {
                                        if (startedByLongPress) {
                                            startedByLongPress = false
                                            return@detectTapGestures
                                        }
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            viewModel.toggleListening()
                                        } else {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    onLongPress = {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            startedByLongPress = true
                                            viewModel.startListening()
                                        } else {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    onPress = {
                                        val released = tryAwaitRelease()
                                        if (released && startedByLongPress) {
                                            startedByLongPress = false
                                            viewModel.stopListening()
                                        }
                                    }
                                )
                            },
                            color = if (isListening) AccentCrimson.copy(alpha = 0.2f) else StudioSurfaceElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isListening) AccentCrimson else StudioBorder
                            )
                        ) {
                            Icon(
                                imageVector = if (isListening) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                                contentDescription = "Suara STT",
                                tint = if (isListening) AccentCrimson else InkSecondary,
                                modifier = Modifier
                                    .padding(10.dp)
                                    .size(20.dp)
                            )
                        }

                        // Send Button
                        Surface(
                            onClick = {
                                if (inputText.isNotBlank()) {
                                    viewModel.sendMessage(inputText)
                                    inputText = ""
                                }
                            },
                            color = if (inputText.isNotBlank()) accent else StudioSurfaceElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (inputText.isNotBlank()) accent else StudioBorder)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Kirim",
                                tint = if (inputText.isNotBlank()) StudioObsidian else InkMuted,
                                modifier = Modifier
                                    .padding(10.dp)
                                    .size(20.dp)
                            )
                        }
                    }

                    // Compact quick Chroma Key strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoMode,
                            contentDescription = null,
                            tint = InkMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        StageBgMode.entries.forEach { mode ->
                            val active = settings.stageBgMode == mode
                            Surface(
                                onClick = { viewModel.setBgMode(mode) },
                                color = if (active) AccentCyan.copy(alpha = 0.14f) else Color.Transparent,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, if (active) AccentCyan.copy(alpha = 0.6f) else StudioBorder)
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) AccentCyan else InkMuted,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
