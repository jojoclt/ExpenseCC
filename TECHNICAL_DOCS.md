# Technical Documentation - Expense Tracker

## Table of Contents
1. [Notification Listener Service](#notification-listener-service)
2. [Regex Pattern Details](#regex-pattern-details)
3. [Database Schema](#database-schema)
4. [Permission Management](#permission-management)
5. [Testing Guide](#testing-guide)

## Notification Listener Service

### How It Works

The `BankNotificationListenerService` extends Android's `NotificationListenerService` to intercept notifications:

```kotlin
override fun onNotificationPosted(sbn: StatusBarNotification?) {
    // 1. Check if notification is from a banking app
    // 2. Extract notification content (title, text, bigText)
    // 3. Validate if it's a transaction notification
    // 4. Parse using regex patterns
    // 5. Save to database
}
```

### Service Lifecycle

1. **onCreate()**: Initializes database and repository
2. **onListenerConnected()**: Service is ready to receive notifications
3. **onNotificationPosted()**: New notification received
4. **onNotificationRemoved()**: Notification dismissed (no action needed)
5. **onDestroy()**: Cleanup coroutine scope

### Adding New Banking Apps

To add support for a new banking app:

1. Find the app's package name:
```bash
adb shell pm list packages | grep bank
```

2. Add to `bankingApps` set in `BankNotificationListenerService.kt`:
```kotlin
private val bankingApps = setOf(
    "com.newbank.app",  // Add here
    // ... existing entries
)
```

3. Test with real notifications from the app
4. Adjust regex patterns if needed

## Regex Pattern Details

### Card Number Extraction

**Pattern 1: Standard Masked Format**
```regex
(?:x{4}|X{4}|\*{4})\s?(?:x{4}|X{4}|\*{4})?\s?(?:x{4}|X{4}|\*{4})?\s?(\d{4})
```
**Matches:**
- `xxxx xxxx xxxx 1234`
- `**** **** **** 5678`
- `XXXX1234`

**Pattern 2: Text-Based Format**
```regex
(?:card|Card|CARD)\s+(?:ending|Ending|ENDING)\s+(?:in\s+)?(\d{4})
```
**Matches:**
- `Card ending 1234`
- `card ending in 5678`
- `CARD ENDING 9012`

**Pattern 3: Account Number Format**
```regex
(?:A/c|a/c|Account)\s+(?:x{2}|X{2}|\*{2})?(\d{4})
```
**Matches:**
- `A/c XX1234`
- `Account **5678`
- `a/c 9012`

**Pattern 4: Contextual Format**
```regex
(?:on|for|from)\s+(?:card|Card|CARD)?\s*(?:x{4}|X{4}|\*{4}|no\.)?\s*(\d{4})
```
**Matches:**
- `on card 1234`
- `for xxxx5678`
- `from Card no. 9012`

### Amount Extraction

**USD Pattern**
```regex
(?:USD|US\$|\$)\s?([0-9,]+\.?\d{0,2})
```
**Matches:**
- `$123.45`
- `USD 1,234.56`
- `US$ 99.99`

**INR Pattern**
```regex
(?:INR|Rs\.?|₹)\s?([0-9,]+\.?\d{0,2})
```
**Matches:**
- `₹123.45`
- `Rs.1,234`
- `INR 999.50`

**Generic Pattern with Keywords**
```regex
(?:amount|Amount|AMOUNT|of|charged|debited|spent)\s+(?:Rs\.?|₹|\$|€|£)?\s?([0-9,]+\.?\d{0,2})
```
**Matches:**
- `amount of $123.45`
- `charged ₹999`
- `spent 1,234.56`

### Testing Regex Patterns

Create test cases in `NotificationParserTest.kt`:

```kotlin
@Test
fun testCardNumberExtraction() {
    val text = "Transaction of $100 on card xxxx1234"
    val transaction = NotificationParser.parseNotification(text, "test.app")
    assertNotNull(transaction)
    assertEquals("****1234", transaction?.cardNumber)
}

@Test
fun testMultiCurrencyAmount() {
    val testCases = mapOf(
        "Spent $99.99 at Store" to Pair(99.99, "$"),
        "Debited ₹1,234.50" to Pair(1234.50, "₹"),
        "Paid €50.00" to Pair(50.00, "€")
    )
    
    testCases.forEach { (text, expected) ->
        val (amount, currency) = expected
        val transaction = NotificationParser.parseNotification(text, "test.app")
        assertEquals(amount, transaction?.amount)
        assertEquals(currency, transaction?.currency)
    }
}
```

## Database Schema

### Transaction Table

```sql
CREATE TABLE transactions (
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    cardNumber TEXT NOT NULL,
    amount REAL NOT NULL,
    currency TEXT NOT NULL DEFAULT '$',
    category TEXT NOT NULL DEFAULT 'Uncategorized',
    timestamp INTEGER NOT NULL,
    rawText TEXT NOT NULL DEFAULT '',
    bankApp TEXT NOT NULL DEFAULT ''
)
```

### Indexes
Room automatically creates indexes for primary keys. For optimization:

```kotlin
@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["category"]),
        Index(value = ["timestamp"]),
        Index(value = ["cardNumber"])
    ]
)
```

### Database Queries

**Get Transactions by Date Range:**
```kotlin
@Query("SELECT * FROM transactions WHERE timestamp BETWEEN :start AND :end ORDER BY timestamp DESC")
suspend fun getTransactionsByDateRange(start: Long, end: Long): List<Transaction>
```

**Get Monthly Summary:**
```kotlin
@Query("SELECT category, SUM(amount) as total FROM transactions WHERE timestamp >= :startOfMonth GROUP BY category")
suspend fun getMonthlySummaryByCategory(startOfMonth: Long): List<CategoryTotal>
```

## Permission Management

### Required Permissions

**AndroidManifest.xml:**
```xml
<!-- Notification listener permission -->
<uses-permission android:name="android.permission.BIND_NOTIFICATION_LISTENER_SERVICE" />

<!-- Post notifications (Android 13+) -->
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
```

### Checking Notification Access

```kotlin
fun isNotificationListenerEnabled(context: Context): Boolean {
    val packageName = context.packageName
    val flat = Settings.Secure.getString(
        context.contentResolver,
        "enabled_notification_listeners"
    )
    return flat?.contains(packageName) == true
}
```

### Requesting Access

Unlike normal permissions, notification listener access requires manual user action:

```kotlin
fun requestNotificationAccess(context: Context) {
    val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}
```

### Permission Flow

```
User installs app
      ↓
Opens app first time
      ↓
Goes to Settings screen
      ↓
Sees "Notification Access Disabled" warning
      ↓
Clicks "Enable Notification Access"
      ↓
Redirected to system settings
      ↓
Manually enables app
      ↓
Returns to app
      ↓
Service automatically starts
      ↓
Notifications are processed
```

## Testing Guide

### Unit Testing

**Test Notification Parser:**
```kotlin
class NotificationParserTest {
    
    @Test
    fun `parse valid transaction notification`() {
        val notification = "Your card xxxx1234 has been debited with $99.99"
        val result = NotificationParser.parseNotification(notification, "test.bank")
        
        assertNotNull(result)
        assertEquals("****1234", result?.cardNumber)
        assertEquals(99.99, result?.amount, 0.01)
        assertEquals("$", result?.currency)
    }
    
    @Test
    fun `ignore non-transaction notification`() {
        val notification = "Your OTP is 123456"
        val isTransaction = NotificationParser.isTransactionNotification(notification)
        
        assertFalse(isTransaction)
    }
}
```

**Test Database Operations:**
```kotlin
@Test
fun insertAndRetrieveTransaction() = runBlocking {
    val transaction = Transaction(
        cardNumber = "****1234",
        amount = 100.0,
        currency = "$",
        category = "Food"
    )
    
    val id = dao.insertTransaction(transaction)
    val retrieved = dao.getTransactionById(id)
    
    assertNotNull(retrieved)
    assertEquals(transaction.cardNumber, retrieved?.cardNumber)
}
```

### Integration Testing

**Test Notification Service:**
```kotlin
@Test
fun testNotificationProcessing() {
    // Create mock notification
    val notification = createMockNotification(
        packageName = "com.test.bank",
        title = "Transaction Alert",
        text = "Spent $50.00 on card xxxx1234"
    )
    
    // Trigger service
    service.onNotificationPosted(notification)
    
    // Verify transaction saved
    runBlocking {
        delay(1000) // Wait for async operation
        val transactions = repository.allTransactions.first()
        assertTrue(transactions.isNotEmpty())
    }
}
```

### Manual Testing Checklist

- [ ] Install app on device
- [ ] Enable notification access
- [ ] Verify service is running (Settings > Apps > Expense Tracker > Running services)
- [ ] Make test transaction with bank card
- [ ] Check if notification appears in system
- [ ] Verify transaction appears in app within 5 seconds
- [ ] Test manual categorization
- [ ] Test search functionality
- [ ] Test transaction deletion
- [ ] Disable notification access and verify no new transactions
- [ ] Re-enable and verify service restarts

### Testing with Different Banks

Create test notification formats for each bank:

```kotlin
val testNotifications = mapOf(
    "SBI" to "Your A/c XX1234 is debited with Rs.500.00",
    "ICICI" to "ICICI Bank: Card ending 5678 used for Rs.1,234.00",
    "HDFC" to "You have spent Rs.999.50 using Card xxxx9012",
    "Chase" to "Your Chase card ending in 3456 was charged $150.00",
    "BOA" to "Bank of America: $75.50 transaction on card ****7890"
)

testNotifications.forEach { (bank, notification) ->
    val result = NotificationParser.parseNotification(notification, "com.$bank")
    assertNotNull(result, "Failed to parse $bank notification")
}
```

## Performance Considerations

### Memory Management
- Service uses coroutines with `SupervisorJob` for failure isolation
- Database operations are async to avoid blocking UI
- ViewModel uses `StateFlow` with `WhileSubscribed(5000)` to stop collection when not needed

### Database Optimization
```kotlin
// Use Flow for reactive queries
val transactions: Flow<List<Transaction>> = dao.getAllTransactions()

// Use suspend functions for one-time operations
suspend fun getTotal(): Double = dao.getTotalAmount()
```

### Notification Processing
- Only processes notifications from whitelisted apps
- Early return for non-transaction notifications
- Regex matching is optimized with specific patterns first
- Async database insertion prevents blocking

## Security Considerations

### Data Protection
1. **No network access** - App doesn't request INTERNET permission
2. **Local encryption** - Can be added with Room encryption
3. **Card masking** - Full card numbers never stored
4. **No logging of sensitive data** - Production builds should disable detailed logs

### Code Security
```kotlin
// Use ProGuard for release builds
buildTypes {
    release {
        isMinifyEnabled = true
        proguardFiles(
            getDefaultProguardFile("proguard-android-optimize.txt"),
            "proguard-rules.pro"
        )
    }
}
```

### Permission Security
- Service only processes notifications when explicitly enabled by user
- User can revoke access anytime through system settings
- App handles permission revocation gracefully

## Troubleshooting

### Common Issues

**Service Not Receiving Notifications:**
1. Check if permission is enabled in settings
2. Verify service is running: `adb shell dumpsys notification_listener`
3. Restart device to refresh notification listener services
4. Check logs: `adb logcat | grep BankNotificationListener`

**Regex Not Matching:**
1. Log the full notification text
2. Test patterns in regex testing tool
3. Add new pattern to `NotificationParser`
4. Test with real notification

**Database Errors:**
1. Clear app data and reinstall
2. Check Room database version
3. Verify entity annotations
4. Review migration strategy

## Code Quality

### Ktlint Configuration
```kotlin
// build.gradle.kts
plugins {
    id("org.jlleitschuh.gradle.ktlint") version "11.6.1"
}
```

### Code Documentation
- All public functions have KDoc comments
- Complex regex patterns are explained
- Architecture decisions are documented
- Examples provided for key features

---

For more information, see [README.md](README.md)

