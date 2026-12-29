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

## Release

The release build uses your live data. Every version must be signed with the same key, or Android refuses to install it over the previous one.

### Create the signing key, once

Run this in `android/`. If `keytool` isn't found, use the one in Android Studio's `jbr/bin` folder. It asks for a password, then your name, which you can leave blank.

```sh
keytool -genkeypair -keystore release.jks -alias expense-tracker -keyalg RSA -keysize 4096 -validity 10000
```

Back up `release.jks` and its password somewhere safe outside GitHub. If you lose them, you can't update the installed app, only uninstall it and start again. Git ignores the file.

### Build on your computer

Create `android/keystore.properties`, which Git also ignores. Write any `\` in the password as `\\`.

```properties
storeFile=release.jks
storePassword=your password
keyAlias=expense-tracker
```

Then run `./gradlew assembleRelease`. The signed app is `app/build/outputs/apk/release/app-release.apk`.

### Build on GitHub

The `android-release` workflow runs the tests, builds the signed app and sends it to your phone through Firebase App Distribution. This repository is public, so the workflow never saves the app on GitHub.

Set it up once:

1. In the Firebase console, open **App Distribution**, choose `com.app.expensetracker` and click **Get started**.
2. In the Google Cloud console, open **IAM** and give the **Firebase App Distribution Admin** role to the service account in the `FIREBASE_SERVICE_ACCOUNT` secret. Website deploys already use it.
3. In the GitHub repository, open **Settings > Secrets and variables > Actions** and add:

| Secret | Value |
| --- | --- |
| `ANDROID_GOOGLE_SERVICES` | Everything in your `google-services.json` |
| `ANDROID_KEYSTORE_BASE64` | `release.jks` as text, from the command below |
| `ANDROID_KEYSTORE_PASSWORD` | The key's password |
| `ANDROID_TESTERS` | The email to send the app to. Separate several with commas |

```sh
# Windows PowerShell: copies the text to the clipboard
[Convert]::ToBase64String([IO.File]::ReadAllBytes("$PWD\release.jks")) | Set-Clipboard

# macOS
base64 -i release.jks | pbcopy

# Linux: prints the text
base64 -w0 release.jks
```

To release, open **Actions > android-release** on GitHub and click **Run workflow** on `main`.

### Version numbers

Raise `appVersion` in `app/build.gradle.kts` before each release. The version code that Android compares is worked out from it, so 1.2.3 becomes 10203. Keep the last two numbers under 100.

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
