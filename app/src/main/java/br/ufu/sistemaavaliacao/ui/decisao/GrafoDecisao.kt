package br.ufu.sistemaavaliacao.ui.decisao

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.navArgument
import br.ufu.sistemaavaliacao.data.repository.DecisionDataSource
import br.ufu.sistemaavaliacao.ui.Rotas
import br.ufu.sistemaavaliacao.ui.avaliacao.AvaliacaoScreen
import br.ufu.sistemaavaliacao.ui.componentes.EstadoCarregando
import br.ufu.sistemaavaliacao.ui.componentes.EstadoErro
import br.ufu.sistemaavaliacao.ui.fabricaDecision
import br.ufu.sistemaavaliacao.ui.matriz.MatrizAhpScreen
import br.ufu.sistemaavaliacao.ui.ranking.DetalhesAnaliseScreen
import br.ufu.sistemaavaliacao.ui.ranking.RankingScreen
import br.ufu.sistemaavaliacao.ui.resumo.ResumoScreen
import br.ufu.sistemaavaliacao.ui.selecao.SelecaoScreen
import br.ufu.sistemaavaliacao.viewmodel.DecisionViewModel
import br.ufu.sistemaavaliacao.viewmodel.ResultadoDecisao
import br.ufu.sistemaavaliacao.viewmodel.UiState
import kotlinx.coroutines.flow.first

private const val ARG_CATEGORIA = "categoriaId"

/** Grafo aninhado da avaliação; o [DecisionViewModel] é escopado à entrada do grafo. */
fun NavGraphBuilder.grafoDecisao(navController: NavHostController, fonte: DecisionDataSource) {
    navigation(
        route = Rotas.GRAFO_DECISAO,
        startDestination = Rotas.SELECAO,
        arguments = listOf(navArgument(ARG_CATEGORIA) { type = NavType.StringType; nullable = true })
    ) {
        composable(Rotas.SELECAO) { entrada ->
            TelaDoGrafo(navController, entrada, fonte) { vm, categoriaId ->
                val sessao by vm.sessao.collectAsStateWithLifecycle()
                SessaoGuard(
                    estado = sessao,
                    onSemSessao = { voltarParaCategorias(navController) },
                    onTentarNovamente = { categoriaId?.let(vm::iniciarSessao) }
                ) { dados ->
                    SelecaoScreen(
                        sessao = dados,
                        onAlternar = vm::alternarProduto,
                        onComecar = { navController.navigate(Rotas.MATRIZ) },
                        onVoltar = { navController.popBackStack() },
                        onTentarNovamente = { categoriaId?.let(vm::iniciarSessao) }
                    )
                }
            }
        }
        composable(Rotas.MATRIZ) { entrada ->
            TelaDoGrafo(navController, entrada, fonte) { vm, categoriaId ->
                val sessao by vm.sessao.collectAsStateWithLifecycle()
                SessaoGuard(
                    estado = sessao,
                    onSemSessao = { voltarParaCategorias(navController) },
                    onTentarNovamente = { categoriaId?.let(vm::iniciarSessao) }
                ) { dados ->
                    MatrizAhpScreen(
                        sessao = dados,
                        onJulgamento = vm::definirJulgamento,
                        onRedefinir = vm::redefinirJulgamentos,
                        onAvaliar = { navController.navigate(Rotas.AVALIACAO) },
                        onVoltar = { navController.popBackStack() }
                    )
                }
            }
        }
        composable(Rotas.AVALIACAO) { entrada ->
            TelaDoGrafo(navController, entrada, fonte) { vm, categoriaId ->
                val sessao by vm.sessao.collectAsStateWithLifecycle()
                SessaoGuard(
                    estado = sessao,
                    onSemSessao = { voltarParaCategorias(navController) },
                    onTentarNovamente = { categoriaId?.let(vm::iniciarSessao) }
                ) { dados ->
                    AvaliacaoScreen(
                        sessao = dados,
                        onValor = vm::definirValor,
                        onProximo = vm::proximoCriterio,
                        onAnterior = vm::criterioAnterior,
                        onVoltar = { navController.popBackStack() },
                        onConcluir = { navController.navigate(Rotas.RESUMO) }
                    )
                }
            }
        }
        composable(Rotas.RESUMO) { entrada ->
            TelaDoGrafo(navController, entrada, fonte) { vm, categoriaId ->
                val sessao by vm.sessao.collectAsStateWithLifecycle()
                val resultado by vm.resultado.collectAsStateWithLifecycle()
                // Só o clique arma a navegação: voltar do Ranking com Success não navega sozinho.
                var aguardando by rememberSaveable { mutableStateOf(false) }
                LaunchedEffect(aguardando) {
                    if (!aguardando) return@LaunchedEffect
                    // Após morte do processo, `aguardando` é restaurado mas o cálculo se perdeu.
                    if (vm.resultado.value is UiState.Idle) {
                        aguardando = false
                        return@LaunchedEffect
                    }
                    // Lê o StateFlow, não o estado composto, que pode estar um quadro atrasado.
                    val fim = vm.resultado.first { it is UiState.Success || it is UiState.Error }
                    aguardando = false
                    if (fim is UiState.Success) navController.navigate(Rotas.RANKING)
                }
                SessaoGuard(
                    estado = sessao,
                    onSemSessao = { voltarParaCategorias(navController) },
                    onTentarNovamente = { categoriaId?.let(vm::iniciarSessao) }
                ) { dados ->
                    ResumoScreen(
                        sessao = dados,
                        resultado = resultado,
                        aguardando = aguardando,
                        onCalcular = {
                            vm.processar()
                            aguardando = true
                        },
                        onVoltar = { navController.popBackStack() }
                    )
                }
            }
        }
        composable(Rotas.RANKING) { entrada ->
            TelaDoGrafo(navController, entrada, fonte) { vm, categoriaId ->
                ComResultado(navController, vm, categoriaId) { dados ->
                    RankingScreen(
                        resultado = dados,
                        onDetalhes = { navController.navigate(Rotas.DETALHES) },
                        onNovaAvaliacao = {
                            vm.novaAvaliacao()
                            navController.popBackStack(Rotas.CATEGORIAS, inclusive = false)
                        },
                        onVoltar = { navController.popBackStack() }
                    )
                }
            }
        }
        composable(Rotas.DETALHES) { entrada ->
            TelaDoGrafo(navController, entrada, fonte) { vm, categoriaId ->
                ComResultado(navController, vm, categoriaId) { dados ->
                    DetalhesAnaliseScreen(
                        resultado = dados,
                        onVoltar = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}

/**
 * Conteúdo que depende do ranking calculado. Sem sessão volta a Categorias; sem resultado
 * (Idle) volta ao Resumo, que não navega sozinho, portanto não há ciclo.
 */
@Composable
private fun ComResultado(
    navController: NavHostController,
    vm: DecisionViewModel,
    categoriaId: String?,
    conteudo: @Composable (ResultadoDecisao) -> Unit
) {
    val sessao by vm.sessao.collectAsStateWithLifecycle()
    val resultado by vm.resultado.collectAsStateWithLifecycle()
    SessaoGuard(
        estado = sessao,
        onSemSessao = { voltarParaCategorias(navController) },
        onTentarNovamente = { categoriaId?.let(vm::iniciarSessao) }
    ) {
        when (val atual = resultado) {
            UiState.Idle -> {
                LaunchedEffect(Unit) { navController.popBackStack(Rotas.RESUMO, inclusive = false) }
                EstadoCarregando()
            }
            UiState.Loading -> EstadoCarregando()
            is UiState.Error -> EstadoErro(atual.mensagem, vm::processar)
            is UiState.Success -> conteudo(atual.dados)
        }
    }
}

private fun voltarParaCategorias(navController: NavHostController) {
    // A tela que sai (p.ex. após "Nova avaliação") ainda pode chamar isto já em Categorias.
    if (navController.currentDestination?.route == Rotas.CATEGORIAS) return
    if (!navController.popBackStack(Rotas.CATEGORIAS, inclusive = false)) {
        navController.navigate(Rotas.CATEGORIAS)
    }
}

/**
 * Obtém o ViewModel do grafo (sessão iniciada uma única vez na criação) e hospeda o Snackbar
 * que exibe as `mensagens` do ViewModel.
 */
@Composable
private fun TelaDoGrafo(
    navController: NavHostController,
    entrada: NavBackStackEntry,
    fonte: DecisionDataSource,
    conteudo: @Composable (DecisionViewModel, String?) -> Unit
) {
    val pai = remember(entrada) { navController.getBackStackEntry(Rotas.GRAFO_DECISAO) }
    val categoriaId = pai.arguments?.getString(ARG_CATEGORIA)
    val vm: DecisionViewModel = viewModel(pai, factory = fabricaDecision(fonte, categoriaId))
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(vm) { vm.mensagens.collect { snackbar.showSnackbar(it) } }
    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
            conteudo(vm, categoriaId)
        }
    }
}
