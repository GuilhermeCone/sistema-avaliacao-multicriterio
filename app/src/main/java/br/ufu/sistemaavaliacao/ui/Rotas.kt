package br.ufu.sistemaavaliacao.ui

object Rotas {
    const val SPLASH = "splash"
    const val CATEGORIAS = "categorias"
    const val GRAFO_DECISAO = "decisao/{categoriaId}"
    const val SELECAO = "selecao"
    const val MATRIZ = "matriz"
    const val AVALIACAO = "avaliacao"
    const val RESUMO = "resumo"
    const val RANKING = "ranking"
    const val DETALHES = "detalhes"

    fun grafoDecisao(categoriaId: String): String = "decisao/$categoriaId"
}
