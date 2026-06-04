package com.example.data

import kotlinx.coroutines.flow.Flow

class QuoteRepository(
    private val quoteDao: QuoteDao,
    private val portfolioDao: PortfolioDao
) {
    val allQuotes: Flow<List<Quote>> = quoteDao.getAllQuotes()
    val allPortfolios: Flow<List<Portfolio>> = portfolioDao.getAllPortfolios()

    suspend fun insertQuote(quote: Quote): Long {
        return quoteDao.insertQuote(quote)
    }

    suspend fun deleteQuote(quote: Quote) {
        quoteDao.deleteQuote(quote)
    }

    suspend fun deleteQuoteById(quoteId: Int) {
        quoteDao.deleteQuoteById(quoteId)
    }

    suspend fun insertPortfolio(portfolio: Portfolio): Long {
        return portfolioDao.insertPortfolio(portfolio)
    }

    suspend fun deletePortfolio(portfolio: Portfolio) {
        portfolioDao.deletePortfolio(portfolio)
    }

    suspend fun deletePortfolioById(portfolioId: Int) {
        portfolioDao.deletePortfolioById(portfolioId)
    }
}
