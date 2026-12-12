package com.example.watchlistpracticestarter.data.model

import java.math.BigDecimal

data class Asset(
    val id: String,
    val name: String,
    val symbol: String,
    val price: BigDecimal,   // money: never Double
    val isFavorite: Boolean = false,
)