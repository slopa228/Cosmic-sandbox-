package com.example.data

enum class ToolCategory(val title: String, val shortTitle: String, val accentArgb: Long) {
    ENERGY("Энергия", "Энергия", 0xFF22D3EE),
    COSMIC_OBJECTS("Космические объекты", "Объекты", 0xFFF59E0B),
    NATURAL("Природные эффекты", "Природа", 0xFFA855F7),
    DESTRUCTION("Разрушение", "Разруш.", 0xFFF43F5E),
    RESTORATION("Восстановление", "Ремонт", 0xFF10B981)
}

enum class ToolId {
    // Energy
    COSMIC_LASER,
    ENERGY_BEAM,
    PLASMA_PULSE,
    ENERGY_SPHERE,
    ENERGY_WAVE,
    DESTRUCTION_RAY,
    // Cosmic objects
    SMALL_METEOR,
    LARGE_METEOR,
    ASTEROID,
    COMET,
    FANTASY_OBJECT,
    // Natural effects
    FREEZE,
    HEAT,
    VOLCANIC_ACTIVITY,
    CHANGE_ATMOSPHERE,
    COSMIC_STORM,
    GRAVITY_ANOMALY,
    ENERGY_VORTEX,
    // Destruction
    CREATE_CRATERS,
    CREATE_CRACKS,
    ALTER_SURFACE,
    SPLIT_FRAGMENTS,
    GRADUAL_DESTRUCTION,
    FULL_DESTRUCTION,
    // Restoration
    RESTORE_SURFACE,
    RESTORE_ATMOSPHERE,
    CREATE_WATER,
    RESTORE_POPULATION,
    FULL_REPAIR,
    FULL_RESET
}

enum class ToolSoundType {
    LASER,
    BEAM,
    PLASMA,
    METEOR,
    FREEZE,
    HEAT,
    STORM,
    VORTEX,
    CRACK,
    EXPLOSION,
    REPAIR,
    RESET
}

enum class ToolEffectMode {
    CONTINUOUS_BEAM,
    PROJECTILE,
    SHOCKWAVE,
    VORTEX_ORB,
    SURFACE_BRUSH,
    INSTANT_GLOBAL
}

data class ToolDefinition(
    val id: ToolId,
    val name: String,
    val category: ToolCategory,
    val colorArgb: Long,
    val soundType: ToolSoundType,
    val effectMode: ToolEffectMode,
    val damageDelta: Float = 0f,
    val tempDelta: Float = 0f,
    val atmosphereDelta: Float = 0f,
    val waterDelta: Float = 0f,
    val populationFactor: Float = 0f, // negative kills fraction, positive restores
    val isContinuous: Boolean = false,
    val shortHint: String = ""
)

object ToolCatalog {

    val allTools: List<ToolDefinition> = listOf(
        // Энергия
        ToolDefinition(
            ToolId.COSMIC_LASER, "Космический лазер", ToolCategory.ENERGY, 0xFFFF2E63,
            ToolSoundType.LASER, ToolEffectMode.CONTINUOUS_BEAM,
            damageDelta = 0.022f, tempDelta = 18f, populationFactor = -0.025f,
            isContinuous = true, shortHint = "Прожигает узкий след в коре планеты"
        ),
        ToolDefinition(
            ToolId.ENERGY_BEAM, "Энергетический луч", ToolCategory.ENERGY, 0xFF22D3EE,
            ToolSoundType.BEAM, ToolEffectMode.CONTINUOUS_BEAM,
            damageDelta = 0.032f, tempDelta = 26f, atmosphereDelta = -0.015f, populationFactor = -0.038f,
            isContinuous = true, shortHint = "Мощный поток ионов с плазменным свечением"
        ),
        ToolDefinition(
            ToolId.PLASMA_PULSE, "Плазменный импульс", ToolCategory.ENERGY, 0xFFA855F7,
            ToolSoundType.PLASMA, ToolEffectMode.SHOCKWAVE,
            damageDelta = 0.065f, tempDelta = 38f, atmosphereDelta = -0.03f, populationFactor = -0.065f,
            isContinuous = false, shortHint = "Ударная волна плазмы по поверхности"
        ),
        ToolDefinition(
            ToolId.ENERGY_SPHERE, "Энергетическая сфера", ToolCategory.ENERGY, 0xFF38BDF8,
            ToolSoundType.PLASMA, ToolEffectMode.VORTEX_ORB,
            damageDelta = 0.04f, tempDelta = 22f, populationFactor = -0.045f,
            isContinuous = true, shortHint = "Зависающий шар, разряжающий энергию"
        ),
        ToolDefinition(
            ToolId.ENERGY_WAVE, "Волна энергии", ToolCategory.ENERGY, 0xFFEC4899,
            ToolSoundType.BEAM, ToolEffectMode.SHOCKWAVE,
            damageDelta = 0.08f, tempDelta = 45f, atmosphereDelta = -0.05f, populationFactor = -0.09f,
            isContinuous = false, shortHint = "Широкая кольцевая волна разрушения"
        ),
        ToolDefinition(
            ToolId.DESTRUCTION_RAY, "Разрушающий луч", ToolCategory.ENERGY, 0xFFFF0055,
            ToolSoundType.EXPLOSION, ToolEffectMode.CONTINUOUS_BEAM,
            damageDelta = 0.065f, tempDelta = 75f, atmosphereDelta = -0.04f, populationFactor = -0.09f,
            isContinuous = true, shortHint = "Сверхмощный фантастический луч"
        ),

        // Космические объекты
        ToolDefinition(
            ToolId.SMALL_METEOR, "Малый метеорит", ToolCategory.COSMIC_OBJECTS, 0xFFF59E0B,
            ToolSoundType.METEOR, ToolEffectMode.PROJECTILE,
            damageDelta = 0.035f, tempDelta = 15f, populationFactor = -0.025f,
            isContinuous = false, shortHint = "Оставляет небольшой горящий кратер"
        ),
        ToolDefinition(
            ToolId.LARGE_METEOR, "Большой метеорит", ToolCategory.COSMIC_OBJECTS, 0xFFEA580C,
            ToolSoundType.METEOR, ToolEffectMode.PROJECTILE,
            damageDelta = 0.085f, tempDelta = 48f, atmosphereDelta = -0.04f, populationFactor = -0.085f,
            isContinuous = false, shortHint = "Вызывает крупную вспышку и разлом"
        ),
        ToolDefinition(
            ToolId.ASTEROID, "Астероид", ToolCategory.COSMIC_OBJECTS, 0xFF94A3B8,
            ToolSoundType.EXPLOSION, ToolEffectMode.PROJECTILE,
            damageDelta = 0.14f, tempDelta = 85f, atmosphereDelta = -0.07f, populationFactor = -0.16f,
            isContinuous = false, shortHint = "Тяжёлое тело с ударной волной"
        ),
        ToolDefinition(
            ToolId.COMET, "Комета", ToolCategory.COSMIC_OBJECTS, 0xFF67E8F9,
            ToolSoundType.FREEZE, ToolEffectMode.PROJECTILE,
            damageDelta = 0.06f, tempDelta = -32f, waterDelta = 0.06f, populationFactor = -0.05f,
            isContinuous = false, shortHint = "Ледяная комета: охлаждает и приносит воду"
        ),
        ToolDefinition(
            ToolId.FANTASY_OBJECT, "Фантастический объект", ToolCategory.COSMIC_OBJECTS, 0xFFD946EF,
            ToolSoundType.PLASMA, ToolEffectMode.PROJECTILE,
            damageDelta = 0.12f, tempDelta = 60f, atmosphereDelta = -0.05f, populationFactor = -0.12f,
            isContinuous = false, shortHint = "Кристаллическое тело с неоновым взрывом"
        ),

        // Природные эффекты
        ToolDefinition(
            ToolId.FREEZE, "Заморозка", ToolCategory.NATURAL, 0xFF67E8F9,
            ToolSoundType.FREEZE, ToolEffectMode.SURFACE_BRUSH,
            damageDelta = 0.0f, tempDelta = -36f, populationFactor = -0.015f,
            isContinuous = true, shortHint = "Покрывает поверхность льдом и инеем"
        ),
        ToolDefinition(
            ToolId.HEAT, "Нагревание", ToolCategory.NATURAL, 0xFFFB923C,
            ToolSoundType.HEAT, ToolEffectMode.SURFACE_BRUSH,
            damageDelta = 0.008f, tempDelta = 42f, waterDelta = -0.025f, populationFactor = -0.02f,
            isContinuous = true, shortHint = "Повышает температуру и испаряет воду"
        ),
        ToolDefinition(
            ToolId.VOLCANIC_ACTIVITY, "Вулканическая активность", ToolCategory.NATURAL, 0xFFEF4444,
            ToolSoundType.HEAT, ToolEffectMode.SURFACE_BRUSH,
            damageDelta = 0.03f, tempDelta = 55f, atmosphereDelta = -0.015f, populationFactor = -0.035f,
            isContinuous = true, shortHint = "Прорывает огненные трещины и магму"
        ),
        ToolDefinition(
            ToolId.CHANGE_ATMOSPHERE, "Изменение атмосферы", ToolCategory.NATURAL, 0xFF60A5FA,
            ToolSoundType.STORM, ToolEffectMode.VORTEX_ORB,
            damageDelta = 0.0f, atmosphereDelta = 0.06f, tempDelta = -5f,
            isContinuous = true, shortHint = "Меняет плотность и свечение атмосферы"
        ),
        ToolDefinition(
            ToolId.COSMIC_STORM, "Космический шторм", ToolCategory.NATURAL, 0xFF818CF8,
            ToolSoundType.STORM, ToolEffectMode.VORTEX_ORB,
            damageDelta = 0.02f, tempDelta = -10f, atmosphereDelta = -0.035f, populationFactor = -0.03f,
            isContinuous = true, shortHint = "Электрический вихрь с молниями"
        ),
        ToolDefinition(
            ToolId.GRAVITY_ANOMALY, "Гравитационная аномалия", ToolCategory.NATURAL, 0xFFC084FC,
            ToolSoundType.VORTEX, ToolEffectMode.VORTEX_ORB,
            damageDelta = 0.045f, atmosphereDelta = -0.03f, populationFactor = -0.045f,
            isContinuous = true, shortHint = "Искажает поле и отрывает осколки коры"
        ),
        ToolDefinition(
            ToolId.ENERGY_VORTEX, "Энергетический вихрь", ToolCategory.NATURAL, 0xFF2DD4BF,
            ToolSoundType.VORTEX, ToolEffectMode.VORTEX_ORB,
            damageDelta = 0.035f, tempDelta = 15f, populationFactor = -0.035f,
            isContinuous = true, shortHint = "Закручивает частицы в светящуюся спираль"
        ),

        // Разрушение
        ToolDefinition(
            ToolId.CREATE_CRATERS, "Создание кратеров", ToolCategory.DESTRUCTION, 0xFFA8A29E,
            ToolSoundType.CRACK, ToolEffectMode.SURFACE_BRUSH,
            damageDelta = 0.045f, populationFactor = -0.04f,
            isContinuous = true, shortHint = "Продавливает объёмные кратеры"
        ),
        ToolDefinition(
            ToolId.CREATE_CRACKS, "Создание трещин", ToolCategory.DESTRUCTION, 0xFFF97316,
            ToolSoundType.CRACK, ToolEffectMode.SURFACE_BRUSH,
            damageDelta = 0.055f, tempDelta = 28f, populationFactor = -0.05f,
            isContinuous = true, shortHint = "Раскалывает планету огненными трещинами"
        ),
        ToolDefinition(
            ToolId.ALTER_SURFACE, "Изменение поверхности", ToolCategory.DESTRUCTION, 0xFFD97706,
            ToolSoundType.CRACK, ToolEffectMode.SURFACE_BRUSH,
            damageDelta = 0.038f, tempDelta = 20f, populationFactor = -0.03f,
            isContinuous = true, shortHint = "Деформирует и выжигает ландшафт"
        ),
        ToolDefinition(
            ToolId.SPLIT_FRAGMENTS, "Разделение на фрагменты", ToolCategory.DESTRUCTION, 0xFFF43F5E,
            ToolSoundType.EXPLOSION, ToolEffectMode.SHOCKWAVE,
            damageDelta = 0.22f, tempDelta = 90f, atmosphereDelta = -0.15f, populationFactor = -0.28f,
            isContinuous = false, shortHint = "Выбрасывает крупные куски коры на орбиту"
        ),
        ToolDefinition(
            ToolId.GRADUAL_DESTRUCTION, "Постепенное разрушение", ToolCategory.DESTRUCTION, 0xFFE11D48,
            ToolSoundType.CRACK, ToolEffectMode.CONTINUOUS_BEAM,
            damageDelta = 0.05f, tempDelta = 32f, atmosphereDelta = -0.025f, populationFactor = -0.06f,
            isContinuous = true, shortHint = "Плавно доводит планету до распада"
        ),
        ToolDefinition(
            ToolId.FULL_DESTRUCTION, "Полное разрушение", ToolCategory.DESTRUCTION, 0xFFDC2626,
            ToolSoundType.EXPLOSION, ToolEffectMode.INSTANT_GLOBAL,
            damageDelta = 1.0f, tempDelta = 400f, atmosphereDelta = -1.0f, populationFactor = -1.0f,
            isContinuous = false, shortHint = "Мгновенно взрывает игровую модель"
        ),

        // Восстановление
        ToolDefinition(
            ToolId.RESTORE_SURFACE, "Восстановление поверхности", ToolCategory.RESTORATION, 0xFF10B981,
            ToolSoundType.REPAIR, ToolEffectMode.SURFACE_BRUSH,
            damageDelta = -0.075f, tempDelta = -10f,
            isContinuous = true, shortHint = "Залечивает кратеры и гасит трещины"
        ),
        ToolDefinition(
            ToolId.RESTORE_ATMOSPHERE, "Восстановление атмосферы", ToolCategory.RESTORATION, 0xFF38BDF8,
            ToolSoundType.REPAIR, ToolEffectMode.VORTEX_ORB,
            atmosphereDelta = 0.10f,
            isContinuous = true, shortHint = "Возвращает защитный газовый слой"
        ),
        ToolDefinition(
            ToolId.CREATE_WATER, "Создание воды", ToolCategory.RESTORATION, 0xFF3B82F6,
            ToolSoundType.FREEZE, ToolEffectMode.SURFACE_BRUSH,
            waterDelta = 0.065f, tempDelta = -14f,
            isContinuous = true, shortHint = "Наполняет поверхность океанами"
        ),
        ToolDefinition(
            ToolId.RESTORE_POPULATION, "Восстановление населения", ToolCategory.RESTORATION, 0xFF34D399,
            ToolSoundType.REPAIR, ToolEffectMode.INSTANT_GLOBAL,
            populationFactor = 0.25f,
            isContinuous = false, shortHint = "Заселяет планету и возрождает жизнь"
        ),
        ToolDefinition(
            ToolId.FULL_REPAIR, "Полный ремонт планеты", ToolCategory.RESTORATION, 0xFF22C55E,
            ToolSoundType.REPAIR, ToolEffectMode.INSTANT_GLOBAL,
            damageDelta = -1.0f, atmosphereDelta = 1.0f,
            isContinuous = false, shortHint = "Полностью восстанавливает поверхность и форму"
        ),
        ToolDefinition(
            ToolId.FULL_RESET, "Полный сброс", ToolCategory.RESTORATION, 0xFF06B6D4,
            ToolSoundType.RESET, ToolEffectMode.INSTANT_GLOBAL,
            isContinuous = false, shortHint = "Возвращает планету к начальному состоянию"
        )
    )

    fun toolsInCategory(category: ToolCategory): List<ToolDefinition> =
        allTools.filter { it.category == category }

    fun getById(id: ToolId): ToolDefinition =
        allTools.first { it.id == id }
}
