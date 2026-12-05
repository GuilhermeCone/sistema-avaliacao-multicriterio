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
import br.ufu.sistemaavaliacao.domain.ahp.DiagnosticoInconsistencia
import br.ufu.sistemaavaliacao.domain.ahp.MatrizComparacao
import br.ufu.sistemaavaliacao.domain.ahp.ResultadoAhp
import br.ufu.sistemaavaliacao.domain.topsis.DecisionResult
import br.ufu.sistemaavaliacao.domain.topsis.RankingBuilder
import br.ufu.sistemaavaliacao.domain.topsis.ResultadoTopsis
import br.ufu.sistemaavaliacao.domain.topsis.TopsisEngine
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

    /** Par de critérios que mais destoa dos pesos; null quando a matriz é consistente. */
    val parMaisInconsistente: Pair<Int, Int>?
        get() = if (ahp.consistente) null
        else DiagnosticoInconsistencia.parMaisInconsistente(julgamentos, ahp.pesos)
}

/** Resultado final da avaliação: ranking, pesos AHP e detalhes do TOPSIS. */
data class ResultadoDecisao(
    val ranking: List<DecisionResult>,
    val ahp: ResultadoAhp,
    val topsis: ResultadoTopsis,
    val criterios: List<Criterio>,
    val produtos: List<Produto>,
)

class DecisionViewModel(
    private val fonte: DecisionDataSource,
    private val dispatcherPadrao: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private val _sessao = MutableStateFlow<UiState<SessaoDecisao>>(UiState.Idle)
    val sessao: StateFlow<UiState<SessaoDecisao>> = _sessao.asStateFlow()

    private val _resultado = MutableStateFlow<UiState<ResultadoDecisao>>(UiState.Idle)
    val resultado: StateFlow<UiState<ResultadoDecisao>> = _resultado.asStateFlow()

    private val _mensagens = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val mensagens: SharedFlow<String> = _mensagens.asSharedFlow()

    private var jobSessao: Job? = null
    private var jobProcessamento: Job? = null

    fun iniciarSessao(categoriaId: String) {
        jobSessao?.cancel()
        jobProcessamento?.cancel()
        _resultado.value = UiState.Idle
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
        atualizarEntradas(atual.copy(idsSelecionados = novos))
    }

    fun definirJulgamento(i: Int, j: Int, valor: Double) {
        val atual = sessaoAtualOuAviso() ?: return
        try {
            val matriz = MatrizComparacao.comJulgamento(atual.julgamentos.paraArray(), i, j, valor)
            val ahp = AhpEngine.calcular(matriz)
            atualizarEntradas(atual.copy(julgamentos = matriz.paraLista(), ahp = ahp))
        } catch (e: IllegalArgumentException) {
            avisar("Julgamento inválido: use valores da escala de Saaty (1 a 9 e seus inversos) entre critérios diferentes.")
        }
    }

    fun redefinirJulgamentos() {
        val atual = sessaoAtualOuAviso() ?: return
        val matriz = MatrizComparacao.igualImportancia(atual.criterios.size)
        atualizarEntradas(atual.copy(julgamentos = matriz.paraLista(), ahp = AhpEngine.calcular(matriz)))
    }

    fun definirValor(produtoId: String, criterioId: String, valor: Double) {
        val atual = sessaoAtualOuAviso() ?: return
        if (atual.produtosDisponiveis.none { it.id == produtoId } ||
            atual.criterios.none { it.id == criterioId }
        ) {
            avisar("Produto ou critério não encontrado nesta avaliação.")
            return
        }
        if (!valor.isFinite() || valor < 0.0) {
            avisar("Valor inválido: informe um número maior ou igual a zero.")
            return
        }
        val linha = atual.valores[produtoId].orEmpty() + (criterioId to valor)
        atualizarEntradas(atual.copy(valores = atual.valores + (produtoId to linha)))
    }

    fun proximoCriterio() {
        val atual = sessaoAtualOuAviso() ?: return
        val novo = (atual.indiceCriterio + 1).coerceAtMost(atual.criterios.size - 1)
        if (novo != atual.indiceCriterio) atualizar(atual.copy(indiceCriterio = novo))
    }

    fun criterioAnterior() {
        val atual = sessaoAtualOuAviso() ?: return
        val novo = (atual.indiceCriterio - 1).coerceAtLeast(0)
        if (novo != atual.indiceCriterio) atualizar(atual.copy(indiceCriterio = novo))
    }

    fun processar() {
        jobProcessamento?.cancel()
        val atual = (_sessao.value as? UiState.Success)?.dados
        if (atual == null) {
            _resultado.value = UiState.Error("Inicie uma avaliação antes de processar.")
            return
        }
        if (!atual.podeComecarAvaliacao) {
            _resultado.value = UiState.Error("Selecione pelo menos 2 produtos para avaliar.")
            return
        }
        // Bloqueante: nenhuma conta é feita com julgamentos inconsistentes.
        if (!atual.ahp.consistente) {
            _resultado.value = UiState.Error(
                "Os julgamentos são inconsistentes (RC > 0,10). Revise a comparação dos critérios."
            )
            return
        }
        _resultado.value = UiState.Loading
        jobProcessamento = viewModelScope.launch {
            _resultado.value = try {
                UiState.Success(withContext(dispatcherPadrao) { calcularResultado(atual) })
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                UiState.Error("Os dados da avaliação estão incompletos ou inválidos.")
            } catch (e: Exception) {
                UiState.Error("Não foi possível calcular o ranking.")
            }
        }
    }

    private fun calcularResultado(sessao: SessaoDecisao): ResultadoDecisao {
        val produtos = sessao.produtosSelecionados
        val matriz = MatrizDecisao.montar(sessao.criterios, produtos, sessao.valores)
        val tipos = sessao.criterios.map { TipoCriterio.de(it.tipo) }
        val topsis = TopsisEngine.calcular(matriz, sessao.ahp.pesos, tipos)
        require(topsis.proximidade.all { it.isFinite() }) { "Resultado numérico inválido." }
        return ResultadoDecisao(
            ranking = RankingBuilder.montar(produtos, topsis),
            ahp = sessao.ahp,
            topsis = topsis,
            criterios = sessao.criterios,
            produtos = produtos,
        )
    }

    fun novaAvaliacao() {
        jobSessao?.cancel()
        jobProcessamento?.cancel()
        _resultado.value = UiState.Idle
        _sessao.value = UiState.Idle
    }

    private fun sessaoAtualOuAviso(): SessaoDecisao? {
        val estado = _sessao.value
        if (estado is UiState.Success) return estado.dados
        avisar("Inicie uma avaliação antes de continuar.")
        return null
    }

    /** Mudança nas entradas do cálculo: invalida processamento em andamento e resultado anterior. */
    private fun atualizarEntradas(nova: SessaoDecisao) {
        jobProcessamento?.cancel()
        _resultado.value = UiState.Idle
        atualizar(nova)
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
