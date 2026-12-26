package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.InteractionMode
import com.example.data.ToolCatalog
import com.example.data.ToolCategory
import com.example.data.ToolId
import com.example.ui.Formatters
import com.example.ui.ToolIcons
import com.example.ui.theme.AliveGreen
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicViolet
import com.example.ui.theme.DeadRed
import com.example.ui.theme.HeatAmber
import com.example.ui.theme.NebulaMuted
import com.example.ui.theme.SpaceAbyss
import com.example.ui.theme.SpaceBorder
import com.example.ui.theme.SpacePanel
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.WaterBlue
import com.example.viewmodel.CosmicUiState

@Composable
fun GameplayHud(
    state: CosmicUiState,
    onSelectCategory: (ToolCategory) -> Unit,
    onSelectTool: (ToolId) -> Unit,
    onSetMode: (InteractionMode) -> Unit,
    onSetPower: (Float) -> Unit,
    onSetSize: (Float) -> Unit,
    onTogglePause: () -> Unit,
    onSetTimeScale: (Float) -> Unit,
    onToggleAutoRotate: () -> Unit,
    onResetCamera: () -> Unit,
    onSwitchPlanet: (Int) -> Unit,
    onUndo: () -> Unit,
    onRepair: () -> Unit,
    onResetDamage: () -> Unit,
    onResetPopulation: () -> Unit,
    onOpenResetConfirm: () -> Unit,
    onDismissResetConfirm: () -> Unit,
    onConfirmFullReset: () -> Unit,
    onOpenPopulationDialog: () -> Unit,
    onDismissPopulationDialog: () -> Unit,
    onAddPopulation: (Long) -> Unit,
    onSaveSimulation: () -> Unit,
    onScreenshot: () -> Unit,
    onToggleLeftPanel: () -> Unit,
    onToggleRightPanel: () -> Unit,
    onToggleHudHidden: () -> Unit,
    onOpenSettings: () -> Unit,
    onExitToMenu: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val panelAlpha = state.settings.panelOpacity.coerceIn(0.4f, 0.96f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        if (state.hudHidden) {
            // Minimal single floating restore button when HUD is hidden
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(CircleShape),
                color = SpacePanel.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, CosmicCyan.copy(alpha = 0.6f))
            ) {
                IconButton(
                    onClick = onToggleHudHidden,
                    modifier = Modifier.testTag("hud_show_button")
                ) {
                    Icon(Icons.Filled.Visibility, stringResource(R.string.cd_show_hud), tint = CosmicCyan)
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // === TOP BAR ===
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = SpacePanel.copy(alpha = panelAlpha),
                    border = BorderStroke(1.dp, SpaceBorder.copy(alpha = 0.85f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Planet switcher
                        IconButton(onClick = { onSwitchPlanet(-1) }, modifier = Modifier.testTag("hud_prev_planet")) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.cd_prev_planet), tint = CosmicCyan, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.padding(horizontal = 2.dp)) {
                            Text(
                                text = state.activePlanet.name.uppercase(),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = StarlightWhite,
                                maxLines = 1
                            )
                            Text(
                                text = "${state.stage.level}/8 • ${state.stage.title}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = if (state.damage > 0.5f) DeadRed else CosmicCyan,
                                maxLines = 1
                            )
                        }
                        IconButton(onClick = { onSwitchPlanet(1) }, modifier = Modifier.testTag("hud_next_planet")) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.cd_next_planet), tint = CosmicCyan, modifier = Modifier.size(20.dp))
                        }

                        // Temp & Damage pills
                        HudBadge(
                            text = Formatters.formatTemperature(state.tempC),
                            color = if (state.tempC > 80f) HeatAmber else CosmicCyan
                        )
                        HudBadge(
                            text = "Урон ${(state.damage * 100).toInt()}%",
                            color = if (state.damage > 0.45f) DeadRed else NebulaMuted
                        )

                        Spacer(Modifier.width(8.dp))

                        TopIconBtn(
                            icon = if (state.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            desc = stringResource(if (state.isPaused) R.string.cd_play else R.string.cd_pause),
                            tint = if (state.isPaused) HeatAmber else StarlightWhite,
                            tag = "hud_pause_button",
                            onClick = onTogglePause
                        )
                        TopIconBtn(
                            icon = Icons.Filled.Sync,
                            desc = stringResource(R.string.cd_auto_rotate),
                            tint = if (state.autoRotate) CosmicCyan else NebulaMuted,
                            tag = "hud_autorotate_button",
                            onClick = onToggleAutoRotate
                        )
                        TopIconBtn(
                            icon = Icons.Filled.CenterFocusStrong,
                            desc = stringResource(R.string.cd_reset_camera),
                            tint = StarlightWhite,
                            tag = "hud_reset_cam_button",
                            onClick = onResetCamera
                        )
                        TopIconBtn(
                            icon = Icons.Filled.Save,
                            desc = stringResource(R.string.cd_save),
                            tint = StarlightWhite,
                            tag = "hud_save_button",
                            onClick = onSaveSimulation
                        )
                        TopIconBtn(
                            icon = Icons.Filled.CameraAlt,
                            desc = stringResource(R.string.cd_screenshot),
                            tint = StarlightWhite,
                            tag = "hud_screenshot_button",
                            onClick = onScreenshot
                        )
                        TopIconBtn(
                            icon = Icons.Filled.VisibilityOff,
                            desc = stringResource(R.string.cd_hide_hud),
                            tint = NebulaMuted,
                            tag = "hud_hide_button",
                            onClick = onToggleHudHidden
                        )
                        TopIconBtn(
                            icon = Icons.Filled.Settings,
                            desc = stringResource(R.string.cd_settings),
                            tint = StarlightWhite,
                            tag = "hud_settings_button",
                            onClick = onOpenSettings
                        )
                        TopIconBtn(
                            icon = Icons.Filled.Home,
                            desc = stringResource(R.string.cd_menu),
                            tint = CosmicViolet,
                            tag = "hud_menu_button",
                            onClick = onExitToMenu
                        )
                    }
                }

                // === MIDDLE AREA: Left Stats | Open 3D Planet Center | Right Tools ===
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    // LEFT PANEL (Population & Parameters)
                    if (state.settings.showStatsPanel) {
                        if (state.leftPanelExpanded) {
                            Surface(
                                modifier = Modifier
                                    .width(172.dp)
                                    .fillMaxHeight(),
                                shape = RoundedCornerShape(14.dp),
                                color = SpacePanel.copy(alpha = panelAlpha),
                                border = BorderStroke(1.dp, SpaceBorder.copy(alpha = 0.85f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("НАСЕЛЕНИЕ", style = MaterialTheme.typography.labelMedium, color = CosmicCyan)
                                        IconButton(
                                            onClick = onToggleLeftPanel,
                                            modifier = Modifier.testTag("hud_collapse_left")
                                        ) {
                                            Icon(Icons.Filled.ChevronLeft, stringResource(R.string.cd_collapse_left), tint = NebulaMuted, modifier = Modifier.size(18.dp))
                                        }
                                    }

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        PopStatRow("Живые", Formatters.formatPopulation(state.alivePopulation), AliveGreen)
                                        PopStatRow("Погибшие", Formatters.formatPopulation(state.deadPopulation), DeadRed)
                                        PopStatRow("Всего", Formatters.formatPopulation(state.totalPopulation), StarlightWhite)
                                        PopStatRow("Выжило", Formatters.formatPercent(state.survivalPercent), if (state.survivalPercent > 50f) AliveGreen else HeatAmber)

                                        OutlinedButton(
                                            onClick = onOpenPopulationDialog,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, AliveGreen.copy(alpha = 0.7f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("hud_add_population_button")
                                        ) {
                                            Icon(Icons.Filled.Add, null, tint = AliveGreen, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Население", style = MaterialTheme.typography.labelSmall, color = AliveGreen)
                                        }

                                        if (!state.settings.simplifiedUi) {
                                            Spacer(Modifier.height(2.dp))
                                            Text("ПАРАМЕТРЫ", style = MaterialTheme.typography.labelMedium, color = CosmicViolet)
                                            MiniBar("Целостность", (1f - state.damage), if (state.damage > 0.5f) DeadRed else AliveGreen)
                                            MiniBar("Атмосфера", state.atmosphere, CosmicCyan)
                                            MiniBar("Вода", state.waterLevel, WaterBlue)
                                            MiniBar("Жизнь", state.habitabilityPercent / 100f, CosmicViolet)

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                TextButton(
                                                    onClick = onResetDamage,
                                                    modifier = Modifier.weight(1f).height(48.dp)
                                                ) {
                                                    Text("Сбр. урон", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = CosmicCyan, maxLines = 1)
                                                }
                                                TextButton(
                                                    onClick = onResetPopulation,
                                                    modifier = Modifier.weight(1f).height(48.dp)
                                                ) {
                                                    Text("Сбр. нас.", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = AliveGreen, maxLines = 1)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SpacePanel.copy(alpha = panelAlpha),
                                border = BorderStroke(1.dp, SpaceBorder)
                            ) {
                                IconButton(
                                    onClick = onToggleLeftPanel,
                                    modifier = Modifier.testTag("hud_expand_left")
                                ) {
                                    Icon(Icons.Filled.ChevronRight, "Показать статистику", tint = CosmicCyan)
                                }
                            }
                        }
                    } else {
                        Spacer(Modifier.width(4.dp))
                    }

                    // CENTER CLEAR ZONE (3D planet lives unobstructed here!)
                    Box(modifier = Modifier.weight(1f))

                    // RIGHT PANEL (Tool Categories & Tool List)
                    if (state.rightPanelExpanded) {
                        Surface(
                            modifier = Modifier
                                .width(204.dp)
                                .fillMaxHeight(),
                            shape = RoundedCornerShape(14.dp),
                            color = SpacePanel.copy(alpha = panelAlpha),
                            border = BorderStroke(1.dp, SpaceBorder.copy(alpha = 0.85f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    IconButton(
                                        onClick = onToggleRightPanel,
                                        modifier = Modifier.testTag("hud_collapse_right")
                                    ) {
                                        Icon(Icons.Filled.ChevronRight, stringResource(R.string.cd_collapse_right), tint = NebulaMuted, modifier = Modifier.size(18.dp))
                                    }
                                    Text(
                                        state.selectedCategory.title.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(state.selectedCategory.accentArgb),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(end = 6.dp)
                                    )
                                }

                                // 5 Category icon tabs
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    ToolCategory.entries.forEach { cat ->
                                        val isSelected = state.selectedCategory == cat
                                        val catColor = Color(cat.accentArgb)
                                        Box(
                                            modifier = Modifier
                                                .size(width = 36.dp, height = 40.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSelected) catColor.copy(alpha = 0.25f) else Color.Transparent)
                                                .clickable { onSelectCategory(cat) }
                                                .testTag("cat_${cat.name.lowercase()}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                ToolIcons.forCategory(cat),
                                                contentDescription = cat.title,
                                                tint = if (isSelected) catColor else NebulaMuted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(4.dp))

                                val tools = ToolCatalog.toolsInCategory(state.selectedCategory)
                                LazyColumn(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    items(tools, key = { it.id.name }) { tool ->
                                        val isSelected = state.selectedToolId == tool.id
                                        val tColor = Color(tool.colorArgb)
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { onSelectTool(tool.id) }
                                                .testTag("tool_${tool.id.name.lowercase()}"),
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isSelected) tColor.copy(alpha = 0.24f) else SpaceAbyss.copy(alpha = 0.45f),
                                            border = BorderStroke(
                                                if (isSelected) 1.5.dp else 1.dp,
                                                if (isSelected) tColor else SpaceBorder.copy(alpha = 0.55f)
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    ToolIcons.forTool(tool.id),
                                                    contentDescription = tool.name,
                                                    tint = tColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                if (state.settings.showToolNames) {
                                                    Text(
                                                        text = tool.name,
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                            fontSize = 11.sp
                                                        ),
                                                        color = if (isSelected) StarlightWhite else NebulaMuted,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SpacePanel.copy(alpha = panelAlpha),
                            border = BorderStroke(1.dp, SpaceBorder)
                        ) {
                            IconButton(
                                onClick = onToggleRightPanel,
                                modifier = Modifier.testTag("hud_expand_right")
                            ) {
                                Icon(Icons.Filled.ChevronLeft, "Показать инструменты", tint = CosmicCyan)
                            }
                        }
                    }
                }

                // === BOTTOM CONTROL BAR ===
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = SpacePanel.copy(alpha = panelAlpha),
                    border = BorderStroke(1.dp, SpaceBorder.copy(alpha = 0.85f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Mode switch: Камера / Инструмент
                        ModePill(
                            label = "Камера",
                            icon = Icons.Filled.Videocam,
                            selected = state.interactionMode == InteractionMode.CAMERA,
                            tag = "mode_camera_button",
                            onClick = { onSetMode(InteractionMode.CAMERA) }
                        )
                        ModePill(
                            label = "Инструмент",
                            icon = Icons.Filled.TouchApp,
                            selected = state.interactionMode == InteractionMode.TOOL,
                            tag = "mode_tool_button",
                            onClick = { onSetMode(InteractionMode.TOOL) }
                        )

                        // Power slider
                        CompactSlider(
                            label = "Сила",
                            value = state.toolPower,
                            color = CosmicViolet,
                            onChange = onSetPower
                        )

                        // Size slider
                        CompactSlider(
                            label = "Размер",
                            value = state.toolSize,
                            color = CosmicCyan,
                            onChange = onSetSize
                        )

                        // Time speeds
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            listOf(0.5f, 1f, 2f, 5f, 10f).forEach { spd ->
                                val active = !state.isPaused && kotlin.math.abs(state.timeScale - spd) < 0.05f
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (active) CosmicCyan.copy(alpha = 0.28f) else SpaceAbyss.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, if (active) CosmicCyan else SpaceBorder),
                                    modifier = Modifier
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSetTimeScale(spd) }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 7.dp)) {
                                        Text(
                                            Formatters.formatTimeScale(spd),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (active) StarlightWhite else NebulaMuted
                                        )
                                    }
                                }
                            }
                        }

                        // Undo / Repair / Reset
                        IconButton(
                            onClick = onUndo,
                            enabled = state.canUndo,
                            modifier = Modifier.testTag("hud_undo_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Undo,
                                stringResource(R.string.cd_undo),
                                tint = if (state.canUndo) StarlightWhite else NebulaMuted.copy(alpha = 0.4f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        OutlinedButton(
                            onClick = onRepair,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, AliveGreen.copy(alpha = 0.85f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AliveGreen),
                            modifier = Modifier
                                .height(42.dp)
                                .testTag("hud_repair_button")
                        ) {
                            Icon(Icons.Filled.Build, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Ремонт", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                        }
                        OutlinedButton(
                            onClick = onOpenResetConfirm,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, DeadRed.copy(alpha = 0.85f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DeadRed),
                            modifier = Modifier
                                .height(42.dp)
                                .testTag("hud_reset_button")
                        ) {
                            Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Сброс", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }

        // Toast pill
        AnimatedVisibility(
            visible = state.toastMessage != null,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 56.dp)
        ) {
            state.toastMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SpacePanel.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, CosmicCyan.copy(alpha = 0.7f))
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = StarlightWhite,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }

    // Confirm Reset Dialog
    if (state.showResetConfirm) {
        AlertDialog(
            onDismissRequest = onDismissResetConfirm,
            containerColor = SpacePanel,
            title = { Text("Полный сброс планеты?", color = StarlightWhite) },
            text = { Text("Все повреждения, изменения температуры, атмосферы и населения будут возвращены к исходным значениям.", color = NebulaMuted) },
            confirmButton = {
                Button(
                    onClick = onConfirmFullReset,
                    colors = ButtonDefaults.buttonColors(containerColor = DeadRed, contentColor = StarlightWhite),
                    modifier = Modifier.testTag("confirm_reset_yes")
                ) {
                    Text("Сбросить")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissResetConfirm) {
                    Text("Отмена", color = StarlightWhite)
                }
            }
        )
    }

    // Add Custom Population Dialog
    if (state.showPopulationDialog) {
        AlertDialog(
            onDismissRequest = onDismissPopulationDialog,
            containerColor = SpacePanel,
            title = { Text("Добавить население", color = StarlightWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Выберите количество условных жителей для заселения планеты «${state.activePlanet.name}»:", color = NebulaMuted, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PopPresetBtn("+100 млн", Modifier.weight(1f)) { onAddPopulation(100_000_000L) }
                        PopPresetBtn("+1 млрд", Modifier.weight(1f)) { onAddPopulation(1_000_000_000L) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PopPresetBtn("+5 млрд", Modifier.weight(1f)) { onAddPopulation(5_000_000_000L) }
                        PopPresetBtn("+8 млрд", Modifier.weight(1f)) { onAddPopulation(8_000_000_000L) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = onDismissPopulationDialog) {
                    Text("Закрыть", color = StarlightWhite)
                }
            }
        )
    }
}

@Composable
private fun PopPresetBtn(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = AliveGreen.copy(alpha = 0.25f), contentColor = AliveGreen),
        border = BorderStroke(1.dp, AliveGreen.copy(alpha = 0.7f)),
        modifier = modifier.height(48.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun TopIconBtn(
    icon: ImageVector,
    desc: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick, modifier = Modifier.testTag(tag)) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun HudBadge(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = SpaceAbyss.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = color,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            maxLines = 1
        )
    }
}

@Composable
private fun PopStatRow(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = NebulaMuted)
        Text(value, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = color)
    }
}

@Composable
private fun MiniBar(label: String, fraction: Float, color: Color) {
    val clamped = fraction.coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = NebulaMuted)
            Text("${(clamped * 100).toInt()}%", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = color)
        }
        LinearProgressIndicator(
            progress = { clamped },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = SpaceAbyss.copy(alpha = 0.8f)
        )
    }
}

@Composable
private fun ModePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val accent = if (selected) CosmicCyan else NebulaMuted
    Surface(
        modifier = Modifier
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) CosmicCyan.copy(alpha = 0.26f) else SpaceAbyss.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, if (selected) CosmicCyan else SpaceBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (selected) StarlightWhite else NebulaMuted, maxLines = 1)
        }
    }
}

@Composable
private fun CompactSlider(
    label: String,
    value: Float,
    color: Color,
    onChange: (Float) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.width(126.dp)
    ) {
        Text(
            "$label ${(value * 100).toInt()}%",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = NebulaMuted,
            maxLines = 1,
            modifier = Modifier.width(48.dp)
        )
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0.1f..1.0f,
            colors = SliderDefaults.colors(
                thumbColor = color,
                activeTrackColor = color,
                inactiveTrackColor = SpaceBorder
            ),
            modifier = Modifier.weight(1f)
        )
    }
}
