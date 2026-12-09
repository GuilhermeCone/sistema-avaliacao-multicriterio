package br.ufu.sistemaavaliacao.e2e

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import br.ufu.sistemaavaliacao.FakeDecisionDataSource
import br.ufu.sistemaavaliacao.TestData
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Bloqueios e falhas com o app inteiro e dados falsos (sem Firestore). */
class BloqueiosE2ETest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun menosDeDoisProdutosBloqueiaAvaliacao() {
        rule.abrirApp()
        rule.abrirNotebooks()
        val ids = TestData.notebooks.produtos.map { it.id }
        ids.drop(1).forEach { rule.alternarProduto(it) }

        rule.onNodeWithText("Começar avaliação").assertIsNotEnabled()
        rule.onNodeWithText("Selecione pelo menos 2 opções para comparar.").assertIsDisplayed()

        rule.alternarProduto(ids.last())
        rule.onNodeWithText("Começar avaliação").assertIsEnabled()
    }

    @Test
    fun matrizInconsistenteBloqueiaAvanco() {
        val alerta = "Julgamentos inconsistentes (RC > 0,10). Revise a comparação."
        rule.abrirApp()
        rule.abrirNotebooks()
        rule.tocar("Começar avaliação")
        rule.esperar("Comparação de critérios")

        // Matriz 5x5 inconsistente do plano de domínio (Task 2), RC ≈ 1,63.
        listOf(
            Triple(0, 1, 9.0), Triple(1, 2, 9.0), Triple(0, 2, 1.0 / 9), Triple(0, 3, 5.0),
            Triple(0, 4, 3.0), Triple(1, 3, 1.0 / 5), Triple(1, 4, 7.0), Triple(2, 3, 3.0),
            Triple(2, 4, 1.0 / 3), Triple(3, 4, 5.0)
        ).forEach { (i, j, valor) -> rule.julgar(i, j, valor) }

        rule.onNodeWithText(alerta).assertIsDisplayed()
        rule.onNodeWithText("Avaliar produtos").assertIsNotEnabled()
        rule.onNodeWithText("1,63").performScrollTo().assertIsDisplayed()

        rule.onNodeWithText("Redefinir").performScrollTo().performClick()
        rule.onNodeWithText(alerta).assertDoesNotExist()
        rule.onNodeWithText("Avaliar produtos").assertIsEnabled()
        rule.assertMatrizDeIgualImportancia()
    }

    @Test
    fun falhaNaRedeMostraErroERetry() {
        val fonte = FakeDecisionDataSource(
            categorias = Result.success(TestData.categorias),
            falhasCategorias = 1
        )
        rule.abrirApp(fonte)

        rule.esperar("Tentar novamente")
        rule.onNodeWithTag("erro").assertIsDisplayed()
        rule.onNodeWithTag("cartao_notebooks").assertDoesNotExist()

        rule.tocar("Tentar novamente")
        rule.esperar("Notebooks")
        TestData.categorias.forEach {
            rule.onNodeWithTag("cartao_${it.id}").assertIsDisplayed()
        }
        rule.onNodeWithTag("erro").assertDoesNotExist()
        assertEquals(2, fonte.chamadasCategorias)
    }
}
