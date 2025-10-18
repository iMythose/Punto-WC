package com.example.puntowc.model

data class Bathroom(
    val id: String = "",
    val name: String = "",
    val description: String? = null,
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    // La calificación ahora es Double para promedios futuros
    val rating: Double = 0.0,
    // El confort ahora es un String para las nuevas opciones
    val comfort: String = "Ninguna",
    val ownerGoogleId: String? = null
)


