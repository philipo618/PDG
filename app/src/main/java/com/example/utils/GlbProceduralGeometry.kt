package com.example.utils

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.cos
import kotlin.math.sin

object GlbProceduralGeometry {

    fun buildDiskPlinthGlb(
        radius: Float = 2.8f,
        height: Float = 0.08f,
        r: Float = 0.0f,
        g: Float = 0.85f,
        b: Float = 1.0f,
        a: Float = 0.28f,
        sides: Int = 36
    ): ByteBuffer = buildBeaconCylinderGlb(
        radius = radius,
        height = height,
        r = r,
        g = g,
        b = b,
        a = a,
        sides = sides,
        includeTopCap = true
    )

    fun buildBeaconCylinderGlb(
        radius: Float = 4.6f,
        height: Float = 2.8f,
        r: Float = 0.0f,
        g: Float = 0.90f,
        b: Float = 1.0f,
        a: Float = 0.34f,
        sides: Int = 28,
        includeTopCap: Boolean = false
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
            posList.add(px); posList.add(0f); posList.add(pz)
            normList.add(nx); normList.add(0f); normList.add(nz)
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

        if (includeTopCap) {
            val centerIdx = (posList.size / 3).toShort()
            posList.add(0f); posList.add(height); posList.add(0f)
            normList.add(0f); normList.add(1f); normList.add(0f)
            val ringStart = (posList.size / 3)
            for (i in 0..sides) {
                val theta = (i.toFloat() / sides) * (Math.PI * 2.0)
                posList.add(cos(theta).toFloat() * radius); posList.add(height); posList.add(sin(theta).toFloat() * radius)
                normList.add(0f); normList.add(1f); normList.add(0f)
            }
            for (i in 0 until sides) {
                idxList.add(centerIdx)
                idxList.add((ringStart + i).toShort())
                idxList.add((ringStart + i + 1).toShort())
            }
        }

        return packGlb(
            positions = posList.toFloatArray(),
            normals = normList.toFloatArray(),
            indices = idxList.toShortArray(),
            minBound = floatArrayOf(-radius, 0f, -radius),
            maxBound = floatArrayOf(radius, height, radius),
            baseColor = floatArrayOf(r, g, b, a),
            emissiveColor = floatArrayOf(r * 0.85f, g * 0.85f, b * 0.85f),
            alphaBlend = true,
            metallic = 0.05f,
            roughness = 0.4f
        )
    }

    fun buildGroundPlaneGlb(
        halfSize: Float = 86f,
        r: Float = 0.16f,
        g: Float = 0.19f,
        b: Float = 0.17f
    ): ByteBuffer {
        val positions = floatArrayOf(
            -halfSize, -0.04f, -halfSize,
            halfSize, -0.04f, -halfSize,
            halfSize, -0.04f, halfSize,
            -halfSize, -0.04f, halfSize
        )
        val normals = floatArrayOf(
            0f, 1f, 0f,
            0f, 1f, 0f,
            0f, 1f, 0f,
            0f, 1f, 0f
        )
        val indices = shortArrayOf(0, 2, 1, 0, 3, 2)
        return packGlb(
            positions = positions,
            normals = normals,
            indices = indices,
            minBound = floatArrayOf(-halfSize, -0.04f, -halfSize),
            maxBound = floatArrayOf(halfSize, -0.04f, halfSize),
            baseColor = floatArrayOf(r, g, b, 1.0f),
            emissiveColor = floatArrayOf(0f, 0f, 0f),
            alphaBlend = false,
            metallic = 0.0f,
            roughness = 0.94f
        )
    }

    private fun packGlb(
        positions: FloatArray,
        normals: FloatArray,
        indices: ShortArray,
        minBound: FloatArray,
        maxBound: FloatArray,
        baseColor: FloatArray,
        emissiveColor: FloatArray,
        alphaBlend: Boolean,
        metallic: Float,
        roughness: Float
    ): ByteBuffer {
        val posBytes = positions.size * 4
        val normBytes = normals.size * 4
        val idxBytes = indices.size * 2
        val totalBin = posBytes + normBytes + idxBytes
        val vCount = positions.size / 3
        val alphaModeLine = if (alphaBlend) "\"alphaMode\":\"BLEND\"," else ""

        val json = """
            {
              "asset":{"version":"2.0"},
              "scene":0,
              "scenes":[{"nodes":[0]}],
              "nodes":[{"mesh":0}],
              "meshes":[{"primitives":[{"attributes":{"POSITION":0,"NORMAL":1},"indices":2,"material":0}]}],
              "materials":[{
                $alphaModeLine
                "doubleSided":true,
                "emissiveFactor":[${emissiveColor[0]},${emissiveColor[1]},${emissiveColor[2]}],
                "pbrMetallicRoughness":{
                  "baseColorFactor":[${baseColor[0]},${baseColor[1]},${baseColor[2]},${baseColor[3]}],
                  "metallicFactor":$metallic,
                  "roughnessFactor":$roughness
                }
              }],
              "buffers":[{"byteLength":$totalBin}],
              "bufferViews":[
                {"buffer":0,"byteOffset":0,"byteLength":$posBytes,"target":34962},
                {"buffer":0,"byteOffset":$posBytes,"byteLength":$normBytes,"target":34962},
                {"buffer":0,"byteOffset":${posBytes + normBytes},"byteLength":$idxBytes,"target":34963}
              ],
              "accessors":[
                {"bufferView":0,"componentType":5126,"count":$vCount,"type":"VEC3","min":[${minBound[0]},${minBound[1]},${minBound[2]}],"max":[${maxBound[0]},${maxBound[1]},${maxBound[2]}]},
                {"bufferView":1,"componentType":5126,"count":$vCount,"type":"VEC3"},
                {"bufferView":2,"componentType":5123,"count":${indices.size},"type":"SCALAR"}
              ]
            }
        """.trimIndent()

        val rawJsonBytes = json.toByteArray(Charsets.UTF_8)
        val jsonPad = (4 - (rawJsonBytes.size % 4)) % 4
        val jsonChunkLen = rawJsonBytes.size + jsonPad
        val rawBinLen = posBytes + normBytes + idxBytes
        val binPad = (4 - (rawBinLen % 4)) % 4
        val binChunkLen = rawBinLen + binPad

        val totalLen = 12 + 8 + jsonChunkLen + 8 + binChunkLen
        val buf = ByteBuffer.allocateDirect(totalLen).order(ByteOrder.LITTLE_ENDIAN)

        buf.putInt(0x46546C67)
        buf.putInt(2)
        buf.putInt(totalLen)
        buf.putInt(jsonChunkLen)
        buf.putInt(0x4E4F534A)
        buf.put(rawJsonBytes)
        repeat(jsonPad) { buf.put(0x20.toByte()) }
        buf.putInt(binChunkLen)
        buf.putInt(0x004E4942)
        positions.forEach { buf.putFloat(it) }
        normals.forEach { buf.putFloat(it) }
        indices.forEach { buf.putShort(it) }
        repeat(binPad) { buf.put(0.toByte()) }
        buf.flip()
        return buf
    }
}
