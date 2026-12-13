package com.example.game.rendering

import android.content.Context
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.gltfio.AssetLoader
import com.google.android.filament.gltfio.FilamentAsset
import com.google.android.filament.gltfio.FilamentInstance
import com.google.android.filament.gltfio.ResourceLoader
import com.google.android.filament.gltfio.UbershaderProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer

data class InstancedGlbResult(
    val asset: FilamentAsset,
    val instances: List<FilamentInstance>
)

class GlbAssetLoader(
    private val context: Context,
    private val engine: Engine
) {
    private val materialProvider = UbershaderProvider(engine)
    private val assetLoader = AssetLoader(engine, materialProvider, EntityManager.get())
    private val resourceLoader = ResourceLoader(engine)

    suspend fun readAssetBytesAsync(relativePath: String): Result<ByteBuffer> = withContext(Dispatchers.IO) {
        runCatching {
            context.assets.open(relativePath).use { stream ->
                val bytes = stream.readBytes()
                ByteBuffer.allocateDirect(bytes.size).apply {
                    put(bytes)
                    flip()
                }
            }
        }
    }

    fun createAndUploadAsset(
        buffer: ByteBuffer,
        castShadows: Boolean = false,
        receiveShadows: Boolean = false
    ): Result<FilamentAsset> {
        return runCatching {
            buffer.rewind()
            val asset = assetLoader.createAsset(buffer)
                ?: error("AssetLoader returned null (unsupported glTF extension or invalid GLB).")
            resourceLoader.loadResources(asset)
            asset.releaseSourceData()
            configureShadows(asset.entities, castShadows, receiveShadows)
            asset
        }
    }

    fun createInstancedAsset(
        buffer: ByteBuffer,
        count: Int,
        castShadows: Boolean = false,
        receiveShadows: Boolean = false
    ): Result<InstancedGlbResult> {
        return runCatching {
            require(count > 0) { "Instance count must be > 0" }
            buffer.rewind()
            val instances = arrayOfNulls<FilamentInstance>(count)
            val asset = assetLoader.createInstancedAsset(buffer, instances)
                ?: error("AssetLoader.createInstancedAsset returned null.")
            resourceLoader.loadResources(asset)
            asset.releaseSourceData()
            val validInstances = instances.filterNotNull()
            validInstances.forEach { inst ->
                configureShadows(inst.entities, castShadows, receiveShadows)
            }
            InstancedGlbResult(asset, validInstances)
        }
    }

    fun configureShadows(entities: IntArray, castShadows: Boolean, receiveShadows: Boolean) {
        val rm = engine.renderableManager
        for (entity in entities) {
            val inst = rm.getInstance(entity)
            if (inst != 0) {
                rm.setCastShadows(inst, castShadows)
                rm.setReceiveShadows(inst, receiveShadows)
            }
        }
    }

    fun destroyAsset(asset: FilamentAsset) {
        runCatching { assetLoader.destroyAsset(asset) }
    }

    fun destroy() {
        assetLoader.destroy()
        resourceLoader.destroy()
        materialProvider.destroy()
    }
}
