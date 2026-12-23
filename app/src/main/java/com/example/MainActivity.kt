package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.ui.designsystem.shouldHideSystemBars
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.work.AlertNotifier
import com.example.music.BackgroundMusicPlayer
import com.example.ui.WeatherViewModel
import com.example.ui.navigation.ScreenDestination
import com.example.ui.navigation.WeatherNavDisplay
import com.example.ui.designsystem.FgTokens
import com.example.ui.theme.FrontglassTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    // Background music: owned by the Activity (never by a composable, so
    // it survives recomposition). Foreground-only — no service, no
    // notification, no background playback.
    private val musicPlayer by lazy { BackgroundMusicPlayer(this) }

    private val viewModel: WeatherViewModel by viewModels {
        val app = application as FrontglassWeatherApp
        WeatherViewModel.Factory(
            weatherRepository = app.container.weatherRepository,
            settingsManager = app.container.settingsManager,
            fusedLocationClient = app.container.fusedLocationClient,
            appContext = applicationContext,
            geocodingRepository = app.container.geocodingRepository
        )
    }

    // 3.1 notification deep link: a tap opens the Alerts screen on the
    // alert that was notified. Set from the launch intent (cold start) or
    // onNewIntent (app already running); the shell consumes it once.
    private val pendingDestination = MutableStateFlow<ScreenDestination?>(null)
    private val highlightAlertId = MutableStateFlow<String?>(null)

    private fun handleDeepLink(intent: Intent?) {
        when (intent?.getStringExtra(AlertNotifier.EXTRA_DESTINATION)) {
            AlertNotifier.DESTINATION_ALERTS -> {
                highlightAlertId.value = intent.getStringExtra(AlertNotifier.EXTRA_ALERT_ID)
                pendingDestination.value = ScreenDestination.Alerts
            }
            AlertNotifier.DESTINATION_HOME -> {
                highlightAlertId.value = null
                pendingDestination.value = ScreenDestination.Home
            }
            // Item 4: the radar widget's tap target.
            AlertNotifier.DESTINATION_RADAR -> {
                highlightAlertId.value = null
                pendingDestination.value = ScreenDestination.Radar
            }
        }
    }

    /**
     * Immersive chrome (1.0.3, Robert's direction): hide the Android
     * status and navigation bars; swipe from the edge reveals them
     * temporarily (immersive-sticky) and they re-hide. Named
     * deviation from HIGdroid's "Android owns status/nav bars" rule.
     * Multi-window keeps the system bars — the system owns layout
     * there. Re-applied on focus regain (returning from background,
     * dialogs, keyboard) so the bars never stay stuck visible.
     */
    private fun applyImmersiveChrome() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (shouldHideSystemBars(isInMultiWindowMode)) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyImmersiveChrome()
    }

    override fun onResume() {
        super.onResume()
        applyImmersiveChrome()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        applyImmersiveChrome()
        handleDeepLink(intent)

        setContent {
            val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()
            val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
            val selectedPlace by viewModel.selectedPlace.collectAsStateWithLifecycle()
            val loadError by viewModel.loadError.collectAsStateWithLifecycle()
            val savedPlaces by viewModel.savedPlaces.collectAsStateWithLifecycle()
            val useMetric by viewModel.useMetric.collectAsStateWithLifecycle()
            val pirateWeatherApiKey by viewModel.pirateWeatherApiKey.collectAsStateWithLifecycle()
            val pirateWeatherWorking by viewModel.pirateWeatherWorking.collectAsStateWithLifecycle()
            val pirateWeatherAttempted by viewModel.pirateWeatherAttempted.collectAsStateWithLifecycle()
            val regionalPoints by viewModel.regionalPoints.collectAsStateWithLifecycle()
            val musicEnabled by viewModel.musicEnabled.collectAsStateWithLifecycle()
            val appearance by viewModel.appearance.collectAsStateWithLifecycle()
            val design by viewModel.design.collectAsStateWithLifecycle()
            val crtFilterEnabled by viewModel.crtFilterEnabled.collectAsStateWithLifecycle()
            val musicSet by viewModel.musicSet.collectAsStateWithLifecycle()
            val hapticsEnabled by viewModel.hapticsEnabled.collectAsStateWithLifecycle()
            val reduceMotion by viewModel.reduceMotion.collectAsStateWithLifecycle()
            val reduceTransparency by viewModel.reduceTransparency.collectAsStateWithLifecycle()
            val increaseContrast by viewModel.increaseContrast.collectAsStateWithLifecycle()
            val radarSmoothing by viewModel.radarSmoothing.collectAsStateWithLifecycle()
            val groundTruthPollen by viewModel.groundTruthPollen.collectAsStateWithLifecycle()
            val alertsEnabled by viewModel.alertsEnabled.collectAsStateWithLifecycle()
            val rainAlertsEnabled by viewModel.rainAlertsEnabled.collectAsStateWithLifecycle()
            val pendingNav by pendingDestination.collectAsStateWithLifecycle()
            val highlightAlert by highlightAlertId.collectAsStateWithLifecycle()

            // The Home music toggle is the master switch: flip the player
            // on/off. The player itself gates on the foreground state.
            LaunchedEffect(musicEnabled) {
                musicPlayer.setEnabled(musicEnabled)
            }

            // Track set (Settings -> Music): independent of skin.
            LaunchedEffect(musicSet) {
                musicPlayer.setTrackSet(musicSet)
            }

            // Radar smoothing setting -> shader chain state (1.0.2).
            LaunchedEffect(radarSmoothing) {
                com.example.ui.radar.engine.RadarRenderState.smoothingEnabled = radarSmoothing
            }

            // Status-bar icons follow the appearance: dark icons on the
            // light grouped background, light icons in dark mode.
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !FgTokens.dark
                controller.isAppearanceLightNavigationBars = !FgTokens.dark
            }

            FrontglassTheme(
                appearance = appearance,
                design = design,
                increaseContrast = increaseContrast,
                reduceTransparency = reduceTransparency,
                reduceMotion = reduceMotion,
                hapticsEnabled = hapticsEnabled,
                crtEnabled = crtFilterEnabled
            ) {
                WeatherNavDisplay(
                    viewModel = viewModel,
                    weatherState = weatherState,
                    isRefreshing = isRefreshing,
                    selectedPlace = selectedPlace,
                    loadError = loadError,
                    savedPlaces = savedPlaces,
                    useMetric = useMetric,
                    pirateWeatherApiKey = pirateWeatherApiKey,
                    pirateWeatherWorking = pirateWeatherWorking,
                    pirateWeatherAttempted = pirateWeatherAttempted,
                    regionalPoints = regionalPoints,
                    musicEnabled = musicEnabled,
                    onToggleMusic = remember(musicEnabled) { { viewModel.setMusicEnabled(!musicEnabled) } },
                    appearance = appearance,
                    onSetAppearance = remember(viewModel) { { value: String -> viewModel.setAppearance(value) } },
                    design = design,
                    onSetDesign = remember(viewModel) { { value: String -> viewModel.setDesign(value) } },
                    crtFilterEnabled = crtFilterEnabled,
                    onSetCrtFilterEnabled = remember(viewModel) { { enabled: Boolean -> viewModel.setCrtFilterEnabled(enabled) } },
                    musicSet = musicSet,
                    onSetMusicSet = remember(viewModel) { { value: String -> viewModel.setMusicSet(value) } },
                    hapticsEnabled = hapticsEnabled,
                    onSetHapticsEnabled = remember(viewModel) { { enabled: Boolean -> viewModel.setHapticsEnabled(enabled) } },
                    reduceMotion = reduceMotion,
                    onSetReduceMotion = remember(viewModel) { { enabled: Boolean -> viewModel.setReduceMotion(enabled) } },
                    reduceTransparency = reduceTransparency,
                    onSetReduceTransparency = remember(viewModel) { { enabled: Boolean -> viewModel.setReduceTransparency(enabled) } },
                    increaseContrast = increaseContrast,
                    onSetIncreaseContrast = remember(viewModel) { { enabled: Boolean -> viewModel.setIncreaseContrast(enabled) } },
                    radarSmoothing = radarSmoothing,
                    onSetRadarSmoothing = remember(viewModel) { { enabled: Boolean -> viewModel.setRadarSmoothing(enabled) } },
                    groundTruthPollen = groundTruthPollen,
                    onSetGroundTruthPollen = remember(viewModel) { { enabled: Boolean -> viewModel.setGroundTruthPollen(enabled) } },
                    alertsEnabled = alertsEnabled,
                    onSetAlertsEnabled = remember(viewModel) { { enabled: Boolean -> viewModel.setAlertsEnabled(enabled) } },
                    rainAlertsEnabled = rainAlertsEnabled,
                    onSetRainAlertsEnabled = remember(viewModel) { { enabled: Boolean -> viewModel.setRainAlertsEnabled(enabled) } },
                    pendingDestination = pendingNav,
                    highlightAlertId = highlightAlert,
                    onPendingDestinationConsumed = remember { {
                        pendingDestination.value = null
                        highlightAlertId.value = null
                    } }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLink(intent)
    }

    override fun onStart() {
        super.onStart()
        musicPlayer.onForeground()
    }

    override fun onStop() {
        musicPlayer.onBackground()
        super.onStop()
    }

    override fun onDestroy() {
        musicPlayer.release()
        super.onDestroy()
    }
}
