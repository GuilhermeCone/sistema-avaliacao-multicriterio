package br.ufu.sistemaavaliacao.ui.decisao

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import br.ufu.sistemaavaliacao.ui.fabricaDecision
import br.ufu.sistemaavaliacao.ui.matriz.MatrizAhpScreen
import br.ufu.sistemaavaliacao.ui.selecao.SelecaoScreen
import br.ufu.sistemaavaliacao.viewmodel.DecisionViewModel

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
        // Placeholder até a Task 8: sem destino registrado o navigate(RESUMO) quebraria.
        composable(Rotas.RESUMO) { entrada ->
            TelaDoGrafo(navController, entrada, fonte) { _, _ -> Text("Resumo") }
        }
    }
}

private fun voltarParaCategorias(navController: NavHostController) {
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
