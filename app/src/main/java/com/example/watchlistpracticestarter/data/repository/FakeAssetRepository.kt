package com.example.watchlistpracticestarter.data.repository

import com.example.watchlistpracticestarter.data.model.Asset
import kotlinx.coroutines.delay
import java.math.BigDecimal
import kotlin.random.Random

/**
 * Simulates a flaky network. Don't change this class. Treat it like
 * the starter project's code that you didn't write.
 */
class FakeAssetRepository(
    private val failureRate: Double = 0.3,
    private val random: Random = Random.Default,
) : AssetRepository {

    private val favorites = mutableSetOf<String>()

    private val seed = listOf(
        Asset("btc", "Bitcoin", "BTC", BigDecimal("97432.18")),
        Asset("eth", "Ethereum", "ETH", BigDecimal("3621.55")),
        Asset("sol", "Solana", "SOL", BigDecimal("214.07")),
        Asset("usdc", "USD Coin", "USDC", BigDecimal("1.00")),
        Asset("ada", "Cardano", "ADA", BigDecimal("0.9812")),
        Asset("doge", "Dogecoin", "DOGE", BigDecimal("0.3874")),
        Asset("link", "Chainlink", "LINK", BigDecimal("24.66")),
        Asset("avax", "Avalanche", "AVAX", BigDecimal("41.29")),
        Asset("dot", "Polkadot", "DOT", BigDecimal("8.47")),
        Asset("ltc", "Litecoin", "LTC", BigDecimal("118.90")),
    )

    override suspend fun getAssets(): List<Asset> {
        delay(random.nextLong(600, 1500))
        if (random.nextDouble() < failureRate) {
            throw RepositoryException("Couldn't load assets. Check your connection.")
        }
        return seed.map { it.copy(isFavorite = it.id in favorites) }
    }

    override suspend fun setFavorite(id: String, isFavorite: Boolean) {
        delay(random.nextLong(300, 900))
        if (random.nextDouble() < failureRate) {
            throw RepositoryException("Couldn't update favorite.")
        }
        if (isFavorite) favorites += id else favorites -= id
    }
}