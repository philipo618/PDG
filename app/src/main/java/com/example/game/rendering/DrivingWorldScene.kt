package com.example.game.rendering

import com.example.data.local.GraphicsQuality
import com.example.game.missions.MissionSpec
import com.example.game.missions.MissionType
import com.example.game.scene.SceneGraphManager
import com.example.game.vehicle.VehicleSpec
import com.example.game.world.CityWorldLayout
import com.example.game.world.PedestrianAgentState
import com.example.game.world.TrafficAgentState
import com.example.game.world.WorldPropPlacement
import com.example.utils.GlbProceduralGeometry
import com.google.android.filament.gltfio.FilamentAsset
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.nio.ByteBuffer

data class MountedPedestrianAsset(
    val agentId: String,
    val asset: FilamentAsset,
    val usedFallback: Boolean
)

class DrivingWorldScene(
    private val loader: GlbAssetLoader,
    private val sceneGraph: SceneGraphManager
) {
    private val singleAssets = mutableListOf<FilamentAsset>()
    private val instancedAssets = mutableListOf<InstancedGlbResult>()
    private val optionalInstancedResults = mutableListOf<Pair<InstancedGlbResult, List<WorldPropPlacement>>>()

    var playerAsset: FilamentAsset? = null
        private set

    private var checkpointBeacon: FilamentAsset? = null
    private val trafficAssets = mutableMapOf<String, FilamentAsset>()
    private val pedestrianAssets = mutableListOf<MountedPedestrianAsset>()

    var pedestrianFallbackTriggered: Boolean = false
        private set

    suspend fun mountCityAndActors(
        quality: GraphicsQuality,
        playerSpec: VehicleSpec,
        trafficAgents: List<TrafficAgentState>,
        pedestrians: List<PedestrianAgentState>,
        onPlayerLoaded: (FilamentAsset) -> Unit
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
            receiveShadows = true
        ).getOrNull()?.let { ground ->
            singleAssets.add(ground)
            sceneGraph.attachAsset(ground)
        }

        // 2. Modular roads & intersections (receive shadows)
        mountPropGroup(CityWorldLayout.intersections, buffers, castShadows = false, receiveShadows = true, quality = quality)
        mountPropGroup(CityWorldLayout.roadSegments, buffers, castShadows = false, receiveShadows = true, quality = quality)

        // 3. Buildings, petrol stations, bus stops, palm trees, street/traffic lights & signs
        val buildingCast = quality != GraphicsQuality.LOW
        mountPropGroup(CityWorldLayout.buildings, buffers, castShadows = buildingCast, receiveShadows = true, quality = quality)
        mountPropGroup(CityWorldLayout.busStops, buffers, castShadows = buildingCast, receiveShadows = true, quality = quality)
        mountPropGroup(CityWorldLayout.palmTrees, buffers, castShadows = buildingCast, receiveShadows = false, quality = quality)
        mountPropGroup(CityWorldLayout.streetLights, buffers, castShadows = false, receiveShadows = false, quality = quality)
        mountPropGroup(CityWorldLayout.trafficLights, buffers, castShadows = false, receiveShadows = false, quality = quality)
        if (quality != GraphicsQuality.LOW) {
            mountPropGroup(CityWorldLayout.trafficSigns, buffers, castShadows = false, receiveShadows = false, quality = quality)
        }

        // 4. Emerald Petrol Refuel Bay pads
        CityWorldLayout.fuelZones.forEach { zone ->
            loader.createAndUploadAsset(
                GlbProceduralGeometry.buildBeaconCylinderGlb(
                    radius = zone.radius * 0.65f,
                    height = 0.22f,
                    r = 0.06f,
                    g = 0.85f,
                    b = 0.50f,
                    a = 0.36f,
                    includeTopCap = true
                )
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
            )
        ).getOrNull()?.let { beacon ->
            checkpointBeacon = beacon
            sceneGraph.attachAsset(beacon)
            sceneGraph.setTransform(beacon.root, 0f, -30f, 0f)
        }

        // 6. Player Vehicle
        buffers[playerSpec.assetRelativePath]?.let { buf ->
            loader.createAndUploadAsset(buf, castShadows = true, receiveShadows = true).getOrNull()?.let { asset ->
                playerAsset = asset
                sceneGraph.attachAsset(asset)
                onPlayerLoaded(asset)
            }
        }

        // 7. AI Traffic Vehicles
        trafficAgents.forEach { agent ->
            buffers[agent.assetPath]?.let { buf ->
                loader.createAndUploadAsset(buf, castShadows = buildingCast, receiveShadows = true).getOrNull()?.let { asset ->
                    trafficAssets[agent.id] = asset
                    sceneGraph.attachAsset(asset)
                    sceneGraph.setTransform(asset.root, agent.x, agent.y, agent.z, agent.yawDeg, scale = agent.scale)
                }
            }
        }

        // 8. Sidewalk Pedestrians (with explicit fallback for meshopt/ktx2 compressed casual-walker.glb)
        pedestrians.forEach { ped ->
            var usedFallback = false
            var pedAsset = buffers[ped.route.relativePath]?.let { buf ->
                loader.createAndUploadAsset(buf, castShadows = false, receiveShadows = false).getOrNull()
            }
            if (pedAsset == null) {
                usedFallback = true
                pedestrianFallbackTriggered = true
                pedAsset = buffers[ped.route.fallbackPath]?.let { fbBuf ->
                    loader.createAndUploadAsset(fbBuf, castShadows = false, receiveShadows = false).getOrNull()
                }
            }
            if (pedAsset != null) {
                pedestrianAssets.add(MountedPedestrianAsset(ped.id, pedAsset, usedFallback))
                sceneGraph.attachAsset(pedAsset)
                sceneGraph.setTransform(pedAsset.root, ped.x, 0.05f, ped.z, ped.yawDeg, scale = ped.route.scale)
            }
        }
    }

    suspend fun swapPlayerVehicle(
        newSpec: VehicleSpec,
        onLoaded: (FilamentAsset) -> Unit
    ) {
        val buf = loader.readAssetBytesAsync(newSpec.assetRelativePath).getOrNull() ?: return
        playerAsset?.let { prev ->
            sceneGraph.detachAsset(prev)
            loader.destroyAsset(prev)
        }
        playerAsset = null
        loader.createAndUploadAsset(buf, castShadows = true, receiveShadows = true).getOrNull()?.let { asset ->
            playerAsset = asset
            sceneGraph.attachAsset(asset)
            onLoaded(asset)
        }
    }

    fun updateDynamicActors(
        mission: MissionSpec,
        checkpointIndex: Int,
        beaconSpinDeg: Float,
        trafficAgents: List<TrafficAgentState>,
        pedestrians: List<PedestrianAgentState>
    ) {
        checkpointBeacon?.let { beacon ->
            val cp = mission.checkpoints.getOrNull(checkpointIndex)
            if (mission.type == MissionType.FREE_ROAM || cp == null) {
                sceneGraph.setTransform(beacon.root, 0f, -40f, 0f)
            } else {
                sceneGraph.setTransform(beacon.root, cp.x, 0.04f, cp.z, yawDeg = beaconSpinDeg)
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
        }

        for (ped in pedestrians) {
            val mounted = pedestrianAssets.firstOrNull { it.agentId == ped.id } ?: continue
            sceneGraph.setTransform(
                entity = mounted.asset.root,
                x = ped.x,
                y = 0.05f,
                z = ped.z,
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

    private fun mountPropGroup(
        placements: List<WorldPropPlacement>,
        buffers: Map<String, ByteBuffer>,
        castShadows: Boolean,
        receiveShadows: Boolean,
        quality: GraphicsQuality
    ) {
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
                receiveShadows = receiveShadows
            ).getOrNull()?.let { result ->
                instancedAssets.add(result)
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
    }

    fun release() {
        checkpointBeacon?.let {
            sceneGraph.detachAsset(it)
            loader.destroyAsset(it)
        }
        checkpointBeacon = null

        playerAsset?.let {
            sceneGraph.detachAsset(it)
            loader.destroyAsset(it)
        }
        playerAsset = null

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
        optionalInstancedResults.clear()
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
