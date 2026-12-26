package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.CosmicGLSurfaceView
import com.example.engine.CosmicRenderer
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.GameplayHud
import com.example.ui.screens.HelpScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.PlanetSelectScreen
import com.example.ui.screens.SandboxCreatorScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.CosmicSandboxTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.CosmicViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val viewModel: CosmicViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBars()

        setContent {
            CosmicSandboxTheme {
                CosmicSandboxApp(viewModel = viewModel)
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}

@Composable
private fun CosmicSandboxApp(viewModel: CosmicViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val glView = remember {
        lateinit var rendererRef: CosmicRenderer
        rendererRef = CosmicRenderer(
            onToolImpact = { toolId, power, size ->
                viewModel.applyToolImpact(toolId, power, size)
            },
            onAutoQualityDowngrade = {
                viewModel.onAutoQualityDowngrade()
            },
            onScreenshotReady = { bmp ->
                viewModel.saveScreenshotBitmap(bmp)
            }
        )
        CosmicGLSurfaceView(context, rendererRef)
    }

    // Connect ViewModel actions to GL renderer
    DisposableEffect(glView) {
        viewModel.onVisualFullDestruction = { glView.renderer.triggerFullDestructionVisual() }
        viewModel.onVisualFullRepair = { glView.renderer.triggerRepairVisual() }
        viewModel.onVisualResetCamera = { glView.renderer.resetCamera() }
        viewModel.onRequestScreenshot = { glView.renderer.requestScreenshot() }
        viewModel.onSetGlPlanet = { p, clear -> glView.renderer.setPlanet(p, clear) }
        onDispose {
            viewModel.onVisualFullDestruction = null
            viewModel.onVisualFullRepair = null
            viewModel.onVisualResetCamera = null
            viewModel.onRequestScreenshot = null
            viewModel.onSetGlPlanet = null
        }
    }

    // Lifecycle pause/resume for OpenGL surface
    DisposableEffect(lifecycleOwner, glView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView.onResume()
                Lifecycle.Event.ON_PAUSE -> glView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Sync state into real-time GL renderer & touch controller
    LaunchedEffect(
        state.settings,
        state.damage,
        state.atmosphere,
        state.isPaused,
        state.timeScale,
        state.autoRotate,
        state.interactionMode,
        state.selectedToolId,
        state.toolPower,
        state.toolSize,
        state.screen
    ) {
        val r = glView.renderer
        r.settings = state.settings
        r.globalDamage = state.damage
        r.atmosphereLevel = state.atmosphere
        r.isPaused = state.isPaused && state.screen == AppScreen.PLAY
        r.timeScale = state.timeScale
        r.autoRotateOverride = if (state.screen == AppScreen.PLAY) state.autoRotate else true
        // Frame planet slightly off-center when menus/panels occupy one side
        r.viewOffsetX = when (state.screen) {
            AppScreen.MENU -> -0.82f
            AppScreen.PLANET_SELECT -> 0.58f
            AppScreen.SANDBOX -> 0.72f
            else -> 0f
        }

        glView.allowToolInteraction = (state.screen == AppScreen.PLAY)
        glView.interactionMode = state.interactionMode
        glView.selectedToolId = state.selectedToolId
        glView.toolPower = state.toolPower
        glView.toolSize = state.toolSize
        glView.holdEnabled = state.settings.holdToolEnabled
    }

    // Auto-dismiss transient toast message
    LaunchedEffect(state.toastCounter) {
        if (state.toastMessage != null) {
            delay(2200L)
            viewModel.clearToast()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Always-live 3D Cosmic background canvas
        AndroidView(
            factory = { glView },
            modifier = Modifier.fillMaxSize()
        )

        when (state.screen) {
            AppScreen.SPLASH -> SplashScreen(onFinished = { viewModel.finishSplash() })

            AppScreen.MENU -> MainMenuScreen(
                hasSavedSimulation = state.hasSavedSimulation,
                onPlayClick = { viewModel.navigateTo(AppScreen.PLANET_SELECT) },
                onSandboxClick = { viewModel.navigateTo(AppScreen.SANDBOX) },
                onLoadClick = { viewModel.loadSavedSimulation() },
                onSettingsClick = { viewModel.navigateTo(AppScreen.SETTINGS) },
                onHelpClick = { viewModel.navigateTo(AppScreen.HELP) },
                onAboutClick = { viewModel.navigateTo(AppScreen.ABOUT) }
            )

            AppScreen.PLANET_SELECT -> PlanetSelectScreen(
                planets = state.allSelectablePlanets,
                selectedIndex = state.selectedPlanetIndex,
                onSelectIndex = { viewModel.selectPlanetIndex(it) },
                onRandomize = { viewModel.regenerateRandomInCarousel() },
                onStart = { viewModel.startSelectedPlanet() },
                onBack = { viewModel.navigateBack() }
            )

            AppScreen.SANDBOX -> SandboxCreatorScreen(
                draft = state.sandboxDraft,
                customPlanets = state.customPlanets,
                onUpdateDraft = { viewModel.updateSandboxDraft(it) },
                onApplyPreset = { viewModel.applySandboxPreset(it) },
                onSave = { viewModel.saveSandboxPlanet() },
                onLoadCustom = { viewModel.loadCustomPlanetIntoSandbox(it) },
                onDeleteCustom = { viewModel.deleteCustomPlanet(it) },
                onPlay = { viewModel.playSandboxPlanet() },
                onBack = { viewModel.navigateBack() }
            )

            AppScreen.PLAY -> GameplayHud(
                state = state,
                onSelectCategory = { viewModel.selectCategory(it) },
                onSelectTool = { viewModel.selectTool(it) },
                onSetMode = { viewModel.setInteractionMode(it) },
                onSetPower = { viewModel.setToolPower(it) },
                onSetSize = { viewModel.setToolSize(it) },
                onTogglePause = { viewModel.togglePause() },
                onSetTimeScale = { viewModel.setTimeScale(it) },
                onToggleAutoRotate = { viewModel.toggleAutoRotate() },
                onResetCamera = { glView.renderer.resetCamera() },
                onSwitchPlanet = { viewModel.switchPlanetInGame(it) },
                onUndo = { viewModel.undoLastAction() },
                onRepair = { viewModel.repairPlanet() },
                onResetDamage = { viewModel.resetDamageOnly() },
                onResetPopulation = { viewModel.resetPopulationOnly() },
                onOpenResetConfirm = { viewModel.setResetConfirmVisible(true) },
                onDismissResetConfirm = { viewModel.setResetConfirmVisible(false) },
                onConfirmFullReset = { viewModel.confirmFullReset() },
                onOpenPopulationDialog = { viewModel.setPopulationDialogVisible(true) },
                onDismissPopulationDialog = { viewModel.setPopulationDialogVisible(false) },
                onAddPopulation = { viewModel.addCustomPopulation(it) },
                onSaveSimulation = { viewModel.saveCurrentSimulation() },
                onScreenshot = { viewModel.requestScreenshot() },
                onToggleLeftPanel = { viewModel.toggleLeftPanel() },
                onToggleRightPanel = { viewModel.toggleRightPanel() },
                onToggleHudHidden = { viewModel.toggleHudHidden() },
                onOpenSettings = { viewModel.navigateTo(AppScreen.SETTINGS) },
                onExitToMenu = { viewModel.navigateTo(AppScreen.MENU) },
                onBack = { viewModel.navigateBack() }
            )

            AppScreen.SETTINGS -> SettingsScreen(
                settings = state.settings,
                onUpdateSettings = { viewModel.updateSettings(it) },
                onResetSettings = { viewModel.resetSettings() },
                onBack = { viewModel.navigateBack() }
            )

            AppScreen.HELP -> HelpScreen(onBack = { viewModel.navigateBack() })

            AppScreen.ABOUT -> AboutScreen(onBack = { viewModel.navigateBack() })
        }
    }
}
