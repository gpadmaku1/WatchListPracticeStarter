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
import kotlinx.coroutines.flow.update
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
    private val pendingFavorites = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    private val message = MutableStateFlow<String?>(null)

    val uiState: StateFlow<WatchlistUiState> = combine(
        loadState, query, debouncedQuery, pendingFavorites, message
    ) { load, currentQuery, searchTerm, pending, currentMessage ->
        WatchlistUiState(
            query = currentQuery,
            content = load.toWatchlistContent(searchTerm.trim(), pending),
            message = currentMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = WatchlistUiState()
    )

    private var loadJob: Job? = null
    private val favoriteJobs = mutableMapOf<String, Job>()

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
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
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

    fun onFavoriteClick(id: String) {
        val loaded = loadState.value as? LoadState.Loaded ?: return
        val confirmed = loaded.allAssets.firstOrNull { it.id == id }?.isFavorite ?: return
        val desired = !(pendingFavorites.value[id] ?: confirmed)
        pendingFavorites.update { it + (id to desired) }
        favoriteJobs[id]?.cancel()
        favoriteJobs[id] = viewModelScope.launch {
            try {
                watchListRepository.setFavorite(id, isFavorite = desired)
                loadState.update { state->
                    if (state is LoadState.Loaded) {
                        state.copy(allAssets = state.allAssets.map {
                            if (it.id == id) it.copy(isFavorite = desired) else it
                        })
                    } else state
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message.value = "Couldn't update favorite."
                e.printStackTrace()
            }
            pendingFavorites.update { it - id }
            favoriteJobs.remove(id)
        }
    }

    fun onMessageShown() {
        message.value = null
    }

    private fun LoadState.toWatchlistContent(term: String, pending: Map<String, Boolean>): WatchlistContent = when(this) {
        LoadState.Loading -> WatchlistContent.Loading
        is LoadState.Error -> WatchlistContent.Error(message)
        is LoadState.Loaded -> WatchlistContent.Success(
            assets = allAssets
                .map { asset ->
                    val currentVal = pending[asset.id]
                    if (currentVal != null) asset.copy(isFavorite = currentVal) else asset
                }
                .filter { it.matches(term)},
            searchTerm = term
        )
    }
}

private fun Asset.matches(searchTerm: String): Boolean = searchTerm.isEmpty() ||
        name.contains(searchTerm, ignoreCase = true) ||
        symbol.contains(searchTerm, ignoreCase = true)