package com.example.puntowc.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.puntowc.model.Bathroom
import com.example.puntowc.repository.BathroomRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(private val repository: BathroomRepository = BathroomRepository()) : ViewModel() {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()

    val bathrooms: StateFlow<List<Bathroom>> = repository.observeAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun isUserOwner(bathroom: Bathroom): Boolean {
        return auth.currentUser?.uid == bathroom.ownerGoogleId
    }

    fun addNewBathroom(name: String, description: String, lat: Double, lng: Double, rating: Double, comfort: String) {
        viewModelScope.launch {
            val userId = auth.currentUser?.uid
            if (userId == null) {
                Log.e("MainViewModel", "Error: Usuario no autenticado.")
                return@launch
            }
            val newBathroom = Bathroom(name = name, description = description, lat = lat, lng = lng, rating = rating, comfort = comfort, ownerGoogleId = userId)
            repository.addBathroom(newBathroom) { success ->
                Log.d("MainViewModel", if (success) "Baño añadido." else "Fallo al añadir baño.")
            }
        }
    }

    // --- NUEVA FUNCIÓN PARA ACTUALIZAR EN VIEWMODEL ---
    fun updateBathroom(bathroom: Bathroom) {
        viewModelScope.launch {
            repository.updateBathroom(bathroom) { success ->
                Log.d("MainViewModel", if (success) "Baño actualizado." else "Fallo al actualizar baño.")
            }
        }
    }

    // --- NUEVA FUNCIÓN PARA ELIMINAR EN VIEWMODEL ---
    fun deleteBathroom(bathroomId: String) {
        viewModelScope.launch {
            repository.deleteBathroom(bathroomId) { success ->
                Log.d("MainViewModel", if (success) "Baño eliminado." else "Fallo al eliminar baño.")
            }
        }
    }
}
