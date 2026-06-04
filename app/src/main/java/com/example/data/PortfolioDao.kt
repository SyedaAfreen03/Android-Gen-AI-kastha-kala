package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PortfolioDao {
    @Query("SELECT * FROM portfolios ORDER BY timestamp DESC")
    fun getAllPortfolios(): Flow<List<Portfolio>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPortfolio(portfolio: Portfolio): Long

    @Delete
    suspend fun deletePortfolio(portfolio: Portfolio)

    @Query("DELETE FROM portfolios WHERE id = :portfolioId")
    suspend fun deletePortfolioById(portfolioId: Int)
}
