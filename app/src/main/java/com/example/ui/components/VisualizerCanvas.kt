package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.audio.VisualizerFrame
import com.example.model.VisualizerStyle
import com.example.ui.theme.LocalLuminaTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AudioVisualizerCanvas(
    frame: VisualizerFrame,
    style: VisualizerStyle,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLuminaTheme.current
    val accent = tokens.accent
    val secondary = tokens.secondaryAccent
    val particleSeeds = remember {
        List(36) { idx ->
            val angle = (idx * 137.5f) * (PI / 180f).toFloat()
            val radiusFrac = ((idx % 9) + 1) / 10f
            Triple(angle, radiusFrac, (idx % 4) + 2f)
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        when (style) {
            VisualizerStyle.WAVEFORM -> {
                val pts = frame.waveform
                val path = Path()
                val stepX = w / (pts.size - 1).coerceAtLeast(1)
                val midY = h / 2f
                val amp = h * 0.42f
                pts.forEachIndexed { idx, sample ->
                    val x = idx * stepX
                    val y = midY + sample * amp
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(listOf(accent, secondary, accent)),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            VisualizerStyle.SPECTRUM_BARS -> {
                val bands = frame.bands
                val barCount = bands.size
                val slotW = w / barCount
                val barW = (slotW * 0.62f).coerceAtLeast(2.dp.toPx())
                val gap = (slotW - barW) / 2f
                for (i in 0 until barCount) {
                    val mag = bands[i].coerceIn(0.03f, 1f)
                    val barH = mag * (h * 0.88f)
                    val topY = h - barH
                    val x = i * slotW + gap
                    val barBrush = Brush.verticalGradient(
                        colors = listOf(secondary, accent),
                        startY = topY,
                        endY = h
                    )
                    drawRoundRect(
                        brush = barBrush,
                        topLeft = Offset(x, topY),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }

            VisualizerStyle.CIRCULAR -> {
                val bands = frame.bands
                val cx = w / 2f
                val cy = h / 2f
                val baseRadius = (minOf(w, h) * 0.28f) + frame.bassEnergy * (minOf(w, h) * 0.05f)
                val maxBarLen = minOf(w, h) * 0.18f
                val count = bands.size * 2

                drawCircle(
                    color = accent.copy(alpha = 0.25f + frame.bassEnergy * 0.3f),
                    radius = baseRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )

                for (i in 0 until count) {
                    val bandVal = bands[i % bands.size].coerceIn(0.04f, 1f)
                    val angle = (i.toFloat() / count) * 2f * PI.toFloat() - (PI.toFloat() / 2f)
                    val len = bandVal * maxBarLen
                    val sx = cx + cos(angle) * baseRadius
                    val sy = cy + sin(angle) * baseRadius
                    val ex = cx + cos(angle) * (baseRadius + len)
                    val ey = cy + sin(angle) * (baseRadius + len)
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(accent, secondary),
                            start = Offset(sx, sy),
                            end = Offset(ex, ey)
                        ),
                        start = Offset(sx, sy),
                        end = Offset(ex, ey),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            VisualizerStyle.NEON_EQUALIZER -> {
                val bands = frame.bands
                val cols = 16
                val rows = 10
                val cellW = w / cols
                val cellH = h / rows
                val padX = cellW * 0.18f
                val padY = cellH * 0.18f
                for (c in 0 until cols) {
                    val bandIdx = (c * bands.size) / cols
                    val activeRows = (bands[bandIdx] * rows).toInt().coerceIn(1, rows)
                    for (r in 0 until activeRows) {
                        val rowFromTop = rows - 1 - r
                        val ratio = r.toFloat() / rows
                        val blockColor = if (ratio > 0.7f) secondary else accent
                        drawRoundRect(
                            color = blockColor.copy(alpha = 0.45f + ratio * 0.55f),
                            topLeft = Offset(c * cellW + padX, rowFromTop * cellH + padY),
                            size = Size((cellW - padX * 2).coerceAtLeast(2f), (cellH - padY * 2).coerceAtLeast(2f)),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                    }
                }
            }

            VisualizerStyle.PARTICLE -> {
                val cx = w / 2f
                val cy = h / 2f
                val maxR = minOf(w, h) * 0.46f
                particleSeeds.forEachIndexed { idx, (angle, radFrac, baseSize) ->
                    val band = frame.bands[idx % frame.bands.size]
                    val dist = maxR * (0.2f + radFrac * 0.72f + band * 0.25f)
                    val px = cx + cos(angle + frame.peakLevel * 0.4f) * dist
                    val py = cy + sin(angle + frame.peakLevel * 0.4f) * dist
                    val dotRadius = (baseSize + band * 12f).dp.toPx() * 0.45f
                    val color = if (idx % 2 == 0) accent else secondary
                    drawCircle(
                        color = color.copy(alpha = (0.35f + band * 0.65f).coerceIn(0f, 1f)),
                        radius = dotRadius,
                        center = Offset(px, py)
                    )
                }
            }

            VisualizerStyle.MINIMAL_WAVE -> {
                val pts = frame.waveform
                val path = Path()
                val stepX = w / (pts.size - 1).coerceAtLeast(1)
                val midY = h / 2f
                val amp = h * 0.28f
                pts.forEachIndexed { idx, sample ->
                    val x = idx * stepX
                    val y = midY + sample * amp
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = accent.copy(alpha = 0.85f),
                    style = Stroke(width = 1.75.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}
