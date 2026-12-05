package br.ufu.sistemaavaliacao.domain

enum class TipoCriterio {
    BENEFICIO, CUSTO;

    companion object {
        /** Converte o texto do Firestore (sem distinguir maiúsculas); lança se desconhecido. */
        fun de(texto: String): TipoCriterio =
            entries.firstOrNull { it.name.equals(texto.trim(), ignoreCase = true) }
                ?: throw IllegalArgumentException("Tipo de critério desconhecido: $texto")
    }
}
