package com.southerntw.stride

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.southerntw.stride.service.WorkoutService
import com.southerntw.stride.ui.setup.SetupScreen
import com.southerntw.stride.ui.theme.StrideTheme
import com.southerntw.stride.ui.timer.TimerScreen
import com.southerntw.stride.workout.WorkoutConfig
import com.southerntw.stride.workout.WorkoutSession

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    // The design is light-only, so always use dark system bar icons.
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
    )
    setContent { StrideTheme { StrideApp() } }
  }
}

/** Shows setup when idle and the timer while a workout is running or just finished. */
@Composable
fun StrideApp() {
  val context = LocalContext.current
  val workout by WorkoutSession.state.collectAsStateWithLifecycle()

  // The notification shows the countdown and controls; start either way if the user declines.
  var pendingConfig by remember { mutableStateOf<WorkoutConfig?>(null) }
  val notificationPermission =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
      pendingConfig?.let { WorkoutService.start(context, it) }
      pendingConfig = null
    }

  fun start(config: WorkoutConfig) {
    val needsPermission =
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
          PackageManager.PERMISSION_GRANTED
    if (needsPermission) {
      pendingConfig = config
      notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    } else {
      WorkoutService.start(context, config)
    }
  }

  // Keep the last workout around so the timer screen can fade out after it's cleared.
  var lastWorkout by remember { mutableStateOf(workout) }
  if (workout != null) lastWorkout = workout

  Crossfade(targetState = workout != null, label = "screen") { active ->
    val current = lastWorkout
    if (!active || current == null) {
      SetupScreen(onStart = ::start)
    } else {
      TimerScreen(
        workout = current,
        onPause = { WorkoutService.pause(context) },
        onResume = { WorkoutService.resume(context) },
        onSkip = { WorkoutService.skip(context) },
        onStop = { WorkoutService.stop(context) },
      )
    }
  }
}
