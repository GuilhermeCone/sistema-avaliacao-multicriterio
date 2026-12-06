package br.ufu.sistemaavaliacao.ui.decisao

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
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

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithTextCount(t: String): Int =
        onAllNodesWithText(t).fetchSemanticsNodes().size
}
