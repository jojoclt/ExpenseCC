# Merchant/Place Extraction - Feature Summary

## ✅ Feature Added: Extract Merchant/Place from Notifications

### What's New?
You can now configure regex patterns to extract the **merchant or place** where the transaction occurred (e.g., "Starbucks", "Walmart", "Shell Gas Station").

---

## 🎯 How It Works

### Automatic Extraction Flow:
1. **Bank notification arrives**: "Card 1234 charged $50 at Starbucks"
2. **App extracts merchant**: Uses your custom regex pattern
3. **Transaction saved**: Includes merchant = "Starbucks"
4. **Displays everywhere**: Transaction card, notifications, search

---

## 🛠️ Configuration

### Setting Up Merchant Regex:

1. **Go to Settings** → Select Banking Apps
2. **Select your bank app** (checkbox)
3. **Click ⚙️ settings icon**
4. **Scroll to "Merchant/Place" section**
5. **Toggle ON**
6. **Enter regex pattern**

### Example Patterns:

#### Pattern 1: "at [merchant]" format
```regex
at ([A-Za-z\s]+)
```
**Matches:**
- "Card charged at **Starbucks**"
- "Transaction at **Walmart Supercenter**"
- "Payment at **Shell Gas**"

#### Pattern 2: "from [merchant]" format
```regex
from ([A-Za-z\s]+)
```
**Matches:**
- "Payment from **Amazon**"
- "Charge from **Netflix**"

#### Pattern 3: "on [merchant]" format
```regex
on ([A-Za-z0-9\s]+(?:\.com)?)
```
**Matches:**
- "Purchase on **Amazon.com**"
- "Transaction on **eBay**"

#### Pattern 4: Complex pattern with special chars
```regex
(?:at|from|on)\s+([A-Za-z0-9\s\-\.']+?)(?:\s+for|\s+of|$)
```
**Matches:**
- "at **McDonald's**"
- "from **7-Eleven**"
- "on **Best Buy**"

---

## 📱 Where Merchant Appears

### 1. Transaction Card
```
💳 ****1234
💵 $50.00
🏪 Starbucks          ← Merchant shows with store icon
🛒 Morning coffee
🏷️ Food & Dining | Dec 15, 2024
```

### 2. Transaction Notification
```
Transaction Recorded

From app: Chase Mobile
Merchant: Starbucks   ← Shows in notification
Card ending: ****1234
Amount: $50.00
```

Or shorter version:
```
Transaction Recorded
$50.00 at Starbucks   ← Merchant in content text
```

### 3. Search Results
Search for "Starbucks" → finds all transactions at Starbucks

---

## 🧪 Testing Your Regex

### Built-in Tester:

1. **Configure merchant regex**
2. **Click "Test Regex Patterns"**
3. **Enter sample text**: 
   ```
   Card 1234 charged $50 at Starbucks Coffee
   ```
4. **Click "Test"**
5. **See results**:
   ```
   ✓ Card: 1234
   ✓ Amount: 50
   ✓ Merchant: Starbucks Coffee
   ```

---

## 💡 Example Notification Formats

### Format 1: Indian Banks (typical)
```
Notification: "A/c XX1234 debited with Rs.500 at Big Bazaar"
Regex: at ([A-Za-z\s]+)
Result: merchant = "Big Bazaar"
```

### Format 2: US Banks (Chase, BOA)
```
Notification: "Your card ending 5678 charged $75.50 from Walmart"
Regex: from ([A-Za-z\s]+)
Result: merchant = "Walmart"
```

### Format 3: Online Services
```
Notification: "Card ****9012 charged $12.99 for Netflix subscription"
Regex: for ([A-Za-z]+)
Result: merchant = "Netflix"
```

### Format 4: Gas Stations
```
Notification: "Purchased fuel Rs.2500 at Shell Petrol Station"
Regex: at ([A-Za-z\s]+?)(?:\s+for|$)
Result: merchant = "Shell Petrol Station"
```

---

## 🎨 Visual Example

### Before (No Merchant):
```
┌────────────────────────────────┐
│ 💳 ****1234                    │
│                                │
│ $50.00                         │
│                                │
│ 🏷️ Food & Dining               │
│ Dec 15, 2024 10:30            │
└────────────────────────────────┘
```

### After (With Merchant):
```
┌────────────────────────────────┐
│ 💳 ****1234                    │
│                                │
│ $50.00                         │
│ 🏪 Starbucks                   │ ← NEW!
│ 🛒 Morning coffee              │
│ 🏷️ Food & Dining               │
│ Dec 15, 2024 10:30            │
└────────────────────────────────┘
```

---

## 🔧 Technical Details

### Database Changes:
```sql
-- Transaction table updated
ALTER TABLE transactions 
ADD COLUMN merchant TEXT DEFAULT '';

-- App regex patterns table updated
ALTER TABLE app_regex_patterns
ADD COLUMN merchantRegex TEXT DEFAULT '';
ADD COLUMN merchantEnabled INTEGER DEFAULT 0;
```

**Database Version:** 3 → 4

### Extraction Flow:
```kotlin
// In CustomNotificationParser
if (pattern.merchantEnabled && pattern.merchantRegex.isNotBlank()) {
    merchant = extractWithRegex(text, pattern.merchantRegex) ?: ""
}

Transaction(
    // ...existing fields...
    merchant = merchant
)
```

### Display Priority:
1. **Merchant** (bold, primary color) - most prominent
2. Item Name (if added manually)
3. Category and timestamp

---

## 📊 Use Cases

### Use Case 1: Track Favorite Restaurants
```
Configure: at ([A-Za-z\s]+)
Result: All transactions show restaurant names
Search: "Olive Garden" → See all visits
Benefit: Track dining frequency
```

### Use Case 2: Gas Station Tracking
```
Configure: at ([A-Za-z\s]+(?:Petrol|Gas|Station))
Result: "Shell Petrol", "BP Gas Station"
Benefit: Track fuel expenses by station
```

### Use Case 3: Online Subscriptions
```
Configure: for ([A-Za-z]+)
Result: "Netflix", "Spotify", "Amazon Prime"
Benefit: See all subscription charges
```

### Use Case 4: Grocery Stores
```
Configure: at ([A-Za-z\s]+)
Result: "Walmart", "Target", "Kroger"
Filter by: Category = "Groceries"
Benefit: Compare grocery spending by store
```

---

## 🎯 Benefits

### For Users:
1. **Instant Recognition** - See where money was spent
2. **Better Memory** - Remember transactions easier
3. **Powerful Search** - Find by merchant name
4. **Detailed Tracking** - Know spending patterns per merchant

### For Budgeting:
- Track how much spent at specific merchants
- Compare prices between stores
- Identify frequent purchases
- Better expense categorization

### For Analysis:
- Monthly spending per merchant
- Favorite restaurants/stores
- Subscription tracking
- Fuel expense by station

---

## ✨ Advanced Patterns

### Pattern for Multiple Formats:
```regex
(?:at|from|on|to|for)\s+([A-Za-z0-9\s\-\.,'&]+?)(?:\s+for|\s+on|\s+at|$)
```
**Handles:**
- "at McDonald's"
- "from Amazon.com"
- "on eBay"
- "to Netflix"
- "for Spotify"

### Pattern for Merchant with Location:
```regex
at\s+([A-Za-z\s]+),?\s*([A-Za-z\s]+)?
```
**Extracts:**
- "at Starbucks, Downtown" → "Starbucks, Downtown"
- "at Walmart Supercenter" → "Walmart Supercenter"

### Pattern for URLs:
```regex
(?:on|at|from)\s+([\w\-]+\.com)
```
**Extracts:**
- "on amazon.com" → "amazon.com"
- "from netflix.com" → "netflix.com"

---

## 🔍 Search Examples

With merchant extraction, you can search:

### By Merchant Name:
- Search: "Starbucks" → All Starbucks transactions
- Search: "Walmart" → All Walmart purchases
- Search: "Shell" → All gas at Shell

### By Category + Merchant:
- Filter: Category = "Food & Dining"
- Search: "McDonald's"
- Result: All McDonald's meals

### By Card + Merchant:
- Filter: Card = ****1234
- Search: "Amazon"
- Result: All Amazon purchases on that card

---

## 📝 Best Practices

### 1. Test Before Enabling
- Use the built-in tester
- Try with real notification examples
- Verify merchant is extracted correctly

### 2. Keep Patterns Simple
- Start with basic patterns
- Add complexity only if needed
- Test each change

### 3. Consider Edge Cases
- Merchant names with apostrophes (McDonald's)
- Multiple word names (Best Buy, Whole Foods)
- Special characters (7-Eleven, AT&T)

### 4. Use Capture Groups
- Always use `()` to capture the merchant
- First group is what gets extracted
- Example: `at ([A-Za-z\s]+)` captures the merchant

---

## 🚀 Future Enhancements

Potential improvements:
- [ ] Auto-categorize based on merchant
- [ ] Merchant logo display
- [ ] Merchant spending analytics
- [ ] Merchant visit frequency
- [ ] Favorite merchants list
- [ ] Budget alerts per merchant

---

## ✅ Summary

**Feature:** Merchant/Place extraction via custom regex  
**Status:** ✅ FULLY IMPLEMENTED  
**Database Version:** 4  
**Shows In:** Transaction cards, notifications, search  

**Configuration:**
```
Settings → Select Banking Apps → 
Enable app → Click ⚙️ → 
Enable "Merchant/Place" → 
Enter regex → Test → Save
```

**Example Regex:**
```regex
at ([A-Za-z\s]+)
```

**Result:**
- Automatically extracts merchant from notifications
- Displays prominently with 🏪 icon
- Searchable and filterable
- Shows in transaction notifications

**Perfect For:**
- Restaurant tracking
- Gas station expenses
- Online subscriptions
- Store comparisons
- Spending patterns

---

**Now you can see exactly where every dollar was spent!** 🏪

