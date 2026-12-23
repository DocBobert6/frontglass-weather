package com.example.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.music.MusicSet
import com.example.ui.designsystem.FgSkin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_settings")

class SettingsManager(private val context: Context) {

    companion object {
        val KEY_USE_METRIC = booleanPreferencesKey("use_metric_units")
        val KEY_SELECTED_PLACE_ID = stringPreferencesKey("selected_place_id")
        val KEY_PIRATE_WEATHER_API_KEY = stringPreferencesKey("pirate_weather_api_key")
        val KEY_MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val KEY_APPEARANCE = stringPreferencesKey("appearance")
        val KEY_DESIGN = stringPreferencesKey("design")
        val KEY_CRT_FILTER_ENABLED = booleanPreferencesKey("crt_filter_enabled")
        val KEY_MUSIC_SET = stringPreferencesKey("music_set")
        val KEY_HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val KEY_REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val KEY_REDUCE_TRANSPARENCY = booleanPreferencesKey("reduce_transparency")
        val KEY_INCREASE_CONTRAST = booleanPreferencesKey("increase_contrast")
        val KEY_RADAR_SMOOTHING = booleanPreferencesKey("radar_smoothing")
        val KEY_GROUND_TRUTH_POLLEN = booleanPreferencesKey("ground_truth_pollen")
        val KEY_PIRATE_WEATHER_WORKING = booleanPreferencesKey("pirate_weather_working")
        val KEY_PIRATE_WEATHER_ATTEMPTED = booleanPreferencesKey("pirate_weather_attempted")
        val KEY_ALERTS_ENABLED = booleanPreferencesKey("alerts_enabled")
        val KEY_RAIN_ALERTS_ENABLED = booleanPreferencesKey("rain_alerts_enabled")
        val KEY_RAIN_ALERT_ACTIVE_SINCE = longPreferencesKey("rain_alert_active_since")
    }

    val useMetricFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_USE_METRIC] ?: false
    }

    // No default place: empty until the user selects one. (Selection lives
    // in Room; this flow is currently unused.)
    val selectedPlaceIdFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_SELECTED_PLACE_ID] ?: ""
    }

    val pirateWeatherApiKeyFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_PIRATE_WEATHER_API_KEY] ?: ""
    }

    // Pirate Weather "Key active" pill: true only after the client has
    // actually fetched usable minutely data with the stored key.
    // A stored key that has never successfully fetched does not show
    // as active. Reset whenever the key is saved/changed/cleared, so
    // a new key must re-verify before the pill appears.
    val pirateWeatherWorkingFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_PIRATE_WEATHER_WORKING] ?: false
    }

    // "Key failed" pills: true once a fetch has been attempted with
    // the stored key (whether or not it worked). A stored key that
    // was never tried shows no pill; a tried key that never delivered
    // shows KEY FAILED instead of a misleading blank.
    val pirateWeatherAttemptedFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_PIRATE_WEATHER_ATTEMPTED] ?: false
    }

    // Background music (Home toggle): off by default, remembered across launches.
    val musicEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_MUSIC_ENABLED] ?: false
    }

    // Appearance: "system" (default), "light", or "dark".
    val appearanceFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_APPEARANCE] ?: "system"
    }

    // Design skin: "higdroid" (default, including upgraders with no
    // stored value), "depthform", "higform", or "retro" (1.2.0).
    // A stored 1.1.0 selection is preserved; unknown values read as
    // HIGdroid. Picker order lives in FgSkin.
    val designFlow: Flow<String> = context.dataStore.data.map { preferences ->
        FgSkin.normalize(preferences[KEY_DESIGN])
    }

    // Radar CRT filter (1.2.0): shown only in the Retro skin, on by
    // default there — the era look includes the tube. The stored
    // value is kept while other skins are active and applies again
    // on returning to Retro.
    val crtFilterEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_CRT_FILTER_ENABLED] ?: true
    }

    // Music track set (1.2.0): "smooth_jazz" (default, including
    // upgraders) or "retro". Independent of the design skin.
    val musicSetFlow: Flow<String> = context.dataStore.data.map { preferences ->
        MusicSet.normalize(preferences[KEY_MUSIC_SET])
    }
    val hapticsEnabledFlow: Flow<Boolean> = context.dataStore.data.map { it[KEY_HAPTICS_ENABLED] ?: true }
    val reduceMotionFlow: Flow<Boolean> = context.dataStore.data.map { it[KEY_REDUCE_MOTION] ?: false }
    val reduceTransparencyFlow: Flow<Boolean> = context.dataStore.data.map { it[KEY_REDUCE_TRANSPARENCY] ?: false }
    val increaseContrastFlow: Flow<Boolean> = context.dataStore.data.map { it[KEY_INCREASE_CONTRAST] ?: false }

    // Radar smoothing (1.0.2): on by default, including for
    // upgraders who have no stored value yet. The Apple palette
    // applies either way; this controls smoothing and contouring.
    val radarSmoothingFlow: Flow<Boolean> = context.dataStore.data.map { it[KEY_RADAR_SMOOTHING] ?: true }

    // Ground-truth pollen lookup (1.0.3): on by default, including
    // for upgraders. Finds the nearest local counting station that
    // publishes its own measured pollen/mold counts.
    val groundTruthPollenFlow: Flow<Boolean> = context.dataStore.data.map { it[KEY_GROUND_TRUTH_POLLEN] ?: true }

    // 3.1 alert notifications: off by default — the user opts in via the
    // Settings toggle, which is also the moment the notification
    // permission is requested (never on first launch).
    val alertsEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_ALERTS_ENABLED] ?: false
    }

    // Build C rain-starting alerts: off by default (opt-in, like NWS
    // alerts). The worker only runs the rain check when this is on.
    val rainAlertsEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_RAIN_ALERTS_ENABLED] ?: false
    }

    // Build C dedupe: epoch millis of the last rain notification, or 0
    // when no rain event is in progress. One notification per rain
    // event — the flag, not the (drifting) forecast start time, is the
    // dedupe key. Cleared when a check finds no rain in 60 minutes.
    val rainAlertActiveSinceFlow: Flow<Long> = context.dataStore.data.map { preferences ->
        preferences[KEY_RAIN_ALERT_ACTIVE_SINCE] ?: 0L
    }

    suspend fun setUseMetric(useMetric: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_USE_METRIC] = useMetric
        }
    }

    suspend fun setSelectedPlaceId(placeId: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_SELECTED_PLACE_ID] = placeId
        }
    }

    suspend fun setPirateWeatherApiKey(key: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_PIRATE_WEATHER_API_KEY] = key
            // A changed key must re-verify before it can show active.
            preferences[KEY_PIRATE_WEATHER_WORKING] = false
            preferences[KEY_PIRATE_WEATHER_ATTEMPTED] = false
        }
    }

    suspend fun setPirateWeatherWorking(working: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_PIRATE_WEATHER_WORKING] = working
        }
    }

    suspend fun setPirateWeatherAttempted(attempted: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_PIRATE_WEATHER_ATTEMPTED] = attempted
        }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_MUSIC_ENABLED] = enabled
        }
    }

    suspend fun setAppearance(appearance: String) {
        context.dataStore.edit { it[KEY_APPEARANCE] = appearance }
    }
    suspend fun setDesign(design: String) {
        context.dataStore.edit { it[KEY_DESIGN] = FgSkin.normalize(design) }
    }
    suspend fun setCrtFilterEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_CRT_FILTER_ENABLED] = enabled }
    }
    suspend fun setMusicSet(musicSet: String) {
        context.dataStore.edit { it[KEY_MUSIC_SET] = MusicSet.normalize(musicSet) }
    }
    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_HAPTICS_ENABLED] = enabled }
    }
    suspend fun setReduceMotion(enabled: Boolean) {
        context.dataStore.edit { it[KEY_REDUCE_MOTION] = enabled }
    }
    suspend fun setReduceTransparency(enabled: Boolean) {
        context.dataStore.edit { it[KEY_REDUCE_TRANSPARENCY] = enabled }
    }
    suspend fun setIncreaseContrast(enabled: Boolean) {
        context.dataStore.edit { it[KEY_INCREASE_CONTRAST] = enabled }
    }
    suspend fun setRadarSmoothing(enabled: Boolean) {
        context.dataStore.edit { it[KEY_RADAR_SMOOTHING] = enabled }
    }

    suspend fun setGroundTruthPollen(enabled: Boolean) {
        context.dataStore.edit { it[KEY_GROUND_TRUTH_POLLEN] = enabled }
    }

    suspend fun setAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_ALERTS_ENABLED] = enabled
        }
    }

    suspend fun setRainAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_RAIN_ALERTS_ENABLED] = enabled
        }
    }

    suspend fun setRainAlertActiveSince(epochMs: Long) {
        context.dataStore.edit { preferences ->
            preferences[KEY_RAIN_ALERT_ACTIVE_SINCE] = epochMs
        }
    }
}
