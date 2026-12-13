package com.example.engine

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.cos
import kotlin.math.sin

/**
 * Generates compact, valid glTF 2.0 binary (.glb) buffers in memory for procedural
 * ground slabs, translucent glowing mission checkpoint beacons, and petrol bay pads.
 */
object ProceduralGlbBuilder {

    fun buildGroundPlaneGlb(halfSize: Float = 85f, y: Float = -0.22f): ByteBuffer {
        val positions = floatArrayOf(
            -halfSize, y, -halfSize,
            halfSize, y, -halfSize,
            halfSize, y, halfSize,
            -halfSize, y, halfSize
        )
        val normals = floatArrayOf(
            0f, 1f, 0f,
            0f, 1f, 0f,
            0f, 1f, 0f,
            0f, 1f, 0f
        )
        val indices = shortArrayOf(0, 2, 1, 0, 3, 2)
        val json = """
            {
              "asset":{"version":"2.0"},
              "scene":0,
              "scenes":[{"nodes":[0]}],
              "nodes":[{"mesh":0}],
              "meshes":[{"primitives":[{"attributes":{"POSITION":0,"NORMAL":1},"indices":2,"material":0}]}],
              "materials":[{
                "pbrMetallicRoughness":{
                  "baseColorFactor":[0.13,0.19,0.17,1.0],
                  "metallicFactor":0.0,
                  "roughnessFactor":0.95
                }
              }],
              "buffers":[{"byteLength":${4 * 3 * 4 + 4 * 3 * 4 + 6 * 2}}],
              "bufferViews":[
                {"buffer":0,"byteOffset":0,"byteLength":48,"target":34962},
                {"buffer":0,"byteOffset":48,"byteLength":48,"target":34962},
                {"buffer":0,"byteOffset":96,"byteLength":12,"target":34963}
              ],
              "accessors":[
                {"bufferView":0,"componentType":5126,"count":4,"type":"VEC3","min":[${-halfSize},$y,${-halfSize}],"max":[$halfSize,$y,$halfSize]},
                {"bufferView":1,"componentType":5126,"count":4,"type":"VEC3"},
                {"bufferView":2,"componentType":5123,"count":6,"type":"SCALAR"}
              ]
            }
        """.trimIndent()

        return packGlb(json, positions, normals, indices)
    }

    fun buildBeaconCylinderGlb(
        radius: Float = 3.0f,
        height: Float = 8.5f,
        r: Float = 0.0f,
        g: Float = 0.9f,
        b: Float = 1.0f,
        a: Float = 0.48f,
        sides: Int = 20
    ): ByteBuffer {
        val posList = ArrayList<Float>()
        val normList = ArrayList<Float>()
        val idxList = ArrayList<Short>()

        for (i in 0..sides) {
            val theta = (i.toFloat() / sides) * (Math.PI * 2.0)
            val nx = cos(theta).toFloat()
            val nz = sin(theta).toFloat()
            val px = nx * radius
            val pz = nz * radius
            // bottom vertex
            posList.add(px); posList.add(0f); posList.add(pz)
            normList.add(nx); normList.add(0f); normList.add(nz)
            // top vertex
            posList.add(px); posList.add(height); posList.add(pz)
            normList.add(nx); normList.add(0f); normList.add(nz)
        }
        for (i in 0 until sides) {
            val b0 = (i * 2).toShort()
            val t0 = (i * 2 + 1).toShort()
            val b1 = ((i + 1) * 2).toShort()
            val t1 = ((i + 1) * 2 + 1).toShort()
            idxList.add(b0); idxList.add(t0); idxList.add(b1)
            idxList.add(b1); idxList.add(t0); idxList.add(t1)
        }

        val positions = posList.toFloatArray()
        val normals = normList.toFloatArray()
        val indices = idxList.toShortArray()

        val posBytes = positions.size * 4
        val normBytes = normals.size * 4
        val idxBytes = indices.size * 2
        val totalBin = posBytes + normBytes + idxBytes
        val vCount = positions.size / 3

        val json = """
            {
              "asset":{"version":"2.0"},
              "scene":0,
              "scenes":[{"nodes":[0]}],
              "nodes":[{"mesh":0}],
              "meshes":[{"primitives":[{"attributes":{"POSITION":0,"NORMAL":1},"indices":2,"material":0}]}],
              "materials":[{
                "alphaMode":"BLEND",
                "doubleSided":true,
                "emissiveFactor":[$r,$g,$b],
                "pbrMetallicRoughness":{
                  "baseColorFactor":[$r,$g,$b,$a],
                  "metallicFactor":0.0,
                  "roughnessFactor":0.4
                }
              }],
              "buffers":[{"byteLength":$totalBin}],
              "bufferViews":[
                {"buffer":0,"byteOffset":0,"byteLength":$posBytes,"target":34962},
                {"buffer":0,"byteOffset":$posBytes,"byteLength":$normBytes,"target":34962},
                {"buffer":0,"byteOffset":${posBytes + normBytes},"byteLength":$idxBytes,"target":34963}
              ],
              "accessors":[
                {"bufferView":0,"componentType":5126,"count":$vCount,"type":"VEC3","min":[${-radius},0.0,${-radius}],"max":[$radius,$height,$radius]},
                {"bufferView":1,"componentType":5126,"count":$vCount,"type":"VEC3"},
                {"bufferView":2,"componentType":5123,"count":${indices.size},"type":"SCALAR"}
              ]
            }
        """.trimIndent()

        return packGlb(json, positions, normals, indices)
    }

    private fun packGlb(
        jsonString: String,
        positions: FloatArray,
        normals: FloatArray,
        indices: ShortArray
    ): ByteBuffer {
        val rawJsonBytes = jsonString.toByteArray(Charsets.UTF_8)
        val jsonPad = (4 - (rawJsonBytes.size % 4)) % 4
        val jsonChunkLen = rawJsonBytes.size + jsonPad

        val rawBinLen = positions.size * 4 + normals.size * 4 + indices.size * 2
        val binPad = (4 - (rawBinLen % 4)) % 4
        val binChunkLen = rawBinLen + binPad

        val totalLen = 12 + 8 + jsonChunkLen + 8 + binChunkLen
        val buf = ByteBuffer.allocateDirect(totalLen).order(ByteOrder.LITTLE_ENDIAN)

        // GLB Header
        buf.putInt(0x46546C67) // "glTF"
        buf.putInt(2)          // version
        buf.putInt(totalLen)

        // JSON Chunk
        buf.putInt(jsonChunkLen)
        buf.putInt(0x4E4F534A) // "JSON"
        buf.put(rawJsonBytes)
        repeat(jsonPad) { buf.put(0x20.toByte()) }

        // BIN Chunk
        buf.putInt(binChunkLen)
        buf.putInt(0x004E4942) // "BIN\0"
        positions.forEach { buf.putFloat(it) }
        normals.forEach { buf.putFloat(it) }
        indices.forEach { buf.putShort(it) }
        repeat(binPad) { buf.put(0.toByte()) }

        buf.flip()
        return buf
    }
}
