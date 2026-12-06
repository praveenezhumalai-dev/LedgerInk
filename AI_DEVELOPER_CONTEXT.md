# SpendTracker (Ledger Ink) - AI Developer Context & Architecture Reference

> **Purpose**: This document provides a complete technical blueprint of the SpendTracker Android application. Feed this file into any AI assistant or model to establish full context of the project architecture, data models, domain engines, UI components, and design philosophy when continuing development.

---

## 1. Project Overview & Core Philosophy

- **App Name**: SpendTracker (UI brand: *Ledger Ink*)
- **Platform**: Android 8.0+ (API 26 to 37), minSdk 26, compileSdk/targetSdk 37.
- **Primary Design Concept**: Offline-first, privacy-first personal finance tracker with an **E-Ink-inspired monochrome Material 3 interface**.
- **Privacy Guarantee**: 
  - **No Internet Permission**: The app requests zero network access in `AndroidManifest.xml`.
  - **100% On-Device Processing**: SMS parsing, receipt OCR (ML Kit), transaction categorization, voice command translation, and rule matching execute entirely locally.
  - **Local Persistence**: All transactions, debts, balances, and rules are stored in a local Room database (`LedgerDatabase`).

---

## 2. Tech Stack & Dependencies

Defined in `app/build.gradle.kts`:
- **Language**: Kotlin 1.9+ / 2.0 with Kotlin Coroutines & Flow (`kotlinx-coroutines-android:1.8.1`).
- **UI Toolkit**: Jetpack Compose (BOM `2024.10.01`), Material 3, Material Icons Extended.
- **Navigation**: `androidx.navigation:navigation-compose:2.8.3`.
- **Lifecycle & State**: `lifecycle-viewmodel-compose:2.8.7`, `lifecycle-runtime-compose:2.8.7`.
- **Database**: Room Database (`2.7.1`) with KSP compiler (`androidx.room:room-runtime`, `androidx.room:room-ktx`, `androidx.room:room-compiler`).
- **Dependency Injection**: Dagger Hilt (`2.60.1`).
- **Background Tasks**: WorkManager (`androidx.work:work-runtime-ktx:2.9.1`).
- **On-Device OCR**: ML Kit Text Recognition (`com.google.mlkit:text-recognition:16.0.1`).
- **Security / Auth**: `androidx.biometric:biometric:1.1.0` (optional app lock).
- **Export**: Apache POI (`org.apache.poi:poi` & `poi-ooxml:5.2.5`) for Excel/CSV spreadsheet generation.
- **Testing**: JUnit 4, JUnit 5 (Jupiter), JUnit Platform Launcher.

---

## 3. Package Structure & Clean Architecture

Root package: `com.example.spendtracker`

```
com.example.spendtracker/
├── LedgerApplication.kt                 # Application class annotated with @HiltAndroidApp
├── MainActivity.kt                      # Single activity hosting NavHost & Biometric prompt
├── Transaction.kt                       # Core legacy / shared transaction data structures
├── TransactionAnalyzer.kt               # Transaction analysis utilities
├── SpendBarChartView.kt                 # Custom chart view (legacy View interop)
├── CategoryDistributionBarView.kt       # Custom chart view (legacy View interop)
│
├── core/
│   ├── di/                              # Hilt modules (LedgerModule.kt)
│   ├── format/                          # MoneyFormatter.kt (Rupee formatting, masking)
│   └── theme/                           # Color.kt, Theme.kt, Type.kt (Monochrome M3 theme)
│
├── data/
│   ├── local/                           # Room Database, DAOs (15 DAOs), Entities (17 Entities), Views
│   ├── reminder/                        # DebtReminderScheduler & DebtReminderWorker (WorkManager)
│   └── repository/                      # LedgerRepositoryImpl, BalanceRepositoryImpl, DebtRepositoryImpl
│
├── domain/
│   ├── engine/                          # Business logic engines (SMS parsers, categorizers, rules, OCR, voice)
│   ├── export/                          # LedgerExporter (CSV / Excel export)
│   ├── model/                           # Domain models, enums (TransactionCategory, TransactionType, etc.)
│   ├── repository/                      # Repository interfaces
│   └── usecase/                         # AddTransactionUseCase, ProcessSmsUseCase
│
└── presentation/
    ├── components/                      # EInkComponents, MonochromeChartKit, FintechComponents
    ├── navigation/                      # Screen.kt (Navigation route definitions)
    └── screens/                         # Compose screens (Dashboard, Ledger, Lending, Reports, Settings, etc.)
```

---

## 4. Key Domain Engines (`com.example.spendtracker.domain.engine`)

SpendTracker features a sophisticated suite of specialized deterministic and on-device parsing engines:
1. **SMS & Classification**:
   - `StrictSmsClassifier` & `IndianBankSmsParser`: Parses Indian banking SMS messages (UPI, NEFT, IMPS, RTGS, card spends, ATM withdrawals) with high precision while ignoring promotional, OTP, and conditional messages.
   - `DuplicateDetectionEngine` & `TransactionFingerprint`: Prevents duplicate entries using persistent fingerprints, SMS IDs, and account/amount/date matching.
   - `TransactionRuleEngine`: User-defined multi-condition rules (SMS, receiver, merchant, UPI ID, amount, date) with boolean logic (ALL, ANY, NONE, custom formulas).
2. **Categorization & NLP**:
   - `IndianTransactionCategorizer`: On-device merchant and description categorization with confidence scores.
   - `VoiceCommandParser` & `TamilVoiceCommandTranslator`: Translates voice input (English and Tamil) into structured transaction data.
   - `ReceiptOcrScanner` & `ReceiptLineItemParser`: Scans receipts using ML Kit OCR to extract merchants, totals, and line items.
3. **Financial Calculation & Reports**:
   - `BalanceLedgerEngine`, `BalanceAccountMatcher`, `BalanceSmsParser`: Derives bank account balances strictly from newest unsuppressed SMS readings (never estimated from transaction sums).
   - `LedgerTotalsEngine`, `SpendingChartEngine`, `ReportComparisonEngine`: Computes net positions, period comparisons (week/month/year), and category spending trends.
   - `DebtLedgerCalculator`: Manages lent/borrowed balances, repayments, and due-date calculations.

---

## 5. Database Schema (Room)

- **Database Class**: `LedgerDatabase`
- **Key Entities**:
  - `TransactionEntity`: Posted transactions (amount, type, category, merchant, date, masked accounts, UPI IDs, raw SMS snippet).
  - `ReviewQueueEntity`: Low-confidence SMS entries awaiting user approval.
  - `BalanceAccountEntity` & `BalanceEventEntity`: Bank accounts and SMS balance readings.
  - `DebtRecordEntity` & `DebtPaymentEntity`: Personal lending/borrowing records and repayment history.
  - `TransactionRuleEntity`: Custom user-defined categorization and filtering rules.
  - `MerchantCategoryMappingEntity`, `DismissedSmsEntity`, `TransactionFingerprintEntity`, `UserSettingsEntity`, etc.

---

## 6. Presentation Layer & UI Architecture

- **Main Navigation (`Screen.kt`)**:
  - **Home (Dashboard)**: Monthly monochrome budget ring, today's totals, masked bank balances, recent entries, top spending categories, and SMS pull-to-refresh / full sync.
  - **Ledger**: Search, filter (type, date range, advanced), category allocation, and list inspection. Tapping rows shows unmasked details, original SMS, and similar transactions.
  - **Lending**: Track lent vs. borrowed amounts, due dates, partial/full repayments, reminders.
  - **Reports**: Financial health, period comparisons (Week / Month / Year), top receivers, and large transactions.
  - **Settings**: Dark/light toggle, monthly budget, fixed categories (Rent, Bills, EMI), CSV export, biometric lock, and data purge.
- **Design System**:
  - `MonochromeChartKit` & `EInkComponents`: Custom E-Ink / monochrome UI components designed for readability, clean borders, and high contrast without heavy color reliance.
- **ViewModels**:
  - `LedgerViewModel`: Central ViewModel orchestrating transactions, filters, SMS sync triggers, rule management, and UI state flows.

---

## 7. Guidelines for AI-Assisted Development

When writing code or refactoring in this codebase:
1. **Preserve Offline-First & Privacy**: Do not introduce internet dependencies, cloud storage, or third-party analytics SDKs. All processing must remain local.
2. **Adhere to Clean Architecture**: Keep business logic in `domain/engine` or `domain/usecase`, data access in `data/`, and UI in `presentation/screens` and `presentation/components`.
3. **Compose & Material 3**: Build new UI screens using Jetpack Compose and Material 3, maintaining consistency with the E-Ink monochrome aesthetic (`core/theme`).
4. **Room & Coroutines**: Ensure database operations use Room transactions and Dispatchers.IO via Kotlin coroutines/Flow.
5. **Testing**: Write unit tests using JUnit 5 and verify build compilation after changes.
