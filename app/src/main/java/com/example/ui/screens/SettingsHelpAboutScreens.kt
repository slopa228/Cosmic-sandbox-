package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameSettings
import com.example.data.GraphicsQuality
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicViolet
import com.example.ui.theme.DeadRed
import com.example.ui.theme.NebulaMuted
import com.example.ui.theme.SpaceAbyss
import com.example.ui.theme.SpaceBorder
import com.example.ui.theme.SpacePanel
import com.example.ui.theme.StarlightWhite

private enum class SettingsTab(val title: String) {
    GRAPHICS("Графика"),
    AUDIO("Звук"),
    CONTROLS("Управление"),
    SIMULATION("Симуляция"),
    UI("Интерфейс")
}

@Composable
fun SettingsScreen(
    settings: GameSettings,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onResetSettings: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var activeTab by remember { mutableStateOf(SettingsTab.GRAPHICS) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceAbyss.copy(alpha = 0.88f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(14.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(18.dp),
            color = SpacePanel.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, SpaceBorder)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back), tint = StarlightWhite)
                        }
                        Text("НАСТРОЙКИ", style = MaterialTheme.typography.headlineMedium, color = StarlightWhite)
                    }
                    OutlinedButton(
                        onClick = onResetSettings,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, DeadRed.copy(alpha = 0.8f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DeadRed),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("settings_reset_button")
                    ) {
                        Icon(Icons.Filled.RestartAlt, null)
                        Spacer(Modifier.width(4.dp))
                        Text("Сбросить настройки", style = MaterialTheme.typography.labelLarge)
                    }
                }

                // Body: Tabs left, Controls right
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .width(156.dp)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SettingsTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { activeTab = tab }
                                    .testTag("settings_tab_${tab.name.lowercase()}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) CosmicCyan.copy(alpha = 0.22f) else SpaceAbyss.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, if (selected) CosmicCyan else SpaceBorder)
                            ) {
                                Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.padding(horizontal = 12.dp)) {
                                    Text(
                                        tab.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                                        color = if (selected) StarlightWhite else NebulaMuted
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(end = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        when (activeTab) {
                            SettingsTab.GRAPHICS -> {
                                Text("Качество графики", style = MaterialTheme.typography.labelMedium, color = CosmicCyan)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    GraphicsQuality.entries.forEach { q ->
                                        val selected = settings.quality == q
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) CosmicViolet.copy(alpha = 0.35f) else SpaceAbyss.copy(alpha = 0.55f),
                                            border = BorderStroke(1.dp, if (selected) CosmicViolet else SpaceBorder),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { onUpdateSettings { it.copy(quality = q) } }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(q.title, style = MaterialTheme.typography.bodySmall, color = StarlightWhite)
                                            }
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Лимит FPS:", style = MaterialTheme.typography.bodyMedium, color = StarlightWhite, modifier = Modifier.align(Alignment.CenterVertically))
                                    listOf(30, 60).forEach { fps ->
                                        val selected = settings.fpsLimit == fps
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) CosmicCyan.copy(alpha = 0.28f) else SpaceAbyss.copy(alpha = 0.55f),
                                            border = BorderStroke(1.dp, if (selected) CosmicCyan else SpaceBorder),
                                            modifier = Modifier
                                                .width(84.dp)
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { onUpdateSettings { it.copy(fpsLimit = fps) } }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text("$fps FPS", style = MaterialTheme.typography.labelLarge, color = StarlightWhite)
                                            }
                                        }
                                    }
                                }
                                SettingSwitch("Автоматическое качество", settings.autoQuality) { v -> onUpdateSettings { it.copy(autoQuality = v) } }
                                SettingSlider("Качество текстур", settings.textureQuality) { v -> onUpdateSettings { it.copy(textureQuality = v) } }
                                SettingSlider("Количество частиц", settings.particleDensity) { v -> onUpdateSettings { it.copy(particleDensity = v) } }
                                SettingSlider("Качество теней", settings.shadowQuality) { v -> onUpdateSettings { it.copy(shadowQuality = v) } }
                                SettingSlider("Качество атмосферы", settings.atmosphereQuality) { v -> onUpdateSettings { it.copy(atmosphereQuality = v) } }
                                SettingSlider("Разрешение рендеринга", settings.renderScale, 0.5f..1.0f) { v -> onUpdateSettings { it.copy(renderScale = v) } }
                                SettingSwitch("Сглаживание", settings.antiAliasing) { v -> onUpdateSettings { it.copy(antiAliasing = v) } }
                                SettingSwitch("Свечение (Bloom)", settings.bloomGlow) { v -> onUpdateSettings { it.copy(bloomGlow = v) } }
                                SettingSwitch("Отображение облаков", settings.showClouds) { v -> onUpdateSettings { it.copy(showClouds = v) } }
                                SettingSwitch("Отображение фрагментов", settings.showFragments) { v -> onUpdateSettings { it.copy(showFragments = v) } }
                                SettingSwitch("Отображение звёзд", settings.showStars) { v -> onUpdateSettings { it.copy(showStars = v) } }
                            }

                            SettingsTab.AUDIO -> {
                                SettingSwitch("Отключить весь звук", settings.allSoundMuted) { v -> onUpdateSettings { it.copy(allSoundMuted = v) } }
                                SettingSwitch("Отключить музыку", settings.musicMuted) { v -> onUpdateSettings { it.copy(musicMuted = v) } }
                                SettingSlider("Общая громкость", settings.masterVolume) { v -> onUpdateSettings { it.copy(masterVolume = v) } }
                                SettingSlider("Громкость музыки", settings.musicVolume) { v -> onUpdateSettings { it.copy(musicVolume = v) } }
                                SettingSlider("Громкость инструментов", settings.toolVolume) { v -> onUpdateSettings { it.copy(toolVolume = v) } }
                                SettingSlider("Громкость интерфейса", settings.uiVolume) { v -> onUpdateSettings { it.copy(uiVolume = v) } }
                            }

                            SettingsTab.CONTROLS -> {
                                SettingSlider("Чувствительность камеры", settings.cameraSensitivity, 0.4f..2.0f) { v -> onUpdateSettings { it.copy(cameraSensitivity = v) } }
                                SettingSlider("Скорость вращения", settings.rotationSpeed, 0.2f..2.5f) { v -> onUpdateSettings { it.copy(rotationSpeed = v) } }
                                SettingSlider("Скорость приближения", settings.zoomSpeed, 0.4f..2.0f) { v -> onUpdateSettings { it.copy(zoomSpeed = v) } }
                                SettingSlider("Плавность камеры", settings.cameraSmoothing, 0.2f..1.0f) { v -> onUpdateSettings { it.copy(cameraSmoothing = v) } }
                                SettingSwitch("Инверсия управления", settings.invertControls) { v -> onUpdateSettings { it.copy(invertControls = v) } }
                                SettingSwitch("Удержание инструмента", settings.holdToolEnabled) { v -> onUpdateSettings { it.copy(holdToolEnabled = v) } }
                                SettingSwitch("Автоматическое вращение", settings.autoRotate) { v -> onUpdateSettings { it.copy(autoRotate = v) } }
                            }

                            SettingsTab.SIMULATION -> {
                                SettingSlider("Начальная скорость времени", settings.defaultTimeScale, 0.5f..10f) { v -> onUpdateSettings { it.copy(defaultTimeScale = v) } }
                                SettingSlider("Количество фрагментов", settings.fragmentCountFactor, 0.2f..1.0f) { v -> onUpdateSettings { it.copy(fragmentCountFactor = v) } }
                                SettingSwitch("Вращение планеты", settings.planetSpinEnabled) { v -> onUpdateSettings { it.copy(planetSpinEnabled = v) } }
                                SettingSwitch("Гравитационные эффекты", settings.gravityEffectsEnabled) { v -> onUpdateSettings { it.copy(gravityEffectsEnabled = v) } }
                                SettingSwitch("Симуляция температуры", settings.temperatureSimEnabled) { v -> onUpdateSettings { it.copy(temperatureSimEnabled = v) } }
                                SettingSwitch("Симуляция населения", settings.populationSimEnabled) { v -> onUpdateSettings { it.copy(populationSimEnabled = v) } }
                                SettingSwitch("Симуляция атмосферы", settings.atmosphereSimEnabled) { v -> onUpdateSettings { it.copy(atmosphereSimEnabled = v) } }
                                SettingSwitch("Разрушение планет", settings.destructionSimEnabled) { v -> onUpdateSettings { it.copy(destructionSimEnabled = v) } }
                                SettingSwitch("Автоудаление частиц", settings.autoRemoveParticles) { v -> onUpdateSettings { it.copy(autoRemoveParticles = v) } }
                            }

                            SettingsTab.UI -> {
                                SettingSlider("Прозрачность панелей", settings.panelOpacity, 0.4f..1.0f) { v -> onUpdateSettings { it.copy(panelOpacity = v) } }
                                SettingSlider("Размер текста", settings.textScale, 0.85f..1.25f) { v -> onUpdateSettings { it.copy(textScale = v) } }
                                SettingSlider("Размер кнопок", settings.buttonSizeScale, 0.85f..1.2f) { v -> onUpdateSettings { it.copy(buttonSizeScale = v) } }
                                SettingSwitch("Отображение статистики", settings.showStatsPanel) { v -> onUpdateSettings { it.copy(showStatsPanel = v) } }
                                SettingSwitch("Названия инструментов", settings.showToolNames) { v -> onUpdateSettings { it.copy(showToolNames = v) } }
                                SettingSwitch("Сворачивать панели по умолчанию", settings.compactPanels) { v -> onUpdateSettings { it.copy(compactPanels = v) } }
                                SettingSwitch("Упрощённый интерфейс", settings.simplifiedUi) { v -> onUpdateSettings { it.copy(simplifiedUi = v) } }
                                SettingSwitch("Скрывать интерфейс при старте", settings.hideUi) { v -> onUpdateSettings { it.copy(hideUi = v) } }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SpaceAbyss.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = SpaceAbyss, checkedTrackColor = CosmicCyan)
        )
    }
}

@Composable
private fun SettingSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float> = 0f..1f,
    onChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SpaceAbyss.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
            val txt = if (range.endInclusive > 2.5f) String.format("%.1f", value) else "${(value * 100).toInt()}%"
            Text(txt, style = MaterialTheme.typography.labelMedium, color = CosmicCyan)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = CosmicCyan,
                activeTrackColor = CosmicCyan,
                inactiveTrackColor = SpaceBorder
            ),
            modifier = Modifier.height(30.dp)
        )
    }
}

@Composable
fun HelpScreen(onBack: () -> Unit) {
    BackHandler { onBack() }
    InfoModalShell(title = "СПРАВКА И УПРАВЛЕНИЕ", onBack = onBack) {
        HelpSection("Сенсорное управление", listOf(
            "Режим «Камера»: проведение одним пальцем вращает планету с плавной инерцией.",
            "Сведение / разведение двумя пальцами приближает и отдаляет камеру в любом режиме.",
            "Двойное нажатие в режиме «Камера» быстро переключает крупный и общий план.",
            "Режим «Инструмент»: нажатие или удержание воздействует прямо на выбранную точку поверхности."
        ))
        HelpSection("Категории инструментов", listOf(
            "Энергия — лазеры, лучи, плазменные импульсы и волны энергии.",
            "Космические объекты — метеориты, астероиды, ледяные кометы и фантастические тела.",
            "Природные эффекты — заморозка, нагревание, вулканы, штормы, аномалии и вихри.",
            "Разрушение — кратеры, огненные трещины, разделение на фрагменты и полный распад.",
            "Восстановление — ремонт поверхности, атмосферы, создание воды, возрождение населения."
        ))
        HelpSection("Стадии разрушения (1–8)", listOf(
            "От целой планеты через кратеры, светящиеся трещины и критическое состояние до разлёта фрагментов и полного взрыва.",
            "Кнопка «Ремонт» или «Сброс» в любой момент полностью возвращает планету к жизни."
        ))
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    BackHandler { onBack() }
    InfoModalShell(title = "ОБ ИГРЕ", onBack = onBack) {
        HelpSection("Cosmic Sandbox v1.0", listOf(
            "Полноценная 3D игра-песочница для Android в горизонтальном полноэкранном режиме.",
            "Нативный движок OpenGL ES 2.0 с процедурными текстурами, многоступенчатым разрушением, системой населения и офлайн-аудио.",
            "Работает полностью без интернета: все 18 планет, созданные миры, сохранения и настройки хранятся локально на устройстве.",
            "Оптимизирована для слабых и бюджетных смартфонов с автоматическим снижением качества при падении FPS."
        ))
    }
}

@Composable
private fun InfoModalShell(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceAbyss.copy(alpha = 0.88f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(18.dp),
            color = SpacePanel.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, SpaceBorder)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("info_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back), tint = StarlightWhite)
                    }
                    Text(title, style = MaterialTheme.typography.headlineMedium, color = StarlightWhite)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun HelpSection(title: String, items: List<String>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = SpaceAbyss.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, SpaceBorder.copy(alpha = 0.8f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = CosmicCyan)
            items.forEach { line ->
                Text("• $line", style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
            }
        }
    }
}
