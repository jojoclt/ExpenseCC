package us.jojonosaur.cctracker.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.launch
import us.jojonosaur.cctracker.data.InstalledApp
import us.jojonosaur.cctracker.data.PreferencesManager
import us.jojonosaur.cctracker.utils.AppUtils

/**
 * Screen for selecting which banking apps to monitor for transactions.
 * Users can select from installed apps or search for specific apps.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BankAppSelectionScreen(
    onNavigateBack: () -> Unit,
    onConfigureRegex: (String, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val preferencesManager = remember { PreferencesManager(context) }
    val scope = rememberCoroutineScope()

    var installedApps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    var selectedApps by remember { mutableStateOf<Set<String>>(emptySet()) }
    var isLoading by remember { mutableStateOf(true) }
    var showAllApps by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    // Load selected apps and installed apps
    LaunchedEffect(Unit) {
        // Load selected apps from preferences
        preferencesManager.selectedBankApps.collect { selected ->
            selectedApps = selected
        }
    }

    LaunchedEffect(showAllApps, selectedApps) {
        isLoading = true
        val apps = if (showAllApps) {
            AppUtils.getInstalledApps(context, includeSystemApps = true)
        } else {
            AppUtils.getSuggestedBankingApps(context)
        }

        // Update selection status and sort immediately
        installedApps = apps.map { app ->
            app.copy(isSelected = selectedApps.contains(app.packageName))
        }.sortedWith(
            compareByDescending<InstalledApp> { it.isSelected }
                .thenBy { it.appName.lowercase() }
        )
        isLoading = false
    }

    // Filter apps based on search query
    val filteredApps = if (searchQuery.isBlank()) {
        installedApps
    } else {
        installedApps.filter { app ->
            app.appName.contains(searchQuery, ignoreCase = true) ||
            app.packageName.contains(searchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Select Banking Apps") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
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
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Select the banking/payment apps you want to track transactions from. The app will only monitor notifications from selected apps.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                placeholder = { Text("Search apps...") },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Show all apps toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (showAllApps) "Showing all apps" else "Showing suggested banking apps",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                TextButton(onClick = { showAllApps = !showAllApps }) {
                    Text(if (showAllApps) "Show Suggested Only" else "Show All Apps")
                }
            }

            // Selected count
            if (selectedApps.isNotEmpty()) {
                Text(
                    text = "${selectedApps.size} app(s) selected",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            Divider()

            // Apps list
            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Loading apps...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
            } else if (filteredApps.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No apps found",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        AppSelectionItem(
                            app = app,
                            isSelected = selectedApps.contains(app.packageName),
                            onToggle = { isSelected ->
                                scope.launch {
                                    if (isSelected) {
                                        preferencesManager.addBankApp(app.packageName)
                                        selectedApps = selectedApps + app.packageName
                                    } else {
                                        preferencesManager.removeBankApp(app.packageName)
                                        selectedApps = selectedApps - app.packageName
                                    }
                                }
                            },
                            onConfigureRegex = {
                                onConfigureRegex(app.packageName, app.appName)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppSelectionItem(
    app: InstalledApp,
    isSelected: Boolean,
    onToggle: (Boolean) -> Unit,
    onConfigureRegex: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle(!isSelected) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // App icon
        app.icon?.let { icon ->
            Image(
                bitmap = icon.toBitmap(width = 48, height = 48).asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.size(48.dp)
            )
        } ?: Icon(
            Icons.Default.Add,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
        )

        Spacer(modifier = Modifier.width(16.dp))

        // App info
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = app.appName,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = app.packageName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                maxLines = 1
            )
        }

        // Settings icon for custom regex (only show if selected)
        if (isSelected) {
            IconButton(onClick = onConfigureRegex) {
                Icon(
                    Icons.Default.Settings,
                    contentDescription = "Configure Regex",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Checkbox
        Checkbox(
            checked = isSelected,
            onCheckedChange = onToggle
        )
    }
}

