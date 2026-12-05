package com.southerntw.stride

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.southerntw.stride.data.FileHistoryStore
import com.southerntw.stride.data.SharedPrefsAppSettingsStore
import com.southerntw.stride.data.SharedPrefsSettingsStore
import com.southerntw.stride.service.WorkoutService
import com.southerntw.stride.ui.blocks.BlockEditorScreen
import com.southerntw.stride.ui.history.HistoryScreen
import com.southerntw.stride.ui.history.SessionActions
import com.southerntw.stride.ui.history.SessionScreen
import com.southerntw.stride.ui.settings.SettingsScreen
import com.southerntw.stride.ui.splash.StrideSplash
import com.southerntw.stride.ui.setup.SetupNavigation
import com.southerntw.stride.ui.setup.SetupScreen
import com.southerntw.stride.ui.setup.SetupViewModel
import com.southerntw.stride.ui.theme.StrideTheme
import com.southerntw.stride.ui.timer.TimerActions
import com.southerntw.stride.ui.timer.TimerScreen
import com.southerntw.stride.workout.History
import com.southerntw.stride.workout.WorkoutConfig
import com.southerntw.stride.workout.WorkoutSession
import com.southerntw.stride.workout.WorkoutState
import java.time.Instant
import java.time.ZoneId
import kotlinx.serialization.Serializable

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

/** Screens reached from setup, when no workout is running or being summed up. */
@Serializable private data object SetupKey : NavKey

@Serializable private data object BlocksKey : NavKey

@Serializable private data object HistoryKey : NavKey

@Serializable private data class SessionKey(val id: Long) : NavKey

@Serializable private data object SettingsKey : NavKey

/**
 * Shows the timer while a workout runs and its summary once it ends; otherwise setup and the
 * screens reached from it.
 */
@Composable
fun StrideApp() {
  // Once per launch: not again on rotation, and not when opened onto a running workout.
  var splashDone by rememberSaveable { mutableStateOf(WorkoutSession.state.value !is WorkoutState.Idle) }
  Crossfade(targetState = splashDone, label = "splash") { done ->
    if (done) StrideScreens() else StrideSplash(onFinished = { splashDone = true })
  }
}

@Composable
private fun StrideScreens() {
  val context = LocalContext.current
  val appContext = context.applicationContext
  val state by WorkoutSession.state.collectAsStateWithLifecycle()
  val setup: SetupViewModel = viewModel { SetupViewModel(SharedPrefsSettingsStore(appContext)) }
  val history = remember { FileHistoryStore.get(appContext) }
  val records by history.records.collectAsStateWithLifecycle()
  val backStack = rememberNavBackStack(SetupKey)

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

  val ended = state as? WorkoutState.Ended
  BackHandler(enabled = ended != null) { WorkoutSession.clear() }

  AnimatedContent(
    targetState = state,
    transitionSpec = { fadeIn() togetherWith fadeOut() },
    contentKey = { it::class },
    label = "workout",
  ) { shown ->
    when (shown) {
      is WorkoutState.Running -> {
        val movingFigure = remember { SharedPrefsAppSettingsStore(appContext).load().movingFigure }
        TimerScreen(
          workout = shown.workout,
          movingFigure = movingFigure,
          actions =
            TimerActions(
              onPause = { WorkoutService.pause(context) },
              onResume = { WorkoutService.resume(context) },
              onSkip = { WorkoutService.skip(context) },
              onStop = { WorkoutService.stop(context) },
            ),
        )
      }
      is WorkoutState.Ended -> {
        // History has the latest copy (e.g. marked complete); an unkept record only lives here.
        val record = records.find { it.id == shown.record.id } ?: shown.record
        SessionScreen(
          record = record,
          title = "just now",
          justFinished = true,
          kept = shown.kept,
          actions =
            SessionActions(
              onPrimary = { WorkoutSession.clear() },
              onRemove = {
                history.delete(record.id)
                WorkoutSession.clear()
              },
              onToggleMark = { history.put(record.copy(markedComplete = !record.markedComplete)) },
            ),
        )
      }
      WorkoutState.Idle -> Screens(backStack, setup, history, records, ::start)
    }
  }
}

@Composable
private fun Screens(
  backStack: NavBackStack<NavKey>,
  setup: SetupViewModel,
  history: FileHistoryStore,
  records: List<com.southerntw.stride.workout.WorkoutRecord>,
  onStart: (WorkoutConfig) -> Unit,
) {
  fun back() {
    if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
  }

  NavDisplay(
    backStack = backStack,
    onBack = ::back,
    entryProvider =
      entryProvider {
        entry<SetupKey> {
          SetupScreen(
            viewModel = setup,
            navigation =
              SetupNavigation(
                onStart = onStart,
                onSettings = { backStack.add(SettingsKey) },
                onHistory = { backStack.add(HistoryKey) },
                onEditBlocks = {
                  setup.clearSelection()
                  backStack.add(BlocksKey)
                },
              ),
          )
        }
        entry<BlocksKey> { BlockEditorScreen(setup, onDone = ::back) }
        entry<SettingsKey> { SettingsScreen(onBack = ::back) }
        entry<HistoryKey> { HistoryScreen(records, onBack = ::back, onOpen = { backStack.add(SessionKey(it)) }) }
        entry<SessionKey> { key ->
          val record = records.find { it.id == key.id }
          if (record == null) {
            // Deleted: nothing to show.
            LaunchedEffect(Unit) { back() }
          } else {
            SessionScreen(
              record = record,
              title = History.dayLabel(record.startedAt, Instant.now(), ZoneId.systemDefault(), withTime = true),
              justFinished = false,
              kept = true,
              actions =
                SessionActions(
                  onBack = ::back,
                  onPrimary = {
                    setup.runAgain(record.config)
                    backStack.clear()
                    backStack.add(SetupKey)
                  },
                  onRemove = {
                    history.delete(record.id)
                    back()
                  },
                  onToggleMark = { history.put(record.copy(markedComplete = !record.markedComplete)) },
                ),
            )
          }
        }
      },
  )
}
