package br.ufu.sistemaavaliacao

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import androidx.lifecycle.lifecycleScope
import br.ufu.sistemaavaliacao.data.remote.FirestoreSeeder
import br.ufu.sistemaavaliacao.data.repository.DecisionRepository
import br.ufu.sistemaavaliacao.ui.CompareAiApp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        // Popula o banco caso ainda esteja vazio.
        lifecycleScope.launch {
            FirestoreSeeder.popularBancoSeNecessario()
        }

        setContent {
            CompareAiApp(fonte = remember { DecisionRepository() })
        }
    }
}
