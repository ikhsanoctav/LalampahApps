package com.lalampah.app.domain.model

data class Destination(
    val id: String,
    val name: String,
    val location: String,
    val rating: Double,
    val reviewCount: Int,
    val price: String,
    val category: String,
    val imageUrl: String,
    val description: String,
    val isFavorite: Boolean = false
)
