package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.model.AiBuildProposal
import com.example.model.AiOperation
import com.example.model.AiReconstructionResult
import com.example.model.AiSourceStatus
import com.example.model.ArchElement
import com.example.model.ArchProject
import com.example.model.ElementType
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val TAG = "ArqAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class ArqAiRepository {

    private val allowedTypes = ElementType.entries.map { it.name }

    private val operationSchema = Schema.obj(
        properties = mapOf(
            "action" to Schema.enumeration(listOf("ADD", "UPDATE", "DELETE"), "Operation type"),
            "targetUid" to Schema.string("UID of existing element for UPDATE/DELETE"),
            "name" to Schema.string("Short Portuguese name for the element"),
            "type" to Schema.enumeration(allowedTypes, "Exact ElementType enum name"),
            "x" to Schema.double("World X center in meters (-15..15)"),
            "y" to Schema.double("Base Y elevation in meters (0..20)"),
            "z" to Schema.double("World Z center in meters (-15..15)"),
            "width" to Schema.double("Width X in meters"),
            "height" to Schema.double("Height Y in meters"),
            "depth" to Schema.double("Depth Z in meters"),
            "rotationY" to Schema.double("Rotation around Y axis in degrees"),
            "floorLevel" to Schema.integer("Floor index (0=ground, 1=upper, -1=basement)"),
            "colorHex" to Schema.string("Hex color like #D6D1C7"),
            "materialId" to Schema.string("Material id: concreto, gesso, madeira_freijo, marmore, granito, tijolo, pedra, aco, latao, vidro, tecido, couro, agua, grama, folhagem, telha"),
            "opacity" to Schema.double("Opacity 0.25..1.0"),
            "aiSource" to Schema.enumeration(listOf("OBSERVED", "INFERRED", "AI_GENERATED")),
            "confidence" to Schema.double("Confidence 0.0..1.0"),
            "notes" to Schema.string("Short explanation or uncertainty note in PT-BR")
        ),
        optionalProperties = listOf("targetUid", "rotationY", "opacity", "notes")
    )

    private val proposalSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string("Clear PT-BR summary of proposed 3D changes"),
            "rationale" to Schema.string("Architectural rationale in PT-BR"),
            "requiresConfirmation" to Schema.boolean("True for major/destructive changes"),
            "operations" to Schema.array(operationSchema, "Primary list of 3D element operations"),
            "alternativeTitle" to Schema.string("Title of optional alternative design"),
            "alternativeOperations" to Schema.array(operationSchema, "Optional alternative operations")
        ),
        optionalProperties = listOf("alternativeTitle", "alternativeOperations")
    )

    private val reconstructionSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Detected building/room title in PT-BR"),
            "summary" to Schema.string("Detailed analysis summary in PT-BR"),
            "scaleBasis" to Schema.string("Explanation of estimated scale & calibration"),
            "estimatedFloors" to Schema.integer("Number of detected floors"),
            "elements" to Schema.array(operationSchema, "Independent editable 3D architectural elements"),
            "warnings" to Schema.array(Schema.string(), "Ambiguous, occluded, or inferred parts needing review")
        )
    )

    private fun buildModel(modelName: String, level: ThinkingLevel, schema: Schema): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryAssistant by lazy { buildModel("gemini-4-hydrogen", ThinkingLevel.LOW, proposalSchema) }
    private val fallbackAssistant by lazy { buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, proposalSchema) }

    private val primaryVision by lazy { buildModel("gemini-4-hydrogen", ThinkingLevel.LOW, reconstructionSchema) }
    private val fallbackVision by lazy { buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, reconstructionSchema) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun interpretConstructionCommand(
        command: String,
        project: ArchProject,
        selectedElement: ArchElement?,
        generateAlternative: Boolean,
        onStatus: (String) -> Unit = {}
    ): AiBuildProposal {
        val sceneContext = project.elements.take(40).joinToString("\n") { el ->
            "- uid=${el.uid} | ${el.name} | type=${el.type.name} | pos=(${"%.1f".format(el.x)},${"%.1f".format(el.y)},${"%.1f".format(el.z)}) | dim=(${"%.1f".format(el.width)}x${"%.1f".format(el.height)}x${"%.1f".format(el.depth)}) | floor=${el.floorLevel} | color=${el.colorHex}"
        }
        val selectedCtx = selectedElement?.let {
            "ELEMENTO SELECIONADO: uid=${it.uid}, nome='${it.name}', tipo=${it.type.name}, pos=(${it.x},${it.y},${it.z}), dim=(${it.width}x${it.height}x${it.depth}), pav=${it.floorLevel}, cor=${it.colorHex}, material=${it.materialId}"
        } ?: "Nenhum elemento selecionado."

        val prompt = """
            Você é o Arquiteto 3D Chefe do ArqStudio. Responda EXCLUSIVAMENTE em JSON válido em Português Brasileiro.
            Regra essencial: PRESERVE os elementos existentes não mencionados pelo usuário. Não reconstrua o projeto inteiro se o pedido for pontual.
            Se houver um elemento selecionado, interprete o comando em relação a ele, salvo indicação contrária.
            Use coordenadas reais em metros (X lateral, Y altura a partir do piso 0, Z profundidade).
            Para UPDATE ou DELETE, use exatamente o targetUid do elemento existente.
            ${if (generateAlternative) "Gere também uma alternativa criativa em alternativeTitle e alternativeOperations para comparação A/B." else ""}

            PROJETO ATUAL: ${project.name} (${project.floors.size} pavimentos, ${project.elements.size} elementos)
            $selectedCtx
            ELEMENTOS EXISTENTES:
            $sceneContext

            COMANDO DO USUÁRIO:
            "$command"
        """.trimIndent()

        onStatus("Interpretando comando com IA...")
        val jsonStr = runWithFallback(primaryAssistant, fallbackAssistant) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val d = chunk.text
                if (!d.isNullOrEmpty()) {
                    buf.append(d)
                    onStatus("Gerando operações 3D (${buf.length} chars)...")
                }
            }
            buf.toString()
        }
        return parseProposal(jsonStr)
    }

    suspend fun reconstructFromPhotos(
        bitmaps: List<Bitmap>,
        tags: List<String>,
        calibrationNote: String,
        instructions: String,
        onStatus: (String) -> Unit = {}
    ): AiReconstructionResult {
        require(bitmaps.isNotEmpty()) { "Selecione ao menos uma fotografia." }
        val taggedDesc = tags.mapIndexed { idx, tag -> "Foto ${idx + 1}: $tag" }.joinToString(", ")

        val promptContent = content {
            text(
                """
                Você é o sistema AI Photo-to-Build do ArqStudio. Analise as fotografias arquitetônicas enviadas ($taggedDesc) e reconstrua uma ESTRUTURA 3D REAL composta por elementos arquitetônicos INDEPENDENTES e editáveis (paredes, lajes, telhados, portas, janelas, colunas, escadas, mobiliário, vegetação, piscina).
                REGRAS CRÍTICAS:
                1. NUNCA represente uma janela ou porta apenas como textura — crie um elemento DOOR_* ou WINDOW_* independente posicionado na fachada!
                2. Combine informações de múltiplas fotos sem duplicar elementos.
                3. Diferencie rigorosamente elementos claramente visíveis ("OBSERVED") de partes ocultas/inferidas como fachada posterior ou dimensões estimadas ("INFERRED").
                4. Forneça um score realista de confiança (0.35 a 0.95) e notas breves em português.
                5. Calibração fornecida pelo usuário: ${calibrationNote.ifBlank { "Nenhuma — estime escala plausível (pé-direito típico ~2.9m, porta ~2.10m)." }}
                6. Instruções adicionais: ${instructions.ifBlank { "Reconstruir fielmente volumes, aberturas, telhado e materiais." }}
                Use coordenadas centradas próximas de (0, 0, 0) em metros. Não exceda 35 elementos.
                """.trimIndent()
            )
            bitmaps.take(4).forEach { bmp ->
                image(downscaleForAi(bmp))
            }
        }

        onStatus("Analisando ${bitmaps.size} fotografia(s)...")
        val jsonStr = runWithFallback(primaryVision, fallbackVision) { model ->
            val buf = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val d = chunk.text
                if (!d.isNullOrEmpty()) {
                    buf.append(d)
                    onStatus("Reconstruindo geometria 3D (${buf.length} chars)...")
                }
            }
            buf.toString()
        }
        return parseReconstruction(jsonStr)
    }

    private fun downscaleForAi(src: Bitmap, maxDim: Int = 1024): Bitmap {
        val w = src.width
        val h = src.height
        val longest = maxOf(w, h)
        if (longest <= maxDim) return src
        val ratio = maxDim.toFloat() / longest
        return Bitmap.createScaledBitmap(src, (w * ratio).toInt().coerceAtLeast(1), (h * ratio).toInt().coerceAtLeast(1), true)
    }

    private fun parseProposal(raw: String): AiBuildProposal {
        val json = JSONObject(raw)
        return AiBuildProposal(
            summary = json.optString("summary", "Alterações propostas pela IA."),
            rationale = json.optString("rationale", ""),
            requiresConfirmation = json.optBoolean("requiresConfirmation", true),
            operations = parseOperations(json.optJSONArray("operations")),
            alternativeTitle = json.optString("alternativeTitle", ""),
            alternativeOperations = parseOperations(json.optJSONArray("alternativeOperations"))
        )
    }

    private fun parseReconstruction(raw: String): AiReconstructionResult {
        val json = JSONObject(raw)
        val ops = parseOperations(json.optJSONArray("elements"))
        val elements = ops.map { op -> operationToElement(op, forceAiBadge = true) }
        val warningsArr = json.optJSONArray("warnings")
        val warnings = if (warningsArr != null) {
            (0 until warningsArr.length()).map { warningsArr.getString(it) }
        } else emptyList()

        return AiReconstructionResult(
            title = json.optString("title", "Construção Reconstruída"),
            summary = json.optString("summary", "Estrutura 3D editável gerada a partir das fotografias."),
            scaleBasis = json.optString("scaleBasis", "Escala estimada — valide as dimensões manualmente."),
            estimatedFloors = json.optInt("estimatedFloors", 1).coerceIn(1, 10),
            elements = elements,
            warnings = warnings
        )
    }

    private fun parseOperations(arr: JSONArray?): List<AiOperation> {
        if (arr == null) return emptyList()
        val list = mutableListOf<AiOperation>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list += AiOperation(
                action = o.optString("action", "ADD"),
                targetUid = o.optString("targetUid", ""),
                name = o.optString("name", "Elemento IA"),
                type = o.optString("type", ElementType.WALL_STRAIGHT.name),
                x = o.optDouble("x", 0.0).toFloat(),
                y = o.optDouble("y", 0.0).toFloat(),
                z = o.optDouble("z", 0.0).toFloat(),
                width = o.optDouble("width", 2.0).toFloat().coerceIn(0.05f, 40f),
                height = o.optDouble("height", 2.5).toFloat().coerceIn(0.05f, 30f),
                depth = o.optDouble("depth", 0.25).toFloat().coerceIn(0.05f, 40f),
                rotationY = o.optDouble("rotationY", 0.0).toFloat(),
                floorLevel = o.optInt("floorLevel", 0),
                colorHex = o.optString("colorHex", "#D6D1C7").takeIf { it.startsWith("#") } ?: "#D6D1C7",
                materialId = o.optString("materialId", "concreto"),
                opacity = o.optDouble("opacity", 1.0).toFloat().coerceIn(0.25f, 1.0f),
                aiSource = o.optString("aiSource", "INFERRED"),
                confidence = o.optDouble("confidence", 0.78).toFloat().coerceIn(0.1f, 1.0f),
                notes = o.optString("notes", "")
            )
        }
        return list
    }

    fun operationToElement(op: AiOperation, forceAiBadge: Boolean = false): ArchElement {
        val elType = ElementType.entries.firstOrNull { it.name == op.type } ?: ElementType.SHAPE_CUBE
        val aiStatus = when (op.aiSource) {
            "OBSERVED" -> AiSourceStatus.OBSERVED
            "INFERRED" -> AiSourceStatus.INFERRED
            else -> if (forceAiBadge) AiSourceStatus.INFERRED else AiSourceStatus.AI_GENERATED
        }
        val layer = when (elType.category) {
            com.example.model.ElementCategory.TERRAIN -> "terreno"
            com.example.model.ElementCategory.DOOR, com.example.model.ElementCategory.WINDOW -> "esquadrias"
            com.example.model.ElementCategory.ROOF -> "cobertura"
            com.example.model.ElementCategory.FURNITURE, com.example.model.ElementCategory.APPLIANCE, com.example.model.ElementCategory.DECOR -> "interiores"
            com.example.model.ElementCategory.LIGHTING -> "iluminacao"
            com.example.model.ElementCategory.LANDSCAPE, com.example.model.ElementCategory.POOL -> "paisagismo"
            com.example.model.ElementCategory.STAIR, com.example.model.ElementCategory.RAMP, com.example.model.ElementCategory.COLUMN, com.example.model.ElementCategory.BEAM -> "estrutura"
            else -> "arq"
        }
        return ArchElement(
            uid = "ai_${UUID.randomUUID().toString().take(8)}",
            name = op.name.ifBlank { elType.labelPt },
            type = elType,
            x = op.x,
            y = op.y,
            z = op.z,
            width = op.width,
            height = op.height,
            depth = op.depth,
            rotationY = op.rotationY,
            floorLevel = op.floorLevel,
            layerId = layer,
            materialId = op.materialId,
            colorHex = op.colorHex,
            opacity = if (elType.category == com.example.model.ElementCategory.WINDOW) minOf(op.opacity, 0.42f) else op.opacity,
            aiSource = aiStatus,
            aiConfidence = op.confidence,
            aiNotes = op.notes,
            approved = aiStatus != AiSourceStatus.INFERRED
        )
    }
}
