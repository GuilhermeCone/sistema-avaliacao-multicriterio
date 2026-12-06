package br.ufu.sistemaavaliacao.domain.ahp

import kotlin.math.abs
import kotlin.math.ln

/** Diagnóstico de inconsistência: aponta qual julgamento mais destoa dos pesos derivados. */
object DiagnosticoInconsistencia {

    /**
     * Par (i<j) cujo julgamento mais destoa de w_i/w_j, isto é, o de maior
     * |ln(a_ij) − ln(w_i/w_j)|. Em empate vence o primeiro par; null se n < 2.
     */
    fun parMaisInconsistente(julgamentos: List<List<Double>>, pesos: List<Double>): Pair<Int, Int>? {
        val n = julgamentos.size
        if (n < 2) return null
        var melhor = 0 to 1
        var maiorDesvio = -1.0
        for (i in 0 until n) {
            for (j in i + 1 until n) {
                val desvio = abs(ln(julgamentos[i][j]) - ln(pesos[i] / pesos[j]))
                if (desvio > maiorDesvio + 1e-12) {
                    maiorDesvio = desvio
                    melhor = i to j
                }
            }
        }
        return melhor
    }
}
