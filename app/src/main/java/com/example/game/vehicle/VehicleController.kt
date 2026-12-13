package com.example.game.vehicle

import android.opengl.Matrix
import com.example.game.physics.ArcadeVehiclePhysics
import com.example.game.physics.VehiclePhysicsState
import com.example.game.scene.SceneGraphManager
import com.google.android.filament.Engine
import com.google.android.filament.gltfio.FilamentAsset

class VehicleController(
    private var spec: VehicleSpec,
    private val physics: ArcadeVehiclePhysics
) {
    private var wheelEntities: List<Pair<Int, FloatArray>> = emptyList()
    private var steeringWheelEntity: Pair<Int, FloatArray>? = null

    fun updateSpec(newSpec: VehicleSpec) {
        spec = newSpec
        wheelEntities = emptyList()
        steeringWheelEntity = null
    }

    fun bindAsset(engine: Engine, asset: FilamentAsset) {
        if (!spec.hasRiggedWheels) {
            wheelEntities = emptyList()
            steeringWheelEntity = null
            return
        }
        val tm = engine.transformManager
        val names = listOf("Wheel_FL", "Wheel_FR", "Wheel_RL", "Wheel_RR")
        wheelEntities = names.mapNotNull { name ->
            val entity = asset.getFirstEntityByName(name)
            if (entity != 0) {
                val inst = tm.getInstance(entity)
                if (inst != 0) {
                    val base = FloatArray(16)
                    tm.getTransform(inst, base)
                    entity to base
                } else null
            } else null
        }

        val steerEntity = asset.getFirstEntityByName("Steering_Wheel")
        steeringWheelEntity = if (steerEntity != 0) {
            val inst = tm.getInstance(steerEntity)
            if (inst != 0) {
                val base = FloatArray(16)
                tm.getTransform(inst, base)
                steerEntity to base
            } else null
        } else null
    }

    fun syncVisuals(engine: Engine, sceneGraph: SceneGraphManager, asset: FilamentAsset) {
        val st: VehiclePhysicsState = physics.state
        sceneGraph.setTransform(
            entity = asset.root,
            x = st.x,
            y = spec.pivotOffsetY,
            z = st.z,
            yawDeg = st.yawDeg,
            pitchDeg = st.bodyPitchDeg,
            rollDeg = st.bodyRollDeg,
            scale = spec.modelScale
        )

        val tm = engine.transformManager
        if (wheelEntities.isNotEmpty()) {
            val spinDeg = Math.toDegrees(st.wheelSpinRad.toDouble()).toFloat()
            wheelEntities.forEachIndexed { idx, (entity, baseMat) ->
                val inst = tm.getInstance(entity)
                if (inst != 0) {
                    val rot = FloatArray(16)
                    val out = FloatArray(16)
                    Matrix.setIdentityM(rot, 0)
                    if (idx < 2) {
                        Matrix.rotateM(rot, 0, st.steerVisualDeg, 0f, 1f, 0f)
                    }
                    Matrix.rotateM(rot, 0, spinDeg, 1f, 0f, 0f)
                    Matrix.multiplyMM(out, 0, baseMat, 0, rot, 0)
                    tm.setTransform(inst, out)
                }
            }
        }

        steeringWheelEntity?.let { (entity, baseMat) ->
            val inst = tm.getInstance(entity)
            if (inst != 0) {
                val rot = FloatArray(16)
                val out = FloatArray(16)
                Matrix.setIdentityM(rot, 0)
                Matrix.rotateM(rot, 0, -st.steerVisualDeg * 2.2f, 0f, 0f, 1f)
                Matrix.multiplyMM(out, 0, baseMat, 0, rot, 0)
                tm.setTransform(inst, out)
            }
        }
    }
}
