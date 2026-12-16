# LevelPlay on Android · StrictMode warnings during initialization

LevelPlay 9.8.0 returned `onInitSuccess` in all three runs on Android 14.
Each run also logged **10 incorrect context uses and 2 main-thread disk reads**
without requesting an ad. The three idle controls logged no violations.

## Why we reported this

The demo uses the application context shown in
[Unity’s integration guide](https://docs.unity.com/en-us/grow/levelplay/sdk/android/integration-test-suite).
The traces show SDK code accessing UI services and reading the filesystem on
the main thread. We asked Unity whether these are known issues and how to
avoid them while keeping StrictMode enabled and avoiding Activity retention.

| Logged violation | Idle runs A / B / C | Initialization runs A / B / C |
| --- | :---: | :---: |
| `IncorrectContextUseViolation` | 0 / 0 / 0 | 10 / 10 / 10 |
| `DiskReadViolation` | 0 / 0 / 0 | 2 / 2 / 2 |
| `UntaggedSocketViolation` | 0 / 0 / 0 | 5 / 4 / 4 |

[Selected stacks](evidence/frames.txt) · [All 49 events and normalized traces](evidence/strictmode.txt) · [Method and limits](evidence/README.md)

## Reproduce

Use JDK 21, Android SDK Platform 36 and one online disposable emulator
(API 31 or later). Configure test inventory and supply your own Android
LevelPlay test key at runtime. The demo makes no ad load or show calls.

```sh
./gradlew :app:installDebug
```

Run the following block for **each** observation to start a fresh process.

```sh
adb shell am force-stop dev.example.strictcheck
adb shell am start -W -n dev.example.strictcheck/.CheckActivity
pid=$(adb shell pidof -s dev.example.strictcheck | tr -d '\r')
adb logcat -v threadtime --pid="$pid" InitProbe:I StrictMode:D '*:S'
```

1. **Idle control.** Leave the [form](evidence/idle.png) untouched for 10 seconds. Stop Logcat with Ctrl+C.
2. **Initialization.** Run the block again. Enter the test key and tap **Initialize LevelPlay** once. Wait for [Initialized](evidence/initialized.png), then capture at least four more seconds.

The expected result is a successful callback without the warnings above.
The comparison covers the entire [initialization flow](app/src/main/java/dev/example/strictcheck/CheckActivity.java),
including SDK settings and asynchronous work. One socket event per run had
no identifiable SDK caller. No crash or ANR was observed.

Keep raw logs private. The SDK receives the key and may store it or send it
over the network. Discard the emulator after testing.
