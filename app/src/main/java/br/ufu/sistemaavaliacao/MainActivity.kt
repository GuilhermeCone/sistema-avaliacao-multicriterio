package br.ufu.sistemaavaliacao

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.lifecycleScope
import br.ufu.sistemaavaliacao.data.remote.FirestoreSeeder
import br.ufu.sistemaavaliacao.data.repository.DecisionRepository
import br.ufu.sistemaavaliacao.ui.theme.SistemaAvaliacaoTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        // 1. Popula o banco caso ainda esteja vazio e valida a leitura pelo DecisionRepository
        lifecycleScope.launch {
            FirestoreSeeder.popularBancoSeNecessario()

            val repository = DecisionRepository()
            repository.carregarDadosCategoria("notebooks").onSuccess { data ->
                Log.d("FIREBASE_VALIDACAO", "Categoria: ${data.categoria.nome} | Critérios: ${data.criterios.size} | Produtos: ${data.produtos.size}")
                data.produtos.forEach { prod ->
                    Log.d("FIREBASE_VALIDACAO", "  -> ${prod.nome}: ${prod.valores}")
                }
            }.onFailure { erro ->
                Log.e("FIREBASE_VALIDACAO", "Erro ao carregar notebooks", erro)
            }

            repository.carregarDadosCategoria("smartphones").onSuccess { data ->
                Log.d("FIREBASE_VALIDACAO", "Categoria: ${data.categoria.nome} | Critérios: ${data.criterios.size} | Produtos: ${data.produtos.size}")
            }.onFailure { erro ->
                Log.e("FIREBASE_VALIDACAO", "Erro ao carregar smartphones", erro)
            }
        }

        setContent {
            SistemaAvaliacaoTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Greeting(
                        name = "Android",
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    SistemaAvaliacaoTheme {
        Greeting("Android")
    }
}