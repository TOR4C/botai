package com.companionai.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.companionai.app.ui.theme.AccentAmber
import com.companionai.app.ui.theme.AccentCrimson
import com.companionai.app.ui.theme.AccentCyan
import com.companionai.app.ui.theme.AccentEmerald
import com.companionai.app.ui.theme.InkMuted
import com.companionai.app.ui.theme.InkPrimary
import com.companionai.app.ui.theme.InkSecondary
import com.companionai.app.ui.theme.StudioBorder
import com.companionai.app.ui.theme.StudioObsidian
import com.companionai.app.ui.theme.StudioSurfaceElevated

@Composable
fun SimulatorPanel(
    viewerName: String,
    onViewerNameChange: (String) -> Unit,
    onJoin: () -> Unit,
    onTapTap: () -> Unit,
    onSmallGift: () -> Unit,
    onBigGift: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = StudioSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, StudioBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "SIMULATOR PENONTON & EVENT",
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = viewerName,
                onValueChange = onViewerNameChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = {
                    Text(
                        "Nama pengirim simulasi (mis. Budi)",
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
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SimEventButton(
                    label = "Join",
                    icon = Icons.Rounded.PersonAdd,
                    accent = AccentEmerald,
                    onClick = onJoin,
                    modifier = Modifier.weight(1f)
                )
                SimEventButton(
                    label = "Tap-Tap",
                    icon = Icons.Rounded.TouchApp,
                    accent = AccentCyan,
                    onClick = onTapTap,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SimEventButton(
                    label = "Gift Kecil",
                    icon = Icons.Rounded.CardGiftcard,
                    accent = AccentAmber,
                    onClick = onSmallGift,
                    modifier = Modifier.weight(1f)
                )
                SimEventButton(
                    label = "Gift Besar",
                    icon = Icons.Rounded.AutoAwesome,
                    accent = AccentCrimson,
                    onClick = onBigGift,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SimEventButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        onClick = onClick,
        color = accent.copy(alpha = 0.12f),
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = InkPrimary
            )
        }
    }
}
