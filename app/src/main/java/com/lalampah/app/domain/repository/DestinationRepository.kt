package com.lalampah.app.domain.repository

import com.lalampah.app.domain.model.Destination
import kotlinx.coroutines.flow.Flow

interface DestinationRepository {
    fun getDestinations(): Flow<List<Destination>>
    fun getDestinationById(id: String): Flow<Destination?>
    suspend fun toggleFavorite(id: String)
}
