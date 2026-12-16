package com.lalampah.app.domain.usecase

import com.lalampah.app.domain.model.Destination
import com.lalampah.app.domain.repository.DestinationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GetDestinationsUseCase(
    private val repository: DestinationRepository
) {
    operator fun invoke(category: String? = null, searchQuery: String = ""): Flow<List<Destination>> {
        return repository.getDestinations().map { list ->
            list.filter { item ->
                val matchesCategory = category.isNullOrBlank() || category == "Semua" || item.category.equals(category, ignoreCase = true)
                val matchesQuery = searchQuery.isBlank() ||
                        item.name.contains(searchQuery, ignoreCase = true) ||
                        item.location.contains(searchQuery, ignoreCase = true)
                matchesCategory && matchesQuery
            }
        }
    }
}
