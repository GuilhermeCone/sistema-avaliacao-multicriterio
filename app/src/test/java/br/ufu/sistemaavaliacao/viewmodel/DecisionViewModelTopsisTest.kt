package br.ufu.sistemaavaliacao.viewmodel

import app.cash.turbine.test
import br.ufu.sistemaavaliacao.FakeDecisionDataSource
import br.ufu.sistemaavaliacao.MainDispatcherRule
import br.ufu.sistemaavaliacao.TestData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DecisionViewModelTopsisTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private fun criarVm(dispatcher: kotlinx.coroutines.CoroutineDispatcher = mainRule.dispatcher) =
        DecisionViewModel(
            FakeDecisionDataSource(
                dados = mapOf("notebooks" to Result.success(TestData.notebooks))
            ),
            dispatcher
        )

    private fun DecisionViewModel.iniciarEAguardar() {
        iniciarSessao("notebooks")
        mainRule.dispatcher.scheduler.advanceUntilIdle()
    }

    private fun DecisionViewModel.processarEAguardar() {
        processar()
        mainRule.dispatcher.scheduler.advanceUntilIdle()
    }

    private fun DecisionViewModel.atual(): SessaoDecisao =
        (sessao.value as UiState.Success).dados

    private fun DecisionViewModel.resultadoOk(): ResultadoDecisao =
        (resultado.value as UiState.Success).dados

    private fun DecisionViewModel.tornarInconsistente() {
        definirJulgamento(0, 1, 9.0); definirJulgamento(1, 2, 9.0)
        definirJulgamento(0, 2, 1.0 / 9)
        definirJulgamento(0, 3, 5.0); definirJulgamento(0, 4, 3.0)
        definirJulgamento(1, 3, 1.0 / 5); definirJulgamento(1, 4, 7.0)
        definirJulgamento(2, 3, 3.0); definirJulgamento(2, 4, 1.0 / 3)
        definirJulgamento(3, 4, 5.0)
    }

    @Test
    fun `definirValor altera o valor e a sessao reflete`() {
        val vm = criarVm()
        vm.iniciarEAguardar()
        vm.definirValor("nb_ideapad_1", "nb_c1", 12345.0)
        assertEquals(12345.0, vm.atual().valores["nb_ideapad_1"]!!["nb_c1"]!!, 0.0)
        assertEquals(2692.80, vm.atual().valores["nb_ideapad_1"]!!["nb_c2"]!!, 0.0)
    }

    @Test
    fun `definirValor rejeita NaN, infinito e negativo mantendo o valor antigo`() = runTest {
        val vm = criarVm()
        vm.iniciarEAguardar()
        val antes = vm.sessao.value
        vm.mensagens.test {
            vm.definirValor("nb_ideapad_1", "nb_c1", Double.NaN)
            assertTrue(awaitItem().isNotBlank())
            vm.definirValor("nb_ideapad_1", "nb_c1", Double.POSITIVE_INFINITY)
            assertTrue(awaitItem().isNotBlank())
            vm.definirValor("nb_ideapad_1", "nb_c1", Double.NEGATIVE_INFINITY)
            assertTrue(awaitItem().isNotBlank())
            vm.definirValor("nb_ideapad_1", "nb_c1", -1.0)
            assertTrue(awaitItem().isNotBlank())
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(antes, vm.sessao.value)
        assertEquals(4575.0, vm.atual().valores["nb_ideapad_1"]!!["nb_c1"]!!, 0.0)
    }

    @Test
    fun `definirValor aceita zero`() {
        val vm = criarVm()
        vm.iniciarEAguardar()
        vm.definirValor("nb_ideapad_1", "nb_c5", 0.0)
        assertEquals(0.0, vm.atual().valores["nb_ideapad_1"]!!["nb_c5"]!!, 0.0)
    }

    @Test
    fun `definirValor com produto ou criterio desconhecido emite mensagem`() = runTest {
        val vm = criarVm()
        vm.iniciarEAguardar()
        val antes = vm.sessao.value
        vm.mensagens.test {
            vm.definirValor("xyz", "nb_c1", 1.0)
            assertTrue(awaitItem().isNotBlank())
            vm.definirValor("nb_ideapad_1", "xyz", 1.0)
            assertTrue(awaitItem().isNotBlank())
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(antes, vm.sessao.value)
    }

    @Test
    fun `definirValor antes de iniciarSessao emite mensagem sem lancar`() = runTest {
        val vm = criarVm()
        vm.mensagens.test {
            vm.definirValor("nb_ideapad_1", "nb_c1", 1.0)
            assertTrue(awaitItem().isNotBlank())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `proximoCriterio e criterioAnterior respeitam os limites 0 e n-1`() {
        val vm = criarVm()
        vm.iniciarEAguardar()
        vm.criterioAnterior()
        assertEquals(0, vm.atual().indiceCriterio)
        repeat(10) { vm.proximoCriterio() }
        assertEquals(4, vm.atual().indiceCriterio)
        vm.criterioAnterior()
        assertEquals(3, vm.atual().indiceCriterio)
        repeat(10) { vm.criterioAnterior() }
        assertEquals(0, vm.atual().indiceCriterio)
    }

    @Test
    fun `proximoCriterio antes de iniciarSessao nao lanca`() {
        val vm = criarVm()
        vm.proximoCriterio()
        vm.criterioAnterior()
        assertEquals(UiState.Idle, vm.sessao.value)
    }

    @Test
    fun `processar antes de iniciarSessao emite Error sem lancar`() {
        val vm = criarVm()
        vm.processarEAguardar()
        assertTrue(vm.resultado.value is UiState.Error)
    }

    @Test
    fun `processar com julgamentos inconsistentes emite Error e nunca Success`() = runTest {
        val vm = criarVm()
        vm.iniciarEAguardar()
        vm.tornarInconsistente()
        assertTrue(vm.atual().ahp.rc > 0.10)

        val emissoes = mutableListOf<UiState<ResultadoDecisao>>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.resultado.collect { emissoes += it }
        }
        vm.processarEAguardar()
        mainRule.dispatcher.scheduler.advanceUntilIdle()

        assertTrue(emissoes.none { it is UiState.Success })
        val ultimo = emissoes.last()
        assertTrue(ultimo is UiState.Error)
        val mensagem = (ultimo as UiState.Error).mensagem
        assertTrue(mensagem, mensagem.contains("RC") && mensagem.contains("0,10"))
        assertTrue(vm.resultado.value is UiState.Error)
    }

    @Test
    fun `processar com menos de 2 produtos selecionados emite Error`() {
        val vm = criarVm()
        vm.iniciarEAguardar()
        TestData.notebooks.produtos.drop(1).forEach { vm.alternarProduto(it.id) }
        vm.processarEAguardar()
        assertTrue(vm.resultado.value is UiState.Error)
    }

    @Test
    fun `processar consistente emite Loading e depois Success`() = runTest {
        val vm = criarVm()
        vm.iniciarEAguardar()
        vm.resultado.test {
            assertEquals(UiState.Idle, awaitItem())
            vm.processar()
            assertEquals(UiState.Loading, awaitItem())
            val r = (awaitItem() as UiState.Success).dados
            assertEquals((1..6).toList(), r.ranking.map { it.posicao })
            val ccs = r.ranking.map { it.coeficienteProximidade }
            assertEquals(ccs.sortedDescending(), ccs)
            assertTrue(ccs.all { it.isFinite() && it in 0.0..1.0 })
            assertEquals(6, r.produtos.size)
            assertEquals(6, r.topsis.matrizPonderada.size)
            assertTrue(r.topsis.matrizPonderada.all { it.size == 5 })
            assertEquals(5, r.criterios.size)
            assertTrue(r.ahp.consistente)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `processar considera apenas os produtos selecionados`() {
        val vm = criarVm()
        vm.iniciarEAguardar()
        vm.alternarProduto("nb_aspire_5")
        vm.alternarProduto("nb_ideapad_1")
        vm.processarEAguardar()
        val r = vm.resultadoOk()
        assertEquals(4, r.ranking.size)
        assertEquals(4, r.produtos.size)
        assertEquals(4, r.topsis.proximidade.size)
        assertTrue(r.ranking.none { it.produto.id == "nb_aspire_5" || it.produto.id == "nb_ideapad_1" })
        // mesma ordem de produtosDisponiveis
        assertEquals(
            TestData.notebooks.produtos.map { it.id }.filter { it != "nb_aspire_5" && it != "nb_ideapad_1" },
            r.produtos.map { it.id }
        )
    }

    @Test
    fun `processar usa valores editados e pesos do AHP`() {
        val vm = criarVm()
        vm.iniciarEAguardar()
        // C1 (desempenho) domina: perfeitamente consistente (9/9 = 1 entre os demais)
        (1..4).forEach { vm.definirJulgamento(0, it, 9.0) }
        assertTrue(vm.atual().ahp.consistente)
        vm.processarEAguardar()
        val antes = vm.resultadoOk()
        assertNotEquals("nb_ideapad_1", antes.ranking.first().produto.id)
        assertEquals(vm.atual().ahp.pesos, antes.ahp.pesos)

        vm.definirValor("nb_ideapad_1", "nb_c1", 1_000_000.0)
        vm.processarEAguardar()
        val depois = vm.resultadoOk()
        assertEquals("nb_ideapad_1", depois.ranking.first().produto.id)
        assertTrue(depois.ranking.all { it.coeficienteProximidade.isFinite() && it.coeficienteProximidade in 0.0..1.0 })
    }

    @Test
    fun `processar roda em dispatcherPadrao`() = runTest {
        val padrao = StandardTestDispatcher(kotlinx.coroutines.test.TestCoroutineScheduler()) // scheduler proprio, separado do Main
        val vm = criarVm(padrao)
        vm.iniciarSessao("notebooks")
        mainRule.dispatcher.scheduler.runCurrent()
        padrao.scheduler.advanceUntilIdle()
        mainRule.dispatcher.scheduler.advanceUntilIdle()
        assertTrue(vm.sessao.value is UiState.Success)

        vm.processar()
        mainRule.dispatcher.scheduler.advanceUntilIdle() // Main livre, mas o calculo espera o dispatcherPadrao
        assertEquals(UiState.Loading, vm.resultado.value)
        padrao.scheduler.advanceUntilIdle()
        mainRule.dispatcher.scheduler.advanceUntilIdle()
        assertTrue(vm.resultado.value is UiState.Success)
    }

    @Test
    fun `processar inconsistente cancela job anterior em andamento e nunca sobrescreve o Error com Success`() = runTest {
        val padrao = StandardTestDispatcher(kotlinx.coroutines.test.TestCoroutineScheduler())
        val vm = criarVm(padrao)
        vm.iniciarSessao("notebooks")
        mainRule.dispatcher.scheduler.runCurrent()
        padrao.scheduler.advanceUntilIdle()
        mainRule.dispatcher.scheduler.advanceUntilIdle()

        val emissoes = mutableListOf<UiState<ResultadoDecisao>>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.resultado.collect { emissoes += it }
        }
        vm.processar() // job fica pendente no dispatcherPadrao
        mainRule.dispatcher.scheduler.advanceUntilIdle()
        assertEquals(UiState.Loading, vm.resultado.value)

        vm.tornarInconsistente()
        vm.processar()
        padrao.scheduler.advanceUntilIdle()
        mainRule.dispatcher.scheduler.advanceUntilIdle()
        padrao.scheduler.advanceUntilIdle()
        mainRule.dispatcher.scheduler.advanceUntilIdle()

        assertTrue(vm.resultado.value is UiState.Error)
        assertTrue(emissoes.none { it is UiState.Success })
        assertTrue(emissoes.last() is UiState.Error)
    }

    @Test
    fun `editar julgamento durante processamento em andamento nunca deixa Success`() = runTest {
        val padrao = StandardTestDispatcher(kotlinx.coroutines.test.TestCoroutineScheduler())
        val vm = criarVm(padrao)
        vm.iniciarSessao("notebooks")
        mainRule.dispatcher.scheduler.runCurrent()
        padrao.scheduler.advanceUntilIdle()
        mainRule.dispatcher.scheduler.advanceUntilIdle()

        val emissoes = mutableListOf<UiState<ResultadoDecisao>>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.resultado.collect { emissoes += it }
        }
        vm.processar()
        mainRule.dispatcher.scheduler.advanceUntilIdle()
        assertEquals(UiState.Loading, vm.resultado.value)

        vm.tornarInconsistente()
        repeat(2) {
            padrao.scheduler.advanceUntilIdle()
            mainRule.dispatcher.scheduler.advanceUntilIdle()
        }
        assertTrue(emissoes.none { it is UiState.Success })
        assertEquals(UiState.Idle, vm.resultado.value)
    }

    @Test
    fun `edicoes validas apos Success invalidam o resultado`() {
        val acoes: List<(DecisionViewModel) -> Unit> = listOf(
            { it.definirJulgamento(0, 1, 3.0) },
            { it.definirJulgamento(0, 1, 3.0); it.processarEAguardar(); it.redefinirJulgamentos() },
            { it.definirValor("nb_ideapad_1", "nb_c1", 10.0) },
            { it.alternarProduto("nb_aspire_5") },
        )
        acoes.forEach { acao ->
            val vm = criarVm()
            vm.iniciarEAguardar()
            vm.processarEAguardar()
            if (vm.resultado.value !is UiState.Success) vm.processarEAguardar()
            assertTrue(vm.resultado.value is UiState.Success)
            acao(vm)
            assertEquals(UiState.Idle, vm.resultado.value)
        }
    }

    @Test
    fun `edicao invalida mantem o resultado Success intacto`() {
        val vm = criarVm()
        vm.iniciarEAguardar()
        vm.processarEAguardar()
        val antes = vm.resultado.value
        assertTrue(antes is UiState.Success)
        vm.definirValor("nb_ideapad_1", "nb_c1", Double.NaN)
        vm.definirValor("xyz", "nb_c1", 1.0)
        vm.alternarProduto("xyz")
        vm.definirJulgamento(0, 0, 3.0)
        vm.definirJulgamento(0, 1, 10.0)
        vm.proximoCriterio()
        vm.criterioAnterior()
        assertEquals(antes, vm.resultado.value)
    }

    @Test
    fun `processar duas vezes gera o mesmo ranking`() {
        val vm = criarVm()
        vm.iniciarEAguardar()
        vm.processarEAguardar()
        val a = vm.resultadoOk().ranking
        vm.processarEAguardar()
        val b = vm.resultadoOk().ranking
        assertEquals(a, b)
    }

    @Test
    fun `novaAvaliacao volta sessao e resultado para Idle e nova sessao recomeca do seeder`() {
        val vm = criarVm()
        vm.iniciarEAguardar()
        vm.definirJulgamento(0, 1, 5.0)
        vm.definirValor("nb_ideapad_1", "nb_c1", 1.0)
        vm.processarEAguardar()
        assertTrue(vm.resultado.value is UiState.Success)

        vm.novaAvaliacao()
        assertEquals(UiState.Idle, vm.sessao.value)
        assertEquals(UiState.Idle, vm.resultado.value)

        vm.iniciarEAguardar()
        val s = vm.atual()
        assertTrue(s.julgamentos.all { l -> l.all { it == 1.0 } })
        assertEquals(4575.0, s.valores["nb_ideapad_1"]!!["nb_c1"]!!, 0.0)
        assertEquals(0, s.indiceCriterio)
        assertEquals(6, s.produtosSelecionados.size)
        assertFalse(vm.resultado.value is UiState.Success)
    }
}
