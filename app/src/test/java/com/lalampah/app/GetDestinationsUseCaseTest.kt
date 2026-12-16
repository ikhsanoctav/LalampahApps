package com.lalampah.app

import com.lalampah.app.data.repository.DestinationRepositoryImpl
import com.lalampah.app.domain.usecase.GetDestinationsUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GetDestinationsUseCaseTest {

    private lateinit var repository: DestinationRepositoryImpl
    private lateinit var getDestinationsUseCase: GetDestinationsUseCase

    @Before
    fun setUp() {
        repository = DestinationRepositoryImpl()
        getDestinationsUseCase = GetDestinationsUseCase(repository)
    }

    @Test
    fun getDestinations_returnsAllItemsWhenCategoryIsSemua() = runBlocking {
        val result = getDestinationsUseCase(category = "Semua").first()
        assertTrue(result.isNotEmpty())
        assertEquals(5, result.size)
    }

    @Test
    fun getDestinations_filtersCorrectlyByCategory() = runBlocking {
        val result = getDestinationsUseCase(category = "Gunung").first()
        assertEquals(1, result.size)
        assertEquals("Gunung Bromo", result.first().name)
    }

    @Test
    fun getDestinations_filtersCorrectlyBySearchQuery() = runBlocking {
        val result = getDestinationsUseCase(searchQuery = "Bali").first()
        assertEquals(1, result.size)
        assertTrue(result.first().location.contains("Bali"))
    }
}
