package br.ufu.sistemaavaliacao.e2e

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import br.ufu.sistemaavaliacao.FakeDecisionDataSource
import br.ufu.sistemaavaliacao.data.repository.DecisionDataSource
import br.ufu.sistemaavaliacao.ui.CompareAiApp
import br.ufu.sistemaavaliacao.ui.matriz.EscalaSaaty

private const val ESPERA_MS = 5_000L

/** Monta o app inteiro sem Splash e com uma fonte de dados falsa. */
fun ComposeContentTestRule.abrirApp(fonte: DecisionDataSource = FakeDecisionDataSource.padrao()) {
    setContent { CompareAiApp(fonte, splashMs = 0L) }
}

fun ComposeContentTestRule.esperar(texto: String) {
    waitUntil(ESPERA_MS) { onAllNodesWithText(texto).fetchSemanticsNodes().isNotEmpty() }
}

fun ComposeContentTestRule.tocar(texto: String) {
    esperar(texto)
    onNodeWithText(texto).performClick()
}

/** De Categorias até a Seleção de produtos de Notebooks. */
fun ComposeContentTestRule.abrirNotebooks() {
    esperar("Notebooks")
    onNodeWithTag("cartao_notebooks").performClick()
    esperar("Escolha as opções")
}

/** Cartão da lista (preguiçosa) de produtos, rolando até ele. */
private fun ComposeContentTestRule.cartaoProduto(id: String): SemanticsNodeInteraction {
    onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("produto_$id"))
    return onNodeWithTag("produto_$id")
}

fun ComposeContentTestRule.alternarProduto(id: String) {
    cartaoProduto(id).performClick()
}

fun ComposeContentTestRule.assertProdutoSelecionado(id: String) {
    cartaoProduto(id).assert(hasContentDescription("Selecionado"))
}

fun ComposeContentTestRule.assertProdutoNaoSelecionado(id: String) {
    cartaoProduto(id).assert(hasContentDescription("Não selecionado"))
}

/** Move o slider do par (i, j) para o valor da escala de Saaty. */
fun ComposeContentTestRule.julgar(i: Int, j: Int, valor: Double) {
    val posicao = EscalaSaaty.posicaoDeValor(valor).toFloat()
    onNodeWithTag("par_${i}_$j").performScrollTo()
        .performSemanticsAction(SemanticsActions.SetProgress) { it(posicao) }
    waitForIdle()
}

fun ComposeContentTestRule.assertPosicao(i: Int, j: Int, posicao: Int) {
    onNodeWithTag("par_${i}_$j").assert(
        SemanticsMatcher("slider $i-$j na posição $posicao") {
            it.config[SemanticsProperties.ProgressBarRangeInfo].current == posicao.toFloat()
        }
    )
}

fun ComposeContentTestRule.assertMatrizDeIgualImportancia(criterios: Int = 5) {
    for (i in 0 until criterios) {
        for (j in i + 1 until criterios) assertPosicao(i, j, EscalaSaaty.CENTRO)
    }
}

fun ComposeContentTestRule.daMatrizAteORanking() {
    tocar("Avaliar produtos")
    repeat(4) { tocar("Próximo critério") }
    tocar("Ver resumo")
    tocar("Calcular ranking")
    esperar("Seu ranking")
    waitForIdle()
}
