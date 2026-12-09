package br.ufu.sistemaavaliacao.ui.matriz

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.ufu.sistemaavaliacao.ui.componentes.BotaoPrincipal
import br.ufu.sistemaavaliacao.ui.componentes.Cabecalho
import br.ufu.sistemaavaliacao.ui.componentes.CartaoLilas
import br.ufu.sistemaavaliacao.ui.formatacao.Formatadores
import br.ufu.sistemaavaliacao.viewmodel.SessaoDecisao
import kotlin.math.roundToInt

private const val TEXTO_ALERTA = "Julgamentos inconsistentes (RC > 0,10). Revise a comparação."

/**
 * Comparação de um par de critérios: slider de 17 posições (0 = A extremamente mais importante,
 * 8 = igual, 16 = B extremamente mais importante). O texto central mostra o rótulo da escala.
 */
@Composable
fun ComparacaoCard(
    nomeA: String,
    nomeB: String,
    posicao: Int,
    destacado: Boolean,
    onPosicao: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tagSlider: String = "par"
) {
    val cores = if (destacado) {
        CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        )
    } else {
        CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .semantics { if (destacado) stateDescription = "Revisar este par" },
        shape = MaterialTheme.shapes.extraLarge,
        colors = cores,
        border = if (destacado) BorderStroke(2.dp, MaterialTheme.colorScheme.error) else null
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = nomeA,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = " × ",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = nomeB,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }
            Slider(
                value = posicao.toFloat(),
                onValueChange = { onPosicao(it.roundToInt().coerceIn(0, EscalaSaaty.POSICOES - 1)) },
                valueRange = 0f..(EscalaSaaty.POSICOES - 1).toFloat(),
                steps = EscalaSaaty.POSICOES - 2,
                modifier = Modifier.fillMaxWidth().testTag(tagSlider)
            )
            Text(
                text = EscalaSaaty.rotulo(EscalaSaaty.valorDePosicao(posicao)),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun MatrizAhpScreen(
    sessao: SessaoDecisao,
    onJulgamento: (i: Int, j: Int, valor: Double) -> Unit,
    onRedefinir: () -> Unit,
    onAvaliar: () -> Unit,
    onVoltar: () -> Unit
) {
    val criterios = sessao.criterios
    val destaque = sessao.parMaisInconsistente
    Column(modifier = Modifier.fillMaxSize()) {
        Cabecalho(
            titulo = "Comparação de critérios",
            subtitulo = "Compare dois a dois, em escala de 1 a 9",
            onVoltar = onVoltar
        )
        // Lista curta e fixa (no máximo 10 pares): Column rolável mantém todos os cartões compostos.
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                TextButton(onClick = onRedefinir) { Text("Redefinir") }
            }
            for (i in criterios.indices) {
                for (j in i + 1 until criterios.size) {
                    val posicao = EscalaSaaty.posicaoDeValor(sessao.julgamentos[i][j])
                    val ehDestaque = destaque == (i to j)
                    ComparacaoCard(
                        nomeA = criterios[i].nome,
                        nomeB = criterios[j].nome,
                        posicao = posicao,
                        destacado = ehDestaque,
                        onPosicao = { onJulgamento(i, j, EscalaSaaty.valorDePosicao(it)) },
                        modifier = Modifier.testTag("cartao_${i}_$j"),
                        tagSlider = "par_${i}_$j"
                    )
                }
            }
            CartaoConsistencia(sessao)
            CartaoPesos(sessao)
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!sessao.podeAvancarDaMatriz) {
                Text(
                    text = TEXTO_ALERTA,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
            BotaoPrincipal(
                texto = "Avaliar produtos",
                onClick = onAvaliar,
                habilitado = sessao.podeAvancarDaMatriz,
                icone = Icons.AutoMirrored.Outlined.ArrowForward
            )
        }
    }
}

@Composable
private fun CartaoConsistencia(sessao: SessaoDecisao) {
    CartaoLilas(modifier = Modifier.fillMaxWidth().testTag("cartao_rc")) {
        Text(
            "Razão de consistência",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = Formatadores.razaoConsistencia(sessao.ahp.rc),
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = if (sessao.ahp.consistente) "Dentro do limite" else "Acima do limite (0,10)",
            style = MaterialTheme.typography.bodyMedium,
            color = if (sessao.ahp.consistente) MaterialTheme.colorScheme.onSecondaryContainer
            else MaterialTheme.colorScheme.error
        )
    }
}

@Composable
private fun CartaoPesos(sessao: SessaoDecisao) {
    CartaoLilas(modifier = Modifier.fillMaxWidth().testTag("cartao_pesos")) {
        Text(
            "Pesos calculados",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        sessao.criterios.forEachIndexed { k, criterio ->
            val peso = sessao.ahp.pesos.getOrElse(k) { 0.0 }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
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
