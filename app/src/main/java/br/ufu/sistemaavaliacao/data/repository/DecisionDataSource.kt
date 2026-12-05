package br.ufu.sistemaavaliacao.data.repository

import br.ufu.sistemaavaliacao.data.model.Categoria
import br.ufu.sistemaavaliacao.data.model.CategoryData
import br.ufu.sistemaavaliacao.data.model.Produto

/** Fronteira de dados usada pelos ViewModels (permite fakes em testes JVM). */
interface DecisionDataSource {
    suspend fun carregarCategorias(): Result<List<Categoria>>
    suspend fun carregarDadosCategoria(categoriaId: String): Result<CategoryData>
    suspend fun carregarProdutoPorId(produtoId: String): Result<Produto>
}
