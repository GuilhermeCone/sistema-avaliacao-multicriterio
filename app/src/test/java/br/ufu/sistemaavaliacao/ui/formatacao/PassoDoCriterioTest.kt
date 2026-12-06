package br.ufu.sistemaavaliacao.ui.formatacao

import org.junit.Assert.assertEquals
import org.junit.Test

class PassoDoCriterioTest {

    @Test
    fun `nota usa 0,5`() {
        assertEquals(0.5, passoDoCriterio("nota (1-10)", listOf(7.0, 9.0)), 0.0)
    }

    @Test
    fun `cinco por cento do maior com 1 algarismo significativo`() {
        assertEquals(500.0, passoDoCriterio("R$", listOf(4575.0, 9247.0, 3000.0)), 1e-9)
    }

    @Test
    fun `minimo 0,1`() {
        assertEquals(0.1, passoDoCriterio("kg", listOf(1.2, 1.7)), 1e-12)
    }

    @Test
    fun `lista vazia devolve 1`() {
        assertEquals(1.0, passoDoCriterio("R$", emptyList()), 0.0)
    }

    @Test
    fun `maximo zero ou negativo devolve o minimo 0,1`() {
        assertEquals(0.1, passoDoCriterio("kg", listOf(0.0)), 1e-12)
        assertEquals(0.1, passoDoCriterio("kg", listOf(-5.0, -2.0)), 1e-12)
    }

    @Test
    fun `NaN e ignorado`() {
        assertEquals(500.0, passoDoCriterio("R$", listOf(Double.NaN, 9247.0)), 1e-9)
        assertEquals(1.0, passoDoCriterio("R$", listOf(Double.NaN)), 0.0)
    }
}
