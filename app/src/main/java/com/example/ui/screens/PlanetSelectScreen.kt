package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PlanetDefinition
import com.example.ui.Formatters
import com.example.ui.theme.AliveGreen
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicViolet
import com.example.ui.theme.NebulaMuted
import com.example.ui.theme.SpaceAbyss
import com.example.ui.theme.SpaceBorder
import com.example.ui.theme.SpacePanel
import com.example.ui.theme.StarlightWhite

@Composable
fun PlanetSelectScreen(
    planets: List<PlanetDefinition>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    onRandomize: () -> Unit,
    onStart: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val safeIndex = selectedIndex.coerceIn(0, (planets.size - 1).coerceAtLeast(0))
    val selectedPlanet = planets.getOrNull(safeIndex) ?: return
    val listState = rememberLazyListState()

    LaunchedEffect(safeIndex) {
        listState.animateScrollToItem((safeIndex - 1).coerceAtLeast(0))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SpacePanel.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, SpaceBorder)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 12.dp)) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("select_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back), tint = StarlightWhite)
                        }
                        Text(
                            text = "ВЫБОР ПЛАНЕТЫ (${safeIndex + 1}/${planets.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = StarlightWhite
                        )
                    }
                }

                if (selectedPlanet.id == "random_world") {
                    OutlinedButton(
                        onClick = onRandomize,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CosmicViolet),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("select_randomize_button")
                    ) {
                        Icon(Icons.Filled.Casino, null, tint = CosmicViolet, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Новый мир", color = StarlightWhite, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Middle: clear space on left for 3D rotating planet + Info panel on right
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left/Center arrows & live 3D planet window
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = SpacePanel.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, SpaceBorder)
                        ) {
                            IconButton(
                                onClick = { onSelectIndex(safeIndex - 1) },
                                modifier = Modifier.testTag("select_prev_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    stringResource(R.string.cd_prev_planet),
                                    tint = CosmicCyan
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = SpacePanel.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, SpaceBorder)
                        ) {
                            IconButton(
                                onClick = { onSelectIndex(safeIndex + 1) },
                                modifier = Modifier.testTag("select_next_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    stringResource(R.string.cd_next_planet),
                                    tint = CosmicCyan
                                )
                            }
                        }
                    }
                }

                // Right info card
                Surface(
                    modifier = Modifier
                        .width(268.dp)
                        .fillMaxSize(),
                    shape = RoundedCornerShape(16.dp),
                    color = SpacePanel.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, CosmicCyan.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color(selectedPlanet.baseColorArgb))
                                )
                                Text(
                                    text = selectedPlanet.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                                    color = StarlightWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = selectedPlanet.typeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = CosmicCyan
                            )
                            Text(
                                text = selectedPlanet.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = NebulaMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            StatLine("Диаметр", Formatters.formatDiameter(selectedPlanet.diameterKm))
                            StatLine("Температура", Formatters.formatTemperature(selectedPlanet.baseTempC))
                            StatLine("Масса", selectedPlanet.massLabel)
                            StatLine("Атмосфера", selectedPlanet.atmosphereLabel)
                            StatLine("Кольца", if (selectedPlanet.hasRings) "Есть" else "Нет")
                            StatLine(
                                "Население",
                                Formatters.formatPopulation(selectedPlanet.defaultPopulation),
                                valueColor = if (selectedPlanet.defaultPopulation > 0L) AliveGreen else NebulaMuted
                            )
                        }

                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = onStart,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CosmicCyan, contentColor = SpaceAbyss),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("select_start_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("НАЧАТЬ", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }

            // Bottom horizontal carousel
            LazyRow(
                state = listState,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(planets) { index, item ->
                    val isSelected = index == safeIndex
                    Surface(
                        modifier = Modifier
                            .width(116.dp)
                            .height(50.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectIndex(index) }
                            .testTag("planet_card_${item.id}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) CosmicCyan.copy(alpha = 0.22f) else SpacePanel.copy(alpha = 0.78f),
                        border = BorderStroke(
                            if (isSelected) 1.5.dp else 1.dp,
                            if (isSelected) CosmicCyan else SpaceBorder.copy(alpha = 0.7f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(
                                                Color(item.baseColorArgb),
                                                Color(item.secondaryColorArgb)
                                            )
                                        )
                                    )
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isSelected) StarlightWhite else NebulaMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.typeLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                    color = if (isSelected) CosmicCyan else NebulaMuted.copy(alpha = 0.75f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatLine(label: String, value: String, valueColor: Color = StarlightWhite) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = NebulaMuted,
            modifier = Modifier.padding(end = 6.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
