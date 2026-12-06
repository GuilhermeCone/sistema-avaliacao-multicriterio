package br.ufu.sistemaavaliacao.ui.categorias

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import br.ufu.sistemaavaliacao.data.model.Categoria
import br.ufu.sistemaavaliacao.ui.theme.SistemaAvaliacaoTheme
import br.ufu.sistemaavaliacao.viewmodel.UiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CategoriasScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val notebooks = Categoria("notebooks", "Notebooks", "Compare notebooks para estudo e trabalho")
    private val smartphones = Categoria("smartphones", "Smartphones", "Compare celulares por custo-benefício")
    private val todas = listOf(notebooks, smartphones)

    private fun mostrar(
        estado: UiState<List<Categoria>>,
        consulta: String = "",
        filtradas: List<Categoria> = (estado as? UiState.Success)?.dados ?: emptyList(),
        onBuscar: (String) -> Unit = {},
        onSelecionar: (String) -> Unit = {},
        onTentarNovamente: () -> Unit = {}
    ) {
        rule.setContent {
            SistemaAvaliacaoTheme {
                CategoriasScreen(estado, consulta, filtradas, onBuscar, onSelecionar, onTentarNovamente)
            }
        }
    }

    @Test
    fun mostraTituloESubtitulo() {
        mostrar(UiState.Success(todas))
        rule.onNodeWithText("O que você quer avaliar hoje?").assertIsDisplayed()
        rule.onNodeWithText("Escolha uma categoria para começar.").assertIsDisplayed()
    }

    @Test
    fun sucesso_mostraDoisCartoesComNomeEDescricao() {
        mostrar(UiState.Success(todas))
        rule.onNodeWithTag("cartao_notebooks").assertIsDisplayed()
        rule.onNodeWithTag("cartao_smartphones").assertIsDisplayed()
        rule.onNodeWithText("Compare notebooks para estudo e trabalho").assertIsDisplayed()
        rule.onNodeWithText("Compare celulares por custo-benefício").assertIsDisplayed()
        rule.onNodeWithText("Recomendados").assertIsDisplayed()
        rule.onNodeWithTag("chip_notebooks").assertIsDisplayed()
        rule.onNodeWithTag("chip_smartphones").assertIsDisplayed()
    }

    @Test
    fun chipsSaoLimitadosATres() {
        val quatro = (1..4).map { Categoria("c$it", "Cat $it", "d") }
        mostrar(UiState.Success(quatro))
        rule.onNodeWithTag("chip_c3").assertIsDisplayed()
        rule.onNodeWithTag("chip_c4").assertDoesNotExist()
    }

    @Test
    fun cliqueNoCartao_chamaOnSelecionar() {
        var id: String? = null
        mostrar(UiState.Success(todas), onSelecionar = { id = it })
        rule.onNodeWithTag("cartao_notebooks").performClick()
        assertEquals("notebooks", id)
    }

    @Test
    fun cliqueNoChip_chamaOnSelecionar() {
        var id: String? = null
        mostrar(UiState.Success(todas), onSelecionar = { id = it })
        rule.onNodeWithTag("chip_notebooks").performClick()
        assertEquals("notebooks", id)
    }

    @Test
    fun digitarNaBusca_chamaOnBuscar() {
        var texto: String? = null
        mostrar(UiState.Success(todas), onBuscar = { texto = it })
        rule.onNodeWithTag("busca").performTextInput("note")
        assertEquals("note", texto)
    }

    @Test
    fun buscaSemResultado_mostraNenhumaCategoriaEncontrada() {
        mostrar(UiState.Success(todas), consulta = "xyz", filtradas = emptyList())
        rule.onNodeWithText("Nenhuma categoria encontrada").assertIsDisplayed()
    }

    @Test
    fun erro_mostraMensagemETentarNovamente() {
        var cliques = 0
        mostrar(UiState.Error("Falha de rede"), onTentarNovamente = { cliques++ })
        rule.onNodeWithText("Falha de rede").assertIsDisplayed()
        rule.onNodeWithText("Tentar novamente").assertIsDisplayed().performClick()
        assertEquals(1, cliques)
    }

    @Test
    fun bancoVazio_mostraEstadoVazioComTentarNovamente() {
        var cliques = 0
        mostrar(UiState.Success(emptyList()), onTentarNovamente = { cliques++ })
        rule.onNodeWithTag("categorias_vazio").assertIsDisplayed()
        rule.onNodeWithText("Tentar novamente").assertIsDisplayed().performClick()
        assertEquals(1, cliques)
    }

    @Test
    fun nomeLongo_naoQuebraLayout() {
        val longa = Categoria("longa", "A".repeat(80), "B".repeat(200))
        mostrar(UiState.Success(listOf(longa, notebooks)))
        rule.onNodeWithTag("cartao_longa").assertIsDisplayed()
        rule.onNodeWithTag("cartao_notebooks").assertExists()
    }
}
