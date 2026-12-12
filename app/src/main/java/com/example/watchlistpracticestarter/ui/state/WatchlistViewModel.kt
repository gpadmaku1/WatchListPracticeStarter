package com.example.watchlistpracticestarter.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.watchlistpracticestarter.data.repository.AssetRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class WatchlistViewModel(private val watchListRepository: AssetRepository) : ViewModel() {
    private val _watchListUiState: MutableStateFlow<WatchlistUiState> = MutableStateFlow(
        WatchlistUiState.Loading
    )
    val watchListUiState = _watchListUiState.asStateFlow()

    private var job: Job? = null

    init {
        loadAssets()
    }

    private fun loadAssets() {
        _watchListUiState.value = WatchlistUiState.Loading
        //If user taps retry it cancels the existing job if there is one.
        job?.cancel()
        job = viewModelScope.launch {
            try {
                _watchListUiState.value = WatchlistUiState.Success(
                    assets = watchListRepository.getAssets()
                )
            } catch (e: CancellationException) {
                //So we don't swallow coroutine cancellation
                throw e
            } catch (e: Exception) {
                _watchListUiState.value = WatchlistUiState.Error(
                    "Couldn't load assets. Check your connection"
                )
            }
        }
    }

    fun retry() {
        loadAssets()
    }
}