package com.example.game.rendering

import android.view.Surface
import android.view.SurfaceView
import com.example.data.local.GraphicsQuality
import com.google.android.filament.Camera
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.IndirectLight
import com.google.android.filament.LightManager
import com.google.android.filament.Renderer
import com.google.android.filament.Scene
import com.google.android.filament.Skybox
import com.google.android.filament.SwapChain
import com.google.android.filament.Texture
import com.google.android.filament.View
import com.google.android.filament.Viewport
import com.google.android.filament.android.UiHelper
import com.google.android.filament.utils.Utils
import java.nio.ByteBuffer

class FilamentEngineHost(
    surfaceView: SurfaceView,
    private val isDaylightOutdoor: Boolean = false
) {
    companion object {
        init {
            Utils.init()
        }
    }

    val engine: Engine = Engine.create()
    val renderer: Renderer = engine.createRenderer()
    val scene: Scene = engine.createScene()
    private val cameraEntity: Int = EntityManager.get().create()
    val camera: Camera = engine.createCamera(cameraEntity)
    val view: View = engine.createView().apply {
        this.scene = this@FilamentEngineHost.scene
        this.camera = this@FilamentEngineHost.camera
        blendMode = View.BlendMode.OPAQUE
    }

    private var swapChain: SwapChain? = null
    private var skybox: Skybox? = null
    private var iblTexture: Texture? = null
    private var indirectLight: IndirectLight? = null
    private var keyLightEntity = 0
    private var rimLightEntity = 0
    private var aspectRatio: Double = 16.0 / 9.0
    private var currentFovDeg: Double = 46.0

    val uiHelper: UiHelper = UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK).apply {
        isOpaque = true
        renderCallback = object : UiHelper.RendererCallback {
            override fun onNativeWindowChanged(surface: Surface) {
                swapChain?.let { engine.destroySwapChain(it) }
                swapChain = engine.createSwapChain(surface)
            }

            override fun onDetachedFromSurface() {
                swapChain?.let {
                    engine.destroySwapChain(it)
                    swapChain = null
                }
            }

            override fun onResized(width: Int, height: Int) {
                view.viewport = Viewport(0, 0, width, height)
                aspectRatio = if (height > 0) width.toDouble() / height.toDouble() else 16.0 / 9.0
                camera.setProjection(currentFovDeg, aspectRatio, 0.2, 220.0, Camera.Fov.VERTICAL)
            }
        }
        attachTo(surfaceView)
    }

    init {
        configureLighting()
        applyQuality(GraphicsQuality.MEDIUM)
    }

    fun setFovDeg(fovDeg: Double) {
        if (kotlin.math.abs(fovDeg - currentFovDeg) > 0.25) {
            currentFovDeg = fovDeg
            camera.setProjection(currentFovDeg, aspectRatio, 0.2, 220.0, Camera.Fov.VERTICAL)
        }
    }

    private fun configureLighting() {
        skybox = if (isDaylightOutdoor) {
            Skybox.Builder().color(0.42f, 0.70f, 0.92f, 1.0f).build(engine)
        } else {
            Skybox.Builder().color(0.045f, 0.085f, 0.165f, 1.0f).build(engine)
        }
        scene.skybox = skybox

        val tex = buildEnvironmentCubemap(isDaylightOutdoor)
        iblTexture = tex
        val sh = if (isDaylightOutdoor) {
            floatArrayOf(
                1.05f, 1.08f, 1.12f,
                0.18f, 0.22f, 0.28f,
                0f, 0f, 0f, 0f, 0f, 0f,
                0.06f, 0.06f, 0.07f,
                0f, 0f, 0f, 0f, 0f, 0f,
                0f, 0f, 0f, 0.06f, 0.06f, 0.07f
            )
        } else {
            floatArrayOf(
                0.88f, 0.96f, 1.10f,
                0.10f, 0.15f, 0.22f,
                0f, 0f, 0f, 0f, 0f, 0f,
                0.05f, 0.05f, 0.06f,
                0f, 0f, 0f, 0f, 0f, 0f,
                0f, 0f, 0f, 0.05f, 0.05f, 0.06f
            )
        }

        indirectLight = IndirectLight.Builder()
            .irradiance(3, sh)
            .reflections(tex)
            .intensity(if (isDaylightOutdoor) 40_000f else 36_000f)
            .build(engine)
        scene.indirectLight = indirectLight

        val shadowOpts = LightManager.ShadowOptions().apply {
            mapSize = 1024
            shadowCascades = 2
            shadowFar = 95f
            stable = true
        }

        keyLightEntity = EntityManager.get().create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(1.0f, 0.96f, 0.88f)
            .intensity(if (isDaylightOutdoor) 115_000f else 108_000f)
            .direction(-0.45f, -0.82f, -0.36f)
            .castShadows(true)
            .shadowOptions(shadowOpts)
            .build(engine, keyLightEntity)
        scene.addEntity(keyLightEntity)

        rimLightEntity = EntityManager.get().create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(0.35f, 0.78f, 1.0f)
            .intensity(if (isDaylightOutdoor) 28_000f else 48_000f)
            .direction(0.55f, -0.35f, 0.65f)
            .castShadows(false)
            .build(engine, rimLightEntity)
        scene.addEntity(rimLightEntity)
    }

    private fun buildEnvironmentCubemap(daylight: Boolean): Texture {
        val size = 8
        val tex = Texture.Builder()
            .width(size)
            .height(size)
            .levels(1)
            .format(Texture.InternalFormat.RGB8)
            .sampler(Texture.Sampler.SAMPLER_CUBEMAP)
            .build(engine)

        for (face in Texture.CubemapFace.entries) {
            val buf = ByteBuffer.allocateDirect(size * size * 3)
            for (y in 0 until size) {
                for (x in 0 until size) {
                    val (r, g, b) = if (daylight) {
                        when (face) {
                            Texture.CubemapFace.POSITIVE_Y -> Triple(135, 195, 245)
                            Texture.CubemapFace.NEGATIVE_Y -> Triple(54, 58, 56)
                            else -> if (y < size / 2) Triple(175, 218, 250) else Triple(70, 74, 72)
                        }
                    } else {
                        when (face) {
                            Texture.CubemapFace.POSITIVE_Y -> Triple(185, 215, 248)
                            Texture.CubemapFace.NEGATIVE_Y -> Triple(22, 30, 48)
                            else -> if (y < size / 2) Triple(125, 175, 232) else Triple(30, 42, 62)
                        }
                    }
                    buf.put(r.toByte()); buf.put(g.toByte()); buf.put(b.toByte())
                }
            }
            buf.flip()
            tex.setImage(
                engine, 0, 0, 0, face.ordinal, size, size, 1,
                Texture.PixelBufferDescriptor(buf, Texture.Format.RGB, Texture.Type.UBYTE)
            )
        }
        return tex
    }

    fun applyWeather(weather: com.example.data.local.WeatherMode) {
        if (!isDaylightOutdoor) return
        val keyInst = engine.lightManager.getInstance(keyLightEntity)
        val rimInst = engine.lightManager.getInstance(rimLightEntity)

        skybox?.let { engine.destroySkybox(it) }
        skybox = when (weather) {
            com.example.data.local.WeatherMode.CLEAR ->
                Skybox.Builder().color(0.42f, 0.70f, 0.92f, 1.0f).build(engine)
            com.example.data.local.WeatherMode.CLOUDY ->
                Skybox.Builder().color(0.50f, 0.56f, 0.63f, 1.0f).build(engine)
            com.example.data.local.WeatherMode.LIGHT_RAIN ->
                Skybox.Builder().color(0.32f, 0.39f, 0.47f, 1.0f).build(engine)
        }
        scene.skybox = skybox

        when (weather) {
            com.example.data.local.WeatherMode.CLEAR -> {
                if (keyInst != 0) {
                    engine.lightManager.setColor(keyInst, 1.0f, 0.96f, 0.88f)
                    engine.lightManager.setIntensity(keyInst, 115_000f)
                }
                if (rimInst != 0) {
                    engine.lightManager.setIntensity(rimInst, 28_000f)
                }
                indirectLight?.intensity = 40_000f
            }
            com.example.data.local.WeatherMode.CLOUDY -> {
                if (keyInst != 0) {
                    engine.lightManager.setColor(keyInst, 0.90f, 0.93f, 0.98f)
                    engine.lightManager.setIntensity(keyInst, 78_000f)
                }
                if (rimInst != 0) {
                    engine.lightManager.setIntensity(rimInst, 36_000f)
                }
                indirectLight?.intensity = 34_000f
            }
            com.example.data.local.WeatherMode.LIGHT_RAIN -> {
                if (keyInst != 0) {
                    engine.lightManager.setColor(keyInst, 0.78f, 0.85f, 0.95f)
                    engine.lightManager.setIntensity(keyInst, 56_000f)
                }
                if (rimInst != 0) {
                    engine.lightManager.setIntensity(rimInst, 42_000f)
                }
                indirectLight?.intensity = 29_000f
            }
        }
    }

    fun applyQuality(preset: GraphicsQuality) {
        val keyInst = engine.lightManager.getInstance(keyLightEntity)
        when (preset) {
            GraphicsQuality.LOW -> {
                view.antiAliasing = View.AntiAliasing.NONE
                view.dithering = View.Dithering.NONE
                view.setShadowingEnabled(false)
                if (keyInst != 0) engine.lightManager.setShadowCaster(keyInst, false)
                view.dynamicResolutionOptions = View.DynamicResolutionOptions().apply {
                    enabled = true
                    minScale = 0.70f
                    maxScale = 0.85f
                    quality = View.QualityLevel.LOW
                }
            }
            GraphicsQuality.MEDIUM -> {
                view.antiAliasing = View.AntiAliasing.FXAA
                view.dithering = View.Dithering.NONE
                view.setShadowingEnabled(true)
                view.setShadowType(View.ShadowType.PCF)
                if (keyInst != 0) engine.lightManager.setShadowCaster(keyInst, true)
                view.dynamicResolutionOptions = View.DynamicResolutionOptions().apply {
                    enabled = true
                    minScale = 0.85f
                    maxScale = 1.0f
                    quality = View.QualityLevel.MEDIUM
                }
            }
            GraphicsQuality.HIGH -> {
                view.antiAliasing = View.AntiAliasing.FXAA
                view.dithering = View.Dithering.TEMPORAL
                view.setShadowingEnabled(true)
                view.setShadowType(View.ShadowType.PCF)
                if (keyInst != 0) engine.lightManager.setShadowCaster(keyInst, true)
                view.dynamicResolutionOptions = View.DynamicResolutionOptions().apply {
                    enabled = false
                }
            }
        }
    }

    fun renderFrame(frameTimeNanos: Long) {
        val sc = swapChain
        if (uiHelper.isReadyToRender && sc != null) {
            if (renderer.beginFrame(sc, frameTimeNanos)) {
                renderer.render(view)
                renderer.endFrame()
            }
        }
    }

    fun destroy() {
        uiHelper.detach()
        swapChain?.let { engine.destroySwapChain(it) }
        skybox?.let { engine.destroySkybox(it) }
        indirectLight?.let { engine.destroyIndirectLight(it) }
        iblTexture?.let { engine.destroyTexture(it) }
        if (keyLightEntity != 0) engine.destroyEntity(keyLightEntity)
        if (rimLightEntity != 0) engine.destroyEntity(rimLightEntity)
        engine.destroyCameraComponent(cameraEntity)
        EntityManager.get().destroy(cameraEntity)
        engine.destroyView(view)
        engine.destroyScene(scene)
        engine.destroyRenderer(renderer)
        engine.destroy()
    }
}
