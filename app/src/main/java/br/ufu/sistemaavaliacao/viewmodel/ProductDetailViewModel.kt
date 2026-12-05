package br.ufu.sistemaavaliacao.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.ufu.sistemaavaliacao.data.model.Criterio
import br.ufu.sistemaavaliacao.data.model.Produto
import br.ufu.sistemaavaliacao.data.repository.DecisionDataSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DetalheProduto(val produto: Produto, val criterios: List<Criterio>)

class ProductDetailViewModel(private val fonte: DecisionDataSource) : ViewModel() {

    private val _detalhe = MutableStateFlow<UiState<DetalheProduto>>(UiState.Idle)
    val detalhe: StateFlow<UiState<DetalheProduto>> = _detalhe.asStateFlow()

    private var jobCarga: Job? = null

    fun carregar(categoriaId: String, produtoId: String) {
        jobCarga?.cancel()
        _detalhe.value = UiState.Loading
        jobCarga = viewModelScope.launch {
            _detalhe.value = fonte.carregarDadosCategoria(categoriaId).fold(
                onSuccess = { dados ->
                    val produto = dados.produtos.firstOrNull { it.id == produtoId }
                    if (produto == null) {
                        UiState.Error("Produto não encontrado nesta categoria.")
                    } else {
                        UiState.Success(DetalheProduto(produto, dados.criterios))
                    }
                },
                onFailure = { UiState.Error("Não foi possível carregar o produto.") }
            )
        }
    }
}
