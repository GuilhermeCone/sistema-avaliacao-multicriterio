package br.ufu.sistemaavaliacao.ui.formatacao

import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToLong

/**
 * Passo dos botões +/− de um critério: 0,5 para notas; senão 5% do maior valor inicial
 * arredondado a 1 algarismo significativo (mínimo 0,1); 1,0 se não houver valores.
 */
fun passoDoCriterio(unidade: String, valoresIniciais: List<Double>): Double {
    if (unidade.startsWith("nota")) return 0.5
    val maior = valoresIniciais.filter { it.isFinite() }.maxOrNull() ?: return 1.0
    val bruto = maior * 0.05
    if (bruto <= 0.0) return 0.1
    val escala = 10.0.pow(floor(log10(bruto)))
    val arredondado = (bruto / escala).roundToLong() * escala
    return max(0.1, arredondado)
}
