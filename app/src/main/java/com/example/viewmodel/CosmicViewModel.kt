package com.example.viewmodel

import android.app.Application
import android.content.ContentValues
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.CosmicAudioEngine
import com.example.data.DestructionStage
import com.example.data.GameSettings
import com.example.data.GraphicsQuality
import com.example.data.InteractionMode
import com.example.data.LocalStorage
import com.example.data.PlanetCatalog
import com.example.data.PlanetDefinition
import com.example.data.SandboxPlanetPreset
import com.example.data.SavedSimulation
import com.example.data.ToolCatalog
import com.example.data.ToolCategory
import com.example.data.ToolId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random

enum class AppScreen {
    SPLASH,
    MENU,
    PLANET_SELECT,
    SANDBOX,
    PLAY,
    SETTINGS,
    HELP,
    ABOUT
}

data class SimulationSnapshot(
    val damage: Float,
    val tempC: Float,
    val atmosphere: Float,
    val waterLevel: Float,
    val alivePopulation: Long,
    val deadPopulation: Long,
    val totalPopulation: Long
)

data class CosmicUiState(
    val screen: AppScreen = AppScreen.SPLASH,
    val previousScreen: AppScreen = AppScreen.MENU,
    val builtInPlanets: List<PlanetDefinition> = PlanetCatalog.allPlanets,
    val customPlanets: List<PlanetDefinition> = emptyList(),
    val selectedPlanetIndex: Int = 0,
    val activePlanet: PlanetDefinition = PlanetCatalog.allPlanets.first(),

    // Live simulation parameters
    val damage: Float = 0f,
    val tempC: Float = 15f,
    val atmosphere: Float = 0.85f,
    val waterLevel: Float = 0.71f,
    val alivePopulation: Long = 8_100_000_000L,
    val deadPopulation: Long = 0L,
    val totalPopulation: Long = 8_100_000_000L,
    val isPaused: Boolean = false,
    val timeScale: Float = 1.0f,
    val autoRotate: Boolean = true,

    // Controls & tools
    val interactionMode: InteractionMode = InteractionMode.TOOL,
    val selectedCategory: ToolCategory = ToolCategory.ENERGY,
    val selectedToolId: ToolId = ToolId.COSMIC_LASER,
    val toolPower: Float = 0.65f,
    val toolSize: Float = 0.50f,

    // HUD visibility
    val leftPanelExpanded: Boolean = true,
    val rightPanelExpanded: Boolean = true,
    val hudHidden: Boolean = false,
    val showResetConfirm: Boolean = false,
    val showPopulationDialog: Boolean = false,
    val canUndo: Boolean = false,
    val hasSavedSimulation: Boolean = false,

    // Sandbox editor draft
    val sandboxDraft: PlanetDefinition = PlanetCatalog.allPlanets.first().copy(
        id = "custom_draft",
        name = "Новая планета",
        description = "Мир, созданный в песочнице",
        defaultPopulation = 1_000_000_000L,
        isCustom = true
    ),

    // Settings
    val settings: GameSettings = GameSettings(),

    // Feedback
    val toastMessage: String? = null,
    val toastCounter: Int = 0
) {
    val allSelectablePlanets: List<PlanetDefinition>
        get() = builtInPlanets + customPlanets

    val stage: DestructionStage
        get() = DestructionStage.fromDamage(damage)

    val survivalPercent: Float
        get() = if (totalPopulation <= 0L) 0f else ((alivePopulation.toDouble() / totalPopulation.toDouble()) * 100.0).toFloat().coerceIn(0f, 100f)

    val habitabilityPercent: Int
        get() {
            val tempScore = (1f - (abs(tempC - 16f) / 140f)).coerceIn(0f, 1f)
            val atmoScore = atmosphere.coerceIn(0f, 1f)
            val waterScore = (1f - abs(waterLevel - 0.65f) / 0.85f).coerceIn(0f, 1f)
            val dmgScore = (1f - damage * 1.15f).coerceIn(0f, 1f)
            return ((tempScore * 0.3f + atmoScore * 0.25f + waterScore * 0.2f + dmgScore * 0.25f) * 100f).toInt().coerceIn(0, 100)
        }

    val atmosphereStatusText: String
        get() = when {
            atmosphere >= 0.72f -> "Плотная (${(atmosphere * 100).toInt()}%)"
            atmosphere >= 0.38f -> "Умеренная (${(atmosphere * 100).toInt()}%)"
            atmosphere >= 0.10f -> "Разреженная (${(atmosphere * 100).toInt()}%)"
            else -> "Отсутствует"
        }
}

class CosmicViewModel(application: Application) : AndroidViewModel(application) {

    private val storage = LocalStorage(application.applicationContext)
    val audio = CosmicAudioEngine()

    private val _uiState = MutableStateFlow(CosmicUiState())
    val uiState: StateFlow<CosmicUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<SimulationSnapshot>()
    private var lastUndoPushMs = 0L

    // Hooks set by the hosting Compose/GL layer for direct visual commands
    var onVisualFullDestruction: (() -> Unit)? = null
    var onVisualFullRepair: (() -> Unit)? = null
    var onVisualResetCamera: (() -> Unit)? = null
    var onRequestScreenshot: (() -> Unit)? = null
    var onSetGlPlanet: ((PlanetDefinition, Boolean) -> Unit)? = null

    init {
        val loadedSettings = storage.loadSettings()
        val customs = storage.loadCustomPlanets()
        audio.updateSettings(loadedSettings)
        _uiState.update {
            it.copy(
                settings = loadedSettings,
                customPlanets = customs,
                timeScale = loadedSettings.defaultTimeScale,
                autoRotate = loadedSettings.autoRotate,
                leftPanelExpanded = !loadedSettings.compactPanels,
                rightPanelExpanded = !loadedSettings.compactPanels,
                hudHidden = loadedSettings.hideUi,
                hasSavedSimulation = storage.hasSavedSimulation()
            )
        }
        audio.startMusic()
    }

    fun finishSplash() {
        _uiState.update { it.copy(screen = AppScreen.MENU) }
    }

    fun navigateTo(screen: AppScreen) {
        audio.playUiClick()
        _uiState.update { current ->
            val nextPrev = if (screen == AppScreen.SETTINGS || screen == AppScreen.HELP || screen == AppScreen.ABOUT) {
                current.screen
            } else {
                AppScreen.MENU
            }
            if (screen == AppScreen.PLANET_SELECT) {
                val p = current.allSelectablePlanets.getOrElse(current.selectedPlanetIndex) { current.builtInPlanets.first() }
                onSetGlPlanet?.invoke(p, true)
            } else if (screen == AppScreen.SANDBOX) {
                onSetGlPlanet?.invoke(current.sandboxDraft, true)
            } else if (screen == AppScreen.MENU) {
                onSetGlPlanet?.invoke(current.activePlanet, true)
            }
            current.copy(screen = screen, previousScreen = nextPrev)
        }
    }

    fun navigateBack(): Boolean {
        val current = _uiState.value
        return when (current.screen) {
            AppScreen.SPLASH, AppScreen.MENU -> false
            AppScreen.SETTINGS, AppScreen.HELP, AppScreen.ABOUT -> {
                audio.playUiClick()
                _uiState.update { it.copy(screen = current.previousScreen) }
                true
            }
            AppScreen.PLAY -> {
                audio.playUiClick()
                _uiState.update { it.copy(screen = AppScreen.PLANET_SELECT, hudHidden = false) }
                true
            }
            AppScreen.PLANET_SELECT, AppScreen.SANDBOX -> {
                audio.playUiClick()
                _uiState.update { it.copy(screen = AppScreen.MENU) }
                true
            }
        }
    }

    fun selectPlanetIndex(index: Int) {
        audio.playUiClick()
        val list = _uiState.value.allSelectablePlanets
        if (list.isEmpty()) return
        val wrapped = ((index % list.size) + list.size) % list.size
        val planet = list[wrapped]
        _uiState.update { it.copy(selectedPlanetIndex = wrapped) }
        onSetGlPlanet?.invoke(planet, true)
    }

    fun startSelectedPlanet() {
        val list = _uiState.value.allSelectablePlanets
        val planet = list.getOrElse(_uiState.value.selectedPlanetIndex) { PlanetCatalog.allPlanets.first() }
        launchPlanet(planet)
    }

    fun launchPlanet(planet: PlanetDefinition) {
        audio.playUiClick()
        undoStack.clear()
        _uiState.update {
            it.copy(
                screen = AppScreen.PLAY,
                previousScreen = AppScreen.PLANET_SELECT,
                activePlanet = planet,
                damage = 0f,
                tempC = planet.baseTempC,
                atmosphere = planet.atmosphereDensity,
                waterLevel = planet.waterLevel,
                alivePopulation = planet.defaultPopulation.coerceAtLeast(0L),
                deadPopulation = 0L,
                totalPopulation = planet.defaultPopulation.coerceAtLeast(0L),
                isPaused = false,
                hudHidden = it.settings.hideUi,
                canUndo = false
            )
        }
        onSetGlPlanet?.invoke(planet, true)
        onVisualResetCamera?.invoke()
    }

    fun switchPlanetInGame(delta: Int) {
        val list = _uiState.value.allSelectablePlanets
        if (list.isEmpty()) return
        val nextIdx = ((_uiState.value.selectedPlanetIndex + delta) % list.size + list.size) % list.size
        val nextPlanet = list[nextIdx]
        _uiState.update { it.copy(selectedPlanetIndex = nextIdx) }
        launchPlanet(nextPlanet)
        showToast("Планета: ${nextPlanet.name}")
    }

    fun regenerateRandomInCarousel() {
        audio.playUiClick()
        val fresh = PlanetCatalog.generateRandomPlanet(id = "random_world")
        _uiState.update { state ->
            val updatedBuiltIn = state.builtInPlanets.map { if (it.id == "random_world") fresh else it }
            val idx = updatedBuiltIn.indexOfFirst { it.id == "random_world" }
            state.copy(builtInPlanets = updatedBuiltIn, selectedPlanetIndex = if (idx >= 0) idx else state.selectedPlanetIndex)
        }
        onSetGlPlanet?.invoke(fresh, true)
        showToast("Сгенерирован мир: ${fresh.name}")
    }

    fun setInteractionMode(mode: InteractionMode) {
        audio.playUiClick()
        _uiState.update { it.copy(interactionMode = mode) }
    }

    fun selectCategory(category: ToolCategory) {
        audio.playUiClick()
        val firstTool = ToolCatalog.toolsInCategory(category).firstOrNull()?.id ?: ToolId.COSMIC_LASER
        _uiState.update {
            it.copy(
                selectedCategory = category,
                selectedToolId = firstTool,
                interactionMode = InteractionMode.TOOL
            )
        }
    }

    fun selectTool(toolId: ToolId) {
        audio.playUiClick()
        val tool = ToolCatalog.getById(toolId)
        _uiState.update {
            it.copy(
                selectedToolId = toolId,
                selectedCategory = tool.category,
                interactionMode = InteractionMode.TOOL
            )
        }
        if (toolId == ToolId.FULL_RESET) {
            _uiState.update { it.copy(showResetConfirm = true) }
        }
    }

    fun setToolPower(value: Float) {
        _uiState.update { it.copy(toolPower = value.coerceIn(0.1f, 1.0f)) }
    }

    fun setToolSize(value: Float) {
        _uiState.update { it.copy(toolSize = value.coerceIn(0.1f, 1.0f)) }
    }

    fun togglePause() {
        audio.playUiClick()
        _uiState.update { it.copy(isPaused = !it.isPaused) }
    }

    fun setTimeScale(scale: Float) {
        audio.playUiClick()
        _uiState.update { it.copy(timeScale = scale.coerceIn(0.25f, 10f)) }
    }

    fun toggleAutoRotate() {
        audio.playUiClick()
        _uiState.update { it.copy(autoRotate = !it.autoRotate) }
    }

    fun toggleLeftPanel() {
        audio.playUiClick()
        _uiState.update { it.copy(leftPanelExpanded = !it.leftPanelExpanded) }
    }

    fun toggleRightPanel() {
        audio.playUiClick()
        _uiState.update { it.copy(rightPanelExpanded = !it.rightPanelExpanded) }
    }

    fun toggleHudHidden() {
        audio.playUiClick()
        _uiState.update { it.copy(hudHidden = !it.hudHidden) }
    }

    fun setResetConfirmVisible(visible: Boolean) {
        _uiState.update { it.copy(showResetConfirm = visible) }
    }

    fun setPopulationDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showPopulationDialog = visible) }
    }

    fun addCustomPopulation(amount: Long) {
        audio.playUiClick()
        val add = amount.coerceAtLeast(0L)
        if (add == 0L) return
        pushUndoSnapshot(force = true)
        _uiState.update {
            val newAlive = (it.alivePopulation + add).coerceAtLeast(0L)
            it.copy(
                alivePopulation = newAlive,
                totalPopulation = (newAlive + it.deadPopulation).coerceAtLeast(0L),
                showPopulationDialog = false
            )
        }
        showToast("Добавлено население")
    }

    fun applyToolImpact(toolId: ToolId, power: Float, size: Float) {
        val tool = ToolCatalog.getById(toolId)
        audio.playToolSfx(tool.soundType)

        if (toolId == ToolId.FULL_RESET) {
            _uiState.update { it.copy(showResetConfirm = true) }
            return
        }

        pushUndoSnapshot(force = !tool.isContinuous)

        _uiState.update { s ->
            val p = s.activePlanet
            val mult = (0.45f + power * 0.9f) * (0.65f + size * 0.7f)
            val resist = p.durability.coerceAtLeast(0.4f)

            var dmg = s.damage
            var temp = s.tempC
            var atmo = s.atmosphere
            var water = s.waterLevel
            var alive = s.alivePopulation
            var dead = s.deadPopulation
            var total = s.totalPopulation

            when (toolId) {
                ToolId.FULL_DESTRUCTION -> {
                    dmg = 1f
                    temp = temp + 420f
                    atmo = 0f
                    water = 0f
                    dead = total
                    alive = 0L
                }
                ToolId.FULL_REPAIR -> {
                    dmg = 0f
                    temp = p.baseTempC
                    atmo = p.atmosphereDensity
                    water = p.waterLevel
                    alive = max(total, p.defaultPopulation)
                    dead = 0L
                    total = alive
                }
                ToolId.RESTORE_POPULATION -> {
                    val baseTarget = max(total, if (p.defaultPopulation > 0L) p.defaultPopulation else 1_000_000_000L)
                    val restored = ((baseTarget - alive) * 0.45f + 50_000_000L).toLong().coerceAtLeast(0L)
                    alive = (alive + restored).coerceAtLeast(0L)
                    dead = (dead - restored).coerceAtLeast(0L)
                    total = alive + dead
                }
                else -> {
                    if (s.settings.destructionSimEnabled && tool.damageDelta != 0f) {
                        val delta = if (tool.damageDelta > 0f) tool.damageDelta * mult / resist else tool.damageDelta * mult
                        dmg = (dmg + delta).coerceIn(0f, 1f)
                    }
                    if (s.settings.temperatureSimEnabled && tool.tempDelta != 0f) {
                        temp = (temp + tool.tempDelta * mult).coerceIn(-273f, 6500f)
                    }
                    if (s.settings.atmosphereSimEnabled && tool.atmosphereDelta != 0f) {
                        atmo = (atmo + tool.atmosphereDelta * mult).coerceIn(0f, 1f)
                    }
                    if (tool.waterDelta != 0f) {
                        water = (water + tool.waterDelta * mult).coerceIn(0f, 1f)
                    }
                    if (s.settings.populationSimEnabled && tool.populationFactor < 0f && alive > 0L) {
                        val lossFraction = (-tool.populationFactor * mult).coerceIn(0f, 1f)
                        val lost = (alive * lossFraction).toLong().coerceAtLeast(if (dmg > 0.05f) 1L else 0L)
                        val actualLoss = lost.coerceAtMost(alive)
                        alive -= actualLoss
                        dead += actualLoss
                        total = alive + dead
                    }
                    if (dmg >= 0.97f && alive > 0L) {
                        dead += alive
                        alive = 0L
                        total = dead
                        onVisualFullDestruction?.invoke()
                    }
                }
            }

            s.copy(
                damage = dmg,
                tempC = temp,
                atmosphere = atmo,
                waterLevel = water,
                alivePopulation = alive.coerceAtLeast(0L),
                deadPopulation = dead.coerceAtLeast(0L),
                totalPopulation = (alive + dead).coerceAtLeast(0L),
                canUndo = undoStack.isNotEmpty()
            )
        }
    }

    fun repairPlanet() {
        audio.playToolSfx(ToolCatalog.getById(ToolId.FULL_REPAIR).soundType)
        pushUndoSnapshot(force = true)
        onVisualFullRepair?.invoke()
        _uiState.update { s ->
            val p = s.activePlanet
            val targetPop = max(s.totalPopulation, p.defaultPopulation)
            s.copy(
                damage = 0f,
                tempC = p.baseTempC,
                atmosphere = p.atmosphereDensity,
                waterLevel = p.waterLevel,
                alivePopulation = targetPop,
                deadPopulation = 0L,
                totalPopulation = targetPop,
                canUndo = undoStack.isNotEmpty()
            )
        }
        showToast("Планета полностью восстановлена")
    }

    fun resetDamageOnly() {
        audio.playUiClick()
        pushUndoSnapshot(force = true)
        onVisualFullRepair?.invoke()
        _uiState.update { it.copy(damage = 0f, tempC = it.activePlanet.baseTempC, atmosphere = it.activePlanet.atmosphereDensity) }
        showToast("Повреждения сброшены")
    }

    fun resetPopulationOnly() {
        audio.playUiClick()
        pushUndoSnapshot(force = true)
        _uiState.update {
            val base = it.activePlanet.defaultPopulation.coerceAtLeast(0L)
            it.copy(alivePopulation = base, deadPopulation = 0L, totalPopulation = base)
        }
        showToast("Население сброшено")
    }

    fun confirmFullReset() {
        audio.playToolSfx(ToolCatalog.getById(ToolId.FULL_RESET).soundType)
        undoStack.clear()
        onVisualFullRepair?.invoke()
        onVisualResetCamera?.invoke()
        _uiState.update { s ->
            val p = s.activePlanet
            s.copy(
                damage = 0f,
                tempC = p.baseTempC,
                atmosphere = p.atmosphereDensity,
                waterLevel = p.waterLevel,
                alivePopulation = p.defaultPopulation.coerceAtLeast(0L),
                deadPopulation = 0L,
                totalPopulation = p.defaultPopulation.coerceAtLeast(0L),
                isPaused = false,
                timeScale = 1f,
                showResetConfirm = false,
                canUndo = false
            )
        }
        showToast("Полный сброс выполнен")
    }

    fun undoLastAction() {
        audio.playUiClick()
        val snap = undoStack.removeLastOrNull() ?: return
        _uiState.update {
            it.copy(
                damage = snap.damage,
                tempC = snap.tempC,
                atmosphere = snap.atmosphere,
                waterLevel = snap.waterLevel,
                alivePopulation = snap.alivePopulation,
                deadPopulation = snap.deadPopulation,
                totalPopulation = snap.totalPopulation,
                canUndo = undoStack.isNotEmpty()
            )
        }
        if (snap.damage < 0.05f) {
            onVisualFullRepair?.invoke()
        }
        showToast("Действие отменено")
    }

    private fun pushUndoSnapshot(force: Boolean) {
        val now = System.currentTimeMillis()
        if (!force && now - lastUndoPushMs < 1100L) return
        lastUndoPushMs = now
        val s = _uiState.value
        if (undoStack.size >= 10) undoStack.removeFirst()
        undoStack.addLast(
            SimulationSnapshot(
                damage = s.damage,
                tempC = s.tempC,
                atmosphere = s.atmosphere,
                waterLevel = s.waterLevel,
                alivePopulation = s.alivePopulation,
                deadPopulation = s.deadPopulation,
                totalPopulation = s.totalPopulation
            )
        )
    }

    fun saveCurrentSimulation() {
        audio.playUiClick()
        val s = _uiState.value
        storage.saveSimulation(
            SavedSimulation(
                id = "slot_1",
                planet = s.activePlanet,
                damage = s.damage,
                tempC = s.tempC,
                atmosphere = s.atmosphere,
                waterLevel = s.waterLevel,
                alivePopulation = s.alivePopulation,
                deadPopulation = s.deadPopulation,
                totalPopulation = s.totalPopulation,
                savedAtMillis = System.currentTimeMillis()
            )
        )
        _uiState.update { it.copy(hasSavedSimulation = true) }
        showToast("Симуляция сохранена")
    }

    fun loadSavedSimulation() {
        audio.playUiClick()
        val sim = storage.loadSimulation()
        if (sim == null) {
            showToast("Нет сохранённой симуляции")
            return
        }
        _uiState.update {
            it.copy(
                screen = AppScreen.PLAY,
                activePlanet = sim.planet,
                damage = sim.damage,
                tempC = sim.tempC,
                atmosphere = sim.atmosphere,
                waterLevel = sim.waterLevel,
                alivePopulation = sim.alivePopulation.coerceAtLeast(0L),
                deadPopulation = sim.deadPopulation.coerceAtLeast(0L),
                totalPopulation = (sim.alivePopulation + sim.deadPopulation).coerceAtLeast(0L)
            )
        }
        onSetGlPlanet?.invoke(sim.planet, sim.damage < 0.05f)
        showToast("Загружена: ${sim.planet.name}")
    }

    // --- Sandbox planet creator ---

    fun updateSandboxDraft(transform: (PlanetDefinition) -> PlanetDefinition) {
        _uiState.update {
            val next = transform(it.sandboxDraft)
            onSetGlPlanet?.invoke(next, true)
            it.copy(sandboxDraft = next)
        }
    }

    fun applySandboxPreset(preset: SandboxPlanetPreset) {
        audio.playUiClick()
        if (preset == SandboxPlanetPreset.RANDOM) {
            val rnd = PlanetCatalog.generateRandomPlanet(id = "custom_${System.currentTimeMillis()}")
            _uiState.update { it.copy(sandboxDraft = rnd.copy(isCustom = true)) }
            onSetGlPlanet?.invoke(rnd, true)
            return
        }
        updateSandboxDraft { d ->
            d.copy(
                archetype = preset.archetype,
                typeLabel = preset.displayName,
                baseColorArgb = preset.baseColor,
                secondaryColorArgb = preset.secondaryColor,
                atmosphereColorArgb = preset.atmosphereColor,
                baseTempC = preset.tempC,
                waterLevel = preset.waterLevel,
                atmosphereDensity = preset.atmosphere,
                cloudDensity = preset.clouds,
                hasRings = preset.hasRings,
                ringColorArgb = preset.ringColor,
                gravityG = preset.gravity,
                durability = preset.durability
            )
        }
    }

    fun saveSandboxPlanet() {
        audio.playUiClick()
        val draft = _uiState.value.sandboxDraft.copy(
            id = "custom_${System.currentTimeMillis()}",
            name = _uiState.value.sandboxDraft.name.trim().ifEmpty { "Своя планета" },
            isCustom = true
        )
        storage.saveCustomPlanet(draft)
        val updated = storage.loadCustomPlanets()
        _uiState.update { it.copy(customPlanets = updated, sandboxDraft = draft) }
        showToast("Планета «${draft.name}» сохранена")
    }

    fun loadCustomPlanetIntoSandbox(planet: PlanetDefinition) {
        audio.playUiClick()
        _uiState.update { it.copy(sandboxDraft = planet) }
        onSetGlPlanet?.invoke(planet, true)
        showToast("Загружена «${planet.name}»")
    }

    fun deleteCustomPlanet(id: String) {
        audio.playUiClick()
        storage.deleteCustomPlanet(id)
        _uiState.update { it.copy(customPlanets = storage.loadCustomPlanets()) }
        showToast("Планета удалена")
    }

    fun playSandboxPlanet() {
        val draft = _uiState.value.sandboxDraft.copy(
            name = _uiState.value.sandboxDraft.name.trim().ifEmpty { "Своя планета" },
            isCustom = true
        )
        launchPlanet(draft)
    }

    // --- Settings ---

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        _uiState.update { s ->
            val updated = transform(s.settings)
            storage.saveSettings(updated)
            audio.updateSettings(updated)
            s.copy(
                settings = updated,
                autoRotate = updated.autoRotate,
                hudHidden = updated.hideUi
            )
        }
    }

    fun resetSettings() {
        audio.playUiClick()
        val defaults = GameSettings()
        storage.saveSettings(defaults)
        audio.updateSettings(defaults)
        _uiState.update { it.copy(settings = defaults, autoRotate = defaults.autoRotate, hudHidden = false) }
        showToast("Настройки сброшены")
    }

    fun onAutoQualityDowngrade() {
        val current = _uiState.value.settings
        val next = when (current.quality) {
            GraphicsQuality.ULTRA -> GraphicsQuality.HIGH
            GraphicsQuality.HIGH -> GraphicsQuality.MEDIUM
            GraphicsQuality.MEDIUM -> GraphicsQuality.LOW
            GraphicsQuality.LOW -> return
        }
        updateSettings { it.copy(quality = next) }
        showToast("Авто-оптимизация: ${next.title}")
    }

    // --- Screenshots ---

    fun requestScreenshot() {
        audio.playUiClick()
        onRequestScreenshot?.invoke()
    }

    fun saveScreenshotBitmap(bitmap: Bitmap?) {
        if (bitmap == null) {
            showToast("Не удалось сделать снимок")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val saved = runCatching {
                val fileName = "CosmicSandbox_${System.currentTimeMillis()}.png"
                val ctx = getApplication<Application>().applicationContext
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/CosmicSandbox")
                    }
                    val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    if (uri != null) {
                        ctx.contentResolver.openOutputStream(uri)?.use { out ->
                            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                        }
                        true
                    } else false
                } else {
                    val dir = File(ctx.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "CosmicSandbox")
                    dir.mkdirs()
                    FileOutputStream(File(dir, fileName)).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                    }
                    true
                }
            }.getOrDefault(false)
            bitmap.recycle()
            showToast(if (saved) "Скриншот сохранён в Галерею" else "Ошибка сохранения скриншота")
        }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message, toastCounter = it.toastCounter + 1) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    override fun onCleared() {
        audio.release()
        super.onCleared()
    }
}
