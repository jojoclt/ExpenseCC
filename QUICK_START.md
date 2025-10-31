# Quick Start Guide - Expense Tracker

## 🚀 What's New

### ✅ Fixed: Permission Error
The `BIND_NOTIFICATION_LISTENER_SERVICE` error is now resolved. This permission is automatically granted when users enable notification access in system settings.

### ✅ New Feature: Dynamic Bank App Selection
You can now select which apps to monitor on-the-fly, instead of being limited to hardcoded apps!

---

## 📱 How to Use

### Step 1: Install the App
```
1. Build and install the app
2. Open the app
```

### Step 2: Enable Notification Access ⚠️ **REQUIRED**
```
1. Open Settings screen (gear icon)
2. Tap "Enable Notification Access"
3. Find "Expense Tracker" in the list
4. Toggle ON
5. Accept the warning
6. Return to app
```

**Alternative Path:**
```
Android Settings > Apps > Special app access > Notification access > Expense Tracker > Enable
```

### Step 3: Select Banking Apps 🏦
```
1. In Settings screen, find "Banking Apps" section
2. Tap "Select Banking Apps"
3. You'll see two options:
   
   Option A: Suggested Banking Apps (Recommended)
   - Shows apps filtered by banking keywords
   - Includes: apps with "bank", "pay", "wallet", "finance" in name
   
   Option B: All Apps
   - Toggle "Show All Apps" to see everything installed
   - Search by name or package
   
4. Check the apps you want to monitor
5. Changes save automatically
```

### Step 4: Start Tracking! 💰
```
1. Make a transaction with your selected app
2. When you receive the notification, the app automatically:
   ✓ Extracts card number
   ✓ Extracts amount and currency
   ✓ Saves to local database
   ✓ Shows in transactions list
3. Manually categorize as needed
```

---

## 🎯 Key Features

### 🔍 Smart App Detection
The app automatically suggests banking apps by looking for keywords:
- bank, banking
- pay, payment
- wallet
- finance, financial
- credit, card
- money, transaction
- upi, bhim

### 🔐 Privacy First
- ✓ All data stored locally
- ✓ No internet permission
- ✓ You control which apps to monitor
- ✓ Can disable anytime
- ✓ Card numbers automatically masked

### 🎨 User-Friendly Interface
- Clean Material Design 3 UI
- Search and filter transactions
- Manual categorization
- Custom categories
- Transaction deletion

---

## 🧪 Testing Without Real Transactions

### Test with Messaging Apps:
1. Select a messaging app (SMS, WhatsApp, etc.) in bank app selection
2. Send yourself a message with transaction-like text:
   ```
   Your card xxxx1234 was debited $50.00
   ```
   or
   ```
   Card ending 5678 charged Rs.999.50
   ```
3. Check if it appears in transactions list

### Supported Notification Formats:
```
✓ "Your card xxxx1234 was debited $50.00"
✓ "Card ending 5678 used for Rs.999.50"
✓ "A/c XX1234 debited with $100"
✓ "Spent €75.50 on card ****9012"
✓ "Transaction of ₹1,234 on card ending in 3456"
```

---

## ❓ FAQ

### Q: Why no apps showing in "Suggested Banking Apps"?
**A:** Toggle "Show All Apps" to see everything, then manually select your banking apps.

### Q: Transaction not appearing?
**A:** Check:
1. ✓ Notification access is enabled
2. ✓ The app is selected in "Banking Apps"
3. ✓ Notification text contains transaction keywords
4. ✓ Check logs: `adb logcat | grep BankNotificationListener`

### Q: Can I select non-banking apps?
**A:** Yes! You can select ANY app. Useful for testing with messaging apps.

### Q: How to remove an app from monitoring?
**A:** Go to Settings > Select Banking Apps > Uncheck the app

### Q: Is my data safe?
**A:** Yes! The app:
- Has NO internet permission
- Stores everything locally
- Never transmits data
- You can delete anytime

---

## 🛠️ Troubleshooting

### Issue: "No apps selected" message
**Solution:** Go to Settings > Select Banking Apps > Choose at least one app

### Issue: Service not running
**Solution:** 
1. Disable and re-enable notification access
2. Restart device
3. Check: Settings > Apps > Expense Tracker > Running services

### Issue: Regex not matching
**Solution:**
1. Check notification text format
2. May need to add new regex pattern
3. Report format for pattern improvement

---

## 🎓 Example Use Cases

### Personal Finance Tracking
```
1. Select all your banking apps
2. Let it run for a month
3. Review spending by category
4. Make budget adjustments
```

### Multi-Card Management
```
1. Track multiple cards automatically
2. See which card is used most
3. Categorize by card number
4. Monitor total spending per card
```

### Travel Expense Tracking
```
1. Automatically track travel expenses
2. Categorize as "Travel"
3. Export at end of trip
4. Submit for reimbursement
```

---

## 📊 What Gets Tracked

### Extracted Data:
- 💳 **Card Number**: Last 4 digits (masked for security)
- 💵 **Amount**: Transaction value
- 💱 **Currency**: $, ₹, €, £, etc.
- 🏷️ **Category**: Default "Uncategorized" (you categorize later)
- 🕐 **Timestamp**: When detected
- 📝 **Raw Text**: Original notification (for reference)
- 📱 **Bank App**: Which app it came from

### Not Tracked:
- ✗ Card verification value (CVV)
- ✗ Full card numbers
- ✗ PINs or passwords
- ✗ Personal information
- ✗ Location data

---

## 🎉 That's It!

You're all set to automatically track your expenses. The app runs in the background and works silently. You just need to occasionally categorize transactions.

**Pro Tip:** Set a reminder to categorize transactions weekly for best results!

---

**Need Help?** Check the detailed documentation:
- 📖 [README.md](README.md) - Full documentation
- 🔧 [TECHNICAL_DOCS.md](TECHNICAL_DOCS.md) - Technical details
- 📝 [CHANGES_SUMMARY.md](CHANGES_SUMMARY.md) - Recent changes

