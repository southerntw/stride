<p align="center">
  <img src="app/src/main/res/drawable-nodpi/stride_wordmark.png" alt="Stride" width="360">
</p>

Stride is a run/walk interval timer for Android. You set up a workout before you leave, put the phone in your pocket, and the app tells you out loud when to run and when to walk. A metronome keeps your cadence during each segment.

## What it does

A workout is an optional warm-up, one or more groups, and an optional cool-down. A group is a list of run and walk blocks that plays a number of loops.

The setup screen has two plan modes. Each mode keeps its own plan, and switching between them never changes either plan. Start runs the plan of the selected mode.

- **Simple:** one group of a run block and a walk block. You set the run and walk length in 15-second steps and the number of loops, up to 99.
- **Custom:** you build the plan in the block editor. You can add, duplicate, delete and reorder blocks and groups, drag a block to a new place, swap a block between run and walk, and set the loops of each group. A block is 15 seconds to 60 minutes long. The first edit copies the simple plan and selects custom.

For both modes you also set:

- the warm-up and cool-down length, 1 to 30 minutes, or turn either off
- the cadence for run and walk segments, 60 to 220 steps per minute, or turn the metronome off for either

The default workout is a 5-minute warm-up, 8 loops of 1 minute running and 1 minute walking, and a 5-minute cool-down. Stride saves your last setup.

During the workout, a voice announces each segment through Android text-to-speech. The workout runs in a foreground service, so it keeps going with the screen off. The timer screen shows the whole workout as one strip of segments. You can pause, skip the current segment or stop, from the timer screen or the notification.

### History

When a workout ends, Stride shows a summary and keeps a record in history. Open a record to see its plan and run it again. You can mark a stopped workout as complete or delete a record. In settings you can choose not to keep stopped workouts, or keep only those that ran for at least a set time, 1 to 30 minutes.

### Settings

The settings screen sets how cues reach you. They apply from the next workout.

- metronome volume
- narrator on or off, its voice, offline voices only, and speech rate from 0.5× to 2×
- vibration when a segment changes: twice for run, once for walk, three times at the end
- a moving figure on the timer screen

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
- `service/` runs the workout in a foreground service and drives the voice, the metronome and vibration.
- `data/` stores your setup and settings in SharedPreferences and your history in `history.json`. It also migrates data saved by older versions.
- `ui/` has the Compose screens: splash, setup, block editor, timer, history, session summary and settings.

`GLOSSARY.md` defines the terms the code uses, such as segment, block, group, loop, cue and cadence. `AGENTS.md` describes the architecture rules and the commit convention.
