package com.lalampah.app.data.repository

import com.lalampah.app.domain.model.Destination
import com.lalampah.app.domain.repository.DestinationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

class DestinationRepositoryImpl : DestinationRepository {

    private val initialDestinations = listOf(
        Destination(
            id = "1",
            name = "Gunung Bromo",
            location = "Jawa Timur, Indonesia",
            rating = 4.9,
            reviewCount = 1420,
            price = "Rp 250.000",
            category = "Gunung",
            imageUrl = "https://images.unsplash.com/photo-1588668214407-6ea9a6d8c272?auto=format&fit=crop&w=800&q=80",
            description = "Nikmati pemandangan matahari terbit spektakuler di atas lautan pasir dan kawah aktif Gunung Bromo yang mempesona.",
            isFavorite = true
        ),
        Destination(
            id = "2",
            name = "Raja Ampat",
            location = "Papua Barat, Indonesia",
            rating = 5.0,
            reviewCount = 980,
            price = "Rp 3.500.000",
            category = "Pantai",
            imageUrl = "https://images.unsplash.com/photo-1516690561799-46d8f74f9abf?auto=format&fit=crop&w=800&q=80",
            description = "Surga bawah laut dunia dengan pulau-pulau karang hijau toska yang eksotis dan terumbu karang terkaya di bumi.",
            isFavorite = false
        ),
        Destination(
            id = "3",
            name = "Kawah Putih Ciwidey",
            location = "Bandung, Jawa Barat",
            rating = 4.7,
            reviewCount = 820,
            price = "Rp 50.000",
            category = "Danau",
            imageUrl = "https://images.unsplash.com/photo-1596401057633-54a8fe8ef647?auto=format&fit=crop&w=800&q=80",
            description = "Danau kawah vulkanik berwarna kehijauan dengan hawa sejuk pegunungan khas Bandung Selatan yang memikat.",
            isFavorite = false
        ),
        Destination(
            id = "4",
            name = "Nusa Penida & Kelingking Beach",
            location = "Bali, Indonesia",
            rating = 4.8,
            reviewCount = 2300,
            price = "Rp 150.000",
            category = "Pantai",
            imageUrl = "https://images.unsplash.com/photo-1537996194471-e657df975ab4?auto=format&fit=crop&w=800&q=80",
            description = "Tebing ikonik berbentuk T-Rex dengan gradasi air laut biru jernih yang memukau para pelancong dunia.",
            isFavorite = true
        ),
        Destination(
            id = "5",
            name = "Candi Borobudur",
            location = "Magelang, Jawa Tengah",
            rating = 4.9,
            reviewCount = 3100,
            price = "Rp 50.000",
            category = "Budaya",
            imageUrl = "https://images.unsplash.com/photo-1596422846543-75c6fc197f07?auto=format&fit=crop&w=800&q=80",
            description = "Candi Buddha terbesar di dunia yang merupakan mahakarya arsitektur kuno dan situs warisan dunia UNESCO.",
            isFavorite = false
        )
    )

    private val destinationsFlow = MutableStateFlow(initialDestinations)

    override fun getDestinations(): Flow<List<Destination>> = destinationsFlow.asStateFlow()

    override fun getDestinationById(id: String): Flow<Destination?> {
        return destinationsFlow.map { list -> list.find { it.id == id } }
    }

    override suspend fun toggleFavorite(id: String) {
        val updated = destinationsFlow.value.map { item ->
            if (item.id == id) item.copy(isFavorite = !item.isFavorite) else item
        }
        destinationsFlow.value = updated
    }
}
