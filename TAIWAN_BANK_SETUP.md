# Taiwan DBS Bank - Custom Regex Setup Guide

## Your Notifications Format

```
【星展信用卡刷卡交易】約NT$80元  信用卡號末四碼 7999 於10月31日 20:21 在TWGLOBA...
【星展信用卡網路刷卡交易】約NT$420元  信用卡號末四碼 7999 於10月31日 19:53 在 CITYLINK...
```

---

## Setup Instructions

### Step 1: Find Your Bank App Package Name
1. Enable notification access
2. Receive a transaction notification
3. Check logs or select the app in "Select Banking Apps"

### Step 2: Configure Custom Regex

Go to: **Settings → Select Banking Apps → [Your DBS Bank App] → ⚙️ Settings Icon**

---

## Recommended Configuration (Simplest)

### ✅ Card Number
- **Enable:** ON
- **Regex:** `信用卡號末四碼\s*(\d{4})`
- **Result:** Extracts `7999`

### ✅ Amount
- **Enable:** ON
- **Regex:** `約NT\$(\d+(?:\.\d+)?)元`
- **Result:** Extracts `80`, `420`, `80.50`, `1234.56`, etc.
- **Note:** `\d` only matches digits! Use `\d+(?:\.\d+)?` for decimals

### ⚠️ Currency
- **Enable:** OFF (Leave disabled)
- **Default Currency:** `NT$`
- **Result:** Uses `NT$` for all transactions

### ✅ Merchant/Place
- **Enable:** ON
- **Regex:** `在\s*([A-Za-z\p{Han}]+)`
- **Result:** Extracts `TWGLOBA` or `CITYLINK` or `全聯`
- **Note:** `\p{Han}` matches all Chinese/Han characters (cleaner than `\u4e00-\u9fff`)

---

## Why Disable Currency Regex?

### Problem:
- Your notifications have currency embedded in amount: `約NT$80元`
- Extracting separately is redundant
- You always use `NT$` (Taiwan Dollar)

### Solution:
1. **Disable** the Currency regex toggle
2. Set **Default Currency** to `NT$`
3. All transactions automatically use `NT$`

### Benefits:
- ✅ Simpler setup (3 patterns instead of 4)
- ✅ No need to extract `NT$` separately
- ✅ Consistent currency for all transactions
- ✅ Cleaner regex patterns

---

## Alternative: Extract Everything (If Needed)

If you sometimes have different currencies (unlikely for Taiwan bank), you can extract currency:

### ✅ Currency (Optional)
- **Enable:** ON
- **Regex:** `約(NT\$)`
- **Default Currency:** `NT$`
- **Result:** Extracts `NT$` from notification

---

## Test Your Setup

### In Custom Regex Screen:

1. Click **"Test Regex Patterns"**
2. Paste sample notification:
```
【星展信用卡刷卡交易】約NT$80元  信用卡號末四碼 7999 於10月31日 20:21 在TWGLOBA
```

### Expected Results:
```
✓ Card: 7999
✓ Amount: 80
✗ Currency: No match (disabled)
✓ Merchant: TWGLOBA
```

### With Default Currency Set:
**Transaction will be saved as:**
- Card: ****7999
- Amount: 80
- Currency: **NT$** (from default)
- Merchant: TWGLOBA

---

## How Default Currency Works

### When Currency Regex is DISABLED:
```kotlin
// Parser uses default currency
currency = pattern.defaultCurrency // "NT$"

Transaction(
    amount = 80,
    currency = "NT$", // Uses default
    // ...
)
```

### When Currency Regex is ENABLED but fails:
```kotlin
// Parser tries to extract
val extracted = extractWithRegex(text, currencyRegex)
if (extracted != null) {
    currency = extracted // Use extracted
} else {
    currency = pattern.defaultCurrency // Fall back to default
}
```

---

## Visual Example

### Your Notification:
```
【星展信用卡網路刷卡交易】約NT$420元
信用卡號末四碼 7999
於10月31日 19:53
在 CITYLINK
```

### What Gets Extracted:
```
Card:     7999          (from 信用卡號末四碼 7999)
Amount:   420           (from 約NT$420元)
Currency: NT$           (from default setting)
Merchant: CITYLINK      (from 在 CITYLINK)
```

### Transaction Display:
```
💳 ****7999
💵 NT$420.00
🏪 CITYLINK
🏷️ Uncategorized | Oct 31, 2024 19:53
```

### Notification You Receive:
```
Transaction Recorded
NT$420.00 at CITYLINK

From app: DBS Bank
Merchant: CITYLINK
Card ending: ****7999
Amount: NT$420.00
```

---

## Common Issues & Solutions

### Issue 1: Amount Not Extracted
**Problem:** Regex doesn't match due to different number format

**Solutions:**
```regex
# For amounts with commas: NT$1,234
約NT\$(\d+(?:,\d{3})*)元

# For decimal amounts: NT$80.50
約NT\$(\d+(?:\.\d{2})?)元

# For both:
約NT\$(\d+(?:,\d{3})*(?:\.\d{2})?)元
```

### Issue 2: Merchant Has Spaces
**Problem:** `在 CITYLINK` has space before merchant

**Solution:**
```regex
# Current (works):
在\s*([A-Za-z\p{Han}]+)

# More flexible (allows spaces in merchant name):
在\s*([A-Za-z\p{Han}\s]+?)(?=\s|$)
```

### Issue 3: Chinese Merchant Names
**Problem:** Some merchants have Chinese characters (e.g., `全聯`, `家樂福`)

**Solution:**
```regex
# Already supports Chinese!
在\s*([A-Za-z\p{Han}]+)
# \p{Han} = All Chinese/Han characters (CJK Unified Ideographs)
```

### Issue 4: Card Number Format Different
**Problem:** Different format like `卡號XXXX7999`

**Solution:**
```regex
# Current:
信用卡號末四碼\s*(\d{4})

# Alternative:
卡號[X*\s]*(\d{4})

# Flexible:
(?:信用卡號末四碼|卡號)\s*[X*\s]*(\d{4})
```

---

## Pro Tips

### Tip 1: Keep It Simple
- Only enable patterns you need
- Taiwan bank? Just use default `NT$`
- Don't over-complicate!

### Tip 2: Test First
- Always test in the tester before saving
- Try multiple notification examples
- Verify all parts extract correctly

### Tip 3: Default Currency is Your Friend
- Set it once: `NT$`
- Disable currency regex
- All transactions use `NT$` automatically

### Tip 4: Update Patterns as Needed
- Bank changes notification format? Update regex
- New merchant format? Adjust merchant regex
- Always can edit later!

---

## Summary

### Minimal Setup (Recommended):
```
✅ Card Number:      信用卡號末四碼\s*(\d{4})
✅ Amount:           約NT\$(\d+(?:\.\d+)?)元
❌ Currency:         [DISABLED]
   Default Currency: NT$
✅ Merchant:         在\s*([A-Za-z\p{Han}]+)
```

**Important:** 
- `\d` = digits only (0-9). For decimals, use `\d+(?:\.\d+)?`
- `\p{Han}` = all Chinese/Han characters (better than `\u4e00-\u9fff`)

### Result:
- 3 regex patterns (not 4)
- All transactions automatically use `NT$`
- Clean, simple, works perfectly!

---

**You're ready to track all your DBS Taiwan transactions automatically!** 🎉

