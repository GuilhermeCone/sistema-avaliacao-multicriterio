package br.ufu.sistemaavaliacao.ui.ranking

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import br.ufu.sistemaavaliacao.ResultadoDeTeste
import br.ufu.sistemaavaliacao.ui.formatacao.Formatadores
import br.ufu.sistemaavaliacao.ui.theme.SistemaAvaliacaoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DetalhesAnaliseScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val resultado = ResultadoDeTeste.notebooks
    private var voltar = 0

    private fun mostrar() {
        rule.setContent {
            SistemaAvaliacaoTheme { DetalhesAnaliseScreen(resultado) { voltar++ } }
        }
    }

    private fun existeEm(tag: String, texto: String) {
        rule.onAllNodes(hasText(texto) and hasAnyAncestor(hasTestTag(tag)), useUnmergedTree = true)
            .onFirst().assertExists()
    }

    @Test
    fun mostraMatrizesESolucoesIdeais() {
        mostrar()
        rule.onNodeWithText("Detalhes da análise").assertIsDisplayed()
        listOf("Matriz normalizada", "Matriz ponderada", "Solução ideal (A+)", "Anti-ideal (A−)").forEach {
            rule.onAllNodesWithText(it).onFirst().performScrollTo().assertIsDisplayed()
        }
        resultado.produtos.forEachIndexed { i, p ->
            resultado.criterios.indices.forEach { j ->
                existeEm("normalizada_${p.id}", Formatadores.decimal4(resultado.topsis.matrizNormalizada[i][j]))
                existeEm("ponderada_${p.id}", Formatadores.decimal4(resultado.topsis.matrizPonderada[i][j]))
            }
        }
        resultado.criterios.indices.forEach { j ->
            existeEm("ideal_positivo", Formatadores.decimal4(resultado.topsis.idealPositivo[j]))
            existeEm("ideal_negativo", Formatadores.decimal4(resultado.topsis.idealNegativo[j]))
        }
    }

    @Test
    fun mostraDistanciasEProximidadePorProdutoRolandoATela() {
        mostrar()
        resultado.ranking.forEach { r ->
            val tag = "distancias_${r.produto.id}"
            rule.onNodeWithTag(tag).performScrollTo().assertIsDisplayed()
            existeEm(tag, r.produto.nome)
            existeEm(tag, "Distância ao ideal (d+): ${Formatadores.decimal4(r.distanciaIdeal)}")
            existeEm(tag, "Distância ao anti-ideal (d−): ${Formatadores.decimal4(r.distanciaAntiIdeal)}")
            existeEm(tag, "Proximidade: ${Formatadores.decimal4(r.coeficienteProximidade)}")
        }
    }

    @Test
    fun voltarChamaCallback() {
        mostrar()
        rule.onNodeWithContentDescription("Voltar").performClick()
        assertEquals(1, voltar)
    }
}
