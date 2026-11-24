
package br.ufu.sistemaavaliacao.data.remote

import android.util.Log

object FirestoreTest {

    fun testarConexao() {
        FirestoreProvider.database
            .collection("teste_conexao")
            .document("primeiro_teste")
            .get()
            .addOnSuccessListener { document ->

                if (document.exists()) {
                    val mensagem = document.getString("mensagem")

                    Log.d("FIREBASE_TESTE", "Sucesso: $mensagem")
                } else {
                    Log.e("FIREBASE_TESTE", "Documento não encontrado")
                }
            }
            .addOnFailureListener { exception ->
                Log.e("FIREBASE_TESTE", "Erro na conexão", exception)
            }
    }
}
