package com.companionai.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.companionai.app.core.model.AvatarLifecycleState
import com.companionai.app.core.model.EmotionType
import com.companionai.app.ui.theme.AccentAmber
import com.companionai.app.ui.theme.AccentCrimson
import com.companionai.app.ui.theme.AccentCyan
import com.companionai.app.ui.theme.AccentEmerald
import com.companionai.app.ui.theme.InkMuted
import com.companionai.app.ui.theme.InkPrimary
import com.companionai.app.ui.theme.InkSecondary
import com.companionai.app.ui.theme.StudioBorder
import com.companionai.app.ui.theme.StudioSurface
import com.companionai.app.ui.theme.StudioSurfaceElevated

@Composable
fun PersonaStatusBadge(
    personaName: String,
    state: AvatarLifecycleState,
    emotion: EmotionType,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val dotColor by animateColorAsState(
        targetValue = when (state) {
            AvatarLifecycleState.IDLE -> AccentEmerald
            AvatarLifecycleState.LISTENING -> AccentCrimson
            AvatarLifecycleState.THINKING -> AccentAmber
            AvatarLifecycleState.SPEAKING -> accentColor
        },
        label = "status_dot"
    )

    Surface(
        modifier = modifier,
        color = StudioSurface.copy(alpha = 0.88f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, StudioBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = personaName.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = InkPrimary
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${state.label} / ${emotion.name}",
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary
            )
        }
    }
}

@Composable
fun SubtitleOverlayCard(
    speakerName: String,
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    if (text.isBlank()) return
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color(0xCC0B0E14),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 3.dp)
                    .width(3.dp)
                    .size(width = 3.dp, height = 28.dp)
                    .background(accentColor, RoundedCornerShape(2.dp))
            )
            Spacer(modifier = Modifier.width(10.dp))
            androidx.compose.foundation.layout.Column {
                Text(
                    text = speakerName.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun PersonaQuickChip(
    name: String,
    role: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        color = if (selected) accentColor.copy(alpha = 0.14f) else StudioSurfaceElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (selected) accentColor else StudioBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (selected) accentColor else InkMuted)
            )
            Text(
                text = name,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) InkPrimary else InkSecondary,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
            Text(
                text = role,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) accentColor else InkMuted
            )
        }
    }
}
