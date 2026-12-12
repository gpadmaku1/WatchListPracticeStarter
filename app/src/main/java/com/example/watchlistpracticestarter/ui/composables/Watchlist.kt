package com.example.watchlistpracticestarter.ui.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.watchlistpracticestarter.data.repository.FakeAssetRepository
import com.example.watchlistpracticestarter.ui.state.WatchlistContent
import com.example.watchlistpracticestarter.ui.state.WatchlistViewModel

@Composable
fun Watchlist(modifier: Modifier = Modifier) {
    val viewModel = viewModel {
        WatchlistViewModel(FakeAssetRepository())
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    state.message?.let { msg ->
        LaunchedEffect(msg) {
            snackbarHostState.showSnackbar(msg)
            viewModel.onMessageShown()
        }
    }
    Scaffold(modifier = modifier, snackbarHost = { SnackbarHost(snackbarHostState) }) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                label = { Text(text = "Search by name or symbol")},
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            )
            when (val content = state.content) {
                is WatchlistContent.Error -> {
                    Column (
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxSize())
                    {
                        Text(text = content.message, color = MaterialTheme.colorScheme.error)
                        Button(onClick = viewModel::retry, modifier = Modifier.padding(12.dp)) {
                            Text(text = "Retry")
                        }
                    }
                }
                WatchlistContent.Loading -> {
                    Column (
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        CircularProgressIndicator()
                    }
                }
                is WatchlistContent.Success -> {
                    if (content.assets.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if(content.searchTerm.isEmpty())
                                    "No assets yet"
                                else
                                    "No results for '${content.searchTerm}'"
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                Text(text = "Watchlist", modifier = Modifier.padding(bottom = 8.dp))
                            }
                            items(
                                items = content.assets,
                                key = { asset -> asset.id }
                            ) {asset ->
                                AssetItem(asset = asset, onFavoriteClick = {
                                    viewModel.onFavoriteClick(asset.id)
                                })
                            }
                        }
                    }
                }
            }
        }
    }
}
