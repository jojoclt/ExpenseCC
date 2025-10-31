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
import androidx.compose.ui.unit.dp
import us.jojonosaur.cctracker.data.Transaction
import java.text.SimpleDateFormat
import java.util.*

/**
 * Dialog for editing all transaction fields.
 * Allows user to modify amount, card, merchant, item name, time, etc.
 */
@Composable
fun EditTransactionDialog(
    transaction: Transaction,
    onSave: (Transaction) -> Unit,
    onDismiss: () -> Unit
) {
    var amount by remember { mutableStateOf(transaction.amount.toString()) }
    var currency by remember { mutableStateOf(transaction.currency) }
    var cardNumber by remember { mutableStateOf(transaction.cardNumber) }
    var merchant by remember { mutableStateOf(transaction.merchant) }
    var itemName by remember { mutableStateOf(transaction.itemName) }
    var category by remember { mutableStateOf(transaction.category) }

    // Date and time
    val calendar = remember {
        Calendar.getInstance().apply { timeInMillis = transaction.timestamp }
    }
    var year by remember { mutableStateOf(calendar.get(Calendar.YEAR)) }
    var month by remember { mutableStateOf(calendar.get(Calendar.MONTH)) }
    var day by remember { mutableStateOf(calendar.get(Calendar.DAY_OF_MONTH)) }
    var hour by remember { mutableStateOf(calendar.get(Calendar.HOUR_OF_DAY)) }
    var minute by remember { mutableStateOf(calendar.get(Calendar.MINUTE)) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Edit, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Edit Transaction")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Amount
                OutlinedTextField(
                    value = amount,
                    onValueChange = {
                        // Only allow numbers and decimal point
                        if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d*$"))) {
                            amount = it
                        }
                    },
                    label = { Text("Amount") },
                    leadingIcon = {
                        Text(
                            text = currency,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                // Currency
                OutlinedTextField(
                    value = currency,
                    onValueChange = { if (it.length <= 3) currency = it },
                    label = { Text("Currency Symbol") },
                    leadingIcon = { Icon(Icons.Default.MonetizationOn, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("$, ₹, €, £") }
                )

                // Card Number
                OutlinedTextField(
                    value = cardNumber,
                    onValueChange = { cardNumber = it },
                    label = { Text("Card Number") },
                    leadingIcon = { Icon(Icons.Default.CreditCard, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("****1234") }
                )

                // Merchant
                OutlinedTextField(
                    value = merchant,
                    onValueChange = { merchant = it },
                    label = { Text("Merchant/Place") },
                    leadingIcon = { Icon(Icons.Default.Store, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("e.g., Starbucks") }
                )

                // Item Name
                OutlinedTextField(
                    value = itemName,
                    onValueChange = { itemName = it },
                    label = { Text("Item/Description") },
                    leadingIcon = { Icon(Icons.Default.ShoppingCart, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2,
                    placeholder = { Text("What you purchased") }
                )

                // Category
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category") },
                    leadingIcon = { Icon(Icons.Default.Label, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("e.g., Food & Dining") }
                )

                Divider()

                // Date and Time Section
                Text(
                    text = "Date & Time",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 8.dp)
                )

                // Date Display and Button
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { showDatePicker = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CalendarToday, contentDescription = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Date",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = formatDate(year, month, day),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                        Icon(Icons.Default.Edit, contentDescription = null)
                    }
                }

                // Time Display and Button
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { showTimePicker = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AccessTime, contentDescription = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Time",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = formatTime(hour, minute),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                        Icon(Icons.Default.Edit, contentDescription = null)
                    }
                }

                // Info card for split payments
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "💡 Tip: For split payments, adjust the amount to your share. " +
                                    "Original: ${transaction.currency}${String.format("%.2f", transaction.amount)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amountValue = amount.toDoubleOrNull()
                    if (amountValue != null && amountValue > 0 && cardNumber.isNotBlank()) {
                        // Create calendar with new date/time
                        val newCalendar = Calendar.getInstance().apply {
                            set(year, month, day, hour, minute, 0)
                            set(Calendar.MILLISECOND, 0)
                        }

                        val updatedTransaction = transaction.copy(
                            amount = amountValue,
                            currency = currency,
                            cardNumber = cardNumber,
                            merchant = merchant,
                            itemName = itemName,
                            category = category,
                            timestamp = newCalendar.timeInMillis
                        )
                        onSave(updatedTransaction)
                    }
                },
                enabled = amount.toDoubleOrNull() != null &&
                         amount.toDoubleOrNull()!! > 0 &&
                         cardNumber.isNotBlank()
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )

    // Date Picker Dialog
    if (showDatePicker) {
        DatePickerDialog(
            year = year,
            month = month,
            day = day,
            onDateSelected = { newYear, newMonth, newDay ->
                year = newYear
                month = newMonth
                day = newDay
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }

    // Time Picker Dialog
    if (showTimePicker) {
        TimePickerDialog(
            hour = hour,
            minute = minute,
            onTimeSelected = { newHour, newMinute ->
                hour = newHour
                minute = newMinute
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }
}

@Composable
fun DatePickerDialog(
    year: Int,
    month: Int,
    day: Int,
    onDateSelected: (Int, Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedYear by remember { mutableStateOf(year) }
    var selectedMonth by remember { mutableStateOf(month) }
    var selectedDay by remember { mutableStateOf(day) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Date") },
        text = {
            Column {
                // Year
                OutlinedTextField(
                    value = selectedYear.toString(),
                    onValueChange = {
                        val y = it.toIntOrNull()
                        if (y != null && y in 2000..2100) selectedYear = y
                    },
                    label = { Text("Year") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Month
                OutlinedTextField(
                    value = (selectedMonth + 1).toString(),
                    onValueChange = {
                        val m = it.toIntOrNull()
                        if (m != null && m in 1..12) selectedMonth = m - 1
                    },
                    label = { Text("Month (1-12)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Day
                OutlinedTextField(
                    value = selectedDay.toString(),
                    onValueChange = {
                        val d = it.toIntOrNull()
                        if (d != null && d in 1..31) selectedDay = d
                    },
                    label = { Text("Day (1-31)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = formatDate(selectedYear, selectedMonth, selectedDay),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onDateSelected(selectedYear, selectedMonth, selectedDay)
            }) {
                Text("OK")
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
fun TimePickerDialog(
    hour: Int,
    minute: Int,
    onTimeSelected: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedHour by remember { mutableStateOf(hour) }
    var selectedMinute by remember { mutableStateOf(minute) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Time") },
        text = {
            Column {
                // Hour
                OutlinedTextField(
                    value = selectedHour.toString(),
                    onValueChange = {
                        val h = it.toIntOrNull()
                        if (h != null && h in 0..23) selectedHour = h
                    },
                    label = { Text("Hour (0-23)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Minute
                OutlinedTextField(
                    value = selectedMinute.toString(),
                    onValueChange = {
                        val m = it.toIntOrNull()
                        if (m != null && m in 0..59) selectedMinute = m
                    },
                    label = { Text("Minute (0-59)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = formatTime(selectedHour, selectedMinute),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onTimeSelected(selectedHour, selectedMinute)
            }) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun formatDate(year: Int, month: Int, day: Int): String {
    val calendar = Calendar.getInstance().apply {
        set(year, month, day)
    }
    val sdf = SimpleDateFormat("EEEE, MMMM dd, yyyy", Locale.getDefault())
    return sdf.format(calendar.time)
}

private fun formatTime(hour: Int, minute: Int): String {
    return String.format("%02d:%02d", hour, minute)
}

