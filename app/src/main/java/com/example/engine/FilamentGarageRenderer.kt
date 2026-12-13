package com.example.engine

import android.content.Context
import android.opengl.Matrix
import android.view.Choreographer
import android.view.Surface
import android.view.SurfaceView
import com.example.data.model.VehicleSpec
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
import com.google.android.filament.gltfio.AssetLoader
import com.google.android.filament.gltfio.FilamentAsset
import com.google.android.filament.gltfio.ResourceLoader
import com.google.android.filament.gltfio.UbershaderProvider
import com.google.android.filament.utils.Utils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import kotlin.math.cos
import kotlin.math.sin

class FilamentGarageRenderer(
    private val context: Context,
    surfaceView: SurfaceView
) {
    companion object {
        init {
            Utils.init()
        }
    }

    private val choreographer = Choreographer.getInstance()
    private val engine = Engine.create()
    private val renderer: Renderer = engine.createRenderer()
    private val scene: Scene = engine.createScene()
    private val cameraEntity = EntityManager.get().create()
    private val camera: Camera = engine.createCamera(cameraEntity)
    private val view: View = engine.createView().apply {
        this.scene = this@FilamentGarageRenderer.scene
        this.camera = this@FilamentGarageRenderer.camera
        blendMode = View.BlendMode.OPAQUE
    }

    private val materialProvider = UbershaderProvider(engine)
    private val assetLoader = AssetLoader(engine, materialProvider, EntityManager.get())
    private val resourceLoader = ResourceLoader(engine)

    private var swapChain: SwapChain? = null
    private var skybox: Skybox? = null
    private var iblTexture: Texture? = null
    private var indirectLight: IndirectLight? = null
    private var keyLight = 0
    private var rimLight = 0
    private var floorAsset: FilamentAsset? = null
    private var vehicleAsset: FilamentAsset? = null
    private var currentSpec: VehicleSpec? = null

    private var orbitYawDeg = 35f
    private var autoRotate = true
    private var lastFrameNanos = 0L
    private var isDestroyed = false
    private val loadScope = CoroutineScope(Dispatchers.Main + Job())

    private val uiHelper = UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK).apply {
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
                val aspect = if (height > 0) width.toDouble() / height.toDouble() else 1.5
                camera.setProjection(42.0, aspect, 0.2, 50.0, Camera.Fov.VERTICAL)
            }
        }
        attachTo(surfaceView)
    }

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (isDestroyed) return
            choreographer.postFrameCallback(this)

            val dt = if (lastFrameNanos == 0L) 0.016f
            else ((frameTimeNanos - lastFrameNanos) / 1_000_000_000.0f).coerceIn(0.001f, 0.05f)
            lastFrameNanos = frameTimeNanos

            if (autoRotate) {
                orbitYawDeg = (orbitYawDeg + 20f * dt) % 360f
            }
            updateCamera()

            val sc = swapChain
            if (uiHelper.isReadyToRender && sc != null) {
                if (renderer.beginFrame(sc, frameTimeNanos)) {
                    renderer.render(view)
                    renderer.endFrame()
                }
            }
        }
    }

    init {
        setupStudio()
    }

    private fun setupStudio() {
        skybox = Skybox.Builder().color(0.055f, 0.082f, 0.145f, 1.0f).build(engine)
        scene.skybox = skybox

        val tex = buildStudioCubemap()
        iblTexture = tex
        val sh = floatArrayOf(
            0.85f, 0.92f, 1.05f,
            0.08f, 0.12f, 0.18f,
            0f, 0f, 0f, 0f, 0f, 0f,
            0.06f, 0.06f, 0.07f,
            0f, 0f, 0f, 0f, 0f, 0f,
            0f, 0f, 0f, 0.05f, 0.05f, 0.06f
        )
        indirectLight = IndirectLight.Builder()
            .irradiance(3, sh)
            .reflections(tex)
            .intensity(38_000f)
            .build(engine)
        scene.indirectLight = indirectLight

        keyLight = EntityManager.get().create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(1.0f, 0.96f, 0.92f)
            .intensity(110_000f)
            .direction(-0.5f, -0.8f, -0.4f)
            .build(engine, keyLight)
        scene.addEntity(keyLight)

        rimLight = EntityManager.get().create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(0.0f, 0.85f, 1.0f)
            .intensity(55_000f)
            .direction(0.6f, -0.3f, 0.7f)
            .build(engine, rimLight)
        scene.addEntity(rimLight)

        // Glowing circular showroom plinth
        runCatching {
            val plinthBuf = ProceduralGlbBuilder.buildBeaconCylinderGlb(
                radius = 3.2f,
                height = 0.08f,
                r = 0.0f,
                g = 0.82f,
                b = 1.0f,
                a = 0.25f,
                sides = 32
            )
            val asset = assetLoader.createAsset(plinthBuf)
            if (asset != null) {
                resourceLoader.loadResources(asset)
                asset.releaseSourceData()
                scene.addEntities(asset.entities)
                floorAsset = asset
            }
        }
    }

    private fun buildStudioCubemap(): Texture {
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
                    val (r, g, b) = when (face) {
                        Texture.CubemapFace.POSITIVE_Y -> Triple(210, 228, 248)
                        Texture.CubemapFace.NEGATIVE_Y -> Triple(24, 30, 44)
                        else -> if (y < size / 2) Triple(145, 185, 225) else Triple(30, 36, 52)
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

    fun showVehicle(spec: VehicleSpec) {
        if (currentSpec?.id == spec.id) return
        currentSpec = spec
        loadScope.launch {
            val buf = withContext(Dispatchers.IO) {
                runCatching {
                    context.assets.open(spec.assetPath).use { s ->
                        val bytes = s.readBytes()
                        ByteBuffer.allocateDirect(bytes.size).apply {
                            put(bytes)
                            flip()
                        }
                    }
                }.getOrNull()
            } ?: return@launch

            if (isDestroyed) return@launch
            vehicleAsset?.let { old ->
                scene.removeEntities(old.entities)
                assetLoader.destroyAsset(old)
            }
            vehicleAsset = null

            runCatching {
                val asset = assetLoader.createAsset(buf) ?: return@launch
                resourceLoader.loadResources(asset)
                asset.releaseSourceData()
                val tm = engine.transformManager
                val inst = tm.getInstance(asset.root)
                if (inst != 0) {
                    val m = FloatArray(16)
                    Matrix.setIdentityM(m, 0)
                    Matrix.translateM(m, 0, 0f, spec.modelOffsetY + 0.08f, 0f)
                    Matrix.scaleM(m, 0, spec.modelScale, spec.modelScale, spec.modelScale)
                    tm.setTransform(inst, m)
                }
                scene.addEntities(asset.entities)
                vehicleAsset = asset
            }
        }
    }

    fun onDragDelta(dx: Float) {
        autoRotate = false
        orbitYawDeg = (orbitYawDeg - dx * 0.45f) % 360f
    }

    private fun updateCamera() {
        val rad = Math.toRadians(orbitYawDeg.toDouble())
        val dist = 5.4
        val eyeX = sin(rad) * dist
        val eyeZ = cos(rad) * dist
        camera.lookAt(
            eyeX, 1.95, eyeZ,
            0.0, 0.72, 0.0,
            0.0, 1.0, 0.0
        )
    }

    fun onResume() {
        choreographer.postFrameCallback(frameCallback)
    }

    fun onPause() {
        choreographer.removeFrameCallback(frameCallback)
    }

    fun destroy() {
        if (isDestroyed) return
        isDestroyed = true
        choreographer.removeFrameCallback(frameCallback)
        uiHelper.detach()

        vehicleAsset?.let {
            scene.removeEntities(it.entities)
            assetLoader.destroyAsset(it)
        }
        floorAsset?.let {
            scene.removeEntities(it.entities)
            assetLoader.destroyAsset(it)
        }
        swapChain?.let { engine.destroySwapChain(it) }
        skybox?.let { engine.destroySkybox(it) }
        indirectLight?.let { engine.destroyIndirectLight(it) }
        iblTexture?.let { engine.destroyTexture(it) }
        if (keyLight != 0) engine.destroyEntity(keyLight)
        if (rimLight != 0) engine.destroyEntity(rimLight)
        engine.destroyCameraComponent(cameraEntity)
        EntityManager.get().destroy(cameraEntity)
        assetLoader.destroy()
        resourceLoader.destroy()
        materialProvider.destroy()
        engine.destroyView(view)
        engine.destroyScene(scene)
        engine.destroyRenderer(renderer)
        engine.destroy()
    }
}
