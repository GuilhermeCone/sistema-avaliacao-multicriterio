package br.ufu.sistemaavaliacao.ui.matriz

import kotlin.math.abs
import kotlin.math.roundToInt

/** Posição discreta do slider (0..16, centro 8 = igual importância) ↔ valor da escala de Saaty. */
object EscalaSaaty {
    const val POSICOES = 17
    const val CENTRO = 8

    /** 0→9, …, 7→2, 8→1, 9→1/2, …, 16→1/9. */
    fun valorDePosicao(posicao: Int): Double {
        require(posicao in 0 until POSICOES) { "Posição fora de 0..16: $posicao" }
        return when {
            posicao < CENTRO -> (CENTRO + 1 - posicao).toDouble()
            posicao == CENTRO -> 1.0
            else -> 1.0 / (posicao - CENTRO + 1)
        }
    }

    fun posicaoDeValor(valor: Double): Int {
        require(valor.isFinite() && valor > 0.0) { "Valor inválido: $valor" }
        for (p in 0 until POSICOES) {
            if (abs(valorDePosicao(p) - valor) <= 1e-9) return p
        }
        throw IllegalArgumentException("Valor fora da escala de Saaty: $valor")
    }

    fun rotulo(valor: Double): String {
        val k = (if (valor < 1.0) 1.0 / valor else valor).roundToInt()
        return when (k) {
            1 -> "Igual"
            3 -> "3 (pouco melhor)"
            5 -> "5 (melhor)"
            7 -> "7 (muito melhor)"
            9 -> "9 (extremamente melhor)"
            else -> "$k (intermediário)"
        }
    }
}
