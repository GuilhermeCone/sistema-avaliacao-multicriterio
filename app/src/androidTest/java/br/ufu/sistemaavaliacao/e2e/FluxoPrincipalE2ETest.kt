package br.ufu.sistemaavaliacao.e2e

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import br.ufu.sistemaavaliacao.TestData
import org.junit.Rule
import org.junit.Test

/** Fluxo principal com o app inteiro e dados falsos (sem Firestore). */
class FluxoPrincipalE2ETest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun fluxoCompletoAteORanking() {
        rule.abrirApp()
        rule.abrirNotebooks()
        TestData.notebooks.produtos.forEach { rule.assertProdutoSelecionado(it.id) }
        rule.tocar("Começar avaliação")

        rule.esperar("Comparação de critérios")
        rule.assertMatrizDeIgualImportancia()
        rule.onNodeWithText("Dentro do limite").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Avaliar produtos").assertIsEnabled()
        rule.tocar("Avaliar produtos")

        for (k in 1..4) {
            rule.esperar("Critério $k de 5")
            rule.tocar("Próximo critério")
        }
        rule.esperar("Critério 5 de 5")
        rule.tocar("Ver resumo")
        rule.esperar("Resumo da avaliação")
        rule.tocar("Calcular ranking")
        rule.esperar("Seu ranking")

        rule.onNodeWithTag("trofeu", useUnmergedTree = true).assertIsDisplayed()
        assertNoCartao("melhor_opcao", nomeDe("nb_ideapad_slim_3i"))
        assertNoCartao("melhor_opcao", "56% de afinidade")
        assertNoCartao("melhor_opcao", "Índice de proximidade 0,56")

        // Ordem decrescente de proximidade: 0,5432 0,5125 0,4725 0,4648 0,4296.
        listOf(
            "nb_macbook_air_m5" to "0,54",
            "nb_zenbook_s14" to "0,51",
            "nb_aspire_5" to "0,47",
            "nb_vivobook_go_15" to "0,46",
            "nb_ideapad_1" to "0,43"
        ).forEachIndexed { i, (id, indice) ->
            val tag = "posicao_${i + 2}"
            assertNoCartao(tag, nomeDe(id))
            assertNoCartao(tag, indice)
        }
        rule.onNodeWithTag("posicao_7").assertDoesNotExist()
    }

    @Test
    fun novaAvaliacaoDescartaASessao() {
        rule.abrirApp()
        rule.abrirNotebooks()
        // Altera a sessão (um produto a menos e um julgamento) para provar o descarte.
        val removido = TestData.notebooks.produtos.first().id
        rule.alternarProduto(removido)
        rule.assertProdutoNaoSelecionado(removido)
        rule.tocar("Começar avaliação")
        rule.esperar("Comparação de critérios")
        rule.julgar(0, 1, 2.0)
        rule.assertPosicao(0, 1, 7)
        rule.daMatrizAteORanking()

        rule.tocar("Nova avaliação")
        rule.esperar("O que você quer avaliar hoje?")

        rule.abrirNotebooks()
        TestData.notebooks.produtos.forEach { rule.assertProdutoSelecionado(it.id) }
        rule.tocar("Começar avaliação")
        rule.esperar("Comparação de critérios")
        rule.assertMatrizDeIgualImportancia()
    }

    private fun nomeDe(id: String) = TestData.notebooks.produtos.first { it.id == id }.nome

    private fun assertNoCartao(tag: String, texto: String) {
        rule.onNode(hasText(texto) and hasAnyAncestor(hasTestTag(tag)), useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
    }
}
