package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicMagenta
import com.example.ui.theme.CosmicViolet
import com.example.ui.theme.NebulaMuted
import com.example.ui.theme.SpaceAbyss
import com.example.ui.theme.SpaceBorder
import com.example.ui.theme.SpacePanel
import com.example.ui.theme.StarlightWhite
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val pulse by rememberInfiniteTransition(label = "splash_pulse").animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )

    LaunchedEffect(Unit) {
        progress.animateTo(1f, animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing))
        delay(180)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0E1B3D), SpaceAbyss),
                    radius = 900f
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                modifier = Modifier
                    .size(92.dp)
                    .scale(pulse),
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(2.dp, Brush.linearGradient(listOf(CosmicCyan, CosmicViolet)))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.cosmic_sandbox_icon_1798278076882),
                    contentDescription = "Cosmic Sandbox",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.clip(CircleShape)
                )
            }
            Text(
                text = "COSMIC SANDBOX",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 30.sp,
                    letterSpacing = 3.sp
                ),
                color = StarlightWhite
            )
            Text(
                text = "Загрузка 3D вселенной...",
                style = MaterialTheme.typography.bodyMedium,
                color = CosmicCyan
            )
            LinearProgressIndicator(
                progress = { progress.value },
                modifier = Modifier
                    .width(240.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = CosmicCyan,
                trackColor = SpacePanel
            )
        }
    }
}

@Composable
fun MainMenuScreen(
    hasSavedSimulation: Boolean,
    onPlayClick: () -> Unit,
    onSandboxClick: () -> Unit,
    onLoadClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onHelpClick: () -> Unit,
    onAboutClick: () -> Unit
) {
    val glowAlpha by rememberInfiniteTransition(label = "menu_glow").animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse),
        label = "glow"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        SpaceAbyss.copy(alpha = 0.90f),
                        SpaceAbyss.copy(alpha = 0.55f),
                        Color.Transparent
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left control rail leaving right 60% clear for the rotating 3D planet!
            Column(
                modifier = Modifier
                    .widthIn(min = 250.dp, max = 320.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.cosmic_sandbox_icon_1798278076882),
                        contentDescription = "Иконка Cosmic Sandbox",
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                    )
                    Column {
                        Text(
                            text = "COSMIC SANDBOX",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 23.sp,
                                letterSpacing = 1.6.sp
                            ),
                            color = StarlightWhite
                        )
                        Text(
                            text = "3D планетарная песочница",
                            style = MaterialTheme.typography.bodySmall,
                            color = CosmicCyan.copy(alpha = glowAlpha)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                MenuButton(
                    title = "Играть",
                    icon = Icons.Filled.PlayArrow,
                    accent = CosmicCyan,
                    primary = true,
                    testTag = "menu_play_button",
                    onClick = onPlayClick
                )
                Spacer(Modifier.height(7.dp))

                MenuButton(
                    title = "Песочница",
                    icon = Icons.Filled.Build,
                    accent = CosmicViolet,
                    primary = false,
                    testTag = "menu_sandbox_button",
                    onClick = onSandboxClick
                )

                if (hasSavedSimulation) {
                    Spacer(Modifier.height(7.dp))
                    MenuButton(
                        title = "Продолжить сохранение",
                        icon = Icons.Filled.FolderOpen,
                        accent = CosmicMagenta,
                        primary = false,
                        testTag = "menu_load_button",
                        onClick = onLoadClick
                    )
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactMenuTile(
                        title = "Настройки",
                        icon = Icons.Filled.Settings,
                        testTag = "menu_settings_button",
                        modifier = Modifier.weight(1f),
                        onClick = onSettingsClick
                    )
                    CompactMenuTile(
                        title = "Справка",
                        icon = Icons.AutoMirrored.Filled.HelpOutline,
                        testTag = "menu_help_button",
                        modifier = Modifier.weight(1f),
                        onClick = onHelpClick
                    )
                    CompactMenuTile(
                        title = "Об игре",
                        icon = Icons.Filled.Info,
                        testTag = "menu_about_button",
                        modifier = Modifier.weight(1f),
                        onClick = onAboutClick
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            // Subtle corner badge indicating offline readiness
            Box(
                modifier = Modifier
                    .fillMaxHeight(),
                contentAlignment = Alignment.BottomEnd
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SpacePanel.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, SpaceBorder.copy(alpha = 0.7f))
                ) {
                    Text(
                        text = "Офлайн • v1.0",
                        style = MaterialTheme.typography.labelSmall,
                        color = NebulaMuted,
                        modifier = Modifier
                            .alpha(0.9f)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuButton(
    title: String,
    icon: ImageVector,
    accent: Color,
    primary: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val bgBrush = if (primary) {
        Brush.horizontalGradient(listOf(accent.copy(alpha = 0.34f), CosmicViolet.copy(alpha = 0.24f)))
    } else {
        Brush.horizontalGradient(listOf(SpacePanel.copy(alpha = 0.86f), SpacePanel.copy(alpha = 0.62f)))
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        border = BorderStroke(if (primary) 1.5.dp else 1.dp, accent.copy(alpha = if (primary) 0.9f else 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = StarlightWhite,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CompactMenuTile(
    title: String,
    icon: ImageVector,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = SpacePanel.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, SpaceBorder.copy(alpha = 0.8f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = CosmicCyan,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                color = StarlightWhite,
                maxLines = 1
            )
        }
    }
}
