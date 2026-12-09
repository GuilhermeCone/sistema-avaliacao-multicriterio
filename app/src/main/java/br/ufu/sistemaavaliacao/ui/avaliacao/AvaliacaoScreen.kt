package br.ufu.sistemaavaliacao.ui.avaliacao

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.ufu.sistemaavaliacao.data.model.Criterio
import br.ufu.sistemaavaliacao.data.model.Produto
import br.ufu.sistemaavaliacao.data.model.chaveValor
import br.ufu.sistemaavaliacao.ui.componentes.BotaoPrincipal
import br.ufu.sistemaavaliacao.ui.componentes.Cabecalho
import br.ufu.sistemaavaliacao.ui.componentes.CartaoLilas
import br.ufu.sistemaavaliacao.ui.formatacao.Formatadores
import br.ufu.sistemaavaliacao.ui.formatacao.passoDoCriterio
import br.ufu.sistemaavaliacao.viewmodel.SessaoDecisao

@Composable
fun AvaliacaoScreen(
    sessao: SessaoDecisao,
    onValor: (produtoId: String, criterioId: String, valor: Double) -> Unit,
    onProximo: () -> Unit,
    onAnterior: () -> Unit,
    onVoltar: () -> Unit,
    onConcluir: () -> Unit
) {
    val total = sessao.criterios.size
    val indice = sessao.indiceCriterio.coerceIn(0, (total - 1).coerceAtLeast(0))
    val criterio = sessao.criterios.getOrNull(indice)
    val ultimo = indice >= total - 1
    Column(modifier = Modifier.fillMaxSize()) {
        Cabecalho(
            titulo = "Avaliação dos produtos",
            subtitulo = "Informe o valor de cada produto",
            onVoltar = if (indice > 0) onAnterior else onVoltar
        )
        if (criterio == null) return
        val passo = passoDoCriterio(
            criterio.unidade,
            sessao.produtosDisponiveis.mapNotNull { it.valores[criterio.chaveValor()] }
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Progresso(indice = indice, total = total)
            CartaoCriterio(criterio)
            sessao.produtosSelecionados.forEach { produto ->
                val valor = sessao.valores[produto.id]?.get(criterio.id) ?: 0.0
                CartaoProduto(
                    produto = produto,
                    criterio = criterio,
                    valor = valor,
                    passo = passo,
                    onValor = { onValor(produto.id, criterio.id, it) }
                )
            }
        }
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            BotaoPrincipal(
                texto = if (ultimo) "Ver resumo" else "Próximo critério",
                onClick = if (ultimo) onConcluir else onProximo,
                icone = Icons.AutoMirrored.Outlined.ArrowForward
            )
        }
    }
}

@Composable
private fun Progresso(indice: Int, total: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                "Critério ${indice + 1} de $total",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "${Formatadores.percentual((indice + 1).toDouble() / total)} concluído",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(total) { k ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(6.dp)
                        .testTag("segmento")
                        .background(
                            if (k <= indice) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.secondaryContainer,
                            MaterialTheme.shapes.small
                        )
                )
            }
        }
    }
}

@Composable
private fun CartaoCriterio(criterio: Criterio) {
    CartaoLilas(Modifier.fillMaxWidth()) {
        Text(
            criterio.nome,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        val tipo = if (criterio.isBeneficio) "Benefício (quanto maior, melhor)" else "Custo (quanto menor, melhor)"
        Text(
            if (criterio.unidade.isBlank()) tipo else "$tipo • ${criterio.unidade}",
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun CartaoProduto(
    produto: Produto,
    criterio: Criterio,
    valor: Double,
    passo: Double,
    onValor: (Double) -> Unit
) {
    var texto by remember(produto.id, criterio.id) { mutableStateOf(textoDeEdicao(valor)) }
    // Valor vindo de fora (botões +/−, sessão): só sobrescreve o texto quando ele diverge.
    LaunchedEffect(valor) {
        if (interpretarValor(texto) != valor) texto = textoDeEdicao(valor)
    }
    CartaoLilas(Modifier.fillMaxWidth()) {
        Text(
            produto.nome,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (produto.resumoSpecs.isNotBlank()) {
            Text(
                produto.resumoSpecs,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            Formatadores.valorComUnidade(valor, criterio.unidade),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 4.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalIconButton(
                onClick = { emitirSeMudou(decrementar(valor, passo), valor, onValor) },
                modifier = Modifier
                    .testTag("menos_${produto.id}")
                    .semantics { contentDescription = "Diminuir ${produto.nome}" }
            ) { Text("−", style = MaterialTheme.typography.titleLarge) }
            OutlinedTextField(
                value = texto,
                onValueChange = {
                    texto = it
                    interpretarValor(it)?.let(onValor)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = texto.isNotBlank() && interpretarValor(texto) == null,
                modifier = Modifier
                    .weight(1f)
                    .testTag("valor_${produto.id}")
                    .onFocusChanged { if (!it.isFocused) texto = textoDeEdicao(valor) }
            )
            FilledTonalIconButton(
                onClick = { onValor(incrementar(valor, passo)) },
                modifier = Modifier
                    .testTag("mais_${produto.id}")
                    .semantics { contentDescription = "Aumentar ${produto.nome}" }
            ) { Text("+", style = MaterialTheme.typography.titleLarge) }
        }
    }
}

private fun emitirSeMudou(novo: Double, atual: Double, onValor: (Double) -> Unit) {
    if (novo != atual && novo.isFinite() && novo >= 0.0) onValor(novo)
}
