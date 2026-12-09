package br.ufu.sistemaavaliacao.ui.formatacao

import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Formatação de números para a UI: pt-BR fixo e sem espaços não separáveis. */
object Formatadores {
    private val simbolos = DecimalFormatSymbols(Locale.forLanguageTag("pt-BR"))
    private const val TRACO = "—"

    private fun formato(padrao: String) = DecimalFormat(padrao, simbolos).apply {
        roundingMode = RoundingMode.HALF_UP
    }

    private fun limpar(texto: String) = texto.replace('\u00A0', ' ').replace('\u202F', ' ')

    fun valorComUnidade(valor: Double, unidade: String): String {
        if (!valor.isFinite()) return TRACO
        val numero = limpar(formato("#,##0.##").format(valor))
        return when {
            // Dinheiro: sem casas quando inteiro, sempre duas quando há centavos.
            unidade == "R$" -> "R$ " + limpar(formato("#,##0.00").format(valor)).removeSuffix(",00")
            unidade.startsWith("nota") -> "$numero/10"
            unidade.isBlank() -> numero
            else -> "$numero $unidade"
        }
    }

    fun percentual(fracao: Double): String =
        if (fracao.isFinite()) limpar(formato("0").format(fracao * 100)) + "%" else TRACO

    fun afinidade(cci: Double): String =
        if (cci.isFinite()) "${percentual(cci)} de afinidade" else TRACO

    fun indice(valor: Double): String =
        if (valor.isFinite()) limpar(formato("0.00").format(valor)) else TRACO

    /** Quatro casas, para os valores pequenos das matrizes do TOPSIS. */
    fun decimal4(valor: Double): String =
        if (valor.isFinite()) limpar(formato("0.0000").format(valor)) else TRACO

    fun razaoConsistencia(rc: Double): String = indice(rc)
}
