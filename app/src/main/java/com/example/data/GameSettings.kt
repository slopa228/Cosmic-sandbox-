package com.example.data

enum class GraphicsQuality(val title: String, val sphereSegments: Int, val textureWidth: Int, val maxParticles: Int) {
    LOW("Низкое", 28, 256, 90),
    MEDIUM("Среднее", 40, 384, 170),
    HIGH("Высокое", 56, 512, 260),
    ULTRA("Ультра", 72, 768, 360)
}

enum class InteractionMode(val title: String) {
    CAMERA("Камера"),
    TOOL("Инструмент")
}

data class GameSettings(
    // Графика
    val quality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val autoQuality: Boolean = true,
    val textureQuality: Float = 0.7f,
    val particleDensity: Float = 0.8f,
    val shadowQuality: Float = 0.75f,
    val atmosphereQuality: Float = 0.85f,
    val antiAliasing: Boolean = true,
    val renderScale: Float = 1.0f,
    val bloomGlow: Boolean = true,
    val showClouds: Boolean = true,
    val showFragments: Boolean = true,
    val showStars: Boolean = true,
    val fpsLimit: Int = 60,

    // Звук
    val masterVolume: Float = 0.8f,
    val musicVolume: Float = 0.45f,
    val toolVolume: Float = 0.8f,
    val uiVolume: Float = 0.65f,
    val musicMuted: Boolean = false,
    val allSoundMuted: Boolean = false,

    // Управление
    val cameraSensitivity: Float = 1.0f,
    val rotationSpeed: Float = 1.0f,
    val zoomSpeed: Float = 1.0f,
    val invertControls: Boolean = false,
    val holdToolEnabled: Boolean = true,
    val autoRotate: Boolean = true,
    val cameraSmoothing: Float = 0.85f,

    // Симуляция
    val defaultTimeScale: Float = 1.0f,
    val planetSpinEnabled: Boolean = true,
    val gravityEffectsEnabled: Boolean = true,
    val temperatureSimEnabled: Boolean = true,
    val populationSimEnabled: Boolean = true,
    val atmosphereSimEnabled: Boolean = true,
    val destructionSimEnabled: Boolean = true,
    val fragmentCountFactor: Float = 0.8f,
    val autoRemoveParticles: Boolean = true,

    // Интерфейс
    val textScale: Float = 1.0f,
    val panelOpacity: Float = 0.82f,
    val buttonSizeScale: Float = 1.0f,
    val showStatsPanel: Boolean = true,
    val showToolNames: Boolean = true,
    val compactPanels: Boolean = false,
    val simplifiedUi: Boolean = false,
    val hideUi: Boolean = false
)
