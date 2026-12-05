# Stride

A run/walk interval timer: the runner sets up a workout, and the app paces it out loud and with a metronome while the phone stays in a pocket.

## Language

**Workout run**:
One workout being carried out, from start to finish, including pauses and skips.
_Avoid_: session, engine, "the run" (a run is a segment type)

**Segment**:
One timed block of a workout: warm-up, run, walk or cool-down.
_Avoid_: phase, interval, step

**Run segment**:
A segment spent running. Always say "run segment" when the distinction from a workout run matters.

**Block**:
One run or walk entry in a group, with a length. Each loop of its group plays it as a segment.
_Avoid_: step, interval

**Group**:
Blocks played in order, a number of loops over. Every block lives in a group; groups don't nest. Warm-up and cool-down sit outside the groups. (A working label; "set" was the alternative.)
_Avoid_: repeat, set

**Plan mode**:
Simple or custom, picked on setup. Each mode keeps its own plan and "start" runs the selected one; switching never converts or loses either. The simple plan is always one group of a run block then a walk block, edited by setup's run, walk and loops rows. The custom plan is edited only in the block editor, and editing it selects custom. A workout record keeps the mode it ran in.

**Loop**:
One pass through a group's blocks.
_Avoid_: rep, round, set

**Workout record**:
What history keeps of one workout run: its own copy of the setup as run, when it started, where it stopped (if it stopped early) and whether the runner marked it complete. The UI calls it a session.
_Avoid_: session (in code), activity

**Marked complete**:
A runner's override on a stopped workout record, counting it as done. Changes the status only, never the recorded time or the strip.

**Cue**:
Something the runner hears or feels, or that changes what they hear: a spoken line, a buzz, a cadence change, an interruption, or the finish.
_Avoid_: event, command

**Buzz**:
A cue felt as vibration: two pulses when a run segment starts, one for any other segment, three at the finish.
_Avoid_: haptic event

**Narrator**:
The voice that speaks cues, in the voice and at the speech rate the runner picked.
_Avoid_: TTS (the engine behind it)

**Cue settings**:
The runner's choices for how cues reach them: metronome volume, narrator on/off, voice, speech rate and buzzing. Kept apart from the workout setup.

**Cadence**:
The metronome's beat, in steps per minute (spm), set per segment type; zero means silent.
_Avoid_: tempo, BPM
