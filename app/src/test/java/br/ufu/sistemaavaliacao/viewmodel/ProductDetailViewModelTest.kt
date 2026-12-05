package br.ufu.sistemaavaliacao.viewmodel

import app.cash.turbine.test
import br.ufu.sistemaavaliacao.FakeDecisionDataSource
import br.ufu.sistemaavaliacao.MainDispatcherRule
import br.ufu.sistemaavaliacao.TestData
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
}
