# Measurement notes

[Back to the reproduction](../README.md) · [Event log](strictmode.txt) · [Frame counts](counts.tsv) · [Selected excerpts](frames.txt)

## Environment

- 16 December 2026, Android 14 ARM64 emulator, API 34 default system image revision 2.
- Native Java app targeting API 36, [tested revision](https://github.com/dozmaden/levelplay-android-strictmode/tree/3ba7acad78c1e7ff1a9f69d33e091a121dbe29aa).
- LevelPlay 9.8.0, Unity Ads adapter 5.17.0, Unity Ads 4.22.0.
- One installation, three idle and initialization pairs. Every run started in a fresh process. The SDK could reuse persisted state after pair A.

## Reading the traces

Each row in the [normalized log](strictmode.txt) represents one StrictMode
policy header. For example, events A11 and A12 show main-thread calls to
`StatFs` and `File.exists` through `com.ironsource.o5`. Follow the stack ID
to the corresponding method names. Identical sequences share an ID.
Redaction removes timestamps, identifiers, exception messages and source
locations. A sequence can include frames repeated in Android’s exception
cause or error echo.

The [TSV](counts.tsv) groups events by the first ironSource, Unity, IAB or
OkHttp 3 frame. Of 13 socket events, 10 included ironSource frames. The other
three showed OkHttp without an identifiable SDK caller. No violation stack
included a demo frame. These observations alone cannot identify which line
of SDK setup triggered each event.

To count logged events in one private, PID-filtered capture, pipe the Logcat
output through this filter. Repeated exception text and stack lines are
excluded. Android may coalesce repeated violations, so the totals are counts
of logged events.

```sh
grep 'StrictMode: StrictMode policy violation' |
  grep -Eo 'IncorrectContextUseViolation|DiskReadViolation|UntaggedSocketViolation' |
  sort | uniq -c
```

## Scope

The app installs logging policies after inflating the activity. It checks
main-thread disk reads, incorrect context use and untagged sockets. Earlier
startup work is outside this window. The initialization marker precedes the
consent settings, `is_test_suite` metadata and `LevelPlay.init`. The measurements
include key entry and at least four seconds after the callback. Window lengths
varied. The idle control did not exercise keyboard input or SDK setters.

The demo retains default manifest providers and excludes the separate Ad
Quality dependency. It never launches the interactive test suite. The test
flag alone does not enforce test inventory. The key field is masked and
cleared on valid submission. The demo code does not store or log the key.

## Dependencies

Confirm the resolved adapter dependency with the following command.

```sh
./gradlew :app:dependencyInsight --configuration debugRuntimeClasspath --dependency com.unity3d.ads:unity-ads
```

Gradle resolves the SDKs from Maven Central under
[Unity’s terms](https://unity.com/legal/one-operate-services-terms-of-service).
The generated Gradle 9.4.1 wrapper is distributed under the
[Apache License 2.0](../gradle/wrapper/LICENSE.txt). The repository includes
no SDK binaries or app keys.
