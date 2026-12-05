package br.ufu.sistemaavaliacao.viewmodel

/** Estado de uma operação assíncrona exposto pelos ViewModels. */
sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val dados: T) : UiState<T>
    data class Error(val mensagem: String) : UiState<Nothing>
}
