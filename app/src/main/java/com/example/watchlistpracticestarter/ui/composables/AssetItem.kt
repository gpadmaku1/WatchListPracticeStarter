package com.example.watchlistpracticestarter.ui.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.watchlistpracticestarter.data.model.Asset
import com.example.watchlistpracticestarter.ui.theme.WatchListPracticeStarterTheme
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

@Composable
fun AssetItem(asset: Asset, onFavoriteClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = asset.symbol,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = asset.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Text(
                text = formatUsd(asset.price),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.tertiary
            )
            IconButton(
                onClick = onFavoriteClick,
                modifier = Modifier.clearAndSetSemantics {
                    contentDescription =
                        if (asset.isFavorite)
                            "Remove ${asset.name} from favorites"
                        else
                            "Add ${asset.name} to favorites"
                }
            ) {
                Text(
                    text = if (asset.isFavorite) "★" else "☆",
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        }
    }
}

@Preview
@Composable
fun AssetItemPreview() {
    WatchListPracticeStarterTheme {
        AssetItem(
            Asset(
                "btc",
                "Bitcoin",
                "BTC",
                BigDecimal("97432.18")
            ),
            onFavoriteClick = {}
        )
    }
}

private fun formatUsd(price: BigDecimal): String {
    val currencyFormatter = NumberFormat.getCurrencyInstance(Locale.US)
    currencyFormatter.maximumFractionDigits = if (price < BigDecimal.ONE) 4 else 2
    return currencyFormatter.format(price)
}
