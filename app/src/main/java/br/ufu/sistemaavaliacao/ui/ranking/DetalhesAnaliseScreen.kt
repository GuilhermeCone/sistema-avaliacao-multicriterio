package br.ufu.sistemaavaliacao.ui.ranking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.ufu.sistemaavaliacao.ui.componentes.Cabecalho
import br.ufu.sistemaavaliacao.ui.componentes.CartaoLilas
import br.ufu.sistemaavaliacao.ui.componentes.LinhaTabela
import br.ufu.sistemaavaliacao.ui.componentes.Tabela
import br.ufu.sistemaavaliacao.ui.formatacao.Formatadores
import br.ufu.sistemaavaliacao.viewmodel.ResultadoDecisao

/** Passos intermediários do TOPSIS, apenas exibidos (nenhum cálculo na UI). */
@Composable
fun DetalhesAnaliseScreen(resultado: ResultadoDecisao, onVoltar: () -> Unit) {
    val topsis = resultado.topsis
    Column(modifier = Modifier.fillMaxSize()) {
        Cabecalho(titulo = "Detalhes da análise", subtitulo = "Passos do TOPSIS", onVoltar = onVoltar)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Titulo("Matriz normalizada")
            MatrizPorProduto(resultado, "normalizada", topsis.matrizNormalizada)
            Titulo("Matriz ponderada")
            MatrizPorProduto(resultado, "ponderada", topsis.matrizPonderada)
            Titulo("Soluções de referência")
            Tabela(
                tituloRotulo = "Solução",
                colunas = resultado.criterios.map { it.nome },
                linhas = listOf(
                    LinhaTabela(
                        "ideal_positivo",
                        "Solução ideal (A+)",
                        topsis.idealPositivo.map(Formatadores::decimal4)
                    ),
                    LinhaTabela(
                        "ideal_negativo",
                        "Anti-ideal (A−)",
                        topsis.idealNegativo.map(Formatadores::decimal4)
                    )
                )
            )
            Titulo("Distâncias e proximidade")
            resultado.ranking.forEach { r ->
                CartaoLilas(Modifier.fillMaxWidth().testTag("distancias_${r.produto.id}")) {
                    Text(
                        r.produto.nome,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text("Distância ao ideal (d+): ${Formatadores.decimal4(r.distanciaIdeal)}")
                    Text("Distância ao anti-ideal (d−): ${Formatadores.decimal4(r.distanciaAntiIdeal)}")
                    Text("Proximidade: ${Formatadores.decimal4(r.coeficienteProximidade)}")
                }
            }
        }
    }
}

@Composable
private fun Titulo(texto: String) {
    Text(
        texto,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary
    )
}

/** [matriz] segue a ordem de `resultado.produtos` (linhas) × `resultado.criterios` (colunas). */
@Composable
private fun MatrizPorProduto(resultado: ResultadoDecisao, prefixo: String, matriz: List<List<Double>>) {
    Tabela(
        tituloRotulo = "Produto",
        colunas = resultado.criterios.map { it.nome },
        linhas = resultado.produtos.mapIndexed { i, produto ->
            LinhaTabela("${prefixo}_${produto.id}", produto.nome, matriz[i].map(Formatadores::decimal4))
        }
    )
}
