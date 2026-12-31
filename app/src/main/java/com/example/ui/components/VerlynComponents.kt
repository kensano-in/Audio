package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VerlynElectricBlue
import com.example.ui.theme.VerlynElectricBlueContainer
import com.example.ui.theme.VerlynElevated
import com.example.ui.theme.VerlynError
import com.example.ui.theme.VerlynOutline
import com.example.ui.theme.VerlynSuccess
import com.example.ui.theme.VerlynTextSecondary
import com.example.ui.theme.VerlynWarning
import com.example.ui.theme.VerlynZinc

@Composable
fun VerlynCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    accentGlow: Boolean = false,
    borderColor: Color = VerlynOutline,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val bgColor = if (elevated) VerlynElevated else VerlynZinc
    val shape = RoundedCornerShape(18.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier,
            ),
        shape = shape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Box(
            modifier = Modifier.then(
                if (accentGlow) {
                    Modifier.background(
                        Brush.verticalGradient(
                            colors = listOf(
                                VerlynElectricBlue.copy(alpha = 0.14f),
                                Color.Transparent,
                            ),
                        ),
                    )
                } else Modifier,
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                content = content,
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = VerlynTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    tone: StatusTone,
    modifier: Modifier = Modifier,
) {
    val (bg, fg, dot) = when (tone) {
        StatusTone.CONNECTED -> Triple(VerlynSuccess.copy(alpha = 0.14f), VerlynSuccess, VerlynSuccess)
        StatusTone.ACTIVE -> Triple(VerlynElectricBlueContainer, Color(0xFF93C5FD), VerlynElectricBlue)
        StatusTone.WARNING -> Triple(VerlynWarning.copy(alpha = 0.14f), VerlynWarning, VerlynWarning)
        StatusTone.ERROR -> Triple(VerlynError.copy(alpha = 0.14f), VerlynError, VerlynError)
        StatusTone.NEUTRAL -> Triple(VerlynElevated, VerlynTextSecondary, VerlynTextSecondary)
    }
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dot),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

enum class StatusTone { CONNECTED, ACTIVE, WARNING, ERROR, NEUTRAL }

@Composable
fun MetricTile(
    label: String,
    value: String,
    helper: String,
    icon: ImageVector,
    accent: Color = VerlynElectricBlue,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    VerlynCard(
        modifier = modifier,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = VerlynTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = value,
            style = MonoMetricStyle,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = helper,
            style = MaterialTheme.typography.bodySmall,
            color = VerlynTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun CapabilityBadge(
    text: String,
    supported: Boolean,
    modifier: Modifier = Modifier,
) {
    StatusPill(
        label = text,
        tone = if (supported) StatusTone.CONNECTED else StatusTone.WARNING,
        modifier = modifier,
    )
}
