package com.example.engine

import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import com.example.data.InteractionMode
import com.example.data.ToolCatalog
import com.example.data.ToolEffectMode
import com.example.data.ToolId

/**
 * Interactive 3D viewport with dedicated Camera vs Tool modes so players never accidentally
 * trigger weapons while rotating the planet. Continuous beam tools drive the GL renderer directly
 * every frame for silky-smooth uninterrupted lasers that carve 3D dents and holes.
 */
class CosmicGLSurfaceView(
    context: Context,
    val renderer: CosmicRenderer
) : GLSurfaceView(context) {

    @Volatile var interactionMode: InteractionMode = InteractionMode.CAMERA
    @Volatile var selectedToolId: ToolId = ToolId.COSMIC_LASER
    @Volatile var toolPower: Float = 0.65f
    @Volatile var toolSize: Float = 0.5f
    @Volatile var allowToolInteraction: Boolean = false
    @Volatile var holdEnabled: Boolean = true

    private var lastX = 0f
    private var lastY = 0f
    private var isMultiTouch = false
    private var isHoldingTool = false
    private var holdX = 0f
    private var holdY = 0f
    private var lastTapTimeMs = 0L
    private var lastToolFireMs = 0L

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                renderer.zoomBy(detector.scaleFactor)
                return true
            }
        }
    )

    private val holdRunnable = object : Runnable {
        override fun run() {
            if (isHoldingTool && allowToolInteraction && interactionMode == InteractionMode.TOOL && holdEnabled) {
                val tool = ToolCatalog.getById(selectedToolId)
                if (tool.isContinuous && tool.effectMode != ToolEffectMode.CONTINUOUS_BEAM) {
                    renderer.queueToolAction(selectedToolId, holdX, holdY, toolPower, toolSize, isHold = true)
                    postDelayed(this, 65L)
                }
            }
        }
    }

    init {
        setEGLContextClientVersion(2)
        preserveEGLContextOnPause = true
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        val pointerCount = event.pointerCount

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = event.x
                lastY = event.y
                isMultiTouch = false

                val now = System.currentTimeMillis()
                if (now - lastTapTimeMs < 260L && (!allowToolInteraction || interactionMode == InteractionMode.CAMERA)) {
                    renderer.toggleQuickZoom()
                }
                lastTapTimeMs = now

                if (allowToolInteraction && interactionMode == InteractionMode.TOOL) {
                    holdX = event.x
                    holdY = event.y
                    isHoldingTool = true
                    val tool = ToolCatalog.getById(selectedToolId)
                    if (tool.effectMode == ToolEffectMode.CONTINUOUS_BEAM) {
                        renderer.setBeamHold(true, holdX, holdY, selectedToolId, toolPower, toolSize)
                    } else {
                        if (now - lastToolFireMs > 60L) {
                            renderer.queueToolAction(selectedToolId, holdX, holdY, toolPower, toolSize, isHold = false)
                            lastToolFireMs = now
                        }
                        removeCallbacks(holdRunnable)
                        if (holdEnabled) postDelayed(holdRunnable, 95L)
                    }
                }
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                isMultiTouch = true
                isHoldingTool = false
                renderer.setBeamHold(false, holdX, holdY, selectedToolId, toolPower, toolSize)
                removeCallbacks(holdRunnable)
            }

            MotionEvent.ACTION_MOVE -> {
                if (pointerCount >= 2 || isMultiTouch || scaleDetector.isInProgress) {
                    isMultiTouch = true
                    renderer.setBeamHold(false, holdX, holdY, selectedToolId, toolPower, toolSize)
                    return true
                }
                val dx = event.x - lastX
                val dy = event.y - lastY
                lastX = event.x
                lastY = event.y

                if (allowToolInteraction && interactionMode == InteractionMode.TOOL) {
                    holdX = event.x
                    holdY = event.y
                    val tool = ToolCatalog.getById(selectedToolId)
                    if (tool.effectMode == ToolEffectMode.CONTINUOUS_BEAM) {
                        renderer.setBeamHold(true, holdX, holdY, selectedToolId, toolPower, toolSize)
                    } else {
                        val now = System.currentTimeMillis()
                        if (tool.isContinuous && now - lastToolFireMs > 55L) {
                            renderer.queueToolAction(selectedToolId, holdX, holdY, toolPower, toolSize, isHold = true)
                            lastToolFireMs = now
                        }
                    }
                } else {
                    renderer.orbitBy(dx, dy)
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isHoldingTool = false
                isMultiTouch = false
                renderer.setBeamHold(false, holdX, holdY, selectedToolId, toolPower, toolSize)
                removeCallbacks(holdRunnable)
            }
        }
        return true
    }

    override fun onDetachedFromWindow() {
        renderer.setBeamHold(false, holdX, holdY, selectedToolId, toolPower, toolSize)
        removeCallbacks(holdRunnable)
        super.onDetachedFromWindow()
    }
}
