package com.example.data

import android.util.Log
import com.example.model.AiSourceStatus
import com.example.model.ArchElement
import com.example.model.ArchLayer
import com.example.model.ArchProject
import com.example.model.ArchRoom
import com.example.model.DisplayUnit
import com.example.model.ElementType
import com.example.model.FloorLevel
import com.example.model.MaterialPreset
import com.example.model.ProjectVersion
import com.example.model.RenderMode
import com.example.model.SavedCamera
import com.example.model.SubPart
import com.example.model.UnitSystem
import com.example.model.ViewportTheme
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = try { FirebaseAuth.getInstance().currentUser } catch (_: Exception) { null }
    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

object FirestoreMappers {

    private fun Map<*, *>.str(key: String, def: String = ""): String =
        (this[key] as? String) ?: def

    private fun Map<*, *>.flt(key: String, def: Float = 0f): Float =
        (this[key] as? Number)?.toFloat() ?: def

    private fun Map<*, *>.intVal(key: String, def: Int = 0): Int =
        (this[key] as? Number)?.toInt() ?: def

    private fun Map<*, *>.boolVal(key: String, def: Boolean = false): Boolean =
        (this[key] as? Boolean) ?: def

    private inline fun <reified T : Enum<T>> safeEnum(raw: String, default: T): T =
        enumValues<T>().firstOrNull { it.name == raw } ?: default

    fun elementToMap(el: ArchElement): Map<String, Any> = mapOf(
        "uid" to el.uid.take(64),
        "name" to el.name.take(80),
        "type" to el.type.name,
        "x" to el.x.toDouble(),
        "y" to el.y.toDouble(),
        "z" to el.z.toDouble(),
        "width" to el.width.toDouble(),
        "height" to el.height.toDouble(),
        "depth" to el.depth.toDouble(),
        "rotationY" to el.rotationY.toDouble(),
        "slopeDeg" to el.slopeDeg.toDouble(),
        "thickness" to el.thickness.toDouble(),
        "floorLevel" to el.floorLevel.toLong(),
        "roomId" to el.roomId.take(64),
        "layerId" to el.layerId.take(40),
        "materialId" to el.materialId.take(40),
        "colorHex" to el.colorHex.take(9),
        "secondaryColorHex" to el.secondaryColorHex.take(9),
        "roughness" to el.roughness.toDouble(),
        "metallic" to el.metallic.toDouble(),
        "opacity" to el.opacity.toDouble(),
        "emissive" to el.emissive.toDouble(),
        "sillHeight" to el.sillHeight.toDouble(),
        "curveSegments" to el.curveSegments.toLong(),
        "stepCount" to el.stepCount.toLong(),
        "locked" to el.locked,
        "visible" to el.visible,
        "aiSource" to el.aiSource.name,
        "aiConfidence" to el.aiConfidence.toDouble(),
        "aiNotes" to el.aiNotes.take(240),
        "approved" to el.approved,
        "subParts" to el.subParts.take(8).map {
            mapOf(
                "name" to it.name.take(40),
                "colorHex" to it.colorHex.take(9),
                "materialName" to it.materialName.take(40),
                "thickness" to it.thickness.toDouble()
            )
        }
    )

    fun mapToElement(m: Map<*, *>): ArchElement = ArchElement(
        uid = m.str("uid", "el_0"),
        name = m.str("name", "Elemento"),
        type = safeEnum(m.str("type"), ElementType.SHAPE_CUBE),
        x = m.flt("x"),
        y = m.flt("y"),
        z = m.flt("z"),
        width = m.flt("width", 1f).coerceAtLeast(0.02f),
        height = m.flt("height", 1f).coerceAtLeast(0.02f),
        depth = m.flt("depth", 1f).coerceAtLeast(0.02f),
        rotationY = m.flt("rotationY"),
        slopeDeg = m.flt("slopeDeg"),
        thickness = m.flt("thickness", 0.15f),
        floorLevel = m.intVal("floorLevel"),
        roomId = m.str("roomId"),
        layerId = m.str("layerId", "arq"),
        materialId = m.str("materialId", "concreto"),
        colorHex = m.str("colorHex", "#D6D1C7"),
        secondaryColorHex = m.str("secondaryColorHex", "#525E70"),
        roughness = m.flt("roughness", 0.65f),
        metallic = m.flt("metallic", 0.05f),
        opacity = m.flt("opacity", 1f).coerceIn(0.1f, 1f),
        emissive = m.flt("emissive", 0f),
        sillHeight = m.flt("sillHeight", 0.9f),
        curveSegments = m.intVal("curveSegments", 1),
        stepCount = m.intVal("stepCount", 12),
        locked = m.boolVal("locked", false),
        visible = m.boolVal("visible", true),
        aiSource = safeEnum(m.str("aiSource"), AiSourceStatus.MANUAL),
        aiConfidence = m.flt("aiConfidence", 1f),
        aiNotes = m.str("aiNotes"),
        approved = m.boolVal("approved", true),
        subParts = (m["subParts"] as? List<*>)?.mapNotNull { raw ->
            (raw as? Map<*, *>)?.let {
                SubPart(
                    name = it.str("name"),
                    colorHex = it.str("colorHex", "#888888"),
                    materialName = it.str("materialName", "Padrão"),
                    thickness = it.flt("thickness", 0.05f)
                )
            }
        } ?: emptyList()
    )

    fun roomToMap(r: ArchRoom): Map<String, Any> = mapOf(
        "uid" to r.uid.take(64),
        "name" to r.name.take(80),
        "category" to r.category.take(40),
        "floorLevel" to r.floorLevel.toLong(),
        "x" to r.x.toDouble(),
        "z" to r.z.toDouble(),
        "width" to r.width.toDouble(),
        "depth" to r.depth.toDouble(),
        "ceilingHeight" to r.ceilingHeight.toDouble(),
        "floorMaterial" to r.floorMaterial.take(60),
        "wallMaterial" to r.wallMaterial.take(60),
        "visible" to r.visible,
        "zone" to r.zone.take(40)
    )

    fun mapToRoom(m: Map<*, *>): ArchRoom = ArchRoom(
        uid = m.str("uid", "rm_0"),
        name = m.str("name", "Cômodo"),
        category = m.str("category", "Social"),
        floorLevel = m.intVal("floorLevel"),
        x = m.flt("x"),
        z = m.flt("z"),
        width = m.flt("width", 4f),
        depth = m.flt("depth", 4f),
        ceilingHeight = m.flt("ceilingHeight", 2.9f),
        floorMaterial = m.str("floorMaterial", "Porcelanato"),
        wallMaterial = m.str("wallMaterial", "Gesso Branco"),
        visible = m.boolVal("visible", true),
        zone = m.str("zone", "Social")
    )

    fun layerToMap(l: ArchLayer): Map<String, Any> = mapOf(
        "uid" to l.uid.take(40),
        "name" to l.name.take(60),
        "colorHex" to l.colorHex.take(9),
        "visible" to l.visible,
        "locked" to l.locked
    )

    fun mapToLayer(m: Map<*, *>): ArchLayer = ArchLayer(
        uid = m.str("uid", "arq"),
        name = m.str("name", "Camada"),
        colorHex = m.str("colorHex", "#D4A853"),
        visible = m.boolVal("visible", true),
        locked = m.boolVal("locked", false)
    )

    fun floorToMap(f: FloorLevel): Map<String, Any> = mapOf(
        "levelIndex" to f.levelIndex.toLong(),
        "name" to f.name.take(60),
        "elevationM" to f.elevationM.toDouble(),
        "heightM" to f.heightM.toDouble(),
        "visible" to f.visible
    )

    fun mapToFloor(m: Map<*, *>): FloorLevel = FloorLevel(
        levelIndex = m.intVal("levelIndex"),
        name = m.str("name", "Pavimento"),
        elevationM = m.flt("elevationM"),
        heightM = m.flt("heightM", 3f),
        visible = m.boolVal("visible", true)
    )

    fun cameraToMap(c: SavedCamera): Map<String, Any> = mapOf(
        "uid" to c.uid.take(40),
        "name" to c.name.take(60),
        "yawDeg" to c.yawDeg.toDouble(),
        "pitchDeg" to c.pitchDeg.toDouble(),
        "zoom" to c.zoom.toDouble(),
        "panX" to c.panX.toDouble(),
        "panY" to c.panY.toDouble(),
        "ortho" to c.ortho
    )

    fun mapToCamera(m: Map<*, *>): SavedCamera = SavedCamera(
        uid = m.str("uid", "cam"),
        name = m.str("name", "Vista"),
        yawDeg = m.flt("yawDeg", 38f),
        pitchDeg = m.flt("pitchDeg", 25f),
        zoom = m.flt("zoom", 1f),
        panX = m.flt("panX"),
        panY = m.flt("panY"),
        ortho = m.boolVal("ortho", false)
    )

    fun projectToCreatePayload(userId: String, p: ArchProject): Map<String, Any> {
        val els = p.elements.take(300)
        return mapOf(
            "userId" to userId,
            "name" to p.name.trim().ifBlank { "Novo Projeto" }.take(120),
            "description" to p.description.take(500),
            "folder" to p.folder.take(60),
            "templateKey" to p.templateKey.take(40),
            "unitSystem" to p.unitSystem.name,
            "displayUnit" to p.displayUnit.name,
            "decimalPrecision" to p.decimalPrecision.coerceIn(0, 4).toLong(),
            "sunHour" to p.sunHour.coerceIn(0f, 24f).toDouble(),
            "sunAzimuth" to p.sunAzimuth.coerceIn(0f, 360f).toDouble(),
            "renderMode" to p.renderMode.name,
            "viewportTheme" to p.viewportTheme.name,
            "elementCount" to els.size.toLong(),
            "totalAreaM2" to p.totalAreaM2.coerceIn(0f, 1000000f).toDouble(),
            "floorsCount" to p.floors.size.coerceIn(1, 50).toLong(),
            "elements" to els.map { elementToMap(it) },
            "rooms" to p.rooms.take(100).map { roomToMap(it) },
            "layers" to p.layers.take(40).map { layerToMap(it) },
            "savedCameras" to p.savedCameras.take(20).map { cameraToMap(it) },
            "floors" to p.floors.take(30).map { floorToMap(it) },
            "terrainGrid" to p.terrainGrid.take(100).map { it.toDouble() },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun projectToUpdatePayload(p: ArchProject): Map<String, Any> {
        val els = p.elements.take(300)
        return mapOf(
            "name" to p.name.trim().ifBlank { "Novo Projeto" }.take(120),
            "description" to p.description.take(500),
            "folder" to p.folder.take(60),
            "unitSystem" to p.unitSystem.name,
            "displayUnit" to p.displayUnit.name,
            "decimalPrecision" to p.decimalPrecision.coerceIn(0, 4).toLong(),
            "sunHour" to p.sunHour.coerceIn(0f, 24f).toDouble(),
            "sunAzimuth" to p.sunAzimuth.coerceIn(0f, 360f).toDouble(),
            "renderMode" to p.renderMode.name,
            "viewportTheme" to p.viewportTheme.name,
            "elementCount" to els.size.toLong(),
            "totalAreaM2" to p.totalAreaM2.coerceIn(0f, 1000000f).toDouble(),
            "floorsCount" to p.floors.size.coerceIn(1, 50).toLong(),
            "elements" to els.map { elementToMap(it) },
            "rooms" to p.rooms.take(100).map { roomToMap(it) },
            "layers" to p.layers.take(40).map { layerToMap(it) },
            "savedCameras" to p.savedCameras.take(20).map { cameraToMap(it) },
            "floors" to p.floors.take(30).map { floorToMap(it) },
            "terrainGrid" to p.terrainGrid.take(100).map { it.toDouble() },
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun snapshotToProject(doc: DocumentSnapshot): ArchProject? {
        val data = doc.data ?: return null
        val elements = (data["elements"] as? List<*>)?.mapNotNull {
            (it as? Map<*, *>)?.let(::mapToElement)
        } ?: emptyList()
        val rooms = (data["rooms"] as? List<*>)?.mapNotNull {
            (it as? Map<*, *>)?.let(::mapToRoom)
        } ?: emptyList()
        val layers = (data["layers"] as? List<*>)?.mapNotNull {
            (it as? Map<*, *>)?.let(::mapToLayer)
        } ?: emptyList()
        val cameras = (data["savedCameras"] as? List<*>)?.mapNotNull {
            (it as? Map<*, *>)?.let(::mapToCamera)
        } ?: emptyList()
        val floors = (data["floors"] as? List<*>)?.mapNotNull {
            (it as? Map<*, *>)?.let(::mapToFloor)
        } ?: listOf(FloorLevel(0, "Térreo", 0f, 3f))
        val terrain = (data["terrainGrid"] as? List<*>)?.map { (it as? Number)?.toFloat() ?: 0f }
            ?.takeIf { it.size == 81 } ?: List(81) { 0f }

        return ArchProject(
            id = doc.id,
            userId = data.str("userId"),
            name = data.str("name", "Projeto"),
            description = data.str("description"),
            folder = data.str("folder", "Meus Projetos"),
            templateKey = data.str("templateKey", "modern_villa"),
            unitSystem = safeEnum(data.str("unitSystem"), UnitSystem.METRIC),
            displayUnit = safeEnum(data.str("displayUnit"), DisplayUnit.METERS),
            decimalPrecision = data.intVal("decimalPrecision", 2),
            sunHour = data.flt("sunHour", 15.5f),
            sunAzimuth = data.flt("sunAzimuth", 225f),
            renderMode = safeEnum(data.str("renderMode"), RenderMode.REALISTIC),
            viewportTheme = safeEnum(data.str("viewportTheme"), ViewportTheme.DARK_STUDIO),
            elements = elements,
            rooms = rooms,
            layers = layers,
            savedCameras = cameras,
            floors = floors,
            terrainGrid = terrain,
            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    fun snapshotToVersion(doc: DocumentSnapshot): ProjectVersion? {
        val data = doc.data ?: return null
        val elements = (data["elements"] as? List<*>)?.mapNotNull {
            (it as? Map<*, *>)?.let(::mapToElement)
        } ?: emptyList()
        val rooms = (data["rooms"] as? List<*>)?.mapNotNull {
            (it as? Map<*, *>)?.let(::mapToRoom)
        } ?: emptyList()
        val floors = (data["floors"] as? List<*>)?.mapNotNull {
            (it as? Map<*, *>)?.let(::mapToFloor)
        } ?: emptyList()
        return ProjectVersion(
            id = doc.id,
            projectId = data.str("projectId"),
            label = data.str("label", "Versão"),
            summary = data.str("summary"),
            elementCount = data.intVal("elementCount", elements.size),
            elements = elements,
            rooms = rooms,
            floors = floors,
            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    fun snapshotToMaterial(doc: DocumentSnapshot): MaterialPreset? {
        val data = doc.data ?: return null
        return MaterialPreset(
            id = doc.id,
            name = data.str("name", "Material"),
            category = data.str("category", "Personalizado"),
            colorHex = data.str("colorHex", "#B8B4AC"),
            roughness = data.flt("roughness", 0.5f),
            metallic = data.flt("metallic", 0f),
            opacity = data.flt("opacity", 1f),
            pattern = data.str("pattern", "SOLID"),
            favorite = data.boolVal("favorite", false),
            custom = true
        )
    }
}
