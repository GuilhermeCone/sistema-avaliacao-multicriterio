package br.ufu.sistemaavaliacao.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import br.ufu.sistemaavaliacao.data.repository.DecisionDataSource
import br.ufu.sistemaavaliacao.ui.splash.SplashScreen
import br.ufu.sistemaavaliacao.ui.theme.SistemaAvaliacaoTheme

@Composable
fun CompareAiApp(fonte: DecisionDataSource, splashMs: Long = 2_000L) {
    SistemaAvaliacaoTheme {
        val navController = rememberNavController()
        NavHost(navController = navController, startDestination = Rotas.SPLASH) {
            composable(Rotas.SPLASH) {
                SplashScreen(splashMs = splashMs) {
                    navController.navigate(Rotas.CATEGORIAS) {
                        popUpTo(Rotas.SPLASH) { inclusive = true }
                    }
                }
            }
            composable(Rotas.CATEGORIAS) {
                // Provisória: a Task 4 substitui pela tela real.
                Text("O que você quer avaliar hoje?")
            }
        }
    }
}
