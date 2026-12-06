# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users

Individuals managing a personal income and expense ledger on Android, especially offline, with optional on-device bank SMS import.

## Product Purpose

Ledger Ink helps people record and review income, expenses, account balance messages, and personal lending. Success means being able to understand and manage that information locally, even without network access.

## Positioning

Ledger Ink combines manual, voice, receipt, and optional bank-SMS transaction entry with local-only storage and on-device processing. Transaction and personal finance data is not uploaded.

## Operating Context

People use the app to enter or import transactions, review their ledger and reports, track lent or borrowed money, manage account balance readings, and export their data. SMS access is optional; manual, voice, and receipt entry remain available without it.

## Capabilities and Constraints

- Transactions, balance readings, lending records, and settings are stored on-device.
- The app works offline and has no network permission.
- SMS parsing and receipt text recognition run on-device.
- Current behavior includes transaction search and filtering, reports, category rules, reminders, CSV export, and optional biometric app lock.
- Account balances come from the newest valid SMS balance reading; they are not estimated from transaction totals.

## Brand Commitments

- Product name: Ledger Ink.
- Keep the original e-ink-inspired monochrome theme as the default; optional themes must preserve it unchanged.
- Keep personal finance data private and on-device.

## Evidence on Hand

- Product and privacy description: `README.md`.
- User workflows and installation guidance: `USER_GUIDE.txt`.
- Current Android implementation and user-supplied screen references.

## Product Principles

- Keep financial data private and local.
- Make transaction and balance information easy to inspect.
- Preserve useful workflows when SMS access is declined or unavailable.
