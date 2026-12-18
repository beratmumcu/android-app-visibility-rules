# Android App Visibility Rules

A small Kotlin Android sample for showing, hiding, or pinning a screen sprite based on the foreground app. It demonstrates how to retain the latest foreground decision when polling returns no new activity-resume event.

![The simulator keeps the game hidden and the video app pinned during quiet polling intervals.](docs/foreground-rules.gif)

The simulator keeps the game hidden and the video app pinned during quiet polling intervals.

## Try the simulator

1. Select **Game · Hide** and advance five minutes without a new event. The sprite stays hidden.
2. Select **Video · Pin**. The sprite moves to the bottom corner and stays there across another quiet interval.
3. Select **Home** to restore the default position. Turn off **Simulate Usage Access** to clear the previous foreground state.

The sample uses fictional packages and draws its sprite inside its own activity. It does not need overlay permission, usage access, or network access.

## Integrate with real foreground events

`ForegroundAppTracker` retains the latest resumed package in memory and polls incremental event ranges. `AppVisibilityRules` applies hide before pin, exempts its host package, and clears the tracker when disabled or when access is revoked.

`UsageStatsResumeSource` is included as an Android adapter. A host integration should declare `android.permission.PACKAGE_USAGE_STATS` and ask the user to grant Usage Access through Android settings before wiring `hasUsageAccess` and `latestResume` into `poll`. Apply the resulting decision in the host's own overlay controller. Stop polling while the screen is off or while the feature is disabled. The example models the latest resumed activity across the device, so it does not assign separate rules to multiple visible activities in split screen.

## Build and test

Open the repository in Android Studio or use JDK 17+, Android SDK Platform 36.1, and Build Tools 36.1.0.

```sh
./gradlew assembleDebug testDebugUnitTest
```

On Windows, use `gradlew.bat`. Unit tests cover quiet periods over five minutes, app switches, permission changes, rule precedence, and recovery after a failed query.

MIT License. See [LICENSE](LICENSE).
