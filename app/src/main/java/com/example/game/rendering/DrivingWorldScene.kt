package com.example.game.rendering

import android.opengl.Matrix
import android.util.Log
import com.example.data.local.GraphicsQuality
import com.example.game.missions.MissionSpec
import com.example.game.missions.MissionType
import com.example.game.physics.VehiclePhysicsState
import com.example.game.scene.SceneGraphManager
import com.example.game.vehicle.VehicleLampPods
import com.example.game.vehicle.VehicleSpec
import com.example.game.world.CityWorldLayout
import com.example.game.world.PedestrianAgentState
import com.example.game.world.TrafficAgentState
import com.example.game.world.TrafficSignalPhase
import com.example.game.world.WorldPropPlacement
import com.example.utils.GlbProceduralGeometry
import com.google.android.filament.Engine
import com.google.android.filament.gltfio.FilamentAsset
import com.google.android.filament.gltfio.FilamentInstance
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.nio.ByteBuffer
import kotlin.math.cos
import kotlin.math.sin

data class MountedPedestrianAsset(
    val agentId: String,
    val asset: FilamentAsset,
    val usedFallback: Boolean
)

class DrivingWorldScene(
    private val loader: GlbAssetLoader,
    private val sceneGraph: SceneGraphManager,
    private val engine: Engine
) {
    companion object {
        private const val TAG = "PDG_WORLD"
    }

    private val singleAssets = mutableListOf<FilamentAsset>()
    private val instancedAssets = mutableListOf<InstancedGlbResult>()
    private val playerAttachments = mutableListOf<FilamentAsset>()
    private val trafficRoofOverlays = mutableMapOf<String, FilamentAsset>()
    private var trafficLightInstancedAsset: FilamentAsset? = null
    private var lastSignalPhase: TrafficSignalPhase? = null

    val tireEffectsPool = TireEffectsPool(loader, sceneGraph)

    var playerAsset: FilamentAsset? = null
        private set

    var playerCharacterAsset: FilamentAsset? = null
        private set

    private var checkpointBeacon: FilamentAsset? = null
    private val trafficAssets = mutableMapOf<String, FilamentAsset>()
    private val pedestrianAssets = mutableListOf<MountedPedestrianAsset>()

    private val failedAssetPaths = mutableSetOf<String>()

    var pedestrianFallbackTriggered: Boolean = false
        private set

    suspend fun mountCityAndActors(
        quality: GraphicsQuality,
        playerSpec: VehicleSpec,
        trafficAgents: List<TrafficAgentState>,
        pedestrians: List<PedestrianAgentState>,
        onPlayerLoaded: (FilamentAsset, List<FilamentAsset>, FilamentAsset?, VehicleLampPods) -> Unit
    ) = coroutineScope {
        val uniquePaths = buildSet {
            add("game/models/04_INTERSECTIONS/road-intersection-4way.glb")
            add("game/models/03_ROADS/road-segment.glb")
            add("game/models/05_BUILDINGS/small-retail-shop-building.glb")
            add("game/models/13_PETROL_STATION/petrol-station.glb")
            add("game/models/08_BUS_STOPS/bus-stop-shelter.glb")
            add("game/models/09_TREES/palm-tree.glb")
            add("game/models/07_STREET_LIGHTS/street-light.glb")
            add("game/models/06_TRAFFIC_LIGHTS/traffic-light.glb")
            add("game/models/14_ROAD_SIGNS/traffic-sign-set.glb")
            add("game/models/02_CHARACTERS/casual-man.glb")
            add(playerSpec.assetRelativePath)
            trafficAgents.forEach { add(it.assetPath) }
            pedestrians.forEach {
                add(it.route.relativePath)
                add(it.route.fallbackPath)
            }
        }

        val buffersDeferred = uniquePaths.associateWith { path ->
            async { loader.readAssetBytesAsync(path).getOrNull() }
        }
        val buffers: Map<String, ByteBuffer> = buffersDeferred.mapValuesNotNull { (_, d) -> d.await() }

        // 1. Matte Tanzanian ground slab
        loader.createAndUploadAsset(
            GlbProceduralGeometry.buildGroundPlaneGlb(),
            castShadows = false,
            receiveShadows = true,
            debugName = "ground_plane"
        ).getOrNull()?.let { ground ->
            singleAssets.add(ground)
            sceneGraph.attachAsset(ground)
        }

        // 2. Modular roads & intersections
        mountPropGroup(CityWorldLayout.intersections, buffers, castShadows = false, receiveShadows = true, quality = quality)
        mountPropGroup(CityWorldLayout.roadSegments, buffers, castShadows = false, receiveShadows = true, quality = quality)

        // 3. Buildings, petrol stations, bus stops, palm trees, street/traffic lights & isolated road signs
        val buildingCast = quality != GraphicsQuality.LOW
        mountPropGroup(CityWorldLayout.buildings, buffers, castShadows = buildingCast, receiveShadows = true, quality = quality)
        mountPropGroup(CityWorldLayout.busStops, buffers, castShadows = buildingCast, receiveShadows = true, quality = quality)
        mountPropGroup(CityWorldLayout.palmTrees, buffers, castShadows = buildingCast, receiveShadows = false, quality = quality)
        mountPropGroup(CityWorldLayout.streetLights, buffers, castShadows = false, receiveShadows = false, quality = quality)
        trafficLightInstancedAsset = mountPropGroup(
            CityWorldLayout.trafficLights,
            buffers,
            castShadows = false,
            receiveShadows = false,
            quality = quality
        )
        if (quality != GraphicsQuality.LOW) {
            mountIsolatedTrafficSigns(CityWorldLayout.trafficSigns, buffers)
        }

        // 3b. Perimeter concrete Jersey barriers around the district bounds
        mountPerimeterBarriers()

        // 4. Emerald Petrol Refuel & Repair Bay pads
        CityWorldLayout.fuelZones.forEachIndexed { idx, zone ->
            loader.createAndUploadAsset(
                GlbProceduralGeometry.buildBeaconCylinderGlb(
                    radius = zone.radius * 0.65f,
                    height = 0.22f,
                    r = 0.06f,
                    g = 0.85f,
                    b = 0.50f,
                    a = 0.36f,
                    includeTopCap = true
                ),
                debugName = "fuel_pad_$idx"
            ).getOrNull()?.let { pad ->
                singleAssets.add(pad)
                sceneGraph.attachAsset(pad)
                sceneGraph.setTransform(pad.root, zone.x, 0.03f, zone.z)
            }
        }

        // 5. Glowing Cyan Checkpoint Beacon
        loader.createAndUploadAsset(
            GlbProceduralGeometry.buildBeaconCylinderGlb(
                radius = 4.4f,
                height = 3.2f,
                r = 0.0f,
                g = 0.90f,
                b = 1.0f,
                a = 0.32f,
                includeTopCap = false
            ),
            debugName = "checkpoint_beacon"
        ).getOrNull()?.let { beacon ->
            checkpointBeacon = beacon
            sceneGraph.attachAsset(beacon)
            sceneGraph.setTransform(beacon.root, 0f, -30f, 0f)
        }

        // 6. Pooled skid marks & tire/dust/damage smoke
        tireEffectsPool.initPool()

        // 7. Player Vehicle + procedural wheel rims / Daladala overlay / dynamic lamp pods
        buffers[playerSpec.assetRelativePath]?.let { buf ->
            loader.createAndUploadAsset(
                buf,
                castShadows = true,
                receiveShadows = true,
                debugName = playerSpec.id
            ).getOrNull()?.let { asset ->
                playerAsset = asset
                sceneGraph.attachAsset(asset)
                val (wheels, roofSign, lamps) = buildPlayerVehicleAttachments(playerSpec)
                onPlayerLoaded(asset, wheels, roofSign, lamps)
            }
        }

        // 8. Player On-Foot Character (casual-man.glb parked off-stage until Exit pressed)
        buffers["game/models/02_CHARACTERS/casual-man.glb"]?.let { buf ->
            loader.createAndUploadAsset(
                buf,
                castShadows = buildingCast,
                receiveShadows = false,
                debugName = "player_character"
            ).getOrNull()?.let { charAsset ->
                playerCharacterAsset = charAsset
                sceneGraph.attachAsset(charAsset)
                sceneGraph.setTransform(charAsset.root, 0f, -40f, 0f)
            }
        }

        // 9. AI Traffic Vehicles (+ varied PBR colors & Daladala roof route board)
        trafficAgents.forEach { agent ->
            buffers[agent.assetPath]?.let { buf ->
                loader.createAndUploadAsset(
                    buf,
                    castShadows = buildingCast,
                    receiveShadows = true,
                    debugName = agent.id
                ).getOrNull()?.let { asset ->
                    trafficAssets[agent.id] = asset
                    sceneGraph.attachAsset(asset)
                    sceneGraph.setTransform(asset.root, agent.x, agent.y, agent.z, agent.yawDeg, scale = agent.scale)
                    VehicleMaterialStyler.applyAiTrafficVariation(asset, agent.id)

                    if (agent.assetPath.contains("angkot-minivan")) {
                        loader.createAndUploadAsset(
                            GlbProceduralGeometry.buildDaladalaSignboardGlb(),
                            debugName = "${agent.id}_daladala_sign"
                        ).getOrNull()?.let { roofSign ->
                            trafficRoofOverlays[agent.id] = roofSign
                            sceneGraph.attachAsset(roofSign)
                        }
                    }
                }
            }
        }

        // 10. Sidewalk Pedestrians
        pedestrians.forEach { ped ->
            var usedFallback = false
            var pedAsset: FilamentAsset? = null

            if (!failedAssetPaths.contains(ped.route.relativePath)) {
                pedAsset = buffers[ped.route.relativePath]?.let { buf ->
                    loader.createAndUploadAsset(
                        buf,
                        castShadows = false,
                        receiveShadows = false,
                        debugName = ped.route.relativePath
                    ).getOrNull()
                }
                if (pedAsset == null) {
                    failedAssetPaths.add(ped.route.relativePath)
                    Log.w(
                        TAG,
                        "Pedestrian GLB failed decoder (${ped.route.relativePath}); caching failure & falling back to ${ped.route.fallbackPath}"
                    )
                }
            }

            if (pedAsset == null) {
                usedFallback = true
                pedestrianFallbackTriggered = true
                pedAsset = buffers[ped.route.fallbackPath]?.let { fbBuf ->
                    loader.createAndUploadAsset(
                        fbBuf,
                        castShadows = false,
                        receiveShadows = false,
                        debugName = "${ped.id}_fallback"
                    ).getOrNull()
                }
            }

            if (pedAsset != null) {
                pedestrianAssets.add(MountedPedestrianAsset(ped.id, pedAsset, usedFallback))
                sceneGraph.attachAsset(pedAsset)
                sceneGraph.setTransform(pedAsset.root, ped.x, 0.05f, ped.z + ped.avoidShiftZ, ped.yawDeg, scale = ped.route.scale)
            }
        }
    }

    private fun mountPerimeterBarriers() {
        val placements = CityWorldLayout.perimeterBarriers
        if (placements.isEmpty()) return
        val barrierBuf = GlbProceduralGeometry.buildConcreteBarrierGlb()
        loader.createInstancedAsset(
            buffer = barrierBuf,
            count = placements.size,
            castShadows = false,
            receiveShadows = true,
            debugName = "perimeter_barriers"
        ).getOrNull()?.let { result ->
            instancedAssets.add(result)
            sceneGraph.attachInstancedAsset(result.asset, result.instances)
            result.instances.forEachIndexed { idx, inst ->
                val p = placements[idx]
                sceneGraph.setTransform(inst.root, p.x, 0f, p.z, yawDeg = p.yawDeg, scale = 1f)
            }
        }
    }

    private fun buildPlayerVehicleAttachments(
        spec: VehicleSpec
    ): Triple<List<FilamentAsset>, FilamentAsset?, VehicleLampPods> {
        playerAttachments.forEach {
            sceneGraph.detachAsset(it)
            loader.destroyAsset(it)
        }
        playerAttachments.clear()

        val wheels = if (!spec.hasRiggedWheels && spec.measuredWheelLayout != null) {
            val layout = spec.measuredWheelLayout
            val wheelBuf = GlbProceduralGeometry.buildWheelDiscGlb(
                radius = layout.wheelRadius,
                width = layout.wheelThickness
            )
            (0 until 4).mapNotNull { idx ->
                loader.createAndUploadAsset(wheelBuf, castShadows = false, receiveShadows = false, debugName = "wheel_cap_$idx")
                    .getOrNull()?.also {
                        playerAttachments.add(it)
                        sceneGraph.attachAsset(it)
                    }
            }
        } else emptyList()

        val roofSign = if (spec.isDaladalaLivery) {
            loader.createAndUploadAsset(
                GlbProceduralGeometry.buildDaladalaSignboardGlb(),
                castShadows = false,
                receiveShadows = false,
                debugName = "player_daladala_sign"
            ).getOrNull()?.also {
                playerAttachments.add(it)
                sceneGraph.attachAsset(it)
            }
        } else null

        fun attachPod(name: String, r: Float, g: Float, b: Float, hw: Float = 0.13f, hh: Float = 0.055f): FilamentAsset? {
            return loader.createAndUploadAsset(
                GlbProceduralGeometry.buildLampPodGlb(halfW = hw, halfH = hh, halfD = 0.05f, r = r, g = g, b = b, emissiveScale = 2.0f),
                castShadows = false,
                receiveShadows = false,
                debugName = name
            ).getOrNull()?.also {
                playerAttachments.add(it)
                sceneGraph.attachAsset(it)
                sceneGraph.setTransform(it.root, 0f, -45f, 0f)
            }
        }

        val lamps = VehicleLampPods(
            headLeft = attachPod("head_L", 1.0f, 0.96f, 0.86f, hw = 0.14f, hh = 0.06f),
            headRight = attachPod("head_R", 1.0f, 0.96f, 0.86f, hw = 0.14f, hh = 0.06f),
            brakeLeft = attachPod("brake_L", 0.98f, 0.10f, 0.10f, hw = 0.13f, hh = 0.055f),
            brakeRight = attachPod("brake_R", 0.98f, 0.10f, 0.10f, hw = 0.13f, hh = 0.055f),
            reverseLamp = attachPod("rev_L", 0.95f, 0.97f, 1.0f, hw = 0.10f, hh = 0.045f),
            indicatorLeft = attachPod("ind_L", 1.0f, 0.65f, 0.05f, hw = 0.09f, hh = 0.05f),
            indicatorRight = attachPod("ind_R", 1.0f, 0.65f, 0.05f, hw = 0.09f, hh = 0.05f)
        )

        return Triple(wheels, roofSign, lamps)
    }

    fun updateDynamicActors(
        dt: Float,
        mission: MissionSpec,
        checkpointIndex: Int,
        beaconSpinDeg: Float,
        trafficAgents: List<TrafficAgentState>,
        pedestrians: List<PedestrianAgentState>,
        playerState: VehiclePhysicsState,
        playerSpec: VehicleSpec,
        signalPhase: TrafficSignalPhase
    ) {
        if (lastSignalPhase != signalPhase) {
            lastSignalPhase = signalPhase
            trafficLightInstancedAsset?.let { asset ->
                VehicleMaterialStyler.updateTrafficSignalLens(asset, signalPhase)
            }
        }

        tireEffectsPool.update(dt, playerState, playerSpec)

        checkpointBeacon?.let { beacon ->
            val cp = mission.checkpoints.getOrNull(checkpointIndex)
            if (mission.type == MissionType.FREE_ROAM || cp == null) {
                sceneGraph.setTransform(beacon.root, 0f, -40f, 0f)
            } else {
                sceneGraph.setTransform(beacon.root, cp.x, 0.04f, cp.z, yawDeg = beaconSpinDeg)
            }
        }

        playerCharacterAsset?.let { charAsset ->
            if (!playerState.isOnFoot) {
                sceneGraph.setTransform(charAsset.root, 0f, -40f, 0f)
            } else {
                sceneGraph.setTransform(
                    entity = charAsset.root,
                    x = playerState.charX,
                    y = 0.05f,
                    z = playerState.charZ,
                    yawDeg = playerState.charYawDeg,
                    scale = 1.0f
                )
                val animator = charAsset.instance.animator
                if (animator.animationCount > 0) {
                    val targetClip = when {
                        playerState.charSpeedMs > 3.0f -> "run"
                        playerState.charSpeedMs > 0.25f -> "walk"
                        else -> "idle"
                    }
                    val animIdx = (0 until animator.animationCount).firstOrNull { idx ->
                        animator.getAnimationName(idx).contains(targetClip, ignoreCase = true)
                    } ?: 0
                    val dur = animator.getAnimationDuration(animIdx).coerceAtLeast(0.5f)
                    animator.applyAnimation(animIdx, playerState.charAnimTimeSec % dur)
                    animator.updateBoneMatrices()
                }
            }
        }

        for (agent in trafficAgents) {
            trafficAssets[agent.id]?.let { asset ->
                sceneGraph.setTransform(
                    entity = asset.root,
                    x = agent.x,
                    y = agent.y,
                    z = agent.z,
                    yawDeg = agent.yawDeg,
                    scale = agent.scale
                )
            }
            trafficRoofOverlays[agent.id]?.let { roof ->
                val yawRad = Math.toRadians(agent.yawDeg.toDouble()).toFloat()
                val fwd = 0.48f * agent.scale
                sceneGraph.setTransform(
                    entity = roof.root,
                    x = agent.x + sin(yawRad) * fwd,
                    y = agent.y + 0.49f * agent.scale,
                    z = agent.z + cos(yawRad) * fwd,
                    yawDeg = agent.yawDeg,
                    scale = agent.scale
                )
            }
        }

        for (ped in pedestrians) {
            val mounted = pedestrianAssets.firstOrNull { it.agentId == ped.id } ?: continue
            sceneGraph.setTransform(
                entity = mounted.asset.root,
                x = ped.x,
                y = 0.05f,
                z = (ped.z + ped.avoidShiftZ).coerceIn(-CityWorldLayout.WORLD_LIMIT, CityWorldLayout.WORLD_LIMIT),
                yawDeg = ped.yawDeg,
                scale = ped.route.scale
            )
            val animator = mounted.asset.instance.animator
            if (animator.animationCount > 0) {
                val walkIdx = (0 until animator.animationCount).firstOrNull { idx ->
                    animator.getAnimationName(idx).contains("walk", ignoreCase = true)
                } ?: 0
                val dur = animator.getAnimationDuration(walkIdx).coerceAtLeast(0.6f)
                animator.applyAnimation(walkIdx, ped.animTimeSec % dur)
                animator.updateBoneMatrices()
            }
        }
    }

    private fun mountIsolatedTrafficSigns(
        signs: List<WorldPropPlacement>,
        buffers: Map<String, ByteBuffer>
    ) {
        val buf = buffers["game/models/14_ROAD_SIGNS/traffic-sign-set.glb"] ?: return
        val result = loader.createInstancedAsset(
            buffer = buf,
            count = signs.size,
            castShadows = false,
            receiveShadows = false,
            debugName = "traffic_signs"
        ).getOrNull() ?: return

        instancedAssets.add(result)
        sceneGraph.attachInstancedAsset(result.asset, result.instances)
        val tm = engine.transformManager

        result.instances.forEachIndexed { idx, instance ->
            val p = signs[idx]
            sceneGraph.setTransform(
                entity = instance.root,
                x = p.x,
                y = p.y,
                z = p.z,
                yawDeg = p.yawDeg,
                scale = p.scale
            )
            val keepPrefix = p.signNodePrefix
            if (keepPrefix != null) {
                hideAndCenterSignNodes(result.asset, instance, keepPrefix, p.signLocalOffsetX, tm)
            }
        }
    }

    private fun hideAndCenterSignNodes(
        asset: FilamentAsset,
        instance: FilamentInstance,
        keepPrefix: String,
        offsetX: Float,
        tm: com.google.android.filament.TransformManager
    ) {
        val entities = instance.entities
        for (entity in entities) {
            val name = asset.getName(entity) ?: continue
            if (!name.startsWith("traffic-sign-set_")) continue
            val inst = tm.getInstance(entity)
            if (inst == 0) continue

            val matches = name.startsWith("traffic-sign-set_${keepPrefix}")
            val m = FloatArray(16)
            Matrix.setIdentityM(m, 0)
            if (matches) {
                Matrix.translateM(m, 0, offsetX, 0f, 0f)
            } else {
                Matrix.scaleM(m, 0, 0f, 0f, 0f)
            }
            tm.setTransform(inst, m)
        }
    }

    private fun mountPropGroup(
        placements: List<WorldPropPlacement>,
        buffers: Map<String, ByteBuffer>,
        castShadows: Boolean,
        receiveShadows: Boolean,
        quality: GraphicsQuality
    ): FilamentAsset? {
        var firstMounted: FilamentAsset? = null
        placements.groupBy { it.relativePath }.forEach { (path, group) ->
            val buf = buffers[path] ?: return@forEach
            val activePlacements = if (quality == GraphicsQuality.LOW) {
                group.filterNot { it.isLowDetailOptional }
            } else {
                group
            }
            if (activePlacements.isEmpty()) return@forEach

            loader.createInstancedAsset(
                buffer = buf,
                count = activePlacements.size,
                castShadows = castShadows,
                receiveShadows = receiveShadows,
                debugName = path
            ).getOrNull()?.let { result ->
                instancedAssets.add(result)
                if (firstMounted == null) firstMounted = result.asset
                sceneGraph.attachInstancedAsset(result.asset, result.instances)
                result.instances.forEachIndexed { idx, instance ->
                    val p = activePlacements[idx]
                    sceneGraph.setTransform(
                        entity = instance.root,
                        x = p.x,
                        y = p.y,
                        z = p.z,
                        yawDeg = p.yawDeg,
                        scale = p.scale
                    )
                }
            }
        }
        return firstMounted
    }

    fun release() {
        tireEffectsPool.release()

        checkpointBeacon?.let {
            sceneGraph.detachAsset(it)
            loader.destroyAsset(it)
        }
        checkpointBeacon = null

        playerAttachments.forEach {
            sceneGraph.detachAsset(it)
            loader.destroyAsset(it)
        }
        playerAttachments.clear()

        playerAsset?.let {
            sceneGraph.detachAsset(it)
            loader.destroyAsset(it)
        }
        playerAsset = null

        playerCharacterAsset?.let {
            sceneGraph.detachAsset(it)
            loader.destroyAsset(it)
        }
        playerCharacterAsset = null

        trafficRoofOverlays.values.forEach {
            sceneGraph.detachAsset(it)
            loader.destroyAsset(it)
        }
        trafficRoofOverlays.clear()

        trafficAssets.values.forEach {
            sceneGraph.detachAsset(it)
            loader.destroyAsset(it)
        }
        trafficAssets.clear()

        pedestrianAssets.forEach {
            sceneGraph.detachAsset(it.asset)
            loader.destroyAsset(it.asset)
        }
        pedestrianAssets.clear()

        instancedAssets.forEach {
            sceneGraph.detachInstancedAsset(it.asset, it.instances)
            loader.destroyAsset(it.asset)
        }
        instancedAssets.clear()

        singleAssets.forEach {
            sceneGraph.detachAsset(it)
            loader.destroyAsset(it)
        }
        singleAssets.clear()
        trafficLightInstancedAsset = null
    }
}

private inline fun <K, V, R : Any> Map<K, V>.mapValuesNotNull(transform: (Map.Entry<K, V>) -> R?): Map<K, R> {
    val out = LinkedHashMap<K, R>()
    for (entry in this) {
        val v = transform(entry)
        if (v != null) out[entry.key] = v
    }
    return out
}
