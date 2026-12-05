package br.ufu.sistemaavaliacao.domain

import br.ufu.sistemaavaliacao.data.model.Criterio
import br.ufu.sistemaavaliacao.data.model.Produto
import br.ufu.sistemaavaliacao.data.model.chaveValor

object MatrizDecisao {

    /**
     * produtoId -> criterioId -> valor, lendo `produto.valores["C$ordem"]`.
     * @throws IllegalArgumentException se faltar valor, houver NaN/negativo ou [criterios] for vazio.
     */
    fun valoresIniciais(
        criterios: List<Criterio>,
        produtos: List<Produto>
    ): Map<String, Map<String, Double>> {
        require(criterios.isNotEmpty()) { "É preciso ao menos um critério." }
        return produtos.associate { produto ->
            produto.id to criterios.associate { criterio ->
                val chave = criterio.chaveValor()
                val valor = produto.valores[chave]
                    ?: throw IllegalArgumentException(
                        "Produto '${produto.id}' sem valor para '$chave'."
                    )
                require(!valor.isNaN() && !valor.isInfinite() && valor >= 0.0) {
                    "Valor inválido ($valor) para '$chave' no produto '${produto.id}'."
                }
                criterio.id to valor
            }
        }
    }

    /** Matriz m×n na ordem de [produtos] × [criterios]. */
    fun montar(
        criterios: List<Criterio>,
        produtos: List<Produto>,
        valores: Map<String, Map<String, Double>>
    ): Array<DoubleArray> = Array(produtos.size) { i ->
        val linha = valores[produtos[i].id]
            ?: throw IllegalArgumentException("Sem valores para o produto '${produtos[i].id}'.")
        DoubleArray(criterios.size) { j ->
            linha[criterios[j].id]
                ?: throw IllegalArgumentException(
                    "Sem valor do critério '${criterios[j].id}' para '${produtos[i].id}'."
                )
        }
    }
}
