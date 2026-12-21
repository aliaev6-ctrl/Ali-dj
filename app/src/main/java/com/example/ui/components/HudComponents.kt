package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.localization.JarvisStrings
import com.example.ui.CoreVisualState
import com.example.ui.JarvisDestination
import com.example.ui.theme.ArcAzure
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ArcCyanGlow
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudSurface
import com.example.ui.theme.ReactorGreen
import com.example.ui.theme.StarkAmber
import com.example.ui.theme.SteelMuted
import com.example.ui.theme.VoidBlack
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun HudStatusBadge(
    coreState: CoreVisualState,
    strings: JarvisStrings,
    modifier: Modifier = Modifier
) {
    val label = when (coreState) {
        CoreVisualState.IDLE -> strings.statusOnline
        CoreVisualState.LISTENING -> strings.statusListening
        CoreVisualState.PROCESSING -> strings.statusProcessing
        CoreVisualState.SPEAKING -> strings.statusSpeaking
    }
    val dotColor by animateColorAsState(
        targetValue = when (coreState) {
            CoreVisualState.IDLE -> ReactorGreen
            CoreVisualState.LISTENING -> ArcCyanGlow
            CoreVisualState.PROCESSING -> StarkAmber
            CoreVisualState.SPEAKING -> ArcAzure
        },
        animationSpec = tween(250),
        label = "status_dot"
    )

    val infinite = rememberInfiniteTransition(label = "status_pulse")
    val alphaPulse by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (coreState == CoreVisualState.IDLE) 1800 else 550,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_alpha"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(HudSurface.copy(alpha = 0.9f))
            .border(1.dp, dotColor.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor.copy(alpha = alphaPulse))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = dotColor
        )
    }
}

@Composable
fun ListeningWaveformBar(
    coreState: CoreVisualState,
    rmsLevel: Float,
    modifier: Modifier = Modifier,
    barCount: Int = 18
) {
    val infinite = rememberInfiniteTransition(label = "waveform")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_p"
    )

    val barColor by animateColorAsState(
        targetValue = when (coreState) {
            CoreVisualState.LISTENING -> ArcCyanGlow
            CoreVisualState.SPEAKING -> ArcAzure
            CoreVisualState.PROCESSING -> StarkAmber
            CoreVisualState.IDLE -> ArcCyan.copy(alpha = 0.5f)
        },
        animationSpec = tween(250),
        label = "wave_color"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier.height(28.dp)
    ) {
        for (i in 0 until barCount) {
            val centerFactor = 1f - kotlin.math.abs(i - (barCount - 1) / 2f) / (barCount / 2f)
            val wave = ((sin(phase + i * 0.55f) + 1f) * 0.5f)
            val amplitude = when (coreState) {
                CoreVisualState.LISTENING -> (0.2f + rmsLevel * 0.8f) * (0.3f + 0.7f * wave) * (0.45f + 0.55f * centerFactor)
                CoreVisualState.SPEAKING -> (0.35f + 0.65f * wave) * (0.4f + 0.6f * centerFactor)
                CoreVisualState.PROCESSING -> (0.25f + 0.5f * wave)
                CoreVisualState.IDLE -> 0.12f
            }.coerceIn(0.12f, 1f)

            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((26f * amplitude).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(barColor, barColor.copy(alpha = 0.4f))
                        )
                    )
            )
        }
    }
}

private data class NavItemSpec(
    val destination: JarvisDestination,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val testTag: String
)

@Composable
fun JarvisBottomNavBar(
    current: JarvisDestination,
    strings: JarvisStrings,
    onSelect: (JarvisDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val isRu = strings.navCore != "Core"
    val items = listOf(
        NavItemSpec(
            JarvisDestination.CORE,
            strings.navCore,
            Icons.Filled.BlurOn,
            Icons.Outlined.BlurOn,
            "nav_core"
        ),
        NavItemSpec(
            JarvisDestination.HISTORY,
            strings.navHistory,
            Icons.Filled.History,
            Icons.Outlined.History,
            "nav_history"
        ),
        NavItemSpec(
            JarvisDestination.MEMORY,
            if (isRu) "Память" else "Memory",
            Icons.Filled.Psychology,
            Icons.Outlined.Psychology,
            "nav_memory"
        ),
        NavItemSpec(
            JarvisDestination.SETTINGS,
            strings.navSettings,
            Icons.Filled.Settings,
            Icons.Outlined.Settings,
            "nav_settings"
        )
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DeepObsidian.copy(alpha = 0.96f), VoidBlack)
                )
            )
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        HorizontalDivider(thickness = 1.dp, color = HudBorder.copy(alpha = 0.55f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = item.destination == current
                val tint by animateColorAsState(
                    targetValue = if (selected) ArcCyan else SteelMuted,
                    animationSpec = tween(200),
                    label = "nav_tint"
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) ArcCyan.copy(alpha = 0.12f) else Color.Transparent)
                        .border(
                            width = if (selected) 1.dp else 0.dp,
                            color = if (selected) ArcCyan.copy(alpha = 0.45f) else Color.Transparent,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = ArcCyan),
                            onClick = { onSelect(item.destination) }
                        )
                        .padding(vertical = 6.dp)
                        .testTag(item.testTag)
                ) {
                    Icon(
                        imageVector = if (selected) item.activeIcon else item.inactiveIcon,
                        contentDescription = item.label,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = tint
                    )
                }
            }
        }
    }
}

@Composable
fun JarvisNavigationRail(
    current: JarvisDestination,
    strings: JarvisStrings,
    onSelect: (JarvisDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val isRu = strings.navCore != "Core"
    val items = listOf(
        NavItemSpec(
            JarvisDestination.CORE,
            strings.navCore,
            Icons.Filled.BlurOn,
            Icons.Outlined.BlurOn,
            "rail_core"
        ),
        NavItemSpec(
            JarvisDestination.HISTORY,
            strings.navHistory,
            Icons.Filled.History,
            Icons.Outlined.History,
            "rail_history"
        ),
        NavItemSpec(
            JarvisDestination.MEMORY,
            if (isRu) "Память" else "Memory",
            Icons.Filled.Psychology,
            Icons.Outlined.Psychology,
            "rail_memory"
        ),
        NavItemSpec(
            JarvisDestination.SETTINGS,
            strings.navSettings,
            Icons.Filled.Settings,
            Icons.Outlined.Settings,
            "rail_settings"
        )
    )

    Row(modifier = modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .width(88.dp)
                .fillMaxHeight()
                .background(DeepObsidian)
                .padding(vertical = 24.dp, horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            items.forEach { item ->
                val selected = item.destination == current
                val tint = if (selected) ArcCyan else SteelMuted
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) ArcCyan.copy(alpha = 0.14f) else Color.Transparent)
                        .border(
                            width = if (selected) 1.dp else 0.dp,
                            color = if (selected) ArcCyan.copy(alpha = 0.45f) else Color.Transparent,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = ArcCyan),
                            onClick = { onSelect(item.destination) }
                        )
                        .padding(vertical = 8.dp)
                        .testTag(item.testTag)
                ) {
                    Icon(
                        imageVector = if (selected) item.activeIcon else item.inactiveIcon,
                        contentDescription = item.label,
                        tint = tint,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = tint
                    )
                }
            }
        }
        VerticalDivider(thickness = 1.dp, color = HudBorder.copy(alpha = 0.5f))
    }
}
