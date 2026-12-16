package com.lalampah.app.presentation.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lalampah.app.domain.repository.DestinationRepository
import com.lalampah.app.domain.usecase.GetDestinationsUseCase
import com.lalampah.app.domain.usecase.ToggleFavoriteUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeViewModel(
    private val getDestinationsUseCase: GetDestinationsUseCase,
    private val toggleFavoriteUseCase: ToggleFavoriteUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState(isLoading = true))
    val uiState = _uiState.asStateFlow()

    init {
        loadDestinations()
    }

    fun onCategorySelected(category: String) {
        _uiState.update { it.copy(selectedCategory = category) }
        loadDestinations()
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        loadDestinations()
    }

    fun onToggleFavorite(id: String) {
        viewModelScope.launch {
            toggleFavoriteUseCase(id)
        }
    }

    private fun loadDestinations() {
        viewModelScope.launch {
            val currentState = _uiState.value
            getDestinationsUseCase(
                category = currentState.selectedCategory,
                searchQuery = currentState.searchQuery
            ).collectLatest { list ->
                _uiState.update { it.copy(destinations = list, isLoading = false) }
            }
        }
    }

    companion object {
        fun provideFactory(repository: DestinationRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val getDestinations = GetDestinationsUseCase(repository)
                    val toggleFavorite = ToggleFavoriteUseCase(repository)
                    return HomeViewModel(getDestinations, toggleFavorite) as T
                }
            }
    }
}
