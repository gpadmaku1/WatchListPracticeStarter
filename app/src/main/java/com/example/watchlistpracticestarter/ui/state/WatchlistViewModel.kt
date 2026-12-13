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

    /**
     * Optimistically toggles an asset's favorite flag and syncs the change to the repository.
     *
     * There are two sources of truth for "is this asset a favorite?":
     *  - Confirmed: the value stored in [loadState]. It changes only after the repository says the
     *    write succeeded.
     *  - Pending: an override in [pendingFavorites], keyed by asset id. It exists only while a
     *    request is in flight. [toWatchlistContent] lays these overrides on top of the confirmed
     *    list, so the UI shows the user's tap immediately (the "optimistic" part).
     *
     * Outcomes:
     *  - Success: copy the new value into the confirmed list, then drop the override.
     *  - Failure: drop the override without touching the confirmed list. The UI falls back to the
     *    old value (the rollback) and a Snackbar message is shown.
     *  - Another tap on the same asset while a request is in flight: cancel the old request and
     *    start a new one, so the user's last tap wins.
     */
    fun onFavoriteClick(assetId: String) {
        // Favorites can only be toggled once the list has loaded; ignore taps otherwise.
        val loadedState = loadState.value as? LoadState.Loaded ?: return

        // Last value the repository confirmed. Return if the asset no longer exists.
        val confirmedIsFavorite =
            loadedState.allAssets.firstOrNull { asset -> asset.id == assetId }?.isFavorite ?: return

        // Toggle what the user currently SEES, not the confirmed value. During a rapid double tap
        // the first tap's override is still pending, so we flip that one. Flipping the confirmed
        // value would make the second tap set the same value again instead of undoing the first.
        val currentlyShownIsFavorite = pendingFavorites.value[assetId] ?: confirmedIsFavorite
        val requestedIsFavorite = !currentlyShownIsFavorite

        // Optimistic update: the UI shows the new value right away.
        pendingFavorites.update { overrides -> overrides + (assetId to requestedIsFavorite) }

        // Only the latest tap per asset matters, so cancel any request still in flight for this
        // asset. Other assets have their own jobs and are unaffected.
        // Note: cancelling stops us from handling the old result. It can't un-send a request that
        // already reached the server.
        favoriteJobs[assetId]?.cancel()

        favoriteJobs[assetId] = viewModelScope.launch {
            try {
                watchListRepository.setFavorite(assetId, isFavorite = requestedIsFavorite)

                // Success: write the new value into the confirmed list. Re-check the type, because
                // a retry() during the request could have moved loadState back to Loading.
                loadState.update { latestLoadState ->
                    if (latestLoadState is LoadState.Loaded) {
                        latestLoadState.copy(allAssets = latestLoadState.allAssets.map { asset ->
                            if (asset.id == assetId) asset.copy(isFavorite = requestedIsFavorite) else asset
                        })
                    } else latestLoadState
                }
            } catch (e: CancellationException) {
                // A newer tap cancelled this job, or the ViewModel was cleared. Rethrow so that
                // cancellation keeps propagating. Never swallow it.
                // Rethrowing also skips the cleanup below. That matters: the newer job now owns
                // this asset's pending override, and we must not delete it from under it.
                throw e
            } catch (e: Exception) {
                // Failure: leave the confirmed list as it is. Removing the override below rolls
                // the UI back to the confirmed value.
                message.value = "Couldn't update favorite."
                e.printStackTrace()
            }

            // Reached only if this job was NOT cancelled, i.e. it's still the latest job for this
            // asset. Clearing the override makes the UI show the confirmed value again: the new
            // value on success, the old value on failure (the rollback).
            // On success the confirmed list was updated above, BEFORE this line, so the UI never
            // briefly shows the old value.
            pendingFavorites.update { overrides -> overrides - assetId }

            // Remove this finished job's entry. A plain mutableMapOf is safe here because
            // viewModelScope runs on the main thread, so these accesses never race.
            favoriteJobs.remove(assetId)
        }
    }

    fun onMessageShown() {
        message.value = null
    }

    private fun LoadState.toWatchlistContent(term: String, pending: Map<String, Boolean>): WatchlistContent = when(this) {
        LoadState.Loading -> WatchlistContent.Loading
        is LoadState.Error -> WatchlistContent.Error(message)
        // Builds what the user sees from the confirmed list, in two steps:
        //  1. Overlay: if an asset has a pending favorite override (a tap whose request is still in
        //     flight), show that value instead of the confirmed one. This is what makes favorites
        //     feel instant. See onFavoriteClick for when overrides are added and removed.
        //  2. Filter: keep only assets whose name or symbol matches the debounced search term.
        // Overlay comes before filter, but the order doesn't matter today because matches() only
        // looks at name and symbol. It would matter if search ever filtered on isFavorite.
        // allAssets is never modified here: the full confirmed list stays in loadState, so
        // clearing the search or dropping an override always brings the true values back.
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