package br.ufu.sistemaavaliacao.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import br.ufu.sistemaavaliacao.data.repository.DecisionDataSource
import br.ufu.sistemaavaliacao.viewmodel.CategoryViewModel
import br.ufu.sistemaavaliacao.viewmodel.DecisionViewModel

fun fabricaCategory(fonte: DecisionDataSource): ViewModelProvider.Factory = viewModelFactory {
    initializer { CategoryViewModel(fonte) }
}

fun fabricaDecision(fonte: DecisionDataSource): ViewModelProvider.Factory = viewModelFactory {
    initializer { DecisionViewModel(fonte) }
}
