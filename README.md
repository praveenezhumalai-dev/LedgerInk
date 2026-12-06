# Spend Tracker

A privacy-first Android finance app with an E-Ink-inspired monochrome interface. Its fixed navigation includes Home, Ledger, Lending, Reports, and Settings. Transactions and personal debt records stay on-device; the app supports offline repayments and local due-date reminders, global search and notifications, voice entry, on-device receipt OCR, analytics, and CSV exports.

## Privacy

- Receipt OCR uses the bundled ML Kit text-recognition model and processes a user-selected image on-device.
- SMS is not read in the background. With SMS permission already granted, the app checks for messages newer than its last successful sync when it starts or returns to the foreground. The first automatic scan is limited to the last 24 hours. SYNC SMS manually scans the full inbox; persistent fingerprints prevent duplicates. Inbox provider IDs, transaction fingerprints, and sync audit data stay on-device.
- SMS text is parsed on-device. Imported transactions, review items, and bank-balance reports retain their source message locally for inspection.
- Transaction categories use on-device merchant, UPI-handle, description, amount/date, recurrence, and correction-history signals. Category confidence is stored with each transaction; recurring patterns require similar merchant, amount, and date matches across multiple months. When changing a category, choose whether to apply it only to that transaction, remember it for future transactions, or also reclassify matching existing transactions. All mappings and history stay local. The fallback is deterministic heuristics, not an AI model, and no transaction data is sent to an AI service.
- User-defined transaction rules support multiple SMS, receiver, merchant, UPI ID, sender, bank, amount, date, and category conditions with ALL, ANY, NONE, or custom boolean logic. Rules can target existing and/or future imports, respect manual category locks, resolve conflicts by rule priority and age, and undo existing-transaction applications for 30 seconds. Rule definitions, match statistics, and undo snapshots stay in the local Room database.
- Lower-confidence SMS matches are reviewed on a separate Approvals screen opened from Ledger; the Ledger screen shows only the pending count and scan status.
- The app has no network permission and does not upload data.
- Optional app lock uses AndroidX BiometricPrompt and requires enrolled device biometrics before it can be enabled.

## Build

Open this folder in Android Studio with JDK 17 and Android SDK 37 installed, then build and run the `app` configuration. Hilt provides app dependencies and Room stores the ledger locally. Grant SMS permission on the device only if you choose to use inbox scanning. Manual entry, voice entry, and receipt scanning do not require SMS permission.

Google Play restricts SMS permissions to apps that meet its eligible use cases and policy requirements. This starter is intended for local development/testing; Play distribution may require qualifying as the default SMS handler or meeting another permitted exception.

## SMS transaction details

Optional inbox scanning recognizes UPI payments/receipts, refunds and reversals, recurring UPI payments, and common NEFT, IMPS, RTGS, and bank-transfer notifications. Failed, pending, conditional, beneficiary-credit advice, and collect-request-only messages are not posted as ledger transactions. Repeated notifications are de-duplicated using a persistent fingerprint, SMS ID, transaction reference, and account/amount/date matching. Low-confidence extraction is sent to review rather than auto-imported.

Bank balances are masked by default and revealed only with the eye control. The Banks screen derives each account's current balance from its newest unsuppressed SMS reading; balances are never estimated from transaction totals. SMS timestamps determine recency, so a full inbox replay cannot replace a newer reading with an older one. Accounts match by full account number, then bank name plus masked last four digits, then bank name only when exactly one account matches. Ambiguous messages remain unassigned and raise a notification that opens the account picker. Deleting a reading suppresses it and reveals the next newest reading; deleting an account requires confirmation and leaves a sync tombstone. Both actions can be undone. Ignored accounts and credit cards are excluded from bank totals, and stale readings can optionally be excluded. Only explicit balance phrases are parsed; credit-card, loan, EMI, OTP, and promotional messages are skipped. Original SMS snippets are retained only when enabled in Settings. The app does not query banks or refresh balances in the background. Ledger category allocation follows the current search and date/type filters.

Ledger rows mask stored account numbers and UPI IDs. Opening a row shows the full values available in the SMS, along with reference numbers and the original message. This detail view is intentionally unmasked and remains local to the device.
