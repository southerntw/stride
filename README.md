<p align="center">
  <img src="app/src/main/res/drawable-nodpi/stride_wordmark.png" alt="Stride" width="360">
</p>

Stride is a run/walk interval timer for Android. You set up a workout before you leave, put the phone in your pocket, and the app tells you out loud when to run and when to walk. A metronome keeps your cadence during each segment.

## What it does

A workout is an optional warm-up, a number of loops, and an optional cool-down. Each loop is one run segment followed by one walk segment.

On the setup screen you choose:

- the length of the run and walk segments, in 15-second steps
- the number of loops, up to 99
- the warm-up and cool-down length in minutes, or turn either off
- the cadence for run and walk segments, in steps per minute, or turn the metronome off for either

The default workout is a 5-minute warm-up, 8 loops of 1 minute running and 1 minute walking, and a 5-minute cool-down. Stride saves your last setup.

During the workout, a voice announces each segment through Android text-to-speech. The workout runs in a foreground service, so it keeps going with the screen off. You can pause it or skip the current segment from the timer screen.

## Build

You need Android Studio or JDK 17 or newer with the Android SDK. The app targets Android 7.0, API 24, and later.

```sh
./gradlew assembleDebug
```

Install it on a connected device:

```sh
./gradlew installDebug
```

Run the unit tests:

```sh
./gradlew test
```

## Project layout

The code is in `app/src/main/kotlin/com/southerntw/stride/`.

- `workout/` holds the workout logic in plain Kotlin with no Android imports. The tests in `app/src/test` cover it.
- `service/` runs the workout in a foreground service and drives the voice and the metronome.
- `data/` stores your settings in SharedPreferences.
- `ui/` has the Compose screens for setup and the timer.

`GLOSSARY.md` defines the terms the code uses, such as segment, loop, cue and cadence. `AGENTS.md` describes the architecture rules and the commit convention.
