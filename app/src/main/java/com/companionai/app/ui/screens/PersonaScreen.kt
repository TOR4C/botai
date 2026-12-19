package com.companionai.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.companionai.app.data.local.AudioCacheEntity
import com.companionai.app.data.local.PersonaEntity
import kotlinx.coroutines.launch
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
import com.companionai.app.ui.theme.parseHexColor
import org.koin.androidx.compose.koinViewModel

@Composable
fun PersonaScreen(viewModel: PersonaViewModel = koinViewModel()) {
    val personas by viewModel.personas.collectAsStateWithLifecycle()
    val activeId by viewModel.activePersonaId.collectAsStateWithLifecycle()
    val editing by viewModel.selectedForEdit.collectAsStateWithLifecycle()
    val caches by viewModel.audioCaches.collectAsStateWithLifecycle()

    if (editing != null) {
        PersonaEditorView(
            initial = editing!!,
            caches = caches,
            onBack = viewModel::closeEditor,
            onSave = viewModel::savePersona,
            onDelete = { viewModel.deletePersona(editing!!.id) },
            onAddCache = { trigger, text, path ->
                viewModel.addCacheEntry(editing!!.id, trigger, text, path)
            },
            onDeleteCache = viewModel::deleteCacheEntry
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(StudioObsidian)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Manajemen Persona",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Profil karakter, suara, model rigged, dan cache lokal",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
                Surface(
                    onClick = viewModel::startCreate,
                    color = AccentCyan,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Tambah",
                            tint = StudioObsidian,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Baru",
                            style = MaterialTheme.typography.labelMedium,
                            color = StudioObsidian,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(personas, key = { it.id }) { persona ->
                    val isActive = persona.id == activeId
                    val accent = parseHexColor(persona.accentColorHex)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { viewModel.activatePersona(persona.id) },
                        color = StudioSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isActive) accent else StudioBorder
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(accent)
                                    )
                                    Column {
                                        Text(
                                            text = persona.displayName,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "${persona.roleLabel}  |  ${persona.avatarEngine}  |  Suara: ${persona.ttsVoiceId}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkSecondary
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isActive) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Aktif",
                                            tint = AccentEmerald,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    IconButton(onClick = { viewModel.startEdit(persona) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Edit",
                                            tint = InkSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = persona.systemPrompt,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted,
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonaEditorView(
    initial: PersonaEntity,
    caches: List<AudioCacheEntity>,
    onBack: () -> Unit,
    onSave: (PersonaEntity) -> Unit,
    onDelete: () -> Unit,
    onAddCache: (trigger: String, transcript: String, path: String) -> Unit,
    onDeleteCache: (AudioCacheEntity) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    var displayName by remember(initial.id) { mutableStateOf(initial.displayName) }
    var roleLabel by remember(initial.id) { mutableStateOf(initial.roleLabel) }
    var systemPrompt by remember(initial.id) { mutableStateOf(initial.systemPrompt) }
    var forbiddenWords by remember(initial.id) { mutableStateOf(initial.forbiddenWords) }
    var maxSentences by remember(initial.id) { mutableStateOf(initial.maxSentences) }
    var ttsVoiceId by remember(initial.id) { mutableStateOf(initial.ttsVoiceId) }
    var speechStyle by remember(initial.id) { mutableStateOf(initial.defaultSpeechStyle) }
    var pitch by remember(initial.id) { mutableFloatStateOf(initial.fallbackPitch) }
    var speed by remember(initial.id) { mutableFloatStateOf(initial.fallbackSpeed) }
    var avatarScale by remember(initial.id) { mutableFloatStateOf(initial.avatarScale) }
    var accentColorHex by remember(initial.id) { mutableStateOf(initial.accentColorHex) }
    var modelPath by remember(initial.id) { mutableStateOf(initial.avatarModelPath) }
    var framing by remember(initial.id) { mutableStateOf(initial.cameraFraming) }
    var engine by remember(initial.id) { mutableStateOf(initial.avatarEngine) }
    var importStatus by remember { mutableStateOf<String?>(null) }

    var cacheTranscript by remember { mutableStateOf("") }
    var cacheTrigger by remember { mutableStateOf("GIFT") }

    val modelPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            importStatus = "Menyalin model ke penyimpanan lokal..."
            scope.launch {
                val res = com.companionai.app.data.local.LocalFileImporter.importModelFile(context, uri)
                if (res.isSuccess) {
                    modelPath = res.getOrThrow()
                    importStatus = "Model tersimpan permanen."
                } else {
                    importStatus = "Gagal impor: ${res.exceptionOrNull()?.message}"
                }
            }
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val savedTranscript = cacheTranscript
            importStatus = "Menyalin audio cache..."
            scope.launch {
                val res = com.companionai.app.data.local.LocalFileImporter.importAudioFile(context, uri)
                if (res.isSuccess) {
                    onAddCache(cacheTrigger, savedTranscript, res.getOrThrow())
                    cacheTranscript = ""
                    importStatus = "Klip audio cache tersimpan."
                } else {
                    importStatus = "Gagal impor audio: ${res.exceptionOrNull()?.message}"
                }
            }
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AccentCyan,
        unfocusedBorderColor = StudioBorder,
        focusedContainerColor = StudioSurface,
        unfocusedContainerColor = StudioSurface,
        focusedTextColor = InkPrimary,
        unfocusedTextColor = InkPrimary
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioObsidian)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = InkPrimary)
                }
                Text("Edit Persona", style = MaterialTheme.typography.headlineSmall)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus", tint = AccentCrimson)
            }
        }

        OutlinedTextField(
            value = displayName,
            onValueChange = { displayName = it },
            label = { Text("Nama Tampilan") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = fieldColors
        )

        OutlinedTextField(
            value = roleLabel,
            onValueChange = { roleLabel = it },
            label = { Text("Peran / Tag") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = fieldColors
        )

        OutlinedTextField(
            value = systemPrompt,
            onValueChange = { systemPrompt = it },
            label = { Text("System Prompt & Aturan Bicara") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            shape = RoundedCornerShape(10.dp),
            colors = fieldColors
        )

        OutlinedTextField(
            value = forbiddenWords,
            onValueChange = { forbiddenWords = it },
            label = { Text("Larangan Kata (pisahkan dengan koma)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = fieldColors
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Batas Kalimat Jawaban", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1, 2, 3, 4).forEach { count ->
                    val active = maxSentences == count
                    Surface(
                        onClick = { maxSentences = count },
                        color = if (active) AccentCyan.copy(alpha = 0.16f) else StudioSurfaceElevated,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (active) AccentCyan else StudioBorder)
                    ) {
                        Text(
                            text = "$count",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) AccentCyan else InkSecondary,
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
            Text("Warna Aksen Studio", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("#2BD4E0", "#F5A524", "#EF476F", "#2EC4B6", "#9D7BFF").forEach { hex ->
                    val swatch = parseHexColor(hex)
                    val selected = accentColorHex.equals(hex, ignoreCase = true)
                    Surface(
                        onClick = { accentColorHex = hex },
                        color = swatch,
                        shape = CircleShape,
                        border = BorderStroke(if (selected) 2.5.dp else 1.dp, if (selected) InkPrimary else StudioBorder),
                        modifier = Modifier.size(26.dp)
                    ) {}
                }
            }
        }

        OutlinedTextField(
            value = ttsVoiceId,
            onValueChange = { ttsVoiceId = it },
            label = { Text("Voice ID (mis. id-ID-GadisNeural atau id-ID-ArdiNeural)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = fieldColors
        )

        OutlinedTextField(
            value = speechStyle,
            onValueChange = { speechStyle = it },
            label = { Text("Gaya Bicara Default") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = fieldColors
        )

        // Fallback TTS pitch & speed calibration
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioBorder)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    "Pitch TTS Cadangan: ${String.format("%.2f", pitch)}",
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = pitch,
                    onValueChange = { pitch = it },
                    valueRange = 0.7f..1.4f,
                    colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = AccentCyan)
                )
                Text(
                    "Kecepatan Bicara: ${String.format("%.2f", speed)}",
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = speed,
                    onValueChange = { speed = it },
                    valueRange = 0.7f..1.4f,
                    colors = SliderDefaults.colors(thumbColor = AccentAmber, activeTrackColor = AccentAmber)
                )
            }
        }

        // Model rigged selector (.vrm / .riv)
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioBorder)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("AVATAR RIGGED (.VRM / .RIV)", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("VRM", "RIVE").forEach { item ->
                        val active = engine == item
                        Surface(
                            onClick = { engine = item },
                            color = if (active) AccentCyan.copy(alpha = 0.16f) else StudioSurfaceElevated,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (active) AccentCyan else StudioBorder)
                        ) {
                            Text(
                                text = item,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) AccentCyan else InkSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                    listOf("upper_body" to "Upper Body", "close_up" to "Close-Up").forEach { (k, label) ->
                        val active = framing == k
                        Surface(
                            onClick = { framing = k },
                            color = if (active) AccentAmber.copy(alpha = 0.16f) else StudioSurfaceElevated,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (active) AccentAmber else StudioBorder)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) AccentAmber else InkSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                Text(
                    "Skala Tampilan Avatar: ${String.format("%.2fx", avatarScale)}",
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = avatarScale,
                    onValueChange = { avatarScale = it },
                    valueRange = 0.70f..1.35f,
                    colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = AccentCyan)
                )
                Text(
                    text = "File: $modelPath",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                    maxLines = 1
                )
                if (!importStatus.isNullOrBlank()) {
                    Text(
                        text = importStatus!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentEmerald
                    )
                }
                OutlinedButton(
                    onClick = { modelPicker.launch(arrayOf("*/*")) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StudioBorder)
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pilih File Model dari Penyimpanan")
                }
            }
        }

        // Local Audio Cache Manager
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioBorder)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("AUDIO CACHE LOKAL (0 KUOTA API)", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("JOIN", "GIFT", "EMERGENCY").forEach { trig ->
                        val active = cacheTrigger == trig
                        Surface(
                            onClick = { cacheTrigger = trig },
                            color = if (active) AccentEmerald.copy(alpha = 0.16f) else StudioSurfaceElevated,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (active) AccentEmerald else StudioBorder)
                        ) {
                            Text(
                                text = trig,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) AccentEmerald else InkSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = cacheTranscript,
                    onValueChange = { cacheTranscript = it },
                    label = { Text("Teks subtitle untuk klip audio") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = fieldColors
                )
                OutlinedButton(
                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StudioBorder)
                ) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tambah Klip .mp3 / .wav")
                }
                caches.forEach { clip ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("[${clip.triggerType}] ${clip.transcript}", style = MaterialTheme.typography.bodySmall)
                            Text(clip.filePath.takeLast(32), style = MaterialTheme.typography.labelSmall, color = InkMuted)
                        }
                        IconButton(onClick = { onDeleteCache(clip) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus", tint = InkMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        Button(
            onClick = {
                onSave(
                    initial.copy(
                        displayName = displayName.trim().ifBlank { initial.displayName },
                        roleLabel = roleLabel.trim().ifBlank { "Host" },
                        systemPrompt = systemPrompt.trim(),
                        forbiddenWords = forbiddenWords.trim(),
                        maxSentences = maxSentences,
                        ttsVoiceId = ttsVoiceId.trim().ifBlank { "Kore" },
                        defaultSpeechStyle = speechStyle.trim(),
                        fallbackPitch = pitch,
                        fallbackSpeed = speed,
                        avatarScale = avatarScale,
                        accentColorHex = accentColorHex,
                        avatarModelPath = modelPath,
                        cameraFraming = framing,
                        avatarEngine = engine
                    )
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = StudioObsidian)
        ) {
            Text("Simpan Profil Persona", fontWeight = FontWeight.SemiBold)
        }
    }
}
