package br.ufu.sistemaavaliacao.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.ufu.sistemaavaliacao.data.model.Categoria
import br.ufu.sistemaavaliacao.data.model.Criterio
import br.ufu.sistemaavaliacao.data.model.Produto
import br.ufu.sistemaavaliacao.data.repository.DecisionDataSource
import br.ufu.sistemaavaliacao.domain.MatrizDecisao
import br.ufu.sistemaavaliacao.domain.TipoCriterio
import br.ufu.sistemaavaliacao.domain.ahp.AhpEngine
import br.ufu.sistemaavaliacao.domain.ahp.MatrizComparacao
import br.ufu.sistemaavaliacao.domain.ahp.ResultadoAhp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Estado completo de uma sessão de avaliação (seleção, matriz AHP, valores e progresso). */
data class SessaoDecisao(
    val categoria: Categoria,
    val criterios: List<Criterio>,
    val produtosDisponiveis: List<Produto>,
    val idsSelecionados: Set<String>,
    val julgamentos: List<List<Double>>,
    val ahp: ResultadoAhp,
    val valores: Map<String, Map<String, Double>>,
    val indiceCriterio: Int,
) {
    val produtosSelecionados: List<Produto>
        get() = produtosDisponiveis.filter { it.id in idsSelecionados }

    val podeComecarAvaliacao: Boolean
        get() = idsSelecionados.size >= 2

    val podeAvancarDaMatriz: Boolean
        get() = ahp.consistente
}

class DecisionViewModel(
    private val fonte: DecisionDataSource,
    private val dispatcherPadrao: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private val _sessao = MutableStateFlow<UiState<SessaoDecisao>>(UiState.Idle)
    val sessao: StateFlow<UiState<SessaoDecisao>> = _sessao.asStateFlow()

    private val _mensagens = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val mensagens: SharedFlow<String> = _mensagens.asSharedFlow()

    private var jobSessao: Job? = null

    fun iniciarSessao(categoriaId: String) {
        jobSessao?.cancel()
        _sessao.value = UiState.Loading
        jobSessao = viewModelScope.launch {
            _sessao.value = try {
                withContext(dispatcherPadrao) { montarSessao(categoriaId) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                UiState.Error("Os dados desta categoria estão incompletos ou inválidos.")
            } catch (e: Exception) {
                UiState.Error("Não foi possível iniciar a avaliação.")
            }
        }
    }

    private suspend fun montarSessao(categoriaId: String): UiState<SessaoDecisao> {
        val dados = fonte.carregarDadosCategoria(categoriaId).getOrElse {
            if (it is CancellationException) throw it
            return UiState.Error("Não foi possível carregar a categoria.")
        }
        val criterios = dados.criterios.sortedBy { it.ordem }
        require(criterios.isNotEmpty()) { "Categoria sem critérios." }
        require(criterios.map { it.ordem }.toSet().size == criterios.size) { "Ordens repetidas." }
        require(criterios.map { it.id }.toSet().size == criterios.size) { "Ids repetidos." }
        criterios.forEach { TipoCriterio.de(it.tipo) }
        val valores = MatrizDecisao.valoresIniciais(criterios, dados.produtos)
        val n = criterios.size
        val matriz = MatrizComparacao.igualImportancia(n)
        val ahp = AhpEngine.calcular(matriz)
        return UiState.Success(
            SessaoDecisao(
                categoria = dados.categoria,
                criterios = criterios,
                produtosDisponiveis = dados.produtos,
                idsSelecionados = dados.produtos.map { it.id }.toSet(),
                julgamentos = matriz.paraLista(),
                ahp = ahp,
                valores = valores,
                indiceCriterio = 0,
            )
        )
    }

    fun alternarProduto(produtoId: String) {
        val atual = sessaoAtualOuAviso() ?: return
        if (atual.produtosDisponiveis.none { it.id == produtoId }) {
            avisar("Produto não encontrado nesta avaliação.")
            return
        }
        val novos = if (produtoId in atual.idsSelecionados) {
            atual.idsSelecionados - produtoId
        } else {
            atual.idsSelecionados + produtoId
        }
        atualizar(atual.copy(idsSelecionados = novos))
    }

    fun definirJulgamento(i: Int, j: Int, valor: Double) {
        val atual = sessaoAtualOuAviso() ?: return
        try {
            val matriz = MatrizComparacao.comJulgamento(atual.julgamentos.paraArray(), i, j, valor)
            val ahp = AhpEngine.calcular(matriz)
            atualizar(atual.copy(julgamentos = matriz.paraLista(), ahp = ahp))
        } catch (e: IllegalArgumentException) {
            avisar("Julgamento inválido: use valores da escala de Saaty (1 a 9 e seus inversos) entre critérios diferentes.")
        }
    }

    fun redefinirJulgamentos() {
        val atual = sessaoAtualOuAviso() ?: return
        val matriz = MatrizComparacao.igualImportancia(atual.criterios.size)
        atualizar(atual.copy(julgamentos = matriz.paraLista(), ahp = AhpEngine.calcular(matriz)))
    }

    private fun sessaoAtualOuAviso(): SessaoDecisao? {
        val estado = _sessao.value
        if (estado is UiState.Success) return estado.dados
        avisar("Inicie uma avaliação antes de continuar.")
        return null
    }

    private fun atualizar(nova: SessaoDecisao) {
        _sessao.value = UiState.Success(nova)
    }

    private fun avisar(texto: String) {
        _mensagens.tryEmit(texto)
    }

    private fun Array<DoubleArray>.paraLista(): List<List<Double>> = map { it.toList() }

    private fun List<List<Double>>.paraArray(): Array<DoubleArray> =
        Array(size) { this[it].toDoubleArray() }
}
