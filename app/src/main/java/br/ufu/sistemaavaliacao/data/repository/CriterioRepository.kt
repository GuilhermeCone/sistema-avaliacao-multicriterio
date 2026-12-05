package br.ufu.sistemaavaliacao.data.repository

import br.ufu.sistemaavaliacao.data.model.Criterio
import br.ufu.sistemaavaliacao.data.remote.FirestoreProvider
import com.google.firebase.firestore.toObject
import kotlinx.coroutines.tasks.await

class CriterioRepository {

    private val database = FirestoreProvider.database

    suspend fun buscarCriterios(categoriaId: String): List<Criterio> {
        val snapshot = database
            .collection("criterios")
            .whereEqualTo("categoriaId", categoriaId)
            .get()
            .await()

        return snapshot.documents
            .mapNotNull { document ->
                document.toObject<Criterio>()?.copy(id = document.id)
            }
            .sortedBy { it.ordem }
    }
}