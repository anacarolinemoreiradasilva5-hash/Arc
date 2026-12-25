package com.example.ui.viewport

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.CameraProjector
import com.example.engine.Engine3D
import com.example.engine.Engine3D.drawGrid
import com.example.engine.Engine3D.drawPolygonFace
import com.example.engine.Engine3D.drawSelectionGizmo
import com.example.engine.GeometryValidator
import com.example.engine.HitRegion
import com.example.engine.Vec3
import com.example.model.ArchProject
import com.example.model.CameraState
import com.example.model.ViewportTheme
import com.example.model.ViewportToolMode
import com.example.ui.theme.BlueprintCyan
import com.example.ui.theme.BrassGold
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StudioOutline
import java.util.Locale
import kotlin.math.abs

@Composable
fun Viewport3DCanvas(
    project: ArchProject,
    camera: CameraState,
    selectedUids: Set<String>,
    isolatedUid: String?,
    activeFloorFilter: Int?,
    toolMode: ViewportToolMode,
    onCameraChange: (CameraState) -> Unit,
    onElementTap: (String?) -> Unit,
    onMoveSelected: (dx: Float, dz: Float) -> Unit,
    onRotateSelected: (deltaDeg: Float) -> Unit,
    onResizeSelected: (scaleFactor: Float) -> Unit,
    onSculptTerrain: (deltaY: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var latestHits by remember { mutableStateOf<List<HitRegion>>(emptyList()) }
    val sun = remember(project.sunHour, project.sunAzimuth, project.viewportTheme) {
        Engine3D.computeSun(project.sunHour, project.sunAzimuth, project.viewportTheme)
    }

    val selectedElement = remember(project.elements, selectedUids) {
        if (selectedUids.size == 1) project.elements.firstOrNull { it.uid == selectedUids.first() } else null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(sun.skyTop, sun.skyBottom))
            )
            .testTag("viewport_3d_canvas")
            .pointerInput(camera, toolMode, selectedUids) {
                detectTransformGestures { _, pan, zoom, _ ->
                    when {
                        toolMode == ViewportToolMode.MOVE && selectedUids.isNotEmpty() && abs(zoom - 1f) < 0.04f -> {
                            onMoveSelected(pan.x * 0.02f, pan.y * 0.02f)
                        }
                        toolMode == ViewportToolMode.ROTATE && selectedUids.isNotEmpty() && abs(zoom - 1f) < 0.04f -> {
                            onRotateSelected(pan.x * 0.35f)
                        }
                        toolMode == ViewportToolMode.RESIZE && selectedUids.isNotEmpty() && abs(zoom - 1f) < 0.04f -> {
                            onResizeSelected(1f + (-pan.y * 0.004f))
                        }
                        toolMode == ViewportToolMode.TERRAIN_SCULPT && abs(zoom - 1f) < 0.04f -> {
                            onSculptTerrain(-pan.y * 0.01f)
                        }
                        else -> {
                            val newYaw = (camera.yawDeg + pan.x * 0.32f) % 360f
                            val newPitch = (camera.pitchDeg + pan.y * 0.28f).coerceIn(2f, 89.2f)
                            val newZoom = (camera.zoom * zoom).coerceIn(0.32f, 3.8f)
                            onCameraChange(
                                camera.copy(yawDeg = newYaw, pitchDeg = newPitch, zoom = newZoom)
                            )
                        }
                    }
                }
            }
            .pointerInput(latestHits) {
                detectTapGestures { offset ->
                    val hit = latestHits.firstOrNull { r ->
                        offset.x in (r.minX - 10f)..(r.maxX + 10f) &&
                            offset.y in (r.minY - 10f)..(r.maxY + 10f)
                    }
                    onElementTap(hit?.elementUid)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val projector = CameraProjector(camera, size.width, size.height)
            val isLight = project.viewportTheme == ViewportTheme.BLUEPRINT_LIGHT

            if (camera.showGrid) {
                drawGrid(
                    projector = projector,
                    gridColor = if (isLight) Color(0xFF475569) else Color(0xFF7C8CA6),
                    axisX = Color(0xFFEF4444).copy(alpha = 0.72f),
                    axisZ = Color(0xFF38BDF8).copy(alpha = 0.72f)
                )
            }

            val (faces, hits) = Engine3D.buildSceneAndHits(
                project = project,
                camera = camera,
                width = size.width,
                height = size.height,
                selectedUids = selectedUids,
                isolatedUid = isolatedUid,
                activeFloorFilter = activeFloorFilter,
                sun = sun
            )
            latestHits = hits

            for (face in faces) {
                drawPolygonFace(face)
            }

            // Room labels overlay
            if (camera.showRoomLabels) {
                val roomPaint = Paint().apply {
                    color = if (isLight) android.graphics.Color.parseColor("#0F172A") else android.graphics.Color.parseColor("#E6F4FE")
                    textSize = 26f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    isAntiAlias = true
                    setShadowLayer(4f, 0f, 1f, if (isLight) android.graphics.Color.WHITE else android.graphics.Color.BLACK)
                }
                project.rooms.filter { it.visible && (activeFloorFilter == null || it.floorLevel == activeFloorFilter) }
                    .forEach { room ->
                        val floorY = project.floors.firstOrNull { it.levelIndex == room.floorLevel }?.elevationM ?: (room.floorLevel * 3.1f)
                        val (pt, _) = projector.project(Vec3(room.x, floorY + 0.55f + room.floorLevel * camera.explodedFactor * 3f, room.z))
                        val areaText = GeometryValidator.formatArea(room.areaM2, project.displayUnit, 1)
                        drawContext.canvas.nativeCanvas.drawText("${room.name} · $areaText", pt.x, pt.y, roomPaint)
                    }
            }

            // Active selection gizmo & dimension callout
            if (selectedElement != null) {
                drawSelectionGizmo(projector, selectedElement, camera.explodedFactor)
                if (camera.showDimensions) {
                    val dimPaint = Paint().apply {
                        color = android.graphics.Color.parseColor("#D4A853")
                        textSize = 25f
                        textAlign = Paint.Align.CENTER
                        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                        isAntiAlias = true
                        setShadowLayer(6f, 0f, 2f, android.graphics.Color.BLACK)
                    }
                    val labelY = selectedElement.y + selectedElement.height + 0.45f + selectedElement.floorLevel * camera.explodedFactor * 3f
                    val (lblPt, _) = projector.project(Vec3(selectedElement.x, labelY, selectedElement.z))
                    val wStr = GeometryValidator.formatDimension(selectedElement.width, project.displayUnit, project.decimalPrecision)
                    val hStr = GeometryValidator.formatDimension(selectedElement.height, project.displayUnit, project.decimalPrecision)
                    val dStr = GeometryValidator.formatDimension(selectedElement.depth, project.displayUnit, project.decimalPrecision)
                    drawContext.canvas.nativeCanvas.drawText("$wStr × $hStr × $dStr", lblPt.x, lblPt.y, dimPaint)
                }
            }

            // Compact orientation axis indicator bottom-right inside Canvas
            val compassCenter = Offset(size.width - 54f, size.height - 62f)
            val radY = Math.toRadians(camera.yawDeg.toDouble()).toFloat()
            val cEnd = Offset(compassCenter.x + kotlin.math.cos(radY) * 28f, compassCenter.y + kotlin.math.sin(radY) * 14f)
            val zEnd = Offset(compassCenter.x - kotlin.math.sin(radY) * 28f, compassCenter.y + kotlin.math.cos(radY) * 14f)
            drawCircle(Color(0xFF0D1117).copy(alpha = 0.65f), radius = 36f, center = compassCenter)
            drawLine(Color(0xFFEF4444), compassCenter, cEnd, strokeWidth = 3f)
            drawLine(Color(0xFF38BDF8), compassCenter, zEnd, strokeWidth = 3f)
            drawLine(Color(0xFF22C55E), compassCenter, Offset(compassCenter.x, compassCenter.y - 26f), strokeWidth = 3f)
        }

        // Top-left minimal viewport status badge
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ViewportChip(
                text = if (camera.ortho) "ORTO" else "PERSP",
                accent = BlueprintCyan
            )
            ViewportChip(
                text = String.format(Locale.US, "%02d:00", project.sunHour.toInt()),
                icon = if (sun.isNight) Icons.Outlined.NightsStay else Icons.Filled.WbSunny,
                accent = BrassGold
            )
            if (camera.snapEnabled) {
                ViewportChip(
                    text = "SNAP ${project.displayUnit.symbol}",
                    icon = Icons.Outlined.GridOn,
                    accent = Color(0xFF34D399)
                )
            }
            if (activeFloorFilter != null) {
                ViewportChip(
                    text = "PAV $activeFloorFilter",
                    icon = Icons.Outlined.Layers,
                    accent = BrassGold
                )
            }
        }

        // Bottom-left active mode & telemetry
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(ObsidianVoid.copy(alpha = 0.72f))
                .border(1.dp, StudioOutline.copy(alpha = 0.75f), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp)
        ) {
            Text(
                text = "${toolMode.labelPt.uppercase(Locale.ROOT)} • ${project.renderMode.labelPt}",
                style = MaterialTheme.typography.labelSmall,
                color = BrassGold
            )
            Text(
                text = if (selectedElement != null) {
                    String.format(
                        Locale.US,
                        "XYZ %.2f, %.2f, %.2f • %.0f°",
                        selectedElement.x, selectedElement.y, selectedElement.z, selectedElement.rotationY
                    )
                } else {
                    String.format(
                        Locale.US,
                        "%d obj • %.0f m² • %d°/%d°",
                        project.elements.size, project.totalAreaM2, camera.yawDeg.toInt(), camera.pitchDeg.toInt()
                    )
                },
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFD1D5DB),
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun ViewportChip(
    text: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Surface(
        color = ObsidianVoid.copy(alpha = 0.72f),
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier.border(0.8.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(12.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFF3F0E8)
            )
        }
    }
}
