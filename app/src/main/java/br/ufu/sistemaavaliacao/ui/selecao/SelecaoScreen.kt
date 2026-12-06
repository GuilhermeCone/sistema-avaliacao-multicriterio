package br.ufu.sistemaavaliacao.ui.selecao

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.ufu.sistemaavaliacao.data.model.Produto
import br.ufu.sistemaavaliacao.ui.componentes.BotaoPrincipal
import br.ufu.sistemaavaliacao.ui.componentes.Cabecalho
import br.ufu.sistemaavaliacao.ui.componentes.CartaoLilas
import br.ufu.sistemaavaliacao.viewmodel.SessaoDecisao

@Composable
fun SelecaoScreen(
    sessao: SessaoDecisao,
    onAlternar: (produtoId: String) -> Unit,
    onComecar: () -> Unit,
    onVoltar: () -> Unit,
    onTentarNovamente: () -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Cabecalho(
            titulo = "Escolha as opções",
            subtitulo = "Quais produtos você quer comparar?",
            onVoltar = onVoltar
        )
        if (sessao.produtosDisponiveis.isEmpty()) {
            EstadoSemProdutos(onTentarNovamente)
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(sessao.produtosDisponiveis, key = { it.id }) { produto ->
                    CartaoProduto(
                        produto = produto,
                        selecionado = produto.id in sessao.idsSelecionados,
                        onClick = { onAlternar(produto.id) }
                    )
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!sessao.podeComecarAvaliacao) {
                    Text(
                        text = "Selecione pelo menos 2 opções para comparar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }
                BotaoPrincipal(
                    texto = "Começar avaliação",
                    onClick = onComecar,
                    habilitado = sessao.podeComecarAvaliacao,
                    icone = Icons.Outlined.PlayArrow
                )
            }
        }
    }
}

@Composable
private fun EstadoSemProdutos(onTentarNovamente: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp).testTag("selecao_vazio"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        Text(
            text = "Nenhum produto disponível nesta categoria. Verifique a conexão e tente novamente.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
        BotaoPrincipal(texto = "Tentar novamente", onClick = onTentarNovamente)
    }
}

@Composable
private fun CartaoProduto(produto: Produto, selecionado: Boolean, onClick: () -> Unit) {
    CartaoLilas(
        modifier = Modifier.fillMaxWidth().testTag("produto_${produto.id}"),
        onClick = onClick
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Outlined.Devices, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = produto.nome,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = produto.modelo,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = if (selecionado) Icons.Outlined.CheckCircle else Icons.Outlined.Circle,
                contentDescription = if (selecionado) "Selecionado" else "Não selecionado",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}
