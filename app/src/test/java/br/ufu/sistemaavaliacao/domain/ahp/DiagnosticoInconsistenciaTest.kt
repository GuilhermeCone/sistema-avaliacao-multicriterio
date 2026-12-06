package br.ufu.sistemaavaliacao.domain.ahp

import kotlin.math.abs
import kotlin.math.ln
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticoInconsistenciaTest {

    private fun matrizInconsistente(): List<List<Double>> {
        val n = 5
        val m = Array(n) { DoubleArray(n) { 1.0 } }
        fun set(i: Int, j: Int, v: Double) { m[i][j] = v; m[j][i] = 1.0 / v }
        set(0, 1, 9.0); set(1, 2, 9.0); set(0, 2, 1.0 / 9)
        set(0, 3, 5.0); set(0, 4, 3.0)
        set(1, 3, 1.0 / 5); set(1, 4, 7.0)
        set(2, 3, 3.0); set(2, 4, 1.0 / 3)
        set(3, 4, 5.0)
        return m.map { it.toList() }
    }

    @Test
    fun `igual importancia devolve o primeiro par`() {
        val m = List(4) { List(4) { 1.0 } }
        val w = List(4) { 0.25 }
        assertEquals(0 to 1, DiagnosticoInconsistencia.parMaisInconsistente(m, w))
    }

    @Test
    fun `matriz inconsistente devolve par de desvio maximo`() {
        val m = matrizInconsistente()
        val w = AhpEngine.calcular(m.map { it.toDoubleArray() }.toTypedArray()).pesos
        // cálculo independente do desvio máximo
        var melhor = Pair(0, 1)
        var melhorDesvio = -1.0
        for (i in 0 until 5) for (j in i + 1 until 5) {
            val d = abs(ln(m[i][j]) - ln(w[i] / w[j]))
            if (d > melhorDesvio + 1e-12) { melhorDesvio = d; melhor = i to j }
        }
        val par = DiagnosticoInconsistencia.parMaisInconsistente(m, w)!!
        assertTrue(par.first < par.second)
        assertEquals(melhor, par)
        assertTrue(melhorDesvio > 0.5)
    }

    @Test
    fun `n menor que 2 devolve null`() {
        assertNull(DiagnosticoInconsistencia.parMaisInconsistente(listOf(listOf(1.0)), listOf(1.0)))
    }
}
