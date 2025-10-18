package com.example.puntowc.ui

import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.puntowc.R
import com.example.puntowc.model.Bathroom
import com.example.puntowc.viewmodel.MainViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.ItemizedIconOverlay
import org.osmdroid.views.overlay.Overlay
import org.osmdroid.views.overlay.OverlayItem
import org.osmdroid.views.overlay.compass.CompassOverlay
import org.osmdroid.views.overlay.compass.InternalCompassOrientationProvider
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun MapScreen(navController: NavController, viewModel: MainViewModel = viewModel()) {
    val permissionsState = rememberMultiplePermissionsState(
        permissions = listOf(
            android.Manifest.permission.ACCESS_FINE_LOCATION,
            android.Manifest.permission.BODY_SENSORS
        )
    )
    val bathrooms by viewModel.bathrooms.collectAsState()

    if (permissionsState.allPermissionsGranted) {
        MapContent(bathrooms = bathrooms, viewModel = viewModel)
    } else {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Necesitamos permisos de ubicación y sensores para una mejor experiencia.")
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = { permissionsState.launchMultiplePermissionRequest() }) {
                Text("Conceder Permisos")
            }
        }
    }
}

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun MapContent(bathrooms: List<Bathroom>, viewModel: MainViewModel) {
    val context = LocalContext.current
    val mapView = rememberMapViewWithLifecycle()

    var showAddDialog by remember { mutableStateOf(false) }
    var newPointGeoPoint by remember { mutableStateOf<GeoPoint?>(null) }
    var selectedBathroom by remember { mutableStateOf<Bathroom?>(null) }

    LaunchedEffect(mapView) {
        val myLocationOverlay = MyLocationNewOverlay(GpsMyLocationProvider(context), mapView).apply {
            val originalBitmap = ContextCompat.getDrawable(context, R.drawable.ic_navigation_arrow)?.toBitmap()
            if (originalBitmap != null) {
                val desiredSize = 84
                val scaledBitmap = Bitmap.createScaledBitmap(originalBitmap, desiredSize, desiredSize, true)
                setPersonIcon(scaledBitmap)
                setPersonHotspot(scaledBitmap.width / 2f, scaledBitmap.height.toFloat())
            }
            enableMyLocation()
            enableFollowLocation()
            runOnFirstFix {
                Handler(Looper.getMainLooper()).post {
                    mapView.controller.animateTo(myLocation, 17.5, 1500L)
                }
            }
        }
        val compassOverlay = CompassOverlay(context, InternalCompassOrientationProvider(context), mapView).apply {
            enableCompass()
        }
        mapView.overlays.add(myLocationOverlay)
        mapView.overlays.add(compassOverlay)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = {
                val longPressHandler = Handler(Looper.getMainLooper())
                val longPressRunnable = Runnable {
                    val event = mapView.tag as? MotionEvent
                    if (event != null) {
                        val geoPoint = mapView.projection.fromPixels(event.x.toInt(), event.y.toInt()) as GeoPoint
                        newPointGeoPoint = geoPoint
                        showAddDialog = true
                    }
                }

                val touchOverlay = object : Overlay() {
                    override fun onTouchEvent(event: MotionEvent, mapView: MapView): Boolean {
                        mapView.tag = event
                        when (event.action) {
                            MotionEvent.ACTION_DOWN -> {
                                // ▼▼▼ ¡AQUÍ ESTÁ LA MODIFICACIÓN! ▼▼▼
                                // Cambiamos 3000 (3 segundos) por 1500 (1.5 segundos)
                                longPressHandler.postDelayed(longPressRunnable, 1500)
                                // ▲▲▲ ¡FIN DE LA MODIFICACIÓN! ▲▲▲
                            }
                            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                longPressHandler.removeCallbacks(longPressRunnable)
                            }
                        }
                        return super.onTouchEvent(event, mapView)
                    }
                }
                mapView.overlays.add(0, touchOverlay)
                mapView
            },
            update = { view ->
                view.overlays.removeAll { it is ItemizedIconOverlay<*> }
                if (bathrooms.isNotEmpty()) {
                    val overlayItems = bathrooms.map { bathroom ->
                        val point = GeoPoint(bathroom.lat, bathroom.lng)
                        val item = OverlayItem(bathroom.name, bathroom.description, point)
                        val markerDrawable = ContextCompat.getDrawable(context, R.drawable.ic_marker_default)?.mutate()?.apply {
                            val sizeMultiplier = 2.0
                            val newWidth = (intrinsicWidth * sizeMultiplier).toInt()
                            val newHeight = (intrinsicHeight * sizeMultiplier).toInt()
                            setBounds(0, 0, newWidth, newHeight)
                        }
                        item.setMarker(markerDrawable)
                        item
                    }
                    val bathroomOverlay = ItemizedIconOverlay(
                        overlayItems,
                        object : ItemizedIconOverlay.OnItemGestureListener<OverlayItem> {
                            override fun onItemSingleTapUp(index: Int, item: OverlayItem?): Boolean {
                                selectedBathroom = bathrooms[index]
                                return true
                            }
                            override fun onItemLongPress(index: Int, item: OverlayItem?): Boolean = false
                        },
                        context
                    )
                    view.overlays.add(bathroomOverlay)
                }
                view.invalidate()
            }
        )
    }

    // El resto del archivo es idéntico
    if (showAddDialog && newPointGeoPoint != null) {
        AddBathroomDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, description, rating, comfort ->
                viewModel.addNewBathroom(name, description, newPointGeoPoint!!.latitude, newPointGeoPoint!!.longitude, rating, comfort)
                showAddDialog = false
            }
        )
    }

    if (selectedBathroom != null) {
        BathroomDetailDialog(
            bathroom = selectedBathroom!!,
            viewModel = viewModel,
            onDismiss = { selectedBathroom = null }
        )
    }
}


// ... (El resto de los diálogos y funciones helpers permanecen sin cambios)
@OptIn(ExperimentalMaterialApi::class)
@Composable
fun BathroomDetailDialog(bathroom: Bathroom, viewModel: MainViewModel, onDismiss: () -> Unit) {
    var isEditing by remember { mutableStateOf(false) }
    var showConfirmDeleteDialog by remember { mutableStateOf(false) }
    val isOwner = viewModel.isUserOwner(bathroom)
    var name by remember { mutableStateOf(bathroom.name) }
    var description by remember { mutableStateOf(bathroom.description ?: "") }
    var rating by remember { mutableStateOf(bathroom.rating.toInt()) }
    val comfortOptions = listOf("Ninguna", "Confort", "Jabón", "Ambas")
    var selectedComfort by remember { mutableStateOf(bathroom.comfort) }
    var comfortExpanded by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                if (!isEditing) {
                    Text(bathroom.name, style = MaterialTheme.typography.h5, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(bathroom.description ?: "Sin descripción.", style = MaterialTheme.typography.body1)
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Star, contentDescription = "Rating", tint = Color(0xFFFFD700))
                        Text(" ${bathroom.rating.toInt()} / 5", style = MaterialTheme.typography.body2)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Comodidades: ${bathroom.comfort}", style = MaterialTheme.typography.body2)
                    Spacer(modifier = Modifier.height(24.dp))
                    if (isOwner) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { showConfirmDeleteDialog = true }) { Text("ELIMINAR") }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(onClick = { isEditing = true }) { Text("MODIFICAR") }
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = onDismiss) { Text("CERRAR") }
                        }
                    }
                } else {
                    Text("Editando Baño", style = MaterialTheme.typography.h6)
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre del lugar") })
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Descripción") })
                    Text("Calificación")
                    Row { (1..5).forEach { index -> IconButton(onClick = { rating = index }) { Icon(Icons.Filled.Star, "Star", tint = if (index <= rating) Color(0xFFFFD700) else Color.Gray) } } }
                    Text("Comodidades")
                    ExposedDropdownMenuBox(expanded = comfortExpanded, onExpandedChange = { comfortExpanded = !comfortExpanded }) {
                        OutlinedTextField(value = selectedComfort, onValueChange = {}, readOnly = true, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = comfortExpanded) })
                        ExposedDropdownMenu(expanded = comfortExpanded, onDismissRequest = { comfortExpanded = false }) {
                            comfortOptions.forEach { option -> DropdownMenuItem(onClick = { selectedComfort = option; comfortExpanded = false }) { Text(option) } }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { isEditing = false }) { Text("CANCELAR") }
                        Button(onClick = {
                            val updatedBathroom = bathroom.copy(name = name, description = description, rating = rating.toDouble(), comfort = selectedComfort)
                            viewModel.updateBathroom(updatedBathroom)
                            onDismiss()
                        }) { Text("GUARDAR") }
                    }
                }
            }
        }
    }

    if (showConfirmDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDeleteDialog = false },
            title = { Text("Confirmar Eliminación") },
            text = { Text("¿Estás seguro de que quieres eliminar este punto? Esta acción no se puede deshacer.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteBathroom(bathroom.id)
                        showConfirmDeleteDialog = false
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(backgroundColor = MaterialTheme.colors.error)
                ) { Text("ELIMINAR", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDeleteDialog = false }) { Text("CANCELAR") }
            }
        )
    }
}

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun AddBathroomDialog(onDismiss: () -> Unit, onSave: (String, String, Double, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var rating by remember { mutableStateOf(0) }
    val comfortOptions = listOf("Ninguna", "Confort", "Jabón", "Ambas")
    var selectedComfort by remember { mutableStateOf(comfortOptions[0]) }
    var comfortExpanded by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Añadir Nuevo Baño", style = MaterialTheme.typography.h6, modifier = Modifier.align(Alignment.CenterHorizontally))
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre del lugar") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Descripción") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(16.dp))
                Text("Calificación", modifier = Modifier.align(Alignment.CenterHorizontally))
                Row(modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    (1..5).forEach { index -> IconButton(onClick = { rating = index }) { Icon(Icons.Filled.Star, "Star", tint = if (index <= rating) Color(0xFFFFD700) else Color.Gray) } }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text("Comodidades")
                ExposedDropdownMenuBox(expanded = comfortExpanded, onExpandedChange = { comfortExpanded = !comfortExpanded }) {
                    OutlinedTextField(value = selectedComfort, onValueChange = {}, readOnly = true, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = comfortExpanded) }, modifier = Modifier.fillMaxWidth())
                    ExposedDropdownMenu(expanded = comfortExpanded, onDismissRequest = { comfortExpanded = false }) {
                        comfortOptions.forEach { option -> DropdownMenuItem(onClick = { selectedComfort = option; comfortExpanded = false }) { Text(option) } }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("CANCELAR") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = { onSave(name, description, rating.toDouble(), selectedComfort) }, enabled = name.isNotBlank()) { Text("GUARDAR") }
                }
            }
        }
    }
}

@Composable
fun rememberMapViewWithLifecycle(): MapView {
    val context = LocalContext.current
    val osmConfig = Configuration.getInstance()
    osmConfig.load(context, context.getSharedPreferences("osmdroid", Context.MODE_PRIVATE))
    osmConfig.userAgentValue = context.packageName
    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
        }
    }
    val lifecycleObserver = rememberMapLifecycleObserver(mapView)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        lifecycle.addObserver(lifecycleObserver)
        onDispose { lifecycle.removeObserver(lifecycleObserver) }
    }
    return mapView
}

@Composable
fun rememberMapLifecycleObserver(mapView: MapView): LifecycleEventObserver =
    remember(mapView) {
        LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> {}
            }
        }
    }
