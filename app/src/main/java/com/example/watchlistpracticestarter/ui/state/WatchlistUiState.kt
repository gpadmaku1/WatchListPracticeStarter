package com.example.watchlistpracticestarter.ui.state

import com.example.watchlistpracticestarter.data.model.Asset

sealed interface WatchlistUiState {
    data object Loading : WatchlistUiState
    data class Error(val message: String) : WatchlistUiState
    data class Success(val assets: List<Asset>) : WatchlistUiState
}