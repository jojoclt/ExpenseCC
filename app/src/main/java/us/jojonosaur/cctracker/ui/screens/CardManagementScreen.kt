package us.jojonosaur.cctracker.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import us.jojonosaur.cctracker.data.Card
import us.jojonosaur.cctracker.data.TransactionDatabase

/**
 * Screen for managing cards and their billing cycles.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardManagementScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val database = remember { TransactionDatabase.getDatabase(context) }
    val scope = rememberCoroutineScope()

    val cards by database.cardDao().getAllCards().collectAsState(initial = emptyList())
    val transactions by database.transactionDao().getAllTransactions().collectAsState(initial = emptyList())

    var showAddDialog by remember { mutableStateOf(false) }
    var editingCard by remember { mutableStateOf<Card?>(null) }

    // Auto-populate cards from transactions
    LaunchedEffect(transactions) {
        // Get unique card-app combinations
        val uniqueCards = transactions
            .groupBy { "${it.bankApp}-${it.cardNumber}" }
            .map { (_, txList) ->
                val first = txList.first()
                val appName = first.bankApp.split(".").lastOrNull() ?: first.bankApp
                Triple(first.cardNumber, first.bankApp, appName)
            }

        // Check which cards don't exist yet and create them
        uniqueCards.forEach { (cardNumber, bankApp, appName) ->
            val existingCard = database.cardDao().getCardByNumber(cardNumber)
            if (existingCard == null) {
                // Check if card name already exists
                val allCards = database.cardDao().getAllCards().first()
                var finalCardName = appName
                var counter = 1

                // Make name unique by adding number if duplicate exists
                while (allCards.any { it.cardName == finalCardName }) {
                    counter++
                    finalCardName = "$appName $counter"
                }

                // Auto-create card with unique name
                val autoCard = Card(
                    cardNumber = cardNumber,
                    cardName = finalCardName,
                    bankApp = bankApp,
                    billingCycleDay = 1,
                    enableBillingCycle = false,
                    defaultCategory = "Uncategorized"
                )
                database.cardDao().insertCard(autoCard)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Card Management") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Add Card")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Info card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Cards are auto-detected from your transactions!",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Format: APPNAME-1234. Enable billing cycle with the switch to track expenses per billing period.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            if (cards.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.ShoppingCart,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No cards added yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = { showAddDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Add Your First Card")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(cards, key = { it.id }) { card ->
                        CardItem(
                            card = card,
                            onEdit = { editingCard = card },
                            onDelete = {
                                scope.launch {
                                    database.cardDao().deleteCard(card)
                                }
                            },
                            onToggleBillingCycle = { enabled ->
                                scope.launch {
                                    database.cardDao().updateCard(
                                        card.copy(enableBillingCycle = enabled)
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    // Add/Edit Dialog
    if (showAddDialog || editingCard != null) {
        CardEditDialog(
            card = editingCard,
            onDismiss = {
                showAddDialog = false
                editingCard = null
            },
            onSave = { card ->
                scope.launch {
                    if (editingCard == null) {
                        database.cardDao().insertCard(card)
                    } else {
                        database.cardDao().updateCard(card.copy(id = editingCard!!.id))
                    }
                    showAddDialog = false
                    editingCard = null
                }
            }
        )
    }
}

@Composable
fun CardItem(
    card: Card,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleBillingCycle: (Boolean) -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Default.CreditCard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = card.cardName.ifBlank {
                                // Extract app name from bankApp or use card number
                                card.bankApp.split(".").lastOrNull() ?: "Card ${card.cardNumber}"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Card Ending: ${card.cardNumber.takeLast(4)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                }

                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More")
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            onClick = {
                                showMenu = false
                                onEdit()
                            },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete") },
                            onClick = {
                                showMenu = false
                                onDelete()
                            },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))

            // Billing cycle toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = if (card.enableBillingCycle)
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Billing Cycle Tracking",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        if (card.enableBillingCycle) {
                            Text(
                                text = "Starts on day ${card.billingCycleDay} of each month",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                        } else {
                            Text(
                                text = "Click Edit to set billing day",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        }
                    }
                }

                Switch(
                    checked = card.enableBillingCycle,
                    onCheckedChange = onToggleBillingCycle
                )
            }

            if (card.defaultCategory != "Uncategorized") {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Label,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Default category: ${card.defaultCategory}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

@Composable
fun CardEditDialog(
    card: Card?,
    onDismiss: () -> Unit,
    onSave: (Card) -> Unit
) {
    var cardNumber by remember { mutableStateOf(card?.cardNumber ?: "") }
    var cardName by remember { mutableStateOf(card?.cardName ?: "") }
    var billingCycleDay by remember { mutableStateOf(card?.billingCycleDay?.toString() ?: "1") }
    var enableBillingCycle by remember { mutableStateOf(card?.enableBillingCycle ?: false) }
    var defaultCategory by remember { mutableStateOf(card?.defaultCategory ?: "Uncategorized") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (card == null) "Add Card" else "Edit Card") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = cardNumber,
                    onValueChange = { cardNumber = it },
                    label = { Text("Card Number (Last 4 Digits)") },
                    leadingIcon = { Icon(Icons.Default.CreditCard, contentDescription = null) },
                    placeholder = { Text("****1234") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = cardName,
                    onValueChange = { cardName = it },
                    label = { Text("Card Name (Optional)") },
                    placeholder = { Text("Chase Sapphire") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enable Billing Cycle")
                    Switch(
                        checked = enableBillingCycle,
                        onCheckedChange = { enableBillingCycle = it }
                    )
                }

                if (enableBillingCycle) {
                    OutlinedTextField(
                        value = billingCycleDay,
                        onValueChange = {
                            val day = it.toIntOrNull()
                            if (day != null && day in 1..31) {
                                billingCycleDay = it
                            } else if (it.isEmpty()) {
                                billingCycleDay = ""
                            }
                        },
                        label = { Text("Billing Cycle Day (1-31)") },
                        leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                        placeholder = { Text("23") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = defaultCategory,
                    onValueChange = { defaultCategory = it },
                    label = { Text("Default Category (Optional)") },
                    leadingIcon = { Icon(Icons.Default.Label, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (cardNumber.isNotBlank()) {
                        onSave(
                            Card(
                                cardNumber = cardNumber,
                                cardName = cardName,
                                billingCycleDay = billingCycleDay.toIntOrNull() ?: 1,
                                enableBillingCycle = enableBillingCycle,
                                defaultCategory = defaultCategory
                            )
                        )
                    }
                },
                enabled = cardNumber.isNotBlank()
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

