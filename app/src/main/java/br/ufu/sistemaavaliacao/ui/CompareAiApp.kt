package br.ufu.sistemaavaliacao.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import br.ufu.sistemaavaliacao.data.repository.DecisionDataSource
import br.ufu.sistemaavaliacao.ui.categorias.CategoriasRoute
import br.ufu.sistemaavaliacao.ui.decisao.grafoDecisao
import br.ufu.sistemaavaliacao.ui.splash.SplashScreen
import br.ufu.sistemaavaliacao.ui.theme.SistemaAvaliacaoTheme
import br.ufu.sistemaavaliacao.viewmodel.CategoryViewModel

@Composable
fun CompareAiApp(
    fonte: DecisionDataSource,
    splashMs: Long = 2_000L,
    navController: NavHostController = rememberNavController()
) {
    SistemaAvaliacaoTheme {
        NavHost(navController = navController, startDestination = Rotas.SPLASH) {
            composable(Rotas.SPLASH) {
                SplashScreen(splashMs = splashMs) {
                    navController.navigate(Rotas.CATEGORIAS) {
                        popUpTo(Rotas.SPLASH) { inclusive = true }
                    }
                }
            }
            composable(Rotas.CATEGORIAS) {
                val vm: CategoryViewModel = viewModel(factory = fabricaCategory(fonte))
                CategoriasRoute(vm = vm) { id ->
                    navController.navigate(Rotas.grafoDecisao(id))
                }
            }
            grafoDecisao(navController, fonte)
        }
    }
}
