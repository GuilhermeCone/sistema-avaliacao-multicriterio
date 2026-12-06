package br.ufu.sistemaavaliacao.ui.componentes

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import br.ufu.sistemaavaliacao.ui.theme.SistemaAvaliacaoTheme
import br.ufu.sistemaavaliacao.viewmodel.UiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class EstadosDeTelaTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun loading_mostraIndicadorDeCarregamento() {
        rule.setContent {
            SistemaAvaliacaoTheme {
                ConteudoDoEstado<Int>(UiState.Loading, onTentarNovamente = {}) { Text("conteudo $it") }
            }
        }
        rule.onNodeWithTag("carregando").assertIsDisplayed()
    }

    @Test
    fun idle_mostraIndicadorDeCarregamento() {
        rule.setContent {
            SistemaAvaliacaoTheme {
                ConteudoDoEstado<Int>(UiState.Idle, onTentarNovamente = {}) { Text("conteudo $it") }
            }
        }
        rule.onNodeWithTag("carregando").assertIsDisplayed()
    }

    @Test
    fun erro_mostraMensagemEBotaoQueChamaCallback() {
        var cliques = 0
        rule.setContent {
            SistemaAvaliacaoTheme {
                ConteudoDoEstado<Int>(UiState.Error("x"), onTentarNovamente = { cliques++ }) { Text("conteudo $it") }
            }
        }
        rule.onNodeWithText("x").assertIsDisplayed()
        rule.onNodeWithText("Tentar novamente").assertIsDisplayed().performClick()
        assertEquals(1, cliques)
    }

    @Test
    fun sucesso_renderizaConteudoComOValor() {
        rule.setContent {
            SistemaAvaliacaoTheme {
                ConteudoDoEstado(UiState.Success(7), onTentarNovamente = {}) { Text("conteudo $it") }
            }
        }
        rule.onNodeWithText("conteudo 7").assertIsDisplayed()
    }
}
