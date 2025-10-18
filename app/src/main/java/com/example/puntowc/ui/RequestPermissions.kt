package com.example.puntowc.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.accompanist.permissions.*

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun RequestLocationAndSensorsContent(onPermissionsGranted: @Composable () -> Unit) {
    val locationPermissionState =
        rememberPermissionState(android.Manifest.permission.ACCESS_FINE_LOCATION)

    if (locationPermissionState.status.isGranted) {  // CORREGIDO
        onPermissionsGranted()
    } else {
        LaunchedEffect(Unit) {
            locationPermissionState.launchPermissionRequest()
        }
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text("Esperando permisos...")
        }
    }
}
