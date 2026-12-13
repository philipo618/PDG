package com.example.engine

import android.content.Context
import android.opengl.Matrix
import android.view.Choreographer
import android.view.Surface
import android.view.SurfaceView
import com.example.data.local.CameraViewMode
import com.example.data.local.GraphicsQuality
import com.example.data.model.CityWorldLayout
import com.example.data.model.MissionType
import com.example.data.model.VehicleSpec
import com.example.data.model.WorldPropPlacement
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
import com.google.android.filament.gltfio.FilamentInstance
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
import kotlin.math.min
import kotlin.math.sin

class FilamentWorldRenderer(
    private val context: Context,
    private val surfaceView: SurfaceView,
    private val simulation: DrivingSimulation,
    private val onTelemetryFrame: (PlayerTelemetry, MissionProgress, Int) -> Unit,
    private val onLoadProgress: (Float, Boolean) -> Unit
) {
    companion object {
        init {
            Utils.init()
        }
    }

    private val choreographer = Choreographer.getInstance()
    private val engine: Engine = Engine.create()
    private val renderer: Renderer = engine.createRenderer()
    private val scene: Scene = engine.createScene()
    private val cameraEntity: Int = EntityManager.get().create()
    private val camera: Camera = engine.createCamera(cameraEntity)
    private val view: View = engine.createView().apply {
        this.scene = this@FilamentWorldRenderer.scene
        this.camera = this@FilamentWorldRenderer.camera
        blendMode = View.BlendMode.OPAQUE
    }

    private val materialProvider = UbershaderProvider(engine)
    private val assetLoader = AssetLoader(engine, materialProvider, EntityManager.get())
    private val resourceLoader = ResourceLoader(engine)

    private var swapChain: SwapChain? = null
    private var skybox: Skybox? = null
    private var iblTexture: Texture? = null
    private var indirectLight: IndirectLight? = null
    private var sunLightEntity: Int = 0
    private var fillLightEntity: Int = 0

    private val loadedAssets = mutableListOf<FilamentAsset>()
    private var playerAsset: FilamentAsset? = null
    private var playerWheelEntities: List<Pair<Int, FloatArray>> = emptyList()
    private val aiAssets = mutableListOf<Pair<AiCarState, FilamentAsset>>()
    private val pedestrianAssets = mutableListOf<Pair<PedestrianState, FilamentAsset>>()
    private var beaconAsset: FilamentAsset? = null
    private val fuelBeaconAssets = mutableListOf<Pair<Float, FilamentAsset>>()

    private var currentVehicleSpec: VehicleSpec? = null
    private var cameraMode = CameraViewMode.CHASE
    private var isPaused = false
    private var isDestroyed = false
    private var worldLoaded = false

    private var currentInputs = DrivingInputs()
    private var lastFrameNanos = 0L
    private var animClockSec = 0f
    private var hudUpdateAccum = 0f
    private var currentAspect = 16f / 9f

    // Smooth camera state
    private var camX = 0f
    private var camY = 3.2f
    private var camZ = -8f
    private var camInitialized = false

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
                currentAspect = if (height > 0) width.toFloat() / height.toFloat() else 1.77f
                camera.setProjection(56.0, currentAspect.toDouble(), 0.25, 260.0, Camera.Fov.VERTICAL)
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

            if (worldLoaded && !isPaused) {
                animClockSec += dt
                val bonusCash = simulation.step(dt, currentInputs)
                syncDynamicEntities(dt)
                updateFollowCamera(dt)

                hudUpdateAccum += dt
                if (hudUpdateAccum >= 0.05f || bonusCash > 0) {
                    hudUpdateAccum = 0f
                    onTelemetryFrame(simulation.player, simulation.missionState, bonusCash)
                }
            }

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
        setupEnvironment()
        applyQuality(GraphicsQuality.BALANCED)
    }

    private fun setupEnvironment() {
        skybox = Skybox.Builder()
            .color(0.38f, 0.68f, 0.94f, 1.0f)
            .build(engine)
        scene.skybox = skybox

        val tex = buildProceduralIblCubemap()
        iblTexture = tex
        val shBands = floatArrayOf(
            0.95f, 1.02f, 1.15f,
            0.12f, 0.16f, 0.22f,
            0.00f, 0.00f, 0.00f,
            0.00f, 0.00f, 0.00f,
            0.05f, 0.05f, 0.05f,
            0.00f, 0.00f, 0.00f,
            -0.05f, -0.04f, -0.02f,
            0.00f, 0.00f, 0.00f,
            0.04f, 0.04f, 0.05f
        )
        indirectLight = IndirectLight.Builder()
            .irradiance(3, shBands)
            .reflections(tex)
            .intensity(34_000f)
            .build(engine)
        scene.indirectLight = indirectLight

        sunLightEntity = EntityManager.get().create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(1.0f, 0.96f, 0.89f)
            .intensity(105_000f)
            .direction(-0.45f, -0.82f, -0.35f)
            .castShadows(false)
            .build(engine, sunLightEntity)
        scene.addEntity(sunLightEntity)

        fillLightEntity = EntityManager.get().create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(0.55f, 0.78f, 1.0f)
            .intensity(35_000f)
            .direction(0.5f, -0.5f, 0.6f)
            .castShadows(false)
            .build(engine, fillLightEntity)
        scene.addEntity(fillLightEntity)
    }

    private fun buildProceduralIblCubemap(): Texture {
        val size = 16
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
                        Texture.CubemapFace.POSITIVE_Y -> Triple(135, 195, 245) // Sky zenith
                        Texture.CubemapFace.NEGATIVE_Y -> Triple(45, 50, 56)    // Asphalt bounce
                        else -> {
                            val t = y.toFloat() / (size - 1)
                            if (t < 0.5f) Triple(165, 208, 245) else Triple(72, 78, 86)
                        }
                    }
                    buf.put(r.toByte())
                    buf.put(g.toByte())
                    buf.put(b.toByte())
                }
            }
            buf.flip()
            tex.setImage(
                engine,
                0,
                0,
                0,
                face.ordinal,
                size,
                size,
                1,
                Texture.PixelBufferDescriptor(buf, Texture.Format.RGB, Texture.Type.UBYTE)
            )
        }
        return tex
    }

    fun applyQuality(quality: GraphicsQuality) {
        when (quality) {
            GraphicsQuality.BALANCED -> {
                view.antiAliasing = View.AntiAliasing.NONE
                view.dithering = View.Dithering.NONE
            }
            GraphicsQuality.HIGH -> {
                view.antiAliasing = View.AntiAliasing.FXAA
                view.dithering = View.Dithering.TEMPORAL
            }
        }
    }

    fun setCameraMode(mode: CameraViewMode) {
        cameraMode = mode
    }

    fun setInputs(inputs: DrivingInputs) {
        currentInputs = inputs
    }

    fun setPaused(paused: Boolean) {
        isPaused = paused
    }

    fun loadWorld(initialVehicle: VehicleSpec) {
        loadScope.launch {
            onLoadProgress(0.08f, false)

            // Read raw asset bytes on IO thread
            val assetBytes = withContext(Dispatchers.IO) {
                val paths = listOf(
                    "models/road-intersection-4way.glb",
                    "models/road-segment.glb",
                    "models/petrol-station.glb",
                    "models/small-retail-shop-building.glb",
                    "models/bus-stop-shelter.glb",
                    "models/palm-tree.glb",
                    "models/street-light.glb",
                    "models/traffic-light.glb",
                    "models/traffic-sign-set.glb",
                    "models/casual-man.glb",
                    "models/casual-walker.glb",
                    "models/angkot-minivan.glb",
                    "models/black-suv.glb",
                    "models/mid-engine-supercar.glb"
                )
                paths.associateWith { path ->
                    runCatching {
                        context.assets.open(path).use { stream ->
                            val bytes = stream.readBytes()
                            ByteBuffer.allocateDirect(bytes.size).apply {
                                put(bytes)
                                flip()
                            }
                        }
                    }.getOrNull()
                }
            }

            if (isDestroyed) return@launch
            onLoadProgress(0.35f, false)

            // Ground slab
            loadSingleProceduralAsset(ProceduralGlbBuilder.buildGroundPlaneGlb())?.let { ground ->
                scene.addEntities(ground.entities)
                loadedAssets.add(ground)
            }

            // Static Instanced City Geometry
            val groupedStatic = listOf(
                CityWorldLayout.intersections,
                CityWorldLayout.roadSegments,
                CityWorldLayout.buildings,
                CityWorldLayout.busStops,
                CityWorldLayout.palmTrees,
                CityWorldLayout.streetLights,
                CityWorldLayout.trafficLights,
                CityWorldLayout.trafficSigns
            ).flatten().groupBy { it.assetPath }

            val totalGroups = groupedStatic.size.coerceAtLeast(1)
            var doneGroups = 0
            for ((path, placements) in groupedStatic) {
                if (isDestroyed) return@launch
                val buf = assetBytes[path]
                if (buf != null) {
                    loadInstancedProps(buf, placements)
                }
                doneGroups++
                onLoadProgress(0.35f + 0.40f * (doneGroups.toFloat() / totalGroups), false)
            }

            // Fuel bay beacons at Petrol Stations
            for (zone in CityWorldLayout.fuelZones) {
                loadSingleProceduralAsset(
                    ProceduralGlbBuilder.buildBeaconCylinderGlb(
                        radius = 3.2f,
                        height = 0.45f,
                        r = 0.08f,
                        g = 0.85f,
                        b = 0.48f,
                        a = 0.45f
                    )
                )?.let { pad ->
                    setEntityTransform(pad.root, zone.x, 0.05f, zone.z, 0f, 1f)
                    scene.addEntities(pad.entities)
                    loadedAssets.add(pad)
                    fuelBeaconAssets.add(zone.x to pad)
                }
            }

            // Mission Checkpoint Beacon
            loadSingleProceduralAsset(
                ProceduralGlbBuilder.buildBeaconCylinderGlb(
                    radius = 3.4f,
                    height = 9.0f,
                    r = 0.0f,
                    g = 0.90f,
                    b = 1.0f,
                    a = 0.42f
                )
            )?.let { beacon ->
                beaconAsset = beacon
                loadedAssets.add(beacon)
                updateBeaconVisibility()
            }

            onLoadProgress(0.82f, false)

            // AI Vehicles
            for (ai in simulation.aiCars) {
                val buf = assetBytes[ai.assetPath]
                if (buf != null) {
                    buf.rewind()
                    loadDynamicGlb(buf)?.let { asset ->
                        scene.addEntities(asset.entities)
                        aiAssets.add(ai to asset)
                        loadedAssets.add(asset)
                    }
                }
            }

            // Animated Pedestrians
            for (ped in simulation.pedestrians) {
                val buf = assetBytes[ped.route.assetPath]
                if (buf != null) {
                    buf.rewind()
                    loadDynamicGlb(buf)?.let { asset ->
                        scene.addEntities(asset.entities)
                        pedestrianAssets.add(ped to asset)
                        loadedAssets.add(asset)
                    }
                }
            }

            // Player Vehicle
            setPlayerVehicle(initialVehicle, assetBytes[initialVehicle.assetPath])

            onLoadProgress(1.0f, true)
            worldLoaded = true
            camInitialized = false
            updateFollowCamera(0.016f)
        }
    }

    fun switchPlayerVehicle(spec: VehicleSpec) {
        if (currentVehicleSpec?.id == spec.id) return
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
            }
            if (!isDestroyed) {
                setPlayerVehicle(spec, buf)
            }
        }
    }

    private fun setPlayerVehicle(spec: VehicleSpec, preloadedBuffer: ByteBuffer?) {
        playerAsset?.let { old ->
            scene.removeEntities(old.entities)
            assetLoader.destroyAsset(old)
            loadedAssets.remove(old)
        }
        playerAsset = null
        playerWheelEntities = emptyList()
        currentVehicleSpec = spec

        val buf = preloadedBuffer ?: runCatching {
            context.assets.open(spec.assetPath).use { s ->
                val bytes = s.readBytes()
                ByteBuffer.allocateDirect(bytes.size).apply {
                    put(bytes)
                    flip()
                }
            }
        }.getOrNull() ?: return

        buf.rewind()
        val asset = loadDynamicGlb(buf) ?: return
        playerAsset = asset
        loadedAssets.add(asset)
        scene.addEntities(asset.entities)

        if (spec.hasAnimatedWheels) {
            val tm = engine.transformManager
            val wheelNames = listOf("Wheel_FL", "Wheel_FR", "Wheel_RL", "Wheel_RR")
            playerWheelEntities = wheelNames.mapNotNull { name ->
                val entity = asset.getFirstEntityByName(name)
                if (entity != 0) {
                    val inst = tm.getInstance(entity)
                    if (inst != 0) {
                        val baseMat = FloatArray(16)
                        tm.getTransform(inst, baseMat)
                        entity to baseMat
                    } else null
                } else null
            }
        }
        syncDynamicEntities(0.016f)
    }

    private fun loadSingleProceduralAsset(buf: ByteBuffer): FilamentAsset? {
        return runCatching {
            val asset = assetLoader.createAsset(buf) ?: return null
            resourceLoader.loadResources(asset)
            asset.releaseSourceData()
            asset
        }.getOrNull()
    }

    private fun loadDynamicGlb(buf: ByteBuffer): FilamentAsset? {
        return runCatching {
            val asset = assetLoader.createAsset(buf) ?: return null
            resourceLoader.loadResources(asset)
            asset.releaseSourceData()
            asset
        }.getOrNull()
    }

    private fun loadInstancedProps(buf: ByteBuffer, placements: List<WorldPropPlacement>) {
        if (placements.isEmpty()) return
        runCatching {
            buf.rewind()
            val instances = arrayOfNulls<FilamentInstance>(placements.size)
            val primary = assetLoader.createInstancedAsset(buf, instances) ?: return
            resourceLoader.loadResources(primary)
            primary.releaseSourceData()
            loadedAssets.add(primary)

            val tm = engine.transformManager
            placements.forEachIndexed { idx, p ->
                val inst = instances[idx] ?: return@forEachIndexed
                val tInst = tm.getInstance(inst.root)
                if (tInst != 0) {
                    val mat = buildTransformMatrix(p.x, p.y, p.z, p.yawDeg, p.scale)
                    tm.setTransform(tInst, mat)
                }
                scene.addEntities(inst.entities)
            }
        }
    }

    private fun syncDynamicEntities(dt: Float) {
        val p = simulation.player
        val spec = currentVehicleSpec

        playerAsset?.let { asset ->
            if (spec != null) {
                setEntityTransform(
                    entity = asset.root,
                    x = p.x,
                    y = spec.modelOffsetY,
                    z = p.z,
                    yawDeg = p.yawDeg + spec.modelYawOffsetDeg,
                    scale = spec.modelScale,
                    rollDeg = p.bodyRollDeg
                )
            }
            if (playerWheelEntities.isNotEmpty()) {
                val tm = engine.transformManager
                val spinDeg = Math.toDegrees(p.wheelSpinRad.toDouble()).toFloat()
                playerWheelEntities.forEachIndexed { index, (entity, baseMat) ->
                    val inst = tm.getInstance(entity)
                    if (inst != 0) {
                        val rotMat = FloatArray(16)
                        val outMat = FloatArray(16)
                        Matrix.setIdentityM(rotMat, 0)
                        if (index < 2) {
                            Matrix.rotateM(rotMat, 0, p.steerVisualDeg, 0f, 1f, 0f)
                        }
                        Matrix.rotateM(rotMat, 0, spinDeg, 1f, 0f, 0f)
                        Matrix.multiplyMM(outMat, 0, baseMat, 0, rotMat, 0)
                        tm.setTransform(inst, outMat)
                    }
                }
            }
        }

        for ((ai, asset) in aiAssets) {
            setEntityTransform(asset.root, ai.x, ai.offsetY, ai.z, ai.yawDeg, ai.scale)
        }

        for ((ped, asset) in pedestrianAssets) {
            setEntityTransform(
                entity = asset.root,
                x = ped.x,
                y = 0.05f,
                z = ped.z,
                yawDeg = ped.yawDeg + ped.route.yawOffsetDeg,
                scale = ped.route.scale
            )
            val animator = asset.instance.animator
            if (animator.animationCount > 0) {
                val walkIdx = findWalkAnimationIndex(animator)
                val dur = animator.getAnimationDuration(walkIdx).coerceAtLeast(0.5f)
                animator.applyAnimation(walkIdx, animClockSec % dur)
                animator.updateBoneMatrices()
            }
        }

        updateBeaconVisibility()
    }

    private fun findWalkAnimationIndex(animator: com.google.android.filament.gltfio.Animator): Int {
        for (i in 0 until animator.animationCount) {
            val name = animator.getAnimationName(i).lowercase()
            if (name.contains("walk")) return i
        }
        return 0
    }

    private fun updateBeaconVisibility() {
        val beacon = beaconAsset ?: return
        val mState = simulation.missionState
        val cp = mState.mission.checkpoints.getOrNull(mState.checkpointIndex)
        if (mState.mission.type == MissionType.FREE_ROAM || cp == null || mState.completed) {
            scene.removeEntities(beacon.entities)
        } else {
            scene.addEntities(beacon.entities)
            val pulse = 1.0f + 0.12f * sin(animClockSec * 4.5f)
            setEntityTransform(beacon.root, cp.x, 0.05f, cp.z, animClockSec * 45f, pulse)
        }
    }

    private fun updateFollowCamera(dt: Float) {
        val p = simulation.player
        val yawRad = Math.toRadians(p.yawDeg.toDouble()).toFloat()
        val fwdX = sin(yawRad)
        val fwdZ = cos(yawRad)

        val targetFov = if (p.isNitroActive) 65.0 else 56.0
        camera.setProjection(targetFov, currentAspect.toDouble(), 0.25, 260.0, Camera.Fov.VERTICAL)

        when (cameraMode) {
            CameraViewMode.CHASE, CameraViewMode.DYNAMIC_FAR -> {
                val dist = if (cameraMode == CameraViewMode.DYNAMIC_FAR) 10.8f else 7.4f
                val height = if (cameraMode == CameraViewMode.DYNAMIC_FAR) 4.4f else 3.0f
                val extraNitroPull = if (p.isNitroActive) 1.2f else 0f
                val desiredX = p.x - fwdX * (dist + extraNitroPull)
                val desiredY = height
                val desiredZ = p.z - fwdZ * (dist + extraNitroPull)

                if (!camInitialized) {
                    camX = desiredX
                    camY = desiredY
                    camZ = desiredZ
                    camInitialized = true
                } else {
                    val alpha = min(1f, 8.5f * dt)
                    camX += (desiredX - camX) * alpha
                    camY += (desiredY - camY) * alpha
                    camZ += (desiredZ - camZ) * alpha
                }

                camera.lookAt(
                    camX.toDouble(), camY.toDouble(), camZ.toDouble(),
                    (p.x + fwdX * 4.5f).toDouble(), 1.1, (p.z + fwdZ * 4.5f).toDouble(),
                    0.0, 1.0, 0.0
                )
            }
            CameraViewMode.HOOD -> {
                val eyeX = p.x + fwdX * 0.65f
                val eyeZ = p.z + fwdZ * 0.65f
                camera.lookAt(
                    eyeX.toDouble(), 1.38, eyeZ.toDouble(),
                    (p.x + fwdX * 14f).toDouble(), 1.15, (p.z + fwdZ * 14f).toDouble(),
                    0.0, 1.0, 0.0
                )
            }
        }
    }

    private fun setEntityTransform(
        entity: Int,
        x: Float,
        y: Float,
        z: Float,
        yawDeg: Float,
        scale: Float,
        rollDeg: Float = 0f
    ) {
        val tm = engine.transformManager
        val inst = tm.getInstance(entity)
        if (inst != 0) {
            tm.setTransform(inst, buildTransformMatrix(x, y, z, yawDeg, scale, rollDeg))
        }
    }

    private fun buildTransformMatrix(
        x: Float,
        y: Float,
        z: Float,
        yawDeg: Float,
        scale: Float,
        rollDeg: Float = 0f
    ): FloatArray {
        val m = FloatArray(16)
        Matrix.setIdentityM(m, 0)
        Matrix.translateM(m, 0, x, y, z)
        Matrix.rotateM(m, 0, yawDeg, 0f, 1f, 0f)
        if (rollDeg != 0f) {
            Matrix.rotateM(m, 0, rollDeg, 0f, 0f, 1f)
        }
        if (scale != 1f) {
            Matrix.scaleM(m, 0, scale, scale, scale)
        }
        return m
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

        loadedAssets.forEach { asset ->
            runCatching {
                scene.removeEntities(asset.entities)
                assetLoader.destroyAsset(asset)
            }
        }
        loadedAssets.clear()
        aiAssets.clear()
        pedestrianAssets.clear()
        fuelBeaconAssets.clear()

        swapChain?.let { engine.destroySwapChain(it) }
        skybox?.let { engine.destroySkybox(it) }
        indirectLight?.let { engine.destroyIndirectLight(it) }
        iblTexture?.let { engine.destroyTexture(it) }
        if (sunLightEntity != 0) engine.destroyEntity(sunLightEntity)
        if (fillLightEntity != 0) engine.destroyEntity(fillLightEntity)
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
