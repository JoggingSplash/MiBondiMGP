package com.mibondimgp.app.ui.components

import android.annotation.SuppressLint
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mibondimgp.app.core.AppConstants
import com.mibondimgp.app.ui.theme.MgpColors
import kotlin.math.PI
import kotlin.math.sin

// Muestra un colectivo circulando (puede fallar)
@Composable
fun AnimatedBondiHero(
    lineLabel: String,
    lineColor: Color,
    statusLabel: String,
    isDemoMode: Boolean,
    onConnectLive: () -> Unit = {},
    @SuppressLint("ModifierParameter") modifier: Modifier = Modifier // como llora la IDE
) {
    val transition = rememberInfiniteTransition(label = "bondi_hero")

    val busProgress by transition.animateFloat(
        initialValue = -0.22f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bus_x"
    )

    val roadOffset by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "road_dash"
    )

    val wheelAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wheel_spin"
    )

    val bouncePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "suspension_bounce"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(172.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0C2342),
                        Color(0xFF133863),
                        Color(0xFF0A1B33)
                    )
                )
            )
            .border(1.dp, MgpColors.BorderSubtle, RoundedCornerShape(26.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val roadTop = h * 0.72f

            val cloudShift = (roadOffset * 28f)
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = 34f,
                center = Offset(w * 0.22f - cloudShift * 0.4f, h * 0.25f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = 46f,
                center = Offset(w * 0.78f - cloudShift * 0.25f, h * 0.22f)
            )

            val wavePath = Path().apply {
                moveTo(0f, roadTop - 16f)
                var x = 0f
                while (x <= w + 40f) {
                    val y = roadTop - 18f + sin((x / 45f) + bouncePhase * 0.5f) * 5f
                    lineTo(x, y)
                    x += 20f
                }
                lineTo(w, roadTop)
                lineTo(0f, roadTop)
                close()
            }
            drawPath(wavePath, color = MgpColors.AtlanticCyan.copy(alpha = 0.16f))

            drawRect(
                color = Color(0xFF07111F),
                topLeft = Offset(0f, roadTop),
                size = Size(w, h - roadTop)
            )

            drawLine(
                color = MgpColors.AtlanticCyan.copy(alpha = 0.45f),
                start = Offset(0f, roadTop),
                end = Offset(w, roadTop),
                strokeWidth = 3f
            )

            val dashWidth = 38f
            val dashGap = 28f
            val step = dashWidth + dashGap
            var dashX = -roadOffset * step
            val dashY = roadTop + (h - roadTop) * 0.52f
            while (dashX < w) {
                drawRoundRect(
                    color = MgpColors.TransitGold.copy(alpha = 0.65f),
                    topLeft = Offset(dashX, dashY),
                    size = Size(dashWidth, 5f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                dashX += step
            }

            val busWidth = 178f // funciona :D
            val busHeight = 74f
            val busX = busProgress * w
            val bounceY = sin(bouncePhase) * 2.4f
            val busY = roadTop - busHeight - 8f + bounceY

            for (i in 1..3) {
                val puffAlpha = (0.28f - i * 0.07f).coerceAtLeast(0.04f)
                val puffX = busX - (i * 18f) - (roadOffset * 10f)
                val puffY = busY + busHeight - 10f - (i * 5f)
                drawCircle(
                    color = Color(0xFF9BB6D3).copy(alpha = puffAlpha),
                    radius = 5f + i * 3.5f,
                    center = Offset(puffX, puffY)
                )
            }

            drawOval(
                color = Color.Black.copy(alpha = 0.45f),
                topLeft = Offset(busX + 12f, roadTop - 6f),
                size = Size(busWidth - 24f, 12f)
            )

            // huh
            val beamPath = Path().apply {
                moveTo(busX + busWidth - 4f, busY + busHeight - 20f)
                lineTo(busX + busWidth + 82f, busY + busHeight - 36f)
                lineTo(busX + busWidth + 82f, busY + busHeight + 4f)
                close()
            }
            drawPath(
                path = beamPath,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        MgpColors.TransitGold.copy(alpha = 0.34f),
                        Color.Transparent
                    ),
                    startX = busX + busWidth,
                    endX = busX + busWidth + 82f
                )
            )

            drawCityBus(
                topLeft = Offset(busX, busY),
                busSize = Size(busWidth, busHeight),
                accentColor = lineColor,
                wheelAngle = wheelAngle
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = AppConstants.Messages.APP_TITLE,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MgpColors.TextPrimary
                    )
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MgpColors.TextSecondary
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isDemoMode) {
                        StatusPill(
                            text = AppConstants.Messages.CONNECT_LIVE_BUTTON,
                            color = MgpColors.AtlanticCyan,
                            modifier = Modifier.clickable(onClick = onConnectLive)
                        )
                        StatusPill(text = AppConstants.Messages.DEMO_BADGE, color = MgpColors.TransitGold)
                    }
                    StatusPill(text = "Línea $lineLabel", color = lineColor)
                }
            }
        }
    }
}

@Composable
fun StatusPill(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.18f))
            .border(1.dp, color.copy(alpha = 0.65f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// Barra de progreso animada
@Composable
fun AnimatedBondiTrackProgress(
    etaMinutes: Int?,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "arrival_track")
    val pulse by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(950),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gps_pulse"
    )
    val microMove by transition.animateFloat(
        initialValue = -0.02f,
        targetValue = 0.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Reverse
        ),
        label = "micro_move"
    )

    val baseFraction = when {
        etaMinutes == null -> 0.5f
        etaMinutes <= 1 -> 0.9f
        etaMinutes >= 25 -> 0.12f
        else -> (1f - (etaMinutes / 26f)).coerceIn(0.15f, 0.92f)
    }
    val busFraction = (baseFraction + microMove).coerceIn(0.1f, 0.94f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
    ) {
        val trackY = size.height * 0.62f
        val startX = 16f
        val endX = size.width - 16f
        val busX = startX + (endX - startX) * busFraction

        drawLine(
            color = MgpColors.BorderSubtle,
            start = Offset(startX, trackY),
            end = Offset(endX, trackY),
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )

        drawLine(
            color = lineColor,
            start = Offset(startX, trackY),
            end = Offset(busX, trackY),
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )

        drawCircle(
            color = MgpColors.SeafoamGreen,
            radius = 8f,
            center = Offset(endX, trackY)
        )
        drawCircle(
            color = MgpColors.DeepOcean,
            radius = 3.5f,
            center = Offset(endX, trackY)
        )

        drawCircle(
            color = lineColor.copy(alpha = 0.28f * pulse),
            radius = 16f,
            center = Offset(busX, trackY)
        )

        drawRoundRect(
            color = lineColor,
            topLeft = Offset(busX - 13f, trackY - 12f),
            size = Size(26f, 15f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawRoundRect(
            color = Color(0xFFE0F7FA),
            topLeft = Offset(busX - 9f, trackY - 9f),
            size = Size(18f, 6f),
            cornerRadius = CornerRadius(2f, 2f)
        )
        drawCircle(color = Color.White, radius = 3f, center = Offset(busX - 7f, trackY + 3f))
        drawCircle(color = Color.White, radius = 3f, center = Offset(busX + 7f, trackY + 3f))
    }
}

private fun DrawScope.drawCityBus(
    topLeft: Offset,
    busSize: Size,
    accentColor: Color,
    wheelAngle: Float
) {
    val x = topLeft.x
    val y = topLeft.y
    val w = busSize.width
    val h = busSize.height

    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFFF6FAFF),
                Color(0xFFD6E4F2)
            ),
            startY = y,
            endY = y + h
        ),
        topLeft = Offset(x, y),
        size = Size(w, h - 8f),
        cornerRadius = CornerRadius(14f, 14f)
    )

    drawRoundRect(
        color = accentColor,
        topLeft = Offset(x, y + h * 0.54f),
        size = Size(w, h * 0.34f),
        cornerRadius = CornerRadius(8f, 8f)
    )

    drawRoundRect(
        color = Color(0xFFB8CCE0),
        topLeft = Offset(x + 26f, y - 5f),
        size = Size(w * 0.44f, 6f),
        cornerRadius = CornerRadius(3f, 3f)
    )

    val winTop = y + 10f
    val winH = h * 0.36f
    val winStart = x + 12f
    val winWidths = listOf(28f, 28f, 28f, 32f)
    var curX = winStart
    winWidths.forEachIndexed { index, ww ->
        drawRoundRect(
            color = if (index == winWidths.lastIndex) Color(0xFF17365D) else Color(0xFF204878),
            topLeft = Offset(curX, winTop),
            size = Size(ww, winH),
            cornerRadius = CornerRadius(5f, 5f)
        )
        drawLine(
            color = Color.White.copy(alpha = 0.25f),
            start = Offset(curX + 5f, winTop + winH - 3f),
            end = Offset(curX + ww - 6f, winTop + 3f),
            strokeWidth = 2.5f
        )
        curX += ww + 6f
    }

    drawRoundRect(
        color = Color(0xFF0A192F),
        topLeft = Offset(x + w - 34f, y + 6f),
        size = Size(24f, 10f),
        cornerRadius = CornerRadius(3f, 3f)
    )
    drawCircle(
        color = MgpColors.TransitGold,
        radius = 2.5f,
        center = Offset(x + w - 22f, y + 11f)
    )

    drawCircle(
        color = MgpColors.TransitGold,
        radius = 4.5f,
        center = Offset(x + w - 5f, y + h - 20f)
    )
    drawCircle(
        color = MgpColors.CoralAlert,
        radius = 4f,
        center = Offset(x + 4f, y + h - 20f)
    )

    // magic ruedas
    val wheelCenters = listOf(
        Offset(x + 38f, y + h - 6f),
        Offset(x + w - 38f, y + h - 6f)
    )
    wheelCenters.forEach { center ->
        drawCircle(color = Color(0xFF0B1320), radius = 13f, center = center)
        drawCircle(color = Color(0xFF8CA3BC), radius = 7f, center = center)
        rotate(degrees = wheelAngle, pivot = center) {
            drawLine(
                color = Color(0xFF1E324B),
                start = Offset(center.x - 6f, center.y),
                end = Offset(center.x + 6f, center.y),
                strokeWidth = 2.5f
            )
            drawLine(
                color = Color(0xFF1E324B),
                start = Offset(center.x, center.y - 6f),
                end = Offset(center.x, center.y + 6f),
                strokeWidth = 2.5f
            )
        }
        drawCircle(
            color = Color(0xFF284263),
            radius = 13f,
            center = center,
            style = Stroke(width = 2f)
        )
    }
}
