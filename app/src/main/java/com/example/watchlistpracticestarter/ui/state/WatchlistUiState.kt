package com.example.watchlistpracticestarter.ui.state

import com.example.watchlistpracticestarter.data.model.Asset

sealed interface WatchlistContent {
    data object Loading : WatchlistContent
    data class Error(val message: String) : WatchlistContent
    data class Success(val assets: List<Asset>, val searchTerm: String) : WatchlistContent
}

data class WatchlistUiState(
    val query: String = "",
    val content: WatchlistContent = WatchlistContent.Loading,
    val message: String? = null
)