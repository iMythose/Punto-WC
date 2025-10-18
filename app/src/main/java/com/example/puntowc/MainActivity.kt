package com.example.puntowc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.puntowc.ui.theme.PuntoWCTheme // Asegúrate de tener tu tema aquí

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PuntoWCTheme {
                PuntoWcApp()
            }
        }
    }
}

