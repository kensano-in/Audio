package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.ConnectionState
import com.example.ui.theme.VerlynBlack
import com.example.ui.theme.VerlynElectricBlue
import com.example.ui.theme.VerlynSuccess
import com.example.ui.theme.VerlynTextSecondary
import kotlin.math.roundToInt

/**
 * Interactive Studio 2D JBL Tune 770NC headphone showcase:
 * - Drag horizontally to rotate/tilt the studio render with spring recovery.
 * - Tap left earcup hotspot (USB-C / 3.5mm jack) or right earcup hotspot (physical buttons).
 * - Subtle electric-blue halo pulse when connected.
 */
@Composable
fun HeadphoneStudioView(
    connectionState: ConnectionState,
    batteryPercent: Int?,
    smoothAnimations: Boolean,
    onLeftEarcupTap: () -> Unit,
    onRightEarcupTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragAngle by remember { mutableFloatStateOf(0f) }
    val animatedAngle by animateFloatAsState(
        targetValue = dragAngle,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "headphone_tilt",
    )

    val pulse = if (smoothAnimations && connectionState == ConnectionState.CONNECTED) {
        val transition = rememberInfiniteTransition(label = "conn_halo")
        transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.55f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "halo_alpha",
        ).value
    } else if (connectionState == ConnectionState.CONNECTED) 0.35f else 0.14f

    val glowColor = when (connectionState) {
        ConnectionState.CONNECTED -> VerlynElectricBlue
        ConnectionState.CONNECTING -> VerlynSuccess
        ConnectionState.DISCONNECTED -> Color(0xFF334155)
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_jbl_tune_770nc_1798698305382)
    } else null

    val renderCd = stringResource(R.string.cd_headphone_render)
    val leftCd = stringResource(R.string.cd_left_earcup_hotspot)
    val rightCd = stringResource(R.string.cd_right_earcup_hotspot)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = renderCd },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .background(VerlynBlack)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = { dragAngle = 0f },
                        onDragCancel = { dragAngle = 0f },
                    ) { _, dragAmount ->
                        dragAngle = (dragAngle + dragAmount * 0.14f).coerceIn(-22f, 22f)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            val w = constraints.maxWidth.toFloat()
            val h = constraints.maxHeight.toFloat()

            // Ambient radial studio glow
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glowColor.copy(alpha = pulse),
                            glowColor.copy(alpha = pulse * 0.25f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width / 2f, size.height * 0.56f),
                        radius = size.minDimension * 0.62f,
                    ),
                    radius = size.minDimension * 0.62f,
                    center = Offset(size.width / 2f, size.height * 0.56f),
                )
            }

            // Studio 2D render with smooth drag rotation
            AsyncImage(
                model = R.drawable.img_jbl_tune_770nc_1798698305382,
                contentDescription = null,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationY = animatedAngle
                        cameraDistance = 12f * density
                        scaleX = if (connectionState == ConnectionState.CONNECTED) 1.0f else 0.96f
                        scaleY = if (connectionState == ConnectionState.CONNECTED) 1.0f else 0.96f
                        alpha = if (connectionState == ConnectionState.CONNECTED) 1.0f else 0.72f
                    },
            )

            // Left earcup hotspot (viewer left = USB-C & 3.5mm jack)
            HotspotDot(
                label = "L",
                icon = Icons.Rounded.Cable,
                contentDesc = leftCd,
                accent = glowColor,
                testTag = "hotspot_left_earcup",
                onClick = onLeftEarcupTap,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        IntOffset(
                            x = (w * 0.20f + animatedAngle * 1.2f).roundToInt(),
                            y = (h * 0.60f).roundToInt(),
                        )
                    },
            )

            // Right earcup hotspot (viewer right = physical playback & ANC buttons)
            HotspotDot(
                label = "R",
                icon = Icons.Rounded.TouchApp,
                contentDesc = rightCd,
                accent = glowColor,
                testTag = "hotspot_right_earcup",
                onClick = onRightEarcupTap,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        IntOffset(
                            x = (w * 0.71f + animatedAngle * 1.2f).roundToInt(),
                            y = (h * 0.60f).roundToInt(),
                        )
                    },
            )

            // Battery pill overlay when reported
            if (batteryPercent != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                        .clip(CircleShape)
                        .background(Color(0xCC111318))
                        .border(1.dp, glowColor.copy(alpha = 0.5f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BatteryChargingFull,
                        contentDescription = null,
                        tint = if (batteryPercent <= 20) Color(0xFFF59E0B) else VerlynSuccess,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "$batteryPercent%",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Drag to inspect  •  Tap L / R hotspots for hardware layout",
            style = MaterialTheme.typography.bodySmall,
            color = VerlynTextSecondary,
        )
    }
}

@Composable
private fun HotspotDot(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag)
            .semantics { contentDescription = contentDesc },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color(0xD9111318))
                .border(1.5.dp, accent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp),
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
            }
        }
    }
}
