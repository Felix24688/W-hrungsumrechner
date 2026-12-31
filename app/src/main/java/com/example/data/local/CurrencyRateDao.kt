package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CurrencyRateDao {
    @Query("SELECT * FROM currency_rates ORDER BY isFavorite DESC, favoriteOrder ASC, code ASC")
    fun observeAllRates(): Flow<List<CurrencyRateEntity>>

    @Query("SELECT * FROM currency_rates")
    suspend fun getAllRatesSnapshot(): List<CurrencyRateEntity>

    @Query("SELECT COUNT(*) FROM currency_rates")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<CurrencyRateEntity>)

    @Query("UPDATE currency_rates SET isFavorite = :isFavorite, favoriteOrder = :order WHERE code = :code")
    suspend fun updateFavorite(code: String, isFavorite: Boolean, order: Int)

    @Query("UPDATE currency_rates SET favoriteOrder = :order WHERE code = :code")
    suspend fun updateFavoriteOrder(code: String, order: Int)

    @Transaction
    suspend fun updateFavoriteOrders(orderedCodes: List<String>) {
        orderedCodes.forEachIndexed { index, code ->
            updateFavoriteOrder(code = code, order = index + 1)
        }
    }

    @Query("SELECT COALESCE(MAX(favoriteOrder), 0) FROM currency_rates WHERE isFavorite = 1")
    suspend fun getMaxFavoriteOrder(): Int

    @Transaction
    suspend fun updateLiveRatesPreservingFavorites(
        liveRatesPerUsd: Map<String, Double>,
        updatedAtMillis: Long
    ) {
        val existing = getAllRatesSnapshot().associateBy { it.code }
        val updatedEntities = existing.values.map { current ->
            val freshRate = liveRatesPerUsd[current.code]
            if (freshRate != null && freshRate > 0.0) {
                current.copy(
                    ratePerUsd = freshRate,
                    updatedAtMillis = updatedAtMillis,
                    isLiveSynced = true
                )
            } else {
                current
            }
        }
        if (updatedEntities.isNotEmpty()) {
            upsertAll(updatedEntities)
        }
    }
}
