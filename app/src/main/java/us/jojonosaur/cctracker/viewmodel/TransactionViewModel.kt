package us.jojonosaur.cctracker.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import us.jojonosaur.cctracker.data.Transaction
import us.jojonosaur.cctracker.data.TransactionDatabase
import us.jojonosaur.cctracker.data.TransactionRepository

/**
 * ViewModel for managing transaction data and UI state.
 *
 * Provides:
 * - Access to all transactions
 * - Transaction filtering and search
 * - Category management
 * - Transaction CRUD operations
 */
class TransactionViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TransactionRepository

    // StateFlow for all transactions
    val allTransactions: StateFlow<List<Transaction>>

    // StateFlow for all categories
    val allCategories: StateFlow<List<String>>

    // Search query state
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Filtered transactions based on search
    private val _filteredTransactions = MutableStateFlow<List<Transaction>>(emptyList())
    val filteredTransactions: StateFlow<List<Transaction>> = _filteredTransactions.asStateFlow()

    // Selected category filter
    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    // Selected card filter
    private val _selectedCard = MutableStateFlow<String?>(null)
    val selectedCard: StateFlow<String?> = _selectedCard.asStateFlow()

    // Billing cycle filter
    private val _billingCycleFilter = MutableStateFlow<Pair<Long, Long>?>(null)
    val billingCycleFilter: StateFlow<Pair<Long, Long>?> = _billingCycleFilter.asStateFlow()

    // Month filter (year-month pair, e.g., 2025-11 for November 2025)
    private val _selectedMonth = MutableStateFlow<Pair<Int, Int>?>(null) // (year, month)
    val selectedMonth: StateFlow<Pair<Int, Int>?> = _selectedMonth.asStateFlow()

    init {
        val transactionDao = TransactionDatabase.getDatabase(application).transactionDao()
        repository = TransactionRepository(transactionDao)

        // Convert Flow to StateFlow
        allTransactions = repository.allTransactions.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        allCategories = repository.allCategories.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    /**
     * Insert a new transaction
     */
    fun insertTransaction(transaction: Transaction) = viewModelScope.launch {
        repository.insertTransaction(transaction)
    }

    /**
     * Update an existing transaction
     */
    fun updateTransaction(transaction: Transaction) = viewModelScope.launch {
        repository.updateTransaction(transaction)
    }

    /**
     * Delete a transaction
     */
    fun deleteTransaction(transaction: Transaction) = viewModelScope.launch {
        repository.deleteTransaction(transaction)
    }

    /**
     * Update transaction category
     */
    fun updateTransactionCategory(transaction: Transaction, newCategory: String) = viewModelScope.launch {
        val updatedTransaction = transaction.copy(category = newCategory)
        repository.updateTransaction(updatedTransaction)
    }

    /**
     * Search transactions
     */
    fun searchTransactions(query: String) {
        _searchQuery.value = query
        viewModelScope.launch {
            repository.searchTransactions(query).collect { transactions ->
                _filteredTransactions.value = transactions
            }
        }
    }

    /**
     * Filter by category
     */
    fun filterByCategory(category: String?) {
        _selectedCategory.value = category
    }

    /**
     * Filter by card number
     */
    fun filterByCard(cardNumber: String?) {
        _selectedCard.value = cardNumber
    }

    /**
     * Filter by billing cycle (start and end timestamps)
     */
    fun filterByBillingCycle(startTimestamp: Long?, endTimestamp: Long?) {
        _billingCycleFilter.value = if (startTimestamp != null && endTimestamp != null) {
            Pair(startTimestamp, endTimestamp)
        } else {
            null
        }
    }

    /**
     * Get total amount by category
     */
    suspend fun getTotalByCategory(category: String): Double {
        return repository.getTotalByCategory(category)
    }

    /**
     * Filter by month (year, month). Pass null to show all.
     */
    fun filterByMonth(year: Int?, month: Int?) {
        _selectedMonth.value = if (year != null && month != null) {
            Pair(year, month)
        } else {
            null
        }
    }

    /**
     * Clear search and filters
     */
    fun clearFilters() {
        _searchQuery.value = ""
        _selectedCategory.value = null
        _selectedCard.value = null
        _billingCycleFilter.value = null
        _selectedMonth.value = null
        _filteredTransactions.value = emptyList()
    }
}

