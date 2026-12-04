package com.southerntw.stride.workout

/**
 * Tracks the workout position from a monotonic clock, so the timer never drifts no matter how
 * often it is polled. Pauses are excluded; skips jump the position forward.
 */
class WorkoutClock(private val now: () -> Long) {
  private var startedAt = 0L
  private var pausedAt: Long? = null
  private var pausedTotal = 0L
  private var skipped = 0L

  val isPaused: Boolean
    get() = pausedAt != null

  fun start() {
    startedAt = now()
    pausedAt = null
    pausedTotal = 0L
    skipped = 0L
  }

  fun positionMs(): Long = (pausedAt ?: now()) - startedAt - pausedTotal + skipped

  fun pause() {
    if (pausedAt == null) pausedAt = now()
  }

  fun resume() {
    pausedAt?.let { pausedTotal += now() - it }
    pausedAt = null
  }

  fun skipBy(ms: Long) {
    skipped += ms
  }
}
