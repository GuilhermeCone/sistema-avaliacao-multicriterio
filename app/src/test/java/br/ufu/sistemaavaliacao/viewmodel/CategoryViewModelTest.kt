package br.ufu.sistemaavaliacao.viewmodel

import app.cash.turbine.test
import br.ufu.sistemaavaliacao.FakeDecisionDataSource
import br.ufu.sistemaavaliacao.MainDispatcherRule
import br.ufu.sistemaavaliacao.TestData
import br.ufu.sistemaavaliacao.data.model.Categoria
import br.ufu.sistemaavaliacao.data.model.CategoryData
import br.ufu.sistemaavaliacao.data.model.Produto
import br.ufu.sistemaavaliacao.data.repository.DecisionDataSource
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CategoryViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val categorias = listOf(TestData.notebooks.categoria, TestData.smartphones.categoria)

    private fun fonteOk() = FakeDecisionDataSource(
        categorias = Result.success(categorias),
        dados = mapOf(
            "notebooks" to Result.success(TestData.notebooks),
            "smartphones" to Result.success(TestData.smartphones)
        )
    )

    @Test
    fun `estado inicial e Idle`() = runTest {
        val vm = CategoryViewModel(fonteOk())
        assertEquals(UiState.Idle, vm.categorias.value)
        assertEquals(UiState.Idle, vm.categoriaSelecionada.value)
        assertEquals("", vm.consulta.value)
    }

    @Test
    fun `carregarCategorias emite Loading e depois Success com 2 categorias`() = runTest {
        val vm = CategoryViewModel(fonteOk())
        vm.categorias.test {
            assertEquals(UiState.Idle, awaitItem())
            vm.carregarCategorias()
            assertEquals(UiState.Loading, awaitItem())
            val sucesso = awaitItem() as UiState.Success
            assertEquals(listOf("notebooks", "smartphones"), sucesso.dados.map { it.id })
        }
    }

    @Test
    fun `carregarCategorias emite Error quando a fonte falha`() = runTest {
        val vm = CategoryViewModel(
            FakeDecisionDataSource(categorias = Result.failure(RuntimeException("sem rede")))
        )
        vm.categorias.test {
            assertEquals(UiState.Idle, awaitItem())
            vm.carregarCategorias()
            assertEquals(UiState.Loading, awaitItem())
            val erro = awaitItem() as UiState.Error
            assertTrue(erro.mensagem.isNotBlank())
        }
    }

    @Test
    fun `retry apos erro funciona`() = runTest {
        var chamadas = 0
        val fonte = object : DecisionDataSource {
            override suspend fun carregarCategorias(): Result<List<Categoria>> =
                if (chamadas++ == 0) Result.failure(RuntimeException("falha"))
                else Result.success(categorias)

            override suspend fun carregarDadosCategoria(categoriaId: String): Result<CategoryData> =
                error("não usado")

            override suspend fun carregarProdutoPorId(produtoId: String): Result<Produto> =
                error("não usado")
        }
        val vm = CategoryViewModel(fonte)
        vm.categorias.test {
            assertEquals(UiState.Idle, awaitItem())
            vm.carregarCategorias()
            assertEquals(UiState.Loading, awaitItem())
            assertTrue(awaitItem() is UiState.Error)
            vm.carregarCategorias()
            assertEquals(UiState.Loading, awaitItem())
            assertTrue(awaitItem() is UiState.Success)
        }
    }

    @Test
    fun `buscar filtra por nome sem diferenciar maiusculas`() = runTest {
        val vm = CategoryViewModel(fonteOk())
        vm.categoriasFiltradas.test {
            assertEquals(emptyList<Categoria>(), awaitItem())
            vm.carregarCategorias()
            assertEquals(2, awaitItem().size)
            vm.buscar("NOTE")
            assertEquals(listOf("notebooks"), awaitItem().map { it.id })
        }
    }

    @Test
    fun `buscar com texto vazio devolve todas`() = runTest {
        val vm = CategoryViewModel(fonteOk())
        vm.categoriasFiltradas.test {
            awaitItem()
            vm.carregarCategorias()
            assertEquals(2, awaitItem().size)
            vm.buscar("NOTE")
            assertEquals(1, awaitItem().size)
            vm.buscar("")
            assertEquals(2, awaitItem().size)
        }
    }

    @Test
    fun `buscar sem resultado devolve lista vazia`() = runTest {
        val vm = CategoryViewModel(fonteOk())
        vm.categoriasFiltradas.test {
            awaitItem()
            vm.carregarCategorias()
            assertEquals(2, awaitItem().size)
            vm.buscar("zzzz")
            assertEquals(emptyList<Categoria>(), awaitItem())
        }
    }

    @Test
    fun `selecionarCategoria emite Success com 6 produtos e 5 criterios`() = runTest {
        val vm = CategoryViewModel(fonteOk())
        vm.categoriaSelecionada.test {
            assertEquals(UiState.Idle, awaitItem())
            vm.selecionarCategoria("notebooks")
            assertEquals(UiState.Loading, awaitItem())
            val dados = (awaitItem() as UiState.Success).dados
            assertEquals(6, dados.produtos.size)
            assertEquals(5, dados.criterios.size)
        }
    }

    @Test
    fun `selecionarCategoria com id desconhecido emite Error`() = runTest {
        val vm = CategoryViewModel(fonteOk())
        vm.categoriaSelecionada.test {
            assertEquals(UiState.Idle, awaitItem())
            vm.selecionarCategoria("inexistente")
            assertEquals(UiState.Loading, awaitItem())
            assertTrue(awaitItem() is UiState.Error)
        }
    }
}
