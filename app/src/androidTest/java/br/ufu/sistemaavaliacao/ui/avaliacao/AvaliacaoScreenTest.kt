package br.ufu.sistemaavaliacao.ui.avaliacao

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import br.ufu.sistemaavaliacao.TestData
import br.ufu.sistemaavaliacao.data.model.Produto
import br.ufu.sistemaavaliacao.domain.ahp.ResultadoAhp
import br.ufu.sistemaavaliacao.ui.theme.SistemaAvaliacaoTheme
import br.ufu.sistemaavaliacao.viewmodel.SessaoDecisao
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AvaliacaoScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val dados = TestData.notebooks
    private val ahp = ResultadoAhp(List(5) { 0.2 }, 5.0, 0.0, 1.12, 0.0, true)

    private fun sessao(
        indice: Int = 0,
        produtos: List<Produto> = dados.produtos,
        selecionados: Set<String> = produtos.map { it.id }.toSet(),
        valores: Map<String, Map<String, Double>> = produtos.associate { p ->
            p.id to dados.criterios.associate { c -> c.id to (p.valores["C${c.ordem}"] ?: 0.0) }
        }
    ) = SessaoDecisao(
        categoria = dados.categoria,
        criterios = dados.criterios,
        produtosDisponiveis = produtos,
        idsSelecionados = selecionados,
        julgamentos = List(5) { List(5) { 1.0 } },
        ahp = ahp,
        valores = valores,
        indiceCriterio = indice
    )

    private class Chamadas {
        val valores = mutableListOf<Triple<String, String, Double>>()
        var proximo = 0
        var anterior = 0
        var voltar = 0
        var concluir = 0
    }

    private fun mostrar(sessao: SessaoDecisao, c: Chamadas = Chamadas()): Chamadas {
        rule.setContent {
            SistemaAvaliacaoTheme {
                AvaliacaoScreen(
                    sessao = sessao,
                    onValor = { p, k, v -> c.valores += Triple(p, k, v) },
                    onProximo = { c.proximo++ },
                    onAnterior = { c.anterior++ },
                    onVoltar = { c.voltar++ },
                    onConcluir = { c.concluir++ }
                )
            }
        }
        return c
    }

    @Test
    fun mostraTituloProgressoEProdutosSelecionados() {
        val selecionados = dados.produtos.take(3).map { it.id }.toSet()
        mostrar(sessao(selecionados = selecionados))
        rule.onNodeWithText("Avaliação dos produtos").assertIsDisplayed()
        rule.onNodeWithText("Critério 1 de 5").assertIsDisplayed()
        rule.onNodeWithText("20% concluído").assertIsDisplayed()
        rule.onAllNodesWithTag("segmento", useUnmergedTree = true).assertCountEquals(5)
        dados.produtos.forEach { p ->
            val tag = "valor_${p.id}"
            if (p.id in selecionados) rule.onNodeWithTag(tag).assertExists()
            else rule.onNodeWithTag(tag).assertDoesNotExist()
        }
        // IdeaPad 1 e Vivobook Go 15 têm a mesma pontuação.
        rule.onAllNodesWithText("4.575 pontos").assertCountEquals(2)
    }

    @Test
    fun maisSomaPassoEMenosSubtrai() {
        val c = mostrar(sessao(indice = 4)) // nota: passo 0,5
        val p = dados.produtos.first()
        rule.onNodeWithTag("mais_${p.id}").performScrollTo().performClick()
        rule.onNodeWithTag("menos_${p.id}").performScrollTo().performClick()
        assertEquals(Triple(p.id, "nb_c5", 2.5), c.valores[0])
        assertEquals(Triple(p.id, "nb_c5", 1.5), c.valores[1])
    }

    @Test
    fun menosEmZeroNaoChamaComNegativo() {
        val p = dados.produtos.first()
        val zerado = sessao(valores = mapOf(p.id to mapOf("nb_c1" to 0.0)))
        val c = mostrar(zerado)
        rule.onNodeWithTag("menos_${p.id}").performScrollTo().performClick()
        assertTrue(c.valores.none { it.third < 0.0 })
    }

    @Test
    fun menosAbaixoDoPassoFazClampEmZero() {
        val p = dados.produtos.first()
        // passo de "pontos" com maior valor 9145 = 500; valor 100 deve virar 0, nunca negativo.
        val c = mostrar(sessao(valores = mapOf(p.id to mapOf("nb_c1" to 100.0))))
        rule.onNodeWithTag("menos_${p.id}").performScrollTo().performClick()
        assertEquals(listOf(Triple(p.id, "nb_c1", 0.0)), c.valores)
    }

    @Test
    fun virgulaDecimalEAceita() {
        val c = mostrar(sessao())
        val p = dados.produtos.first()
        rule.onNodeWithTag("valor_${p.id}").performScrollTo().performTextReplacement("12,5")
        assertEquals(Triple(p.id, "nb_c1", 12.5), c.valores.last())
    }

    @Test
    fun textoInvalidoNaoChamaOnValorEMantemOValorAntigo() {
        val c = mostrar(sessao())
        val p = dados.produtos.first()
        listOf("", "abc", "-3", "NaN", "Infinity").forEach {
            rule.onNodeWithTag("valor_${p.id}").performScrollTo().performTextReplacement(it)
        }
        assertTrue(c.valores.isEmpty())
        rule.onAllNodesWithText("4.575 pontos").assertCountEquals(2)
    }

    @Test
    fun proximoCriterioChamaOnProximo() {
        val c = mostrar(sessao(indice = 1))
        rule.onNodeWithText("Próximo critério").performClick()
        assertEquals(1, c.proximo)
        assertEquals(0, c.concluir)
    }

    @Test
    fun ultimoCriterioMostraVerResumo() {
        val c = mostrar(sessao(indice = 4))
        rule.onNodeWithText("Critério 5 de 5").assertIsDisplayed()
        rule.onNodeWithText("100% concluído").assertIsDisplayed()
        rule.onNodeWithText("Próximo critério").assertDoesNotExist()
        rule.onNodeWithText("Ver resumo").performClick()
        assertEquals(1, c.concluir)
        assertEquals(0, c.proximo)
    }

    @Test
    fun voltarNoCriterio2ChamaOnAnterior() {
        val c = mostrar(sessao(indice = 1))
        rule.onNodeWithContentDescription("Voltar").performClick()
        assertEquals(1, c.anterior)
        assertEquals(0, c.voltar)
    }

    @Test
    fun voltarNoCriterio1ChamaOnVoltar() {
        val c = mostrar(sessao(indice = 0))
        rule.onNodeWithContentDescription("Voltar").performClick()
        assertEquals(1, c.voltar)
        assertEquals(0, c.anterior)
    }

    @Test
    fun nomeLongoDeProdutoNaoQuebraATela() {
        val longo = dados.produtos.first().copy(nome = "Notebook ".repeat(30), resumoSpecs = "spec ".repeat(60))
        val c = mostrar(sessao(produtos = listOf(longo, dados.produtos[1])))
        rule.onNodeWithTag("valor_${longo.id}").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Próximo critério").assertIsDisplayed()
        assertTrue(c.valores.isEmpty())
    }
}
