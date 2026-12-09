package br.ufu.sistemaavaliacao.ui.decisao

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.testing.TestNavHostController
import androidx.test.core.app.ApplicationProvider
import br.ufu.sistemaavaliacao.FakeDecisionDataSource
import br.ufu.sistemaavaliacao.TestData
import br.ufu.sistemaavaliacao.ui.CompareAiApp
import br.ufu.sistemaavaliacao.ui.Rotas
import br.ufu.sistemaavaliacao.ui.theme.SistemaAvaliacaoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import androidx.compose.material3.Text

class GrafoDecisaoTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun tocarEmNotebooks_abreSelecaoComSeisProdutos() {
        rule.setContent { CompareAiApp(FakeDecisionDataSource.padrao(), splashMs = 0L) }
        rule.waitUntil(5_000) {
            rule.onAllNodesWithTextCount("Notebooks") > 0
        }
        rule.onNodeWithTag("cartao_notebooks").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTextCount("Escolha as opções") > 0 }
        TestData.notebooks.produtos.forEach { rule.onNodeWithText(it.nome).assertExists() }
        rule.onNodeWithText("Adicionar opção").assertDoesNotExist()
    }

    @Test
    fun sessaoPerdida_abrirSelecaoDiretoVoltaParaCategoriasSemCrash() {
        lateinit var nav: TestNavHostController
        rule.setContent {
            val ctx = ApplicationProvider.getApplicationContext<Context>()
            nav = TestNavHostController(ctx).also { it.navigatorProvider.addNavigator(ComposeNavigator()) }
            SistemaAvaliacaoTheme {
                NavHost(nav, startDestination = Rotas.CATEGORIAS) {
                    composable(Rotas.CATEGORIAS) { Text("TELA_CATEGORIAS") }
                    grafoDecisao(nav, FakeDecisionDataSource.padrao())
                }
            }
        }
        rule.runOnUiThread { nav.navigate(Rotas.SELECAO) }
        rule.waitUntil(5_000) { rule.onAllNodesWithTextCount("TELA_CATEGORIAS") > 0 }
        rule.onNodeWithText("TELA_CATEGORIAS").assertIsDisplayed()
        assertEquals(Rotas.CATEGORIAS, nav.currentDestination?.route)
    }

    @Test
    fun falhaAoCarregar_mostraErroETentarNovamenteRefazASessao() {
        val fonte = FakeDecisionDataSource(
            categorias = Result.success(TestData.categorias),
            dados = mapOf("notebooks" to Result.success(TestData.notebooks)),
            falhasDadosCategoria = 1
        )
        rule.setContent { CompareAiApp(fonte, splashMs = 0L) }
        rule.waitUntil(5_000) { rule.onAllNodesWithTextCount("Notebooks") > 0 }
        rule.onNodeWithTag("cartao_notebooks").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTextCount("Tentar novamente") > 0 }
        rule.onNodeWithText("Não foi possível carregar a categoria.").assertIsDisplayed()
        rule.onNodeWithText("Tentar novamente").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTextCount("Escolha as opções") > 0 }
        TestData.notebooks.produtos.forEach { rule.onNodeWithText(it.nome).assertExists() }
        assertEquals(2, fonte.chamadasDadosCategoria)
    }

    @Test
    fun voltarDoRankingAoResumoNaoNavegaDeNovo() {
        val nav = abrirApp()
        irAteORanking()
        rule.onNodeWithContentDescription("Voltar").performClick()
        rule.waitForIdle()
        assertEquals(Rotas.RESUMO, nav.currentDestination?.route)
        rule.onNodeWithText("Resumo da avaliação").assertIsDisplayed()
        // O botão continua utilizável e o segundo cálculo (resultado idêntico) também navega.
        tocar("Calcular ranking")
        esperar("Seu ranking")
        rule.waitForIdle()
        assertEquals(Rotas.RANKING, nav.currentDestination?.route)
    }

    @Test
    fun detalhesAbreEVoltaParaORanking() {
        val nav = abrirApp()
        irAteORanking()
        tocar("Ver detalhes da análise")
        esperar("Matriz normalizada")
        assertEquals(Rotas.DETALHES, nav.currentDestination?.route)
        rule.onNodeWithContentDescription("Voltar").performClick()
        rule.waitForIdle()
        assertEquals(Rotas.RANKING, nav.currentDestination?.route)
    }

    @Test
    fun novaAvaliacaoVoltaParaCategoriasEDescartaASessao() {
        val nav = abrirApp()
        esperar("Notebooks")
        rule.onNodeWithTag("cartao_notebooks").performClick()
        esperar("Escolha as opções")
        // Altera a sessão para provar que ela será descartada.
        val removido = TestData.notebooks.produtos.first()
        rule.onNodeWithText(removido.nome).performClick()
        tocar("Começar avaliação")
        esperar("Comparação de critérios")
        rule.onNodeWithTag("par_0_1").performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { it(7f) }
        daMatrizAteORanking()
        tocar("Nova avaliação")
        rule.waitForIdle()

        assertEquals(Rotas.CATEGORIAS, nav.currentDestination?.route)
        assertEquals(1, nav.currentBackStack.value.count { it.destination.route == Rotas.CATEGORIAS })

        rule.onNodeWithTag("cartao_notebooks").performClick()
        esperar("Escolha as opções")
        tocar("Começar avaliação")
        esperar("Comparação de critérios")
        rule.onNodeWithTag("par_0_1").assert(
            SemanticsMatcher("slider na posição de igual importância") {
                it.config[SemanticsProperties.ProgressBarRangeInfo].current == 8f
            }
        )
        tocar("Avaliar produtos")
        esperar("Critério 1 de 5")
        TestData.notebooks.produtos.forEach { rule.onNodeWithTag("valor_${it.id}").assertExists() }
    }

    private fun abrirApp(): NavHostController {
        lateinit var nav: NavHostController
        rule.setContent {
            nav = rememberNavController()
            CompareAiApp(FakeDecisionDataSource.padrao(), splashMs = 0L, navController = nav)
        }
        return nav
    }

    private fun esperar(texto: String) {
        rule.waitUntil(5_000) { rule.onAllNodesWithTextCount(texto) > 0 }
    }

    private fun tocar(texto: String) {
        esperar(texto)
        rule.onNodeWithText(texto).performClick()
    }

    private fun irAteORanking() {
        esperar("Notebooks")
        rule.onNodeWithTag("cartao_notebooks").performClick()
        tocar("Começar avaliação")
        daMatrizAteORanking()
    }

    private fun daMatrizAteORanking() {
        tocar("Avaliar produtos")
        repeat(4) { tocar("Próximo critério") }
        tocar("Ver resumo")
        tocar("Calcular ranking")
        esperar("Seu ranking")
        rule.waitForIdle()
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithTextCount(t: String): Int =
        onAllNodesWithText(t).fetchSemanticsNodes().size
}
