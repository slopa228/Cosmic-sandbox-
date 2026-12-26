package com.example.engine

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class MeshBuffer(
    val vertexBuffer: FloatBuffer,
    val normalBuffer: FloatBuffer,
    val texCoordBuffer: FloatBuffer,
    val indexBuffer: ShortBuffer,
    val indexCount: Int
)

object GlGeometry {

    fun createFloatBuffer(data: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(data)
                position(0)
            }

    fun createShortBuffer(data: ShortArray): ShortBuffer =
        ByteBuffer.allocateDirect(data.size * 2)
            .order(ByteOrder.nativeOrder())
            .asShortBuffer()
            .apply {
                put(data)
                position(0)
            }

    fun buildSphere(stacks: Int, slices: Int, radius: Float = 1f): MeshBuffer {
        val verts = ArrayList<Float>((stacks + 1) * (slices + 1) * 3)
        val norms = ArrayList<Float>((stacks + 1) * (slices + 1) * 3)
        val uvs = ArrayList<Float>((stacks + 1) * (slices + 1) * 2)
        val indices = ArrayList<Short>(stacks * slices * 6)

        for (i in 0..stacks) {
            val v = i.toFloat() / stacks
            val phi = v * PI.toFloat()
            val y = cos(phi)
            val sinPhi = sin(phi)
            for (j in 0..slices) {
                val u = j.toFloat() / slices
                val theta = u * 2f * PI.toFloat()
                val x = sinPhi * cos(theta)
                val z = sinPhi * sin(theta)
                verts.add(x * radius)
                verts.add(y * radius)
                verts.add(z * radius)
                norms.add(x)
                norms.add(y)
                norms.add(z)
                uvs.add(u)
                uvs.add(v)
            }
        }

        val stride = slices + 1
        for (i in 0 until stacks) {
            for (j in 0 until slices) {
                val a = (i * stride + j).toShort()
                val b = ((i + 1) * stride + j).toShort()
                val c = ((i + 1) * stride + j + 1).toShort()
                val d = (i * stride + j + 1).toShort()
                indices.add(a); indices.add(b); indices.add(d)
                indices.add(b); indices.add(c); indices.add(d)
            }
        }

        return MeshBuffer(
            vertexBuffer = createFloatBuffer(verts.toFloatArray()),
            normalBuffer = createFloatBuffer(norms.toFloatArray()),
            texCoordBuffer = createFloatBuffer(uvs.toFloatArray()),
            indexBuffer = createShortBuffer(indices.toShortArray()),
            indexCount = indices.size
        )
    }

    fun buildRing(innerRadius: Float, outerRadius: Float, segments: Int = 72): MeshBuffer {
        val verts = FloatArray((segments + 1) * 2 * 3)
        val norms = FloatArray((segments + 1) * 2 * 3)
        val uvs = FloatArray((segments + 1) * 2 * 2)
        val indices = ShortArray(segments * 6)
        var vi = 0; var ti = 0; var ii = 0
        for (i in 0..segments) {
            val angle = (i.toFloat() / segments) * 2f * PI.toFloat()
            val ca = cos(angle)
            val sa = sin(angle)

            verts[vi] = ca * innerRadius; verts[vi + 1] = 0f; verts[vi + 2] = sa * innerRadius
            norms[vi] = 0f; norms[vi + 1] = 1f; norms[vi + 2] = 0f
            uvs[ti] = 0f; uvs[ti + 1] = i.toFloat() / segments
            vi += 3; ti += 2

            verts[vi] = ca * outerRadius; verts[vi + 1] = 0f; verts[vi + 2] = sa * outerRadius
            norms[vi] = 0f; norms[vi + 1] = 1f; norms[vi + 2] = 0f
            uvs[ti] = 1f; uvs[ti + 1] = i.toFloat() / segments
            vi += 3; ti += 2
        }
        for (i in 0 until segments) {
            val base = (i * 2).toShort()
            indices[ii++] = base
            indices[ii++] = (base + 1).toShort()
            indices[ii++] = (base + 2).toShort()
            indices[ii++] = (base + 1).toShort()
            indices[ii++] = (base + 3).toShort()
            indices[ii++] = (base + 2).toShort()
        }
        return MeshBuffer(
            vertexBuffer = createFloatBuffer(verts),
            normalBuffer = createFloatBuffer(norms),
            texCoordBuffer = createFloatBuffer(uvs),
            indexBuffer = createShortBuffer(indices),
            indexCount = indices.size
        )
    }

    /** Low-poly faceted asteroid/shard mesh reused for projectiles and planet fragments. */
    fun buildRockShard(): MeshBuffer {
        val verts = floatArrayOf(
            0f, 1.0f, 0.1f,
            0.9f, 0.2f, 0.3f,
            0.2f, 0.15f, 0.95f,
            -0.85f, 0.25f, 0.25f,
            -0.25f, 0.2f, -0.9f,
            0.75f, -0.35f, -0.5f,
            0.0f, -0.95f, -0.15f,
            -0.7f, -0.35f, -0.45f
        )
        val norms = FloatArray(verts.size)
        for (i in verts.indices step 3) {
            val len = sqrt(verts[i] * verts[i] + verts[i + 1] * verts[i + 1] + verts[i + 2] * verts[i + 2]).coerceAtLeast(0.001f)
            norms[i] = verts[i] / len
            norms[i + 1] = verts[i + 1] / len
            norms[i + 2] = verts[i + 2] / len
        }
        val uvs = FloatArray(16) { 0.5f }
        val indices = shortArrayOf(
            0, 1, 2, 0, 2, 3, 0, 3, 4, 0, 4, 5, 0, 5, 1,
            6, 2, 1, 6, 3, 2, 6, 7, 3, 6, 4, 7, 6, 5, 4, 6, 1, 5
        )
        return MeshBuffer(
            vertexBuffer = createFloatBuffer(verts),
            normalBuffer = createFloatBuffer(norms),
            texCoordBuffer = createFloatBuffer(uvs),
            indexBuffer = createShortBuffer(indices),
            indexCount = indices.size
        )
    }

    fun compileProgram(vertexSrc: String, fragmentSrc: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSrc)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSrc)
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        return program
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }

    /** Returns intersection distance t along unit ray (origin + t * dir), or -1f on miss. */
    fun intersectRaySphere(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        radius: Float
    ): Float {
        val b = ox * dx + oy * dy + oz * dz
        val c = ox * ox + oy * oy + oz * oz - radius * radius
        val disc = b * b - c
        if (disc < 0f) return -1f
        val t = -b - sqrt(disc)
        return if (t > 0f) t else -1f
    }

    /** Converts a local-space unit sphere hit point to equirectangular (u, v) matching buildSphere(). */
    fun spherePointToUv(x: Float, y: Float, z: Float): Pair<Float, Float> {
        val len = sqrt(x * x + y * y + z * z).coerceAtLeast(0.0001f)
        val nx = x / len
        val ny = (y / len).coerceIn(-1f, 1f)
        val nz = z / len
        val v = (kotlin.math.acos(ny) / PI).toFloat().coerceIn(0f, 1f)
        var theta = kotlin.math.atan2(nz, nx)
        if (theta < 0f) theta += (2f * PI).toFloat()
        val u = (theta / (2f * PI)).toFloat().coerceIn(0f, 1f)
        return u to v
    }
}
