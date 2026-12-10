package com.example.core.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.delay

@Composable
fun IslamicSplashOverlay(
    modifier: Modifier = Modifier
) {
    var visible by rememberSaveable { mutableStateOf(true) }
    var animateIn by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (visible) {
            animateIn = true
            delay(1_350L)
            visible = false
        }
    }

    val contentAlpha by animateFloatAsState(
        targetValue = if (animateIn) 1f else 0f,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "splash_alpha"
    )
    val contentScale by animateFloatAsState(
        targetValue = if (animateIn) 1f else 0.90f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "splash_scale"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "splash_ornament")
    val slowRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_star_rot"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splash_glow"
    )

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(durationMillis = 420)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(ObsidianBackground, NocturnalBgMid, NocturnalBgBottom)
                    )
                )
                .testTag("islamic_splash_overlay"),
            contentAlignment = Alignment.Center
        ) {
            KhatamPatternOverlay(
                color = GoldSecondaryDark.copy(alpha = 0.055f),
                modifier = Modifier.matchParentSize()
            )

            Column(
                modifier = Modifier
                    .padding(horizontal = 32.dp)
                    .scale(contentScale)
                    .alpha(contentAlpha),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(R.string.splash_bismillah),
                    fontFamily = AmiriArabicFamily,
                    fontSize = 26.sp,
                    color = GoldSecondaryDark,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(28.dp))

                Box(
                    modifier = Modifier.size(164.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    GoldSecondaryDark.copy(alpha = glowPulse * 0.45f),
                                    SagePrimaryDark.copy(alpha = glowPulse * 0.22f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = size.minDimension * 0.52f
                            ),
                            radius = size.minDimension * 0.52f,
                            center = center
                        )

                        val sq = size.minDimension * 0.68f
                        val topLeft = Offset(center.x - sq / 2f, center.y - sq / 2f)
                        rotate(degrees = slowRotation, pivot = center) {
                            drawRect(
                                color = GoldSecondaryDark.copy(alpha = 0.55f),
                                topLeft = topLeft,
                                size = Size(sq, sq),
                                style = Stroke(width = 1.6.dp.toPx())
                            )
                            rotate(degrees = 45f, pivot = center) {
                                drawRect(
                                    color = SagePrimaryDark.copy(alpha = 0.72f),
                                    topLeft = topLeft,
                                    size = Size(sq, sq),
                                    style = Stroke(width = 1.6.dp.toPx())
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(SageContainerDark.copy(alpha = 0.92f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ms_mosque),
                            contentDescription = stringResource(R.string.app_name),
                            tint = GoldSecondaryDark,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(26.dp))

                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp
                    ),
                    color = InkPrimaryDark,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.splash_tagline),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Medium
                    ),
                    color = SagePrimaryDark,
                    textAlign = TextAlign.Center
                )
            }

            // Subtle Islamic crescent glow line near bottom
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 28.dp)
                    .alpha(contentAlpha * 0.75f)
            ) {
                Text(
                    text = "۞",
                    fontFamily = AmiriArabicFamily,
                    fontSize = 22.sp,
                    color = GoldSecondaryDark.copy(alpha = 0.75f)
                )
            }
        }
    }
}
