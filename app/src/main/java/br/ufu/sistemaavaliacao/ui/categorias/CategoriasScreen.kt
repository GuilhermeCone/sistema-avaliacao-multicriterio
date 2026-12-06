package br.ufu.sistemaavaliacao.ui.categorias

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.ufu.sistemaavaliacao.data.model.Categoria
import br.ufu.sistemaavaliacao.ui.componentes.BotaoPrincipal
import br.ufu.sistemaavaliacao.ui.componentes.Cabecalho
import br.ufu.sistemaavaliacao.ui.componentes.CartaoLilas
import br.ufu.sistemaavaliacao.ui.componentes.ConteudoDoEstado
import br.ufu.sistemaavaliacao.viewmodel.CategoryViewModel
import br.ufu.sistemaavaliacao.viewmodel.UiState

private const val MAX_CHIPS = 3

@Composable
fun CategoriasRoute(vm: CategoryViewModel, onSelecionar: (categoriaId: String) -> Unit) {
    val estado by vm.categorias.collectAsStateWithLifecycle()
    val consulta by vm.consulta.collectAsStateWithLifecycle()
    val filtradas by vm.categoriasFiltradas.collectAsStateWithLifecycle()

    // Carrega uma vez: o ViewModel sobrevive à rotação, então só dispara se ainda não houve carga.
    LaunchedEffect(vm) {
        if (vm.categorias.value is UiState.Idle) vm.carregarCategorias()
    }

    CategoriasScreen(
        estado = estado,
        consulta = consulta,
        filtradas = filtradas,
        onBuscar = vm::buscar,
        onSelecionar = onSelecionar,
        onTentarNovamente = vm::carregarCategorias
    )
}

@Composable
fun CategoriasScreen(
    estado: UiState<List<Categoria>>,
    consulta: String,
    filtradas: List<Categoria>,
    onBuscar: (String) -> Unit,
    onSelecionar: (String) -> Unit,
    onTentarNovamente: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Cabecalho(
            titulo = "O que você quer avaliar hoje?",
            subtitulo = "Escolha uma categoria para começar."
        )
        ConteudoDoEstado(estado, onTentarNovamente) { todas ->
            if (todas.isEmpty()) {
                EstadoVazio(onTentarNovamente)
            } else {
                ListaDeCategorias(todas, consulta, filtradas, onBuscar, onSelecionar)
            }
        }
    }
}

@Composable
private fun EstadoVazio(onTentarNovamente: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp).testTag("categorias_vazio"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        Text(
            text = "Nenhuma categoria disponível ainda. Verifique a conexão e tente novamente.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
        BotaoPrincipal(texto = "Tentar novamente", onClick = onTentarNovamente)
    }
}

@Composable
private fun ListaDeCategorias(
    todas: List<Categoria>,
    consulta: String,
    filtradas: List<Categoria>,
    onBuscar: (String) -> Unit,
    onSelecionar: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = consulta,
                onValueChange = onBuscar,
                modifier = Modifier.fillMaxWidth().testTag("busca"),
                label = { Text("Buscar categoria") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                shape = MaterialTheme.shapes.extraLarge
            )
        }
        item {
            Text(
                text = "Recomendados",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                todas.take(MAX_CHIPS).forEach { categoria ->
                    AssistChip(
                        onClick = { onSelecionar(categoria.id) },
                        label = {
                            Text(categoria.nome, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                        modifier = Modifier.widthIn(max = 220.dp).testTag("chip_${categoria.id}")
                    )
                }
            }
        }
        if (filtradas.isEmpty()) {
            item {
                Text(
                    text = "Nenhuma categoria encontrada",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    textAlign = TextAlign.Center
                )
            }
        } else {
            items(filtradas, key = { it.id }) { categoria ->
                CartaoCategoria(categoria, onClick = { onSelecionar(categoria.id) })
            }
        }
    }
}

@Composable
private fun CartaoCategoria(categoria: Categoria, onClick: () -> Unit) {
    CartaoLilas(
        modifier = Modifier.fillMaxWidth().testTag("cartao_${categoria.id}"),
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = categoria.nome,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = categoria.descricao,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}
