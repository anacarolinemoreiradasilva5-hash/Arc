package com.example.engine

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.model.AiSourceStatus
import com.example.model.ArchElement
import com.example.model.ArchProject
import com.example.model.CameraState
import com.example.model.ElementCategory
import com.example.model.ElementType
import com.example.model.RenderMode
import com.example.model.ViewportTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z
    fun cross(o: Vec3): Vec3 = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x
    )
    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-5f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
    }
}

data class ProjectedFace(
    val points: List<Offset>,
    val depth: Float,
    val fillColor: Color,
    val strokeColor: Color,
    val strokeWidth: Float,
    val elementUid: String?,
    val isGlass: Boolean = false
)

data class HitRegion(
    val elementUid: String,
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float,
    val depth: Float
)

data class SunLight(
    val direction: Vec3,
    val lightColor: Color,
    val ambientStrength: Float,
    val skyTop: Color,
    val skyBottom: Color,
    val isNight: Boolean
)

class CameraProjector(
    private val camera: CameraState,
    private val width: Float,
    private val height: Float
) {
    private val yawRad = Math.toRadians(camera.yawDeg.toDouble()).toFloat()
    private val pitchRad = Math.toRadians(camera.pitchDeg.coerceIn(-10f, 89.5f).toDouble()).toFloat()
    private val cosY = cos(yawRad)
    private val sinY = sin(yawRad)
    private val cosP = cos(pitchRad)
    private val sinP = sin(pitchRad)
    private val baseScale = min(width, height) * 0.056f * camera.zoom.coerceIn(0.25f, 4.5f)
    private val camDist = 28f / camera.zoom.coerceIn(0.35f, 3.5f)
    private val cx = width * 0.5f
    private val cy = height * 0.54f

    fun toCameraSpace(p: Vec3): Vec3 {
        val dx = p.x - camera.targetX
        val dy = p.y - camera.targetY
        val dz = p.z - camera.targetZ

        // Rotate around Y (yaw)
        val x1 = dx * cosY - dz * sinY
        val z1 = dx * sinY + dz * cosY
        // Rotate around X (pitch)
        val y2 = dy * cosP - z1 * sinP
        val z2 = dy * sinP + z1 * cosP
        return Vec3(x1, y2, z2)
    }

    fun project(p: Vec3): Pair<Offset, Float> {
        val cs = toCameraSpace(p)
        return if (camera.ortho) {
            Offset(cx + cs.x * baseScale, cy - cs.y * baseScale) to (camDist - cs.z)
        } else {
            val depth = max(2.2f, camDist - cs.z)
            val fovFactor = 26f / depth
            Offset(cx + cs.x * baseScale * fovFactor, cy - cs.y * baseScale * fovFactor) to depth
        }
    }
}

object Engine3D {

    fun computeSun(sunHour: Float, azimuthDeg: Float, theme: ViewportTheme): SunLight {
        if (theme == ViewportTheme.BLUEPRINT_LIGHT) {
            return SunLight(
                direction = Vec3(0.45f, 0.8f, 0.35f).normalized(),
                lightColor = Color(0xFFFFFFFF),
                ambientStrength = 0.62f,
                skyTop = Color(0xFFEAF2FA),
                skyBottom = Color(0xFFF8FBFF),
                isNight = false
            )
        }
        val h = ((sunHour % 24f) + 24f) % 24f
        val dayFactor = ((h - 6f) / 12f).coerceIn(0f, 1f)
        val elevationRad = if (h in 5.5f..19.5f) {
            sin(dayFactor * PI).toFloat() * 1.15f + 0.14f
        } else {
            0.65f
        }
        val azRad = Math.toRadians(azimuthDeg.toDouble()).toFloat()
        val dir = Vec3(
            cos(elevationRad) * cos(azRad),
            sin(elevationRad),
            cos(elevationRad) * sin(azRad)
        ).normalized()

        return when {
            h < 6f || h >= 20f -> SunLight(
                direction = dir,
                lightColor = Color(0xFF9FB8E3),
                ambientStrength = 0.30f,
                skyTop = Color(0xFF070A10),
                skyBottom = Color(0xFF131B2B),
                isNight = true
            )
            h < 8.5f -> SunLight(
                direction = dir,
                lightColor = Color(0xFFFFCF99),
                ambientStrength = 0.44f,
                skyTop = Color(0xFF141D30),
                skyBottom = Color(0xFF3A2D28),
                isNight = false
            )
            h > 17f -> SunLight(
                direction = dir,
                lightColor = Color(0xFFFFB978),
                ambientStrength = 0.40f,
                skyTop = Color(0xFF111827),
                skyBottom = Color(0xFF2D2522),
                isNight = false
            )
            else -> SunLight(
                direction = dir,
                lightColor = Color(0xFFFFF8EA),
                ambientStrength = 0.50f,
                skyTop = Color(0xFF0D1420),
                skyBottom = Color(0xFF1E293B),
                isNight = false
            )
        }
    }

    fun parseColor(hex: String, fallback: Color = Color(0xFFD6D1C7)): Color {
        return try {
            val clean = hex.removePrefix("#")
            val parsed = clean.toLong(16)
            when (clean.length) {
                6 -> Color(0xFF000000L or parsed)
                8 -> Color(parsed)
                else -> fallback
            }
        } catch (_: Exception) {
            fallback
        }
    }

    fun shadeColor(
        base: Color,
        normal: Vec3,
        sun: SunLight,
        roughness: Float,
        metallic: Float,
        emissive: Float,
        renderMode: RenderMode
    ): Color {
        if (renderMode == RenderMode.BLUEPRINT) return base.copy(alpha = 0.14f)
        if (renderMode == RenderMode.WIREFRAME) return base.copy(alpha = 0.08f)

        val ndotl = max(0f, normal.dot(sun.direction))
        val skyBounce = (normal.y * 0.5f + 0.5f) * 0.18f
        val diffuse = sun.ambientStrength + ndotl * (0.62f + metallic * 0.15f) + skyBounce
        val specPower = (1f - roughness.coerceIn(0f, 1f)) * 0.35f * ndotl * ndotl
        val emissiveBoost = emissive.coerceIn(0f, 1f) * 0.45f

        val r = (base.red * diffuse * (0.85f + 0.15f * sun.lightColor.red) + specPower + emissiveBoost).coerceIn(0f, 1f)
        val g = (base.green * diffuse * (0.85f + 0.15f * sun.lightColor.green) + specPower + emissiveBoost * 0.9f).coerceIn(0f, 1f)
        val b = (base.blue * diffuse * (0.85f + 0.15f * sun.lightColor.blue) + specPower + emissiveBoost * 0.6f).coerceIn(0f, 1f)
        return Color(r, g, b, base.alpha)
    }

    fun buildSceneAndHits(
        project: ArchProject,
        camera: CameraState,
        width: Float,
        height: Float,
        selectedUids: Set<String>,
        isolatedUid: String?,
        activeFloorFilter: Int?, // null = all floors
        sun: SunLight
    ): Pair<List<ProjectedFace>, List<HitRegion>> {
        val projector = CameraProjector(camera, width, height)
        val faces = ArrayList<ProjectedFace>(2048)
        val hitBounds = mutableMapOf<String, FloatArray>() // minX, maxX, minY, maxY, minDepth

        val hiddenLayers = project.layers.filter { !it.visible }.map { it.uid }.toSet()
        val hiddenFloors = project.floors.filter { !it.visible }.map { it.levelIndex }.toSet()

        fun registerHit(uid: String, pts: List<Offset>, depth: Float) {
            if (pts.isEmpty()) return
            var mnX = pts[0].x; var mxX = pts[0].x
            var mnY = pts[0].y; var mxY = pts[0].y
            for (p in pts) {
                if (p.x < mnX) mnX = p.x
                if (p.x > mxX) mxX = p.x
                if (p.y < mnY) mnY = p.y
                if (p.y > mxY) mxY = p.y
            }
            val prev = hitBounds[uid]
            if (prev == null) {
                hitBounds[uid] = floatArrayOf(mnX, mxX, mnY, mxY, depth)
            } else {
                prev[0] = min(prev[0], mnX)
                prev[1] = max(prev[1], mxX)
                prev[2] = min(prev[2], mnY)
                prev[3] = max(prev[3], mxY)
                prev[4] = min(prev[4], depth)
            }
        }

        val renderMode = project.renderMode
        val isBlueprint = renderMode == RenderMode.BLUEPRINT || project.viewportTheme == ViewportTheme.BLUEPRINT_LIGHT
        val edgeBase = if (renderMode == RenderMode.BLUEPRINT) {
            Color(0xFF38BDF8).copy(alpha = 0.78f)
        } else if (project.viewportTheme == ViewportTheme.BLUEPRINT_LIGHT) {
            Color(0xFF1E3A5F).copy(alpha = 0.55f)
        } else {
            Color(0xFF0A0F17).copy(alpha = 0.55f)
        }

        fun emitFace(
            worldVerts: List<Vec3>,
            baseColor: Color,
            uid: String?,
            roughness: Float = 0.65f,
            metallic: Float = 0.05f,
            emissive: Float = 0f,
            isSelected: Boolean = false,
            isInferredUnapproved: Boolean = false,
            customStroke: Color? = null,
            strokeW: Float? = null,
            isShadow: Boolean = false
        ) {
            if (worldVerts.size < 3) return
            val e1 = worldVerts[1] - worldVerts[0]
            val e2 = worldVerts[2] - worldVerts[0]
            val normal = e1.cross(e2).normalized()

            val projected = ArrayList<Offset>(worldVerts.size)
            var depthSum = 0f
            for (v in worldVerts) {
                val (pt, d) = projector.project(v)
                projected.add(pt)
                depthSum += d
            }
            val avgDepth = depthSum / worldVerts.size

            val fill = if (isShadow) {
                baseColor
            } else {
                shadeColor(baseColor, normal, sun, roughness, metallic, emissive, renderMode)
            }
            val stroke = customStroke ?: when {
                isShadow -> Color.Transparent
                isSelected -> Color(0xFFD4A853)
                isInferredUnapproved -> Color(0xFFE07A5F)
                renderMode == RenderMode.WIREFRAME -> baseColor.copy(alpha = 0.9f)
                renderMode == RenderMode.BLUEPRINT -> if (isBlueprint) Color(0xFF1D4ED8).copy(alpha = 0.75f) else Color(0xFF38BDF8).copy(alpha = 0.75f)
                else -> edgeBase
            }
            val sw = strokeW ?: when {
                isShadow -> 0f
                isSelected -> 2.4f
                isInferredUnapproved -> 1.8f
                renderMode == RenderMode.WIREFRAME -> 1.4f
                renderMode == RenderMode.BLUEPRINT -> 1.25f
                else -> 0.85f
            }

            faces.add(ProjectedFace(projected, avgDepth, fill, stroke, sw, uid, baseColor.alpha < 0.8f && !isShadow))
            if (uid != null && !isShadow) {
                registerHit(uid, projected, avgDepth)
            }
        }

        // Sculpted Terrain Heightfield (when non-flat)
        val tg = project.terrainGrid
        if (tg.size == 81 && tg.any { abs(it) > 0.02f }) {
            val cellW = 2.4f
            val offset = -4 * cellW
            val tColor = if (isBlueprint) Color(0xFF64748B).copy(alpha = 0.25f) else Color(0xFF2E5B3D)
            for (gz in 0 until 8) {
                for (gx in 0 until 8) {
                    val h00 = tg[gz * 9 + gx]
                    val h10 = tg[gz * 9 + gx + 1]
                    val h11 = tg[(gz + 1) * 9 + gx + 1]
                    val h01 = tg[(gz + 1) * 9 + gx]
                    if (h00 != 0f || h10 != 0f || h11 != 0f || h01 != 0f) {
                        val x0 = offset + gx * cellW
                        val z0 = offset + gz * cellW
                        emitFace(
                            listOf(
                                Vec3(x0, h00, z0),
                                Vec3(x0 + cellW, h10, z0),
                                Vec3(x0 + cellW, h11, z0 + cellW),
                                Vec3(x0, h01, z0 + cellW)
                            ),
                            tColor.copy(alpha = 0.72f),
                            uid = null,
                            roughness = 0.95f
                        )
                    }
                }
            }
        }

        // Build each visible element
        val visibleElements = project.elements.filter { el ->
            if (!el.visible) return@filter false
            if (el.layerId in hiddenLayers) return@filter false
            if (el.floorLevel in hiddenFloors) return@filter false
            if (isolatedUid != null && el.uid != isolatedUid) return@filter false
            if (activeFloorFilter != null && el.floorLevel != activeFloorFilter && el.type.category != ElementCategory.TERRAIN) return@filter false
            if (camera.hideCeilings && (el.type.category == ElementCategory.CEILING || el.type.category == ElementCategory.ROOF)) return@filter false
            if (el.y > camera.sectionCutY) return@filter false
            true
        }

        // Shadow pass on ground plane
        if (camera.showShadows && renderMode == RenderMode.REALISTIC && !isBlueprint) {
            val sx = -sun.direction.x / max(0.32f, sun.direction.y)
            val sz = -sun.direction.z / max(0.32f, sun.direction.y)
            val shadowCol = Color(0xFF020408).copy(alpha = if (sun.isNight) 0.14f else 0.24f)
            for (el in visibleElements) {
                if (el.type.category == ElementCategory.TERRAIN || el.type.category == ElementCategory.FLOOR || el.type.category == ElementCategory.POOL) continue
                val topY = (el.y + el.height).coerceAtMost(camera.sectionCutY)
                val shiftX = topY * sx * 0.65f
                val shiftZ = topY * sz * 0.65f
                val hw = el.width * 0.5f
                val hd = el.depth * 0.5f
                val baseShadow = listOf(
                    Vec3(el.x - hw + shiftX, 0.015f, el.z - hd + shiftZ),
                    Vec3(el.x + hw + shiftX, 0.015f, el.z - hd + shiftZ),
                    Vec3(el.x + hw + shiftX, 0.015f, el.z + hd + shiftZ),
                    Vec3(el.x - hw + shiftX, 0.015f, el.z + hd + shiftZ)
                )
                emitFace(baseShadow, shadowCol, uid = null, isShadow = true)
            }
        }

        for (el in visibleElements) {
            val explodeY = el.floorLevel * camera.explodedFactor * 3.0f
            val baseY = el.y + explodeY
            val maxH = (camera.sectionCutY - el.y).coerceIn(0.05f, el.height)
            val isSelected = el.uid in selectedUids
            val isInferred = el.aiSource == AiSourceStatus.INFERRED && !el.approved
            val col = parseColor(el.colorHex).copy(alpha = el.opacity.coerceIn(0.15f, 1f))
            val secCol = parseColor(el.secondaryColorHex)
            val rad = Math.toRadians(el.rotationY.toDouble())
            val c = cos(rad).toFloat()
            val s = sin(rad).toFloat()

            fun toWorld(lx: Float, ly: Float, lz: Float) = Vec3(
                el.x + lx * c + lz * s,
                baseY + ly,
                el.z - lx * s + lz * c
            )

            fun emitBox(
                cx: Float, cy: Float, cz: Float,
                w: Float, h: Float, d: Float,
                color: Color,
                rough: Float = el.roughness,
                metal: Float = el.metallic,
                emis: Float = el.emissive
            ) {
                val hw = w * 0.5f; val hd = d * 0.5f
                val v0 = toWorld(cx - hw, cy, cz - hd)
                val v1 = toWorld(cx + hw, cy, cz - hd)
                val v2 = toWorld(cx + hw, cy, cz + hd)
                val v3 = toWorld(cx - hw, cy, cz + hd)
                val v4 = toWorld(cx - hw, cy + h, cz - hd)
                val v5 = toWorld(cx + hw, cy + h, cz - hd)
                val v6 = toWorld(cx + hw, cy + h, cz + hd)
                val v7 = toWorld(cx - hw, cy + h, cz + hd)

                emitFace(listOf(v0, v1, v2, v3), color, el.uid, rough, metal, emis, isSelected, isInferred)
                emitFace(listOf(v4, v7, v6, v5), color, el.uid, rough, metal, emis, isSelected, isInferred)
                emitFace(listOf(v0, v4, v5, v1), color, el.uid, rough, metal, emis, isSelected, isInferred)
                emitFace(listOf(v2, v6, v7, v3), color, el.uid, rough, metal, emis, isSelected, isInferred)
                emitFace(listOf(v0, v3, v7, v4), color, el.uid, rough, metal, emis, isSelected, isInferred)
                emitFace(listOf(v1, v5, v6, v2), color, el.uid, rough, metal, emis, isSelected, isInferred)
            }

            fun emitCylinder(
                cx: Float, cy: Float, cz: Float,
                rx: Float, rz: Float, h: Float,
                color: Color, segs: Int = 10,
                rough: Float = el.roughness,
                metal: Float = el.metallic
            ) {
                val bot = ArrayList<Vec3>(segs)
                val top = ArrayList<Vec3>(segs)
                for (i in 0 until segs) {
                    val a = (2.0 * PI * i / segs).toFloat()
                    bot.add(toWorld(cx + cos(a) * rx, cy, cz + sin(a) * rz))
                    top.add(toWorld(cx + cos(a) * rx, cy + h, cz + sin(a) * rz))
                }
                for (i in 0 until segs) {
                    val n = (i + 1) % segs
                    emitFace(listOf(bot[i], bot[n], top[n], top[i]), color, el.uid, rough, metal, el.emissive, isSelected, isInferred)
                }
                emitFace(top, color, el.uid, rough, metal, el.emissive, isSelected, isInferred)
            }

            fun emitCone(
                cx: Float, cy: Float, cz: Float,
                rx: Float, rz: Float, h: Float,
                color: Color, segs: Int = 10
            ) {
                val apex = toWorld(cx, cy + h, cz)
                val basePts = (0 until segs).map { i ->
                    val a = (2.0 * PI * i / segs).toFloat()
                    toWorld(cx + cos(a) * rx, cy, cz + sin(a) * rz)
                }
                for (i in 0 until segs) {
                    val n = (i + 1) % segs
                    emitFace(listOf(basePts[i], basePts[n], apex), color, el.uid, el.roughness, el.metallic, el.emissive, isSelected, isInferred)
                }
            }

            when (el.type) {
                ElementType.ROOF_GABLE -> {
                    val hw = el.width * 0.5f; val hd = el.depth * 0.5f
                    val p0 = toWorld(-hw, 0f, -hd)
                    val p1 = toWorld(hw, 0f, -hd)
                    val p2 = toWorld(hw, 0f, hd)
                    val p3 = toWorld(-hw, 0f, hd)
                    val r0 = toWorld(-hw, maxH, 0f)
                    val r1 = toWorld(hw, maxH, 0f)
                    emitFace(listOf(p0, p1, r1, r0), col, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                    emitFace(listOf(p3, r0, r1, p2), col, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                    emitFace(listOf(p0, r0, p3), secCol, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                    emitFace(listOf(p1, p2, r1), secCol, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                }

                ElementType.ROOF_HIP -> {
                    val hw = el.width * 0.5f; val hd = el.depth * 0.5f
                    val ridgeHalf = (hw - hd * 0.5f).coerceAtLeast(0.4f)
                    val p0 = toWorld(-hw, 0f, -hd); val p1 = toWorld(hw, 0f, -hd)
                    val p2 = toWorld(hw, 0f, hd); val p3 = toWorld(-hw, 0f, hd)
                    val r0 = toWorld(-ridgeHalf, maxH, 0f); val r1 = toWorld(ridgeHalf, maxH, 0f)
                    emitFace(listOf(p0, p1, r1, r0), col, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                    emitFace(listOf(p2, p3, r0, r1), col, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                    emitFace(listOf(p0, r0, p3), col, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                    emitFace(listOf(p1, p2, r1), col, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                }

                ElementType.ROOF_SHED -> {
                    val hw = el.width * 0.5f; val hd = el.depth * 0.5f
                    val p0 = toWorld(-hw, 0f, -hd); val p1 = toWorld(hw, 0f, -hd)
                    val p2 = toWorld(hw, 0f, hd); val p3 = toWorld(-hw, 0f, hd)
                    val t0 = toWorld(-hw, maxH, -hd); val t1 = toWorld(hw, maxH, -hd)
                    val t2 = toWorld(hw, 0.22f, hd); val t3 = toWorld(-hw, 0.22f, hd)
                    emitFace(listOf(t0, t3, t2, t1), col, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                    emitFace(listOf(p0, t0, t1, p1), secCol, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                    emitFace(listOf(p0, p3, t3, t0), secCol, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                    emitFace(listOf(p1, t1, t2, p2), secCol, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                }

                ElementType.ROOF_PYRAMID, ElementType.SHAPE_PYRAMID -> {
                    emitCone(0f, 0f, 0f, el.width * 0.55f, el.depth * 0.55f, maxH, col, segs = 4)
                }

                ElementType.ROOF_CONE, ElementType.SHAPE_CONE -> {
                    emitCone(0f, 0f, 0f, el.width * 0.5f, el.depth * 0.5f, maxH, col, segs = 12)
                }

                ElementType.ROOF_MANSARD -> {
                    val hw = el.width * 0.5f; val hd = el.depth * 0.5f
                    val iw = hw * 0.68f; val id = hd * 0.68f
                    val p = listOf(toWorld(-hw, 0f, -hd), toWorld(hw, 0f, -hd), toWorld(hw, 0f, hd), toWorld(-hw, 0f, hd))
                    val t = listOf(toWorld(-iw, maxH, -id), toWorld(iw, maxH, -id), toWorld(iw, maxH, id), toWorld(-iw, maxH, id))
                    for (i in 0..3) {
                        val n = (i + 1) % 4
                        emitFace(listOf(p[i], p[n], t[n], t[i]), col, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                    }
                    emitFace(t, secCol, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                }

                ElementType.ROOF_ARCHED -> {
                    val segs = 8
                    val hw = el.width * 0.5f; val hd = el.depth * 0.5f
                    for (i in 0 until segs) {
                        val a0 = (PI * i / segs).toFloat()
                        val a1 = (PI * (i + 1) / segs).toFloat()
                        val z0 = cos(a0) * hd; val y0 = sin(a0) * maxH
                        val z1 = cos(a1) * hd; val y1 = sin(a1) * maxH
                        emitFace(
                            listOf(toWorld(-hw, y0, z0), toWorld(hw, y0, z0), toWorld(hw, y1, z1), toWorld(-hw, y1, z1)),
                            col, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred
                        )
                    }
                }

                ElementType.WALL_CURVED -> {
                    val segs = el.curveSegments.coerceIn(5, 14)
                    val radius = el.width * 0.5f
                    val thick = el.thickness.coerceAtLeast(0.14f)
                    for (i in 0 until segs) {
                        val a0 = (-PI * 0.5 + PI * i / segs).toFloat()
                        val a1 = (-PI * 0.5 + PI * (i + 1) / segs).toFloat()
                        val xo0 = sin(a0) * radius; val zo0 = cos(a0) * el.depth
                        val xo1 = sin(a1) * radius; val zo1 = cos(a1) * el.depth
                        val xi0 = sin(a0) * (radius - thick); val zi0 = cos(a0) * (el.depth - thick)
                        val xi1 = sin(a1) * (radius - thick); val zi1 = cos(a1) * (el.depth - thick)
                        emitFace(listOf(toWorld(xo0, 0f, zo0), toWorld(xo1, 0f, zo1), toWorld(xo1, maxH, zo1), toWorld(xo0, maxH, zo0)), col, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                        emitFace(listOf(toWorld(xi1, 0f, zi1), toWorld(xi0, 0f, zi0), toWorld(xi0, maxH, zi0), toWorld(xi1, maxH, zi1)), col, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                        emitFace(listOf(toWorld(xo0, maxH, zo0), toWorld(xo1, maxH, zo1), toWorld(xi1, maxH, zi1), toWorld(xi0, maxH, zi0)), col, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                    }
                }

                ElementType.STAIR_STRAIGHT, ElementType.STAIR_L, ElementType.STAIR_U -> {
                    val steps = el.stepCount.coerceIn(6, 20)
                    val stepH = maxH / steps
                    val stepD = el.depth / steps
                    for (i in 0 until steps) {
                        val lz = -el.depth * 0.5f + i * stepD + stepD * 0.5f
                        val ly = i * stepH
                        emitBox(0f, ly, lz, el.width, stepH * 0.65f, stepD * 1.05f, col)
                    }
                    // Handrail stringer
                    emitBox(el.width * 0.46f, 0.85f, 0f, 0.06f, 0.08f, el.depth, Color(0xFF334155), metal = 0.8f)
                }

                ElementType.STAIR_SPIRAL -> {
                    val steps = el.stepCount.coerceIn(8, 22)
                    val radius = el.width * 0.5f
                    emitCylinder(0f, 0f, 0f, 0.12f, 0.12f, maxH, Color(0xFF475569), segs = 8, metal = 0.85f)
                    for (i in 0 until steps) {
                        val a0 = (i * 0.45f)
                        val a1 = a0 + 0.48f
                        val yStep = i * (maxH / steps)
                        val inner = 0.12f
                        val pts = listOf(
                            toWorld(cos(a0) * inner, yStep, sin(a0) * inner),
                            toWorld(cos(a0) * radius, yStep, sin(a0) * radius),
                            toWorld(cos(a1) * radius, yStep, sin(a1) * radius),
                            toWorld(cos(a1) * inner, yStep, sin(a1) * inner)
                        )
                        emitFace(pts, col, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                    }
                }

                ElementType.RAMP_STRAIGHT -> {
                    val hw = el.width * 0.5f; val hd = el.depth * 0.5f
                    val p0 = toWorld(-hw, 0f, -hd); val p1 = toWorld(hw, 0f, -hd)
                    val p2 = toWorld(hw, 0f, hd); val p3 = toWorld(-hw, 0f, hd)
                    val t0 = toWorld(-hw, maxH, -hd); val t1 = toWorld(hw, maxH, -hd)
                    emitFace(listOf(p3, p2, t1, t0), col, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                    emitFace(listOf(p0, p3, t0), col, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                    emitFace(listOf(p1, t1, p2), col, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                    emitFace(listOf(p0, t0, t1, p1), col, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                }

                ElementType.COLUMN_ROUND, ElementType.SHAPE_CYLINDER -> {
                    emitCylinder(0f, 0f, 0f, el.width * 0.5f, el.depth * 0.5f, maxH, col, segs = 12)
                }

                ElementType.WINDOW_RECT, ElementType.WINDOW_PANORAMIC, ElementType.WINDOW_SLIDING,
                ElementType.WINDOW_ARCHED, ElementType.WINDOW_BAY -> {
                    val frame = Color(0xFF1F2937)
                    val ft = 0.08f
                    // Frame perimeter
                    emitBox(0f, 0f, 0f, el.width, ft, el.depth, frame, metal = 0.7f, rough = 0.35f)
                    emitBox(0f, maxH - ft, 0f, el.width, ft, el.depth, frame, metal = 0.7f, rough = 0.35f)
                    emitBox(-el.width * 0.5f + ft * 0.5f, 0f, 0f, ft, maxH, el.depth, frame, metal = 0.7f, rough = 0.35f)
                    emitBox(el.width * 0.5f - ft * 0.5f, 0f, 0f, ft, maxH, el.depth, frame, metal = 0.7f, rough = 0.35f)
                    // Mullion center divider
                    if (el.width >= 1.5f) {
                        emitBox(0f, 0f, 0f, 0.05f, maxH, el.depth * 0.6f, frame, metal = 0.7f)
                    }
                    // Transmissive Glass pane
                    val glass = col.copy(alpha = min(col.alpha, 0.42f))
                    emitBox(0f, ft, 0f, (el.width - ft * 2f).coerceAtLeast(0.1f), (maxH - ft * 2f).coerceAtLeast(0.1f), 0.04f, glass, rough = 0.05f, metal = 0.15f)
                }

                ElementType.WINDOW_ROUND -> {
                    emitCylinder(0f, maxH * 0.5f, 0f, el.width * 0.48f, el.depth * 0.48f, 0.08f, col.copy(alpha = 0.42f), segs = 12, rough = 0.05f)
                }

                ElementType.DOOR_SINGLE, ElementType.DOOR_DOUBLE, ElementType.DOOR_PIVOT,
                ElementType.DOOR_SLIDING, ElementType.DOOR_ARCHED, ElementType.DOOR_GARAGE -> {
                    val frame = Color(0xFF282F3B)
                    emitBox(-el.width * 0.47f, 0f, 0f, 0.08f, maxH, el.depth, frame)
                    emitBox(el.width * 0.47f, 0f, 0f, 0.08f, maxH, el.depth, frame)
                    emitBox(0f, maxH - 0.08f, 0f, el.width, 0.08f, el.depth, frame)
                    // Door leaf
                    emitBox(0f, 0.02f, 0f, (el.width - 0.14f).coerceAtLeast(0.2f), (maxH - 0.10f).coerceAtLeast(0.2f), 0.07f, col)
                    // Brass handle
                    emitBox(el.width * 0.30f, maxH * 0.45f, el.depth * 0.45f, 0.06f, 0.28f, 0.06f, Color(0xFFD4A853), metal = 0.9f, rough = 0.2f)
                }

                ElementType.SOFA -> {
                    emitBox(0f, 0f, 0.08f, el.width, el.height * 0.45f, el.depth * 0.85f, col)
                    emitBox(0f, el.height * 0.42f, -el.depth * 0.34f, el.width, el.height * 0.58f, el.depth * 0.26f, col)
                    emitBox(-el.width * 0.45f, el.height * 0.35f, 0.05f, el.width * 0.11f, el.height * 0.40f, el.depth * 0.82f, col)
                    emitBox(el.width * 0.45f, el.height * 0.35f, 0.05f, el.width * 0.11f, el.height * 0.40f, el.depth * 0.82f, col)
                }

                ElementType.BED_QUEEN, ElementType.BED_SINGLE -> {
                    emitBox(0f, 0f, 0f, el.width, el.height * 0.48f, el.depth, Color(0xFF5D4632))
                    emitBox(0f, el.height * 0.45f, 0.04f, el.width * 0.96f, el.height * 0.40f, el.depth * 0.92f, col)
                    emitBox(0f, 0f, -el.depth * 0.46f, el.width, el.height * 1.45f, 0.10f, Color(0xFF4A3728))
                    // Pillows
                    emitBox(-el.width * 0.22f, el.height * 0.85f, -el.depth * 0.30f, el.width * 0.36f, 0.16f, 0.36f, Color(0xFFF8F6F2))
                    emitBox(el.width * 0.22f, el.height * 0.85f, -el.depth * 0.30f, el.width * 0.36f, 0.16f, 0.36f, Color(0xFFF8F6F2))
                }

                ElementType.DINING_TABLE, ElementType.COFFEE_TABLE, ElementType.DESK -> {
                    val topH = 0.08f
                    emitBox(0f, maxH - topH, 0f, el.width, topH, el.depth, col)
                    val lw = 0.08f
                    val ox = el.width * 0.42f; val oz = el.depth * 0.40f
                    emitBox(-ox, 0f, -oz, lw, maxH - topH, lw, secCol)
                    emitBox(ox, 0f, -oz, lw, maxH - topH, lw, secCol)
                    emitBox(-ox, 0f, oz, lw, maxH - topH, lw, secCol)
                    emitBox(ox, 0f, oz, lw, maxH - topH, lw, secCol)
                }

                ElementType.POOL_RECT -> {
                    // Coping rim
                    val border = Color(0xFFD6D1C7)
                    emitBox(0f, 0f, 0f, el.width + 0.35f, maxH * 0.45f, el.depth + 0.35f, border)
                    // Deep basin
                    emitBox(0f, maxH * 0.15f, 0f, el.width, maxH * 0.35f, el.depth, Color(0xFF0369A1), rough = 0.2f)
                    // Translucent water surface
                    val water = col.copy(alpha = 0.72f)
                    emitFace(
                        listOf(
                            toWorld(-el.width * 0.5f, maxH * 0.52f, -el.depth * 0.5f),
                            toWorld(el.width * 0.5f, maxH * 0.52f, -el.depth * 0.5f),
                            toWorld(el.width * 0.5f, maxH * 0.52f, el.depth * 0.5f),
                            toWorld(-el.width * 0.5f, maxH * 0.52f, el.depth * 0.5f)
                        ),
                        water, el.uid, roughness = 0.06f, metallic = 0.12f, emissive = 0.08f, isSelected = isSelected, isInferredUnapproved = isInferred
                    )
                }

                ElementType.TREE_DECIDUOUS -> {
                    emitCylinder(0f, 0f, 0f, el.width * 0.09f, el.depth * 0.09f, maxH * 0.46f, Color(0xFF6B4F35), segs = 7)
                    emitCone(0f, maxH * 0.38f, 0f, el.width * 0.52f, el.depth * 0.52f, maxH * 0.38f, col, segs = 9)
                    emitCone(0f, maxH * 0.56f, 0f, el.width * 0.40f, el.depth * 0.40f, maxH * 0.42f, Color(0xFF3E845E), segs = 8)
                }

                ElementType.TREE_PINE -> {
                    emitCylinder(0f, 0f, 0f, el.width * 0.09f, el.depth * 0.09f, maxH * 0.28f, Color(0xFF5A3E2B), segs = 6)
                    emitCone(0f, maxH * 0.20f, 0f, el.width * 0.52f, el.depth * 0.52f, maxH * 0.36f, col, segs = 8)
                    emitCone(0f, maxH * 0.45f, 0f, el.width * 0.40f, el.depth * 0.40f, maxH * 0.32f, col, segs = 8)
                    emitCone(0f, maxH * 0.68f, 0f, el.width * 0.26f, el.depth * 0.26f, maxH * 0.32f, col, segs = 8)
                }

                ElementType.SHRUB -> {
                    emitCone(0f, 0f, 0f, el.width * 0.5f, el.depth * 0.5f, maxH, col, segs = 8)
                }

                ElementType.FOUNTAIN -> {
                    emitCylinder(0f, 0f, 0f, el.width * 0.5f, el.depth * 0.5f, maxH * 0.45f, Color(0xFF9CA3AF), segs = 12)
                    emitCylinder(0f, maxH * 0.42f, 0f, el.width * 0.42f, el.depth * 0.42f, 0.08f, Color(0xFF0EA5E9).copy(alpha = 0.78f), segs = 12, rough = 0.05f)
                    emitCylinder(0f, maxH * 0.42f, 0f, 0.14f, 0.14f, maxH * 0.58f, Color(0xFFBAE6FD).copy(alpha = 0.85f), segs = 8, rough = 0.05f)
                }

                ElementType.SHAPE_SPHERE -> {
                    // Faceted diamond-sphere approximation
                    val r = min(el.width, el.depth) * 0.5f
                    val cy = maxH * 0.5f
                    emitCone(0f, cy, 0f, r, r, maxH * 0.5f, col, segs = 10)
                    val bot = toWorld(0f, 0f, 0f)
                    val ring = (0 until 10).map { i ->
                        val a = (2.0 * PI * i / 10).toFloat()
                        toWorld(cos(a) * r, cy, sin(a) * r)
                    }
                    for (i in 0 until 10) {
                        val n = (i + 1) % 10
                        emitFace(listOf(ring[n], ring[i], bot), col, el.uid, el.roughness, el.metallic, el.emissive, isSelected, isInferred)
                    }
                }

                ElementType.SHAPE_PRISM -> {
                    val hw = el.width * 0.5f; val hd = el.depth * 0.5f
                    val p0 = toWorld(-hw, 0f, -hd); val p1 = toWorld(hw, 0f, -hd); val p2 = toWorld(0f, 0f, hd)
                    val t0 = toWorld(-hw, maxH, -hd); val t1 = toWorld(hw, maxH, -hd); val t2 = toWorld(0f, maxH, hd)
                    emitFace(listOf(p0, p1, p2), col, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                    emitFace(listOf(t0, t2, t1), col, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                    emitFace(listOf(p0, t0, t1, p1), col, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                    emitFace(listOf(p1, t1, t2, p2), col, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                    emitFace(listOf(p2, t2, t0, p0), col, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                }

                ElementType.SHAPE_ARCH -> {
                    val pillarW = el.width * 0.2f
                    emitBox(-el.width * 0.4f, 0f, 0f, pillarW, maxH * 0.55f, el.depth, col)
                    emitBox(el.width * 0.4f, 0f, 0f, pillarW, maxH * 0.55f, el.depth, col)
                    val segs = 8
                    for (i in 0 until segs) {
                        val a0 = (PI * i / segs).toFloat()
                        val a1 = (PI * (i + 1) / segs).toFloat()
                        val rOut = el.width * 0.5f
                        val rIn = rOut - pillarW
                        val x0o = cos(a0) * rOut; val y0o = maxH * 0.55f + sin(a0) * maxH * 0.45f
                        val x1o = cos(a1) * rOut; val y1o = maxH * 0.55f + sin(a1) * maxH * 0.45f
                        val x0i = cos(a0) * rIn; val y0i = maxH * 0.55f + sin(a0) * maxH * 0.35f
                        val x1i = cos(a1) * rIn; val y1i = maxH * 0.55f + sin(a1) * maxH * 0.35f
                        emitFace(listOf(toWorld(x0o, y0o, el.depth * 0.5f), toWorld(x1o, y1o, el.depth * 0.5f), toWorld(x1i, y1i, el.depth * 0.5f), toWorld(x0i, y0i, el.depth * 0.5f)), col, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                        emitFace(listOf(toWorld(x0o, y0o, -el.depth * 0.5f), toWorld(x1o, y1o, -el.depth * 0.5f), toWorld(x1o, y1o, el.depth * 0.5f), toWorld(x0o, y0o, el.depth * 0.5f)), col, el.uid, el.roughness, el.metallic, 0f, isSelected, isInferred)
                    }
                }

                ElementType.LAMP_PENDANT, ElementType.LAMP_FLOOR -> {
                    emitCylinder(0f, 0f, 0f, 0.04f, 0.04f, maxH * 0.72f, Color(0xFF374151), segs = 6, metal = 0.8f)
                    emitCone(0f, maxH * 0.65f, 0f, el.width * 0.5f, el.depth * 0.5f, maxH * 0.35f, col, segs = 10)
                }

                else -> {
                    emitBox(0f, 0f, 0f, el.width, maxH, el.depth, col)
                }
            }
        }

        // Sort back-to-front (higher depth drawn first); draw glass slightly after opaque at same depth
        faces.sortWith(compareByDescending<ProjectedFace> { it.depth }.thenBy { it.isGlass })

        val hits = hitBounds.map { (uid, b) ->
            HitRegion(uid, b[0], b[1], b[2], b[3], b[4])
        }.sortedBy { it.depth }

        return faces to hits
    }

    fun DrawScope.drawGrid(projector: CameraProjector, gridColor: Color, axisX: Color, axisZ: Color) {
        val half = 12
        for (i in -half..half) {
            val major = i % 4 == 0
            val c = if (major) gridColor.copy(alpha = 0.34f) else gridColor.copy(alpha = 0.14f)
            val w = if (major) 1.3f else 0.7f
            val (a1, _) = projector.project(Vec3(i.toFloat(), 0f, -half.toFloat()))
            val (a2, _) = projector.project(Vec3(i.toFloat(), 0f, half.toFloat()))
            drawLine(if (i == 0) axisZ else c, a1, a2, strokeWidth = if (i == 0) 2.0f else w)
            val (b1, _) = projector.project(Vec3(-half.toFloat(), 0f, i.toFloat()))
            val (b2, _) = projector.project(Vec3(half.toFloat(), 0f, i.toFloat()))
            drawLine(if (i == 0) axisX else c, b1, b2, strokeWidth = if (i == 0) 2.0f else w)
        }
    }

    fun DrawScope.drawSelectionGizmo(projector: CameraProjector, el: ArchElement, explodedFactor: Float) {
        val y = el.y + el.floorLevel * explodedFactor * 3.0f + el.height * 0.5f
        val origin = Vec3(el.x, y, el.z)
        val (oPt, _) = projector.project(origin)
        val axisLen = 1.9f
        val (xPt, _) = projector.project(Vec3(el.x + axisLen, y, el.z))
        val (yPt, _) = projector.project(Vec3(el.x, y + axisLen, el.z))
        val (zPt, _) = projector.project(Vec3(el.x, y, el.z + axisLen))

        drawLine(Color(0xFFEF4444), oPt, xPt, strokeWidth = 4.2f)
        drawCircle(Color(0xFFEF4444), radius = 7f, center = xPt)
        drawLine(Color(0xFF22C55E), oPt, yPt, strokeWidth = 4.2f)
        drawCircle(Color(0xFF22C55E), radius = 7f, center = yPt)
        drawLine(Color(0xFF38BDF8), oPt, zPt, strokeWidth = 4.2f)
        drawCircle(Color(0xFF38BDF8), radius = 7f, center = zPt)
        drawCircle(Color(0xFFD4A853), radius = 6f, center = oPt)
    }

    fun DrawScope.drawPolygonFace(face: ProjectedFace) {
        val path = Path().apply {
            moveTo(face.points[0].x, face.points[0].y)
            for (i in 1 until face.points.size) {
                lineTo(face.points[i].x, face.points[i].y)
            }
            close()
        }
        drawPath(path, face.fillColor)
        if (face.strokeWidth > 0f && face.strokeColor.alpha > 0f) {
            drawPath(path, face.strokeColor, style = Stroke(width = face.strokeWidth))
        }
    }
}
