package com.example.engine

import com.example.model.AiSourceStatus
import com.example.model.ArchElement
import com.example.model.ArchProject
import com.example.model.DisplayUnit
import com.example.model.ElementCategory
import com.example.model.ValidationIssue
import java.util.Locale
import kotlin.math.abs

object GeometryValidator {

    fun formatDimension(meters: Float, unit: DisplayUnit, precision: Int): String {
        val converted = meters * unit.factorFromMeters
        return String.format(Locale.forLanguageTag("pt-BR"), "%.${precision}f %s", converted, unit.symbol)
    }

    fun formatArea(areaM2: Float, unit: DisplayUnit, precision: Int): String {
        val factor = unit.factorFromMeters * unit.factorFromMeters
        val suffix = when (unit) {
            DisplayUnit.METERS -> "m²"
            DisplayUnit.CENTIMETERS -> "cm²"
            DisplayUnit.MILLIMETERS -> "mm²"
            DisplayUnit.FEET -> "ft²"
            DisplayUnit.INCHES -> "in²"
        }
        return String.format(Locale.forLanguageTag("pt-BR"), "%.${precision}f %s", areaM2 * factor, suffix)
    }

    fun validate(project: ArchProject): List<ValidationIssue> {
        val issues = mutableListOf<ValidationIssue>()
        val els = project.elements.filter { it.visible }

        // 1. Check for duplicate / overlapping elements
        for (i in els.indices) {
            val a = els[i]
            if (a.type.category == ElementCategory.TERRAIN || a.type.category == ElementCategory.DECOR) continue
            for (j in i + 1 until els.size) {
                val b = els[j]
                if (a.floorLevel != b.floorLevel) continue
                if (a.type == b.type &&
                    abs(a.x - b.x) < 0.08f &&
                    abs(a.y - b.y) < 0.08f &&
                    abs(a.z - b.z) < 0.08f
                ) {
                    issues += ValidationIssue(
                        severity = "WARNING",
                        title = "Objeto duplicado detectado",
                        detail = "${a.name} e ${b.name} ocupam praticamente a mesma posição.",
                        elementUid = a.uid
                    )
                }
            }
        }

        // 2. Check for elements missing material/color or invalid dimensions
        for (e in els) {
            if (e.width <= 0.01f || e.height <= 0.01f || e.depth <= 0.01f) {
                issues += ValidationIssue(
                    severity = "ERROR",
                    title = "Dimensão inválida",
                    detail = "${e.name} possui dimensão nula ou negativa.",
                    elementUid = e.uid
                )
            }
            if (e.colorHex.isBlank() || e.materialId.isBlank()) {
                issues += ValidationIssue(
                    severity = "INFO",
                    title = "Sem material definido",
                    detail = "${e.name} não possui material PBR atribuído.",
                    elementUid = e.uid
                )
            }
            if (e.aiSource == AiSourceStatus.INFERRED && !e.approved) {
                issues += ValidationIssue(
                    severity = "INFO",
                    title = "Revisão pendente (IA)",
                    detail = "${e.name} foi inferido por fotografia (${(e.aiConfidence * 100).toInt()}%) e aguarda aprovação.",
                    elementUid = e.uid
                )
            }
        }

        // 3. Check openings without nearby wall
        val walls = els.filter { it.type.category == ElementCategory.WALL }
        els.filter { it.type.category == ElementCategory.DOOR || it.type.category == ElementCategory.WINDOW }
            .forEach { op ->
                val nearWall = walls.any { w ->
                    w.floorLevel == op.floorLevel &&
                        abs(w.x - op.x) <= (w.width / 2f + op.width / 2f + 0.5f) &&
                        abs(w.z - op.z) <= (w.depth / 2f + op.depth / 2f + 0.5f)
                }
                if (!nearWall && walls.isNotEmpty()) {
                    issues += ValidationIssue(
                        severity = "WARNING",
                        title = "Abertura sem parede próxima",
                        detail = "${op.name} não está alinhada a uma parede no pavimento ${op.floorLevel}.",
                        elementUid = op.uid
                    )
                }
            }

        // 4. Check disconnected walls hint
        if (walls.size >= 3) {
            val isolated = walls.filter { w ->
                val others = walls.filter { it.uid != w.uid && it.floorLevel == w.floorLevel }
                others.none { o ->
                    val dx = abs(w.x - o.x)
                    val dz = abs(w.z - o.z)
                    dx <= (w.width + o.width) * 0.58f && dz <= (w.depth + o.depth) * 0.58f
                }
            }
            isolated.take(3).forEach { w ->
                issues += ValidationIssue(
                    severity = "INFO",
                    title = "Parede isolada",
                    detail = "${w.name} não toca outras paredes neste pavimento.",
                    elementUid = w.uid
                )
            }
        }

        if (issues.isEmpty()) {
            issues += ValidationIssue(
                severity = "INFO",
                title = "Geometria íntegra",
                detail = "Nenhuma duplicação, dimensão inválida ou abertura desalinhada detectada."
            )
        }

        return issues
    }
}
