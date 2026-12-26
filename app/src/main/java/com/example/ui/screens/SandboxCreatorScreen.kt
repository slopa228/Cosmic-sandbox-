package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PlanetDefinition
import com.example.data.SandboxPlanetPreset
import com.example.ui.Formatters
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicViolet
import com.example.ui.theme.DeadRed
import com.example.ui.theme.NebulaMuted
import com.example.ui.theme.SpaceAbyss
import com.example.ui.theme.SpaceBorder
import com.example.ui.theme.SpacePanel
import com.example.ui.theme.StarlightWhite

private val SurfaceColorSwatches = listOf(
    0xFF2D8C4EL, 0xFF0284C7L, 0xFFC25934L, 0xFFD4A373L,
    0xFFBEE9FAL, 0xFF7C3AEDL, 0xFFEC4899L, 0xFF3E2723L
)

private val AtmosphereColorSwatches = listOf(
    0xFF38BDF8L, 0xFFA855F7L, 0xFFEC4899L, 0xFFFBBF24L,
    0xFF34D399L, 0xFFFF6B35L, 0xFFE2E8F0L, 0xFF22D3EEL
)

@Composable
fun SandboxCreatorScreen(
    draft: PlanetDefinition,
    customPlanets: List<PlanetDefinition>,
    onUpdateDraft: ((PlanetDefinition) -> PlanetDefinition) -> Unit,
    onApplyPreset: (SandboxPlanetPreset) -> Unit,
    onSave: () -> Unit,
    onLoadCustom: (PlanetDefinition) -> Unit,
    onDeleteCustom: (String) -> Unit,
    onPlay: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left: header + open window to live 3D planet preview
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SpacePanel.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, SpaceBorder)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 12.dp)) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("sandbox_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back), tint = StarlightWhite)
                        }
                        Text("ПЕСОЧНИЦА • РЕДАКТОР", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
                    }
                }

                // Bottom quick actions under live planet
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onApplyPreset(SandboxPlanetPreset.RANDOM) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CosmicViolet),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sandbox_random_button")
                    ) {
                        Icon(Icons.Filled.Casino, null, tint = CosmicViolet, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Случайно", color = StarlightWhite, style = MaterialTheme.typography.labelLarge)
                    }

                    OutlinedButton(
                        onClick = onSave,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CosmicCyan),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sandbox_save_button")
                    ) {
                        Icon(Icons.Filled.Save, null, tint = CosmicCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Сохранить", color = StarlightWhite, style = MaterialTheme.typography.labelLarge)
                    }

                    Button(
                        onClick = onPlay,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CosmicCyan, contentColor = SpaceAbyss),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sandbox_play_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ИГРАТЬ", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }

            // Right: scrollable editor panel
            Surface(
                modifier = Modifier
                    .width(340.dp)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(16.dp),
                color = SpacePanel.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, CosmicViolet.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draft.name,
                        onValueChange = { name -> onUpdateDraft { it.copy(name = name.take(24)) } },
                        label = { Text("Название планеты") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CosmicCyan,
                            unfocusedBorderColor = SpaceBorder,
                            focusedTextColor = StarlightWhite,
                            unfocusedTextColor = StarlightWhite,
                            focusedLabelColor = CosmicCyan,
                            unfocusedLabelColor = NebulaMuted
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sandbox_name_input")
                    )

                    Text("Тип планеты", style = MaterialTheme.typography.labelMedium, color = CosmicCyan)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SandboxPlanetPreset.entries) { preset ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (draft.typeLabel == preset.displayName) CosmicViolet.copy(alpha = 0.35f) else SpaceAbyss.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, if (draft.typeLabel == preset.displayName) CosmicViolet else SpaceBorder),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onApplyPreset(preset) }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                    Text(preset.displayName, style = MaterialTheme.typography.bodySmall, color = StarlightWhite, maxLines = 1)
                                }
                            }
                        }
                    }

                    ColorSwatchRow("Цвет поверхности", SurfaceColorSwatches, draft.baseColorArgb) { c ->
                        onUpdateDraft { it.copy(baseColorArgb = c) }
                    }
                    ColorSwatchRow("Цвет атмосферы", AtmosphereColorSwatches, draft.atmosphereColorArgb) { c ->
                        onUpdateDraft { it.copy(atmosphereColorArgb = c, ringColorArgb = c) }
                    }

                    EditorSlider("Размер", "${(draft.radiusScale * 100).toInt()}%", draft.radiusScale, 0.6f..1.35f) { v ->
                        onUpdateDraft { it.copy(radiusScale = v, diameterKm = (v * 12742).toInt()) }
                    }
                    EditorSlider("Температура", Formatters.formatTemperature(draft.baseTempC), draft.baseTempC, -220f..650f) { v ->
                        onUpdateDraft { it.copy(baseTempC = v) }
                    }
                    EditorSlider("Атмосфера", "${(draft.atmosphereDensity * 100).toInt()}%", draft.atmosphereDensity, 0f..1f) { v ->
                        onUpdateDraft { it.copy(atmosphereDensity = v) }
                    }
                    EditorSlider("Облака", "${(draft.cloudDensity * 100).toInt()}%", draft.cloudDensity, 0f..1f) { v ->
                        onUpdateDraft { it.copy(cloudDensity = v) }
                    }
                    EditorSlider("Вода", "${(draft.waterLevel * 100).toInt()}%", draft.waterLevel, 0f..1f) { v ->
                        onUpdateDraft { it.copy(waterLevel = v) }
                    }
                    EditorSlider("Вращение", "${String.format("%.1f", draft.rotationSpeed)}°/с", draft.rotationSpeed, -14f..14f) { v ->
                        onUpdateDraft { it.copy(rotationSpeed = v) }
                    }
                    EditorSlider("Гравитация", "${String.format("%.2f", draft.gravityG)} g", draft.gravityG, 0.1f..3.0f) { v ->
                        onUpdateDraft { it.copy(gravityG = v) }
                    }
                    EditorSlider("Прочность", "${(draft.durability * 100).toInt()}%", draft.durability, 0.4f..2.0f) { v ->
                        onUpdateDraft { it.copy(durability = v) }
                    }
                    EditorSlider(
                        "Население",
                        Formatters.formatPopulation(draft.defaultPopulation),
                        (draft.defaultPopulation / 1_000_000_000f),
                        0f..12f
                    ) { v ->
                        onUpdateDraft { it.copy(defaultPopulation = (v * 1_000_000_000f).toLong()) }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Планетарные кольца", style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
                        Switch(
                            checked = draft.hasRings,
                            onCheckedChange = { enabled -> onUpdateDraft { it.copy(hasRings = enabled) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = SpaceAbyss, checkedTrackColor = CosmicCyan)
                        )
                    }

                    if (customPlanets.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Сохранённые планеты (${customPlanets.size})", style = MaterialTheme.typography.labelMedium, color = CosmicCyan)
                        customPlanets.forEach { saved ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SpaceAbyss.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, SpaceBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onLoadCustom(saved) }
                                        .padding(start = 10.dp, end = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        saved.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StarlightWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { onDeleteCustom(saved.id) }) {
                                        Icon(Icons.Filled.Delete, "Удалить", tint = DeadRed, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    label: String,
    colors: List<Long>,
    selectedArgb: Long,
    onPick: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = NebulaMuted)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(vertical = 2.dp)) {
            items(colors) { c ->
                val active = c == selectedArgb
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onPick(c) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (active) 32.dp else 26.dp)
                            .clip(CircleShape)
                            .background(Color(c))
                            .border(if (active) 2.5.dp else 1.dp, if (active) StarlightWhite else SpaceBorder, CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = NebulaMuted)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = CosmicCyan)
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
            modifier = Modifier.height(32.dp)
        )
    }
}
