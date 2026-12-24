# batemo

A small battery monitor for Android 5.0 (API 21) and newer.

<!-- Made by the CI run after each change, see .github/workflows/nightly.yml -->
<img src="https://github.com/zoff99/batemo/releases/download/nightly/batemo_nightly_main.png" width="250" alt="Main screen of batemo">

- Shows the battery level and how long it lasts until a level you choose.
- Learns how long a full battery lasts on average with your use. This
  gets more exact with time and can be turned off in the settings.
- While charging, it shows how long it takes until the battery is full.
- Shows the level over time as a graph. Charging has its own color.
  Pinch to zoom, drag to move, double tap to show the newest 4 days.

## Battery use

- The app has no service, no polling and never keeps the phone awake.
- About every 15 minutes it stores one sample. This never wakes up the
  phone: if it sleeps, the sample is stored the next time it is awake.
- At most 5760 samples are kept, which is about 60 days or 110 KB.
- The average runtime is learned from the same samples. It only needs two
  more numbers, which are saved together with the sample.

## Build

You need JDK 17 or newer and the Android SDK (platform 35). Android
Studio brings both. Gradle is downloaded by the first build.
On Windows, use `gradlew.bat` instead of `./gradlew`.

    ./gradlew assembleDebug            # the app: app/build/outputs/apk/debug
    ./gradlew testDebugUnitTest        # all tests
    ./gradlew recordPaparazziDebug     # pictures: app/src/test/snapshots/images

## Where to find what

All code is in `app/src/main/java/app/batemo`.

| File                | What it does                                   |
|---------------------|------------------------------------------------|
| `BatterySample`     | One measurement: time, level, charging         |
| `BatteryHistory`    | The list of samples, with a limited size       |
| `HistoryText`       | Converts the history to text and back          |
| `Storage`           | Loads and saves the history and the settings   |
| `BatteryReader`     | Asks Android for the battery state             |
| `RuntimeEstimator`  | Calculates the remaining time                  |
| `AverageRuntime`    | Learns how long the battery lasts on average   |
| `GraphRange`        | Which part of the time line is visible         |
| `BatteryGraphView`  | Draws the graph and handles the fingers        |
| `FlexibleRow`       | Puts views side by side if there is space      |
| `MainScreen`        | Fills the texts of the main screen             |
| `MainActivity`      | The main screen                                |
| `SettingsScreen`    | Fills the settings and reads the choices       |
| `SettingsActivity`  | The settings screen                            |
| `SampleAlarm`       | Starts the 15 minute alarm                     |
| `SampleReceiver`    | Stores a sample when the alarm is running      |
| `BootReceiver`      | Starts the alarm again after a reboot          |

## License

Copyright (C) 2026 the batemo authors

batemo is free software: you can redistribute it and/or modify it under
the terms of the GNU General Public License as published by the Free
Software Foundation, either version 3 of the License, or (at your option)
any later version.

It comes without any warranty. See the file `LICENSE` for the details.

SPDX-License-Identifier: GPL-3.0-or-later
