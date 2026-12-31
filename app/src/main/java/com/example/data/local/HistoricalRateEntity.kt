package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "historical_rates")
data class HistoricalRateEntity(
    @PrimaryKey val cacheKey: String, // e.g. "USD_1M"
    val targetCode: String,
    val rangeName: String,
    val serializedPoints: String, // "2026-11-23|1.052;2026-11-24|1.056"
    val source: String,
    val fetchedAtMillis: Long
)
