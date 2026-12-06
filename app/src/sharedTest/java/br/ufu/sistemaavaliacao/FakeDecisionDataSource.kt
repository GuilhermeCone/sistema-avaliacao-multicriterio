package br.ufu.sistemaavaliacao

import br.ufu.sistemaavaliacao.data.model.Categoria
import br.ufu.sistemaavaliacao.data.model.CategoryData
import br.ufu.sistemaavaliacao.data.model.Produto
import br.ufu.sistemaavaliacao.data.repository.DecisionDataSource

class FakeDecisionDataSource(
    private val categorias: Result<List<Categoria>> = Result.success(emptyList()),
    private val dados: Map<String, Result<CategoryData>> = emptyMap(),
    private val falhasCategorias: Int = 0,
    private val falhasDadosCategoria: Int = 0
) : DecisionDataSource {

    companion object {
        /** Fonte falsa com as 2 categorias e os dados de notebooks e smartphones do [TestData]. */
        fun padrao() = FakeDecisionDataSource(
            categorias = Result.success(TestData.categorias),
            dados = mapOf(
                "notebooks" to Result.success(TestData.notebooks),
                "smartphones" to Result.success(TestData.smartphones)
            )
        )
    }

    var chamadasCategorias = 0
        private set
    var chamadasDadosCategoria = 0
        private set
    var chamadasProduto = 0
        private set

    override suspend fun carregarCategorias(): Result<List<Categoria>> {
        chamadasCategorias++
        if (chamadasCategorias <= falhasCategorias) {
            return Result.failure(IllegalStateException("Falha simulada ao carregar categorias."))
        }
        return categorias
    }

    override suspend fun carregarDadosCategoria(categoriaId: String): Result<CategoryData> {
        chamadasDadosCategoria++
        if (chamadasDadosCategoria <= falhasDadosCategoria) {
            return Result.failure(IllegalStateException("Falha simulada ao carregar dados da categoria."))
        }
        return dados[categoriaId]
            ?: Result.failure(IllegalStateException("Categoria '$categoriaId' não encontrada."))
    }

    override suspend fun carregarProdutoPorId(produtoId: String): Result<Produto> {
        chamadasProduto++
        val produto = dados.values.firstNotNullOfOrNull { r ->
            r.getOrNull()?.produtos?.firstOrNull { it.id == produtoId }
        }
        return produto?.let { Result.success(it) }
            ?: Result.failure(IllegalStateException("Produto '$produtoId' não encontrado."))
    }
}
