package br.ufu.sistemaavaliacao.data.model

data class CategoryData(
    val categoria: Categoria,
    val criterios: List<Criterio>,
    val produtos: List<Produto>
)