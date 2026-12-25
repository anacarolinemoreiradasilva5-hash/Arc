package com.example.engine

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.model.ArchElement
import com.example.model.ArchProject
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

object ProjectExporter {

    private fun exportDir(context: Context): File =
        File(context.cacheDir, "exports").apply { mkdirs() }

    private fun safeFileName(name: String): String =
        name.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "arqstudio_projeto" }

    /**
     * Generates a valid Wavefront OBJ 3D mesh containing every visible architectural element.
     */
    fun generateObj(project: ArchProject): String {
        val sb = StringBuilder()
        sb.appendLine("# ArqStudio 3D Export — ${project.name}")
        sb.appendLine("# Elementos: ${project.elements.count { it.visible }} | Área: ${project.totalAreaM2} m²")
        var vertexOffset = 1

        project.elements.filter { it.visible }.forEach { el ->
            val safeName = safeFileName(el.name)
            sb.appendLine("\no ${safeName}_${el.uid}")
            val verts = boxVertices(el)
            verts.forEach { v ->
                sb.appendLine(String.format(Locale.US, "v %.4f %.4f %.4f", v.x, v.y, v.z))
            }
            val faces = listOf(
                intArrayOf(0, 1, 2, 3), // bottom
                intArrayOf(4, 7, 6, 5), // top
                intArrayOf(0, 4, 5, 1), // back
                intArrayOf(2, 6, 7, 3), // front
                intArrayOf(0, 3, 7, 4), // left
                intArrayOf(1, 5, 6, 2)  // right
            )
            faces.forEach { f ->
                sb.appendLine("f ${vertexOffset + f[0]} ${vertexOffset + f[1]} ${vertexOffset + f[2]} ${vertexOffset + f[3]}")
            }
            vertexOffset += verts.size
        }
        return sb.toString()
    }

    /**
     * Generates a valid GLTF 2.0 scene hierarchy JSON with node transforms and PBR materials.
     */
    fun generateGltfJson(project: ArchProject): String {
        val visible = project.elements.filter { it.visible }
        val nodes = JSONArray()
        val materials = JSONArray()
        val rootChildren = JSONArray()

        visible.forEachIndexed { idx, el ->
            val rgb = hexToRgbNormalized(el.colorHex)
            materials.put(JSONObject().apply {
                put("name", el.materialId)
                put("pbrMetallicRoughness", JSONObject().apply {
                    put("baseColorFactor", JSONArray().put(rgb[0]).put(rgb[1]).put(rgb[2]).put(el.opacity))
                    put("metallicFactor", el.metallic)
                    put("roughnessFactor", el.roughness)
                })
                if (el.opacity < 0.99f) put("alphaMode", "BLEND")
            })
            nodes.put(JSONObject().apply {
                put("name", el.name)
                put("translation", JSONArray().put(el.x).put(el.y + el.height / 2f).put(el.z))
                put("scale", JSONArray().put(el.width).put(el.height).put(el.depth))
                put("extras", JSONObject().apply {
                    put("uid", el.uid)
                    put("type", el.type.name)
                    put("floorLevel", el.floorLevel)
                    put("roomId", el.roomId)
                    put("aiSource", el.aiSource.name)
                    put("aiConfidence", el.aiConfidence)
                })
            })
            rootChildren.put(idx)
        }

        val root = JSONObject().apply {
            put("asset", JSONObject().apply {
                put("version", "2.0")
                put("generator", "ArqStudio Android 1.0")
            })
            put("scene", 0)
            put("scenes", JSONArray().put(JSONObject().apply {
                put("name", project.name)
                put("nodes", rootChildren)
            }))
            put("nodes", nodes)
            put("materials", materials)
        }
        return root.toString(2)
    }

    /**
     * Generates a complete Architectural Documentation & Material Schedule Markdown Report.
     */
    fun generateReportMarkdown(project: ArchProject): String {
        val sb = StringBuilder()
        val unit = project.displayUnit
        val prec = project.decimalPrecision
        sb.appendLine("# Relatório Arquitetônico — ${project.name}")
        sb.appendLine("_Documento conceitual gerado pelo ArqStudio. Dimensões estimadas por IA requerem validação técnica profissional._\n")
        sb.appendLine("## Resumo do Projeto")
        sb.appendLine("- **Descrição:** ${project.description.ifBlank { "—" }}")
        sb.appendLine("- **Pavimentos:** ${project.floors.size}")
        sb.appendLine("- **Total de Elementos:** ${project.elements.size}")
        sb.appendLine("- **Área Total dos Cômodos:** ${GeometryValidator.formatArea(project.totalAreaM2, unit, prec)}")
        sb.appendLine("- **Unidade:** ${unit.labelPt}\n")

        sb.appendLine("## Quadro de Ambientes")
        sb.appendLine("| Cômodo | Categoria | Pav. | Área | Pé-direito | Volume | Piso |")
        sb.appendLine("|---|---|---|---|---|---|---|")
        project.rooms.forEach { r ->
            sb.appendLine("| ${r.name} | ${r.category} | ${r.floorLevel} | ${GeometryValidator.formatArea(r.areaM2, unit, prec)} | ${GeometryValidator.formatDimension(r.ceilingHeight, unit, prec)} | ${String.format(Locale.US, "%.1f m³", r.volumeM3)} | ${r.floorMaterial} |")
        }

        sb.appendLine("\n## Quantitativo de Materiais")
        val byMat = project.elements.groupBy { it.materialId }
        sb.appendLine("| Material | Elementos | Área Superficial Est. |")
        sb.appendLine("|---|---|---|")
        byMat.forEach { (mat, list) ->
            val area = list.sumOf { (2f * (it.width * it.height + it.width * it.depth + it.height * it.depth)).toDouble() }
            sb.appendLine("| $mat | ${list.size} | ${String.format(Locale.US, "%.1f m²", area)} |")
        }

        sb.appendLine("\n## Tabela de Componentes")
        sb.appendLine("| Nome | Tipo | L x A x P | Pav. | Origem |")
        sb.appendLine("|---|---|---|---|---|")
        project.elements.forEach { e ->
            sb.appendLine("| ${e.name} | ${e.type.labelPt} | ${String.format(Locale.US, "%.2f × %.2f × %.2f m", e.width, e.height, e.depth)} | ${e.floorLevel} | ${e.aiSource.labelPt} (${(e.aiConfidence * 100).toInt()}%) |")
        }
        return sb.toString()
    }

    fun shareTextFile(context: Context, project: ArchProject, extension: String, mimeType: String, content: String) {
        val file = File(exportDir(context), "${safeFileName(project.name)}.$extension")
        file.writeText(content)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "ArqStudio — ${project.name} (.$extension)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Exportar ${extension.uppercase(Locale.ROOT)}"))
    }

    private fun boxVertices(el: ArchElement): List<Vec3> {
        val hw = el.width / 2f
        val hd = el.depth / 2f
        val rad = Math.toRadians(el.rotationY.toDouble())
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        fun rot(lx: Float, ly: Float, lz: Float) = Vec3(
            el.x + lx * c + lz * s,
            el.y + ly,
            el.z - lx * s + lz * c
        )
        return listOf(
            rot(-hw, 0f, -hd),
            rot(hw, 0f, -hd),
            rot(hw, 0f, hd),
            rot(-hw, 0f, hd),
            rot(-hw, el.height, -hd),
            rot(hw, el.height, -hd),
            rot(hw, el.height, hd),
            rot(-hw, el.height, hd)
        )
    }

    private fun hexToRgbNormalized(hex: String): DoubleArray {
        return try {
            val clean = hex.removePrefix("#").take(6)
            val r = clean.substring(0, 2).toInt(16) / 255.0
            val g = clean.substring(2, 4).toInt(16) / 255.0
            val b = clean.substring(4, 6).toInt(16) / 255.0
            doubleArrayOf(r, g, b)
        } catch (_: Exception) {
            doubleArrayOf(0.8, 0.8, 0.8)
        }
    }
}
