package com.example.puntowc.repository

import android.util.Log
import com.example.puntowc.model.Bathroom
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class BathroomRepository {
    private val db = FirebaseFirestore.getInstance()
    private val collection = db.collection("bathrooms")

    fun observeAll(): Flow<List<Bathroom>> = callbackFlow {
        val listener = collection.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w("BathroomRepository", "Listen failed.", error)
                return@addSnapshotListener
            }
            // Mapeamos los documentos a objetos Bathroom, incluyendo su ID
            val list = snapshot?.documents?.mapNotNull { doc ->
                doc.toObject(Bathroom::class.java)?.copy(id = doc.id)
            } ?: emptyList()
            trySend(list)
        }
        awaitClose {
            Log.d("BathroomRepository", "Cancelling listener.")
            listener.remove()
        }
    }

    fun addBathroom(b: Bathroom, onComplete: (Boolean) -> Unit) {
        collection.add(b)
            .addOnSuccessListener {
                Log.d("BathroomRepository", "Baño añadido con ID: ${it.id}")
                onComplete(true)
            }
            .addOnFailureListener {
                Log.e("BathroomRepository", "Error al añadir baño", it)
                onComplete(false)
            }
    }

    // --- NUEVA FUNCIÓN PARA ACTUALIZAR ---
    fun updateBathroom(bathroom: Bathroom, onComplete: (Boolean) -> Unit) {
        if (bathroom.id.isEmpty()) {
            Log.e("BathroomRepository", "Error: No se puede actualizar un baño sin ID.")
            onComplete(false)
            return
        }
        collection.document(bathroom.id).set(bathroom)
            .addOnSuccessListener {
                Log.d("BathroomRepository", "Baño ${bathroom.id} actualizado.")
                onComplete(true)
            }
            .addOnFailureListener { e ->
                Log.e("BathroomRepository", "Error al actualizar baño ${bathroom.id}", e)
                onComplete(false)
            }
    }

    // --- NUEVA FUNCIÓN PARA ELIMINAR ---
    fun deleteBathroom(bathroomId: String, onComplete: (Boolean) -> Unit) {
        if (bathroomId.isEmpty()) {
            Log.e("BathroomRepository", "Error: No se puede eliminar un baño sin ID.")
            onComplete(false)
            return
        }
        collection.document(bathroomId).delete()
            .addOnSuccessListener {
                Log.d("BathroomRepository", "Baño $bathroomId eliminado.")
                onComplete(true)
            }
            .addOnFailureListener { e ->
                Log.e("BathroomRepository", "Error al eliminar baño $bathroomId", e)
                onComplete(false)
            }
    }
}
