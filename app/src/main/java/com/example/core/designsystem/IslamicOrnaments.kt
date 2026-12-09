package com.example.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun NocturnalStarBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val gradient = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(ObsidianBackground, NocturnalBgMid, NocturnalBgBottom)
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(AlabasterBackground, PearlBackgroundBottom)
        )
    }
    val starColor = if (isDark) {
        Color.White.copy(alpha = 0.045f)
    } else {
        EmeraldPrimaryLight.copy(alpha = 0.055f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(gradient)
    ) {
        KhatamPatternOverlay(
            color = starColor,
            modifier = Modifier.matchParentSize()
        )
        content()
    }
}

@Composable
fun QuranSmartBookBackdrop(
    palette: MushafBookPalette,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val gradient = Brush.verticalGradient(
        colors = listOf(palette.backdropTop, palette.backdropBottom)
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(gradient)
    ) {
        KhatamPatternOverlay(
            color = palette.goldAccent.copy(alpha = 0.06f),
            modifier = Modifier.matchParentSize()
        )
        content()
    }
}

@Composable
fun KhatamPatternOverlay(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val step = 68.dp.toPx()
        val motifSize = 30.dp.toPx()
        val stroke = Stroke(width = 1.dp.toPx())
        var y = 0f
        var row = 0
        while (y < size.height + step) {
            var x = if (row % 2 == 0) 0f else step / 2f
            while (x < size.width + step) {
                val topLeft = Offset(x - motifSize / 2f, y - motifSize / 2f)
                val rectSize = Size(motifSize, motifSize)
                drawRect(color = color, topLeft = topLeft, size = rectSize, style = stroke)
                rotate(degrees = 45f, pivot = Offset(x, y)) {
                    drawRect(color = color, topLeft = topLeft, size = rectSize, style = stroke)
                }
                x += step
            }
            y += step * 0.85f
            row++
        }
    }
}

@Composable
fun IslamCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        tonalElevation = 0.dp,
        border = BorderStroke(0.85.dp, borderColor)
    ) {
        Column(content = content)
    }
}

@Composable
fun IslamSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 4.dp, vertical = 6.dp)
    )
}

@Composable
fun MushafPageFrame(
    borderColor: Color,
    goldColor: Color = borderColor,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = backgroundColor,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, goldColor.copy(alpha = 0.42f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle book-spine depth gradient on right/left edges + Tazhib double filigree border
            Canvas(modifier = Modifier.matchParentSize()) {
                val spineWidth = 18.dp.toPx()
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.08f), Color.Transparent),
                        startX = 0f,
                        endX = spineWidth
                    ),
                    size = Size(spineWidth, size.height)
                )
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.08f)),
                        startX = size.width - spineWidth,
                        endX = size.width
                    ),
                    topLeft = Offset(size.width - spineWidth, 0f),
                    size = Size(spineWidth, size.height)
                )

                val outerInset = 7.dp.toPx()
                val innerInset = 13.dp.toPx()
                drawRoundRect(
                    color = goldColor.copy(alpha = 0.62f),
                    topLeft = Offset(outerInset, outerInset),
                    size = Size(size.width - outerInset * 2, size.height - outerInset * 2),
                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawRoundRect(
                    color = borderColor.copy(alpha = 0.36f),
                    topLeft = Offset(innerInset, innerInset),
                    size = Size(size.width - innerInset * 2, size.height - innerInset * 2),
                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                    style = Stroke(width = 0.9.dp.toPx())
                )

                // Corner rosettes (8-pointed stars)
                val cornerOffset = 16.dp.toPx()
                val r = 5.5.dp.toPx()
                val corners = listOf(
                    Offset(cornerOffset, cornerOffset),
                    Offset(size.width - cornerOffset, cornerOffset),
                    Offset(cornerOffset, size.height - cornerOffset),
                    Offset(size.width - cornerOffset, size.height - cornerOffset)
                )
                corners.forEach { c ->
                    drawCircle(color = backgroundColor, radius = r, center = c)
                    drawCircle(color = goldColor.copy(alpha = 0.78f), radius = r, center = c, style = Stroke(1.2.dp.toPx()))
                    drawCircle(color = goldColor.copy(alpha = 0.9f), radius = r * 0.36f, center = c)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                content = content
            )
        }
    }
}

@Composable
fun SurahHeaderOrnament(
    surahNameArabic: String,
    surahSubtitle: String,
    accentColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = accentColor.copy(alpha = 0.14f),
        border = BorderStroke(1.1.dp, accentColor.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OrnamentalMedallion(accentColor = accentColor)
            Column(
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = surahNameArabic,
                    fontFamily = ReemKufiFamily,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = surahSubtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = textColor.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center
                )
            }
            OrnamentalMedallion(accentColor = accentColor)
        }
    }
}

@Composable
private fun OrnamentalMedallion(accentColor: Color) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val sq = size.minDimension * 0.56f
        val topLeft = Offset(c.x - sq / 2f, c.y - sq / 2f)
        drawRect(color = accentColor.copy(alpha = 0.5f), topLeft = topLeft, size = Size(sq, sq), style = Stroke(1.3.dp.toPx()))
        rotate(45f, pivot = c) {
            drawRect(color = accentColor.copy(alpha = 0.85f), topLeft = topLeft, size = Size(sq, sq), style = Stroke(1.3.dp.toPx()))
        }
        drawCircle(color = accentColor, radius = 2.4.dp.toPx(), center = c)
    }
}
