package br.ufu.sistemaavaliacao.domain.ahp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class AhpEngineTest {

    private val tol = 1e-4

    // Ordem: Preço, Desempenho, RAM, Armazenamento, Bateria, Tela, Peso, Suporte
    private val matriz8 = arrayOf(
        doubleArrayOf(1.0, 1.0 / 3, 1.0 / 2, 1.0, 2.0, 2.0, 3.0, 4.0),
        doubleArrayOf(3.0, 1.0, 2.0, 3.0, 4.0, 3.0, 5.0, 5.0),
        doubleArrayOf(2.0, 1.0 / 2, 1.0, 2.0, 3.0, 2.0, 4.0, 4.0),
        doubleArrayOf(1.0, 1.0 / 3, 1.0 / 2, 1.0, 2.0, 1.0, 3.0, 3.0),
        doubleArrayOf(1.0 / 2, 1.0 / 4, 1.0 / 3, 1.0 / 2, 1.0, 1.0 / 2, 2.0, 2.0),
        doubleArrayOf(1.0 / 2, 1.0 / 3, 1.0 / 2, 1.0, 2.0, 1.0, 3.0, 3.0),
        doubleArrayOf(1.0 / 3, 1.0 / 5, 1.0 / 4, 1.0 / 3, 1.0 / 2, 1.0 / 3, 1.0, 1.0),
        doubleArrayOf(1.0 / 4, 1.0 / 5, 1.0 / 4, 1.0 / 3, 1.0 / 2, 1.0 / 3, 1.0, 1.0)
    )

    private fun identidade(n: Int) = Array(n) { DoubleArray(n) { 1.0 } }

    private fun assertRejeita(matriz: Array<DoubleArray>) {
        try {
            AhpEngine.calcular(matriz)
            fail("Esperava IllegalArgumentException")
        } catch (_: IllegalArgumentException) {
        }
    }

    @Test
    fun `simulacao 8x8 pesos`() {
        val esperado = listOf(0.1317, 0.2974, 0.1960, 0.1165, 0.0683, 0.1068, 0.0424, 0.0409)
        val r = AhpEngine.calcular(matriz8)
        esperado.forEachIndexed { i, e -> assertEquals(e, r.pesos[i], tol) }
        assertEquals(1.0, r.pesos.sum(), 1e-9)
    }

    @Test
    fun `simulacao 8x8 consistencia`() {
        val r = AhpEngine.calcular(matriz8)
        assertEquals(8.1467, r.lambdaMax, tol)
        assertEquals(0.0210, r.ci, tol)
        assertEquals(1.41, r.ri, tol)
        assertEquals(0.0149, r.rc, tol)
        assertTrue(r.consistente)
    }

    @Test
    fun `igual importancia 5x5`() {
        val r = AhpEngine.calcular(identidade(5))
        r.pesos.forEach { assertEquals(0.2, it, tol) }
        assertEquals(5.0, r.lambdaMax, tol)
        assertEquals(0.0, r.rc, tol)
    }

    @Test
    fun `3x3 perfeitamente consistente`() {
        val m = arrayOf(
            doubleArrayOf(1.0, 2.0, 4.0),
            doubleArrayOf(1.0 / 2, 1.0, 2.0),
            doubleArrayOf(1.0 / 4, 1.0 / 2, 1.0)
        )
        assertEquals(0.0, AhpEngine.calcular(m).rc, 1e-9)
    }

    @Test
    fun `5x5 inconsistente`() {
        val m = identidade(5)
        fun set(i: Int, j: Int, v: Double) {
            m[i][j] = v
            m[j][i] = 1.0 / v
        }
        set(0, 1, 9.0); set(1, 2, 9.0); set(0, 2, 1.0 / 9)
        set(0, 3, 5.0); set(0, 4, 3.0)
        set(1, 3, 1.0 / 5); set(1, 4, 7.0)
        set(2, 3, 3.0); set(2, 4, 1.0 / 3)
        set(3, 4, 5.0)
        val r = AhpEngine.calcular(m)
        assertEquals(1.63, r.rc, 0.01)
        assertFalse(r.consistente)
    }

    @Test
    fun `limite do RC`() {
        assertTrue(AhpEngine.ehConsistente(0.10))
        assertFalse(AhpEngine.ehConsistente(0.1000001))
    }

    @Test
    fun `n=1 e n=2 retornam rc 0`() {
        val r1 = AhpEngine.calcular(identidade(1))
        assertEquals(0.0, r1.rc, 0.0)
        assertEquals(1.0, r1.pesos[0], tol)
        val r2 = AhpEngine.calcular(arrayOf(doubleArrayOf(1.0, 3.0), doubleArrayOf(1.0 / 3, 1.0)))
        assertEquals(0.0, r2.rc, 1e-9)
        assertEquals(0.75, r2.pesos[0], tol)
    }

    @Test
    fun `rejeita nao quadrada`() {
        assertRejeita(arrayOf(doubleArrayOf(1.0, 2.0), doubleArrayOf(0.5)))
    }

    @Test
    fun `rejeita nao reciproca`() {
        assertRejeita(arrayOf(doubleArrayOf(1.0, 2.0), doubleArrayOf(0.4, 1.0)))
    }

    @Test
    fun `rejeita diagonal diferente de 1`() {
        assertRejeita(arrayOf(doubleArrayOf(2.0, 1.0), doubleArrayOf(1.0, 1.0)))
    }

    @Test
    fun `rejeita entrada negativa`() {
        assertRejeita(arrayOf(doubleArrayOf(1.0, -2.0), doubleArrayOf(-0.5, 1.0)))
    }

    @Test
    fun `rejeita n = 11`() {
        assertRejeita(identidade(11))
    }
}
