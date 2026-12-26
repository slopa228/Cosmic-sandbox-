package com.example.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.BurstMode
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Cyclone
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.Flare
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.ScatterPlot
import androidx.compose.material.icons.filled.Storm
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.ToolCategory
import com.example.data.ToolId

object ToolIcons {

    fun forCategory(category: ToolCategory): ImageVector = when (category) {
        ToolCategory.ENERGY -> Icons.Filled.Bolt
        ToolCategory.COSMIC_OBJECTS -> Icons.Filled.RocketLaunch
        ToolCategory.NATURAL -> Icons.Filled.Storm
        ToolCategory.DESTRUCTION -> Icons.Filled.Dangerous
        ToolCategory.RESTORATION -> Icons.Filled.Healing
    }

    fun forTool(id: ToolId): ImageVector = when (id) {
        ToolId.COSMIC_LASER -> Icons.Filled.Flare
        ToolId.ENERGY_BEAM -> Icons.Filled.Bolt
        ToolId.PLASMA_PULSE -> Icons.Filled.RadioButtonChecked
        ToolId.ENERGY_SPHERE -> Icons.Filled.BrightnessHigh
        ToolId.ENERGY_WAVE -> Icons.Filled.Waves
        ToolId.DESTRUCTION_RAY -> Icons.Filled.AutoAwesome

        ToolId.SMALL_METEOR -> Icons.Filled.Circle
        ToolId.LARGE_METEOR -> Icons.Filled.Whatshot
        ToolId.ASTEROID -> Icons.Filled.Terrain
        ToolId.COMET -> Icons.Filled.AcUnit
        ToolId.FANTASY_OBJECT -> Icons.Filled.AutoAwesome

        ToolId.FREEZE -> Icons.Filled.AcUnit
        ToolId.HEAT -> Icons.Filled.LocalFireDepartment
        ToolId.VOLCANIC_ACTIVITY -> Icons.Filled.Whatshot
        ToolId.CHANGE_ATMOSPHERE -> Icons.Filled.Cloud
        ToolId.COSMIC_STORM -> Icons.Filled.Thunderstorm
        ToolId.GRAVITY_ANOMALY -> Icons.Filled.ScatterPlot
        ToolId.ENERGY_VORTEX -> Icons.Filled.Cyclone

        ToolId.CREATE_CRATERS -> Icons.Filled.Grain
        ToolId.CREATE_CRACKS -> Icons.Filled.BrokenImage
        ToolId.ALTER_SURFACE -> Icons.Filled.Landscape
        ToolId.SPLIT_FRAGMENTS -> Icons.Filled.BurstMode
        ToolId.GRADUAL_DESTRUCTION -> Icons.Filled.Dangerous
        ToolId.FULL_DESTRUCTION -> Icons.Filled.Whatshot

        ToolId.RESTORE_SURFACE -> Icons.Filled.Healing
        ToolId.RESTORE_ATMOSPHERE -> Icons.Filled.Cloud
        ToolId.CREATE_WATER -> Icons.Filled.WaterDrop
        ToolId.RESTORE_POPULATION -> Icons.Filled.Groups
        ToolId.FULL_REPAIR -> Icons.Filled.Build
        ToolId.FULL_RESET -> Icons.Filled.Refresh
    }
}
