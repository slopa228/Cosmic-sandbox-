package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class SavedSimulation(
    val id: String,
    val planet: PlanetDefinition,
    val damage: Float,
    val tempC: Float,
    val atmosphere: Float,
    val waterLevel: Float,
    val alivePopulation: Long,
    val deadPopulation: Long,
    val totalPopulation: Long,
    val savedAtMillis: Long
)

class LocalStorage(context: Context) {

    private val prefs = context.getSharedPreferences("cosmic_sandbox_prefs", Context.MODE_PRIVATE)
    private val customPlanetsFile = File(context.filesDir, "custom_planets.json")
    private val simulationSaveFile = File(context.filesDir, "saved_simulation.json")

    fun saveSettings(s: GameSettings) {
        val json = JSONObject().apply {
            put("quality", s.quality.name)
            put("autoQuality", s.autoQuality)
            put("textureQuality", s.textureQuality.toDouble())
            put("particleDensity", s.particleDensity.toDouble())
            put("shadowQuality", s.shadowQuality.toDouble())
            put("atmosphereQuality", s.atmosphereQuality.toDouble())
            put("antiAliasing", s.antiAliasing)
            put("renderScale", s.renderScale.toDouble())
            put("bloomGlow", s.bloomGlow)
            put("showClouds", s.showClouds)
            put("showFragments", s.showFragments)
            put("showStars", s.showStars)
            put("fpsLimit", s.fpsLimit)

            put("masterVolume", s.masterVolume.toDouble())
            put("musicVolume", s.musicVolume.toDouble())
            put("toolVolume", s.toolVolume.toDouble())
            put("uiVolume", s.uiVolume.toDouble())
            put("musicMuted", s.musicMuted)
            put("allSoundMuted", s.allSoundMuted)

            put("cameraSensitivity", s.cameraSensitivity.toDouble())
            put("rotationSpeed", s.rotationSpeed.toDouble())
            put("zoomSpeed", s.zoomSpeed.toDouble())
            put("invertControls", s.invertControls)
            put("holdToolEnabled", s.holdToolEnabled)
            put("autoRotate", s.autoRotate)
            put("cameraSmoothing", s.cameraSmoothing.toDouble())

            put("defaultTimeScale", s.defaultTimeScale.toDouble())
            put("planetSpinEnabled", s.planetSpinEnabled)
            put("gravityEffectsEnabled", s.gravityEffectsEnabled)
            put("temperatureSimEnabled", s.temperatureSimEnabled)
            put("populationSimEnabled", s.populationSimEnabled)
            put("atmosphereSimEnabled", s.atmosphereSimEnabled)
            put("destructionSimEnabled", s.destructionSimEnabled)
            put("fragmentCountFactor", s.fragmentCountFactor.toDouble())
            put("autoRemoveParticles", s.autoRemoveParticles)

            put("textScale", s.textScale.toDouble())
            put("panelOpacity", s.panelOpacity.toDouble())
            put("buttonSizeScale", s.buttonSizeScale.toDouble())
            put("showStatsPanel", s.showStatsPanel)
            put("showToolNames", s.showToolNames)
            put("compactPanels", s.compactPanels)
            put("simplifiedUi", s.simplifiedUi)
            put("hideUi", s.hideUi)
        }
        prefs.edit().putString("settings_json", json.toString()).apply()
    }

    fun loadSettings(): GameSettings {
        val raw = prefs.getString("settings_json", null) ?: return GameSettings()
        return try {
            val j = JSONObject(raw)
            GameSettings(
                quality = runCatching { GraphicsQuality.valueOf(j.optString("quality", "MEDIUM")) }
                    .getOrDefault(GraphicsQuality.MEDIUM),
                autoQuality = j.optBoolean("autoQuality", true),
                textureQuality = j.optDouble("textureQuality", 0.7).toFloat(),
                particleDensity = j.optDouble("particleDensity", 0.8).toFloat(),
                shadowQuality = j.optDouble("shadowQuality", 0.75).toFloat(),
                atmosphereQuality = j.optDouble("atmosphereQuality", 0.85).toFloat(),
                antiAliasing = j.optBoolean("antiAliasing", true),
                renderScale = j.optDouble("renderScale", 1.0).toFloat(),
                bloomGlow = j.optBoolean("bloomGlow", true),
                showClouds = j.optBoolean("showClouds", true),
                showFragments = j.optBoolean("showFragments", true),
                showStars = j.optBoolean("showStars", true),
                fpsLimit = j.optInt("fpsLimit", 60),

                masterVolume = j.optDouble("masterVolume", 0.8).toFloat(),
                musicVolume = j.optDouble("musicVolume", 0.45).toFloat(),
                toolVolume = j.optDouble("toolVolume", 0.8).toFloat(),
                uiVolume = j.optDouble("uiVolume", 0.65).toFloat(),
                musicMuted = j.optBoolean("musicMuted", false),
                allSoundMuted = j.optBoolean("allSoundMuted", false),

                cameraSensitivity = j.optDouble("cameraSensitivity", 1.0).toFloat(),
                rotationSpeed = j.optDouble("rotationSpeed", 1.0).toFloat(),
                zoomSpeed = j.optDouble("zoomSpeed", 1.0).toFloat(),
                invertControls = j.optBoolean("invertControls", false),
                holdToolEnabled = j.optBoolean("holdToolEnabled", true),
                autoRotate = j.optBoolean("autoRotate", true),
                cameraSmoothing = j.optDouble("cameraSmoothing", 0.85).toFloat(),

                defaultTimeScale = j.optDouble("defaultTimeScale", 1.0).toFloat(),
                planetSpinEnabled = j.optBoolean("planetSpinEnabled", true),
                gravityEffectsEnabled = j.optBoolean("gravityEffectsEnabled", true),
                temperatureSimEnabled = j.optBoolean("temperatureSimEnabled", true),
                populationSimEnabled = j.optBoolean("populationSimEnabled", true),
                atmosphereSimEnabled = j.optBoolean("atmosphereSimEnabled", true),
                destructionSimEnabled = j.optBoolean("destructionSimEnabled", true),
                fragmentCountFactor = j.optDouble("fragmentCountFactor", 0.8).toFloat(),
                autoRemoveParticles = j.optBoolean("autoRemoveParticles", true),

                textScale = j.optDouble("textScale", 1.0).toFloat(),
                panelOpacity = j.optDouble("panelOpacity", 0.82).toFloat(),
                buttonSizeScale = j.optDouble("buttonSizeScale", 1.0).toFloat(),
                showStatsPanel = j.optBoolean("showStatsPanel", true),
                showToolNames = j.optBoolean("showToolNames", true),
                compactPanels = j.optBoolean("compactPanels", false),
                simplifiedUi = j.optBoolean("simplifiedUi", false),
                hideUi = j.optBoolean("hideUi", false)
            )
        } catch (_: Exception) {
            GameSettings()
        }
    }

    fun saveCustomPlanet(planet: PlanetDefinition) {
        val current = loadCustomPlanets().filterNot { it.id == planet.id }.toMutableList()
        current.add(0, planet.copy(isCustom = true))
        val arr = JSONArray()
        current.take(20).forEach { arr.put(planetToJson(it)) }
        runCatching { customPlanetsFile.writeText(arr.toString()) }
    }

    fun deleteCustomPlanet(id: String) {
        val filtered = loadCustomPlanets().filterNot { it.id == id }
        val arr = JSONArray()
        filtered.forEach { arr.put(planetToJson(it)) }
        runCatching { customPlanetsFile.writeText(arr.toString()) }
    }

    fun loadCustomPlanets(): List<PlanetDefinition> {
        if (!customPlanetsFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(customPlanetsFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    add(jsonToPlanet(arr.getJSONObject(i)))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveSimulation(sim: SavedSimulation) {
        val j = JSONObject().apply {
            put("id", sim.id)
            put("planet", planetToJson(sim.planet))
            put("damage", sim.damage.toDouble())
            put("tempC", sim.tempC.toDouble())
            put("atmosphere", sim.atmosphere.toDouble())
            put("waterLevel", sim.waterLevel.toDouble())
            put("alivePopulation", sim.alivePopulation)
            put("deadPopulation", sim.deadPopulation)
            put("totalPopulation", sim.totalPopulation)
            put("savedAtMillis", sim.savedAtMillis)
        }
        runCatching { simulationSaveFile.writeText(j.toString()) }
    }

    fun loadSimulation(): SavedSimulation? {
        if (!simulationSaveFile.exists()) return null
        return runCatching {
            val j = JSONObject(simulationSaveFile.readText())
            SavedSimulation(
                id = j.optString("id", "save_1"),
                planet = jsonToPlanet(j.getJSONObject("planet")),
                damage = j.optDouble("damage", 0.0).toFloat(),
                tempC = j.optDouble("tempC", 15.0).toFloat(),
                atmosphere = j.optDouble("atmosphere", 0.8).toFloat(),
                waterLevel = j.optDouble("waterLevel", 0.5).toFloat(),
                alivePopulation = j.optLong("alivePopulation", 0L),
                deadPopulation = j.optLong("deadPopulation", 0L),
                totalPopulation = j.optLong("totalPopulation", 0L),
                savedAtMillis = j.optLong("savedAtMillis", 0L)
            )
        }.getOrNull()
    }

    fun hasSavedSimulation(): Boolean = simulationSaveFile.exists()

    private fun planetToJson(p: PlanetDefinition): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("name", p.name)
        put("typeLabel", p.typeLabel)
        put("archetype", p.archetype.name)
        put("diameterKm", p.diameterKm)
        put("baseTempC", p.baseTempC.toDouble())
        put("massLabel", p.massLabel)
        put("atmosphereLabel", p.atmosphereLabel)
        put("atmosphereDensity", p.atmosphereDensity.toDouble())
        put("waterLevel", p.waterLevel.toDouble())
        put("cloudDensity", p.cloudDensity.toDouble())
        put("hasRings", p.hasRings)
        put("ringColorArgb", p.ringColorArgb)
        put("baseColorArgb", p.baseColorArgb)
        put("secondaryColorArgb", p.secondaryColorArgb)
        put("atmosphereColorArgb", p.atmosphereColorArgb)
        put("radiusScale", p.radiusScale.toDouble())
        put("rotationSpeed", p.rotationSpeed.toDouble())
        put("axialTiltDeg", p.axialTiltDeg.toDouble())
        put("gravityG", p.gravityG.toDouble())
        put("durability", p.durability.toDouble())
        put("defaultPopulation", p.defaultPopulation)
        put("description", p.description)
        put("seed", p.seed)
        put("isCustom", p.isCustom)
    }

    private fun jsonToPlanet(j: JSONObject): PlanetDefinition = PlanetDefinition(
        id = j.optString("id", "custom_1"),
        name = j.optString("name", "Своя планета"),
        typeLabel = j.optString("typeLabel", "Пользовательская"),
        archetype = runCatching { PlanetArchetype.valueOf(j.optString("archetype", "FANTASY")) }
            .getOrDefault(PlanetArchetype.FANTASY),
        diameterKm = j.optInt("diameterKm", 12000),
        baseTempC = j.optDouble("baseTempC", 15.0).toFloat(),
        massLabel = j.optString("massLabel", "5.5 × 10²⁴ кг"),
        atmosphereLabel = j.optString("atmosphereLabel", "Смешанная"),
        atmosphereDensity = j.optDouble("atmosphereDensity", 0.7).toFloat(),
        waterLevel = j.optDouble("waterLevel", 0.5).toFloat(),
        cloudDensity = j.optDouble("cloudDensity", 0.4).toFloat(),
        hasRings = j.optBoolean("hasRings", false),
        ringColorArgb = j.optLong("ringColorArgb", 0xFFE879F9L),
        baseColorArgb = j.optLong("baseColorArgb", 0xFF22D3EEL),
        secondaryColorArgb = j.optLong("secondaryColorArgb", 0xFFA855F7L),
        atmosphereColorArgb = j.optLong("atmosphereColorArgb", 0xFF38BDF8L),
        radiusScale = j.optDouble("radiusScale", 1.0).toFloat(),
        rotationSpeed = j.optDouble("rotationSpeed", 7.0).toFloat(),
        axialTiltDeg = j.optDouble("axialTiltDeg", 15.0).toFloat(),
        gravityG = j.optDouble("gravityG", 1.0).toFloat(),
        durability = j.optDouble("durability", 1.0).toFloat(),
        defaultPopulation = j.optLong("defaultPopulation", 0L),
        description = j.optString("description", "Создано в свободной песочнице."),
        seed = j.optInt("seed", 42),
        isCustom = j.optBoolean("isCustom", true)
    )
}
