# Expense Tracker for Android

A native Kotlin app built with Jetpack Compose. It signs in with the same Firebase account as the website and shares its Firestore data.

## Run it

You need Android Studio with the Android 37.2 SDK platform, and a phone or emulator with Android 8 or later.

1. In the [Firebase console](https://console.firebase.google.com/), add two Android apps to the project:
   - `com.app.expensetracker` (the real app)
   - `com.app.expensetracker.dev` (the test build)
2. Download `google-services.json` after adding both, so that the one file covers both apps.
3. Save it as `android/app/google-services.json`. Git ignores it.
4. Open the `android/` folder in Android Studio and run the `app` configuration.

To only compile and run the tests, you can use the placeholder config instead. Sign-in won't work with it:

```sh
cp app/google-services.placeholder.json app/google-services.json
./gradlew testDebugUnitTest
```

## Test build and real build

| Build | App ID | Firestore collections |
| --- | --- | --- |
| `debug` | `com.app.expensetracker.dev` | `withdrawals_dev`, `saving_dev`, `gas_events_dev`, `users_dev` |
| `release` | `com.app.expensetracker` | `withdrawals`, `saving`, `gas_events`, `users` |

Both can be installed on the same phone. The test build is named "Expense Tracker Dev".

## Structure

```text
app/src/main/java/com/app/expensetracker/
├── data/        # Repositories in front of Firebase
├── di/          # Hilt bindings
├── model/       # Withdrawals and periods
└── ui/
    ├── common/  # Amount and date formats
    ├── editor/  # Add or edit a withdrawal
    ├── login/
    ├── main/    # Top bar, bottom tabs and navigation
    ├── session/ # Signed in or signed out
    ├── theme/   # The website's colours
    └── withdrawals/
```
