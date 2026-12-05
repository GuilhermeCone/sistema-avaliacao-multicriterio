package br.ufu.sistemaavaliacao.domain.ahp

import kotlin.math.abs
import kotlin.math.pow

data class ResultadoAhp(
    val pesos: List<Double>,
    val lambdaMax: Double,
    val ci: Double,
    val ri: Double,
    val rc: Double,
    val consistente: Boolean
)

/** Motor AHP: pesos por média geométrica das linhas e razão de consistência de Saaty. */
object AhpEngine {
    const val LIMITE_RC = 0.10
    private const val TOLERANCIA = 1e-6

    /** Índice Aleatório (RI) de Saaty, indexado por n. */
    val TABELA_RI: Map<Int, Double> = mapOf(
        1 to 0.0, 2 to 0.0, 3 to 0.58, 4 to 0.90, 5 to 1.12,
        6 to 1.24, 7 to 1.32, 8 to 1.41, 9 to 1.45, 10 to 1.49
    )

    fun ehConsistente(rc: Double): Boolean = rc <= LIMITE_RC

    /**
     * @throws IllegalArgumentException matriz não quadrada, diagonal diferente de 1,
     * entrada <= 0, não recíproca (tolerância 1e-6) ou n fora de 1..10.
     */
    fun calcular(matriz: Array<DoubleArray>): ResultadoAhp {
        val n = matriz.size
        require(matriz.all { it.size == n }) { "A matriz de comparação deve ser quadrada." }
        val ri = TABELA_RI[n]
            ?: throw IllegalArgumentException("Não há RI tabelado para n=$n (suportado: 1..10).")
        validar(matriz)

        val medias = DoubleArray(n) { i ->
            var produto = 1.0
            for (j in 0 until n) produto *= matriz[i][j]
            produto.pow(1.0 / n)
        }
        val soma = medias.sum()
        val pesos = DoubleArray(n) { medias[it] / soma }

        var lambdaMax = 0.0
        for (i in 0 until n) {
            var aw = 0.0
            for (j in 0 until n) aw += matriz[i][j] * pesos[j]
            lambdaMax += aw / pesos[i]
        }
        lambdaMax /= n

        val ci = if (n > 1) (lambdaMax - n) / (n - 1) else 0.0
        val rc = if (ri == 0.0) 0.0 else ci / ri
        return ResultadoAhp(pesos.toList(), lambdaMax, ci, ri, rc, ehConsistente(rc))
    }

    private fun validar(m: Array<DoubleArray>) {
        val n = m.size
        for (i in 0 until n) for (j in 0 until n) {
            require(m[i][j] > 0.0) { "Entrada não positiva em [$i][$j]: ${m[i][j]}" }
        }
        for (i in 0 until n) {
            require(abs(m[i][i] - 1.0) < TOLERANCIA) { "Diagonal deve ser 1 em [$i][$i]: ${m[i][i]}" }
            for (j in 0 until n) {
                require(abs(m[i][j] - 1.0 / m[j][i]) < TOLERANCIA) {
                    "Matriz não recíproca em [$i][$j]: esperado ${1.0 / m[j][i]}, encontrado ${m[i][j]}"
                }
            }
        }
    }
}
