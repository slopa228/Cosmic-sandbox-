package com.example.data

enum class PlanetArchetype(val displayName: String) {
    EARTH("Терра"),
    MARS("Пустынная каменистая"),
    VENUS("Плотная облачная"),
    MERCURY("Кратерная скалистая"),
    JUPITER("Газовый гигант"),
    SATURN("Окольцованный гигант"),
    URANUS("Ледяной гигант"),
    NEPTUNE("Штормовой гигант"),
    MOON("Спутник"),
    PLUTO("Карликовая ледяная"),
    SUN("Звезда"),
    ROCKY_EXO("Каменистая экзопланета"),
    ICE("Ледяная"),
    VOLCANIC("Вулканическая"),
    OCEAN("Океаническая"),
    DESERT("Пустынная"),
    FANTASY("Фантастическая"),
    GAS_CUSTOM("Газовая")
}

enum class DestructionStage(
    val level: Int,
    val title: String,
    val minDamage: Float
) {
    INTACT(1, "Целая планета", 0f),
    MINOR_DAMAGE(2, "Незначительные повреждения", 0.06f),
    CRATERS(3, "Появление кратеров", 0.18f),
    CRACKS(4, "Появление трещин", 0.34f),
    SEVERE_SURFACE(5, "Сильные изменения", 0.52f),
    CRITICAL(6, "Критическое состояние", 0.68f),
    FRAGMENTING(7, "Разделение на фрагменты", 0.84f),
    DESTROYED(8, "Полное разрушение", 0.97f);

    companion object {
        fun fromDamage(damage: Float): DestructionStage {
            val clamped = damage.coerceIn(0f, 1f)
            return entries.lastOrNull { clamped >= it.minDamage } ?: INTACT
        }
    }
}

enum class SandboxPlanetPreset(
    val displayName: String,
    val archetype: PlanetArchetype,
    val baseColor: Long,
    val secondaryColor: Long,
    val atmosphereColor: Long,
    val tempC: Float,
    val waterLevel: Float,
    val atmosphere: Float,
    val clouds: Float,
    val hasRings: Boolean,
    val ringColor: Long,
    val gravity: Float,
    val durability: Float
) {
    ROCKY("Каменная", PlanetArchetype.ROCKY_EXO, 0xFF8C7A6B, 0xFF4F463F, 0xFF9FB8D1, -20f, 0.15f, 0.35f, 0.2f, false, 0xFFB0A395, 1.0f, 1.2f),
    ICE("Ледяная", PlanetArchetype.ICE, 0xFFBEE9FA, 0xFF5FA8D3, 0xFF7DD3FC, -110f, 0.3f, 0.45f, 0.35f, false, 0xFF9ADFF7, 0.85f, 0.8f),
    GAS("Газовая", PlanetArchetype.GAS_CUSTOM, 0xFFD99B66, 0xFF8D5B4C, 0xFFF5CBA7, -140f, 0.0f, 1.0f, 0.8f, true, 0xFFD7C2A3, 2.1f, 0.9f),
    VOLCANIC("Вулканическая", PlanetArchetype.VOLCANIC, 0xFF3E2723, 0xFFFF5722, 0xFFFF7043, 420f, 0.0f, 0.6f, 0.4f, false, 0xFFFF8A65, 1.2f, 1.1f),
    OCEAN("Океаническая", PlanetArchetype.OCEAN, 0xFF0369A1, 0xFF0EA5E9, 0xFF38BDF8, 18f, 0.94f, 0.85f, 0.6f, false, 0xFF7DD3FC, 1.0f, 1.0f),
    DESERT("Пустынная", PlanetArchetype.DESERT, 0xFFD4A373, 0xFFA98467, 0xFFF4D58D, 48f, 0.06f, 0.4f, 0.1f, false, 0xFFE6CCB2, 0.9f, 1.15f),
    FANTASY("Фантастическая", PlanetArchetype.FANTASY, 0xFF7C3AED, 0xFF06B6D4, 0xFFD946EF, 24f, 0.55f, 0.9f, 0.5f, true, 0xFFE879F9, 1.05f, 1.0f),
    RANDOM("Случайная", PlanetArchetype.FANTASY, 0xFF22D3EE, 0xFFA855F7, 0xFF38BDF8, 0f, 0.5f, 0.7f, 0.4f, false, 0xFFCBD5E1, 1.0f, 1.0f)
}

data class PlanetDefinition(
    val id: String,
    val name: String,
    val typeLabel: String,
    val archetype: PlanetArchetype,
    val diameterKm: Int,
    val baseTempC: Float,
    val massLabel: String,
    val atmosphereLabel: String,
    val atmosphereDensity: Float, // 0..1
    val waterLevel: Float,        // 0..1
    val cloudDensity: Float,      // 0..1
    val hasRings: Boolean,
    val ringColorArgb: Long,
    val baseColorArgb: Long,
    val secondaryColorArgb: Long,
    val atmosphereColorArgb: Long,
    val radiusScale: Float,       // 0.55..1.45 visual scale in scene
    val rotationSpeed: Float,     // degrees/sec
    val axialTiltDeg: Float,
    val gravityG: Float,
    val durability: Float,        // 0.4..2.0 resistance to damage
    val defaultPopulation: Long,
    val description: String,
    val seed: Int = 42,
    val isCustom: Boolean = false
)
