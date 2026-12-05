package br.ufu.sistemaavaliacao

import br.ufu.sistemaavaliacao.data.model.Categoria
import br.ufu.sistemaavaliacao.data.model.CategoryData
import br.ufu.sistemaavaliacao.data.model.Produto
import br.ufu.sistemaavaliacao.data.repository.DecisionDataSource

class FakeDecisionDataSource(
    private val categorias: Result<List<Categoria>> = Result.success(emptyList()),
    private val dados: Map<String, Result<CategoryData>> = emptyMap()
) : DecisionDataSource {

    var chamadasCategorias = 0
        private set
    var chamadasDadosCategoria = 0
        private set
    var chamadasProduto = 0
        private set

    override suspend fun carregarCategorias(): Result<List<Categoria>> {
        chamadasCategorias++
        return categorias
    }

    override suspend fun carregarDadosCategoria(categoriaId: String): Result<CategoryData> {
        chamadasDadosCategoria++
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
