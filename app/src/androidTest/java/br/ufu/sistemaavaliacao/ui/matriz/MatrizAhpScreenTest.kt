package br.ufu.sistemaavaliacao.ui.matriz

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import br.ufu.sistemaavaliacao.TestData
import br.ufu.sistemaavaliacao.domain.ahp.ResultadoAhp
import br.ufu.sistemaavaliacao.ui.theme.SistemaAvaliacaoTheme
import br.ufu.sistemaavaliacao.viewmodel.SessaoDecisao
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test

class MatrizAhpScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val igual = ResultadoAhp(List(5) { 0.2 }, 5.0, 0.0, 1.12, 0.0, true)
    private val inconsistente = ResultadoAhp(
        listOf(0.45, 0.2, 0.15, 0.12, 0.08), 6.0, 0.25, 1.12, 1.63, false
    )

    // Matriz inconsistente 5x5 do plano-implementacao.md (Task 2).
    private fun matrizInconsistente(): List<List<Double>> {
        val m = Array(5) { DoubleArray(5) { 1.0 } }
        val pares = mapOf(
            (0 to 1) to 9.0, (1 to 2) to 9.0, (0 to 2) to 1 / 9.0, (0 to 3) to 5.0,
            (0 to 4) to 3.0, (1 to 3) to 1 / 5.0, (1 to 4) to 7.0, (2 to 3) to 3.0,
            (2 to 4) to 1 / 3.0, (3 to 4) to 5.0
        )
        pares.forEach { (p, v) -> m[p.first][p.second] = v; m[p.second][p.first] = 1 / v }
        return m.map { it.toList() }
    }

    private fun sessao(
        julgamentos: List<List<Double>> = List(5) { List(5) { 1.0 } },
        ahp: ResultadoAhp = igual,
        criterios: List<br.ufu.sistemaavaliacao.data.model.Criterio> = TestData.notebooks.criterios
    ) = SessaoDecisao(
        categoria = TestData.notebooks.categoria,
        criterios = criterios,
        produtosDisponiveis = TestData.notebooks.produtos,
        idsSelecionados = TestData.notebooks.produtos.map { it.id }.toSet(),
        julgamentos = julgamentos,
        ahp = ahp,
        valores = emptyMap(),
        indiceCriterio = 0
    )

    private fun mostrar(
        sessao: SessaoDecisao,
        onJulgamento: (Int, Int, Double) -> Unit = { _, _, _ -> },
        onRedefinir: () -> Unit = {},
        onAvaliar: () -> Unit = {}
    ) {
        rule.setContent {
            SistemaAvaliacaoTheme {
                MatrizAhpScreen(sessao, onJulgamento, onRedefinir, onAvaliar, onVoltar = {})
            }
        }
    }

    private val ehSlider = SemanticsMatcher("tag começa com par_") { node ->
        node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("par_") == true
    }

    @Test
    fun mostraTituloESubtitulo() {
        mostrar(sessao())
        rule.onNodeWithText("Comparação de critérios").assertExists()
        rule.onNodeWithText("Compare dois a dois, em escala de 1 a 9").assertExists()
    }

    @Test
    fun cincoCriteriosTemExatamenteDezCartoesComNomes() {
        mostrar(sessao())
        rule.onAllNodes(ehSlider).assertCountEquals(10)
        TestData.notebooks.criterios.forEach {
            // 4 cartões em que o critério aparece + 1 barra de pesos
            rule.onAllNodesWithText(it.nome).assertCountEquals(5)
        }
        rule.onAllNodesWithText("Igual").assertCountEquals(10)
    }

    @Test
    fun igualImportancia_mostraRcZeroPesosVinteEBotaoHabilitado() {
        mostrar(sessao())
        rule.onNodeWithText("Razão de consistência").assertExists()
        rule.onNodeWithText("0,00").assertExists()
        rule.onNodeWithText("Dentro do limite").assertExists()
        rule.onNodeWithText("Pesos calculados").assertExists()
        rule.onAllNodesWithText("20%").assertCountEquals(5)
        rule.onNodeWithText("Julgamentos inconsistentes (RC > 0,10). Revise a comparação.")
            .assertDoesNotExist()
        rule.onNodeWithText("Avaliar produtos").assertIsEnabled()
    }

    @Test
    fun moverSliderParaEsquerdaEDireitaChamaOnJulgamento() {
        val chamadas = mutableListOf<Triple<Int, Int, Double>>()
        mostrar(sessao(), onJulgamento = { i, j, v -> chamadas += Triple(i, j, v) })
        rule.onNodeWithTag("par_0_1").performSemanticsAction(SemanticsActions.SetProgress) { it(0f) }
        rule.onNodeWithTag("par_0_1").performSemanticsAction(SemanticsActions.SetProgress) { it(16f) }
        assertEquals(Triple(0, 1, 9.0), chamadas[0])
        assertEquals(0, chamadas[1].first)
        assertEquals(1, chamadas[1].second)
        assertEquals(1 / 9.0, chamadas[1].third, 1e-9)
    }

    @Test
    fun sessaoInconsistente_mostraAlertaBloqueiaBotaoEDestacaParMaisInconsistente() {
        val s = sessao(matrizInconsistente(), inconsistente)
        mostrar(s)
        rule.onNodeWithText("Julgamentos inconsistentes (RC > 0,10). Revise a comparação.").assertExists()
        rule.onNodeWithText("Avaliar produtos").assertIsNotEnabled()
        val par = s.parMaisInconsistente
        assertNotNull(par)
        val destacado = SemanticsMatcher("destacado") { node ->
            node.config.getOrNull(SemanticsProperties.StateDescription) == "Revisar este par"
        }
        rule.onAllNodes(destacado).assertCountEquals(1)
        rule.onNodeWithTag("cartao_${par!!.first}_${par.second}").assert(destacado)
    }

    @Test
    fun redefinirChamaOnRedefinir() {
        var vezes = 0
        mostrar(sessao(), onRedefinir = { vezes++ })
        rule.onNodeWithText("Redefinir").performClick()
        assertEquals(1, vezes)
    }

    @Test
    fun avaliarProdutosChamaOnAvaliar() {
        var vezes = 0
        mostrar(sessao(), onAvaliar = { vezes++ })
        rule.onNodeWithText("Avaliar produtos").performClick()
        assertEquals(1, vezes)
    }

    @Test
    fun umCriterio_semSlidersERcZeroSemCrash() {
        mostrar(
            sessao(
                julgamentos = listOf(listOf(1.0)),
                ahp = ResultadoAhp(listOf(1.0), 1.0, 0.0, 0.0, 0.0, true),
                criterios = TestData.notebooks.criterios.take(1)
            )
        )
        rule.onAllNodes(ehSlider).assertCountEquals(0)
        rule.onNodeWithText("0,00").performScrollTo()
        rule.onNodeWithText("Dentro do limite").assertExists()
    }
}
