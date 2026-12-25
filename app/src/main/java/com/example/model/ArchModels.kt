package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UnitSystem(val labelPt: String) {
    METRIC("Métrico"),
    IMPERIAL("Imperial")
}

enum class DisplayUnit(val symbol: String, val labelPt: String, val factorFromMeters: Double) {
    METERS("m", "Metros (m)", 1.0),
    CENTIMETERS("cm", "Centímetros (cm)", 100.0),
    MILLIMETERS("mm", "Milímetros (mm)", 1000.0),
    FEET("ft", "Pés (ft)", 3.28084),
    INCHES("in", "Polegadas (in)", 39.3701)
}

enum class RenderMode(val labelPt: String) {
    REALISTIC("Realista"),
    SHADED("Sombreado"),
    WIREFRAME("Aramado"),
    BLUEPRINT("Planta Técnica")
}

enum class ViewportTheme(val labelPt: String) {
    DARK_STUDIO("Estúdio Escuro"),
    BLUEPRINT_LIGHT("Blueprint Claro")
}

enum class CameraPreset(val labelPt: String, val yawDeg: Float, val pitchDeg: Float, val ortho: Boolean = false) {
    PERSPECTIVE("Perspectiva", 38f, 26f, false),
    ISOMETRIC("Isométrica", 45f, 35.26f, true),
    TOP_PLAN("Planta Baixa", 0f, 89f, true),
    FRONT("Fachada Frontal", 0f, 2f, true),
    BACK("Fachada Posterior", 180f, 2f, true),
    LEFT("Lateral Esquerda", -90f, 2f, true),
    RIGHT("Lateral Direita", 90f, 2f, true),
    FIRST_PERSON("1ª Pessoa", 25f, 4f, false)
}

enum class ElementCategory(val labelPt: String) {
    TERRAIN("Terreno"),
    FOUNDATION("Fundações"),
    WALL("Paredes"),
    FLOOR("Pisos"),
    CEILING("Tetos"),
    ROOF("Telhados"),
    DOOR("Portas"),
    WINDOW("Janelas"),
    STAIR("Escadas"),
    RAMP("Rampas"),
    COLUMN("Colunas"),
    BEAM("Vigas"),
    FURNITURE("Mobiliário"),
    APPLIANCE("Eletros"),
    LIGHTING("Iluminação"),
    DECOR("Decoração"),
    LANDSCAPE("Paisagismo"),
    POOL("Piscinas"),
    SHAPE("Formas 3D")
}

enum class ElementType(val category: ElementCategory, val labelPt: String) {
    // Structural & Envelope
    TERRAIN_PAD(ElementCategory.TERRAIN, "Platô de Terreno"),
    FOUNDATION_SLAB(ElementCategory.FOUNDATION, "Sapata / Fundação"),
    WALL_STRAIGHT(ElementCategory.WALL, "Parede Reta"),
    WALL_CURVED(ElementCategory.WALL, "Parede Curva"),
    WALL_LOW(ElementCategory.WALL, "Mureta / Guarda-corpo"),
    FLOOR_SLAB(ElementCategory.FLOOR, "Piso / Laje"),
    FLOOR_DECK(ElementCategory.FLOOR, "Deck de Madeira"),
    CEILING_FLAT(ElementCategory.CEILING, "Teto / Forro Plano"),
    ROOF_FLAT(ElementCategory.ROOF, "Telhado Plano"),
    ROOF_GABLE(ElementCategory.ROOF, "Telhado 2 Águas"),
    ROOF_HIP(ElementCategory.ROOF, "Telhado 4 Águas"),
    ROOF_SHED(ElementCategory.ROOF, "Telhado 1 Água"),
    ROOF_PYRAMID(ElementCategory.ROOF, "Telhado Piramidal"),
    ROOF_CONE(ElementCategory.ROOF, "Telhado Cônico"),
    ROOF_MANSARD(ElementCategory.ROOF, "Telhado Mansarda"),
    ROOF_ARCHED(ElementCategory.ROOF, "Telhado Abobadado"),

    // Openings
    DOOR_SINGLE(ElementCategory.DOOR, "Porta Simples"),
    DOOR_DOUBLE(ElementCategory.DOOR, "Porta Dupla"),
    DOOR_PIVOT(ElementCategory.DOOR, "Porta Pivotante"),
    DOOR_SLIDING(ElementCategory.DOOR, "Porta de Correr"),
    DOOR_ARCHED(ElementCategory.DOOR, "Porta Arqueada"),
    DOOR_GARAGE(ElementCategory.DOOR, "Portão de Garagem"),
    WINDOW_RECT(ElementCategory.WINDOW, "Janela Retangular"),
    WINDOW_PANORAMIC(ElementCategory.WINDOW, "Janela Panorâmica"),
    WINDOW_SLIDING(ElementCategory.WINDOW, "Janela de Correr"),
    WINDOW_ARCHED(ElementCategory.WINDOW, "Janela Arqueada"),
    WINDOW_ROUND(ElementCategory.WINDOW, "Janela Circular"),
    WINDOW_BAY(ElementCategory.WINDOW, "Bay Window"),

    // Circulation & Structure
    STAIR_STRAIGHT(ElementCategory.STAIR, "Escada Reta"),
    STAIR_L(ElementCategory.STAIR, "Escada em L"),
    STAIR_U(ElementCategory.STAIR, "Escada em U"),
    STAIR_SPIRAL(ElementCategory.STAIR, "Escada Helicoidal"),
    RAMP_STRAIGHT(ElementCategory.RAMP, "Rampa Acessível"),
    COLUMN_SQUARE(ElementCategory.COLUMN, "Coluna Quadrada"),
    COLUMN_ROUND(ElementCategory.COLUMN, "Coluna Cilíndrica"),
    BEAM_STRUCTURAL(ElementCategory.BEAM, "Viga Estrutural"),
    ELEVATOR_SHAFT(ElementCategory.STAIR, "Elevador"),

    // Furniture
    SOFA(ElementCategory.FURNITURE, "Sofá"),
    ARMCHAIR(ElementCategory.FURNITURE, "Poltrona"),
    DINING_TABLE(ElementCategory.FURNITURE, "Mesa de Jantar"),
    COFFEE_TABLE(ElementCategory.FURNITURE, "Mesa de Centro"),
    CHAIR(ElementCategory.FURNITURE, "Cadeira"),
    BED_QUEEN(ElementCategory.FURNITURE, "Cama de Casal"),
    BED_SINGLE(ElementCategory.FURNITURE, "Cama de Solteiro"),
    WARDROBE(ElementCategory.FURNITURE, "Armário / Guarda-Roupa"),
    BOOKSHELF(ElementCategory.FURNITURE, "Estante"),
    DESK(ElementCategory.FURNITURE, "Escrivaninha"),
    KITCHEN_COUNTER(ElementCategory.FURNITURE, "Bancada / Ilha"),
    CABINET(ElementCategory.FURNITURE, "Gabinete"),

    // Appliances & Bath
    FRIDGE(ElementCategory.APPLIANCE, "Geladeira"),
    STOVE(ElementCategory.APPLIANCE, "Fogão / Cooktop"),
    TOILET(ElementCategory.APPLIANCE, "Vaso Sanitário"),
    BATHTUB(ElementCategory.APPLIANCE, "Banheira"),
    SHOWER_BOX(ElementCategory.APPLIANCE, "Box de Chuveiro"),
    SINK_VANITY(ElementCategory.APPLIANCE, "Pia / Lavatório"),

    // Lighting
    LAMP_PENDANT(ElementCategory.LIGHTING, "Luminária Pendente"),
    LAMP_FLOOR(ElementCategory.LIGHTING, "Luminária de Piso"),
    LED_STRIP(ElementCategory.LIGHTING, "Fita LED"),
    SPOT_LIGHT(ElementCategory.LIGHTING, "Spot Embutido"),

    // Decor
    RUG(ElementCategory.DECOR, "Tapete"),
    WALL_ART(ElementCategory.DECOR, "Quadro Decorativo"),
    MIRROR(ElementCategory.DECOR, "Espelho"),
    CURTAIN(ElementCategory.DECOR, "Cortina"),

    // Landscape & Exterior
    TREE_DECIDUOUS(ElementCategory.LANDSCAPE, "Árvore Copada"),
    TREE_PINE(ElementCategory.LANDSCAPE, "Pinheiro"),
    SHRUB(ElementCategory.LANDSCAPE, "Arbusto"),
    HEDGE(ElementCategory.LANDSCAPE, "Cerca Viva"),
    FLOWER_BED(ElementCategory.LANDSCAPE, "Canteiro de Flores"),
    FOUNTAIN(ElementCategory.LANDSCAPE, "Fonte d'Água"),
    POOL_RECT(ElementCategory.POOL, "Piscina"),
    PATH_STONE(ElementCategory.LANDSCAPE, "Caminho de Pedra"),

    // Advanced Geometry Primitives
    SHAPE_CUBE(ElementCategory.SHAPE, "Cubo / Bloco"),
    SHAPE_CYLINDER(ElementCategory.SHAPE, "Cilindro"),
    SHAPE_SPHERE(ElementCategory.SHAPE, "Esfera"),
    SHAPE_CONE(ElementCategory.SHAPE, "Cone"),
    SHAPE_PYRAMID(ElementCategory.SHAPE, "Pirâmide"),
    SHAPE_PRISM(ElementCategory.SHAPE, "Prisma"),
    SHAPE_ARCH(ElementCategory.SHAPE, "Arco Estrutural")
}

enum class AiSourceStatus(val labelPt: String) {
    MANUAL("Manual"),
    AI_GENERATED("IA"),
    OBSERVED("Observado"),
    INFERRED("Inferido")
}

data class SubPart(
    val name: String,
    val colorHex: String,
    val materialName: String,
    val thickness: Float = 0.05f
)

data class ArchElement(
    val uid: String,
    val name: String,
    val type: ElementType,
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    val width: Float = 1f,
    val height: Float = 1f,
    val depth: Float = 1f,
    val rotationY: Float = 0f,
    val slopeDeg: Float = 0f,
    val thickness: Float = 0.15f,
    val floorLevel: Int = 0,
    val roomId: String = "",
    val layerId: String = "arq",
    val materialId: String = "concreto",
    val colorHex: String = "#D6D1C7",
    val secondaryColorHex: String = "#525E70",
    val roughness: Float = 0.65f,
    val metallic: Float = 0.05f,
    val opacity: Float = 1.0f,
    val emissive: Float = 0f,
    val sillHeight: Float = 0.9f,
    val curveSegments: Int = 1,
    val stepCount: Int = 12,
    val locked: Boolean = false,
    val visible: Boolean = true,
    val aiSource: AiSourceStatus = AiSourceStatus.MANUAL,
    val aiConfidence: Float = 1.0f,
    val aiNotes: String = "",
    val approved: Boolean = true,
    val subParts: List<SubPart> = emptyList()
)

data class ArchRoom(
    val uid: String,
    val name: String,
    val category: String,
    val floorLevel: Int = 0,
    val x: Float = 0f,
    val z: Float = 0f,
    val width: Float = 4f,
    val depth: Float = 4f,
    val ceilingHeight: Float = 2.9f,
    val floorMaterial: String = "Porcelanato",
    val wallMaterial: String = "Gesso Branco",
    val visible: Boolean = true,
    val zone: String = "Social"
) {
    val areaM2: Float get() = width * depth
    val perimeterM: Float get() = 2f * (width + depth)
    val volumeM3: Float get() = areaM2 * ceilingHeight
}

data class ArchLayer(
    val uid: String,
    val name: String,
    val colorHex: String = "#D4A853",
    val visible: Boolean = true,
    val locked: Boolean = false
)

data class FloorLevel(
    val levelIndex: Int,
    val name: String,
    val elevationM: Float,
    val heightM: Float = 3.0f,
    val visible: Boolean = true
)

data class SavedCamera(
    val uid: String,
    val name: String,
    val yawDeg: Float,
    val pitchDeg: Float,
    val zoom: Float,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val ortho: Boolean = false
)

data class MaterialPreset(
    val id: String,
    val name: String,
    val category: String,
    val colorHex: String,
    val roughness: Float,
    val metallic: Float,
    val opacity: Float = 1f,
    val pattern: String = "SOLID",
    val favorite: Boolean = false,
    val custom: Boolean = false
)

data class ValidationIssue(
    val severity: String, // "INFO", "WARNING", "ERROR"
    val title: String,
    val detail: String,
    val elementUid: String? = null
)

data class ArchProject(
    val id: String = "",
    val userId: String = "",
    val name: String = "Novo Projeto",
    val description: String = "",
    val folder: String = "Meus Projetos",
    val templateKey: String = "modern_villa",
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val displayUnit: DisplayUnit = DisplayUnit.METERS,
    val decimalPrecision: Int = 2,
    val sunHour: Float = 15.5f,
    val sunAzimuth: Float = 225f,
    val renderMode: RenderMode = RenderMode.REALISTIC,
    val viewportTheme: ViewportTheme = ViewportTheme.DARK_STUDIO,
    val elements: List<ArchElement> = emptyList(),
    val rooms: List<ArchRoom> = emptyList(),
    val layers: List<ArchLayer> = emptyList(),
    val savedCameras: List<SavedCamera> = emptyList(),
    val floors: List<FloorLevel> = emptyList(),
    val terrainGrid: List<Float> = List(81) { 0f },
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val totalAreaM2: Float get() = rooms.sumOf { it.areaM2.toDouble() }.toFloat()
        .takeIf { it > 0f }
        ?: elements.filter { it.type == ElementType.FLOOR_SLAB }.sumOf { (it.width * it.depth).toDouble() }.toFloat()
}

data class ProjectVersion(
    val id: String = "",
    val projectId: String = "",
    val label: String = "",
    val summary: String = "",
    val elementCount: Int = 0,
    val elements: List<ArchElement> = emptyList(),
    val rooms: List<ArchRoom> = emptyList(),
    val floors: List<FloorLevel> = emptyList(),
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val defaultUnit: String = DisplayUnit.METERS.name,
    val defaultTheme: String = ViewportTheme.DARK_STUDIO.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

// AI Models
data class AiOperation(
    val action: String, // "ADD", "UPDATE", "DELETE"
    val targetUid: String = "",
    val name: String = "",
    val type: String = "",
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    val width: Float = 2f,
    val height: Float = 2.8f,
    val depth: Float = 0.2f,
    val rotationY: Float = 0f,
    val floorLevel: Int = 0,
    val colorHex: String = "#D6D1C7",
    val materialId: String = "concreto",
    val opacity: Float = 1f,
    val aiSource: String = "INFERRED",
    val confidence: Float = 0.8f,
    val notes: String = ""
)

data class AiBuildProposal(
    val summary: String,
    val rationale: String,
    val requiresConfirmation: Boolean,
    val operations: List<AiOperation>,
    val alternativeTitle: String = "",
    val alternativeOperations: List<AiOperation> = emptyList()
)

data class AiReconstructionResult(
    val title: String,
    val summary: String,
    val scaleBasis: String,
    val estimatedFloors: Int,
    val elements: List<ArchElement>,
    val warnings: List<String>
)

data class UploadedPhotoRef(
    val id: String,
    val uriString: String,
    val tag: String // "Fachada Frontal", "Lateral", "Posterior", "Interior", "Aérea", "Planta"
)

data class CameraState(
    val yawDeg: Float = 38f,
    val pitchDeg: Float = 26f,
    val zoom: Float = 1.0f,
    val targetX: Float = 0f,
    val targetY: Float = 1.8f,
    val targetZ: Float = 0f,
    val ortho: Boolean = false,
    val sectionCutY: Float = 20f,
    val explodedFactor: Float = 0f,
    val showGrid: Boolean = true,
    val showDimensions: Boolean = true,
    val showRoomLabels: Boolean = true,
    val showShadows: Boolean = true,
    val hideCeilings: Boolean = false,
    val snapEnabled: Boolean = true,
    val snapStepM: Float = 0.25f
)

enum class ViewportToolMode(val labelPt: String) {
    SELECT("Selecionar"),
    MOVE("Mover"),
    ROTATE("Rotacionar"),
    RESIZE("Escalar"),
    TERRAIN_SCULPT("Esculpir Terreno")
}

data class StudioPreferences(
    val lastProjectId: String? = null
)
