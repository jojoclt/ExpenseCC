package us.jojonosaur.cctracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import us.jojonosaur.cctracker.data.Transaction
import us.jojonosaur.cctracker.viewmodel.TransactionViewModel
import java.text.SimpleDateFormat
import java.util.*
import kotlin.collections.firstOrNull

/**
 * Main screen displaying the list of transactions.
 * Shows transaction cards with card number, amount, category, and timestamp.
 * Allows filtering, searching, and manual categorization.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    viewModel: TransactionViewModel,
    onNavigateToSettings: () -> Unit
) {
    val transactions by viewModel.allTransactions.collectAsState()
    val categories by viewModel.allCategories.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val filteredTransactions by viewModel.filteredTransactions.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val selectedCard by viewModel.selectedCard.collectAsState()
    val billingCycleFilter by viewModel.billingCycleFilter.collectAsState()
    val selectedMonth by viewModel.selectedMonth.collectAsState()

    var showCategoryDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var selectedTransaction by remember { mutableStateOf<Transaction?>(null) }
    var showSearchBar by remember { mutableStateOf(false) }
    var showFilterDialog by remember { mutableStateOf(false) }

    // Get available months from transactions
    val availableMonths = remember(transactions) {
        transactions
            .map { tx ->
                val cal = java.util.Calendar.getInstance().apply { timeInMillis = tx.timestamp }
                Pair(cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH))
            }
            .distinct()
            .sortedByDescending { (year, month) -> year * 12 + month }
    }

    // Apply filters: search first, then category, then card, then billing cycle, then month
    val displayTransactions = when {
        searchQuery.isNotEmpty() -> filteredTransactions
        else -> {
            var result = transactions
            // Filter by category
            if (selectedCategory != null) {
                result = result.filter { it.category == selectedCategory }
            }
            // Filter by card
            if (selectedCard != null) {
                result = result.filter { it.cardNumber == selectedCard }
            }
            // Filter by billing cycle
            if (billingCycleFilter != null) {
                val (start, end) = billingCycleFilter!!
                result = result.filter { it.timestamp in start..end }
            }
            // Filter by month
            if (selectedMonth != null) {
                val (year, month) = selectedMonth!!
                val (start, end) = us.jojonosaur.cctracker.utils.BillingCycleUtils.getMonthRange(year, month)
                result = result.filter { it.timestamp in start..end }
            }
            result
        }
    }

    Scaffold(
        topBar = {
            if (showSearchBar) {
                SearchBar(
                    query = searchQuery,
                    onQueryChange = { viewModel.searchTransactions(it) },
                    onClose = {
                        showSearchBar = false
                        viewModel.clearFilters()
                    }
                )
            } else {
                TopAppBar(
                    title = { Text("Expense Tracker") },
                    actions = {
                        IconButton(onClick = { showSearchBar = true }) {
                            Icon(Icons.Default.Search, contentDescription = "Search")
                        }
                        IconButton(onClick = { showFilterDialog = true }) {
                            Icon(
                                Icons.Default.FilterList,
                                contentDescription = "Filter",
                                tint = if (selectedCard != null || billingCycleFilter != null)
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = onNavigateToSettings) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            }
        }
    ) { paddingValues ->
        // Everything in one scrollable list for better space usage
        if (displayTransactions.isEmpty()) {
            EmptyState()
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Month selector (scrolls with content)
                if (availableMonths.isNotEmpty()) {
                    item {
                        MonthSelector(
                            availableMonths = availableMonths,
                            selectedMonth = selectedMonth,
                            onMonthSelected = { year, month ->
                                viewModel.filterByMonth(year, month)
                            },
                            onShowAll = {
                                viewModel.filterByMonth(null, null)
                            }
                        )
                    }
                }

                // Summary card (compact)
                item {
                    SummaryCard(
                        totalTransactions = displayTransactions.size,
                        totalAmount = displayTransactions.sumOf { it.amount },
                        currency = displayTransactions.firstOrNull()?.currency ?: "$"
                    )
                }

                // Active filters chips
                if (selectedCard != null || billingCycleFilter != null) {
                    item {
                        ActiveFiltersChips(
                            viewModel = viewModel,
                            selectedCard = selectedCard,
                            billingCycleFilter = billingCycleFilter,
                            onClearCard = { viewModel.filterByCard(null) },
                            onClearBillingCycle = { viewModel.filterByBillingCycle(null, null) }
                        )
                    }
                }

                // Category filter chips
                if (categories.isNotEmpty()) {
                    item {
                        CategoryFilterChips(
                            categories = categories,
                            selectedCategory = selectedCategory,
                            onCategorySelected = { category ->
                                viewModel.filterByCategory(if (category == selectedCategory) null else category)
                            }
                        )
                    }
                }

                // Transaction cards
                items(displayTransactions, key = { it.id }) { transaction ->
                    TransactionCard(
                        transaction = transaction,
                        onCategoryClick = {
                            selectedTransaction = transaction
                            showCategoryDialog = true
                        },
                        onEditTransaction = {
                            selectedTransaction = transaction
                            showEditDialog = true
                        },
                        onDeleteClick = {
                            viewModel.deleteTransaction(transaction)
                        }
                    )
                }
            }
        }
    }

    // Category selection dialog
    if (showCategoryDialog && selectedTransaction != null) {
        CategorySelectionDialog(
            currentCategory = selectedTransaction!!.category,
            existingCategories = categories,
            onCategorySelected = { newCategory ->
                viewModel.updateTransactionCategory(selectedTransaction!!, newCategory)
                showCategoryDialog = false
                selectedTransaction = null
            },
            onDismiss = {
                showCategoryDialog = false
                selectedTransaction = null
            }
        )
    }

    // Edit transaction dialog
    if (showEditDialog && selectedTransaction != null) {
        EditTransactionDialog(
            transaction = selectedTransaction!!,
            onSave = { updatedTransaction ->
                viewModel.updateTransaction(updatedTransaction)
                showEditDialog = false
                selectedTransaction = null
            },
            onDismiss = {
                showEditDialog = false
                selectedTransaction = null
            }
        )
    }

    // Filter dialog
    if (showFilterDialog) {
        FilterDialog(
            viewModel = viewModel,
            onDismiss = { showFilterDialog = false }
        )
    }
}

@Composable
fun MonthSelector(
    availableMonths: List<Pair<Int, Int>>,
    selectedMonth: Pair<Int, Int>?,
    onMonthSelected: (Int, Int) -> Unit,
    onShowAll: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Previous month button
            IconButton(
                onClick = {
                    val current = selectedMonth ?: availableMonths.firstOrNull()
                    if (current != null) {
                        val currentIndex = availableMonths.indexOf(current)
                        if (currentIndex < availableMonths.size - 1) {
                            val (year, month) = availableMonths[currentIndex + 1]
                            onMonthSelected(year, month)
                        }
                    }
                },
                enabled = selectedMonth?.let {
                    val index = availableMonths.indexOf(it)
                    index < availableMonths.size - 1
                } ?: (availableMonths.size > 1)
            ) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Previous month")
            }

            // Month display
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                val displayText = if (selectedMonth == null) {
                    "All Transactions"
                } else {
                    val (year, month) = selectedMonth
                    val cal = java.util.Calendar.getInstance().apply {
                        set(java.util.Calendar.YEAR, year)
                        set(java.util.Calendar.MONTH, month)
                    }
                    val monthName = cal.getDisplayName(
                        java.util.Calendar.MONTH,
                        java.util.Calendar.SHORT,
                        java.util.Locale.getDefault()
                    )
                    "$monthName $year"
                }

                Text(
                    text = displayText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )

                // Show all button (inline)
                if (selectedMonth != null) {
                    TextButton(
                        onClick = onShowAll,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = "Clear",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            // Next month button
            IconButton(
                onClick = {
                    val current = selectedMonth ?: availableMonths.lastOrNull()
                    if (current != null) {
                        val currentIndex = availableMonths.indexOf(current)
                        if (currentIndex > 0) {
                            val (year, month) = availableMonths[currentIndex - 1]
                            onMonthSelected(year, month)
                        }
                    } else if (availableMonths.isNotEmpty()) {
                        // If showing all, go to most recent month
                        val (year, month) = availableMonths.first()
                        onMonthSelected(year, month)
                    }
                },
                enabled = selectedMonth?.let {
                    val index = availableMonths.indexOf(it)
                    index > 0
                } ?: availableMonths.isNotEmpty()
            ) {
                Icon(Icons.Default.ArrowForward, contentDescription = "Next month")
            }
        }
    }
}

@Composable
fun SummaryCard(
    totalTransactions: Int,
    totalAmount: Double,
    currency: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Total Expenses",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "$currency${String.format("%.2f", totalAmount)}",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$totalTransactions transactions",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
fun ActiveFiltersChips(
    viewModel: TransactionViewModel,
    selectedCard: String?,
    billingCycleFilter: Pair<Long, Long>?,
    onClearCard: () -> Unit,
    onClearBillingCycle: () -> Unit
) {
    val context = LocalContext.current
    val database = remember { us.jojonosaur.cctracker.data.TransactionDatabase.getDatabase(context) }
    val cards by database.cardDao().getAllCards().collectAsState(initial = emptyList())

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Card filter chip
        if (selectedCard != null) {
            item {
                val card = cards.find { it.cardNumber == selectedCard }
                val displayName = card?.cardName?.ifBlank { selectedCard } ?: selectedCard
                InputChip(
                    selected = true,
                    onClick = onClearCard,
                    label = { Text("Card: $displayName") },
                    trailingIcon = {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Clear filter",
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    colors = InputChipDefaults.inputChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            }
        }

        // Billing cycle filter chip
        if (billingCycleFilter != null) {
            item {
                val card = cards.find {
                    val (start, _) = us.jojonosaur.cctracker.utils.BillingCycleUtils.getCurrentBillingCycle(it.billingCycleDay)
                    start == billingCycleFilter.first
                }
                val displayName = card?.cardName?.ifBlank { "Billing Cycle" } ?: "Billing Cycle"
                InputChip(
                    selected = true,
                    onClick = onClearBillingCycle,
                    label = { Text(displayName) },
                    trailingIcon = {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Clear filter",
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    colors = InputChipDefaults.inputChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                )
            }
        }
    }
}

@Composable
fun CategoryFilterChips(
    categories: List<String>,
    selectedCategory: String?,
    onCategorySelected: (String) -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(categories) { category ->
            FilterChip(
                selected = category == selectedCategory,
                onClick = { onCategorySelected(category) },
                label = { Text(category) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionCard(
    transaction: Transaction,
    onCategoryClick: () -> Unit,
    onEditTransaction: () -> Unit,
    onDeleteClick: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header with card number, merchant, and menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    // Generate unique color for this card
                    val cardColor = remember(transaction.cardNumber) {
                        us.jojonosaur.cctracker.utils.CardColorGenerator.getColorForCard(transaction.cardNumber)
                    }

                    Icon(
                        Icons.Default.CreditCard,
                        contentDescription = null,
                        tint = cardColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = transaction.cardNumber,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = cardColor
                    )

                    // Merchant next to card number (if available)
                    if (transaction.merchant.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            Icons.Default.Store,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = transaction.merchant,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More options")
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit Transaction") },
                            onClick = {
                                showMenu = false
                                onEditTransaction()
                            },
                            leadingIcon = {
                                Icon(Icons.Default.EditNote, contentDescription = null)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Change Category") },
                            onClick = {
                                showMenu = false
                                onCategoryClick()
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Category, contentDescription = null)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete") },
                            onClick = {
                                showMenu = false
                                showDeleteConfirmation = true
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        )
                    }
                }
            }

            // Delete confirmation dialog
            if (showDeleteConfirmation) {
                AlertDialog(
                    onDismissRequest = { showDeleteConfirmation = false },
                    title = { Text("Delete Transaction?") },
                    text = {
                        Text("Are you sure you want to delete this ${transaction.currency}${String.format("%.2f", transaction.amount)} transaction? This cannot be undone.")
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showDeleteConfirmation = false
                                onDeleteClick()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Text("Delete")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteConfirmation = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Amount
            Text(
                text = "${transaction.currency}${String.format("%.2f", transaction.amount)}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Item name (if set)
            if (transaction.itemName.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.ShoppingCart,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = transaction.itemName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Category and timestamp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Category chip
                AssistChip(
                    onClick = onCategoryClick,
                    label = { Text(transaction.category) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Label,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )

                // Timestamp
                Text(
                    text = formatTimestamp(transaction.timestamp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }

            // Bank app info (optional)
            if (transaction.bankApp.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "From: ${transaction.bankApp.split(".").lastOrNull() ?: transaction.bankApp}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit
) {
    TopAppBar(
        title = {
            TextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search transactions...") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )
        },
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Close search")
            }
        },
        actions = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Default.Clear, contentDescription = "Clear search")
                }
            }
        }
    )
}

@Composable
fun EmptyState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Default.Info,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "No transactions yet",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Transactions will appear here automatically",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = "Made with ❤️ by jojonosaurus",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
            )
        }
    }
}

@Composable
fun CategorySelectionDialog(
    currentCategory: String,
    existingCategories: List<String>,
    onCategorySelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newCategoryName by remember { mutableStateOf("") }
    var showNewCategoryInput by remember { mutableStateOf(false) }

    val predefinedCategories = listOf(
        "Food & Dining",
        "Shopping",
        "Transportation",
        "Bills & Utilities",
        "Entertainment",
        "Healthcare",
        "Travel",
        "Education",
        "Groceries",
        "Others"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Category") },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 400.dp)
            ) {
                // Existing categories
                items(existingCategories) { category ->
                    ListItem(
                        headlineContent = { Text(category) },
                        modifier = Modifier.clickable {
                            onCategorySelected(category)
                        },
                        trailingContent = {
                            if (category == currentCategory) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    )
                }

                // Predefined categories not in existing
                val newPredefined = predefinedCategories.filter { it !in existingCategories }
                items(newPredefined) { category ->
                    ListItem(
                        headlineContent = { Text(category) },
                        modifier = Modifier.clickable {
                            onCategorySelected(category)
                        }
                    )
                }

                // Add custom category
                item {
                    if (showNewCategoryInput) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            OutlinedTextField(
                                value = newCategoryName,
                                onValueChange = { newCategoryName = it },
                                label = { Text("New Category") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { showNewCategoryInput = false }) {
                                    Text("Cancel")
                                }
                                TextButton(
                                    onClick = {
                                        if (newCategoryName.isNotBlank()) {
                                            onCategorySelected(newCategoryName)
                                        }
                                    }
                                ) {
                                    Text("Add")
                                }
                            }
                        }
                    } else {
                        ListItem(
                            headlineContent = { Text("Add Custom Category") },
                            leadingContent = {
                                Icon(Icons.Default.Add, contentDescription = null)
                            },
                            modifier = Modifier.clickable {
                                showNewCategoryInput = true
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun ItemNameDialog(
    currentItemName: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var itemName by remember { mutableStateOf(currentItemName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (currentItemName.isBlank()) "Add Item Name" else "Edit Item Name")
        },
        text = {
            Column {
                Text(
                    text = "Add a description of what you purchased (e.g., \"Groceries\", \"Gas\", \"Coffee at Starbucks\")",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = itemName,
                    onValueChange = { itemName = it },
                    label = { Text("Item/Description") },
                    placeholder = { Text("e.g., Groceries at Walmart") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = false,
                    maxLines = 3,
                    leadingIcon = {
                        Icon(Icons.Default.ShoppingCart, contentDescription = null)
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(itemName)
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun FilterDialog(
    viewModel: TransactionViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val database =
        remember { us.jojonosaur.cctracker.data.TransactionDatabase.getDatabase(context) }
    val cards by database.cardDao().getAllCards().collectAsState(initial = emptyList())
    val transactions by viewModel.allTransactions.collectAsState()
    val selectedCard by viewModel.selectedCard.collectAsState()
    val billingCycleFilter by viewModel.billingCycleFilter.collectAsState()

    // Get unique card numbers from transactions
    val cardNumbers = remember(transactions) {
        transactions.map { it.cardNumber }.distinct()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Filter Transactions") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Card filter
                Text(
                    text = "Filter by Card",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                if (cardNumbers.isEmpty()) {
                    Text(
                        text = "No cards found in transactions",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                } else {
                    cardNumbers.forEach { cardNumber ->
                        val card = cards.find { it.cardNumber == cardNumber }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.filterByCard(
                                        if (selectedCard == cardNumber) null else cardNumber
                                    )
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedCard == cardNumber,
                                onClick = {
                                    viewModel.filterByCard(
                                        if (selectedCard == cardNumber) null else cardNumber
                                    )
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = card?.cardName?.ifBlank { cardNumber } ?: cardNumber,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (card?.cardName?.isNotBlank() == true) {
                                    Text(
                                        text = cardNumber,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Billing cycle filter
                Text(
                    text = "Filter by Billing Cycle",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                val cardsWithBillingCycle = cards.filter { it.enableBillingCycle }

                if (cardsWithBillingCycle.isEmpty()) {
                    Text(
                        text = "No cards with billing cycles configured. Go to Card Management to set up.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                } else {
                    cardsWithBillingCycle.forEach { card ->
                        val (start, end) = us.jojonosaur.cctracker.utils.BillingCycleUtils.getCurrentBillingCycle(
                            card.billingCycleDay
                        )
                        val isSelected = billingCycleFilter?.first == start

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.filterByBillingCycle(
                                        if (isSelected) null else start,
                                        if (isSelected) null else end
                                    )
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    viewModel.filterByBillingCycle(
                                        if (isSelected) null else start,
                                        if (isSelected) null else end
                                    )
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = card.cardName.ifBlank { card.cardNumber },
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = us.jojonosaur.cctracker.utils.BillingCycleUtils.formatBillingCycleDates(
                                        card.billingCycleDay
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        },
        dismissButton = {
            if (selectedCard != null || billingCycleFilter != null) {
                TextButton(
                    onClick = {
                        viewModel.filterByCard(null)
                        viewModel.filterByBillingCycle(null, null)
                    }
                ) {
                    Text("Clear All")
                }
            }
        }
    )
}

private fun formatTimestamp(timestamp: Long): String {
    val sdf = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

