package us.jojonosaur.cctracker.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for Transaction operations.
 * Provides methods to interact with the transactions database.
 */
@Dao
interface TransactionDao {

    /**
     * Get all transactions ordered by timestamp (newest first)
     */
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun getAllTransactions(): Flow<List<Transaction>>

    /**
     * Get transactions by category
     */
    @Query("SELECT * FROM transactions WHERE category = :category ORDER BY timestamp DESC")
    fun getTransactionsByCategory(category: String): Flow<List<Transaction>>

    /**
     * Get a single transaction by ID
     */
    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getTransactionById(id: Long): Transaction?

    /**
     * Insert a new transaction
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: Transaction): Long

    /**
     * Update an existing transaction
     */
    @Update
    suspend fun updateTransaction(transaction: Transaction)

    /**
     * Delete a transaction
     */
    @Delete
    suspend fun deleteTransaction(transaction: Transaction)

    /**
     * Get all unique categories
     */
    @Query("SELECT DISTINCT category FROM transactions ORDER BY category ASC")
    fun getAllCategories(): Flow<List<String>>

    /**
     * Get total amount by category
     */
    @Query("SELECT SUM(amount) FROM transactions WHERE category = :category")
    suspend fun getTotalByCategory(category: String): Double?

    /**
     * Search transactions by card number, category, item name, or merchant
     */
    @Query("SELECT * FROM transactions WHERE cardNumber LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' OR itemName LIKE '%' || :query || '%' OR merchant LIKE '%' || :query || '%' ORDER BY timestamp DESC")
    fun searchTransactions(query: String): Flow<List<Transaction>>
}

