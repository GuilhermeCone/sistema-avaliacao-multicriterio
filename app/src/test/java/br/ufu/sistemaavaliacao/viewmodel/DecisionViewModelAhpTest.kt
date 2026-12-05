package br.ufu.sistemaavaliacao.viewmodel

import app.cash.turbine.test
import br.ufu.sistemaavaliacao.FakeDecisionDataSource
import br.ufu.sistemaavaliacao.MainDispatcherRule
import br.ufu.sistemaavaliacao.TestData
import br.ufu.sistemaavaliacao.data.model.CategoryData
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DecisionViewModelAhpTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private fun fonte(dados: CategoryData = TestData.notebooks) = FakeDecisionDataSource(
        dados = mapOf(dados.categoria.id to Result.success(dados))
    )

    private fun criarVm(dados: CategoryData = TestData.notebooks) =
        DecisionViewModel(fonte(dados), mainRule.dispatcher)

    private fun DecisionViewModel.iniciarEAguardar(id: String = "notebooks") {
        iniciarSessao(id)
        mainRule.dispatcher.scheduler.advanceUntilIdle()
    }

    private fun DecisionViewModel.atual(): SessaoDecisao =
        (sessao.value as UiState.Success).dados

    private fun mensagemDeErro(vm: DecisionViewModel): String =
        (vm.sessao.value as UiState.Error).mensagem

    @Test
    fun `iniciarSessao emite Loading e depois Success com 6 produtos selecionados, matriz de igual importancia e rc 0`() =
        runTest {
            val vm = criarVm()
            vm.sessao.test {
                assertEquals(UiState.Idle, awaitItem())
                vm.iniciarSessao("notebooks")
                assertEquals(UiState.Loading, awaitItem())
                val s = (awaitItem() as UiState.Success).dados
                assertEquals(6, s.produtosSelecionados.size)
                assertEquals(6, s.produtosDisponiveis.size)
                assertEquals(5, s.criterios.size)
                assertEquals(0, s.indiceCriterio)
                assertTrue(s.julgamentos.all { linha -> linha.all { it == 1.0 } })
                assertEquals(0.0, s.ahp.rc, 1e-9)
                assertTrue(s.podeAvancarDaMatriz)
                assertTrue(s.podeComecarAvaliacao)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `iniciarSessao ordena criterios por ordem`() {
        val embaralhado = TestData.notebooks.copy(criterios = TestData.notebooks.criterios.reversed())
        val vm = criarVm(embaralhado)
        vm.iniciarEAguardar()
        assertEquals(listOf(1, 2, 3, 4, 5), vm.atual().criterios.map { it.ordem })
    }

    @Test
    fun `iniciarSessao expoe valores do seeder`() {
        val vm = criarVm()
        vm.iniciarEAguardar()
        assertEquals(2692.80, vm.atual().valores["nb_ideapad_1"]!!["nb_c2"]!!, 0.0)
    }

    @Test
    fun `iniciarSessao com categoria inexistente emite Error`() {
        val vm = criarVm()
        vm.iniciarEAguardar("nao_existe")
        assertTrue(vm.sessao.value is UiState.Error)
    }

    @Test
    fun `iniciarSessao com falha da fonte emite Error`() {
        val vm = DecisionViewModel(
            FakeDecisionDataSource(dados = mapOf("notebooks" to Result.failure(RuntimeException("boom")))),
            mainRule.dispatcher
        )
        vm.iniciarEAguardar()
        val mensagem = mensagemDeErro(vm)
        assertTrue(mensagem.isNotBlank())
        assertFalse(mensagem.contains("boom"))
    }

    @Test
    fun `iniciarSessao com produto sem valor de criterio emite Error`() {
        val produtos = TestData.notebooks.produtos.toMutableList()
        produtos[0] = produtos[0].copy(valores = produtos[0].valores - "C3")
        val vm = criarVm(TestData.notebooks.copy(produtos = produtos))
        vm.iniciarEAguardar()
        assertTrue(vm.sessao.value is UiState.Error)
    }

    @Test
    fun `iniciarSessao com tipo de criterio desconhecido emite Error`() {
        val criterios = TestData.notebooks.criterios.toMutableList()
        criterios[0] = criterios[0].copy(tipo = "XPTO")
        val vm = criarVm(TestData.notebooks.copy(criterios = criterios))
        vm.iniciarEAguardar()
        assertTrue(vm.sessao.value is UiState.Error)
    }

    @Test
    fun `iniciarSessao sem criterios emite Error`() {
        val vm = criarVm(TestData.notebooks.copy(criterios = emptyList()))
        vm.iniciarEAguardar()
        assertTrue(vm.sessao.value is UiState.Error)
    }

    @Test
    fun `iniciarSessao com valor NaN emite Error`() {
        val produtos = TestData.notebooks.produtos.toMutableList()
        produtos[0] = produtos[0].copy(valores = produtos[0].valores + ("C1" to Double.NaN))
        val vm = criarVm(TestData.notebooks.copy(produtos = produtos))
        vm.iniciarEAguardar()
        assertTrue(vm.sessao.value is UiState.Error)
    }

    @Test
    fun `definirJulgamento atualiza o reciproco e recalcula o ahp`() {
        val vm = criarVm()
        vm.iniciarEAguardar()
        vm.definirJulgamento(0, 1, 3.0)
        val s = vm.atual()
        assertEquals(3.0, s.julgamentos[0][1], 1e-9)
        assertEquals(1.0 / 3, s.julgamentos[1][0], 1e-9)
        assertEquals(1.0, s.ahp.pesos.sum(), 1e-9)
        assertTrue(s.ahp.pesos[0] > s.ahp.pesos[1])
    }

    @Test
    fun `matriz de igual importancia permite avancar`() {
        val vm = criarVm()
        vm.iniciarEAguardar()
        assertTrue(vm.atual().podeAvancarDaMatriz)
    }

    @Test
    fun `julgamentos inconsistentes bloqueiam o avanco`() {
        val vm = criarVm()
        vm.iniciarEAguardar()
        vm.definirJulgamento(0, 1, 9.0); vm.definirJulgamento(1, 2, 9.0)
        vm.definirJulgamento(0, 2, 1.0 / 9)
        vm.definirJulgamento(0, 3, 5.0); vm.definirJulgamento(0, 4, 3.0)
        vm.definirJulgamento(1, 3, 1.0 / 5); vm.definirJulgamento(1, 4, 7.0)
        vm.definirJulgamento(2, 3, 3.0); vm.definirJulgamento(2, 4, 1.0 / 3)
        vm.definirJulgamento(3, 4, 5.0)
        val s = vm.atual()
        assertTrue(s.ahp.rc > 0.10)
        assertFalse(s.podeAvancarDaMatriz)
        assertTrue(s.ahp.rc.isFinite())
        assertTrue(s.ahp.pesos.all { it.isFinite() })
    }

    @Test
    fun `parMaisInconsistente so existe quando o RC bloqueia`() {
        val vm = criarVm()
        vm.iniciarEAguardar()
        assertEquals(null, vm.atual().parMaisInconsistente)
        vm.definirJulgamento(0, 1, 9.0); vm.definirJulgamento(1, 2, 9.0)
        vm.definirJulgamento(0, 2, 1.0 / 9)
        vm.definirJulgamento(0, 3, 5.0); vm.definirJulgamento(0, 4, 3.0)
        vm.definirJulgamento(1, 3, 1.0 / 5); vm.definirJulgamento(1, 4, 7.0)
        vm.definirJulgamento(2, 3, 3.0); vm.definirJulgamento(2, 4, 1.0 / 3)
        vm.definirJulgamento(3, 4, 5.0)
        assertTrue(vm.atual().parMaisInconsistente != null)
        vm.redefinirJulgamentos()
        assertEquals(null, vm.atual().parMaisInconsistente)
    }

    @Test
    fun `definirJulgamento na diagonal, fora de Saaty ou com indice invalido emite mensagem e nao altera a sessao`() =
        runTest {
            val vm = criarVm()
            vm.iniciarEAguardar()
            val antes = vm.sessao.value
            vm.mensagens.test {
                vm.definirJulgamento(1, 1, 3.0)
                assertTrue(awaitItem().isNotBlank())
                vm.definirJulgamento(0, 1, 10.0)
                assertTrue(awaitItem().isNotBlank())
                vm.definirJulgamento(0, 1, 0.0)
                assertTrue(awaitItem().isNotBlank())
                vm.definirJulgamento(0, 1, Double.NaN)
                assertTrue(awaitItem().isNotBlank())
                vm.definirJulgamento(0, 1, Double.POSITIVE_INFINITY)
                assertTrue(awaitItem().isNotBlank())
                vm.definirJulgamento(-1, 2, 3.0)
                assertTrue(awaitItem().isNotBlank())
                vm.definirJulgamento(0, 5, 3.0)
                assertTrue(awaitItem().isNotBlank())
                cancelAndIgnoreRemainingEvents()
            }
            assertEquals(antes, vm.sessao.value)
        }

    @Test
    fun `definirJulgamento antes de iniciarSessao emite mensagem sem lancar`() = runTest {
        val vm = criarVm()
        vm.mensagens.test {
            vm.definirJulgamento(0, 1, 3.0)
            assertTrue(awaitItem().isNotBlank())
            vm.redefinirJulgamentos()
            assertTrue(awaitItem().isNotBlank())
            vm.alternarProduto("nb_ideapad_1")
            assertTrue(awaitItem().isNotBlank())
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(UiState.Idle, vm.sessao.value)
    }

    @Test
    fun `redefinirJulgamentos volta a igual importancia`() {
        val vm = criarVm()
        vm.iniciarEAguardar()
        vm.definirJulgamento(0, 1, 7.0)
        vm.redefinirJulgamentos()
        val s = vm.atual()
        assertTrue(s.julgamentos.all { linha -> linha.all { it == 1.0 } })
        assertEquals(0.0, s.ahp.rc, 1e-9)
        assertTrue(s.podeAvancarDaMatriz)
    }

    @Test
    fun `alternarProduto desmarca e marca`() {
        val vm = criarVm()
        vm.iniciarEAguardar()
        vm.alternarProduto("nb_aspire_5")
        assertFalse("nb_aspire_5" in vm.atual().idsSelecionados)
        assertEquals(5, vm.atual().produtosSelecionados.size)
        vm.alternarProduto("nb_aspire_5")
        assertTrue("nb_aspire_5" in vm.atual().idsSelecionados)
        assertEquals(
            TestData.notebooks.produtos.map { it.id },
            vm.atual().produtosSelecionados.map { it.id }
        )
    }

    @Test
    fun `desmarcar ate sobrar 1 deixa podeComecarAvaliacao falso`() {
        val vm = criarVm()
        vm.iniciarEAguardar()
        TestData.notebooks.produtos.drop(1).forEach { vm.alternarProduto(it.id) }
        assertEquals(1, vm.atual().produtosSelecionados.size)
        assertFalse(vm.atual().podeComecarAvaliacao)
    }

    @Test
    fun `alternarProduto com id inexistente emite mensagem`() = runTest {
        val vm = criarVm()
        vm.iniciarEAguardar()
        val antes = vm.sessao.value
        vm.mensagens.test {
            vm.alternarProduto("xyz")
            assertTrue(awaitItem().isNotBlank())
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(antes, vm.sessao.value)
    }
}
