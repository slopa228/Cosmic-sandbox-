package com.example.engine

import android.graphics.Bitmap
import android.graphics.Color
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import com.example.data.GameSettings
import com.example.data.PlanetArchetype
import com.example.data.PlanetCatalog
import com.example.data.PlanetDefinition
import com.example.data.ToolCatalog
import com.example.data.ToolEffectMode
import com.example.data.ToolId
import java.nio.FloatBuffer
import java.nio.IntBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class CosmicRenderer(
    private val onToolImpact: (ToolId, Float, Float) -> Unit,
    private val onAutoQualityDowngrade: () -> Unit,
    private val onScreenshotReady: (Bitmap?) -> Unit
) : GLSurfaceView.Renderer {

    // Current planet & state
    @Volatile var planet: PlanetDefinition = PlanetCatalog.allPlanets.first()
        private set
    @Volatile var settings: GameSettings = GameSettings()
    @Volatile var globalDamage: Float = 0f
    @Volatile var atmosphereLevel: Float = 0.85f
    @Volatile var isPaused: Boolean = false
    @Volatile var timeScale: Float = 1.0f
    @Volatile var autoRotateOverride: Boolean? = null
    @Volatile var viewOffsetX: Float = 0f

    // Camera spherical coordinates with smooth inertia
    @Volatile var camYaw: Float = 22f
    @Volatile var camPitch: Float = 12f
    @Volatile var camDistance: Float = 3.9f
    private var targetYaw: Float = 22f
    private var targetPitch: Float = 12f
    private var targetDistance: Float = 3.9f
    private var velYaw: Float = 0f
    private var velPitch: Float = 0f
    private var planetSpinDeg: Float = 0f
    private var cloudSpinDeg: Float = 0f
    private var shakeIntensity: Float = 0f

    // Matrices (pre-allocated)
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val invModelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val tmpMatrix = FloatArray(16)
    private val cameraPos = FloatArray(3)
    private val lightDir = floatArrayOf(0.75f, 0.42f, 0.52f)

    // Viewport
    private var screenW = 1
    private var screenH = 1

    // Shader programs
    private var planetProg = 0
    private var coreProg = 0
    private var beamProg = 0
    private var cloudProg = 0
    private var atmoProg = 0
    private var solidProg = 0
    private var particleProg = 0
    private var lineProg = 0

    // Meshes
    private var sphereMesh: MeshBuffer? = null
    private var coreMesh: MeshBuffer? = null
    private var ringMesh: MeshBuffer? = null
    private var shardMesh: MeshBuffer? = null
    private var currentSegments = 0

    // Textures
    private var planetTexId = 0
    private var cloudTexId = 0
    private var ringTexId = 0
    private var damageTexId = 0

    private val dmgW = 256
    private val dmgH = 128
    private val damagePixels = IntArray(dmgW * dmgH)
    private val damageBitmap = Bitmap.createBitmap(dmgW, dmgH, Bitmap.Config.ARGB_8888)
    @Volatile private var damageDirty = true
    @Volatile private var pendingPlanetReload: PlanetDefinition? = null
    @Volatile private var pendingClearDamage = false
    @Volatile private var pendingScreenshot = false

    // Live 3D surface dents & punch-through holes (local unit sphere directions + depth 0..1)
    private val maxDents = CosmicShaders.MAX_DENTS
    private val dentData = FloatArray(maxDents * 4) // xyz = dir, w = depth
    private val dentRadii = FloatArray(maxDents)
    private var dentCount = 0
    private var dentWriteIndex = 0
    private var anyHoleOpen = false

    // Smooth continuous beam hold state (updated directly from touch thread for zero choppiness!)
    @Volatile private var beamHeld = false
    @Volatile private var beamTouchX = 0f
    @Volatile private var beamTouchY = 0f
    @Volatile private var beamToolId: ToolId = ToolId.COSMIC_LASER
    @Volatile private var beamPower = 0.65f
    @Volatile private var beamSize = 0.5f

    private var beamAlpha = 0f
    private var beamEndX = 0f
    private var beamEndY = 0f
    private var beamEndZ = 0f
    private var beamR = 0.1f
    private var beamG = 0.9f
    private var beamB = 1.0f
    private var beamHitActive = false
    private var beamImpactAccum = 0f
    private var beamPaintAccum = 0f
    private val beamQuadPos = FloatArray(4 * 3)
    private val beamQuadUv = floatArrayOf(0f, -1f, 0f, 1f, 1f, -1f, 1f, 1f)
    private lateinit var beamQuadPosBuf: FloatBuffer
    private lateinit var beamQuadUvBuf: FloatBuffer
    private val flarePos = FloatArray(3)
    private val flareCol = FloatArray(4)
    private val flareSize = FloatArray(1)
    private lateinit var flarePosBuf: FloatBuffer
    private lateinit var flareColBuf: FloatBuffer
    private lateinit var flareSizeBuf: FloatBuffer

    // Stars (static point cloud)
    private val starCount = 420
    private lateinit var starPosBuf: FloatBuffer
    private lateinit var starColBuf: FloatBuffer
    private lateinit var starSizeBuf: FloatBuffer

    // Pre-allocated Particle Pool
    private val maxPoolParticles = 380
    private val pActive = BooleanArray(maxPoolParticles)
    private val pPos = FloatArray(maxPoolParticles * 3)
    private val pVel = FloatArray(maxPoolParticles * 3)
    private val pCol = FloatArray(maxPoolParticles * 4)
    private val pSize = FloatArray(maxPoolParticles)
    private val pLife = FloatArray(maxPoolParticles)
    private val pMaxLife = FloatArray(maxPoolParticles)
    private val pDrawPos = FloatArray(maxPoolParticles * 3)
    private val pDrawCol = FloatArray(maxPoolParticles * 4)
    private val pDrawSize = FloatArray(maxPoolParticles)
    private lateinit var pPosBuf: FloatBuffer
    private lateinit var pColBuf: FloatBuffer
    private lateinit var pSizeBuf: FloatBuffer

    // Pre-allocated Shards (fragments orbiting / exploding off the planet)
    private val maxShards = 42
    private val sDir = Array(maxShards) { FloatArray(3) }
    private val sAxis = Array(maxShards) { FloatArray(3) }
    private val sSpeed = FloatArray(maxShards)
    private val sScale = FloatArray(maxShards)
    private val sDistOffset = FloatArray(maxShards)
    private val sSpinOffset = FloatArray(maxShards)
    private var explosionTimer = 0f

    // Pre-allocated Projectiles (meteors, asteroids, comets, fantasy bodies)
    private data class Projectile(
        var active: Boolean = false,
        var toolId: ToolId = ToolId.SMALL_METEOR,
        var sx: Float = 0f, var sy: Float = 0f, var sz: Float = 0f,
        var tx: Float = 0f, var ty: Float = 0f, var tz: Float = 0f,
        var lx: Float = 0f, var ly: Float = 0f, var lz: Float = 1f,
        var progress: Float = 0f,
        var duration: Float = 0.55f,
        var scale: Float = 0.1f,
        var r: Float = 1f, var g: Float = 0.6f, var b: Float = 0.2f,
        var hitU: Float = 0.5f, var hitV: Float = 0.5f,
        var power: Float = 0.5f, var size: Float = 0.5f
    )
    private val projectiles = Array(10) { Projectile() }

    // Expanding shockwaves
    private data class Shockwave(
        var active: Boolean = false,
        var x: Float = 0f, var y: Float = 0f, var z: Float = 0f,
        var nx: Float = 0f, var ny: Float = 1f, var nz: Float = 0f,
        var r: Float = 1f, var g: Float = 1f, var b: Float = 1f,
        var progress: Float = 0f,
        var maxRadius: Float = 0.7f
    )
    private val shockwaves = Array(10) { Shockwave() }
    private val ringLineCoords = FloatArray(48 * 3)
    private lateinit var ringLineBuf: FloatBuffer

    // Queued one-shot tool actions from UI / touch thread
    private data class QueuedTool(
        val toolId: ToolId,
        val screenX: Float,
        val screenY: Float,
        val power: Float,
        val size: Float,
        val isHold: Boolean
    )
    private val toolQueue = ArrayDeque<QueuedTool>()
    private val queueLock = Any()

    // Timing & auto-quality
    private var lastFrameNs = System.nanoTime()
    private var elapsedTime = 0f
    private var slowFrameCount = 0
    private val rng = Random(42)

    init {
        initStars()
        initShards()
        pPosBuf = GlGeometry.createFloatBuffer(pDrawPos)
        pColBuf = GlGeometry.createFloatBuffer(pDrawCol)
        pSizeBuf = GlGeometry.createFloatBuffer(pDrawSize)
        ringLineBuf = GlGeometry.createFloatBuffer(ringLineCoords)
        beamQuadPosBuf = GlGeometry.createFloatBuffer(beamQuadPos)
        beamQuadUvBuf = GlGeometry.createFloatBuffer(beamQuadUv)
        flarePosBuf = GlGeometry.createFloatBuffer(flarePos)
        flareColBuf = GlGeometry.createFloatBuffer(flareCol)
        flareSizeBuf = GlGeometry.createFloatBuffer(flareSize)
    }

    private fun initStars() {
        val pos = FloatArray(starCount * 3)
        val col = FloatArray(starCount * 4)
        val sz = FloatArray(starCount)
        for (i in 0 until starCount) {
            val theta = rng.nextFloat() * 2f * PI.toFloat()
            val phi = kotlin.math.acos(2f * rng.nextFloat() - 1f)
            val dist = 28f + rng.nextFloat() * 34f
            pos[i * 3] = dist * sin(phi) * cos(theta)
            pos[i * 3 + 1] = dist * cos(phi)
            pos[i * 3 + 2] = dist * sin(phi) * sin(theta)
            val tint = rng.nextFloat()
            when {
                tint < 0.22f -> { col[i * 4] = 0.65f; col[i * 4 + 1] = 0.85f; col[i * 4 + 2] = 1f }
                tint < 0.36f -> { col[i * 4] = 0.88f; col[i * 4 + 1] = 0.75f; col[i * 4 + 2] = 1f }
                tint < 0.45f -> { col[i * 4] = 1f; col[i * 4 + 1] = 0.90f; col[i * 4 + 2] = 0.72f }
                else -> { col[i * 4] = 0.95f; col[i * 4 + 1] = 0.97f; col[i * 4 + 2] = 1f }
            }
            col[i * 4 + 3] = 0.45f + rng.nextFloat() * 0.55f
            sz[i] = 1.6f + rng.nextFloat() * 3.8f
        }
        starPosBuf = GlGeometry.createFloatBuffer(pos)
        starColBuf = GlGeometry.createFloatBuffer(col)
        starSizeBuf = GlGeometry.createFloatBuffer(sz)
    }

    private fun initShards() {
        for (i in 0 until maxShards) {
            val theta = rng.nextFloat() * 2f * PI.toFloat()
            val phi = kotlin.math.acos(2f * rng.nextFloat() - 1f)
            sDir[i][0] = sin(phi) * cos(theta)
            sDir[i][1] = cos(phi)
            sDir[i][2] = sin(phi) * sin(theta)
            sAxis[i][0] = rng.nextFloat() - 0.5f
            sAxis[i][1] = rng.nextFloat() - 0.5f
            sAxis[i][2] = rng.nextFloat() - 0.5f
            sSpeed[i] = 0.6f + rng.nextFloat() * 1.4f
            sScale[i] = 0.06f + rng.nextFloat() * 0.14f
            sDistOffset[i] = 0.08f + rng.nextFloat() * 0.45f
            sSpinOffset[i] = rng.nextFloat() * 360f
        }
    }

    fun setBeamHold(active: Boolean, screenX: Float, screenY: Float, toolId: ToolId, power: Float, size: Float) {
        beamHeld = active
        beamTouchX = screenX
        beamTouchY = screenY
        beamToolId = toolId
        beamPower = power
        beamSize = size
    }

    fun setPlanet(newPlanet: PlanetDefinition, clearDamage: Boolean = true) {
        planet = newPlanet
        atmosphereLevel = newPlanet.atmosphereDensity
        if (clearDamage) {
            globalDamage = 0f
            explosionTimer = 0f
            pendingClearDamage = true
        }
        pendingPlanetReload = newPlanet
    }

    fun clearDamageLayer() {
        pendingClearDamage = true
        explosionTimer = 0f
    }

    fun triggerFullDestructionVisual() {
        explosionTimer = 0.01f
        shakeIntensity = 0.28f
        val r = planet.radiusScale
        for (i in 0 until 120) {
            val theta = rng.nextFloat() * 2f * PI.toFloat()
            val phi = kotlin.math.acos(2f * rng.nextFloat() - 1f)
            val dx = sin(phi) * cos(theta)
            val dy = cos(phi)
            val dz = sin(phi) * sin(theta)
            val speed = (1.1f + rng.nextFloat() * 2.8f) * r
            spawnParticle(
                dx * r * 0.4f, dy * r * 0.4f, dz * r * 0.4f,
                dx * speed, dy * speed, dz * speed,
                1.0f, 0.35f + rng.nextFloat() * 0.55f, 0.08f,
                12f + rng.nextFloat() * 18f, 1.4f + rng.nextFloat() * 1.6f
            )
        }
        spawnShockwave(0f, 0f, r * 0.1f, 0f, 0.2f, 1f, 1f, 0.5f, 0.15f, r * 3.8f)
        spawnShockwave(0f, 0f, 0f, 1f, 0.8f, 0.1f, 1f, 0.25f, 0.55f, r * 3.2f)
    }

    fun triggerRepairVisual() {
        explosionTimer = 0f
        pendingClearDamage = true
        val r = planet.radiusScale
        spawnShockwave(0f, 0f, 0f, 0f, 1f, 0f, 0.1f, 0.95f, 0.65f, r * 2.4f)
        for (i in 0 until 55) {
            val theta = rng.nextFloat() * 2f * PI.toFloat()
            val phi = kotlin.math.acos(2f * rng.nextFloat() - 1f)
            val dx = sin(phi) * cos(theta)
            val dy = cos(phi)
            val dz = sin(phi) * sin(theta)
            spawnParticle(
                dx * r * 1.35f, dy * r * 1.35f, dz * r * 1.35f,
                -dx * 0.8f, -dy * 0.8f, -dz * 0.8f,
                0.15f, 0.95f, 0.7f, 10f, 0.9f
            )
        }
    }

    fun requestScreenshot() {
        pendingScreenshot = true
    }

    fun resetCamera() {
        targetYaw = 22f
        targetPitch = 12f
        targetDistance = 3.9f
        velYaw = 0f
        velPitch = 0f
    }

    fun toggleQuickZoom() {
        targetDistance = if (targetDistance > 2.85f) 2.25f else 3.9f
    }

    fun orbitBy(deltaX: Float, deltaY: Float) {
        val inv = if (settings.invertControls) -1f else 1f
        val sens = settings.cameraSensitivity * 0.24f * inv
        targetYaw -= deltaX * sens
        targetPitch = (targetPitch + deltaY * sens).coerceIn(-80f, 80f)
        velYaw = -deltaX * sens * 0.55f
        velPitch = deltaY * sens * 0.45f
    }

    fun zoomBy(scaleFactor: Float) {
        val zoomRate = settings.zoomSpeed.coerceIn(0.4f, 2.2f)
        val adjusted = 1f + (scaleFactor - 1f) * zoomRate
        targetDistance = (targetDistance / adjusted.coerceAtLeast(0.5f)).coerceIn(1.65f, 7.6f)
    }

    fun queueToolAction(toolId: ToolId, screenX: Float, screenY: Float, power: Float, size: Float, isHold: Boolean) {
        synchronized(queueLock) {
            if (toolQueue.size < 16) {
                toolQueue.addLast(QueuedTool(toolId, screenX, screenY, power, size, isHold))
            }
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.016f, 0.028f, 0.072f, 1.0f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        planetProg = GlGeometry.compileProgram(CosmicShaders.PLANET_VERT, CosmicShaders.PLANET_FRAG)
        coreProg = GlGeometry.compileProgram(CosmicShaders.SOLID_VERT, CosmicShaders.CORE_FRAG)
        beamProg = GlGeometry.compileProgram(CosmicShaders.BEAM_VERT, CosmicShaders.BEAM_FRAG)
        cloudProg = GlGeometry.compileProgram(CosmicShaders.SIMPLE_TEX_VERT, CosmicShaders.CLOUD_FRAG)
        atmoProg = GlGeometry.compileProgram(CosmicShaders.ATMO_VERT, CosmicShaders.ATMO_FRAG)
        solidProg = GlGeometry.compileProgram(CosmicShaders.SOLID_VERT, CosmicShaders.SOLID_FRAG)
        particleProg = GlGeometry.compileProgram(CosmicShaders.PARTICLE_VERT, CosmicShaders.PARTICLE_FRAG)
        lineProg = GlGeometry.compileProgram(CosmicShaders.LINE_VERT, CosmicShaders.LINE_FRAG)

        rebuildGeometryIfNeeded()
        coreMesh = GlGeometry.buildSphere(24, 24, 1f)
        shardMesh = GlGeometry.buildRockShard()
        ringMesh = GlGeometry.buildRing(1.32f, 2.25f, 64)

        planetTexId = createTextureSlot()
        cloudTexId = createTextureSlot()
        ringTexId = createTextureSlot()
        damageTexId = createTextureSlot()

        clearAllDents()
        clearDamagePixels()
        uploadDamageTexture()
        uploadPlanetTextures(planet)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        screenW = width.coerceAtLeast(1)
        screenH = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, screenW, screenH)
        val aspect = screenW.toFloat() / screenH.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 44f, aspect, 0.2f, 120f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val nowNs = System.nanoTime()
        val rawDt = ((nowNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = nowNs

        // FPS cap throttle if 30 FPS selected
        if (settings.fpsLimit == 30 && rawDt < 0.028f) {
            runCatching { Thread.sleep(((0.032f - rawDt) * 1000f).toLong().coerceIn(1L, 20L)) }
        }

        // Auto quality downgrade check for weak phones
        if (settings.autoQuality && rawDt > 0.042f) {
            slowFrameCount++
            if (slowFrameCount > 45) {
                slowFrameCount = 0
                onAutoQualityDowngrade()
            }
        } else {
            slowFrameCount = (slowFrameCount - 1).coerceAtLeast(0)
        }

        val simDt = if (isPaused) 0f else rawDt * timeScale.coerceIn(0.25f, 10f)
        elapsedTime += rawDt

        // Handle pending GPU updates
        rebuildGeometryIfNeeded()
        pendingPlanetReload?.let {
            pendingPlanetReload = null
            uploadPlanetTextures(it)
        }
        if (pendingClearDamage) {
            pendingClearDamage = false
            clearDamagePixels()
            clearAllDents()
            damageDirty = true
        }
        if (damageDirty) {
            damageDirty = false
            uploadDamageTexture()
        }

        // Smooth camera inertia
        val smooth = (1f - settings.cameraSmoothing * 0.72f).coerceIn(0.12f, 0.9f)
        targetYaw += velYaw * rawDt * 24f
        targetPitch = (targetPitch + velPitch * rawDt * 24f).coerceIn(-80f, 80f)
        velYaw *= 0.88f
        velPitch *= 0.88f

        camYaw += (targetYaw - camYaw) * smooth
        camPitch += (targetPitch - camPitch) * smooth
        camDistance += (targetDistance - camDistance) * smooth

        // Auto rotate planet (slow gently while drilling a hole with the beam so it stays on one spot!)
        val shouldAutoRotate = autoRotateOverride ?: settings.autoRotate
        if (!isPaused && settings.planetSpinEnabled) {
            val holdSlowdown = if (beamHeld) 0.14f else 1f
            val baseSpin = planet.rotationSpeed * (if (shouldAutoRotate) 1f else 0.12f) * holdSlowdown
            planetSpinDeg = (planetSpinDeg + baseSpin * settings.rotationSpeed * simDt) % 360f
            cloudSpinDeg = (cloudSpinDeg + (baseSpin * 1.32f + 1.8f * holdSlowdown) * simDt) % 360f
        }

        if (globalDamage >= 0.97f && explosionTimer > 0f) {
            explosionTimer += simDt.coerceAtLeast(rawDt * 0.6f)
        }
        shakeIntensity *= 0.88f

        // Update camera matrix
        val pitchRad = Math.toRadians(camPitch.toDouble())
        val yawRad = Math.toRadians(camYaw.toDouble())
        val shakeX = if (shakeIntensity > 0.002f) (rng.nextFloat() - 0.5f) * shakeIntensity else 0f
        val shakeY = if (shakeIntensity > 0.002f) (rng.nextFloat() - 0.5f) * shakeIntensity else 0f
        cameraPos[0] = (camDistance * cos(pitchRad) * sin(yawRad)).toFloat() + shakeX
        cameraPos[1] = (camDistance * sin(pitchRad)).toFloat() + shakeY
        cameraPos[2] = (camDistance * cos(pitchRad) * cos(yawRad)).toFloat()

        Matrix.setLookAtM(
            viewMatrix, 0,
            cameraPos[0], cameraPos[1], cameraPos[2],
            viewOffsetX, 0f, 0f,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // Build planet model matrix
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.rotateM(modelMatrix, 0, planet.axialTiltDeg, 0f, 0f, 1f)
        Matrix.rotateM(modelMatrix, 0, planetSpinDeg, 0f, 1f, 0f)
        val radius = planet.radiusScale
        Matrix.scaleM(modelMatrix, 0, radius, radius, radius)
        Matrix.invertM(invModelMatrix, 0, modelMatrix, 0)

        // Update live continuous beam EVERY frame for silky-smooth uninterrupted laser & dent boring!
        updateContinuousBeam(rawDt)

        // Process queued one-shot tool actions
        processToolQueue()

        // Update simulation effects
        updateProjectiles(rawDt)
        updateShockwaves(rawDt)
        updateParticles(rawDt)

        // Render frame
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // 1. Stars
        if (settings.showStars) {
            drawStars()
        }

        // 2. Molten Core & Planet Shell
        val shatteredFade = if (globalDamage >= 0.97f) (1f - explosionTimer * 0.65f).coerceIn(0f, 1f) else 1f
        if (shatteredFade > 0.05f) {
            // Draw glowing inner molten core inside the planet whenever a dent punches a hole or core fissures appear!
            if (anyHoleOpen || globalDamage > 0.35f) {
                drawMoltenCore(radius * 0.44f * shatteredFade)
            }

            if (shatteredFade < 0.99f) {
                Matrix.setIdentityM(tmpMatrix, 0)
                Matrix.rotateM(tmpMatrix, 0, planet.axialTiltDeg, 0f, 0f, 1f)
                Matrix.rotateM(tmpMatrix, 0, planetSpinDeg, 0f, 1f, 0f)
                val rs = radius * shatteredFade
                Matrix.scaleM(tmpMatrix, 0, rs, rs, rs)
                drawPlanet(tmpMatrix)
            } else {
                drawPlanet(modelMatrix)
            }

            // 3. Clouds
            if (settings.showClouds && planet.cloudDensity > 0.05f && globalDamage < 0.9f) {
                drawClouds(radius * 1.028f * shatteredFade)
            }

            // 4. Atmosphere halo
            val effectiveAtmo = atmosphereLevel.coerceIn(0f, 1f) * settings.atmosphereQuality * (1f - globalDamage * 0.65f)
            if (effectiveAtmo > 0.04f) {
                drawAtmosphere(radius * 1.085f * shatteredFade, effectiveAtmo)
            }

            // 5. Planetary rings
            if (planet.hasRings && globalDamage < 0.98f) {
                drawRings(radius * shatteredFade)
            }
        }

        // 6. Crust Fragments / Shards (Stage 5+)
        if (settings.showFragments && globalDamage > 0.36f) {
            drawShards(radius)
        }

        // 7. Projectiles
        drawProjectiles()

        // 8. Shockwaves & smooth continuous plasma beam ribbon
        drawShockwaves()
        if (beamAlpha > 0.02f && beamHitActive) {
            drawSmoothBeam()
        }

        // 9. Particles
        drawParticles()

        // Screenshot capture
        if (pendingScreenshot) {
            pendingScreenshot = false
            captureFrameBitmap()
        }
    }

    /**
     * Smoothly updates the held beam every single rendered frame so it never blinks or stutters.
     * Carves real 3D dents deeper and deeper into the sphere, punching a glowing hole straight through!
     */
    private fun updateContinuousBeam(dt: Float) {
        if (beamHeld) {
            val tool = ToolCatalog.getById(beamToolId)
            val hit = rayCastPlanet(beamTouchX, beamTouchY, planet.radiusScale)
            if (hit != null) {
                beamR = ((tool.colorArgb shr 16) and 0xFF) / 255f
                beamG = ((tool.colorArgb shr 8) and 0xFF) / 255f
                beamB = (tool.colorArgb and 0xFF) / 255f
                beamEndX = hit.wx
                beamEndY = hit.wy
                beamEndZ = hit.wz
                beamHitActive = true
                beamAlpha = (beamAlpha + dt * 14f).coerceAtMost(1f)

                // Deepen a real 3D dent straight into the exact local point hit by the beam!
                val powerMult = 0.55f + beamPower * 0.95f
                val dentSpeed = when (tool.id) {
                    ToolId.DESTRUCTION_RAY -> 0.95f
                    ToolId.ENERGY_BEAM -> 0.68f
                    ToolId.COSMIC_LASER -> 0.58f
                    else -> 0.45f
                } * powerMult
                val rad = (0.14f + beamSize * 0.22f).coerceIn(0.11f, 0.42f)
                val curDepth = carveDent(hit.lx, hit.ly, hit.lz, dentSpeed * dt, rad)

                // Push beam endpoint slightly inward as the dent deepens into a hole!
                val inward = (1f - curDepth * 0.34f).coerceIn(0.55f, 1f)
                beamEndX *= inward
                beamEndY *= inward
                beamEndZ *= inward

                // Paint scorch/lava continuously at a smooth rate
                beamPaintAccum += dt
                if (beamPaintAccum >= 0.045f) {
                    beamPaintAccum = 0f
                    paintSurface(tool.id, hit.u, hit.v, beamPower * 0.7f, beamSize)
                    val sparkCount = if (curDepth > 0.6f) 4 else 2
                    spawnBurst(beamEndX, beamEndY, beamEndZ, beamR, beamG, beamB, sparkCount, 0.9f)
                    shakeIntensity = (shakeIntensity + 0.012f * beamPower).coerceAtMost(0.09f)
                }

                // Trigger simulation stats + audio on steady interval
                beamImpactAccum += dt
                if (beamImpactAccum >= 0.095f) {
                    beamImpactAccum = 0f
                    onToolImpact(tool.id, beamPower, beamSize)
                }
            } else {
                beamAlpha = (beamAlpha - dt * 8f).coerceAtLeast(0f)
            }
        } else {
            beamAlpha = (beamAlpha - dt * 6.5f).coerceAtLeast(0f)
            if (beamAlpha <= 0.01f) beamHitActive = false
            beamImpactAccum = 0.09f
            beamPaintAccum = 0.04f
        }
    }

    /** Deepens an existing dent close to (lx, ly, lz) or allocates a new slot; returns resulting depth. */
    private fun carveDent(lx: Float, ly: Float, lz: Float, deltaDepth: Float, radius: Float): Float {
        val len = sqrt(lx * lx + ly * ly + lz * lz).coerceAtLeast(0.0001f)
        val nx = lx / len; val ny = ly / len; val nz = lz / len

        var bestIdx = -1
        var bestDist = radius * 0.68f
        for (i in 0 until dentCount) {
            val dx = dentData[i * 4] - nx
            val dy = dentData[i * 4 + 1] - ny
            val dz = dentData[i * 4 + 2] - nz
            val d = sqrt(dx * dx + dy * dy + dz * dz)
            if (d < bestDist) {
                bestDist = d
                bestIdx = i
            }
        }

        if (bestIdx == -1) {
            bestIdx = if (dentCount < maxDents) {
                dentCount++
                dentCount - 1
            } else {
                val idx = dentWriteIndex
                dentWriteIndex = (dentWriteIndex + 1) % maxDents
                idx
            }
            dentData[bestIdx * 4] = nx
            dentData[bestIdx * 4 + 1] = ny
            dentData[bestIdx * 4 + 2] = nz
            dentData[bestIdx * 4 + 3] = 0f
            dentRadii[bestIdx] = radius
        } else {
            // Smoothly blend radius toward active tool size
            dentRadii[bestIdx] = dentRadii[bestIdx] + (radius - dentRadii[bestIdx]) * 0.12f
        }

        val nextDepth = (dentData[bestIdx * 4 + 3] + deltaDepth).coerceIn(0f, 1.0f)
        dentData[bestIdx * 4 + 3] = nextDepth
        if (nextDepth > 0.65f) {
            anyHoleOpen = true
        }
        return nextDepth
    }

    /** Gradually fills/heals dents when using Restore Surface tool. */
    private fun healDentsNear(lx: Float, ly: Float, lz: Float, healAmount: Float, radius: Float) {
        val len = sqrt(lx * lx + ly * ly + lz * lz).coerceAtLeast(0.0001f)
        val nx = lx / len; val ny = ly / len; val nz = lz / len
        var stillOpen = false
        for (i in 0 until dentCount) {
            val dx = dentData[i * 4] - nx
            val dy = dentData[i * 4 + 1] - ny
            val dz = dentData[i * 4 + 2] - nz
            val d = sqrt(dx * dx + dy * dy + dz * dz)
            if (d < radius * 1.4f) {
                dentData[i * 4 + 3] = (dentData[i * 4 + 3] - healAmount).coerceAtLeast(0f)
            }
            if (dentData[i * 4 + 3] > 0.65f) stillOpen = true
        }
        anyHoleOpen = stillOpen
    }

    private fun clearAllDents() {
        dentData.fill(0f)
        dentRadii.fill(0.2f)
        dentCount = 0
        dentWriteIndex = 0
        anyHoleOpen = false
    }

    private fun drawStars() {
        GLES20.glUseProgram(particleProg)
        GLES20.glDepthMask(false)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)

        val mvpLoc = GLES20.glGetUniformLocation(particleProg, "uMVP")
        val scaleLoc = GLES20.glGetUniformLocation(particleProg, "uPointScale")
        val posLoc = GLES20.glGetAttribLocation(particleProg, "aPos")
        val colLoc = GLES20.glGetAttribLocation(particleProg, "aColor")
        val sizeLoc = GLES20.glGetAttribLocation(particleProg, "aSize")

        GLES20.glUniformMatrix4fv(mvpLoc, 1, false, vpMatrix, 0)
        GLES20.glUniform1f(scaleLoc, 34f)

        starPosBuf.position(0); starColBuf.position(0); starSizeBuf.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glEnableVertexAttribArray(colLoc)
        GLES20.glEnableVertexAttribArray(sizeLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, 0, starPosBuf)
        GLES20.glVertexAttribPointer(colLoc, 4, GLES20.GL_FLOAT, false, 0, starColBuf)
        GLES20.glVertexAttribPointer(sizeLoc, 1, GLES20.GL_FLOAT, false, 0, starSizeBuf)

        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, starCount)

        GLES20.glDisableVertexAttribArray(posLoc)
        GLES20.glDisableVertexAttribArray(colLoc)
        GLES20.glDisableVertexAttribArray(sizeLoc)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glDepthMask(true)
    }

    private fun drawMoltenCore(coreRadius: Float) {
        val mesh = coreMesh ?: return
        GLES20.glUseProgram(coreProg)
        Matrix.setIdentityM(tmpMatrix, 0)
        Matrix.rotateM(tmpMatrix, 0, elapsedTime * 18f, 0f, 1f, 0f)
        Matrix.scaleM(tmpMatrix, 0, coreRadius, coreRadius, coreRadius)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, tmpMatrix, 0)

        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(coreProg, "uMVP"), 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(coreProg, "uModel"), 1, false, tmpMatrix, 0)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(coreProg, "uTime"), elapsedTime)

        val posLoc = GLES20.glGetAttribLocation(coreProg, "aPos")
        val normLoc = GLES20.glGetAttribLocation(coreProg, "aNorm")
        mesh.vertexBuffer.position(0); mesh.normalBuffer.position(0); mesh.indexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glEnableVertexAttribArray(normLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, 0, mesh.vertexBuffer)
        GLES20.glVertexAttribPointer(normLoc, 3, GLES20.GL_FLOAT, false, 0, mesh.normalBuffer)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, mesh.indexCount, GLES20.GL_UNSIGNED_SHORT, mesh.indexBuffer)
        GLES20.glDisableVertexAttribArray(posLoc)
        GLES20.glDisableVertexAttribArray(normLoc)
    }

    private fun drawPlanet(matrix: FloatArray) {
        val mesh = sphereMesh ?: return
        if (anyHoleOpen) {
            // Show dark glowing interior walls when looking into a punched-through hole!
            GLES20.glDisable(GLES20.GL_CULL_FACE)
        }
        GLES20.glUseProgram(planetProg)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, matrix, 0)

        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(planetProg, "uMVP"), 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(planetProg, "uModel"), 1, false, matrix, 0)
        GLES20.glUniform4fv(GLES20.glGetUniformLocation(planetProg, "uDents"), maxDents, dentData, 0)
        GLES20.glUniform1fv(GLES20.glGetUniformLocation(planetProg, "uDentRad"), maxDents, dentRadii, 0)
        GLES20.glUniform1i(GLES20.glGetUniformLocation(planetProg, "uDentCount"), dentCount)

        GLES20.glUniform3fv(GLES20.glGetUniformLocation(planetProg, "uLightDir"), 1, lightDir, 0)
        GLES20.glUniform3fv(GLES20.glGetUniformLocation(planetProg, "uCameraPos"), 1, cameraPos, 0)

        val ac = planet.atmosphereColorArgb
        GLES20.glUniform3f(
            GLES20.glGetUniformLocation(planetProg, "uAtmoColor"),
            ((ac shr 16) and 0xFF) / 255f,
            ((ac shr 8) and 0xFF) / 255f,
            (ac and 0xFF) / 255f
        )
        GLES20.glUniform1f(
            GLES20.glGetUniformLocation(planetProg, "uAtmoStrength"),
            atmosphereLevel.coerceIn(0f, 1f) * settings.atmosphereQuality * (1f - globalDamage * 0.6f)
        )
        GLES20.glUniform1f(GLES20.glGetUniformLocation(planetProg, "uGlobalDamage"), globalDamage)
        GLES20.glUniform1f(
            GLES20.glGetUniformLocation(planetProg, "uIsEmissive"),
            if (planet.archetype == PlanetArchetype.SUN) 1f else 0f
        )
        GLES20.glUniform1f(GLES20.glGetUniformLocation(planetProg, "uTime"), elapsedTime)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(planetProg, "uBloom"), if (settings.bloomGlow) 1f else 0f)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, planetTexId)
        GLES20.glUniform1i(GLES20.glGetUniformLocation(planetProg, "uBaseTex"), 0)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, damageTexId)
        GLES20.glUniform1i(GLES20.glGetUniformLocation(planetProg, "uDamageTex"), 1)

        drawTexturedLitMesh(planetProg, mesh)
        if (anyHoleOpen) {
            GLES20.glEnable(GLES20.GL_CULL_FACE)
        }
    }

    private fun drawSmoothBeam() {
        // Compute camera-facing billboard ribbon from cannon origin near camera corner straight to hit point
        val ox = cameraPos[0] * 0.88f + 0.52f
        val oy = cameraPos[1] * 0.88f - 0.32f
        val oz = cameraPos[2] * 0.88f
        val dx = beamEndX - ox
        val dy = beamEndY - oy
        val dz = beamEndZ - oz
        val midX = (ox + beamEndX) * 0.5f
        val midY = (oy + beamEndY) * 0.5f
        val midZ = (oz + beamEndZ) * 0.5f
        val vx = cameraPos[0] - midX
        val vy = cameraPos[1] - midY
        val vz = cameraPos[2] - midZ
        // Side vector = cross(dir, viewDir)
        var sx = dy * vz - dz * vy
        var sy = dz * vx - dx * vz
        var sz = dx * vy - dy * vx
        val sLen = sqrt(sx * sx + sy * sy + sz * sz).coerceAtLeast(0.0001f)
        val halfWidth = (0.048f + beamSize * 0.085f) * (0.94f + 0.06f * sin(elapsedTime * 28f))
        sx = (sx / sLen) * halfWidth
        sy = (sy / sLen) * halfWidth
        sz = (sz / sLen) * halfWidth

        beamQuadPos[0] = ox - sx; beamQuadPos[1] = oy - sy; beamQuadPos[2] = oz - sz
        beamQuadPos[3] = ox + sx; beamQuadPos[4] = oy + sy; beamQuadPos[5] = oz + sz
        beamQuadPos[6] = beamEndX - sx; beamQuadPos[7] = beamEndY - sy; beamQuadPos[8] = beamEndZ - sz
        beamQuadPos[9] = beamEndX + sx; beamQuadPos[10] = beamEndY + sy; beamQuadPos[11] = beamEndZ + sz
        beamQuadPosBuf.position(0); beamQuadPosBuf.put(beamQuadPos); beamQuadPosBuf.position(0)

        GLES20.glUseProgram(beamProg)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glDepthMask(false)

        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(beamProg, "uMVP"), 1, false, vpMatrix, 0)
        GLES20.glUniform3f(GLES20.glGetUniformLocation(beamProg, "uColor"), beamR, beamG, beamB)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(beamProg, "uAlpha"), beamAlpha)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(beamProg, "uTime"), elapsedTime)

        val posLoc = GLES20.glGetAttribLocation(beamProg, "aPos")
        val texLoc = GLES20.glGetAttribLocation(beamProg, "aTex")
        beamQuadUvBuf.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glEnableVertexAttribArray(texLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, 0, beamQuadPosBuf)
        GLES20.glVertexAttribPointer(texLoc, 2, GLES20.GL_FLOAT, false, 0, beamQuadUvBuf)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(posLoc)
        GLES20.glDisableVertexAttribArray(texLoc)

        // Bright glowing impact flare right where the beam contacts the surface / inside the hole
        flarePos[0] = beamEndX; flarePos[1] = beamEndY; flarePos[2] = beamEndZ
        flareCol[0] = (beamR + 0.5f).coerceAtMost(1f)
        flareCol[1] = (beamG + 0.5f).coerceAtMost(1f)
        flareCol[2] = (beamB + 0.5f).coerceAtMost(1f)
        flareCol[3] = beamAlpha
        flareSize[0] = 28f + beamSize * 20f
        flarePosBuf.position(0); flarePosBuf.put(flarePos); flarePosBuf.position(0)
        flareColBuf.position(0); flareColBuf.put(flareCol); flareColBuf.position(0)
        flareSizeBuf.position(0); flareSizeBuf.put(flareSize); flareSizeBuf.position(0)

        GLES20.glUseProgram(particleProg)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(particleProg, "uMVP"), 1, false, vpMatrix, 0)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(particleProg, "uPointScale"), 12f)
        val pPosLoc = GLES20.glGetAttribLocation(particleProg, "aPos")
        val pColLoc = GLES20.glGetAttribLocation(particleProg, "aColor")
        val pSzLoc = GLES20.glGetAttribLocation(particleProg, "aSize")
        GLES20.glEnableVertexAttribArray(pPosLoc)
        GLES20.glEnableVertexAttribArray(pColLoc)
        GLES20.glEnableVertexAttribArray(pSzLoc)
        GLES20.glVertexAttribPointer(pPosLoc, 3, GLES20.GL_FLOAT, false, 0, flarePosBuf)
        GLES20.glVertexAttribPointer(pColLoc, 4, GLES20.GL_FLOAT, false, 0, flareColBuf)
        GLES20.glVertexAttribPointer(pSzLoc, 1, GLES20.GL_FLOAT, false, 0, flareSizeBuf)
        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, 1)
        GLES20.glDisableVertexAttribArray(pPosLoc)
        GLES20.glDisableVertexAttribArray(pColLoc)
        GLES20.glDisableVertexAttribArray(pSzLoc)

        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
    }

    private fun drawClouds(cloudRadius: Float) {
        val mesh = sphereMesh ?: return
        GLES20.glUseProgram(cloudProg)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)

        Matrix.setIdentityM(tmpMatrix, 0)
        Matrix.rotateM(tmpMatrix, 0, planet.axialTiltDeg, 0f, 0f, 1f)
        Matrix.rotateM(tmpMatrix, 0, cloudSpinDeg, 0f, 1f, 0f)
        Matrix.scaleM(tmpMatrix, 0, cloudRadius, cloudRadius, cloudRadius)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, tmpMatrix, 0)

        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(cloudProg, "uMVP"), 1, false, mvpMatrix, 0)
        GLES20.glUniform1f(
            GLES20.glGetUniformLocation(cloudProg, "uOpacity"),
            (1f - globalDamage * 0.85f).coerceIn(0f, 1f)
        )
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, cloudTexId)
        GLES20.glUniform1i(GLES20.glGetUniformLocation(cloudProg, "uTex"), 0)

        val posLoc = GLES20.glGetAttribLocation(cloudProg, "aPos")
        val texLoc = GLES20.glGetAttribLocation(cloudProg, "aTex")
        mesh.vertexBuffer.position(0); mesh.texCoordBuffer.position(0); mesh.indexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glEnableVertexAttribArray(texLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, 0, mesh.vertexBuffer)
        GLES20.glVertexAttribPointer(texLoc, 2, GLES20.GL_FLOAT, false, 0, mesh.texCoordBuffer)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, mesh.indexCount, GLES20.GL_UNSIGNED_SHORT, mesh.indexBuffer)
        GLES20.glDisableVertexAttribArray(posLoc)
        GLES20.glDisableVertexAttribArray(texLoc)

        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawAtmosphere(atmoRadius: Float, strength: Float) {
        val mesh = sphereMesh ?: return
        GLES20.glUseProgram(atmoProg)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glDepthMask(false)

        Matrix.setIdentityM(tmpMatrix, 0)
        Matrix.scaleM(tmpMatrix, 0, atmoRadius, atmoRadius, atmoRadius)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, tmpMatrix, 0)

        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(atmoProg, "uMVP"), 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(atmoProg, "uModel"), 1, false, tmpMatrix, 0)
        val ac = planet.atmosphereColorArgb
        GLES20.glUniform3f(
            GLES20.glGetUniformLocation(atmoProg, "uColor"),
            ((ac shr 16) and 0xFF) / 255f,
            ((ac shr 8) and 0xFF) / 255f,
            (ac and 0xFF) / 255f
        )
        GLES20.glUniform3fv(GLES20.glGetUniformLocation(atmoProg, "uCameraPos"), 1, cameraPos, 0)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(atmoProg, "uStrength"), strength * if (settings.bloomGlow) 1.05f else 0.72f)

        val posLoc = GLES20.glGetAttribLocation(atmoProg, "aPos")
        val normLoc = GLES20.glGetAttribLocation(atmoProg, "aNorm")
        mesh.vertexBuffer.position(0); mesh.normalBuffer.position(0); mesh.indexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glEnableVertexAttribArray(normLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, 0, mesh.vertexBuffer)
        GLES20.glVertexAttribPointer(normLoc, 3, GLES20.GL_FLOAT, false, 0, mesh.normalBuffer)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, mesh.indexCount, GLES20.GL_UNSIGNED_SHORT, mesh.indexBuffer)
        GLES20.glDisableVertexAttribArray(posLoc)
        GLES20.glDisableVertexAttribArray(normLoc)

        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawRings(radius: Float) {
        val mesh = ringMesh ?: return
        GLES20.glUseProgram(cloudProg)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)

        Matrix.setIdentityM(tmpMatrix, 0)
        Matrix.rotateM(tmpMatrix, 0, planet.axialTiltDeg, 0f, 0f, 1f)
        Matrix.rotateM(tmpMatrix, 0, 14f, 1f, 0f, 0f)
        Matrix.scaleM(tmpMatrix, 0, radius, radius, radius)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, tmpMatrix, 0)

        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(cloudProg, "uMVP"), 1, false, mvpMatrix, 0)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(cloudProg, "uOpacity"), 0.88f)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ringTexId)
        GLES20.glUniform1i(GLES20.glGetUniformLocation(cloudProg, "uTex"), 0)

        val posLoc = GLES20.glGetAttribLocation(cloudProg, "aPos")
        val texLoc = GLES20.glGetAttribLocation(cloudProg, "aTex")
        mesh.vertexBuffer.position(0); mesh.texCoordBuffer.position(0); mesh.indexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glEnableVertexAttribArray(texLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, 0, mesh.vertexBuffer)
        GLES20.glVertexAttribPointer(texLoc, 2, GLES20.GL_FLOAT, false, 0, mesh.texCoordBuffer)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, mesh.indexCount, GLES20.GL_UNSIGNED_SHORT, mesh.indexBuffer)
        GLES20.glDisableVertexAttribArray(posLoc)
        GLES20.glDisableVertexAttribArray(texLoc)

        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
    }

    private fun drawShards(radius: Float) {
        val mesh = shardMesh ?: return
        GLES20.glUseProgram(solidProg)
        val bc = planet.baseColorArgb
        val br = ((bc shr 16) and 0xFF) / 255f * 0.72f
        val bg = ((bc shr 8) and 0xFF) / 255f * 0.72f
        val bb = (bc and 0xFF) / 255f * 0.72f

        val count = ((maxShards * settings.fragmentCountFactor * ((globalDamage - 0.34f) / 0.66f))
            .toInt()).coerceIn(0, maxShards)
        val spread = if (globalDamage >= 0.97f) {
            radius * (0.95f + explosionTimer * 1.15f)
        } else {
            radius * (0.95f + (globalDamage - 0.36f) * 0.9f)
        }

        GLES20.glUniform3fv(GLES20.glGetUniformLocation(solidProg, "uLightDir"), 1, lightDir, 0)
        GLES20.glUniform3f(GLES20.glGetUniformLocation(solidProg, "uColor"), br, bg, bb)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(solidProg, "uGlow"), (globalDamage - 0.35f).coerceIn(0f, 1f) * 0.75f)

        val posLoc = GLES20.glGetAttribLocation(solidProg, "aPos")
        val normLoc = GLES20.glGetAttribLocation(solidProg, "aNorm")
        mesh.vertexBuffer.position(0); mesh.normalBuffer.position(0); mesh.indexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glEnableVertexAttribArray(normLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, 0, mesh.vertexBuffer)
        GLES20.glVertexAttribPointer(normLoc, 3, GLES20.GL_FLOAT, false, 0, mesh.normalBuffer)

        for (i in 0 until count) {
            val d = spread + sDistOffset[i] * radius * (0.6f + globalDamage * 0.9f)
            val orbitAngle = elapsedTime * 0.18f * sSpeed[i] + i * 0.7f
            val ox = sDir[i][0] * cos(orbitAngle) - sDir[i][2] * sin(orbitAngle)
            val oz = sDir[i][0] * sin(orbitAngle) + sDir[i][2] * cos(orbitAngle)
            val oy = sDir[i][1]

            Matrix.setIdentityM(tmpMatrix, 0)
            Matrix.translateM(tmpMatrix, 0, ox * d, oy * d, oz * d)
            Matrix.rotateM(tmpMatrix, 0, sSpinOffset[i] + elapsedTime * 38f * sSpeed[i], sAxis[i][0], sAxis[i][1], sAxis[i][2])
            val sc = sScale[i] * radius * (0.75f + globalDamage * 0.65f)
            Matrix.scaleM(tmpMatrix, 0, sc, sc, sc)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, tmpMatrix, 0)

            GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(solidProg, "uMVP"), 1, false, mvpMatrix, 0)
            GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(solidProg, "uModel"), 1, false, tmpMatrix, 0)
            GLES20.glDrawElements(GLES20.GL_TRIANGLES, mesh.indexCount, GLES20.GL_UNSIGNED_SHORT, mesh.indexBuffer)
        }

        GLES20.glDisableVertexAttribArray(posLoc)
        GLES20.glDisableVertexAttribArray(normLoc)
    }

    private fun drawProjectiles() {
        val mesh = shardMesh ?: return
        GLES20.glUseProgram(solidProg)
        GLES20.glUniform3fv(GLES20.glGetUniformLocation(solidProg, "uLightDir"), 1, lightDir, 0)

        val posLoc = GLES20.glGetAttribLocation(solidProg, "aPos")
        val normLoc = GLES20.glGetAttribLocation(solidProg, "aNorm")
        mesh.vertexBuffer.position(0); mesh.normalBuffer.position(0); mesh.indexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glEnableVertexAttribArray(normLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, 0, mesh.vertexBuffer)
        GLES20.glVertexAttribPointer(normLoc, 3, GLES20.GL_FLOAT, false, 0, mesh.normalBuffer)

        for (p in projectiles) {
            if (!p.active) continue
            val t = p.progress
            val px = p.sx + (p.tx - p.sx) * t
            val py = p.sy + (p.ty - p.sy) * t
            val pz = p.sz + (p.tz - p.sz) * t
            Matrix.setIdentityM(tmpMatrix, 0)
            Matrix.translateM(tmpMatrix, 0, px, py, pz)
            Matrix.rotateM(tmpMatrix, 0, elapsedTime * 220f, 1f, 0.6f, 0.3f)
            Matrix.scaleM(tmpMatrix, 0, p.scale, p.scale, p.scale)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, tmpMatrix, 0)
            GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(solidProg, "uMVP"), 1, false, mvpMatrix, 0)
            GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(solidProg, "uModel"), 1, false, tmpMatrix, 0)
            GLES20.glUniform3f(GLES20.glGetUniformLocation(solidProg, "uColor"), p.r, p.g, p.b)
            GLES20.glUniform1f(GLES20.glGetUniformLocation(solidProg, "uGlow"), 0.85f)
            GLES20.glDrawElements(GLES20.GL_TRIANGLES, mesh.indexCount, GLES20.GL_UNSIGNED_SHORT, mesh.indexBuffer)
        }

        GLES20.glDisableVertexAttribArray(posLoc)
        GLES20.glDisableVertexAttribArray(normLoc)
    }

    private fun drawShockwaves() {
        GLES20.glUseProgram(lineProg)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glLineWidth(5f)
        val mvpLoc = GLES20.glGetUniformLocation(lineProg, "uMVP")
        val colLoc = GLES20.glGetUniformLocation(lineProg, "uColor")
        val posLoc = GLES20.glGetAttribLocation(lineProg, "aPos")
        GLES20.glUniformMatrix4fv(mvpLoc, 1, false, vpMatrix, 0)
        GLES20.glEnableVertexAttribArray(posLoc)

        for (sw in shockwaves) {
            if (!sw.active) continue
            val rad = sw.maxRadius * sw.progress
            val alpha = (1f - sw.progress).coerceIn(0f, 1f)
            val ax = if (kotlin.math.abs(sw.ny) < 0.9f) 0f else 1f
            val ay = if (kotlin.math.abs(sw.ny) < 0.9f) 1f else 0f
            val az = 0f
            var tx = ay * sw.nz - az * sw.ny
            var ty = az * sw.nx - ax * sw.nz
            var tz = ax * sw.ny - ay * sw.nx
            val tLen = sqrt(tx * tx + ty * ty + tz * tz).coerceAtLeast(0.001f)
            tx /= tLen; ty /= tLen; tz /= tLen
            val bx = sw.ny * tz - sw.nz * ty
            val by = sw.nz * tx - sw.nx * tz
            val bz = sw.nx * ty - sw.ny * tx

            val segs = 48
            for (i in 0 until segs) {
                val a = (i.toFloat() / segs) * 2f * PI.toFloat()
                val ca = cos(a) * rad
                val sa = sin(a) * rad
                ringLineCoords[i * 3] = sw.x + tx * ca + bx * sa
                ringLineCoords[i * 3 + 1] = sw.y + ty * ca + by * sa
                ringLineCoords[i * 3 + 2] = sw.z + tz * ca + bz * sa
            }
            ringLineBuf.position(0)
            ringLineBuf.put(ringLineCoords)
            ringLineBuf.position(0)

            GLES20.glUniform4f(colLoc, sw.r, sw.g, sw.b, alpha * 0.95f)
            GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, 0, ringLineBuf)
            GLES20.glDrawArrays(GLES20.GL_LINE_LOOP, 0, segs)
        }

        GLES20.glDisableVertexAttribArray(posLoc)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawParticles() {
        var count = 0
        for (i in 0 until maxPoolParticles) {
            if (!pActive[i]) continue
            pDrawPos[count * 3] = pPos[i * 3]
            pDrawPos[count * 3 + 1] = pPos[i * 3 + 1]
            pDrawPos[count * 3 + 2] = pPos[i * 3 + 2]
            val fade = (pLife[i] / pMaxLife[i].coerceAtLeast(0.05f)).coerceIn(0f, 1f)
            pDrawCol[count * 4] = pCol[i * 4]
            pDrawCol[count * 4 + 1] = pCol[i * 4 + 1]
            pDrawCol[count * 4 + 2] = pCol[i * 4 + 2]
            pDrawCol[count * 4 + 3] = fade
            pDrawSize[count] = pSize[i] * (0.5f + 0.5f * fade)
            count++
        }
        if (count == 0) return

        pPosBuf.position(0); pPosBuf.put(pDrawPos, 0, count * 3); pPosBuf.position(0)
        pColBuf.position(0); pColBuf.put(pDrawCol, 0, count * 4); pColBuf.position(0)
        pSizeBuf.position(0); pSizeBuf.put(pDrawSize, 0, count); pSizeBuf.position(0)

        GLES20.glUseProgram(particleProg)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glDepthMask(false)

        val mvpLoc = GLES20.glGetUniformLocation(particleProg, "uMVP")
        val scaleLoc = GLES20.glGetUniformLocation(particleProg, "uPointScale")
        val posLoc = GLES20.glGetAttribLocation(particleProg, "aPos")
        val colLoc = GLES20.glGetAttribLocation(particleProg, "aColor")
        val sizeLoc = GLES20.glGetAttribLocation(particleProg, "aSize")

        GLES20.glUniformMatrix4fv(mvpLoc, 1, false, vpMatrix, 0)
        GLES20.glUniform1f(scaleLoc, 11f)

        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glEnableVertexAttribArray(colLoc)
        GLES20.glEnableVertexAttribArray(sizeLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, 0, pPosBuf)
        GLES20.glVertexAttribPointer(colLoc, 4, GLES20.GL_FLOAT, false, 0, pColBuf)
        GLES20.glVertexAttribPointer(sizeLoc, 1, GLES20.GL_FLOAT, false, 0, pSizeBuf)

        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, count)

        GLES20.glDisableVertexAttribArray(posLoc)
        GLES20.glDisableVertexAttribArray(colLoc)
        GLES20.glDisableVertexAttribArray(sizeLoc)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawTexturedLitMesh(program: Int, mesh: MeshBuffer) {
        val posLoc = GLES20.glGetAttribLocation(program, "aPos")
        val normLoc = GLES20.glGetAttribLocation(program, "aNorm")
        val texLoc = GLES20.glGetAttribLocation(program, "aTex")
        mesh.vertexBuffer.position(0); mesh.normalBuffer.position(0); mesh.texCoordBuffer.position(0); mesh.indexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glEnableVertexAttribArray(normLoc)
        GLES20.glEnableVertexAttribArray(texLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, 0, mesh.vertexBuffer)
        GLES20.glVertexAttribPointer(normLoc, 3, GLES20.GL_FLOAT, false, 0, mesh.normalBuffer)
        GLES20.glVertexAttribPointer(texLoc, 2, GLES20.GL_FLOAT, false, 0, mesh.texCoordBuffer)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, mesh.indexCount, GLES20.GL_UNSIGNED_SHORT, mesh.indexBuffer)
        GLES20.glDisableVertexAttribArray(posLoc)
        GLES20.glDisableVertexAttribArray(normLoc)
        GLES20.glDisableVertexAttribArray(texLoc)
    }

    private fun processToolQueue() {
        while (true) {
            val item = synchronized(queueLock) {
                if (toolQueue.isEmpty()) return else toolQueue.removeFirst()
            }
            val tool = ToolCatalog.getById(item.toolId)
            val r = ((tool.colorArgb shr 16) and 0xFF) / 255f
            val g = ((tool.colorArgb shr 8) and 0xFF) / 255f
            val b = (tool.colorArgb and 0xFF) / 255f

            if (tool.effectMode == ToolEffectMode.INSTANT_GLOBAL) {
                if (tool.id == ToolId.FULL_DESTRUCTION) {
                    triggerFullDestructionVisual()
                } else if (tool.id == ToolId.FULL_REPAIR || tool.id == ToolId.FULL_RESET) {
                    triggerRepairVisual()
                } else {
                    spawnShockwave(0f, 0f, 0f, 0f, 1f, 0f, r, g, b, planet.radiusScale * 2.1f)
                }
                onToolImpact(item.toolId, item.power, item.size)
                continue
            }

            // Ray-cast screen point onto planet sphere
            val hit = rayCastPlanet(item.screenX, item.screenY, planet.radiusScale) ?: continue

            when (tool.effectMode) {
                ToolEffectMode.PROJECTILE -> {
                    val proj = projectiles.firstOrNull { !it.active } ?: projectiles[0]
                    val dist = planet.radiusScale * 3.1f
                    val len = sqrt(hit.wx * hit.wx + hit.wy * hit.wy + hit.wz * hit.wz).coerceAtLeast(0.001f)
                    val nx = hit.wx / len; val ny = hit.wy / len; val nz = hit.wz / len
                    proj.active = true
                    proj.toolId = tool.id
                    proj.sx = nx * dist + (rng.nextFloat() - 0.5f) * 1.4f
                    proj.sy = ny * dist + (rng.nextFloat() - 0.5f) * 1.4f
                    proj.sz = nz * dist + (rng.nextFloat() - 0.5f) * 1.4f
                    proj.tx = hit.wx; proj.ty = hit.wy; proj.tz = hit.wz
                    proj.lx = hit.lx; proj.ly = hit.ly; proj.lz = hit.lz
                    proj.progress = 0f
                    proj.duration = if (tool.id == ToolId.SMALL_METEOR) 0.34f else 0.52f
                    proj.scale = when (tool.id) {
                        ToolId.SMALL_METEOR -> 0.055f + item.size * 0.06f
                        ToolId.LARGE_METEOR -> 0.11f + item.size * 0.10f
                        ToolId.ASTEROID -> 0.16f + item.size * 0.14f
                        else -> 0.10f + item.size * 0.10f
                    }
                    proj.r = r; proj.g = g; proj.b = b
                    proj.hitU = hit.u; proj.hitV = hit.v
                    proj.power = item.power; proj.size = item.size
                }

                ToolEffectMode.CONTINUOUS_BEAM -> {
                    // Handled seamlessly every frame in updateContinuousBeam()!
                    Unit
                }

                ToolEffectMode.SHOCKWAVE -> {
                    val len = sqrt(hit.wx * hit.wx + hit.wy * hit.wy + hit.wz * hit.wz).coerceAtLeast(0.001f)
                    spawnShockwave(hit.wx, hit.wy, hit.wz, hit.wx / len, hit.wy / len, hit.wz / len, r, g, b, 0.55f + item.size * 1.15f)
                    carveDent(hit.lx, hit.ly, hit.lz, 0.34f * (0.6f + item.power * 0.8f), 0.24f + item.size * 0.24f)
                    paintSurface(tool.id, hit.u, hit.v, item.power, item.size)
                    spawnBurst(hit.wx, hit.wy, hit.wz, r, g, b, (18 + item.size * 18).toInt(), 1.25f)
                    shakeIntensity = (shakeIntensity + 0.09f * item.power).coerceAtMost(0.22f)
                    onToolImpact(item.toolId, item.power, item.size)
                }

                ToolEffectMode.VORTEX_ORB -> {
                    paintSurface(tool.id, hit.u, hit.v, item.power, item.size)
                    if (tool.id == ToolId.GRAVITY_ANOMALY || tool.id == ToolId.ENERGY_VORTEX) {
                        carveDent(hit.lx, hit.ly, hit.lz, 0.09f * (0.5f + item.power), 0.18f + item.size * 0.2f)
                    }
                    val len = sqrt(hit.wx * hit.wx + hit.wy * hit.wy + hit.wz * hit.wz).coerceAtLeast(0.001f)
                    spawnShockwave(hit.wx * 1.04f, hit.wy * 1.04f, hit.wz * 1.04f, hit.wx / len, hit.wy / len, hit.wz / len, r, g, b, 0.35f + item.size * 0.65f)
                    spawnBurst(hit.wx, hit.wy, hit.wz, r, g, b, 10, 0.9f)
                    onToolImpact(item.toolId, item.power, item.size)
                }

                ToolEffectMode.SURFACE_BRUSH -> {
                    paintSurface(tool.id, hit.u, hit.v, item.power, item.size)
                    when (tool.id) {
                        ToolId.CREATE_CRATERS, ToolId.CREATE_CRACKS, ToolId.ALTER_SURFACE, ToolId.VOLCANIC_ACTIVITY -> {
                            carveDent(hit.lx, hit.ly, hit.lz, 0.14f * (0.5f + item.power), 0.16f + item.size * 0.22f)
                        }
                        ToolId.RESTORE_SURFACE -> {
                            healDentsNear(hit.lx, hit.ly, hit.lz, 0.28f * (0.6f + item.power), 0.26f + item.size * 0.25f)
                        }
                        else -> Unit
                    }
                    spawnBurst(hit.wx, hit.wy, hit.wz, r, g, b, 7, 0.55f)
                    onToolImpact(item.toolId, item.power, item.size)
                }

                ToolEffectMode.INSTANT_GLOBAL -> Unit
            }
        }
    }

    private fun updateProjectiles(dt: Float) {
        for (p in projectiles) {
            if (!p.active) continue
            p.progress += dt / p.duration
            val px = p.sx + (p.tx - p.sx) * p.progress
            val py = p.sy + (p.ty - p.sy) * p.progress
            val pz = p.sz + (p.tz - p.sz) * p.progress
            spawnParticle(
                px, py, pz,
                (rng.nextFloat() - 0.5f) * 0.2f,
                (rng.nextFloat() - 0.5f) * 0.2f,
                (rng.nextFloat() - 0.5f) * 0.2f,
                p.r, p.g, p.b, 8f + p.scale * 38f, 0.42f
            )
            if (p.progress >= 1f) {
                p.active = false
                val len = sqrt(p.tx * p.tx + p.ty * p.ty + p.tz * p.tz).coerceAtLeast(0.001f)
                spawnShockwave(p.tx, p.ty, p.tz, p.tx / len, p.ty / len, p.tz / len, p.r, p.g, p.b, 0.45f + p.scale * 4.5f)
                spawnBurst(p.tx, p.ty, p.tz, p.r, p.g, p.b, (18 + p.scale * 110).toInt().coerceAtMost(42), 1.4f)
                val dentAmount = when (p.toolId) {
                    ToolId.SMALL_METEOR -> 0.22f
                    ToolId.LARGE_METEOR -> 0.42f
                    ToolId.ASTEROID -> 0.68f
                    ToolId.FANTASY_OBJECT -> 0.56f
                    else -> 0.28f
                } * (0.55f + p.power * 0.7f)
                carveDent(p.lx, p.ly, p.lz, dentAmount, (0.16f + p.size * 0.24f).coerceIn(0.14f, 0.44f))
                paintSurface(p.toolId, p.hitU, p.hitV, p.power, p.size)
                shakeIntensity = (shakeIntensity + 0.08f + p.scale * 0.6f).coerceAtMost(0.24f)
                onToolImpact(p.toolId, p.power, p.size)
            }
        }
    }

    private fun updateShockwaves(dt: Float) {
        for (sw in shockwaves) {
            if (!sw.active) continue
            sw.progress += dt * 1.45f
            if (sw.progress >= 1f) sw.active = false
        }
    }

    private fun updateParticles(dt: Float) {
        for (i in 0 until maxPoolParticles) {
            if (!pActive[i]) continue
            pLife[i] -= dt
            if (pLife[i] <= 0f) {
                pActive[i] = false
                continue
            }
            pPos[i * 3] += pVel[i * 3] * dt
            pPos[i * 3 + 1] += pVel[i * 3 + 1] * dt
            pPos[i * 3 + 2] += pVel[i * 3 + 2] * dt
            if (settings.gravityEffectsEnabled && globalDamage < 0.9f) {
                val gx = -pPos[i * 3]; val gy = -pPos[i * 3 + 1]; val gz = -pPos[i * 3 + 2]
                val d2 = (gx * gx + gy * gy + gz * gz).coerceAtLeast(0.8f)
                val pull = 0.25f * dt / d2
                pVel[i * 3] += gx * pull
                pVel[i * 3 + 1] += gy * pull
                pVel[i * 3 + 2] += gz * pull
            }
        }
    }

    private fun spawnShockwave(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float,
        maxRadius: Float
    ) {
        val sw = shockwaves.firstOrNull { !it.active } ?: shockwaves[0]
        sw.active = true
        sw.x = x; sw.y = y; sw.z = z
        sw.nx = nx; sw.ny = ny; sw.nz = nz
        sw.r = r; sw.g = g; sw.b = b
        sw.progress = 0f
        sw.maxRadius = maxRadius
    }

    private fun spawnBurst(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float, count: Int, speed: Float) {
        val budget = (count * settings.particleDensity).toInt().coerceIn(2, 48)
        val len = sqrt(x * x + y * y + z * z).coerceAtLeast(0.001f)
        val nx = x / len; val ny = y / len; val nz = z / len
        for (i in 0 until budget) {
            val vx = (nx + (rng.nextFloat() - 0.5f) * 1.4f) * speed * (0.5f + rng.nextFloat())
            val vy = (ny + (rng.nextFloat() - 0.5f) * 1.4f) * speed * (0.5f + rng.nextFloat())
            val vz = (nz + (rng.nextFloat() - 0.5f) * 1.4f) * speed * (0.5f + rng.nextFloat())
            spawnParticle(x, y, z, vx, vy, vz, r, g, b, 6f + rng.nextFloat() * 11f, 0.45f + rng.nextFloat() * 0.7f)
        }
    }

    private fun spawnParticle(
        x: Float, y: Float, z: Float,
        vx: Float, vy: Float, vz: Float,
        r: Float, g: Float, b: Float,
        size: Float, life: Float
    ) {
        val maxAllowed = (settings.quality.maxParticles * settings.particleDensity).toInt().coerceIn(24, maxPoolParticles)
        for (i in 0 until maxAllowed) {
            if (!pActive[i]) {
                pActive[i] = true
                pPos[i * 3] = x; pPos[i * 3 + 1] = y; pPos[i * 3 + 2] = z
                pVel[i * 3] = vx; pVel[i * 3 + 1] = vy; pVel[i * 3 + 2] = vz
                pCol[i * 4] = r; pCol[i * 4 + 1] = g; pCol[i * 4 + 2] = b; pCol[i * 4 + 3] = 1f
                pSize[i] = size
                pLife[i] = life
                pMaxLife[i] = life
                return
            }
        }
    }

    private fun paintSurface(toolId: ToolId, u: Float, v: Float, power: Float, size: Float) {
        val cx = (u * dmgW).toInt().coerceIn(0, dmgW - 1)
        val cy = (v * dmgH).toInt().coerceIn(0, dmgH - 1)
        val radX = (8f + size * 20f).toInt().coerceIn(4, 34)
        val radY = (5f + size * 13f).toInt().coerceIn(3, 22)
        val strength = (0.35f + power * 0.9f)

        for (dy in -radY..radY) {
            val py = cy + dy
            if (py !in 0 until dmgH) continue
            val ny = dy.toFloat() / radY
            for (dx in -radX..radX) {
                var px = (cx + dx) % dmgW
                if (px < 0) px += dmgW
                val nx = dx.toFloat() / radX
                val dist = sqrt(nx * nx + ny * ny)
                if (dist > 1f) continue
                val falloff = (1f - dist).let { it * it } * strength

                val idx = py * dmgW + px
                val cur = damagePixels[idx]
                var scorch = Color.red(cur)
                var lava = Color.green(cur)
                var frost = Color.blue(cur)
                var water = Color.alpha(cur)

                when (toolId) {
                    ToolId.FREEZE, ToolId.COMET -> {
                        frost = (frost + (falloff * 185f).toInt()).coerceIn(0, 255)
                        lava = (lava - (falloff * 120f).toInt()).coerceIn(0, 255)
                    }
                    ToolId.CREATE_WATER -> {
                        water = (water + (falloff * 195f).toInt()).coerceIn(0, 255)
                        lava = (lava - (falloff * 140f).toInt()).coerceIn(0, 255)
                        scorch = (scorch - (falloff * 90f).toInt()).coerceIn(0, 255)
                    }
                    ToolId.RESTORE_SURFACE -> {
                        scorch = (scorch - (falloff * 210f).toInt()).coerceIn(0, 255)
                        lava = (lava - (falloff * 230f).toInt()).coerceIn(0, 255)
                        frost = (frost - (falloff * 160f).toInt()).coerceIn(0, 255)
                    }
                    ToolId.HEAT, ToolId.VOLCANIC_ACTIVITY, ToolId.CREATE_CRACKS -> {
                        val fissure = if (kotlin.math.abs(sin(dx * 0.65f + dy * 0.45f)) < 0.28f || dist < 0.35f) 1.6f else 0.7f
                        scorch = (scorch + (falloff * 110f).toInt()).coerceIn(0, 255)
                        lava = (lava + (falloff * 165f * fissure).toInt()).coerceIn(0, 255)
                        frost = (frost - (falloff * 200f).toInt()).coerceIn(0, 255)
                        water = (water - (falloff * 150f).toInt()).coerceIn(0, 255)
                    }
                    ToolId.CHANGE_ATMOSPHERE, ToolId.RESTORE_ATMOSPHERE -> {
                        frost = (frost - (falloff * 30f).toInt()).coerceIn(0, 255)
                    }
                    else -> {
                        scorch = (scorch + (falloff * 170f).toInt()).coerceIn(0, 255)
                        val centerGlow = if (dist < 0.55f) (1f - dist / 0.55f) * strength else 0f
                        lava = (lava + (centerGlow * 210f).toInt()).coerceIn(0, 255)
                        frost = (frost - (falloff * 150f).toInt()).coerceIn(0, 255)
                        water = (water - (falloff * 110f).toInt()).coerceIn(0, 255)
                    }
                }
                damagePixels[idx] = Color.argb(water, scorch, lava, frost)
            }
        }
        damageDirty = true
    }

    private fun clearDamagePixels() {
        damagePixels.fill(Color.argb(0, 0, 0, 0))
    }

    private fun uploadDamageTexture() {
        damageBitmap.setPixels(damagePixels, 0, dmgW, 0, 0, dmgW, dmgH)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, damageTexId)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, damageBitmap, 0)
    }

    private fun uploadPlanetTextures(p: PlanetDefinition) {
        val texW = (p.radiusScale * settings.quality.textureWidth * (0.7f + settings.textureQuality * 0.3f))
            .toInt().coerceIn(192, 768)
        val baseBmp = PlanetTextureGenerator.generatePlanetBitmap(p, texW)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, planetTexId)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, baseBmp, 0)
        baseBmp.recycle()

        val cloudBmp = PlanetTextureGenerator.generateCloudsBitmap(p, min(texW, 384))
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, cloudTexId)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, cloudBmp, 0)
        cloudBmp.recycle()

        if (p.hasRings) {
            val ringBmp = PlanetTextureGenerator.generateRingBitmap(p)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ringTexId)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, ringBmp, 0)
            ringBmp.recycle()
        }
    }

    private fun rebuildGeometryIfNeeded() {
        val targetSegs = settings.quality.sphereSegments.coerceIn(24, 72)
        if (targetSegs != currentSegments || sphereMesh == null) {
            currentSegments = targetSegs
            sphereMesh = GlGeometry.buildSphere(targetSegs, targetSegs, 1f)
        }
    }

    private fun createTextureSlot(): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ids[0])
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        return ids[0]
    }

    private data class HitResult(
        val wx: Float, val wy: Float, val wz: Float,
        val lx: Float, val ly: Float, val lz: Float,
        val u: Float, val v: Float
    )

    private fun rayCastPlanet(screenX: Float, screenY: Float, radius: Float): HitResult? {
        val invVP = FloatArray(16)
        if (!Matrix.invertM(invVP, 0, vpMatrix, 0)) return null
        val ndcX = (2f * screenX / screenW) - 1f
        val ndcY = 1f - (2f * screenY / screenH)
        val near = floatArrayOf(ndcX, ndcY, -1f, 1f)
        val far = floatArrayOf(ndcX, ndcY, 1f, 1f)
        val nearW = FloatArray(4); val farW = FloatArray(4)
        Matrix.multiplyMV(nearW, 0, invVP, 0, near, 0)
        Matrix.multiplyMV(farW, 0, invVP, 0, far, 0)
        val nx = nearW[0] / nearW[3]; val ny = nearW[1] / nearW[3]; val nz = nearW[2] / nearW[3]
        val fx = farW[0] / farW[3]; val fy = farW[1] / farW[3]; val fz = farW[2] / farW[3]
        var dx = fx - nx; var dy = fy - ny; var dz = fz - nz
        val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.0001f)
        dx /= len; dy /= len; dz /= len

        val t = GlGeometry.intersectRaySphere(nx, ny, nz, dx, dy, dz, radius)
        if (t < 0f) return null
        val wx = nx + dx * t; val wy = ny + dy * t; val wz = nz + dz * t
        val worldPt = floatArrayOf(wx, wy, wz, 1f)
        val localPt = FloatArray(4)
        Matrix.multiplyMV(localPt, 0, invModelMatrix, 0, worldPt, 0)
        val (u, v) = GlGeometry.spherePointToUv(localPt[0], localPt[1], localPt[2])
        return HitResult(wx, wy, wz, localPt[0], localPt[1], localPt[2], u, v)
    }

    private fun captureFrameBitmap() {
        val w = screenW
        val h = screenH
        val buf = IntBuffer.allocate(w * h)
        GLES20.glReadPixels(0, 0, w, h, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buf)
        val raw = buf.array()
        val flipped = IntArray(w * h)
        for (y in 0 until h) {
            val srcRow = (h - 1 - y) * w
            val dstRow = y * w
            for (x in 0 until w) {
                val p = raw[srcRow + x]
                val r = p and 0xFF
                val g = (p shr 8) and 0xFF
                val b = (p shr 16) and 0xFF
                flipped[dstRow + x] = Color.argb(255, r, g, b)
            }
        }
        val bmp = runCatching { Bitmap.createBitmap(flipped, w, h, Bitmap.Config.ARGB_8888) }.getOrNull()
        onScreenshotReady(bmp)
    }
}
