package br.ufu.sistemaavaliacao.data.model

/** Chave de [Produto.valores] para este critério: "C" + ordem (ex.: "C3"). */
fun Criterio.chaveValor(): String = "C$ordem"
