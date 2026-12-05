package br.ufu.sistemaavaliacao.domain.topsis

import br.ufu.sistemaavaliacao.data.model.Produto

data class DecisionResult(
    val produto: Produto,
    val distanciaIdeal: Double,
    val distanciaAntiIdeal: Double,
    val coeficienteProximidade: Double,
    val posicao: Int
)

object RankingBuilder {

    /** Ordem decrescente de CCi (empate: ordem original); posicao começa em 1. */
    fun montar(produtos: List<Produto>, resultado: ResultadoTopsis): List<DecisionResult> {
        require(produtos.size == resultado.proximidade.size) {
            "Nº de produtos (${produtos.size}) difere do nº de resultados (${resultado.proximidade.size})."
        }
        return produtos.indices
            .sortedByDescending { resultado.proximidade[it] }
            .mapIndexed { posicao, i ->
                DecisionResult(
                    produto = produtos[i],
                    distanciaIdeal = resultado.distanciaPositiva[i],
                    distanciaAntiIdeal = resultado.distanciaNegativa[i],
                    coeficienteProximidade = resultado.proximidade[i],
                    posicao = posicao + 1
                )
            }
    }
}
