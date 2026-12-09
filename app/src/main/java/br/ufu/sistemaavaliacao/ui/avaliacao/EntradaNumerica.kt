package br.ufu.sistemaavaliacao.ui.avaliacao

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.max
import kotlin.math.round

private val FORMATO_VALIDO = Regex("""\d+[.]?\d*|[.]\d+""")
private val SIMBOLOS = DecimalFormatSymbols(Locale.forLanguageTag("pt-BR"))

/**
 * Interpreta o texto digitado: só dígitos com um separador decimal (vírgula ou ponto).
 * Devolve null para vazio, letras, sinal, NaN/Infinity, notação científica ou número infinito.
 */
fun interpretarValor(texto: String): Double? {
    val limpo = texto.trim().replace(',', '.')
    if (!FORMATO_VALIDO.matches(limpo)) return null
    return limpo.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
}

/** Texto do campo para um valor: vírgula decimal, sem separador de milhar. */
fun textoDeEdicao(valor: Double): String =
    DecimalFormat("0.##########", SIMBOLOS).format(valor)

private fun arredondar(valor: Double): Double = round(valor * 1e9) / 1e9

fun incrementar(valor: Double, passo: Double): Double = arredondar(valor + passo)

/** Subtrai o passo sem nunca ficar abaixo de zero. */
fun decrementar(valor: Double, passo: Double): Double = max(0.0, arredondar(valor - passo))
