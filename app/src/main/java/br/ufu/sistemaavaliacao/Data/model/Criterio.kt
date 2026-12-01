package br.ufu.sistemaavaliacao.data.model

data class Criterio(
    val id: String = "",
    val nome: String = "",
    val descricao: String = "",
    val tipo: String = "",       // "BENEFICIO" ou "CUSTO"
    val unidade: String = "",    // Ex.: "pontos", "R$", "horas", "kg", "mAh", "GB", "nota_1_10"
    val ordem: Int = 0,          // 1 a 5 para ordenar C1..C5 na interface
    val categoriaId: String = ""
) {
    val isBeneficio: Boolean
        get() = tipo.equals("BENEFICIO", ignoreCase = true)
}