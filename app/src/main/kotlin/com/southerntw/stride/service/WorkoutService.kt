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
import com.southerntw.stride.data.FileHistoryStore
import com.southerntw.stride.data.SharedPrefsAppSettingsStore
import com.southerntw.stride.data.SharedPrefsCueSettingsStore
import com.southerntw.stride.data.StoredJson
import com.southerntw.stride.workout.ActiveWorkout
import com.southerntw.stride.workout.Cue
import com.southerntw.stride.workout.RunUpdate
import com.southerntw.stride.workout.WorkoutConfig
import com.southerntw.stride.workout.WorkoutRecord
import com.southerntw.stride.workout.WorkoutRun
import com.southerntw.stride.workout.WorkoutSession
import com.southerntw.stride.workout.WorkoutState
import com.southerntw.stride.workout.display
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground service that hosts a [WorkoutRun] with the screen off or the app in the background.
 * It ticks the run and carries out its cues on the metronome and the voice coach; the run itself
 * decides what happens when. When the run finishes or is stopped, it hands a [WorkoutRecord] to
 * history and to the summary screen.
 */
class WorkoutService : Service() {
  private val scope = MainScope()
  private var run: WorkoutRun? = null
  private var metronome: Metronome? = null
  private var voice: VoiceCoach? = null
  private var haptics: Haptics? = null
  private var tickJob: Job? = null
  private var wakeLock: PowerManager.WakeLock? = null

  /** What is being run, since when (epoch ms), and where it last was: for the record. */
  private var config: WorkoutConfig? = null
  private var startedAt = 0L
  private var lastWorkout: ActiveWorkout? = null

  /** True once the run has finished and the service is waiting for the voice to go quiet. */
  private var finishing = false
  private var lastNotified: Pair<String, Boolean>? = null

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_START -> intent.toConfig()?.let(::start)
      ACTION_PAUSE -> carryOut(run?.pause())
      ACTION_RESUME -> carryOut(run?.resume())
      ACTION_SKIP -> carryOut(run?.skip())
      else -> stopWorkout()
    }
    if (run == null) stopSelf(startId)
    return START_NOT_STICKY
  }

  private fun start(config: WorkoutConfig) {
    teardown()
    finishing = false
    lastNotified = null
    ensureChannel()

    val settings = SharedPrefsCueSettingsStore(this).load()
    val level = settings.metronomeVolume / 100f
    val met = Metronome().also {
      it.volume = level
      it.start()
    }
    metronome = met
    voice =
      if (settings.narratorEnabled) {
        VoiceCoach(this, settings) { speaking -> met.volume = if (speaking) level * DUCKED_VOLUME else level }
      } else {
        null
      }
    haptics = if (settings.vibrate) Haptics(this) else null

    val newRun = WorkoutRun(config, SystemClock::elapsedRealtime)
    run = newRun
    this.config = config
    startedAt = System.currentTimeMillis()
    lastWorkout = null
    val first = checkNotNull(newRun.tick())
    WorkoutSession.update(first.workout)
    ServiceCompat.startForeground(
      this,
      NOTIFICATION_ID,
      buildNotification(first.workout),
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0,
    )

    wakeLock =
      getSystemService(PowerManager::class.java)
        .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "stride:workout")
        .apply { acquire(first.workout.plan.totalMs + WAKE_LOCK_MARGIN_MS) }

    carryOut(first)
    tickJob = scope.launch {
      while (isActive) {
        delay(TICK_MS)
        carryOut(newRun.tick())
      }
    }
  }

  /** Plays [update]'s cues and publishes its workout. Null means the run had nothing to do. */
  private fun carryOut(update: RunUpdate?) {
    if (update == null) return
    for (cue in update.cues) {
      when (cue) {
        is Cue.Say -> voice?.say(cue.text)
        is Cue.Cadence -> metronome?.spm = cue.spm
        is Cue.Buzz -> haptics?.buzz(cue.pulses)
        Cue.Interrupt -> voice?.interrupt()
        Cue.Finished -> Unit
      }
    }
    publish(update.workout)
    if (Cue.Finished in update.cues) finish()
  }

  private fun finish() {
    record()
    finishing = true
    tickJob?.cancel()
    metronome?.stop()
    metronome = null
    val coach = voice
    if (coach == null) finishService() else coach.whenIdle { finishService() }
  }

  /** Ends the service but leaves the finished workout on screen until the user dismisses it. */
  private fun finishService() {
    teardown()
    ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    stopSelf()
  }

  /** Hands the run's record to history (if the settings keep it) and to the summary screen. */
  private fun record() {
    val c = config ?: return
    val workout = lastWorkout ?: return
    val record = WorkoutRecord.of(c, startedAt, workout)
    val kept = SharedPrefsAppSettingsStore(this).load().history.keeps(record)
    if (kept) FileHistoryStore.get(this).put(record)
    WorkoutSession.end(record, kept)
    config = null
  }

  private fun stopWorkout() {
    if (run != null && !finishing) record() else if (!finishing) WorkoutSession.clear()
    teardown()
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
    haptics = null
    wakeLock?.let { if (it.isHeld) it.release() }
    wakeLock = null
    run = null
  }

  override fun onDestroy() {
    val wasRunning = run != null && !finishing
    teardown()
    if (wasRunning) WorkoutSession.clear()
    scope.cancel()
    super.onDestroy()
  }

  private fun publish(workout: ActiveWorkout) {
    lastWorkout = workout
    // Once finished, the summary takes over the screen.
    if (!workout.isFinished) WorkoutSession.update(workout)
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

    /** Stops a running workout; the service records it and shows its summary. */
    fun stop(context: Context) {
      if (WorkoutSession.state.value is WorkoutState.Running) send(context, ACTION_STOP)
    }

    private fun send(context: Context, action: String) {
      context.startService(intent(context, action))
    }

    private fun intent(context: Context, action: String) =
      Intent(context, WorkoutService::class.java).setAction(action)

    private fun Intent.putConfig(c: WorkoutConfig): Intent = putExtra("config", StoredJson.encodeToString(c))

    private fun Intent.toConfig(): WorkoutConfig? =
      getStringExtra("config")?.let {
        try {
          StoredJson.decodeFromString<WorkoutConfig>(it)
        } catch (_: IllegalArgumentException) {
          null
        }
      }
  }
}
