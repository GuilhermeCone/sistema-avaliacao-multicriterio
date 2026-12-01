package br.ufu.sistemaavaliacao.data.repository

import br.ufu.sistemaavaliacao.data.model.Categoria
import br.ufu.sistemaavaliacao.data.remote.FirestoreProvider
import com.google.firebase.firestore.toObject
import kotlinx.coroutines.tasks.await

class CategoriaRepository {

    private val database = FirestoreProvider.database

    suspend fun buscarCategorias(): List<Categoria> {
        val snapshot = database
            .collection("categorias")
            .get()
            .await()

        return snapshot.documents.mapNotNull { document ->
            document.toObject<Categoria>()?.copy(id = document.id)
        }
    }
}
