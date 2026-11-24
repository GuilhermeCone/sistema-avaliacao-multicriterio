package br.ufu.sistemaavaliacao.data.remote

import com.google.firebase.firestore.FirebaseFirestore

object FirestoreProvider {

    val database: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance()
    }
}
