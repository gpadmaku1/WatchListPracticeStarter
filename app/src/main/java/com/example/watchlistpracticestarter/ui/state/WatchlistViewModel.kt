package com.example.watchlistpracticestarter.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.watchlistpracticestarter.data.model.Asset
import com.example.watchlistpracticestarter.data.repository.AssetRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
class WatchlistViewModel(private val watchListRepository: AssetRepository) : ViewModel() {
    // private model of what the repository returned. The UI never sees this.
    private sealed interface LoadState {
        data object Loading : LoadState
        data class Error(val message: String) : LoadState
        data class Loaded(val allAssets: List<Asset>) : LoadState
    }

    private val loadState = MutableStateFlow<LoadState>(
        LoadState.Loading
    )
    private val query = MutableStateFlow("")
    private val debouncedQuery = query.debounce {
        if (it.isBlank()) 0L else 300L
    }

    val uiState: StateFlow<WatchlistUiState> = combine(
        loadState, query, debouncedQuery
    ) { load, currentQuery, searchTerm ->
        WatchlistUiState(
            query = currentQuery,
            content = load.toWatchlistContent(searchTerm.trim())
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = WatchlistUiState()
    )

    private var job: Job? = null

    init {
        loadAssets()
    }

    fun onQueryChange(newQuery: String) {
        query.value = newQuery
    }

    fun retry() {
        loadAssets()
    }

    private fun loadAssets() {
        loadState.value = LoadState.Loading
        job?.cancel()
        job = viewModelScope.launch {
            try {
                loadState.value = LoadState.Loaded(allAssets = watchListRepository.getAssets())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
                loadState.value = LoadState.Error("Couldn't load assets. Check your connection")
            }
        }
    }

    private fun LoadState.toWatchlistContent(term: String): WatchlistContent = when(this) {
        LoadState.Loading -> WatchlistContent.Loading
        is LoadState.Error -> WatchlistContent.Error(message)
        is LoadState.Loaded -> WatchlistContent.Success(
            assets = allAssets.filter { it.matches(term)},
            searchTerm = term
        )
    }
}

private fun Asset.matches(searchTerm: String): Boolean = searchTerm.isEmpty() ||
        name.contains(searchTerm, ignoreCase = true) ||
        symbol.contains(searchTerm, ignoreCase = true)