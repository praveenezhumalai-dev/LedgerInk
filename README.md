# Spend Tracker

A minimalist, privacy-first Android income and expense ledger. LedgerInk uses a monochrome e-ink visual style, records transactions locally, supports voice entry and on-device receipt OCR, and provides searchable journals, summaries, analytics, and CSV/Excel exports.

## Privacy

- Receipt OCR uses the bundled ML Kit text-recognition model and processes a user-selected image on-device.
- SMS is not read in the background. Optional inbox scanning starts only after the user taps the button and grants SMS permission.
- SMS text is parsed on-device. Imported transactions and review items may retain up to 180 characters of the source message in the local Room database.
- The app has no network permission and does not upload data.

## Build

Open this folder in Android Studio with JDK 17 and Android SDK 37 installed, then build and run the `app` configuration. Hilt provides app dependencies and Room stores the ledger locally. Grant SMS permission on the device only if you choose to use inbox scanning. Manual entry, voice entry, and receipt scanning do not require SMS permission.

Google Play restricts SMS permissions to apps that meet its eligible use cases and policy requirements. This starter is intended for local development/testing; Play distribution may require qualifying as the default SMS handler or meeting another permitted exception.
