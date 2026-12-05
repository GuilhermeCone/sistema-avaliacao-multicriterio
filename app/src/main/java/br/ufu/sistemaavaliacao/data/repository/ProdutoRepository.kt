
package br.ufu.sistemaavaliacao.data.repository

import br.ufu.sistemaavaliacao.data.model.Produto
import br.ufu.sistemaavaliacao.data.remote.FirestoreProvider
import com.google.firebase.firestore.toObject
import kotlinx.coroutines.tasks.await

class ProdutoRepository {

    private val database = FirestoreProvider.database

    suspend fun buscarProdutos(categoriaId: String): List<Produto> {
        val snapshot = database
            .collection("produtos")
            .whereEqualTo("categoriaId", categoriaId)
            .get()
            .await()

        return snapshot.documents.mapNotNull { document ->
            document.toObject<Produto>()?.copy(id = document.id)
        }
    }
}
