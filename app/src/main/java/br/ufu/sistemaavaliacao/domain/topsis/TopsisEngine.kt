package br.ufu.sistemaavaliacao.domain.topsis

import br.ufu.sistemaavaliacao.domain.TipoCriterio
import kotlin.math.sqrt

data class ResultadoTopsis(
    val matrizNormalizada: List<List<Double>>,
    val matrizPonderada: List<List<Double>>,
    val idealPositivo: List<Double>,
    val idealNegativo: List<Double>,
    val distanciaPositiva: List<Double>,
    val distanciaNegativa: List<Double>,
    val proximidade: List<Double>
)

object TopsisEngine {

    /** matriz m×n; pesos.size == tipos.size == n; IllegalArgumentException se vazia ou tamanhos incompatíveis. */
    fun calcular(matriz: Array<DoubleArray>, pesos: List<Double>, tipos: List<TipoCriterio>): ResultadoTopsis {
        require(matriz.isNotEmpty()) { "A matriz de decisão está vazia." }
        val m = matriz.size
        val n = matriz[0].size
        require(n > 0) { "A matriz de decisão não tem critérios." }
        require(matriz.all { it.size == n }) { "Todas as linhas devem ter o mesmo tamanho." }
        require(pesos.size == n) { "Nº de pesos deve ser igual ao nº de critérios." }
        require(tipos.size == n) { "Nº de tipos deve ser igual ao nº de critérios." }

        val normas = List(n) { j -> sqrt((0 until m).sumOf { i -> matriz[i][j] * matriz[i][j] }) }
        val normalizada = List(m) { i ->
            List(n) { j -> if (normas[j] == 0.0) 0.0 else matriz[i][j] / normas[j] }
        }
        val ponderada = List(m) { i -> List(n) { j -> normalizada[i][j] * pesos[j] } }

        val idealPositivo = List(n) { j ->
            val coluna = ponderada.map { it[j] }
            if (tipos[j] == TipoCriterio.BENEFICIO) coluna.max() else coluna.min()
        }
        val idealNegativo = List(n) { j ->
            val coluna = ponderada.map { it[j] }
            if (tipos[j] == TipoCriterio.BENEFICIO) coluna.min() else coluna.max()
        }

        val dPositiva = List(m) { i -> distancia(ponderada[i], idealPositivo) }
        val dNegativa = List(m) { i -> distancia(ponderada[i], idealNegativo) }
        val proximidade = List(m) { i ->
            val soma = dPositiva[i] + dNegativa[i]
            if (soma == 0.0) 0.0 else dNegativa[i] / soma
        }
        return ResultadoTopsis(normalizada, ponderada, idealPositivo, idealNegativo, dPositiva, dNegativa, proximidade)
    }

    private fun distancia(a: List<Double>, b: List<Double>): Double =
        sqrt(a.indices.sumOf { (a[it] - b[it]) * (a[it] - b[it]) })
}
