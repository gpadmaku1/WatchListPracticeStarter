package com.example.watchlistpracticestarter.data.repository

import com.example.watchlistpracticestarter.data.model.Asset

interface AssetRepository {
    suspend fun getAssets(): List<Asset>
    suspend fun setFavorite(id: String, isFavorite: Boolean)
}

class RepositoryException(message: String) : Exception(message)