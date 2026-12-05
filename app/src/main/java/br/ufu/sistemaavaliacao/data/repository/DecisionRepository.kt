package br.ufu.sistemaavaliacao.data.repository

import br.ufu.sistemaavaliacao.data.model.Categoria
import br.ufu.sistemaavaliacao.data.model.CategoryData
import br.ufu.sistemaavaliacao.data.model.Produto
import br.ufu.sistemaavaliacao.data.remote.FirestoreProvider
import com.google.firebase.firestore.toObject
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await

class DecisionRepository(
    private val categoriaRepository: CategoriaRepository = CategoriaRepository(),
    private val criterioRepository: CriterioRepository = CriterioRepository(),
    private val produtoRepository: ProdutoRepository = ProdutoRepository()
) : DecisionDataSource {

    private val database by lazy { FirestoreProvider.database }

    override suspend fun carregarCategorias(): Result<List<Categoria>> = runCatching {
        categoriaRepository.buscarCategorias()
    }

    override suspend fun carregarDadosCategoria(categoriaId: String): Result<CategoryData> = runCatching {
        coroutineScope {
            val categoriaDeferred = async {
                val doc = database.collection("categorias").document(categoriaId).get().await()
                doc.toObject<Categoria>()?.copy(id = doc.id)
                    ?: throw IllegalStateException("Categoria '$categoriaId' não encontrada.")
            }
            val criteriosDeferred = async {
                criterioRepository.buscarCriterios(categoriaId)
            }
            val produtosDeferred = async {
                produtoRepository.buscarProdutos(categoriaId)
            }

            CategoryData(
                categoria = categoriaDeferred.await(),
                criterios = criteriosDeferred.await(),
                produtos = produtosDeferred.await()
            )
        }
    }

    override suspend fun carregarProdutoPorId(produtoId: String): Result<Produto> = runCatching {
        val doc = database.collection("produtos").document(produtoId).get().await()
        doc.toObject<Produto>()?.copy(id = doc.id)
            ?: throw IllegalStateException("Produto '$produtoId' não encontrado.")
    }
}