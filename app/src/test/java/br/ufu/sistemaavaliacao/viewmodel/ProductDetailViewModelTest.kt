package br.ufu.sistemaavaliacao.viewmodel

import app.cash.turbine.test
import br.ufu.sistemaavaliacao.FakeDecisionDataSource
import br.ufu.sistemaavaliacao.MainDispatcherRule
import br.ufu.sistemaavaliacao.TestData
import br.ufu.sistemaavaliacao.data.model.Categoria
import br.ufu.sistemaavaliacao.data.model.CategoryData
import br.ufu.sistemaavaliacao.data.model.Produto
import br.ufu.sistemaavaliacao.data.repository.DecisionDataSource
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ProductDetailViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private fun fonteOk() = FakeDecisionDataSource(
        dados = mapOf(
            "notebooks" to Result.success(TestData.notebooks),
            "smartphones" to Result.success(TestData.smartphones)
        )
    )

    @Test
    fun `estado inicial e Idle`() = runTest {
        val vm = ProductDetailViewModel(fonteOk())
        assertEquals(UiState.Idle, vm.detalhe.value)
    }

    @Test
    fun `carregar emite Success com o produto e os criterios da categoria`() = runTest {
        val vm = ProductDetailViewModel(fonteOk())
        vm.detalhe.test {
            assertEquals(UiState.Idle, awaitItem())
            vm.carregar("notebooks", "nb_aspire_5")
            assertEquals(UiState.Loading, awaitItem())
            val detalhe = (awaitItem() as UiState.Success).dados
            assertEquals("nb_aspire_5", detalhe.produto.id)
            assertEquals(5, detalhe.criterios.size)
            assertEquals(TestData.notebooks.criterios, detalhe.criterios)
        }
    }

    @Test
    fun `produto inexistente emite Error`() = runTest {
        val vm = ProductDetailViewModel(fonteOk())
        vm.detalhe.test {
            assertEquals(UiState.Idle, awaitItem())
            vm.carregar("notebooks", "nao_existe")
            assertEquals(UiState.Loading, awaitItem())
            assertTrue((awaitItem() as UiState.Error).mensagem.isNotBlank())
        }
    }

    @Test
    fun `produto de outra categoria emite Error`() = runTest {
        val vm = ProductDetailViewModel(fonteOk())
        vm.detalhe.test {
            assertEquals(UiState.Idle, awaitItem())
            vm.carregar("notebooks", "sp_moto_g56")
            assertEquals(UiState.Loading, awaitItem())
            assertTrue(awaitItem() is UiState.Error)
        }
    }

    @Test
    fun `categoria inexistente emite Error`() = runTest {
        val vm = ProductDetailViewModel(fonteOk())
        vm.detalhe.test {
            assertEquals(UiState.Idle, awaitItem())
            vm.carregar("inexistente", "nb_aspire_5")
            assertEquals(UiState.Loading, awaitItem())
            assertTrue((awaitItem() as UiState.Error).mensagem.isNotBlank())
        }
    }

    @Test
    fun `falha da fonte emite Error em portugues`() = runTest {
        val fonte = FakeDecisionDataSource(
            dados = mapOf("notebooks" to Result.failure(RuntimeException("sem rede")))
        )
        val vm = ProductDetailViewModel(fonte)
        vm.detalhe.test {
            assertEquals(UiState.Idle, awaitItem())
            vm.carregar("notebooks", "nb_aspire_5")
            assertEquals(UiState.Loading, awaitItem())
            val erro = awaitItem() as UiState.Error
            assertTrue(erro.mensagem.isNotBlank())
            assertTrue(erro.mensagem.contains("produto"))
        }
    }

    @Test
    fun `carregar mais recente vence carga antiga lenta`() = runTest {
        val primeira = CompletableDeferred<Result<CategoryData>>()
        var chamadas = 0
        val fonte = object : DecisionDataSource {
            override suspend fun carregarCategorias(): Result<List<Categoria>> = error("não usado")

            override suspend fun carregarDadosCategoria(categoriaId: String): Result<CategoryData> =
                if (chamadas++ == 0) primeira.await() else Result.success(TestData.smartphones)

            override suspend fun carregarProdutoPorId(produtoId: String): Result<Produto> =
                error("não usado")
        }
        val vm = ProductDetailViewModel(fonte)
        vm.carregar("notebooks", "nb_aspire_5")
        mainRule.dispatcher.scheduler.runCurrent()
        vm.carregar("smartphones", "sp_moto_g56")
        mainRule.dispatcher.scheduler.runCurrent()
        primeira.complete(Result.success(TestData.notebooks))
        mainRule.dispatcher.scheduler.advanceUntilIdle()
        val detalhe = (vm.detalhe.value as UiState.Success).dados
        assertEquals("sp_moto_g56", detalhe.produto.id)
    }
}
