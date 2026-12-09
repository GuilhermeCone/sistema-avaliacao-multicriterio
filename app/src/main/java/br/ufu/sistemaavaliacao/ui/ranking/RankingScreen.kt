package br.ufu.sistemaavaliacao.ui.ranking

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import br.ufu.sistemaavaliacao.domain.topsis.DecisionResult
import br.ufu.sistemaavaliacao.ui.componentes.BotaoPrincipal
import br.ufu.sistemaavaliacao.ui.componentes.Cabecalho
import br.ufu.sistemaavaliacao.ui.componentes.CartaoLilas
import br.ufu.sistemaavaliacao.ui.formatacao.Formatadores
import br.ufu.sistemaavaliacao.viewmodel.ResultadoDecisao

/** Ranking final: o vencedor em destaque e as demais opções em ordem decrescente. */
@Composable
fun RankingScreen(
    resultado: ResultadoDecisao,
    onDetalhes: () -> Unit,
    onNovaAvaliacao: () -> Unit,
    onVoltar: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Cabecalho(
            titulo = "Seu ranking",
            subtitulo = "Do mais ao menos indicado para você",
            onVoltar = onVoltar
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            resultado.ranking.firstOrNull()?.let {
                CartaoVencedor(it, consistente = resultado.ahp.consistente)
            }
            if (resultado.ranking.size > 1) {
                Text(
                    "Outras opções",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                resultado.ranking.drop(1).forEach { CartaoOpcao(it) }
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BotaoPrincipal(texto = "Ver detalhes da análise", onClick = onDetalhes)
            TextButton(onClick = onNovaAvaliacao) { Text("Nova avaliação") }
        }
    }
}

@Composable
private fun CartaoVencedor(vencedor: DecisionResult, consistente: Boolean) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth().testTag("melhor_opcao"),
        shape = MaterialTheme.shapes.extraLarge,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Outlined.EmojiEvents,
                    contentDescription = "Troféu",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp).testTag("trofeu")
                )
                Text(
                    "Melhor opção",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                if (consistente) {
                    Selo("Alta consistência", destaque = true)
                }
            }
            Text(
                vencedor.produto.nome,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "Mais próximo do ideal, distância ${Formatadores.indice(vencedor.distanciaIdeal)}",
                style = MaterialTheme.typography.bodyMedium
            )
            val numero = MaterialTheme.typography.headlineMedium.fontSize
            Text(
                buildAnnotatedString {
                    append("Índice de proximidade ")
                    withStyle(SpanStyle(fontSize = numero, fontWeight = FontWeight.Bold)) {
                        append(Formatadores.indice(vencedor.coeficienteProximidade))
                    }
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Selo(Formatadores.afinidade(vencedor.coeficienteProximidade), destaque = false)
        }
    }
}

@Composable
private fun Selo(texto: String, destaque: Boolean) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = if (destaque) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.secondaryContainer
    ) {
        Text(
            texto,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun CartaoOpcao(opcao: DecisionResult) {
    CartaoLilas(Modifier.fillMaxWidth().testTag("posicao_${opcao.posicao}")) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface) {
                Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                    Text(opcao.posicao.toString(), style = MaterialTheme.typography.titleSmall)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    opcao.produto.nome,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "Distância ideal ${Formatadores.indice(opcao.distanciaIdeal)}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    Formatadores.indice(opcao.coeficienteProximidade),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text("índice", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
