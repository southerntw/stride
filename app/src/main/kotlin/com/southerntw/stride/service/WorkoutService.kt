package com.southerntw.stride.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.southerntw.stride.MainActivity
import com.southerntw.stride.R
import com.southerntw.stride.workout.ActiveWorkout
import com.southerntw.stride.workout.COUNTDOWN_FROM
import com.southerntw.stride.workout.FINISH_PHRASE
import com.southerntw.stride.workout.WorkoutClock
import com.southerntw.stride.workout.WorkoutConfig
import com.southerntw.stride.workout.WorkoutPlan
import com.southerntw.stride.workout.WorkoutSession
import com.southerntw.stride.workout.announcement
import com.southerntw.stride.workout.ceilSeconds
import com.southerntw.stride.workout.display
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground service that runs the workout: keeps time, drives the metronome, and speaks the
 * countdown and segment announcements, with the screen off or the app in the background.
 */
class WorkoutService : Service() {
  private val scope = MainScope()
  private val clock = WorkoutClock(SystemClock::elapsedRealtime)
  private var plan: WorkoutPlan? = null
  private var metronome: Metronome? = null
  private var voice: VoiceCoach? = null
  private var tickJob: Job? = null
  private var wakeLock: PowerManager.WakeLock? = null

  private var currentIndex = -1
  private var lastCountdown = -1
  private var finished = false
  private var lastNotified: Pair<String, Boolean>? = null

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_START -> start(intent.toConfig())
      ACTION_PAUSE -> pause()
      ACTION_RESUME -> resume()
      ACTION_SKIP -> skip()
      else -> stopWorkout()
    }
    if (plan == null) stopSelf(startId)
    return START_NOT_STICKY
  }

  private fun start(config: WorkoutConfig) {
    teardown()
    val newPlan = WorkoutPlan.from(config)
    plan = newPlan
    finished = false
    currentIndex = -1
    lastCountdown = -1
    lastNotified = null
    clock.start()

    val snapshot = ActiveWorkout(newPlan, 0L, isPaused = false, isFinished = false)
    WorkoutSession.update(snapshot)
    ensureChannel()
    ServiceCompat.startForeground(
      this,
      NOTIFICATION_ID,
      buildNotification(snapshot),
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0,
    )

    wakeLock =
      getSystemService(PowerManager::class.java)
        .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "stride:workout")
        .apply { acquire(newPlan.totalMs + WAKE_LOCK_MARGIN_MS) }

    val met = Metronome().also { it.start() }
    metronome = met
    voice = VoiceCoach(this) { speaking -> met.volume = if (speaking) DUCKED_VOLUME else 1f }

    tickJob = scope.launch {
      while (isActive) {
        tick()
        delay(TICK_MS)
      }
    }
  }

  private fun tick() {
    val p = plan ?: return
    if (finished) return
    val position = clock.positionMs()
    val located = p.locate(position)
    if (located == null) {
      complete(p)
      return
    }
    if (located.index != currentIndex) enterSegment(p, located.index)

    if (!clock.isPaused) {
      val secondsLeft = ceilSeconds(located.segmentRemainingMs).toInt()
      if (secondsLeft in 1..COUNTDOWN_FROM && secondsLeft != lastCountdown) {
        lastCountdown = secondsLeft
        voice?.say(secondsLeft.toString())
      }
    }
    publish(ActiveWorkout(p, position, clock.isPaused, isFinished = false))
  }

  private fun enterSegment(p: WorkoutPlan, index: Int) {
    currentIndex = index
    lastCountdown = -1
    val segment = p.segments[index]
    metronome?.spm = segment.spm ?: 0
    voice?.say(announcement(segment))
  }

  private fun pause() {
    if (plan == null || finished) return
    clock.pause()
    metronome?.paused = true
    voice?.interrupt()
    tick()
  }

  private fun resume() {
    if (plan == null || finished) return
    clock.resume()
    metronome?.paused = false
    tick()
  }

  private fun skip() {
    val p = plan ?: return
    if (finished) return
    val located = p.locate(clock.positionMs()) ?: return
    voice?.interrupt()
    clock.skipBy(located.segmentRemainingMs)
    tick()
  }

  private fun complete(p: WorkoutPlan) {
    finished = true
    tickJob?.cancel()
    metronome?.stop()
    metronome = null
    publish(ActiveWorkout(p, p.totalMs, isPaused = false, isFinished = true))
    val coach = voice
    if (coach == null) {
      finishService()
    } else {
      coach.say(FINISH_PHRASE)
      coach.whenIdle { finishService() }
    }
  }

  /** Ends the service but leaves the finished workout on screen until the user dismisses it. */
  private fun finishService() {
    teardown()
    ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    stopSelf()
  }

  private fun stopWorkout() {
    teardown()
    WorkoutSession.clear()
    ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    stopSelf()
  }

  private fun teardown() {
    tickJob?.cancel()
    tickJob = null
    metronome?.stop()
    metronome = null
    voice?.release()
    voice = null
    wakeLock?.let { if (it.isHeld) it.release() }
    wakeLock = null
    plan = null
  }

  override fun onDestroy() {
    val wasRunning = plan != null && !finished
    teardown()
    if (wasRunning) WorkoutSession.clear()
    scope.cancel()
    super.onDestroy()
  }

  private fun publish(workout: ActiveWorkout) {
    WorkoutSession.update(workout)
    val display = workout.display()
    val key = display.time to display.isPaused
    if (key != lastNotified && !workout.isFinished) {
      lastNotified = key
      getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification(workout))
    }
  }

  private fun ensureChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(CHANNEL_ID, getString(R.string.notification_channel), NotificationManager.IMPORTANCE_LOW)
          .apply { setShowBadge(false) }
      getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
  }

  private fun buildNotification(workout: ActiveWorkout): Notification {
    val d = workout.display()
    val title = if (d.isPaused) "${d.phaseLabel} · ${d.time} · paused" else "${d.phaseLabel} · ${d.time}"
    val openApp =
      PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )
    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_stat_stride)
      .setContentTitle(title)
      .setContentText("${d.loopText} · next: ${d.next}")
      .setContentIntent(openApp)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setSilent(true)
      .setCategory(NotificationCompat.CATEGORY_WORKOUT)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
      .apply {
        if (d.isPaused) addAction(0, "resume", actionIntent(ACTION_RESUME, 1))
        else addAction(0, "pause", actionIntent(ACTION_PAUSE, 2))
      }
      .addAction(0, "skip", actionIntent(ACTION_SKIP, 3))
      .addAction(0, "stop", actionIntent(ACTION_STOP, 4))
      .build()
  }

  private fun actionIntent(action: String, requestCode: Int): PendingIntent =
    PendingIntent.getService(
      this,
      requestCode,
      Intent(this, WorkoutService::class.java).setAction(action),
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

  companion object {
    private const val ACTION_START = "com.southerntw.stride.action.START"
    private const val ACTION_PAUSE = "com.southerntw.stride.action.PAUSE"
    private const val ACTION_RESUME = "com.southerntw.stride.action.RESUME"
    private const val ACTION_SKIP = "com.southerntw.stride.action.SKIP"
    private const val ACTION_STOP = "com.southerntw.stride.action.STOP"

    private const val CHANNEL_ID = "workout"
    private const val NOTIFICATION_ID = 1
    private const val TICK_MS = 100L
    private const val DUCKED_VOLUME = 0.3f
    private const val WAKE_LOCK_MARGIN_MS = 10 * 60_000L

    fun start(context: Context, config: WorkoutConfig) {
      ContextCompat.startForegroundService(context, intent(context, ACTION_START).putConfig(config))
    }

    fun pause(context: Context) = send(context, ACTION_PAUSE)

    fun resume(context: Context) = send(context, ACTION_RESUME)

    fun skip(context: Context) = send(context, ACTION_SKIP)

    /** Stops a running workout, or dismisses a finished one. */
    fun stop(context: Context) {
      val workout = WorkoutSession.state.value
      if (workout == null || workout.isFinished) {
        // The service has already stopped itself (or is just finishing its last words).
        WorkoutSession.clear()
      } else {
        // The service clears the session itself, so a late tick can't bring the timer back.
        send(context, ACTION_STOP)
      }
    }

    private fun send(context: Context, action: String) {
      context.startService(intent(context, action))
    }

    private fun intent(context: Context, action: String) =
      Intent(context, WorkoutService::class.java).setAction(action)

    private fun Intent.putConfig(c: WorkoutConfig): Intent =
      putExtra("run", c.runSeconds)
        .putExtra("walk", c.walkSeconds)
        .putExtra("loops", c.loops)
        .putExtra("warm", c.warmUpMinutes)
        .putExtra("warmOn", c.warmUpEnabled)
        .putExtra("cool", c.coolDownMinutes)
        .putExtra("coolOn", c.coolDownEnabled)
        .putExtra("runSpm", c.runSpm)
        .putExtra("runMet", c.runMetronome)
        .putExtra("walkSpm", c.walkSpm)
        .putExtra("walkMet", c.walkMetronome)

    private fun Intent.toConfig(): WorkoutConfig {
      val d = WorkoutConfig()
      return WorkoutConfig(
        runSeconds = getIntExtra("run", d.runSeconds),
        walkSeconds = getIntExtra("walk", d.walkSeconds),
        loops = getIntExtra("loops", d.loops),
        warmUpMinutes = getIntExtra("warm", d.warmUpMinutes),
        warmUpEnabled = getBooleanExtra("warmOn", d.warmUpEnabled),
        coolDownMinutes = getIntExtra("cool", d.coolDownMinutes),
        coolDownEnabled = getBooleanExtra("coolOn", d.coolDownEnabled),
        runSpm = getIntExtra("runSpm", d.runSpm),
        runMetronome = getBooleanExtra("runMet", d.runMetronome),
        walkSpm = getIntExtra("walkSpm", d.walkSpm),
        walkMetronome = getBooleanExtra("walkMet", d.walkMetronome),
      )
    }
  }
}
