package br.ufu.sistemaavaliacao.ui.selecao

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import br.ufu.sistemaavaliacao.TestData
import br.ufu.sistemaavaliacao.domain.ahp.ResultadoAhp
import br.ufu.sistemaavaliacao.ui.theme.SistemaAvaliacaoTheme
import br.ufu.sistemaavaliacao.viewmodel.SessaoDecisao
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SelecaoScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val ahp = ResultadoAhp(List(5) { 0.2 }, 5.0, 0.0, 1.12, 0.0, true)

    private fun sessao(selecionados: Set<String>? = null, produtos: List<br.ufu.sistemaavaliacao.data.model.Produto> = TestData.notebooks.produtos) =
        SessaoDecisao(
            categoria = TestData.notebooks.categoria,
            criterios = TestData.notebooks.criterios,
            produtosDisponiveis = produtos,
            idsSelecionados = selecionados ?: produtos.map { it.id }.toSet(),
            julgamentos = List(5) { List(5) { 1.0 } },
            ahp = ahp,
            valores = emptyMap(),
            indiceCriterio = 0
        )

    private fun mostrar(
        sessao: SessaoDecisao,
        onAlternar: (String) -> Unit = {},
        onComecar: () -> Unit = {},
        onTentarNovamente: () -> Unit = {}
    ) {
        rule.setContent {
            SistemaAvaliacaoTheme {
                SelecaoScreen(sessao, onAlternar, onComecar, onVoltar = {}, onTentarNovamente = onTentarNovamente)
            }
        }
    }

    @Test
    fun mostraTituloSubtituloESeisItens() {
        mostrar(sessao())
        rule.onNodeWithText("Escolha as opções").assertIsDisplayed()
        rule.onNodeWithText("Quais produtos você quer comparar?").assertIsDisplayed()
        TestData.notebooks.produtos.forEach {
            rule.onNodeWithText(it.nome).assertExists()
            rule.onNodeWithText(it.modelo).assertExists()
        }
    }

    @Test
    fun clicarNoItemChamaOnAlternar() {
        var id: String? = null
        mostrar(sessao(), onAlternar = { id = it })
        rule.onNodeWithText("Acer Aspire 5").performClick()
        assertEquals("nb_aspire_5", id)
    }

    @Test
    fun comUmSelecionado_botaoDesabilitadoEAvisoVisivel() {
        mostrar(sessao(setOf("nb_aspire_5")))
        rule.onNodeWithText("Começar avaliação").assertIsNotEnabled()
        rule.onNodeWithText("Selecione pelo menos 2 opções para comparar.").assertIsDisplayed()
    }

    @Test
    fun comDoisSelecionados_botaoHabilitadoEChamaOnComecar() {
        var chamou = false
        mostrar(sessao(setOf("nb_aspire_5", "nb_zenbook_s14")), onComecar = { chamou = true })
        rule.onNodeWithText("Selecione pelo menos 2 opções para comparar.").assertDoesNotExist()
        rule.onNodeWithText("Começar avaliação").assertIsEnabled().performClick()
        assertEquals(true, chamou)
    }

    @Test
    fun naoExisteBotaoAdicionarOpcao() {
        mostrar(sessao())
        rule.onNodeWithText("Adicionar opção").assertDoesNotExist()
    }

    @Test
    fun nomeDe80Caracteres_naoQuebraEBotaoContinuaVisivel() {
        val longo = TestData.notebooks.produtos.first().copy(nome = "N".repeat(80))
        mostrar(sessao(produtos = listOf(longo) + TestData.notebooks.produtos.drop(1)))
        rule.onNodeWithText("N".repeat(80)).assertExists()
        rule.onNodeWithText("Começar avaliação").assertIsDisplayed()
    }

    @Test
    fun semProdutos_mostraVazioComTentarNovamente() {
        var vezes = 0
        mostrar(sessao(produtos = emptyList()), onTentarNovamente = { vezes++ })
        rule.onNodeWithText("Tentar novamente").performClick()
        assertEquals(1, vezes)
    }
}
