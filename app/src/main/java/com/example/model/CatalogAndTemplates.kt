package com.example.model

import java.util.UUID

data class CatalogItem(
    val type: ElementType,
    val defaultWidth: Float,
    val defaultHeight: Float,
    val defaultDepth: Float,
    val defaultColor: String,
    val defaultMaterialId: String,
    val defaultLayerId: String,
    val description: String,
    val defaultSubParts: List<SubPart> = emptyList()
)

object CatalogLibrary {
    val defaultMaterials: List<MaterialPreset> = listOf(
        MaterialPreset("concreto", "Concreto Aparente", "Estrutural", "#B8B4AC", 0.85f, 0.05f, 1f, "CONCRETE"),
        MaterialPreset("cimento", "Cimento Queimado", "Pisos", "#8F9499", 0.55f, 0.08f, 1f, "CONCRETE"),
        MaterialPreset("gesso", "Gesso Branco", "Paredes", "#EAE6DE", 0.90f, 0.0f, 1f, "SOLID"),
        MaterialPreset("madeira_freijo", "Madeira Freijó", "Madeiras", "#9C6F44", 0.62f, 0.0f, 1f, "WOOD"),
        MaterialPreset("madeira_ebano", "Madeira Ébano", "Madeiras", "#3D2B1F", 0.55f, 0.0f, 1f, "WOOD"),
        MaterialPreset("marmore", "Mármore Carrara", "Pedras", "#E8E6E1", 0.18f, 0.05f, 1f, "MARBLE"),
        MaterialPreset("granito", "Granito Preto", "Pedras", "#2E3238", 0.22f, 0.12f, 1f, "GRANITE"),
        MaterialPreset("tijolo", "Tijolo Aparente", "Alvenaria", "#A4533C", 0.88f, 0.0f, 1f, "BRICK"),
        MaterialPreset("pedra", "Pedra Natural", "Pedras", "#7F7A70", 0.92f, 0.0f, 1f, "STONE"),
        MaterialPreset("aco", "Aço Escovado", "Metais", "#6B7280", 0.32f, 0.85f, 1f, "METAL"),
        MaterialPreset("latao", "Latão Dourado", "Metais", "#D4A853", 0.25f, 0.92f, 1f, "METAL"),
        MaterialPreset("vidro", "Vidro Cristal", "Vidros", "#93C5FD", 0.05f, 0.10f, 0.38f, "GLASS"),
        MaterialPreset("vidro_fume", "Vidro Fumê", "Vidros", "#334155", 0.08f, 0.15f, 0.50f, "GLASS"),
        MaterialPreset("ceramica", "Cerâmica Terracota", "Revestimentos", "#C46A4E", 0.72f, 0.0f, 1f, "TILE"),
        MaterialPreset("porcelanato", "Porcelanato Areia", "Pisos", "#D8D0C5", 0.28f, 0.02f, 1f, "TILE"),
        MaterialPreset("tecido", "Linho Natural", "Tecidos", "#C9C0B1", 0.95f, 0.0f, 1f, "FABRIC"),
        MaterialPreset("couro", "Couro Caramelo", "Tecidos", "#8B5A2B", 0.48f, 0.0f, 1f, "SOLID"),
        MaterialPreset("agua", "Água Cristalina", "Paisagismo", "#0EA5E9", 0.08f, 0.10f, 0.70f, "WATER"),
        MaterialPreset("grama", "Grama Natural", "Paisagismo", "#3F7D4C", 0.95f, 0.0f, 1f, "GRASS"),
        MaterialPreset("folhagem", "Folhagem Viva", "Paisagismo", "#2D6A4F", 0.88f, 0.0f, 1f, "GRASS"),
        MaterialPreset("telha", "Telha Cerâmica", "Cobertura", "#8F4733", 0.78f, 0.0f, 1f, "TILE")
    )

    val items: List<CatalogItem> = listOf(
        // Terreno & Fundações
        CatalogItem(ElementType.TERRAIN_PAD, 16f, 0.4f, 14f, "#3F7D4C", "grama", "terreno", "Platô plano nivelável para implantação."),
        CatalogItem(ElementType.FOUNDATION_SLAB, 10f, 0.5f, 8f, "#7F7A70", "concreto", "estrutura", "Fundação em radier de concreto armado."),

        // Paredes
        CatalogItem(ElementType.WALL_STRAIGHT, 4.0f, 3.0f, 0.20f, "#EAE6DE", "gesso", "arq", "Parede reta editável com espessura real."),
        CatalogItem(ElementType.WALL_CURVED, 4.2f, 3.0f, 0.20f, "#D6D1C7", "concreto", "arq", "Parede curva segmentada com raio livre."),
        CatalogItem(ElementType.WALL_LOW, 3.5f, 1.05f, 0.15f, "#93C5FD", "vidro", "arq", "Mureta ou guarda-corpo envidraçado."),

        // Pisos & Tetos
        CatalogItem(ElementType.FLOOR_SLAB, 6.0f, 0.22f, 5.0f, "#D8D0C5", "porcelanato", "arq", "Laje ou piso com acabamento PBR."),
        CatalogItem(ElementType.FLOOR_DECK, 4.5f, 0.18f, 3.5f, "#9C6F44", "madeira_freijo", "paisagismo", "Deck externo em réguas de madeira."),
        CatalogItem(ElementType.CEILING_FLAT, 6.0f, 0.16f, 5.0f, "#F1EFEA", "gesso", "arq", "Forro ocultável para visão de interiores."),

        // Telhados
        CatalogItem(ElementType.ROOF_FLAT, 8.0f, 0.35f, 6.0f, "#8F9499", "cimento", "cobertura", "Platibanda moderna / laje impermeabilizada."),
        CatalogItem(ElementType.ROOF_GABLE, 8.0f, 2.0f, 6.5f, "#8F4733", "telha", "cobertura", "Telhado clássico em duas águas."),
        CatalogItem(ElementType.ROOF_HIP, 8.0f, 2.0f, 6.5f, "#8F4733", "telha", "cobertura", "Telhado em quatro águas com cumeeira."),
        CatalogItem(ElementType.ROOF_SHED, 7.0f, 1.5f, 5.5f, "#4B5563", "aco", "cobertura", "Telhado moderno de uma água inclinada."),
        CatalogItem(ElementType.ROOF_PYRAMID, 5.5f, 2.2f, 5.5f, "#8F4733", "telha", "cobertura", "Cobertura piramidal simétrica."),
        CatalogItem(ElementType.ROOF_CONE, 4.5f, 2.6f, 4.5f, "#6B7280", "aco", "cobertura", "Torre / cobertura cônica."),
        CatalogItem(ElementType.ROOF_MANSARD, 7.5f, 2.2f, 6.0f, "#4B5563", "granito", "cobertura", "Mansarda francesa com águas duplas."),
        CatalogItem(ElementType.ROOF_ARCHED, 7.0f, 2.0f, 5.5f, "#94A3B8", "aco", "cobertura", "Cobertura em arco abobadado."),

        // Portas
        CatalogItem(
            ElementType.DOOR_SINGLE, 0.90f, 2.10f, 0.14f, "#7C5233", "madeira_freijo", "esquadrias",
            "Porta simples com folha, marco e puxador.",
            listOf(
                SubPart("Folha", "#7C5233", "Madeira Freijó", 0.04f),
                SubPart("Marco", "#3D2B1F", "Madeira Ébano", 0.14f),
                SubPart("Puxador", "#D4A853", "Latão Dourado", 0.06f),
                SubPart("Dobradiças", "#6B7280", "Aço Escovado", 0.02f)
            )
        ),
        CatalogItem(
            ElementType.DOOR_DOUBLE, 1.60f, 2.20f, 0.16f, "#7C5233", "madeira_freijo", "esquadrias",
            "Porta dupla de entrada com batentes independentes.",
            listOf(
                SubPart("Folhas", "#7C5233", "Madeira Freijó", 0.05f),
                SubPart("Moldura", "#2E3238", "Aço Escovado", 0.16f),
                SubPart("Puxadores", "#D4A853", "Latão Dourado", 0.06f)
            )
        ),
        CatalogItem(ElementType.DOOR_PIVOT, 1.40f, 2.50f, 0.18f, "#4A3525", "madeira_ebano", "esquadrias", "Porta pivotante de pé-direito alto."),
        CatalogItem(ElementType.DOOR_SLIDING, 2.40f, 2.20f, 0.16f, "#93C5FD", "vidro", "esquadrias", "Porta de correr panorâmica em vidro e alumínio."),
        CatalogItem(ElementType.DOOR_ARCHED, 1.15f, 2.35f, 0.18f, "#6E472D", "madeira_freijo", "esquadrias", "Porta em arco clássico."),
        CatalogItem(ElementType.DOOR_GARAGE, 4.20f, 2.40f, 0.16f, "#475569", "aco", "esquadrias", "Portão basculante de garagem."),

        // Janelas
        CatalogItem(
            ElementType.WINDOW_RECT, 1.60f, 1.25f, 0.16f, "#93C5FD", "vidro", "esquadrias",
            "Janela retangular com esquadria e vidro translúcido.",
            listOf(
                SubPart("Vidro", "#93C5FD", "Vidro Cristal", 0.02f),
                SubPart("Moldura", "#2E3238", "Aço Escovado", 0.16f),
                SubPart("Divisórias", "#4B5563", "Aço Escovado", 0.04f)
            )
        ),
        CatalogItem(ElementType.WINDOW_PANORAMIC, 3.60f, 2.20f, 0.16f, "#93C5FD", "vidro", "esquadrias", "Panorâmica piso-teto para vista externa."),
        CatalogItem(ElementType.WINDOW_SLIDING, 2.00f, 1.30f, 0.16f, "#93C5FD", "vidro", "esquadrias", "Janela de correr com duas folhas."),
        CatalogItem(ElementType.WINDOW_ARCHED, 1.40f, 1.85f, 0.16f, "#93C5FD", "vidro", "esquadrias", "Janela arqueada clássica."),
        CatalogItem(ElementType.WINDOW_ROUND, 1.20f, 1.20f, 0.16f, "#93C5FD", "vidro", "esquadrias", "Óculo / janela circular."),
        CatalogItem(ElementType.WINDOW_BAY, 2.40f, 1.60f, 0.70f, "#93C5FD", "vidro", "esquadrias", "Bay window projetada para fora da fachada."),

        // Escadas, Rampas & Estrutura
        CatalogItem(ElementType.STAIR_STRAIGHT, 1.15f, 3.0f, 3.6f, "#9C6F44", "madeira_freijo", "estrutura", "Escada reta com degraus e guarda-corpo."),
        CatalogItem(ElementType.STAIR_L, 2.2f, 3.0f, 2.8f, "#9C6F44", "madeira_freijo", "estrutura", "Escada em L com patamar."),
        CatalogItem(ElementType.STAIR_U, 2.4f, 3.0f, 3.0f, "#B8B4AC", "concreto", "estrutura", "Escada em U monumental."),
        CatalogItem(ElementType.STAIR_SPIRAL, 2.0f, 3.0f, 2.0f, "#6B7280", "aco", "estrutura", "Escada helicoidal em eixo central."),
        CatalogItem(ElementType.RAMP_STRAIGHT, 1.5f, 0.8f, 5.0f, "#B8B4AC", "concreto", "estrutura", "Rampa acessível com inclinação ajustável."),
        CatalogItem(ElementType.ELEVATOR_SHAFT, 1.8f, 3.2f, 1.8f, "#4B5563", "aco", "estrutura", "Cabine e poço de elevador."),
        CatalogItem(ElementType.COLUMN_SQUARE, 0.35f, 3.0f, 0.35f, "#B8B4AC", "concreto", "estrutura", "Pilar quadrado estrutural."),
        CatalogItem(ElementType.COLUMN_ROUND, 0.40f, 3.0f, 0.40f, "#EAE6DE", "marmore", "estrutura", "Coluna cilíndrica clássica ou moderna."),
        CatalogItem(ElementType.BEAM_STRUCTURAL, 5.0f, 0.35f, 0.25f, "#525E70", "aco", "estrutura", "Viga estrutural aparente."),

        // Mobiliário
        CatalogItem(ElementType.SOFA, 2.40f, 0.82f, 0.95f, "#C9C0B1", "tecido", "interiores", "Sofá modular de 3 lugares."),
        CatalogItem(ElementType.ARMCHAIR, 0.88f, 0.82f, 0.85f, "#8B5A2B", "couro", "interiores", "Poltrona de design contemporâneo."),
        CatalogItem(ElementType.DINING_TABLE, 2.20f, 0.76f, 1.00f, "#9C6F44", "madeira_freijo", "interiores", "Mesa de jantar para 6–8 lugares."),
        CatalogItem(ElementType.COFFEE_TABLE, 1.25f, 0.42f, 0.75f, "#E8E6E1", "marmore", "interiores", "Mesa de centro em mármore."),
        CatalogItem(ElementType.CHAIR, 0.48f, 0.85f, 0.48f, "#6E472D", "madeira_freijo", "interiores", "Cadeira de jantar ou escritório."),
        CatalogItem(ElementType.BED_QUEEN, 1.70f, 0.65f, 2.10f, "#E5E0D8", "tecido", "interiores", "Cama Queen com cabeceira estofada."),
        CatalogItem(ElementType.BED_SINGLE, 1.05f, 0.60f, 2.00f, "#CBD5E1", "tecido", "interiores", "Cama de solteiro."),
        CatalogItem(ElementType.WARDROBE, 2.10f, 2.25f, 0.62f, "#EAE6DE", "madeira_freijo", "interiores", "Guarda-roupa planejado."),
        CatalogItem(ElementType.BOOKSHELF, 1.60f, 2.10f, 0.38f, "#5C3D28", "madeira_ebano", "interiores", "Estante de livros piso-teto."),
        CatalogItem(ElementType.DESK, 1.60f, 0.76f, 0.72f, "#9C6F44", "madeira_freijo", "interiores", "Escrivaninha executiva."),
        CatalogItem(ElementType.KITCHEN_COUNTER, 2.80f, 0.92f, 0.75f, "#2E3238", "granito", "interiores", "Bancada / ilha gourmet em granito."),
        CatalogItem(ElementType.CABINET, 1.20f, 0.85f, 0.50f, "#EAE6DE", "gesso", "interiores", "Gabinete ou aparador."),

        // Eletros & Banho
        CatalogItem(ElementType.FRIDGE, 0.90f, 1.85f, 0.75f, "#9CA3AF", "aco", "interiores", "Geladeira French Door em inox."),
        CatalogItem(ElementType.STOVE, 0.80f, 0.90f, 0.65f, "#374151", "aco", "interiores", "Fogão / forno embutido."),
        CatalogItem(ElementType.TOILET, 0.42f, 0.75f, 0.68f, "#F8FAFC", "porcelanato", "interiores", "Vaso sanitário com caixa acoplada."),
        CatalogItem(ElementType.BATHTUB, 1.75f, 0.62f, 0.85f, "#F8FAFC", "marmore", "interiores", "Banheira freestanding."),
        CatalogItem(ElementType.SHOWER_BOX, 1.10f, 2.10f, 1.10f, "#93C5FD", "vidro", "interiores", "Box de chuveiro em vidro temperado."),
        CatalogItem(ElementType.SINK_VANITY, 0.95f, 0.86f, 0.52f, "#E8E6E1", "marmore", "interiores", "Lavatório com bancada."),

        // Iluminação
        CatalogItem(ElementType.LAMP_PENDANT, 0.45f, 0.90f, 0.45f, "#F5D08A", "latao", "iluminacao", "Pendente luminoso emissivo."),
        CatalogItem(ElementType.LAMP_FLOOR, 0.35f, 1.65f, 0.35f, "#D4A853", "latao", "iluminacao", "Luminária de piso arquitetônica."),
        CatalogItem(ElementType.LED_STRIP, 3.0f, 0.08f, 0.08f, "#FFE8A3", "latao", "iluminacao", "Perfil linear LED embutido."),
        CatalogItem(ElementType.SPOT_LIGHT, 0.20f, 0.10f, 0.20f, "#FEF3C7", "latao", "iluminacao", "Spot direcional embutido no forro."),

        // Decoração
        CatalogItem(ElementType.RUG, 2.60f, 0.04f, 1.80f, "#8E7F70", "tecido", "interiores", "Tapete tecido para composição."),
        CatalogItem(ElementType.WALL_ART, 1.20f, 0.90f, 0.06f, "#D4A853", "madeira_ebano", "interiores", "Quadro emoldurado."),
        CatalogItem(ElementType.MIRROR, 1.00f, 1.60f, 0.05f, "#BFDBFE", "vidro", "interiores", "Espelho bisotado."),
        CatalogItem(ElementType.CURTAIN, 2.20f, 2.60f, 0.18f, "#E5E0D8", "tecido", "interiores", "Cortina de linho do teto ao piso."),

        // Paisagismo & Piscina
        CatalogItem(ElementType.POOL_RECT, 7.0f, 0.55f, 3.6f, "#0EA5E9", "agua", "paisagismo", "Piscina com borda e espelho d'água."),
        CatalogItem(ElementType.TREE_DECIDUOUS, 2.8f, 4.8f, 2.8f, "#2D6A4F", "folhagem", "paisagismo", "Árvore ornamental copada."),
        CatalogItem(ElementType.TREE_PINE, 2.2f, 5.6f, 2.2f, "#1E4D3B", "folhagem", "paisagismo", "Pinheiro vertical."),
        CatalogItem(ElementType.SHRUB, 1.1f, 0.95f, 1.1f, "#3A7D56", "folhagem", "paisagismo", "Arbusto para jardins e bordas."),
        CatalogItem(ElementType.HEDGE, 3.5f, 1.3f, 0.55f, "#2D6A4F", "folhagem", "paisagismo", "Cerca viva aparada."),
        CatalogItem(ElementType.FLOWER_BED, 2.4f, 0.30f, 0.90f, "#E07A5F", "ceramica", "paisagismo", "Canteiro florido."),
        CatalogItem(ElementType.FOUNTAIN, 2.0f, 0.90f, 2.0f, "#0EA5E9", "pedra", "paisagismo", "Fonte ornamental de pedra e água."),
        CatalogItem(ElementType.PATH_STONE, 4.0f, 0.08f, 1.2f, "#9CA3AF", "pedra", "paisagismo", "Caminho de pisantes em pedra."),

        // Formas 3D Livres
        CatalogItem(ElementType.SHAPE_CUBE, 1.5f, 1.5f, 1.5f, "#D4A853", "concreto", "formas", "Volume cúbico livre para modelagem."),
        CatalogItem(ElementType.SHAPE_CYLINDER, 1.4f, 2.0f, 1.4f, "#94A3B8", "aco", "formas", "Cilindro paramétrico."),
        CatalogItem(ElementType.SHAPE_SPHERE, 1.5f, 1.5f, 1.5f, "#E07A5F", "ceramica", "formas", "Esfera escultural."),
        CatalogItem(ElementType.SHAPE_CONE, 1.5f, 2.2f, 1.5f, "#B8B4AC", "concreto", "formas", "Cone geométrico."),
        CatalogItem(ElementType.SHAPE_PYRAMID, 1.8f, 2.0f, 1.8f, "#D4A853", "marmore", "formas", "Pirâmide geométrica."),
        CatalogItem(ElementType.SHAPE_PRISM, 1.8f, 1.6f, 1.4f, "#38BDF8", "vidro", "formas", "Prisma triangular."),
        CatalogItem(ElementType.SHAPE_ARCH, 3.0f, 3.0f, 0.50f, "#EAE6DE", "pedra", "formas", "Arco arquitetônico modelável.")
    )

    fun createElementFromCatalog(
        item: CatalogItem,
        x: Float = 0f,
        y: Float = 0f,
        z: Float = 0f,
        floorLevel: Int = 0
    ): ArchElement {
        val mat = defaultMaterials.firstOrNull { it.id == item.defaultMaterialId }
        val resolvedY = when (item.type.category) {
            ElementCategory.WINDOW -> y + 0.9f
            ElementCategory.LIGHTING -> if (item.type == ElementType.LAMP_FLOOR) y else y + 2.5f
            ElementCategory.CEILING -> y + 2.95f
            ElementCategory.ROOF -> y + 3.0f
            else -> when (item.type) {
                ElementType.WALL_ART -> y + 1.35f
                ElementType.MIRROR -> y + 1.0f
                else -> y
            }
        }
        return ArchElement(
            uid = "el_${UUID.randomUUID().toString().take(8)}",
            name = item.type.labelPt,
            type = item.type,
            x = x,
            y = resolvedY,
            z = z,
            width = item.defaultWidth,
            height = item.defaultHeight,
            depth = item.defaultDepth,
            thickness = if (item.type.category == ElementCategory.WALL) item.defaultDepth else 0.15f,
            floorLevel = floorLevel,
            layerId = item.defaultLayerId,
            materialId = item.defaultMaterialId,
            colorHex = item.defaultColor,
            roughness = mat?.roughness ?: 0.65f,
            metallic = mat?.metallic ?: 0.05f,
            opacity = mat?.opacity ?: 1.0f,
            emissive = if (item.type.category == ElementCategory.LIGHTING) 0.9f else 0f,
            stepCount = if (item.type.category == ElementCategory.STAIR) 12 else 0,
            subParts = item.defaultSubParts
        )
    }
}

data class ProjectTemplate(
    val key: String,
    val title: String,
    val subtitle: String,
    val areaLabel: String,
    val floorsLabel: String
)

object StarterTemplates {
    val list = listOf(
        ProjectTemplate("modern_villa", "Casa Moderna", "2 pav., piscina, deck e interiores completos", "168 m²", "2 pav."),
        ProjectTemplate("industrial_loft", "Loft Industrial", "Tijolo aparente, mezanino e vidro panorâmico", "94 m²", "2 pav."),
        ProjectTemplate("pavilion", "Pavilhão Minimalista", "Concreto, madeira e espelho d'água", "72 m²", "1 pav."),
        ProjectTemplate("empty", "Lote em Branco", "Comece do zero com terreno limpo", "0 m²", "1 pav.")
    )

    private fun defaultLayers() = listOf(
        ArchLayer("terreno", "Terreno", "#3F7D4C"),
        ArchLayer("estrutura", "Estrutura", "#6B7280"),
        ArchLayer("arq", "Arquitetura", "#EAE6DE"),
        ArchLayer("esquadrias", "Portas & Janelas", "#38BDF8"),
        ArchLayer("cobertura", "Cobertura", "#8F4733"),
        ArchLayer("interiores", "Mobiliário & Interiores", "#D4A853"),
        ArchLayer("iluminacao", "Iluminação", "#F5D08A"),
        ArchLayer("paisagismo", "Paisagismo & Piscina", "#2D6A4F"),
        ArchLayer("formas", "Geometria Livre", "#E07A5F")
    )

    fun build(templateKey: String, name: String, userId: String): ArchProject {
        return when (templateKey) {
            "modern_villa" -> buildModernVilla(name, userId)
            "industrial_loft" -> buildIndustrialLoft(name, userId)
            "pavilion" -> buildPavilion(name, userId)
            else -> ArchProject(
                userId = userId,
                name = name,
                description = "Projeto iniciado em lote limpo.",
                templateKey = "empty",
                layers = defaultLayers(),
                floors = listOf(FloorLevel(0, "Térreo", 0f, 3.0f)),
                elements = listOf(
                    ArchElement("pad_0", "Terreno Base", ElementType.TERRAIN_PAD, 0f, -0.25f, 0f, 18f, 0.25f, 16f, layerId = "terreno", materialId = "grama", colorHex = "#336640", roughness = 0.95f)
                ),
                savedCameras = defaultCameras()
            )
        }
    }

    private fun defaultCameras() = listOf(
        SavedCamera("cam_hero", "Fachada Principal", 36f, 22f, 1.05f),
        SavedCamera("cam_pool", "Área da Piscina", -35f, 20f, 1.15f),
        SavedCamera("cam_plan", "Planta Superior", 0f, 89f, 1.1f, ortho = true)
    )

    private fun buildModernVilla(name: String, userId: String): ArchProject {
        val els = mutableListOf<ArchElement>()
        // Terrain & Pool
        els += ArchElement("t_lot", "Terreno Residencial", ElementType.TERRAIN_PAD, 0f, -0.26f, 0f, 20f, 0.26f, 17f, layerId = "terreno", materialId = "grama", colorHex = "#356842", roughness = 0.95f)
        els += ArchElement("t_deck", "Deck de Madeira", ElementType.FLOOR_DECK, 0f, 0f, 4.9f, 10.6f, 0.14f, 4.0f, layerId = "paisagismo", materialId = "madeira_freijo", colorHex = "#9A6B3E", roughness = 0.65f)
        els += ArchElement("t_pool", "Piscina Borda Infinita", ElementType.POOL_RECT, 2.2f, -0.04f, 5.2f, 5.4f, 0.30f, 2.7f, layerId = "paisagismo", materialId = "agua", colorHex = "#0EA5E9", opacity = 0.78f, roughness = 0.08f)

        // Ground floor slab & foundation
        els += ArchElement("f0_slab", "Laje Térreo", ElementType.FLOOR_SLAB, 0f, 0f, -0.4f, 10.4f, 0.22f, 6.8f, layerId = "arq", materialId = "porcelanato", colorHex = "#D8D0C5", roughness = 0.3f)

        // Ground Floor Walls
        els += ArchElement("w0_back", "Parede Posterior", ElementType.WALL_STRAIGHT, 0f, 0.22f, -3.7f, 10.4f, 2.95f, 0.22f, layerId = "arq", materialId = "concreto", colorHex = "#C6C0B6", roomId = "r_living")
        els += ArchElement("w0_left", "Parede Esquerda", ElementType.WALL_STRAIGHT, -5.1f, 0.22f, -0.4f, 0.22f, 2.95f, 6.8f, layerId = "arq", materialId = "concreto", colorHex = "#B8B2A8", roomId = "r_living")
        els += ArchElement("w0_right", "Parede Direita", ElementType.WALL_STRAIGHT, 5.1f, 0.22f, -0.4f, 0.22f, 2.95f, 6.8f, layerId = "arq", materialId = "madeira_freijo", colorHex = "#9C6F44", roomId = "r_kitchen")
        els += ArchElement("w0_front_l", "Parede Frontal Esq.", ElementType.WALL_STRAIGHT, -3.4f, 0.22f, 2.9f, 3.4f, 2.95f, 0.22f, layerId = "arq", materialId = "gesso", colorHex = "#EAE6DE", roomId = "r_living")
        els += ArchElement("w0_div", "Divisória Cozinha", ElementType.WALL_STRAIGHT, 1.3f, 0.22f, -1.6f, 0.18f, 2.95f, 4.2f, layerId = "arq", materialId = "gesso", colorHex = "#E5E0D7", roomId = "r_kitchen")

        // Ground floor doors & panoramic glass
        els += ArchElement("d0_main", "Porta Pivotante Entrada", ElementType.DOOR_PIVOT, -3.2f, 0.22f, 2.98f, 1.35f, 2.55f, 0.24f, layerId = "esquadrias", materialId = "madeira_ebano", colorHex = "#3E2A1E",
            subParts = listOf(SubPart("Folha", "#3E2A1E", "Madeira Ébano"), SubPart("Puxador", "#D4A853", "Latão Dourado")))
        els += ArchElement("win0_pano", "Porta Vidro Sala", ElementType.WINDOW_PANORAMIC, 1.5f, 0.22f, 2.92f, 5.6f, 2.65f, 0.18f, layerId = "esquadrias", materialId = "vidro", colorHex = "#93C5FD", opacity = 0.36f, roughness = 0.06f)

        // Structural columns supporting upper cantilever
        els += ArchElement("col_1", "Pilar Balanço 1", ElementType.COLUMN_SQUARE, -4.8f, 0.22f, 3.4f, 0.32f, 2.95f, 0.32f, layerId = "estrutura", materialId = "aco", colorHex = "#334155", metallic = 0.7f)
        els += ArchElement("col_2", "Pilar Balanço 2", ElementType.COLUMN_SQUARE, 4.8f, 0.22f, 3.4f, 0.32f, 2.95f, 0.32f, layerId = "estrutura", materialId = "aco", colorHex = "#334155", metallic = 0.7f)

        // Staircase connecting ground & upper
        els += ArchElement("st_main", "Escada Flutuante", ElementType.STAIR_STRAIGHT, 0.4f, 0.22f, -2.0f, 1.15f, 3.15f, 3.6f, layerId = "estrutura", materialId = "madeira_freijo", colorHex = "#A37246", stepCount = 14)

        // Upper Floor (Cantilevered Volume!)
        els += ArchElement("f1_slab", "Laje Pav. Superior", ElementType.FLOOR_SLAB, -0.8f, 3.17f, 0.4f, 11.4f, 0.26f, 7.2f, floorLevel = 1, layerId = "arq", materialId = "concreto", colorHex = "#C9C4BC", roomId = "r_suite")
        els += ArchElement("w1_back", "Parede Sup. Fundo", ElementType.WALL_STRAIGHT, -0.8f, 3.43f, -3.1f, 11.4f, 2.85f, 0.22f, floorLevel = 1, layerId = "arq", materialId = "concreto", colorHex = "#C2BCB2", roomId = "r_suite")
        els += ArchElement("w1_left", "Parede Sup. Esq.", ElementType.WALL_STRAIGHT, -6.4f, 3.43f, 0.4f, 0.22f, 2.85f, 7.2f, floorLevel = 1, layerId = "arq", materialId = "concreto", colorHex = "#B4AEA4", roomId = "r_suite")
        els += ArchElement("w1_right", "Parede Sup. Dir.", ElementType.WALL_STRAIGHT, 4.8f, 3.43f, 0.4f, 0.22f, 2.85f, 7.2f, floorLevel = 1, layerId = "arq", materialId = "madeira_freijo", colorHex = "#9C6F44", roomId = "r_office")
        els += ArchElement("w1_front_glass", "Fachada Vidro Suíte", ElementType.WINDOW_PANORAMIC, -1.6f, 3.43f, 3.85f, 7.8f, 2.55f, 0.16f, floorLevel = 1, layerId = "esquadrias", materialId = "vidro", colorHex = "#93C5FD", opacity = 0.34f, roughness = 0.05f, roomId = "r_suite")
        els += ArchElement("w1_guard", "Guarda-corpo Sacada", ElementType.WALL_LOW, 2.8f, 3.43f, 3.88f, 4.0f, 1.05f, 0.10f, floorLevel = 1, layerId = "esquadrias", materialId = "vidro_fume", colorHex = "#64748B", opacity = 0.42f)

        // Flat Architectural Roof with overhang
        els += ArchElement("rf_main", "Cobertura Platibanda", ElementType.ROOF_FLAT, -0.8f, 6.28f, 0.4f, 12.2f, 0.42f, 8.0f, floorLevel = 1, layerId = "cobertura", materialId = "cimento", colorHex = "#5A6270")
        els += ArchElement("rf_led", "Perfil LED Beiral", ElementType.LED_STRIP, -0.8f, 6.20f, 3.9f, 10.6f, 0.08f, 0.10f, floorLevel = 1, layerId = "iluminacao", materialId = "latao", colorHex = "#FDE68A", emissive = 1f)

        // Living Room Furniture
        els += ArchElement("fn_rug", "Tapete Sala", ElementType.RUG, -2.5f, 0.23f, 0.4f, 3.4f, 0.03f, 2.4f, layerId = "interiores", materialId = "tecido", colorHex = "#8C7D6B", roomId = "r_living")
        els += ArchElement("fn_sofa", "Sofá Modular", ElementType.SOFA, -2.5f, 0.25f, -0.4f, 2.6f, 0.82f, 0.98f, layerId = "interiores", materialId = "tecido", colorHex = "#DFD8CC", roomId = "r_living")
        els += ArchElement("fn_ctable", "Mesa Centro Mármore", ElementType.COFFEE_TABLE, -2.5f, 0.25f, 0.85f, 1.3f, 0.40f, 0.72f, layerId = "interiores", materialId = "marmore", colorHex = "#EFECE6", roomId = "r_living")
        els += ArchElement("fn_chair", "Poltrona Couro", ElementType.ARMCHAIR, -0.6f, 0.25f, 0.65f, 0.86f, 0.82f, 0.84f, rotationY = -40f, layerId = "interiores", materialId = "couro", colorHex = "#8B5A2B", roomId = "r_living")

        // Kitchen / Dining Furniture
        els += ArchElement("fn_island", "Ilha Gourmet", ElementType.KITCHEN_COUNTER, 3.1f, 0.22f, -0.5f, 2.7f, 0.92f, 0.88f, layerId = "interiores", materialId = "granito", colorHex = "#2E3238", roomId = "r_kitchen")
        els += ArchElement("fn_fridge", "Geladeira Inox", ElementType.FRIDGE, 4.3f, 0.22f, -3.1f, 0.90f, 1.85f, 0.74f, layerId = "interiores", materialId = "aco", colorHex = "#94A3B8", metallic = 0.8f, roomId = "r_kitchen")

        // Upper Suite Bed
        els += ArchElement("fn_bed", "Cama Queen Suíte", ElementType.BED_QUEEN, -3.2f, 3.43f, 0.4f, 1.8f, 0.68f, 2.15f, floorLevel = 1, layerId = "interiores", materialId = "tecido", colorHex = "#EAE5DC", roomId = "r_suite")
        els += ArchElement("fn_desk", "Escrivaninha Home Office", ElementType.DESK, 2.8f, 3.43f, -1.6f, 1.8f, 0.76f, 0.72f, floorLevel = 1, layerId = "interiores", materialId = "madeira_freijo", colorHex = "#9C6F44", roomId = "r_office")

        // Lighting
        els += ArchElement("lt_p1", "Pendente Sala", ElementType.LAMP_PENDANT, -2.5f, 2.35f, 0.4f, 0.5f, 0.75f, 0.5f, layerId = "iluminacao", materialId = "latao", colorHex = "#FCD34D", emissive = 1f)

        // Landscape
        els += ArchElement("ls_tree1", "Árvore Jardim Esq.", ElementType.TREE_DECIDUOUS, -7.8f, 0f, 2.2f, 2.6f, 4.8f, 2.6f, layerId = "paisagismo", materialId = "folhagem", colorHex = "#2D6A4F")
        els += ArchElement("ls_tree2", "Pinheiro Fundo Dir.", ElementType.TREE_PINE, 7.6f, 0f, -2.8f, 2.2f, 5.8f, 2.2f, layerId = "paisagismo", materialId = "folhagem", colorHex = "#1E4D3B")
        els += ArchElement("ls_hedge", "Cerca Viva Lateral", ElementType.HEDGE, -7.5f, 0f, -3.0f, 0.65f, 1.3f, 5.4f, layerId = "paisagismo", materialId = "folhagem", colorHex = "#2D6A4F")
        els += ArchElement("ls_path", "Acesso em Pedra", ElementType.PATH_STONE, -3.2f, 0.01f, 6.4f, 1.5f, 0.07f, 3.6f, layerId = "paisagismo", materialId = "pedra", colorHex = "#9CA3AF")

        val rooms = listOf(
            ArchRoom("r_living", "Sala de Estar", "Social", 0, -2.0f, 0.2f, 6.0f, 5.8f, 2.95f, "Porcelanato Areia", "Concreto Aparente", true, "Social"),
            ArchRoom("r_kitchen", "Cozinha Gourmet", "Serviço", 0, 3.2f, -0.5f, 3.8f, 5.8f, 2.95f, "Cimento Queimado", "Gesso Branco", true, "Social"),
            ArchRoom("r_suite", "Suíte Master", "Íntimo", 1, -2.8f, 0.4f, 7.0f, 6.2f, 2.85f, "Madeira Freijó", "Gesso Branco", true, "Íntima"),
            ArchRoom("r_office", "Home Office", "Trabalho", 1, 2.8f, -0.4f, 3.8f, 5.2f, 2.85f, "Madeira Freijó", "Madeira Freijó", true, "Trabalho")
        )

        return ArchProject(
            userId = userId,
            name = name,
            description = "Residência contemporânea com balanço estrutural, piscina e 2 pavimentos.",
            templateKey = "modern_villa",
            sunHour = 16.5f,
            sunAzimuth = 220f,
            elements = els,
            rooms = rooms,
            layers = defaultLayers(),
            floors = listOf(
                FloorLevel(0, "Térreo", 0f, 3.17f),
                FloorLevel(1, "Pavimento Superior", 3.17f, 3.11f)
            ),
            savedCameras = defaultCameras(),
            terrainGrid = List(81) { idx ->
                val gx = idx % 9
                val gz = idx / 9
                if (gz == 0 && gx in 0..8) 0.5f else if (gx == 0 && gz <= 2) 0.3f else 0f
            }
        )
    }

    private fun buildIndustrialLoft(name: String, userId: String): ArchProject {
        val els = listOf(
            ArchElement("t_lot", "Base Urbana", ElementType.TERRAIN_PAD, 0f, -0.25f, 0f, 16f, 0.25f, 14f, layerId = "terreno", materialId = "cimento", colorHex = "#4B5563"),
            ArchElement("f0", "Piso Cimento Queimado", ElementType.FLOOR_SLAB, 0f, 0f, 0f, 9.2f, 0.22f, 8.2f, layerId = "arq", materialId = "cimento", colorHex = "#7C828C"),
            ArchElement("w_b", "Parede Tijolo Fundo", ElementType.WALL_STRAIGHT, 0f, 0.22f, -4.0f, 9.2f, 5.2f, 0.25f, layerId = "arq", materialId = "tijolo", colorHex = "#A4533C"),
            ArchElement("w_l", "Parede Tijolo Esq.", ElementType.WALL_STRAIGHT, -4.5f, 0.22f, 0f, 0.25f, 5.2f, 8.2f, layerId = "arq", materialId = "tijolo", colorHex = "#9B4D36"),
            ArchElement("w_r", "Parede Concreto Dir.", ElementType.WALL_STRAIGHT, 4.5f, 0.22f, 0f, 0.25f, 5.2f, 8.2f, layerId = "arq", materialId = "concreto", colorHex = "#8D9299"),
            ArchElement("win_f", "Janela Industrial", ElementType.WINDOW_PANORAMIC, 0f, 0.22f, 4.0f, 7.2f, 4.4f, 0.16f, layerId = "esquadrias", materialId = "vidro", colorHex = "#93C5FD", opacity = 0.34f),
            ArchElement("mezz", "Laje Mezanino", ElementType.FLOOR_SLAB, 0f, 2.85f, -2.1f, 8.8f, 0.20f, 3.8f, floorLevel = 1, layerId = "estrutura", materialId = "aco", colorHex = "#334155", metallic = 0.7f),
            ArchElement("st_sp", "Escada Helicoidal", ElementType.STAIR_SPIRAL, 3.0f, 0.22f, -0.2f, 1.9f, 2.83f, 1.9f, layerId = "estrutura", materialId = "aco", colorHex = "#475569", stepCount = 13),
            ArchElement("rf", "Telhado 1 Água", ElementType.ROOF_SHED, 0f, 5.42f, 0f, 9.8f, 1.2f, 8.8f, floorLevel = 1, layerId = "cobertura", materialId = "aco", colorHex = "#374151"),
            ArchElement("sf", "Sofá Couro", ElementType.SOFA, -1.6f, 0.22f, 1.2f, 2.5f, 0.82f, 0.96f, layerId = "interiores", materialId = "couro", colorHex = "#7B4B2A"),
            ArchElement("bk", "Estante Dupla Altura", ElementType.BOOKSHELF, -3.9f, 0.22f, -1.2f, 0.48f, 4.2f, 2.6f, layerId = "interiores", materialId = "madeira_ebano", colorHex = "#3D2B1F"),
            ArchElement("bed", "Cama Mezanino", ElementType.BED_QUEEN, -1.5f, 3.05f, -2.2f, 1.8f, 0.65f, 2.1f, floorLevel = 1, layerId = "interiores", materialId = "tecido", colorHex = "#CBD5E1")
        )
        return ArchProject(
            userId = userId,
            name = name,
            description = "Loft pé-direito duplo com tijolo aparente, mezanino metálico e escada helicoidal.",
            templateKey = "industrial_loft",
            sunHour = 14f,
            elements = els,
            rooms = listOf(
                ArchRoom("r1", "Living Duplo", "Social", 0, 0f, 1.2f, 8.8f, 5.2f, 5.2f, "Cimento Queimado", "Tijolo Aparente"),
                ArchRoom("r2", "Mezanino Íntimo", "Íntimo", 1, 0f, -2.1f, 8.8f, 3.8f, 2.4f, "Aço Escovado", "Tijolo Aparente")
            ),
            layers = defaultLayers(),
            floors = listOf(FloorLevel(0, "Térreo", 0f, 2.85f), FloorLevel(1, "Mezanino", 2.85f, 2.57f)),
            savedCameras = defaultCameras()
        )
    }

    private fun buildPavilion(name: String, userId: String): ArchProject {
        val els = listOf(
            ArchElement("t_lot", "Jardim", ElementType.TERRAIN_PAD, 0f, -0.25f, 0f, 18f, 0.25f, 15f, layerId = "terreno", materialId = "grama", colorHex = "#356842"),
            ArchElement("pool", "Espelho d'Água", ElementType.POOL_RECT, 0f, -0.02f, 3.6f, 8.6f, 0.24f, 3.2f, layerId = "paisagismo", materialId = "agua", colorHex = "#0EA5E9", opacity = 0.72f),
            ArchElement("f0", "Base Mármore", ElementType.FLOOR_SLAB, 0f, 0f, -0.6f, 10.0f, 0.28f, 6.2f, layerId = "arq", materialId = "marmore", colorHex = "#E5E2DC"),
            ArchElement("w_b", "Parede Pedra Fundo", ElementType.WALL_STRAIGHT, 0f, 0.28f, -3.5f, 9.8f, 3.1f, 0.28f, layerId = "arq", materialId = "pedra", colorHex = "#7F7A70"),
            ArchElement("col1", "Coluna Latão 1", ElementType.COLUMN_ROUND, -4.2f, 0.28f, 2.0f, 0.30f, 3.1f, 0.30f, layerId = "estrutura", materialId = "latao", colorHex = "#D4A853", metallic = 0.9f),
            ArchElement("col2", "Coluna Latão 2", ElementType.COLUMN_ROUND, 4.2f, 0.28f, 2.0f, 0.30f, 3.1f, 0.30f, layerId = "estrutura", materialId = "latao", colorHex = "#D4A853", metallic = 0.9f),
            ArchElement("rf", "Laje Cobertura", ElementType.ROOF_GABLE, 0f, 3.38f, -0.6f, 11.4f, 1.4f, 7.6f, layerId = "cobertura", materialId = "madeira_freijo", colorHex = "#9C6F44"),
            ArchElement("tbl", "Mesa Central", ElementType.DINING_TABLE, 0f, 0.28f, -0.6f, 2.8f, 0.76f, 1.1f, layerId = "interiores", materialId = "madeira_ebano", colorHex = "#3D2B1F"),
            ArchElement("tr1", "Árvore Esq.", ElementType.TREE_DECIDUOUS, -7.2f, 0f, -1.2f, 2.8f, 5.2f, 2.8f, layerId = "paisagismo", materialId = "folhagem", colorHex = "#2D6A4F"),
            ArchElement("tr2", "Árvore Dir.", ElementType.TREE_DECIDUOUS, 7.2f, 0f, 1.2f, 2.6f, 4.6f, 2.6f, layerId = "paisagismo", materialId = "folhagem", colorHex = "#2D6A4F")
        )
        return ArchProject(
            userId = userId,
            name = name,
            description = "Pavilhão aberto com cobertura em duas águas, pedra natural e espelho d'água.",
            templateKey = "pavilion",
            sunHour = 17.0f,
            elements = els,
            rooms = listOf(ArchRoom("r1", "Pavilhão Principal", "Social", 0, 0f, -0.6f, 10f, 6.2f, 3.1f, "Mármore Carrara", "Pedra Natural")),
            layers = defaultLayers(),
            floors = listOf(FloorLevel(0, "Térreo", 0f, 3.1f)),
            savedCameras = defaultCameras()
        )
    }
}
