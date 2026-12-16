package com.lalampah.app.domain.usecase

import com.lalampah.app.domain.repository.DestinationRepository

class ToggleFavoriteUseCase(
    private val repository: DestinationRepository
) {
    suspend operator fun invoke(id: String) {
        repository.toggleFavorite(id)
    }
}
