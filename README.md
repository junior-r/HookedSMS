# HookedSMS

An Android app that intercepts incoming SMS messages from a configurable allow-list of senders, keeps a local FIFO backup, and forwards each message to a webhook you control — signed with HMAC-SHA256 so your server can verify authenticity.

Built with Kotlin, Jetpack Compose, Clean Architecture (domain/data/presentation), Hilt, Room, Retrofit/OkHttp, and WorkManager.

| Home Page | Settings Page |
| :---: | :---: |
| <img width="1080" height="2424" alt="image" src="https://github.com/user-attachments/assets/5f10b454-4bd8-44e8-875d-f100027253b5" /> | <img width="1080" height="2424" alt="image" src="https://github.com/user-attachments/assets/0cbee6da-aae7-4122-9efc-3bab827d969b" /> |

## How it works

```
SMS arrives
   │
   ▼
SmsReceiver (BroadcastReceiver, high priority)
   │  parses the intent, persists nothing itself, does NO network I/O
   ▼
ProcessIncomingSmsUseCase
   │  1. loads current settings (allow-list, storage limit)
   │  2. filters by sender — matches allow-list entries by digit suffix,
   │     so "+15551234567" and "5551234567" are treated as the same
   │     number, and short SMS gateway codes (e.g. "2846") match exactly
   │  3. dedupes — message id is a SHA-256 hash of (timestamp, sender, body),
   │     so a re-delivered broadcast can't be stored twice
   │  4. saves to Room, evicting the oldest row past the configured limit
   ▼
SmsSyncScheduler → WorkManager
   │  enqueues a uniquely-named OneTimeWorkRequest per message id,
   │  constrained to run only when network is available,
   │  with exponential backoff on failure
   ▼
SmsSyncWorker → SyncMessageUseCase → SmsSyncServiceImpl
   │  builds the JSON payload, signs it (HMAC-SHA256 over the raw body,
   │  hex-encoded, sent as the `X-Signature` header), POSTs it to your
   │  configured server URL
   ▼
Your server verifies the signature and acknowledges (2xx)
   │
   ▼
Message marked "synced" in Room; the message list (Flow-backed, real-time)
updates immediately in the Compose UI either way
```

Every step logs through a shared `AppLogger` port under the `HookedSMS/...` logcat tag prefix (see [Debugging](#debugging)), so you can trace a message from broadcast to server response.

### Architecture

Clean Architecture, three layers, dependencies point inward:

```
presentation/   Jetpack Compose screens + ViewModels. Never touches Room/Retrofit
                directly — only calls domain use cases (or, for Settings, the
                repository interface directly; see the note in known issues below).
domain/         Pure Kotlin. Models, repository interfaces (ports), use cases.
                Zero Android framework imports except through the AppLogger
                interface (implementation lives in data/).
data/           Room (local persistence), Retrofit/OkHttp (remote sync), DataStore
                (settings), and the concrete implementations of every domain port.
```

Hilt wires it together (`di/DatabaseModule.kt`, `di/RepositoryModule.kt`). Delivery mechanisms (`receiver/SmsReceiver.kt`, `worker/SmsSyncWorker.kt`) sit outside the three layers and depend inward on domain use cases only.

## Requirements

- **Android Studio**: any recent version (Ladybug or newer).
- **JDK 21, a full distribution — not a slim IDE-bundled runtime.** This is the single most likely thing to trip you up; see [Known gotchas](#known-gotchas-read-this-before-you-file-a-build-bug) below before assuming something's broken.
- **Android SDK**: `compileSdk` / `targetSdk` 35, `minSdk` 26 (Android 8.0+). Install via Android Studio's SDK Manager.
- A device or emulator running Android 8.0+ with an active SIM/SMS capability (or the emulator's own SMS emulation, `adb emu sms send <number> <text>`) to actually test interception.
- A webhook endpoint to point the app at, if you want to exercise the sync path — see [Server-side contract](#server-side-contract) below. The app is fully usable without one; sync will just permanently fail with "No server URL configured" until you set one.

## Getting started

1. Clone the repo and open it in Android Studio, **or** build from the command line:
   ```
   ./gradlew assembleDebug
   ```
   (`gradlew.bat` on Windows PowerShell/cmd.)
2. If Android Studio prompts about the Gradle JDK, point it at a JDK 21 that includes `jlink` (see below) — not whatever JBR the IDE bundles by default.
3. Install and launch:
   ```
   ./gradlew installDebug
   adb shell am start -n com.hookedsms.app.debug/com.hookedsms.app.presentation.MainActivity
   ```
4. Grant SMS permissions when prompted, and accept (or dismiss) the battery-optimization exemption prompt — without it, aggressive OEM battery managers may kill the receiver in the background on some devices.
5. Open **Settings** and configure:
   - **Allowed senders** — phone numbers or short codes you want intercepted. Everything else is silently ignored.
   - **Max stored messages** — local FIFO buffer size (default 500).
   - **Server URL** — your webhook endpoint.
   - **HMAC secret key** — shared secret used to sign every request; must match what your server verifies with.
   - **Custom HTTP headers** — anything extra your server needs (auth tokens, etc.).
   - Use **Test connection** to send a signed placeholder payload and confirm your server accepts it before relying on real traffic.

## Server-side contract

Each synced message (and the "Test connection" placeholder) arrives as:

```
POST <your configured URL>
Content-Type: application/json
X-Signature: <hex-encoded HMAC-SHA256 of the raw request body, using your shared secret>
<...any custom headers you configured...>

{"id":"<sha256 hex>","sender":"<string>","body":"<string>","timestamp":<epoch millis>}
```

To verify: compute HMAC-SHA256 over the **exact raw request body bytes** using your shared secret, hex-encode (lowercase), and compare constant-time against `X-Signature`. Example in Node:

```js
const crypto = require("crypto");
function isValid(rawBody, signatureHeader, secret) {
  const expected = crypto.createHmac("sha256", secret).update(rawBody).digest("hex");
  return crypto.timingSafeEqual(Buffer.from(expected), Buffer.from(signatureHeader));
}
```

A 2xx response marks the message as synced. A 5xx response (or a network error) triggers WorkManager's exponential-backoff retry, capped at 8 attempts (`SmsSyncWorker.MAX_RETRY_ATTEMPTS`). Any other non-2xx is treated as a permanent failure and isn't retried.

## Permissions

| Permission | Why |
|---|---|
| `RECEIVE_SMS`, `READ_SMS` | Core functionality — intercepting messages. |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Forwarding to your webhook; WorkManager's network constraint. |
| `RECEIVE_BOOT_COMPLETED` | So a manifest-registered receiver survives a device reboot. |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Prompts the user to exempt the app from Doze so background interception stays reliable. |
| `POST_NOTIFICATIONS` | Required by WorkManager on Android 13+ for its (optional) foreground-work notifications. |

## Localization

English and Spanish are fully supported (`values/`, `values-es/`). Language can be switched in-app (Settings → Language) via Android's per-app language API (`AppCompatDelegate`), or it follows the device's own language automatically until the user picks one explicitly. `MainActivity` extends `AppCompatActivity` (not plain `ComponentActivity`) specifically to support this — see the comment on that class before changing it.

To add a language: add a `values-<lang>/strings.xml` with every key from `values/strings.xml` translated, then add a `<locale android:name="<lang>" />` entry to `res/xml/locales_config.xml` and a corresponding case in `presentation/util/LocaleUtils.kt`'s `AppLanguage` enum.

## Testing

```
./gradlew testDebugUnitTest          # domain/data unit tests — JUnit + MockK + Truth, plain JVM
./gradlew connectedDebugAndroidTest  # Compose UI tests — needs a connected device/emulator
```

Unit tests cover the use cases (sender filtering, dedup, sync outcome handling, settings validation) and `HmacSigner` against a known RFC 4231 test vector. Instrumented tests exercise `MainScreen` and `SettingsScreen` through hand-written fakes (not a mocking framework — see the gotcha below).

## Known gotchas (read this before you file a build bug)

This project surfaced several real environment issues during development; save yourself the time:

- **Gradle needs a JDK ≤23 that also includes `jlink`.** A very new JDK (25+, common in freshly-updated Android Studio installs) isn't supported by the pinned Gradle version and will fail with a version-parsing error. But a *slim* JDK 21 — like an IDE's bundled JBR, which often ships without `jlink`/`jmod` — will fail differently, with `jlink executable ... does not exist` during AGP's system-image build step. You need a **full** JDK 21 distribution (e.g. Eclipse Temurin). Point `JAVA_HOME` at it, or set it as the Gradle JDK in Android Studio (Settings → Build Tools → Gradle).
- **Don't add `io.mockk:mockk-android` to `androidTestImplementation`.** Its published artifact is a near-empty pass-through AAR that transitively pulls in MockK's plain-JVM module (`mockk-jvm`, including a `JvmMockKGateway` class that isn't Android-compatible) alongside the real Android agent — a multiplatform-publishing quirk, not something a version bump fixes. It crashes with `NoClassDefFoundError` at runtime and separately drags in JUnit 5 jars that collide on `META-INF/LICENSE.md` during packaging. The instrumented tests in this project use hand-written fakes instead (see `androidTest/.../FakeSmsRepository`, `FakeSettingsRepository`, `FakeSmsSyncService`) — that pattern is intentional, not a placeholder.
- **`LazyColumn` items outside the viewport don't exist in the Compose semantics tree** until scrolled into composition — `performScrollTo()` can't bring them into view because there's nothing there yet to scroll to. Use `performScrollToNode(matcher)` against a tagged `LazyColumn` instead (see `SettingsScreenUiTest`).
- **`MainActivity` must stay an `AppCompatActivity`**, and `Theme.HookedSMS` must stay `AppCompat`-derived. Per-app language support (`AppCompatDelegate.setApplicationLocales`) is only wired up for `AppCompatActivity`; reverting to plain `ComponentActivity` silently breaks both applying and persisting a language change. Compose's `setContent()` still routes through AppCompat's `setContentView(View)` under the hood, which throws if the theme isn't AppCompat-derived — so the two changes have to move together.
- **Run `./gradlew testDebugUnitTest` before trusting anything**, not just the instrumented tests — they exercise completely different source sets and dependency graphs, and it's easy to only run one and assume the other is fine.
