package us.jojonosaur.cctracker.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import us.jojonosaur.cctracker.data.AppRegexPattern
import us.jojonosaur.cctracker.data.TransactionDatabase

/**
 * Screen for configuring custom regex patterns for a specific banking app.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomRegexScreen(
    packageName: String,
    appName: String,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val database = remember { TransactionDatabase.getDatabase(context) }
    val scope = rememberCoroutineScope()

    var pattern by remember { mutableStateOf<AppRegexPattern?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    // Form state
    var cardNumberRegex by remember { mutableStateOf("") }
    var cardNumberEnabled by remember { mutableStateOf(false) }
    var amountRegex by remember { mutableStateOf("") }
    var amountEnabled by remember { mutableStateOf(false) }
    var currencyRegex by remember { mutableStateOf("") }
    var currencyEnabled by remember { mutableStateOf(false) }
    var merchantRegex by remember { mutableStateOf("") }
    var merchantEnabled by remember { mutableStateOf(false) }
    var defaultCurrency by remember { mutableStateOf("$") }

    var showTestDialog by remember { mutableStateOf(false) }
    var showTemplateDialog by remember { mutableStateOf(false) }
    var showSaveSuccess by remember { mutableStateOf(false) }

    // Load existing pattern
    LaunchedEffect(packageName) {
        pattern = database.appRegexPatternDao().getPatternByPackage(packageName)
        pattern?.let {
            cardNumberRegex = it.cardNumberRegex
            cardNumberEnabled = it.cardNumberEnabled
            amountRegex = it.amountRegex
            amountEnabled = it.amountEnabled
            currencyRegex = it.currencyRegex
            currencyEnabled = it.currencyEnabled
            merchantRegex = it.merchantRegex
            merchantEnabled = it.merchantEnabled
            defaultCurrency = it.defaultCurrency
        }
        isLoading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Custom Regex") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            scope.launch {
                                val newPattern = AppRegexPattern(
                                    packageName = packageName,
                                    appName = appName,
                                    cardNumberRegex = cardNumberRegex,
                                    cardNumberEnabled = cardNumberEnabled,
                                    amountRegex = amountRegex,
                                    amountEnabled = amountEnabled,
                                    currencyRegex = currencyRegex,
                                    currencyEnabled = currencyEnabled,
                                    merchantRegex = merchantRegex,
                                    merchantEnabled = merchantEnabled,
                                    defaultCurrency = defaultCurrency
                                )
                                database.appRegexPatternDao().insertPattern(newPattern)
                                showSaveSuccess = true
                            }
                        }
                    ) {
                        Icon(Icons.Default.Save, contentDescription = "Save")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        },
        snackbarHost = {
            if (showSaveSuccess) {
                Snackbar(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text("Custom regex saved successfully!")
                }
                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(2000)
                    showSaveSuccess = false
                }
            }
        }
    ) { paddingValues ->
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // App info
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = appName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = packageName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f)
                        )
                    }
                }

                // Instructions
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Info, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Regex Help",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "• Use capture groups () to extract values\n" +
                                    "• Example for card: .*(\\d{4})\$ captures last 4 digits\n" +
                                    "• Example for amount: \\$(\\d+\\.\\d{2}) captures $99.99\n" +
                                    "• Test your patterns before saving",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                // Card Number Section
                RegexSection(
                    title = "Card Number",
                    icon = Icons.Default.CreditCard,
                    enabled = cardNumberEnabled,
                    regex = cardNumberRegex,
                    onEnabledChange = { cardNumberEnabled = it },
                    onRegexChange = { cardNumberRegex = it },
                    example = "Example: .*(\\d{4})$ for last 4 digits"
                )

                // Amount Section
                RegexSection(
                    title = "Amount",
                    icon = Icons.Default.AttachMoney,
                    enabled = amountEnabled,
                    regex = amountRegex,
                    onEnabledChange = { amountEnabled = it },
                    onRegexChange = { amountRegex = it },
                    example = "Example: \\$([0-9,]+\\.?\\d{0,2}) for $1,234.56"
                )

                // Currency Section
                RegexSection(
                    title = "Currency",
                    icon = Icons.Default.Money,
                    enabled = currencyEnabled,
                    regex = currencyRegex,
                    onEnabledChange = { currencyEnabled = it },
                    onRegexChange = { currencyRegex = it },
                    example = "Example: ([₹\\$€£]) for currency symbols"
                )

                // Merchant/Place Section
                RegexSection(
                    title = "Merchant/Place",
                    icon = Icons.Default.Store,
                    enabled = merchantEnabled,
                    regex = merchantRegex,
                    onEnabledChange = { merchantEnabled = it },
                    onRegexChange = { merchantRegex = it },
                    example = "Example: at ([A-Za-z\\p{Han}\\s]+) for 'Starbucks' or '全聯'"
                )

                // Default Currency
                OutlinedTextField(
                    value = defaultCurrency,
                    onValueChange = { if (it.length <= 3) defaultCurrency = it },
                    label = { Text("Default Currency") },
                    leadingIcon = { Icon(Icons.Default.MonetizationOn, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                // Test Button
                Button(
                    onClick = { showTestDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Test Regex Patterns")
                }

                // Common Patterns Button
                OutlinedButton(
                    onClick = { showTemplateDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Load Common Patterns")
                }
            }
        }
    }

    // Test Dialog
    if (showTestDialog) {
        TestRegexDialog(
            cardNumberRegex = if (cardNumberEnabled) cardNumberRegex else "",
            amountRegex = if (amountEnabled) amountRegex else "",
            currencyRegex = if (currencyEnabled) currencyRegex else "",
            merchantRegex = if (merchantEnabled) merchantRegex else "",
            onDismiss = { showTestDialog = false }
        )
    }

    // Template Selection Dialog
    if (showTemplateDialog) {
        TemplateSelectionDialog(
            packageName = packageName,
            onTemplateSelected = { template ->
                // Load template values
                cardNumberRegex = template.cardNumberRegex
                cardNumberEnabled = template.cardNumberRegex.isNotBlank()
                amountRegex = template.amountRegex
                amountEnabled = template.amountRegex.isNotBlank()
                currencyRegex = template.currencyRegex
                currencyEnabled = template.currencyRegex.isNotBlank()
                merchantRegex = template.merchantRegex
                merchantEnabled = template.merchantRegex.isNotBlank()
                defaultCurrency = template.defaultCurrency
                showTemplateDialog = false
            },
            onDismiss = { showTemplateDialog = false }
        )
    }
}

@Composable
fun RegexSection(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    regex: String,
    onEnabledChange: (Boolean) -> Unit,
    onRegexChange: (String) -> Unit,
    example: String
) {
    Card {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = onEnabledChange
                )
            }

            if (enabled) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = regex,
                    onValueChange = onRegexChange,
                    label = { Text("Regex Pattern") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = false,
                    maxLines = 3
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = example,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@Composable
fun TestRegexDialog(
    cardNumberRegex: String,
    amountRegex: String,
    currencyRegex: String,
    merchantRegex: String,
    onDismiss: () -> Unit
) {
    var testText by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Test Regex Patterns") },
        text = {
            Column {
                OutlinedTextField(
                    value = testText,
                    onValueChange = { testText = it },
                    label = { Text("Sample Notification Text") },
                    placeholder = { Text("e.g., Card 1234 charged \$50 at Starbucks") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 5
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (result.isNotEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Text(
                            text = result,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    result = testRegexPatterns(testText, cardNumberRegex, amountRegex, currencyRegex, merchantRegex)
                }
            ) {
                Text("Test")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
fun TemplateSelectionDialog(
    packageName: String,
    onTemplateSelected: (us.jojonosaur.cctracker.data.RegexTemplates.RegexTemplate) -> Unit,
    onDismiss: () -> Unit
) {
    // Check if there's a matching template for this package
    val matchingTemplate = remember(packageName) {
        us.jojonosaur.cctracker.data.RegexTemplates.getTemplateForPackage(packageName)
    }

    val allTemplates = remember {
        us.jojonosaur.cctracker.data.RegexTemplates.getAllTemplates()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Load Common Pattern") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                // Show matching template first if found
                if (matchingTemplate != null) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Star,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Recommended for this app",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = matchingTemplate.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Currency: ${matchingTemplate.defaultCurrency}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { onTemplateSelected(matchingTemplate) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Load This Pattern")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Other Templates:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Show all templates
                allTemplates.forEach { (_, template) ->
                    if (matchingTemplate == null || template.name != matchingTemplate.name) {
                        OutlinedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            onClick = { onTemplateSelected(template) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = template.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Currency: ${template.defaultCurrency}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun testRegexPatterns(
    text: String,
    cardRegex: String,
    amountRegex: String,
    currencyRegex: String,
    merchantRegex: String
): String {
    if (text.isBlank()) return "Please enter sample text"

    val results = mutableListOf<String>()

    if (cardRegex.isNotBlank()) {
        try {
            val pattern = java.util.regex.Pattern.compile(cardRegex)
            val matcher = pattern.matcher(text)
            if (matcher.find()) {
                val card = if (matcher.groupCount() > 0) matcher.group(1) else matcher.group(0)
                results.add("✓ Card: $card")
            } else {
                results.add("✗ Card: No match")
            }
        } catch (e: Exception) {
            results.add("✗ Card: Invalid regex - ${e.message}")
        }
    }

    if (amountRegex.isNotBlank()) {
        try {
            val pattern = java.util.regex.Pattern.compile(amountRegex)
            val matcher = pattern.matcher(text)
            if (matcher.find()) {
                val amount = if (matcher.groupCount() > 0) matcher.group(1) else matcher.group(0)
                results.add("✓ Amount: $amount")
            } else {
                results.add("✗ Amount: No match")
            }
        } catch (e: Exception) {
            results.add("✗ Amount: Invalid regex - ${e.message}")
        }
    }

    if (currencyRegex.isNotBlank()) {
        try {
            val pattern = java.util.regex.Pattern.compile(currencyRegex)
            val matcher = pattern.matcher(text)
            if (matcher.find()) {
                val currency = if (matcher.groupCount() > 0) matcher.group(1) else matcher.group(0)
                results.add("✓ Currency: $currency")
            } else {
                results.add("✗ Currency: No match")
            }
        } catch (e: Exception) {
            results.add("✗ Currency: Invalid regex - ${e.message}")
        }
    }

    if (merchantRegex.isNotBlank()) {
        try {
            val pattern = java.util.regex.Pattern.compile(merchantRegex)
            val matcher = pattern.matcher(text)
            if (matcher.find()) {
                val merchant = if (matcher.groupCount() > 0) matcher.group(1) else matcher.group(0)
                results.add("✓ Merchant: $merchant")
            } else {
                results.add("✗ Merchant: No match")
            }
        } catch (e: Exception) {
            results.add("✗ Merchant: Invalid regex - ${e.message}")
        }
    }

    return results.joinToString("\n")
}

