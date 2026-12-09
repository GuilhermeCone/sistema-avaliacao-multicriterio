package br.ufu.sistemaavaliacao.ui.resumo

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.ufu.sistemaavaliacao.ui.componentes.BotaoPrincipal
import br.ufu.sistemaavaliacao.ui.componentes.Cabecalho
import br.ufu.sistemaavaliacao.ui.componentes.CartaoLilas
import br.ufu.sistemaavaliacao.ui.componentes.LinhaTabela
import br.ufu.sistemaavaliacao.ui.componentes.Tabela
import br.ufu.sistemaavaliacao.ui.formatacao.Formatadores
import br.ufu.sistemaavaliacao.viewmodel.ResultadoDecisao
import br.ufu.sistemaavaliacao.viewmodel.SessaoDecisao
import br.ufu.sistemaavaliacao.viewmodel.UiState

/** Conferência de pesos e matriz de decisão antes de calcular o ranking. */
@Composable
fun ResumoScreen(
    sessao: SessaoDecisao,
    resultado: UiState<ResultadoDecisao>,
    aguardando: Boolean,
    onCalcular: () -> Unit,
    onVoltar: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Cabecalho(
            titulo = "Resumo da avaliação",
            subtitulo = "Confira antes de calcular o ranking",
            onVoltar = onVoltar
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CartaoPesos(sessao)
            CartaoMatriz(sessao)
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (resultado is UiState.Error) {
                Text(
                    text = resultado.mensagem,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            BotaoPrincipal(
                texto = "Calcular ranking",
                onClick = onCalcular,
                carregando = resultado is UiState.Loading || (aguardando && resultado !is UiState.Error),
                modifier = Modifier.testTag("calcular")
            )
        }
    }
}

@Composable
private fun CartaoPesos(sessao: SessaoDecisao) {
    CartaoLilas(Modifier.fillMaxWidth()) {
        Text(
            "Peso dos critérios",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        sessao.criterios.forEachIndexed { k, criterio ->
            val peso = sessao.ahp.pesos.getOrElse(k) { 0.0 }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag("peso_${criterio.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = criterio.nome,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                LinearProgressIndicator(
                    progress = { peso.toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier.weight(1f),
                    trackColor = MaterialTheme.colorScheme.surface
                )
                Text(
                    text = Formatadores.percentual(peso),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(48.dp)
                )
            }
        }
    }
}

@Composable
private fun CartaoMatriz(sessao: SessaoDecisao) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Matriz de decisão",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        "RC ${Formatadores.razaoConsistencia(sessao.ahp.rc)}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
            Tabela(
                tituloRotulo = "Produto",
                colunas = sessao.criterios.map { it.nome },
                linhas = sessao.produtosSelecionados.map { produto ->
                    LinhaTabela(
                        tag = "linha_${produto.id}",
                        rotulo = produto.nome,
                        celulas = sessao.criterios.map { criterio ->
                            Formatadores.valorComUnidade(
                                sessao.valores[produto.id]?.get(criterio.id) ?: Double.NaN,
                                criterio.unidade
                            )
                        }
                    )
                }
            )
        }
    }
}
