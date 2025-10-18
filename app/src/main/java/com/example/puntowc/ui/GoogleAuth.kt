package com.example.puntowc.ui

import android.app.Activity
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.Button
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.example.puntowc.R
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun GoogleSignInButton(
    onSuccess: () -> Unit,
    onError: (String) -> Unit // Añadimos un callback para errores
) {
    val context = LocalContext.current
    // Obtenemos el cliente de Google una sola vez
    val googleSignInClient = getGoogleSignInClient(context as Activity)
    val coroutineScope = rememberCoroutineScope()

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        // No bloqueamos el hilo principal, usamos una corrutina
        coroutineScope.launch {
            try {
                if (result.resultCode == Activity.RESULT_OK) {
                    val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
                    val account = task.getResult(ApiException::class.java)!! // Esto lanza excepción si falla

                    val credential = GoogleAuthProvider.getCredential(account.idToken!!, null)
                    FirebaseAuth.getInstance().signInWithCredential(credential).await() // Usamos await para estilo síncrono

                    // Si todo va bien, llamamos a onSuccess
                    onSuccess()
                } else {
                    // El usuario canceló o hubo otro problema
                    onError("El inicio de sesión fue cancelado.")
                }
            } catch (e: ApiException) {
                // El error que tenías (ApiException: 10) se capturaría aquí
                Log.e("GoogleSignIn", "Error de API de Google: ${e.statusCode} - ${e.message}")
                onError("Error al iniciar sesión con Google. Código: ${e.statusCode}")
            } catch (e: Exception) {
                // Otros errores inesperados
                Log.e("GoogleSignIn", "Error inesperado: ${e.message}")
                onError("Ocurrió un error inesperado.")
            }
        }
    }

    Button(onClick = {
        // Lanzamos el intent de inicio de sesión
        launcher.launch(googleSignInClient.signInIntent)
    }) {
        Text("Iniciar sesión con Google")
    }
}

// Función helper para no recrear el cliente en cada recomposición
private fun getGoogleSignInClient(activity: Activity): GoogleSignInClient {
    val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
        // ¡LA CORRECCIÓN MÁS IMPORTANTE!
        .requestIdToken("111106908187-7chu2o3cav3umbfgqj70s2f6vudivh6j.apps.googleusercontent.com")
        .requestEmail()
        .build()
    return GoogleSignIn.getClient(activity, gso)
}
