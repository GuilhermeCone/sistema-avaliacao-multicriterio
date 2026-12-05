package br.ufu.sistemaavaliacao.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.ufu.sistemaavaliacao.data.model.Categoria
import br.ufu.sistemaavaliacao.data.model.CategoryData
import br.ufu.sistemaavaliacao.data.repository.DecisionDataSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CategoryViewModel(private val fonte: DecisionDataSource) : ViewModel() {

    private val _categorias = MutableStateFlow<UiState<List<Categoria>>>(UiState.Idle)
    val categorias: StateFlow<UiState<List<Categoria>>> = _categorias.asStateFlow()

    private val _consulta = MutableStateFlow("")
    val consulta: StateFlow<String> = _consulta.asStateFlow()

    private val _categoriaSelecionada = MutableStateFlow<UiState<CategoryData>>(UiState.Idle)
    val categoriaSelecionada: StateFlow<UiState<CategoryData>> = _categoriaSelecionada.asStateFlow()

    val categoriasFiltradas: StateFlow<List<Categoria>> =
        combine(_categorias, _consulta) { estado, texto ->
            if (estado !is UiState.Success) {
                emptyList()
            } else {
                val termo = texto.trim()
                if (termo.isEmpty()) estado.dados
                else estado.dados.filter {
                    it.nome.contains(termo, ignoreCase = true) ||
                        it.descricao.contains(termo, ignoreCase = true)
                }
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private var jobCategorias: Job? = null
    private var jobSelecao: Job? = null

    fun carregarCategorias() {
        jobCategorias?.cancel()
        _categorias.value = UiState.Loading
        jobCategorias = viewModelScope.launch {
            _categorias.value = fonte.carregarCategorias().fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error("Não foi possível carregar as categorias.") }
            )
        }
    }

    fun buscar(texto: String) {
        _consulta.value = texto
    }

    fun selecionarCategoria(id: String) {
        jobSelecao?.cancel()
        _categoriaSelecionada.value = UiState.Loading
        jobSelecao = viewModelScope.launch {
            _categoriaSelecionada.value = fonte.carregarDadosCategoria(id).fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error("Não foi possível carregar a categoria.") }
            )
        }
    }
}
