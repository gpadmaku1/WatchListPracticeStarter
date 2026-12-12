package com.example.watchlistpracticestarter.ui.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.watchlistpracticestarter.data.repository.FakeAssetRepository
import com.example.watchlistpracticestarter.ui.state.WatchlistUiState
import com.example.watchlistpracticestarter.ui.state.WatchlistViewModel

@Composable
fun Watchlist(modifier: Modifier = Modifier) {
    val viewModel = viewModel {
        WatchlistViewModel(FakeAssetRepository())
    }
    val uiState by viewModel.watchListUiState.collectAsStateWithLifecycle()

    when (val state = uiState) {
        is WatchlistUiState.Error -> {
            Column (
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = modifier.fillMaxSize())
            {
                Text(text = state.message, color = MaterialTheme.colorScheme.error)
                Button(onClick = { viewModel.retry() }, modifier = Modifier.padding(12.dp)) {
                    Text(text = "Retry")
                }
            }
        }
        WatchlistUiState.Loading -> {
            Column (
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = modifier.fillMaxSize()
            ) {
                CircularProgressIndicator()
            }
        }
        is WatchlistUiState.Success -> {
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(text = "Watchlist", modifier = Modifier.padding(bottom = 8.dp))
                }
                items(
                    items = state.assets,
                    key = { asset -> asset.id }
                ) {asset ->
                    AssetItem(asset = asset)
                }
            }
        }
    }
}
