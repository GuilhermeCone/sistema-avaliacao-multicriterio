package br.ufu.sistemaavaliacao.ui.ranking

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import br.ufu.sistemaavaliacao.ResultadoDeTeste
import br.ufu.sistemaavaliacao.ui.formatacao.Formatadores
import br.ufu.sistemaavaliacao.ui.theme.SistemaAvaliacaoTheme
import br.ufu.sistemaavaliacao.viewmodel.ResultadoDecisao
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RankingScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val resultado = ResultadoDeTeste.notebooks

    private class Chamadas {
        var detalhes = 0
        var nova = 0
        var voltar = 0
    }

    private fun mostrar(r: ResultadoDecisao = resultado): Chamadas {
        val c = Chamadas()
        rule.setContent {
            SistemaAvaliacaoTheme {
                RankingScreen(r, { c.detalhes++ }, { c.nova++ }, { c.voltar++ })
            }
        }
        return c
    }

    private fun dentroDe(tag: String, texto: String) =
        rule.onNode(hasText(texto) and hasAnyAncestor(hasTestTag(tag)), useUnmergedTree = true)

    @Test
    fun vencedorEmDestaqueComTrofeuEAfinidade() {
        mostrar()
        val primeiro = resultado.ranking.first()
        assertEquals("nb_ideapad_slim_3i", primeiro.produto.id)
        assertEquals("56% de afinidade", Formatadores.afinidade(0.5577))
        rule.onNodeWithText("Seu ranking").assertIsDisplayed()
        dentroDe("melhor_opcao", "Melhor opção").assertExists()
        dentroDe("melhor_opcao", primeiro.produto.nome).assertExists()
        dentroDe("melhor_opcao", "56% de afinidade").assertExists()
        dentroDe("melhor_opcao", "Índice de proximidade 0,56").assertExists()
        rule.onNodeWithTag("trofeu", useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithText("Alta consistência").assertIsDisplayed()
    }

    @Test
    fun outrasOpcoesListamPosicoes2a6EmOrdemDecrescente() {
        mostrar()
        rule.onNodeWithText("Outras opções").assertExists()
        val indices = resultado.ranking.map { it.coeficienteProximidade }
        assertTrue(indices.zipWithNext().all { (a, b) -> a >= b })
        var topoAnterior = Float.NEGATIVE_INFINITY
        resultado.ranking.drop(1).forEach { r ->
            val tag = "posicao_${r.posicao}"
            dentroDe(tag, r.posicao.toString()).assertExists()
            dentroDe(tag, r.produto.nome).assertExists()
            dentroDe(tag, Formatadores.indice(r.coeficienteProximidade)).assertExists()
            // Posição vertical sem rolar: confirma que a ordem visual segue o ranking.
            val topo = rule.onNodeWithTag(tag).fetchSemanticsNode().positionInRoot.y
            assertTrue(topo > topoAnterior)
            topoAnterior = topo
        }
        rule.onNodeWithTag("posicao_1").assertDoesNotExist()
        rule.onNodeWithTag("posicao_7").assertDoesNotExist()
        rule.onNodeWithTag("posicao_6").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun botoesChamamSeusCallbacks() {
        val c = mostrar()
        rule.onNodeWithText("Ver detalhes da análise").performClick()
        rule.onNodeWithText("Nova avaliação").performClick()
        rule.onNodeWithContentDescription("Voltar").performClick()
        assertEquals(1, c.detalhes)
        assertEquals(1, c.nova)
        assertEquals(1, c.voltar)
    }

    @Test
    fun semConsistenciaNaoMostraOSelo() {
        mostrar(resultado.copy(ahp = resultado.ahp.copy(consistente = false)))
        rule.onNodeWithText("Alta consistência").assertDoesNotExist()
    }

    @Test
    fun nomeLongoNaoQuebraATela() {
        val primeiro = resultado.ranking.first()
        val longo = primeiro.copy(produto = primeiro.produto.copy(nome = "Notebook ".repeat(40)))
        mostrar(resultado.copy(ranking = listOf(longo) + resultado.ranking.drop(1)))
        rule.onNodeWithTag("trofeu", useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithText("Ver detalhes da análise").assertIsDisplayed()
        rule.onNodeWithTag("posicao_6").performScrollTo().assertIsDisplayed()
    }
}
