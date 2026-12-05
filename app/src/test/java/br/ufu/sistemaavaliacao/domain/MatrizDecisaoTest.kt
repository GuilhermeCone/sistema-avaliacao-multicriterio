package br.ufu.sistemaavaliacao.domain

import br.ufu.sistemaavaliacao.TestData
import br.ufu.sistemaavaliacao.data.model.Criterio
import br.ufu.sistemaavaliacao.data.model.chaveValor
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class MatrizDecisaoTest {

    private val criterios = TestData.notebooks.criterios
    private val produtos = TestData.notebooks.produtos

    @Test
    fun `valoresIniciais mapeia C-ordem para o id do criterio`() {
        val v = MatrizDecisao.valoresIniciais(criterios, produtos)
        assertEquals(4575.0, v.getValue("nb_ideapad_1").getValue("nb_c1"), 0.0)
        assertEquals(2692.80, v.getValue("nb_ideapad_1").getValue("nb_c2"), 0.0)
    }

    @Test
    fun `montar segue ordem de produtos x criterios`() {
        val v = MatrizDecisao.valoresIniciais(criterios, produtos)
        val m = MatrizDecisao.montar(criterios, produtos, v)
        assertEquals(produtos.size, m.size)
        val i = produtos.indexOfFirst { it.id == "nb_zenbook_s14" }
        assertArrayEquals(doubleArrayOf(9247.0, 12149.19, 72.0, 1.20, 9.5), m[i], 1e-9)
    }

    @Test
    fun `montar usa valores editados`() {
        val v = MatrizDecisao.valoresIniciais(criterios, produtos).toMutableMap()
        v["nb_aspire_5"] = v.getValue("nb_aspire_5") + ("nb_c1" to 1.0)
        val m = MatrizDecisao.montar(criterios, produtos, v)
        val i = produtos.indexOfFirst { it.id == "nb_aspire_5" }
        assertEquals(1.0, m[i][0], 0.0)
    }

    @Test
    fun `valoresIniciais rejeita produto sem a chave C3`() {
        val p = produtos[0].copy(valores = produtos[0].valores - "C3")
        assertThrows(IllegalArgumentException::class.java) {
            MatrizDecisao.valoresIniciais(criterios, listOf(p))
        }
    }

    @Test
    fun `valoresIniciais rejeita NaN`() {
        val p = produtos[0].copy(valores = produtos[0].valores + ("C1" to Double.NaN))
        assertThrows(IllegalArgumentException::class.java) {
            MatrizDecisao.valoresIniciais(criterios, listOf(p))
        }
    }

    @Test
    fun `valoresIniciais rejeita negativo`() {
        val p = produtos[0].copy(valores = produtos[0].valores + ("C2" to -1.0))
        assertThrows(IllegalArgumentException::class.java) {
            MatrizDecisao.valoresIniciais(criterios, listOf(p))
        }
    }

    @Test
    fun `valoresIniciais rejeita criterios vazios`() {
        assertThrows(IllegalArgumentException::class.java) {
            MatrizDecisao.valoresIniciais(emptyList(), produtos)
        }
    }

    @Test
    fun `chaveValor de criterio com ordem 3 e C3`() {
        assertEquals("C3", Criterio(id = "x", ordem = 3).chaveValor())
    }
}
