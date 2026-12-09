package br.ufu.sistemaavaliacao

import br.ufu.sistemaavaliacao.domain.MatrizDecisao
import br.ufu.sistemaavaliacao.domain.TipoCriterio
import br.ufu.sistemaavaliacao.domain.ahp.AhpEngine
import br.ufu.sistemaavaliacao.domain.ahp.MatrizComparacao
import br.ufu.sistemaavaliacao.domain.topsis.RankingBuilder
import br.ufu.sistemaavaliacao.domain.topsis.TopsisEngine
import br.ufu.sistemaavaliacao.viewmodel.ResultadoDecisao

/** Resultado dos notebooks do [TestData] com todos os critérios de igual importância. */
object ResultadoDeTeste {
    val notebooks: ResultadoDecisao by lazy {
        val dados = TestData.notebooks
        val ahp = AhpEngine.calcular(MatrizComparacao.igualImportancia(dados.criterios.size))
        val valores = MatrizDecisao.valoresIniciais(dados.criterios, dados.produtos)
        val topsis = TopsisEngine.calcular(
            MatrizDecisao.montar(dados.criterios, dados.produtos, valores),
            ahp.pesos,
            dados.criterios.map { TipoCriterio.de(it.tipo) }
        )
        ResultadoDecisao(
            ranking = RankingBuilder.montar(dados.produtos, topsis),
            ahp = ahp,
            topsis = topsis,
            criterios = dados.criterios,
            produtos = dados.produtos
        )
    }
}
