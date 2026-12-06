package br.ufu.sistemaavaliacao.ui.decisao

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import br.ufu.sistemaavaliacao.ui.componentes.EstadoCarregando
import br.ufu.sistemaavaliacao.ui.componentes.EstadoErro
import br.ufu.sistemaavaliacao.viewmodel.SessaoDecisao
import br.ufu.sistemaavaliacao.viewmodel.UiState

/**
 * Protege as telas do grafo de decisão: sem sessão (Idle, p.ex. processo recriado ou rota aberta
 * diretamente) redireciona via [onSemSessao] em vez de quebrar.
 */
@Composable
fun SessaoGuard(
    estado: UiState<SessaoDecisao>,
    onSemSessao: () -> Unit,
    onTentarNovamente: () -> Unit,
    conteudo: @Composable (SessaoDecisao) -> Unit
) {
    when (estado) {
        UiState.Idle -> {
            LaunchedEffect(Unit) { onSemSessao() }
            EstadoCarregando()
        }
        UiState.Loading -> EstadoCarregando()
        is UiState.Error -> EstadoErro(estado.mensagem, onTentarNovamente)
        is UiState.Success -> conteudo(estado.dados)
    }
}
