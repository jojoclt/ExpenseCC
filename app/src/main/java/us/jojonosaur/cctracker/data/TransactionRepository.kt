package us.jojonosaur.cctracker.data

import kotlinx.coroutines.flow.Flow

/**
 * Repository for handling transaction data operations.
 * Provides a clean API for the UI layer to interact with data sources.
 */
class TransactionRepository(private val transactionDao: TransactionDao) {

    /**
     * Get all transactions as a Flow
     */
    val allTransactions: Flow<List<Transaction>> = transactionDao.getAllTransactions()

    /**
     * Get all unique categories
     */
    val allCategories: Flow<List<String>> = transactionDao.getAllCategories()

    /**
     * Insert a new transaction
     */
    suspend fun insertTransaction(transaction: Transaction): Long {
        return transactionDao.insertTransaction(transaction)
    }

    /**
     * Update an existing transaction
     */
    suspend fun updateTransaction(transaction: Transaction) {
        transactionDao.updateTransaction(transaction)
    }

    /**
     * Delete a transaction
     */
    suspend fun deleteTransaction(transaction: Transaction) {
        transactionDao.deleteTransaction(transaction)
    }

    /**
     * Get transactions by category
     */
    fun getTransactionsByCategory(category: String): Flow<List<Transaction>> {
        return transactionDao.getTransactionsByCategory(category)
    }

    /**
     * Search transactions
     */
    fun searchTransactions(query: String): Flow<List<Transaction>> {
        return transactionDao.searchTransactions(query)
    }

    /**
     * Get total amount by category
     */
    suspend fun getTotalByCategory(category: String): Double {
        return transactionDao.getTotalByCategory(category) ?: 0.0
    }
}

