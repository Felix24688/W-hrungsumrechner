package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "currency_rates")
data class CurrencyRateEntity(
    @PrimaryKey val code: String,
    val ratePerUsd: Double,
    val isFavorite: Boolean,
    val favoriteOrder: Int,
    val updatedAtMillis: Long,
    val isLiveSynced: Boolean
)
