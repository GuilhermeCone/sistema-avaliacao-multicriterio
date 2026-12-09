package br.ufu.sistemaavaliacao.ui.resumo

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import br.ufu.sistemaavaliacao.ResultadoDeTeste
import br.ufu.sistemaavaliacao.TestData
import br.ufu.sistemaavaliacao.data.model.Produto
import br.ufu.sistemaavaliacao.domain.ahp.ResultadoAhp
import br.ufu.sistemaavaliacao.ui.formatacao.Formatadores
import br.ufu.sistemaavaliacao.ui.theme.SistemaAvaliacaoTheme
import br.ufu.sistemaavaliacao.viewmodel.ResultadoDecisao
import br.ufu.sistemaavaliacao.viewmodel.SessaoDecisao
import br.ufu.sistemaavaliacao.viewmodel.UiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ResumoScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val dados = TestData.notebooks
    private val pesos = listOf(0.4, 0.25, 0.2, 0.1, 0.05)

    private fun sessao(
        produtos: List<Produto> = dados.produtos,
        selecionados: Set<String> = produtos.map { it.id }.toSet()
    ) = SessaoDecisao(
        categoria = dados.categoria,
        criterios = dados.criterios,
        produtosDisponiveis = produtos,
        idsSelecionados = selecionados,
        julgamentos = List(5) { List(5) { 1.0 } },
        ahp = ResultadoAhp(pesos, 5.0, 0.0, 1.12, 0.0, true),
        valores = produtos.associate { p ->
            p.id to dados.criterios.associate { c -> c.id to p.valores.getValue("C${c.ordem}") }
        },
        indiceCriterio = 4
    )

    private class Chamadas {
        var calcular = 0
        var voltar = 0
    }

    private fun mostrar(
        sessao: SessaoDecisao = sessao(),
        resultado: UiState<ResultadoDecisao> = UiState.Idle,
        aguardando: Boolean = false
    ): Chamadas {
        val c = Chamadas()
        rule.setContent {
            SistemaAvaliacaoTheme {
                ResumoScreen(sessao, resultado, aguardando, { c.calcular++ }, { c.voltar++ })
            }
        }
        return c
    }

    private fun dentroDe(tag: String, texto: String) =
        rule.onNode(hasText(texto) and hasAnyAncestor(hasTestTag(tag)), useUnmergedTree = true)

    private val botaoCalcular get() = rule.onNodeWithTag("calcular")

    @Test
    fun mostraTitulosPesosEChipDeRc() {
        mostrar()
        rule.onNodeWithText("Resumo da avaliação").assertIsDisplayed()
        rule.onNodeWithText("Confira antes de calcular o ranking").assertIsDisplayed()
        rule.onNodeWithText("Peso dos critérios").assertIsDisplayed()
        rule.onNodeWithText("Matriz de decisão").assertExists()
        rule.onNodeWithText("RC 0,00").assertExists()
        dados.criterios.forEachIndexed { k, criterio ->
            dentroDe("peso_${criterio.id}", criterio.nome).assertExists()
            dentroDe("peso_${criterio.id}", Formatadores.percentual(pesos[k])).assertExists()
        }
    }

    @Test
    fun tabelaTemSoOsSelecionadosComTodosOsValores() {
        val selecionados = dados.produtos.take(3).map { it.id }.toSet()
        mostrar(sessao(selecionados = selecionados))
        dados.produtos.forEach { p ->
            val tag = "linha_${p.id}"
            if (p.id !in selecionados) {
                rule.onNodeWithTag(tag).assertDoesNotExist()
            } else {
                dentroDe(tag, p.nome).assertExists()
                dados.criterios.forEach { c ->
                    dentroDe(tag, Formatadores.valorComUnidade(p.valores.getValue("C${c.ordem}"), c.unidade))
                        .assertExists()
                }
            }
        }
    }

    @Test
    fun calcularRankingEVoltarChamamCallbacks() {
        val c = mostrar()
        rule.onNode(hasText("Calcular ranking") and hasClickAction()).performClick()
        rule.onNodeWithContentDescription("Voltar").performClick()
        assertEquals(1, c.calcular)
        assertEquals(1, c.voltar)
    }

    @Test
    fun erroMostraAMensagemDoViewModel() {
        val mensagem = "Os julgamentos são inconsistentes (RC > 0,10). Revise a comparação dos critérios."
        mostrar(resultado = UiState.Error(mensagem))
        rule.onNodeWithText(mensagem).assertIsDisplayed()
        rule.onNodeWithText("Calcular ranking").assertIsDisplayed()
    }

    @Test
    fun carregandoMostraProgressoEDesabilitaOBotao() {
        val c = mostrar(resultado = UiState.Loading, aguardando = true)
        rule.onNodeWithText("Calcular ranking").assertDoesNotExist()
        botaoCalcular.assertIsNotEnabled()
        assertEquals(0, c.calcular)
    }

    @Test
    fun sucessoAntigoSemAguardarDeixaOBotaoUsavel() {
        val c = mostrar(resultado = UiState.Success(ResultadoDeTeste.notebooks))
        rule.onNodeWithText("Calcular ranking").performClick()
        assertEquals(1, c.calcular)
    }

    @Test
    fun nomesLongosNaoQuebramATela() {
        val longo = dados.produtos.first().copy(nome = "Notebook ".repeat(40))
        mostrar(sessao(produtos = listOf(longo) + dados.produtos.drop(1)))
        rule.onNodeWithTag("linha_${longo.id}").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Calcular ranking").assertIsDisplayed()
    }
}
