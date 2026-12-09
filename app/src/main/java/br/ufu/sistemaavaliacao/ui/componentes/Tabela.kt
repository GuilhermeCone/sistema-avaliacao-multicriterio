package br.ufu.sistemaavaliacao.ui.componentes

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Linha de uma [Tabela]: rótulo na primeira coluna e uma célula por coluna. */
data class LinhaTabela(val tag: String, val rotulo: String, val celulas: List<String>)

private val LARGURA_ROTULO = 120.dp
private val LARGURA_CELULA = 96.dp

/** Tabela de colunas fixas que rola na horizontal quando não cabe na tela. */
@Composable
fun Tabela(tituloRotulo: String, colunas: List<String>, linhas: List<LinhaTabela>) {
    Column(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LinhaDeCelulas(tituloRotulo, colunas, cabecalho = true, modifier = Modifier)
        linhas.forEach {
            LinhaDeCelulas(it.rotulo, it.celulas, cabecalho = false, modifier = Modifier.testTag(it.tag))
        }
    }
}

@Composable
private fun LinhaDeCelulas(rotulo: String, celulas: List<String>, cabecalho: Boolean, modifier: Modifier) {
    val estilo = MaterialTheme.typography.bodySmall
    Row(modifier) {
        Text(
            text = rotulo,
            style = estilo,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(LARGURA_ROTULO).padding(end = 8.dp)
        )
        celulas.forEach {
            Text(
                text = it,
                style = estilo,
                color = if (cabecalho) MaterialTheme.colorScheme.secondary
                else MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(LARGURA_CELULA).padding(end = 8.dp)
            )
        }
    }
}
