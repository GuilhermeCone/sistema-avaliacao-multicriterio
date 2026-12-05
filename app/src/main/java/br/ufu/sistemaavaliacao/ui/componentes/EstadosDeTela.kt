package br.ufu.sistemaavaliacao.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.ufu.sistemaavaliacao.viewmodel.UiState

@Composable
fun EstadoCarregando() {
    Box(
        modifier = Modifier.fillMaxSize().testTag("carregando"),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun EstadoErro(mensagem: String, onTentarNovamente: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp).testTag("erro"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        Text(
            text = mensagem,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        BotaoPrincipal(texto = "Tentar novamente", onClick = onTentarNovamente)
    }
}

/** Idle/Loading mostram o carregamento, Error mostra a mensagem com nova tentativa. */
@Composable
fun <T> ConteudoDoEstado(
    estado: UiState<T>,
    onTentarNovamente: () -> Unit,
    conteudo: @Composable (T) -> Unit
) {
    when (estado) {
        UiState.Idle, UiState.Loading -> EstadoCarregando()
        is UiState.Error -> EstadoErro(estado.mensagem, onTentarNovamente)
        is UiState.Success -> conteudo(estado.dados)
    }
}
