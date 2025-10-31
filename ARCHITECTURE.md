# Architecture Diagram - Expense Tracker

## System Architecture

```
┌─────────────────────────────────────────────────────────────────────┐
│                         USER INTERFACE LAYER                         │
│                        (Jetpack Compose)                             │
├─────────────────────────────────────────────────────────────────────┤
│                                                                       │
│  ┌───────────────────┐  ┌──────────────┐  ┌────────────────────┐   │
│  │ TransactionsScreen│  │SettingsScreen│  │BankAppSelection    │   │
│  │                   │  │              │  │Screen              │   │
│  │ • Transaction list│  │ • Permissions│  │ • App list        │   │
│  │ • Search/filter   │  │ • Privacy    │  │ • Search          │   │
│  │ • Categorization  │  │ • Setup info │  │ • Selection       │   │
│  └───────┬───────────┘  └──────┬───────┘  └────────┬───────────┘   │
│          │                     │                    │               │
└──────────┼─────────────────────┼────────────────────┼───────────────┘
           │                     │                    │
           ▼                     ▼                    ▼
┌─────────────────────────────────────────────────────────────────────┐
│                        VIEWMODEL LAYER                               │
├─────────────────────────────────────────────────────────────────────┤
│                                                                       │
│  ┌──────────────────────────────────────────────────────────────┐   │
│  │              TransactionViewModel                             │   │
│  │                                                               │   │
│  │  • allTransactions: StateFlow<List<Transaction>>             │   │
│  │  • allCategories: StateFlow<List<String>>                    │   │
│  │  • insertTransaction()                                        │   │
│  │  • updateTransaction()                                        │   │
│  │  • deleteTransaction()                                        │   │
│  │  • searchTransactions()                                       │   │
│  └───────────────────────────┬───────────────────────────────────┘   │
│                              │                                       │
└──────────────────────────────┼───────────────────────────────────────┘
                               │
                               ▼
┌─────────────────────────────────────────────────────────────────────┐
│                         DATA LAYER                                   │
├─────────────────────────────────────────────────────────────────────┤
│                                                                       │
│  ┌──────────────────────────────────────────────────────────────┐   │
│  │              TransactionRepository                            │   │
│  │                                                               │   │
│  │  Provides clean API for data access                          │   │
│  └───────────────────────────┬───────────────────────────────────┘   │
│                              │                                       │
│         ┌────────────────────┼─────────────────────┐                │
│         ▼                    ▼                     ▼                │
│  ┌──────────────┐    ┌──────────────┐    ┌─────────────────┐      │
│  │TransactionDAO│    │PreferencesMan│    │TransactionDB    │      │
│  │              │    │ager          │    │(Room)           │      │
│  │ • getAll()   │    │              │    │                 │      │
│  │ • insert()   │    │ • selected   │    │ transactions    │      │
│  │ • update()   │    │   BankApps   │    │ table           │      │
│  │ • delete()   │    │ • add()      │    │                 │      │
│  │ • search()   │    │ • remove()   │    │ (SQLite)        │      │
│  └──────────────┘    └──────────────┘    └─────────────────┘      │
│                       (DataStore)                                   │
└─────────────────────────────────────────────────────────────────────┘


┌─────────────────────────────────────────────────────────────────────┐
│                    BACKGROUND SERVICE LAYER                          │
├─────────────────────────────────────────────────────────────────────┤
│                                                                       │
│  ┌──────────────────────────────────────────────────────────────┐   │
│  │         BankNotificationListenerService                       │   │
│  │                                                               │   │
│  │  Extends NotificationListenerService                         │   │
│  │                                                               │   │
│  │  1. onNotificationPosted()                                   │   │
│  │     ↓                                                         │   │
│  │  2. Check if from selected banking app                       │   │
│  │     ↓                                                         │   │
│  │  3. Extract notification text                                │   │
│  │     ↓                                                         │   │
│  │  4. Validate transaction keywords                            │   │
│  │     ↓                                                         │   │
│  │  5. Parse with NotificationParser                            │   │
│  │     ↓                                                         │   │
│  │  6. Save to database via repository                          │   │
│  └───────────────────────────┬───────────────────────────────────┘   │
│                              │                                       │
└──────────────────────────────┼───────────────────────────────────────┘
                               │
                               ▼
┌─────────────────────────────────────────────────────────────────────┐
│                        UTILITY LAYER                                 │
├─────────────────────────────────────────────────────────────────────┤
│                                                                       │
│  ┌──────────────────┐  ┌─────────────────┐  ┌─────────────────┐    │
│  │NotificationParser│  │PermissionUtils  │  │   AppUtils      │    │
│  │                  │  │                 │  │                 │    │
│  │ • Regex patterns │  │ • Check access  │  │ • Get installed │    │
│  │ • Card extraction│  │ • Open settings │  │ • Suggest banks │    │
│  │ • Amount parsing │  │                 │  │ • Known apps    │    │
│  │ • Currency detect│  │                 │  │                 │    │
│  └──────────────────┘  └─────────────────┘  └─────────────────┘    │
│                                                                       │
└─────────────────────────────────────────────────────────────────────┘


┌─────────────────────────────────────────────────────────────────────┐
│                      ANDROID SYSTEM                                  │
├─────────────────────────────────────────────────────────────────────┤
│                                                                       │
│  ┌──────────────────┐         ┌────────────────────────────────┐    │
│  │ Notification     │  ────▶  │  BankNotificationListener      │    │
│  │ System           │         │  Service (Our App)             │    │
│  │                  │         │                                │    │
│  │ Broadcasts all   │         │  Receives only if user         │    │
│  │ notifications    │         │  enabled in system settings    │    │
│  └──────────────────┘         └────────────────────────────────┘    │
│                                                                       │
└─────────────────────────────────────────────────────────────────────┘
```

## Data Flow

### Flow 1: Notification Processing (Automatic)
```
Banking App
    ↓ (Posts notification)
Android System
    ↓ (Broadcasts to enabled listeners)
BankNotificationListenerService
    ↓ (Checks if app is selected)
PreferencesManager
    ↓ (If selected, continue)
NotificationParser
    ↓ (Extract card & amount using regex)
TransactionRepository
    ↓ (Save transaction)
Room Database
    ↓ (Emit via Flow)
TransactionViewModel
    ↓ (Update StateFlow)
TransactionsScreen
    ↓ (Show in UI)
User sees transaction automatically!
```

### Flow 2: Manual Categorization
```
User clicks "Change Category" on transaction
    ↓
CategorySelectionDialog shows
    ↓
User selects category
    ↓
viewModel.updateTransactionCategory()
    ↓
TransactionRepository.updateTransaction()
    ↓
Room Database updates
    ↓
Flow emits updated list
    ↓
UI automatically refreshes
```

### Flow 3: App Selection
```
User opens Settings
    ↓
Clicks "Select Banking Apps"
    ↓
BankAppSelectionScreen loads
    ↓
AppUtils.getSuggestedBankingApps()
    ↓
Shows filtered list
    ↓
User checks/unchecks apps
    ↓
PreferencesManager.addBankApp() / removeBankApp()
    ↓
DataStore persists selection
    ↓
Flow emits to BankNotificationListenerService
    ↓
Service updates selectedBankApps set
    ↓
Now monitors only selected apps
```

## Key Design Patterns

### 1. MVVM (Model-View-ViewModel)
```
View (Compose UI) ──▶ ViewModel ──▶ Repository ──▶ Data Sources
       ▲                  │
       └──────────────────┘
           (StateFlow)
```

### 2. Repository Pattern
```
TransactionRepository
    │
    ├── TransactionDAO (Room)
    ├── PreferencesManager (DataStore)
    └── Clean API abstraction
```

### 3. Observer Pattern
```
Database Changes
    ↓ (Room Flow)
Repository
    ↓ (Flow)
ViewModel
    ↓ (StateFlow)
UI
    ↓ (collectAsState)
Automatic UI updates
```

### 4. Singleton Pattern
```
TransactionDatabase.getDatabase()
    └── Returns same instance always
    └── Thread-safe with synchronized
```

## Technology Stack

```
┌─────────────────────────────────────┐
│         Presentation Layer          │
│  • Jetpack Compose                  │
│  • Material Design 3                │
│  • Navigation Compose               │
└─────────────────────────────────────┘
┌─────────────────────────────────────┐
│           Logic Layer               │
│  • Kotlin Coroutines                │
│  • Flow / StateFlow                 │
│  • ViewModel                        │
└─────────────────────────────────────┘
┌─────────────────────────────────────┐
│           Data Layer                │
│  • Room Database (SQLite)           │
│  • DataStore (SharedPreferences)    │
│  • Repository Pattern               │
└─────────────────────────────────────┘
┌─────────────────────────────────────┐
│         System Integration          │
│  • NotificationListenerService      │
│  • Android Permissions              │
│  • PackageManager                   │
└─────────────────────────────────────┘
```

## Security & Privacy Architecture

```
┌──────────────────────────────────────────────┐
│              Privacy Layers                  │
├──────────────────────────────────────────────┤
│                                              │
│  1. User Control Layer                       │
│     • Manual app selection                   │
│     • Can disable anytime                    │
│     • Clear what's monitored                 │
│                                              │
│  2. Data Masking Layer                       │
│     • Card numbers masked (****1234)         │
│     • No full card numbers stored            │
│     • No CVV or PIN captured                 │
│                                              │
│  3. Local Storage Layer                      │
│     • Room database (local only)             │
│     • No internet permission                 │
│     • No external transmission               │
│                                              │
│  4. Permission Layer                         │
│     • Explicit user consent required         │
│     • System-level notification access       │
│     • Revocable at any time                  │
│                                              │
└──────────────────────────────────────────────┘
```

## Component Dependencies

```
MainActivity
    └── TransactionViewModel
            └── TransactionRepository
                    ├── TransactionDAO
                    │       └── TransactionDatabase
                    └── Room

BankNotificationListenerService
    ├── TransactionRepository (same as above)
    ├── PreferencesManager
    │       └── DataStore
    └── NotificationParser

SettingsScreen
    ├── PermissionUtils
    └── PreferencesManager

BankAppSelectionScreen
    ├── PreferencesManager
    └── AppUtils
            └── PackageManager (Android System)
```

---

This architecture ensures:
- ✅ Separation of concerns
- ✅ Testability
- ✅ Maintainability
- ✅ Scalability
- ✅ Privacy & Security
- ✅ Reactive UI updates
- ✅ Efficient data flow

