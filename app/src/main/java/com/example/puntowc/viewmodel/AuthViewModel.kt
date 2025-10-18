package com.example.puntowc.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class AuthViewModel : ViewModel() {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()

    fun isUserAuthenticated(): Boolean {
        return auth.currentUser != null
    }

    fun signInWithGoogle(
        credential: AuthCredential,
        onResult: (Boolean) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                auth.signInWithCredential(credential)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            Log.d("AuthViewModel", "signInWithGoogle: success")
                            onResult(true)
                        } else {
                            Log.w("AuthViewModel", "signInWithGoogle: failure", task.exception)
                            onError(task.exception?.message ?: "Error desconocido al iniciar sesión")
                        }
                    }
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Exception during sign-in", e)
                onError(e.message ?: "Ocurrió una excepción")
            }
        }
    }
}
