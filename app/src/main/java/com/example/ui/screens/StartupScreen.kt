package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.localization.JarvisStrings
import com.example.ui.CoreVisualState
import com.example.ui.components.ArcReactorCore
import com.example.ui.theme.ArcAzure
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ArcCyanGlow
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudSurface
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ReactorGreen
import com.example.ui.theme.SteelMuted
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.delay

@Composable
fun StartupScreen(
    strings: JarvisStrings,
    enhancedGlow: Boolean,
    onBootComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val powerProgress = remember { Animatable(0.18f) }
    var activeStepIndex by remember { mutableIntStateOf(0) }
    var readyToEnter by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        powerProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2200, easing = FastOutSlowInEasing)
        )
    }

    LaunchedEffect(Unit) {
        val totalSteps = strings.bootSteps.size
        for (i in 0 until totalSteps) {
            activeStepIndex = i
            delay(430L)
        }
        readyToEnter = true
        delay(550L)
        onBootComplete()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VoidBlack)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onBootComplete
            )
            .testTag("startup_screen")
    ) {
        // Subtle generated radial HUD coordinate backdrop
        Image(
            painter = painterResource(id = R.drawable.img_jarvis_startup_bg_1797867503315),
            contentDescription = stringResource(R.string.cd_startup_bg),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.75f)
        )

        // Subtle vignette ensuring sharp typography readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            VoidBlack.copy(alpha = 0.65f),
                            Color.Transparent,
                            VoidBlack.copy(alpha = 0.85f)
                        )
                    )
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 32.dp)
        ) {
            // Top technical tag
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(HudSurface.copy(alpha = 0.72f))
                    .border(1.dp, HudBorder.copy(alpha = 0.65f), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (readyToEnter) ReactorGreen else ArcCyan)
                )
                Text(
                    text = if (readyToEnter) strings.startupReady else "BOOT SEQUENCE // v1.0",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (readyToEnter) ReactorGreen else ArcCyan
                )
            }

            // Centerpiece Arc Reactor Power-Up
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.widthIn(max = 460.dp)
            ) {
                ArcReactorCore(
                    coreState = if (readyToEnter) CoreVisualState.IDLE else CoreVisualState.LISTENING,
                    rmsLevel = if (readyToEnter) 0.1f else 0.35f + powerProgress.value * 0.45f,
                    enhancedGlow = enhancedGlow,
                    powerLevel = powerProgress.value,
                    contentDescriptionText = stringResource(R.string.cd_jarvis_core),
                    size = 248.dp
                )

                Spacer(modifier = Modifier.height(28.dp))

                Text(
                    text = strings.appTitle,
                    style = MaterialTheme.typography.displayLarge.copy(letterSpacing = 6.sp),
                    color = IceWhite,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = strings.brandTagline,
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.4.sp),
                    color = ArcCyan.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center
                )
            }

            // Bottom telemetry boot progress bar + diagnostic status line
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.bootSteps.getOrElse(activeStepIndex) { strings.startupReady },
                        style = MaterialTheme.typography.labelSmall,
                        color = IceWhite.copy(alpha = 0.9f),
                        maxLines = 1
                    )
                    Text(
                        text = "${(powerProgress.value * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = ArcCyanGlow
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(HudSurface)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(powerProgress.value.coerceIn(0.02f, 1f))
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(ArcAzure, ArcCyan, ArcCyanGlow)
                                )
                            )
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn(tween(400))
                ) {
                    Text(
                        text = strings.startupTapHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = SteelMuted
                    )
                }
            }
        }
    }
}
