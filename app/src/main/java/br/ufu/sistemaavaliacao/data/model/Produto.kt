package br.ufu.sistemaavaliacao.data.model

data class Produto(
    val id: String = "",
    val nome: String = "",
    val modelo: String = "",
    val fabricante: String = "",
    val resumoSpecs: String = "",
    val imagemUrl: String = "",
    val categoriaId: String = "",
    val valores: Map<String, Double> = emptyMap()
)