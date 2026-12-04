package com.southerntw.stride.workout

/** Seconds counted down out loud before each segment ends. */
const val COUNTDOWN_FROM = 3

const val FINISH_PHRASE = "Workout complete, great job."

/** "1 minute 30 seconds", "45 seconds", "5 minutes". */
fun spokenDuration(seconds: Int): String {
  val m = seconds / 60
  val s = seconds % 60
  val parts = buildList {
    if (m > 0) add("$m ${if (m == 1) "minute" else "minutes"}")
    if (s > 0 || m == 0) add("$s ${if (s == 1) "second" else "seconds"}")
  }
  return parts.joinToString(" ")
}

/** What the coach says when a segment starts, e.g. "Run for 1 minute". */
fun announcement(segment: Segment): String {
  val verb =
    when (segment.type) {
      SegmentType.WarmUp -> "Warm up"
      SegmentType.Run -> "Run"
      SegmentType.Walk -> "Walk"
      SegmentType.CoolDown -> "Cool down"
    }
  return "$verb for ${spokenDuration((segment.durationMs / 1000).toInt())}"
}
