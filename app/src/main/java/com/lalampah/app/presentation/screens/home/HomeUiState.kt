package com.lalampah.app.presentation.screens.home

import com.lalampah.app.domain.model.Destination

data class HomeUiState(
    val destinations: List<Destination> = emptyList(),
    val categories: List<String> = listOf("Semua", "Gunung", "Pantai", "Danau", "Budaya"),
    val selectedCategory: String = "Semua",
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)
