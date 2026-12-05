package br.ufu.sistemaavaliacao.domain.ahp

import kotlin.math.abs

/** Construção de matrizes de comparação pareada com a escala de Saaty (1/9..1..9). */
object MatrizComparacao {
    private const val TOLERANCIA = 1e-9

    /** Valores válidos da escala de Saaty: 1/9..1/2, 1, 2..9. */
    val VALORES_SAATY: List<Double> =
        (9 downTo 2).map { 1.0 / it } + 1.0 + (2..9).map { it.toDouble() }

    /** Matriz n×n com todos os julgamentos iguais a 1.0 (mesma importância). */
    fun igualImportancia(n: Int): Array<DoubleArray> {
        require(n > 0) { "n deve ser positivo: $n" }
        return Array(n) { DoubleArray(n) { 1.0 } }
    }

    /**
     * Retorna uma cópia com a_ij = valor e a_ji = 1/valor.
     * @throws IllegalArgumentException i == j, índice fora do intervalo ou valor fora da escala de Saaty.
     */
    fun comJulgamento(
        matriz: Array<DoubleArray>,
        i: Int,
        j: Int,
        valor: Double
    ): Array<DoubleArray> {
        val n = matriz.size
        require(i in 0 until n && j in 0 until n) { "Índice fora do intervalo 0..${n - 1}: ($i, $j)" }
        require(i != j) { "A diagonal é sempre 1 e não pode ser alterada: ($i, $j)" }
        val saaty = VALORES_SAATY.firstOrNull { abs(it - valor) < TOLERANCIA }
            ?: throw IllegalArgumentException("Valor fora da escala de Saaty: $valor")
        val copia = Array(n) { matriz[it].copyOf() }
        copia[i][j] = saaty
        copia[j][i] = 1.0 / saaty
        return copia
    }
}
