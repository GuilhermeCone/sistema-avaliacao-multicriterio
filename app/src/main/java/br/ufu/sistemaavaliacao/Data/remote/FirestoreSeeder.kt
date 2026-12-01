package br.ufu.sistemaavaliacao.data.remote

import android.util.Log
import br.ufu.sistemaavaliacao.data.model.Categoria
import br.ufu.sistemaavaliacao.data.model.Criterio
import br.ufu.sistemaavaliacao.data.model.Produto
import kotlinx.coroutines.tasks.await

object FirestoreSeeder {

    private const val TAG = "FIRESTORE_SEEDER"

    /**
     * Popula o Firestore caso a coleção "categorias" esteja vazia.
     * Use [forcarSobrescrita] = true se quiser atualizar os documentos existentes.
     */
    suspend fun popularBancoSeNecessario(forcarSobrescrita: Boolean = false) {
        val db = FirestoreProvider.database

        try {
            if (!forcarSobrescrita) {
                val snapshot = db.collection("categorias").limit(1).get().await()
                if (!snapshot.isEmpty) {
                    Log.d(TAG, "Banco já populado. Nenhuma alteração necessária.")
                    return
                }
            }

            val batch = db.batch()

            // 1. CATEGORIAS
            val categorias = listOf(
                Categoria(
                    id = "notebooks",
                    nome = "Notebooks",
                    descricao = "Compare notebooks de entrada, intermediários e premium por desempenho, preço, autonomia, portabilidade e tela."
                ),
                Categoria(
                    id = "smartphones",
                    nome = "Smartphones",
                    descricao = "Compare smartphones por desempenho, preço, câmeras, bateria e armazenamento interno."
                )
            )

            categorias.forEach { cat ->
                batch.set(db.collection("categorias").document(cat.id), cat)
            }

            // 2. CRITÉRIOS (IDs internos "C1".."C5" batem com as chaves do mapa valores dos produtos)
            val criterios = listOf(
                // --- Notebooks ---
                Criterio(
                    id = "nb_c1",
                    nome = "Desempenho",
                    descricao = "Pontuação Geekbench 6 Multi-Core",
                    tipo = "BENEFICIO",
                    unidade = "pontos",
                    ordem = 1,
                    categoriaId = "notebooks"
                ),
                Criterio(
                    id = "nb_c2",
                    nome = "Preço",
                    descricao = "Preço de aquisição à vista",
                    tipo = "CUSTO",
                    unidade = "R$",
                    ordem = 2,
                    categoriaId = "notebooks"
                ),
                Criterio(
                    id = "nb_c3",
                    nome = "Bateria",
                    descricao = "Capacidade energética da bateria",
                    tipo = "BENEFICIO",
                    unidade = "Wh",
                    ordem = 3,
                    categoriaId = "notebooks"
                ),
                Criterio(
                    id = "nb_c4",
                    nome = "Peso",
                    descricao = "Peso total do equipamento",
                    tipo = "CUSTO",
                    unidade = "kg",
                    ordem = 4,
                    categoriaId = "notebooks"
                ),
                Criterio(
                    id = "nb_c5",
                    nome = "Qualidade da Tela",
                    descricao = "Rubrica objetiva (painel, resolução e brilho)",
                    tipo = "BENEFICIO",
                    unidade = "nota (1-10)",
                    ordem = 5,
                    categoriaId = "notebooks"
                ),

                // --- Smartphones ---
                Criterio(
                    id = "sp_c1",
                    nome = "Desempenho",
                    descricao = "Pontuação Geekbench 6 Multi-Core",
                    tipo = "BENEFICIO",
                    unidade = "pontos",
                    ordem = 1,
                    categoriaId = "smartphones"
                ),
                Criterio(
                    id = "sp_c2",
                    nome = "Preço",
                    descricao = "Preço de venda à vista",
                    tipo = "CUSTO",
                    unidade = "R$",
                    ordem = 2,
                    categoriaId = "smartphones"
                ),
                Criterio(
                    id = "sp_c3",
                    nome = "Câmeras",
                    descricao = "Rubrica objetiva de conjunto óptico e vídeo",
                    tipo = "BENEFICIO",
                    unidade = "nota (1-10)",
                    ordem = 3,
                    categoriaId = "smartphones"
                ),
                Criterio(
                    id = "sp_c4",
                    nome = "Bateria",
                    descricao = "Capacidade nominal da bateria",
                    tipo = "BENEFICIO",
                    unidade = "mAh",
                    ordem = 4,
                    categoriaId = "smartphones"
                ),
                Criterio(
                    id = "sp_c5",
                    nome = "Armazenamento",
                    descricao = "Capacidade de armazenamento interno",
                    tipo = "BENEFICIO",
                    unidade = "GB",
                    ordem = 5,
                    categoriaId = "smartphones"
                )
            )

            criterios.forEach { crit ->
                batch.set(db.collection("criterios").document(crit.id), crit)
            }

            // 3. PRODUTOS (6 Notebooks + 6 Smartphones)
            // Chaves do mapa valores: C1=Desempenho, C2=Preço, C3=Bateria/Câmera, C4=Peso/Bateria, C5=Tela/Armazenamento
            val produtos = listOf(
                // --- NOTEBOOKS ---
                Produto(
                    id = "nb_ideapad_1",
                    nome = "Lenovo IdeaPad 1",
                    modelo = "15AMN7 (82X5S00700)",
                    fabricante = "Lenovo",
                    resumoSpecs = "Ryzen 5 7520U • 8 GB LPDDR5 • SSD 512 GB • 15,6\" HD TN",
                    categoriaId = "notebooks",
                    valores = mapOf(
                        "C1" to 4575.0,
                        "C2" to 2692.80,
                        "C3" to 42.0,
                        "C4" to 1.58,
                        "C5" to 2.0
                    )
                ),
                Produto(
                    id = "nb_vivobook_go_15",
                    nome = "ASUS Vivobook Go 15",
                    modelo = "E1504FA-NJ732",
                    fabricante = "ASUS",
                    resumoSpecs = "Ryzen 5 7520U • 8 GB LPDDR5 • SSD 512 GB • 15,6\" FHD TN",
                    categoriaId = "notebooks",
                    valores = mapOf(
                        "C1" to 4575.0,
                        "C2" to 2936.11,
                        "C3" to 42.0,
                        "C4" to 1.63,
                        "C5" to 4.5
                    )
                ),
                Produto(
                    id = "nb_aspire_5",
                    nome = "Acer Aspire 5",
                    modelo = "A515-57-51W5",
                    fabricante = "Acer",
                    resumoSpecs = "Core i5-12450H • 8 GB DDR4 • SSD 256 GB • 15,6\" FHD TN",
                    categoriaId = "notebooks",
                    valores = mapOf(
                        "C1" to 7246.0,
                        "C2" to 3449.99,
                        "C3" to 50.0,
                        "C4" to 1.85,
                        "C5" to 3.5
                    )
                ),
                Produto(
                    id = "nb_ideapad_slim_3i",
                    nome = "Lenovo IdeaPad Slim 3i Gen 10",
                    modelo = "83NS0001BR",
                    fabricante = "Lenovo",
                    resumoSpecs = "Core i5-13420H • 16 GB DDR5 • SSD 512 GB • 15,3\" WUXGA IPS",
                    categoriaId = "notebooks",
                    valores = mapOf(
                        "C1" to 9145.0,
                        "C2" to 4616.00,
                        "C3" to 50.0,
                        "C4" to 1.59,
                        "C5" to 6.0
                    )
                ),
                Produto(
                    id = "nb_macbook_air_m5",
                    nome = "MacBook Air 13\" M5",
                    modelo = "M5 (10-core CPU)",
                    fabricante = "Apple",
                    resumoSpecs = "Apple M5 • 16 GB RAM • SSD 512 GB • 13,6\" Liquid Retina IPS",
                    categoriaId = "notebooks",
                    valores = mapOf(
                        "C1" to 16997.0,
                        "C2" to 13999.00,
                        "C3" to 53.8,
                        "C4" to 1.23,
                        "C5" to 8.5
                    )
                ),
                Produto(
                    id = "nb_zenbook_s14",
                    nome = "ASUS Zenbook S14",
                    modelo = "UX5406SA-QL512W",
                    fabricante = "ASUS",
                    resumoSpecs = "Core Ultra 7 258V • 32 GB RAM • SSD 1 TB • 14\" 2.8K OLED 120Hz",
                    categoriaId = "notebooks",
                    valores = mapOf(
                        "C1" to 9247.0,
                        "C2" to 12149.19,
                        "C3" to 72.0,
                        "C4" to 1.20,
                        "C5" to 9.5
                    )
                ),

                // --- SMARTPHONES ---
                Produto(
                    id = "sp_galaxy_a17",
                    nome = "Samsung Galaxy A17 5G",
                    modelo = "SM-A176B",
                    fabricante = "Samsung",
                    resumoSpecs = "Exynos 1330 • 4 GB RAM • 128 GB • 5.000 mAh",
                    categoriaId = "smartphones",
                    valores = mapOf(
                        "C1" to 2193.0,
                        "C2" to 1398.60,
                        "C3" to 4.5,
                        "C4" to 5000.0,
                        "C5" to 128.0
                    )
                ),
                Produto(
                    id = "sp_moto_g56",
                    nome = "Motorola Moto G56 5G",
                    modelo = "XT2529-2",
                    fabricante = "Motorola",
                    resumoSpecs = "Dimensity 7060 • 8 GB RAM • 256 GB • 5.200 mAh",
                    categoriaId = "smartphones",
                    valores = mapOf(
                        "C1" to 2386.0,
                        "C2" to 1776.67,
                        "C3" to 5.0,
                        "C4" to 5200.0,
                        "C5" to 256.0
                    )
                ),
                Produto(
                    id = "sp_galaxy_a56",
                    nome = "Samsung Galaxy A56 5G",
                    modelo = "SM-A566E",
                    fabricante = "Samsung",
                    resumoSpecs = "Exynos 1580 • 8 GB RAM • 256 GB • 5.000 mAh",
                    categoriaId = "smartphones",
                    valores = mapOf(
                        "C1" to 3832.0,
                        "C2" to 2109.95,
                        "C3" to 7.0,
                        "C4" to 5000.0,
                        "C5" to 256.0
                    )
                ),
                Produto(
                    id = "sp_redmi_note_14_pro",
                    nome = "Xiaomi Redmi Note 14 Pro 5G",
                    modelo = "24090RA29G",
                    fabricante = "Xiaomi",
                    resumoSpecs = "Dimensity 7300-Ultra • 8 GB RAM • 256 GB • 5.110 mAh",
                    categoriaId = "smartphones",
                    valores = mapOf(
                        "C1" to 2742.0,
                        "C2" to 2039.00,
                        "C3" to 6.5,
                        "C4" to 5110.0,
                        "C5" to 256.0
                    )
                ),
                Produto(
                    id = "sp_galaxy_s26",
                    nome = "Samsung Galaxy S26",
                    modelo = "SM-S941B",
                    fabricante = "Samsung",
                    resumoSpecs = "Exynos 2600 • 12 GB RAM • 256 GB • 4.300 mAh",
                    categoriaId = "smartphones",
                    valores = mapOf(
                        "C1" to 11051.0,
                        "C2" to 3798.00,
                        "C3" to 9.5,
                        "C4" to 4300.0,
                        "C5" to 256.0
                    )
                ),
                Produto(
                    id = "sp_iphone_17",
                    nome = "Apple iPhone 17",
                    modelo = "A19 (256 GB)",
                    fabricante = "Apple",
                    resumoSpecs = "Apple A19 • 8 GB RAM • 256 GB • 3.692 mAh",
                    categoriaId = "smartphones",
                    valores = mapOf(
                        "C1" to 9645.0,
                        "C2" to 7469.10,
                        "C3" to 8.5,
                        "C4" to 3692.0,
                        "C5" to 256.0
                    )
                )
            )

            produtos.forEach { prod ->
                batch.set(db.collection("produtos").document(prod.id), prod)
            }

            batch.commit().await()
            Log.d(TAG, "Sucesso! 2 categorias, 10 critérios e 12 produtos gravados no Firestore.")
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao popular o Firestore", e)
        }
    }
}