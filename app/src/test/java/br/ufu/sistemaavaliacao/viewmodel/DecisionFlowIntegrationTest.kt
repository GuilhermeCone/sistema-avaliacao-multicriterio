package br.ufu.sistemaavaliacao.viewmodel

import br.ufu.sistemaavaliacao.FakeDecisionDataSource
import br.ufu.sistemaavaliacao.MainDispatcherRule
import br.ufu.sistemaavaliacao.TestData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DecisionFlowIntegrationTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    @Test
    fun `fluxo completo com notebooks e igual importancia reproduz o ranking de referencia`() {
        val vm = DecisionViewModel(
            FakeDecisionDataSource(dados = mapOf("notebooks" to Result.success(TestData.notebooks))),
            mainRule.dispatcher
        )
        vm.iniciarSessao("notebooks")
        mainRule.dispatcher.scheduler.advanceUntilIdle()
        vm.processar()
        mainRule.dispatcher.scheduler.advanceUntilIdle()

        val r = (vm.resultado.value as UiState.Success).dados

        assertEquals(
            listOf(
                "nb_ideapad_slim_3i", "nb_macbook_air_m5", "nb_zenbook_s14",
                "nb_aspire_5", "nb_vivobook_go_15", "nb_ideapad_1"
            ),
            r.ranking.map { it.produto.id }
        )
        val esperado = listOf(0.5577, 0.5432, 0.5125, 0.4725, 0.4648, 0.4296)
        val obtido = r.ranking.map { it.coeficienteProximidade }
        esperado.indices.forEach { assertEquals("CCi #$it", esperado[it], obtido[it], 1e-4) }
        assertTrue(obtido.all { it.isFinite() && it in 0.0..1.0 })

        val ideal = listOf(0.1446, 0.0272, 0.1117, 0.0640, 0.1239)
        ideal.indices.forEach { assertEquals("A+ #$it", ideal[it], r.topsis.idealPositivo[it], 1e-4) }
        r.ahp.pesos.forEach { assertEquals(0.2, it, 1e-9) }
    }
}
