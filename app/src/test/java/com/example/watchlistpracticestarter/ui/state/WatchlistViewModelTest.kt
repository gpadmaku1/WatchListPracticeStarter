package com.example.watchlistpracticestarter.ui.state

import com.example.watchlistpracticestarter.data.model.Asset
import com.example.watchlistpracticestarter.data.repository.AssetRepository
import com.example.watchlistpracticestarter.data.repository.RepositoryException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import kotlin.time.Duration.Companion.milliseconds

class TestAssetRepository(
    private val failSetFavorite: Boolean = false
) : AssetRepository {
    override suspend fun getAssets(): List<Asset> = listOf(
        Asset("btc", "Bitcoin", "BTC", BigDecimal("97432.18")),
        Asset("eth", "Ethereum", "ETH", BigDecimal("3621.55")),
    )

    override suspend fun setFavorite(id: String, isFavorite: Boolean) {
        delay(100.milliseconds)
        if (failSetFavorite) throw RepositoryException("Couldn't update favorite.")
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class WatchlistViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `assets load on init`() = runTest(dispatcher) {
        val viewModel = WatchlistViewModel(TestAssetRepository())
        // Run everything and fast-forward the clock till nothing is left to do
        // This lets the init { loadAssets() } coroutine finish
        advanceUntilIdle()

        val content = viewModel.uiState.value.content
        assertTrue(content is WatchlistContent.Success)
    }

    @Test
    fun `favorite rolls back and shows message when setFavorite fails`() = runTest(dispatcher) {
        //Arrange
        val viewModel = WatchlistViewModel(TestAssetRepository(failSetFavorite = true))
        advanceUntilIdle()
        assertFalse(viewModel.isFavorite("btc"))

        //Act
        viewModel.onFavoriteClick("btc")
        //We runCurrent and not advanceUntilIdle() because that would move the clock through 100ms
        //delay, so request would fail and roll back before you could check the optimistic state.
        runCurrent()

        //Assert: optimistic update
        assertTrue(viewModel.isFavorite("btc"))

        //Let the request fail
        advanceUntilIdle()

        //Assert: rollback + message
        assertFalse(viewModel.isFavorite("btc"))
        assertEquals("Couldn't update favorite.", viewModel.uiState.value.message)
    }

    @Test
    fun `favorite stays on when setFavorite succeeds`() = runTest(dispatcher) {
        //Arrange
        val viewModel = WatchlistViewModel(TestAssetRepository(failSetFavorite = false))
        advanceUntilIdle()
        assertFalse(viewModel.isFavorite("eth"))

        //Act
        viewModel.onFavoriteClick("eth")
        advanceUntilIdle()

        //Assert: successful
        assertTrue(viewModel.isFavorite("eth"))
        assertNull(viewModel.uiState.value.message)
    }

    private fun WatchlistViewModel.assets(): List<Asset> =
        (uiState.value.content as WatchlistContent.Success).assets

    private fun WatchlistViewModel.isFavorite(id: String): Boolean =
        assets().first { it.id == id }.isFavorite
}