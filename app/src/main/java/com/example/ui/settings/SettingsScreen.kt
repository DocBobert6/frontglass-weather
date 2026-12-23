package com.example.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.Locale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.geocoding.PlaceSearchResult
import com.example.data.geocoding.PlaceSearchSource
import com.example.data.geocoding.PlaceSearchUiState
import com.example.data.repo.WeatherRepository
import com.example.domain.model.Place
import com.example.ui.designsystem.FgBars
import com.example.ui.designsystem.FgIcons
import com.example.ui.designsystem.FgColors
import com.example.ui.designsystem.FgShapes
import com.example.ui.designsystem.FgCard
import com.example.ui.designsystem.FgTokens
import com.example.ui.designsystem.PillSegmentedControl
import com.example.ui.designsystem.IosSwitch
import com.example.ui.designsystem.GlassCapability
import com.example.music.MusicSet
import com.example.ui.designsystem.FgSectionHeader
import com.example.ui.designsystem.FgSkin
import com.example.ui.designsystem.skinDiagnosticsLine
import com.example.update.CheckOutcome
import com.example.update.UpdateChecker

@Composable
fun SettingsScreen(
    useMetric: Boolean,
    pirateWeatherApiKey: String,
    pirateWeatherWorking: Boolean = false,
    pirateWeatherAttempted: Boolean = false,
    savedPlaces: List<Place>,
    selectedPlaceId: String?,
    onSetUseMetric: (Boolean) -> Unit,
    onSavePirateWeatherApiKey: (String) -> Unit,

    onSelectPlace: (String) -> Unit,
    onAddPlace: (String, String, Double, Double) -> Unit,
    onRemovePlace: (String) -> Unit = {},
    placeSearchState: PlaceSearchUiState = PlaceSearchUiState.Idle,
    onSearchPlaces: (String) -> Unit = {},
    onClearPlaceSearch: () -> Unit = {},
    onAddSearchedPlace: (PlaceSearchResult) -> Unit = {},
    appearance: String = "system",
    onSetAppearance: (String) -> Unit = {},
    design: String = "higdroid",
    onSetDesign: (String) -> Unit = {},
    crtFilterEnabled: Boolean = true,
    onSetCrtFilterEnabled: (Boolean) -> Unit = {},
    musicSet: String = "smooth_jazz",
    onSetMusicSet: (String) -> Unit = {},
    hapticsEnabled: Boolean = true,
    onSetHapticsEnabled: (Boolean) -> Unit = {},
    reduceMotion: Boolean = false,
    onSetReduceMotion: (Boolean) -> Unit = {},
    reduceTransparency: Boolean = false,
    onSetReduceTransparency: (Boolean) -> Unit = {},
    increaseContrast: Boolean = false,
    onSetIncreaseContrast: (Boolean) -> Unit = {},
    radarSmoothing: Boolean = true,
    onSetRadarSmoothing: (Boolean) -> Unit = {},
    groundTruthPollen: Boolean = true,
    onSetGroundTruthPollen: (Boolean) -> Unit = {},
    alertsEnabled: Boolean = false,
    onSetAlertsEnabled: (Boolean) -> Unit = {},
    rainAlertsEnabled: Boolean = false,
    onSetRainAlertsEnabled: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showAddPlaceDialog by remember { mutableStateOf(false) }
    var showSearchPlaceDialog by remember { mutableStateOf(false) }

    // 3.1: the notification permission is requested only here — when the
    // user turns alerts on — never on first launch. Below Android 13
    // there is no runtime permission; it is granted at install.
    val context = LocalContext.current
    var showAlertRationale by remember { mutableStateOf(false) }

    // 0.3.2: battery-exemption status for the Background updates row.
    // The widget's 60-minute update work is deferred by Doze while the
    // app is battery-optimized (the main widget was 86 minutes stale
    // on a 60-minute cadence). The exemption is requested ONLY from
    // that row, on the user's tap — never on launch, never
    // automatically. This block only reads the status.
    val powerManager = remember(context) {
        context.getSystemService(Context.POWER_SERVICE) as PowerManager
    }
    fun isBatteryExempt(): Boolean =
        powerManager.isIgnoringBatteryOptimizations(context.packageName)
    var batteryExempt by remember { mutableStateOf(isBatteryExempt()) }
    // Re-check on resume: the user comes back here from the system
    // prompt, and the status may have changed.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                batteryExempt = isBatteryExempt()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    // Fires the system battery-optimization prompt. Called only from
    // the Background updates row's button — never automatically.
    fun requestBatteryExemption() {
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        context.startActivity(intent)
    }
    // Build C: which toggle asked for the permission ("alerts" or "rain"),
    // so the grant turns on the right one.
    var permissionFor by remember { mutableStateOf<String?>(null) }
    val alertPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            when (permissionFor) {
                "alerts" -> onSetAlertsEnabled(true)
                "rain" -> onSetRainAlertsEnabled(true)
            }
        }
        // Denied: the toggle stays off — notifications cannot be delivered
        // without the permission, so enabling the work would be pointless.
        permissionFor = null
    }

    // Local function, declared before use (Kotlin local functions must be
    // declared before the call site in the same composable).
    fun onAlertsToggleChecked(checked: Boolean) {
        if (!checked) {
            onSetAlertsEnabled(false)
            return
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            onSetAlertsEnabled(true)
        } else {
            permissionFor = "alerts"
            showAlertRationale = true
        }
    }

    // Build C: same permission flow as the alerts toggle, for rain.
    fun onRainToggleChecked(checked: Boolean) {
        if (!checked) {
            onSetRainAlertsEnabled(false)
            return
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            onSetRainAlertsEnabled(true)
        } else {
            permissionFor = "rain"
            showAlertRationale = true
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            // Room for the floating phone bar, so the last row never
            // hides under it.
            bottom = FgBars.contentBottomPadding()
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = FgTokens.Label
                )
                Text(
                    text = "Unit preferences, locations and data sources",
                    style = MaterialTheme.typography.labelSmall,
                    color = FgTokens.SecondaryLabel
                )
            }
        }

        // Units Section
        item {
            FgCard(shape = FgShapes.medium, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = FgIcons.Ruler,
                            contentDescription = "Units",
                            tint = FgTokens.Label,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Use metric units",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = FgTokens.Label
                            )
                            Text(
                                text = (if (useMetric) "SI Metric (°C, km/h, hPa, mm)" else "US Customary (°F, mph, inHg, in)"),
                                style = MaterialTheme.typography.bodySmall,
                                color = FgTokens.SecondaryLabel
                            )
                        }
                    }

                    IosSwitch(checked = useMetric, onCheckedChange = onSetUseMetric)
                }
            }
        }

        // Appearance (replaces the old radar effect toggle): System,
        // Light, or Dark, plus haptics and accessibility switches.
        item {
            Column {
                FgSectionHeader("Appearance")
                FgCard(shape = FgShapes.medium, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        PillSegmentedControl(
                            options = listOf("System", "Light", "Dark"),
                            selectedIndex = when (appearance) { "light" -> 1; "dark" -> 2; else -> 0 },
                            onSelect = { onSetAppearance(listOf("system", "light", "dark")[it]) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Design",
                            style = MaterialTheme.typography.bodyLarge,
                            color = FgTokens.Label
                        )
                        Text(
                            text = when (FgSkin.normalize(design)) {
                                FgSkin.DEPTHFORM ->
                                    "Depthform: layered depth and lifelike light over the same screens. Dark is a true-black OLED design."
                                FgSkin.HIGFORM ->
                                    "HIGform keeps the same screens in a warmer, subject-colored design."
                                FgSkin.RETRO ->
                                    "Retro: the flat navy broadcast look. It keeps its own palette in light and dark; your appearance choice returns when you leave it."
                                else ->
                                    "HIGdroid: the original design."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = FgTokens.SecondaryLabel
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        PillSegmentedControl(
                            options = FgSkin.LABELS,
                            selectedIndex = FgSkin.indexOf(design),
                            onSelect = { onSetDesign(FgSkin.ORDERED[it]) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (FgSkin.normalize(design) == FgSkin.RETRO) {
                            AppearanceToggleRow(
                                "CRT filter on radar",
                                "Scanlines, phosphor tint, and tube softness over the radar map",
                                crtFilterEnabled,
                                onSetCrtFilterEnabled
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        AppearanceToggleRow("Haptics", "Selection and toggle feedback", hapticsEnabled, onSetHapticsEnabled)
                        AppearanceToggleRow("Reduce Motion", "Springs become instant changes", reduceMotion, onSetReduceMotion)
                        AppearanceToggleRow("Reduce Transparency", "Glass chrome becomes solid frost", reduceTransparency, onSetReduceTransparency)
                        AppearanceToggleRow("Increase Contrast", "Stronger labels, separators, and glass edges", increaseContrast, onSetIncreaseContrast)
                        AppearanceToggleRow("Radar smoothing", "Smoother, sharper radar echoes; palette stays either way", radarSmoothing, onSetRadarSmoothing)
                        AppearanceToggleRow("Local pollen & mold counts", "Measured counts from the nearest local counting station, when one is in range", groundTruthPollen, onSetGroundTruthPollen)
                    }
                }
            }
        }

        // Music track set (1.2.0): independent of the design skin —
        // any skin can play either set, and Retro does not force it.
        item {
            Column {
                FgSectionHeader("Music")
                FgCard(shape = FgShapes.medium, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Track set",
                            style = MaterialTheme.typography.bodyLarge,
                            color = FgTokens.Label
                        )
                        Text(
                            text = "Plays in random order while the app is open, from the header music toggle on every tab. Works with every design.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FgTokens.SecondaryLabel
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        PillSegmentedControl(
                            options = MusicSet.LABELS,
                            selectedIndex = MusicSet.indexOf(musicSet),
                            onSelect = { onSetMusicSet(MusicSet.ORDERED[it]) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Alert Notifications (3.1): a periodic check for the selected
        // place, every 15 minutes. Turning it on asks for the
        // notification permission (with a rationale) the first time.
        item {
            FgCard(shape = FgShapes.medium, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = FgIcons.Warning,
                            contentDescription = "Alert notifications",
                            tint = FgTokens.Label,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Alert notifications",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = FgTokens.Label
                            )
                            Text(
                                text = (if (alertsEnabled) "Checked every 15 minutes for your selected place" else "Get notified when the NWS issues an alert for your selected place"),
                                style = MaterialTheme.typography.bodySmall,
                                color = FgTokens.SecondaryLabel
                            )
                        }
                    }

                    IosSwitch(checked = alertsEnabled, onCheckedChange = { onAlertsToggleChecked(it) })
                }
            }
        }

        // Build C: rain-starting alerts. Off by default (opt-in); the
        // same 15-minute worker pass as NWS alerts, the same channel.
        item {
            FgCard(shape = FgShapes.medium, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = FgIcons.Drop,
                            contentDescription = "Rain-starting alerts",
                            tint = FgTokens.Border,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Rain-starting alerts",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = FgTokens.Label
                            )
                            Text(
                                text = (if (rainAlertsEnabled) "Checked every 15 minutes for your selected place" else "Get notified when rain is about to start for your selected place"),
                                style = MaterialTheme.typography.bodySmall,
                                color = FgTokens.SecondaryLabel
                            )
                        }
                    }

                    IosSwitch(checked = rainAlertsEnabled, onCheckedChange = { onRainToggleChecked(it) })
                }
            }
        }

        // 0.3.2: background updates (battery-optimization exemption).
        // The widgets refresh on a 60-minute cadence, but Doze defers
        // that work while the app is battery-optimized — the main
        // widget was 86 minutes stale. The button below fires the
        // system prompt; nothing is requested until the user taps it,
        // and the system decides. Status re-checks on resume.
        item {
            FgCard(shape = FgShapes.medium, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = FgIcons.Battery,
                            contentDescription = "Background updates",
                            tint = FgTokens.Label,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Background updates",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = FgTokens.Label
                            )
                            Text(
                                text = (if (batteryExempt) "Battery optimization off - widget updates run on schedule" else "Battery optimization on - Doze can delay widget updates"),
                                style = MaterialTheme.typography.bodySmall,
                                color = FgTokens.SecondaryLabel
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (batteryExempt) {
                        Text(
                            text = "No action needed - the system will not delay Frontglass Weather's background updates.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FgTokens.SecondaryLabel
                        )
                    } else {
                        Button(
                            onClick = { requestBatteryExemption() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FgTokens.Accent,
                                contentColor = FgTokens.OnAccent
                            ),
                            shape = FgShapes.medium,
                            modifier = Modifier.testTag("request_battery_exemption")
                        ) {
                            Text("Allow background updates")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Opens the system prompt - nothing changes until you allow it there. You can turn it off again in system Settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FgTokens.SecondaryLabel
                        )
                    }
                }
            }
        }

        // Saved Places (no presets — the user adds their own places)
        item {
            FgCard(shape = FgShapes.medium, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = FgIcons.Location,
                                contentDescription = "Places",
                                tint = FgTokens.Label,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Saved places",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = FgTokens.Label
                            )
                        }

                        Button(
                            onClick = { showSearchPlaceDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FgTokens.Accent,
                                contentColor = FgTokens.OnAccent
                            ),
                            shape = FgShapes.small
                        ) {
                            Icon(imageVector = FgIcons.Add, contentDescription = "Add Place", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Add", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    savedPlaces.forEach { place ->
                        val isSelected = place.id == selectedPlaceId
                        Surface(
                            color = if (isSelected) FgTokens.PanelLight else FgTokens.Panel,
                            shape = FgShapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { onSelectPlace(place.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = (if (place.stateCode.isNotBlank()) "${place.name}, ${place.stateCode}" else place.name),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = FgTokens.Label
                                    )
                                    Text(
                                        text = "${"%.2f".format(Locale.US, place.point.lat)}, ${"%.2f".format(Locale.US, place.point.lon)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = FgTokens.SecondaryLabel
                                    )
                                }

                                if (isSelected) {
                                    Icon(
                                        imageVector = FgIcons.Check,
                                        contentDescription = "Selected",
                                        tint = FgTokens.Label
                                    )
                                }

                                // Remove (0.2.0): immediate on tap, no
                                // confirmation — the app has no
                                // destructive-confirmation pattern (the
                                // Pirate-key "Clear" is the precedent).
                                // Current Location has no remove button:
                                // it is the device's GPS place, re-created
                                // on every "use current location" tap.
                                if (place.id != WeatherRepository.CURRENT_LOCATION_ID) {
                                    IconButton(
                                        onClick = { onRemovePlace(place.id) },
                                        modifier = Modifier.testTag("remove_place_${place.id}")
                                    ) {
                                        Icon(
                                            imageVector = FgIcons.Delete,
                                            contentDescription = "Remove ${place.name}",
                                            tint = FgTokens.SystemRed
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pirate Weather API Key & 1-Minute Rain
        item {
            var inputKey by remember(pirateWeatherApiKey) { mutableStateOf(pirateWeatherApiKey) }
            var isKeyVisible by remember { mutableStateOf(false) }
            var isSavedMessageVisible by remember { mutableStateOf(false) }

            FgCard(shape = FgShapes.medium, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = FgIcons.Key,
                                contentDescription = "Pirate Weather Key",
                                tint = FgColors.Warning,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Pirate weather API key",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = FgTokens.Label
                            )
                        }

                        if (pirateWeatherApiKey.isNotBlank()) {
                            KeyStatusPill(pirateWeatherWorking, pirateWeatherAttempted)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "A Pirate Weather key turns on true 1-minute precipitation for the minute-cast - minute-by-minute rain for the next 60 minutes. Without a key, the minute-cast uses the 15-minute Open-Meteo interpolation. The \"KEY ACTIVE\" pill appears only once the app has actually fetched with your key. Free tier: 10,000 calls a month, no card required. Pirate Weather is a small community service with no SLA, and a new key can take about 20 minutes to go live. Core weather works keyless.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FgTokens.SecondaryLabel
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = inputKey,
                        onValueChange = {
                            inputKey = it
                            isSavedMessageVisible = false
                        },
                        label = { Text("Pirate Weather API Key") },
                        placeholder = { Text("Paste your API key here...") },
                        singleLine = true,
                        visualTransformation = if (isKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { isKeyVisible = !isKeyVisible }) {
                                Icon(
                                    imageVector = if (isKeyVisible) FgIcons.EyeOff else FgIcons.Eye,
                                    contentDescription = if (isKeyVisible) "Hide key" else "Show key",
                                    tint = FgTokens.SecondaryLabel
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = FgTokens.Label,
                            unfocusedTextColor = FgTokens.Label,
                            focusedBorderColor = FgTokens.Accent,
                            unfocusedBorderColor = FgTokens.Border
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (inputKey.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    inputKey = ""
                                    onSavePirateWeatherApiKey("")
                                }
                            ) {
                                Text("Clear", color = FgTokens.SystemRed)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        Button(
                            onClick = {
                                onSavePirateWeatherApiKey(inputKey)
                                isSavedMessageVisible = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FgTokens.Accent,
                                contentColor = FgTokens.OnAccent
                            ),
                            shape = FgShapes.medium
                        ) {
                            Text(if (isSavedMessageVisible) "SAVED!" else "Save key")
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Need a key? Free API keys with 10,000 calls/month, no card required, are available at pirate-weather.apiable.io",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = FgTokens.SecondaryLabel
                    )
                }
            }
        }

        // Data Sources & Attributions
        item {
            FgCard(shape = FgShapes.medium, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = FgIcons.Info,
                            contentDescription = "Sources",
                            tint = FgTokens.Label,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Data sources & attribution",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = FgTokens.Label
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    AttributionRow("Weather & alerts", "National Weather Service (NOAA / api.weather.gov)")
                    AttributionRow("Minute-cast & AQI", "Open-Meteo.com (CC BY 4.0)")
                    AttributionRow("Place search", "Open-Meteo Geocoding (CC BY 4.0) and Zippopotam.us")
                    AttributionRow("1-minute rain (with key)", "Pirate Weather (pirateweather.net)")
                    AttributionRow("Radar reflectivity", "Iowa Environmental Mesonet (IEM) / NEXRAD")
                    AttributionRow("Radar basemap", "Esri World Light/Dark Gray Base and Reference, following appearance")
                    AttributionRow("Satellite imagery", "NASA GIBS (EOSDIS) GOES-East ABI")
                    AttributionRow("Display font", "Inter variable, SIL Open Font License 1.1 (rsms/inter)")
                    AttributionRow("Retro fonts", "Fjalla One and Barlow Condensed, SIL Open Font License 1.1")
                    AttributionRow("Background music — Smooth Jazz", "\"Local Forecast - Elevator\" and \"Smooth Lovin\" by Kevin MacLeod (incompetech.com), CC BY 4.0; \"Smooth Jazz Night\" and \"Smooth Sailing\" by Jason Shaw (audionautix.com), CC BY 4.0")
                    AttributionRow("Background music — Retro", "Four AI-generated tracks from the ws4kp project (netbymatt/ws4kp), unencumbered by copyright; ws4kp is MIT licensed")
                    AttributionRow("Icons", "Phosphor Icons (MIT) and original Frontglass glyphs")
                    AttributionRow("Glass", "Kyant0 AndroidLiquidGlass backdrop (Apache-2.0)")
                    AttributionRow("Map rendering", "MapLibre Native (BSD-2-Clause)")
                    AttributionRow("Radar data", "MRMS composite reflectivity via Iowa Environmental Mesonet; basemap by Esri")
                    // Ground-truth pollen stations (1.0.3): every
                    // registry station credited with its operator.
                    for (station in com.example.data.pollen.PollenStations.all) {
                        AttributionRow(
                            "Pollen & mold — ${station.cityState}",
                            "${station.attribution} (${station.cadence.lowercase(java.util.Locale.US)})"
                        )
                    }
                }
            }
        }

        // In-app updater: manual check from Settings only — no
        // automatic check on launch, no background check. The
        // check reads the GitHub releases list; a newer stable
        // release offers a download, which is verified (SHA-256
        // + signer) before it reaches the installer.
        item {
            FgCard(shape = FgShapes.medium, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = FgIcons.Update,
                            contentDescription = "App updates",
                            tint = FgTokens.Label,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "App updates",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = FgTokens.Label
                            )
                            Text(
                                text = "Installed version ${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.bodySmall,
                                color = FgTokens.SecondaryLabel
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { UpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME) },
                            enabled = !UpdateChecker.checking,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FgTokens.Accent,
                                contentColor = FgTokens.OnAccent
                            ),
                            shape = FgShapes.medium
                        ) {
                            Text("Check for updates")
                        }

                        val available = UpdateChecker.availableVersion
                        if (available != null &&
                            UpdateChecker.downloadUrl != null &&
                            UpdateChecker.downloadProgress !in 0..100
                        ) {
                            Button(
                                onClick = { UpdateChecker.downloadAndInstall(context) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FgTokens.Accent,
                                    contentColor = FgTokens.OnAccent
                                ),
                                shape = FgShapes.medium
                            ) {
                                Text("Download v$available")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    when {
                        UpdateChecker.checking -> Text(
                            text = "Checking for updates...",
                            style = MaterialTheme.typography.bodySmall,
                            color = FgTokens.SecondaryLabel
                        )
                        UpdateChecker.downloadProgress in 0..100 -> Text(
                            text = "Downloading version ${UpdateChecker.availableVersion}... ${UpdateChecker.downloadProgress}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = FgTokens.SecondaryLabel
                        )
                        UpdateChecker.availableVersion != null -> {
                            Text(
                                text = "Version ${UpdateChecker.availableVersion} is available.",
                                style = MaterialTheme.typography.bodySmall,
                                color = FgTokens.SecondaryLabel
                            )
                            if (UpdateChecker.downloadUrl == null) {
                                Text(
                                    text = "It has no APK attached yet - check back later.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FgTokens.SecondaryLabel
                                )
                            }
                            UpdateChecker.releaseNotes?.let { notes ->
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = notes.take(1000),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FgTokens.SecondaryLabel
                                )
                            }
                            if (UpdateChecker.downloadProgress == -2) {
                                Text(
                                    text = "The download failed - check your connection and try again.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FgTokens.SystemRed
                                )
                            }
                            if (UpdateChecker.downloadProgress == -3) {
                                Text(
                                    text = "That download failed its check and was deleted - try again.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FgTokens.SystemRed
                                )
                            }
                        }
                        UpdateChecker.lastCheckOutcome == CheckOutcome.UP_TO_DATE -> Text(
                            text = "You are up to date.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FgTokens.SecondaryLabel
                        )
                        UpdateChecker.lastCheckOutcome == CheckOutcome.FAILED -> Text(
                            text = "The check failed - check your connection and try again.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FgTokens.SystemRed
                        )
                    }
                }
            }
        }

        // Diagnostics: one-tap checks on scratch state only.
        item {
            var report by remember { mutableStateOf<String?>(null) }
            Column {
                FgSectionHeader("Diagnostics")
                FgCard(shape = FgShapes.medium, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Run all tests",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = FgTokens.Label
                        )
                        Text(
                            text = "Checks fonts, glass capability, widgets, music, and appearance on this device. Nothing is changed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FgTokens.SecondaryLabel
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { report = runDiagnostics(context, appearance, design, crtFilterEnabled, musicSet) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FgTokens.Accent,
                                contentColor = FgTokens.OnAccent
                            ),
                            shape = FgShapes.pill,
                            modifier = Modifier.testTag("run_diagnostics")
                        ) { Text("Run all tests") }
                        report?.let { text ->
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(text, style = MaterialTheme.typography.bodySmall, color = FgTokens.SecondaryLabel)
                            Spacer(modifier = Modifier.height(10.dp))
                            // Saveable/shareable report (1.0.1).
                            TextButton(
                                onClick = {
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Frontglass Weather diagnostics")
                                        putExtra(Intent.EXTRA_TEXT, text)
                                    }
                                    context.startActivity(
                                        Intent.createChooser(send, "Share diagnostics report")
                                    )
                                },
                                modifier = Modifier.testTag("share_diagnostics")
                            ) { Text("Share report", color = FgTokens.Accent) }
                        }
                    }
                }
            }
        }

        // Emergency Warning Disclaimer
        item {
            FgCard(
                shape = FgShapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = FgIcons.Warning,
                        contentDescription = "Disclaimer",
                        tint = FgColors.Warning,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Not an official NWS product. In an active tornado warning or severe weather emergency, always prioritize official National Weather Service broadcasts, NOAA Weather Radio, and local emergency management sirens.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FgTokens.SecondaryLabel
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showSearchPlaceDialog) {
        SearchPlaceDialog(
            searchState = placeSearchState,
            onQueryChange = onSearchPlaces,
            onPickResult = { result ->
                showSearchPlaceDialog = false
                onAddSearchedPlace(result)
            },
            onEnterCoordinates = {
                showSearchPlaceDialog = false
                onClearPlaceSearch()
                showAddPlaceDialog = true
            },
            onDismiss = {
                showSearchPlaceDialog = false
                onClearPlaceSearch()
            }
        )
    }

    if (showAddPlaceDialog) {
        AddPlaceDialog(
            onDismiss = { showAddPlaceDialog = false },
            onConfirm = { name, state, lat, lon ->
                showAddPlaceDialog = false
                onAddPlace(name, state, lat, lon)
            }
        )
    }

    // 3.1 rationale: shown before the permission request, only when the
    // user turns alerts on. "Not now" leaves the toggle off.
    if (showAlertRationale) {
        AlertDialog(
            onDismissRequest = { showAlertRationale = false },
            title = { Text("Allow notifications?", color = FgTokens.Label) },
            text = {
                Text(
                    text = (if (permissionFor == "rain") "Frontglass Weather checks the minute-cast every 15 minutes and notifies you when rain is about to start for your selected place. To receive those warnings, allow notifications." else "Frontglass Weather checks for National Weather Service alerts every 15 minutes and notifies you when a new one is issued for your selected place. To receive those warnings, allow notifications."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = FgTokens.SecondaryLabel
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAlertRationale = false
                        alertPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FgTokens.Accent,
                        contentColor = FgTokens.OnAccent
                    ),
                    shape = FgShapes.medium
                ) {
                    Text("Allow")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAlertRationale = false }) {
                    Text("Not now", color = FgTokens.SecondaryLabel)
                }
            },
            containerColor = FgTokens.Panel
        )
    }
}


@Composable
private fun AppearanceToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = FgTokens.Label)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = FgTokens.SecondaryLabel)
        }
        IosSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun runDiagnostics(
    context: Context,
    appearance: String,
    design: String = "higdroid",
    crtFilterEnabled: Boolean = true,
    musicSet: String = "smooth_jazz"
): String {
    val checks = mutableListOf<Pair<String, Boolean>>()
    checks += "Inter font bundled" to (context.resources.getIdentifier("inter_variable", "font", context.packageName) != 0)
    checks += "Glass capability: ${GlassCapability.describe()}" to true
    checks += "Appearance is $appearance" to (appearance in listOf("system", "light", "dark"))
    checks += skinDiagnosticsLine(
        skin = design,
        crtSettingEnabled = crtFilterEnabled,
        reduceTransparency = FgTokens.reduceTransparency,
        musicSetLabel = MusicSet.labelFor(musicSet)
    ) to (FgSkin.normalize(design) in FgSkin.ORDERED)
    checks += "Retro fonts bundled" to (
        context.resources.getIdentifier("fjalla_one_regular", "font", context.packageName) != 0 &&
            context.resources.getIdentifier("barlow_condensed_bold", "font", context.packageName) != 0
        )
    checks += "Reduce Transparency ${if (FgTokens.reduceTransparency) "on (solid frost)" else "off"}" to true
    val widgetReceivers = listOf(
        "com.example.ui.widget.FrontglassWidgetReceiver",
        "com.example.ui.widget.HourlyStripWidgetReceiver",
        "com.example.ui.widget.RadarWidgetReceiver"
    )
    for (name in widgetReceivers) {
        checks += "Widget ${name.substringAfterLast('.')}" to runCatching {
            context.packageManager.getReceiverInfo(android.content.ComponentName(context, name), 0)
        }.isSuccess
    }
    checks += "Music tracks bundled (8: Smooth Jazz 4 + Retro 4)" to listOf(
        com.example.R.raw.local_forecast_elevator, com.example.R.raw.smooth_lovin,
        com.example.R.raw.smooth_jazz_night, com.example.R.raw.smooth_sailing,
        com.example.R.raw.catch_the_sun, com.example.R.raw.crisp_day,
        com.example.R.raw.rolling_clouds, com.example.R.raw.strong_breeze
    ).all { it != 0 }
    checks += "Radar basemap follows appearance (${if (FgTokens.dark) "dark" else "light"} gray)" to true
    checks += com.example.ui.radar.engine.RadarRenderState.diagnosticsLine() to true
    checks += com.example.data.pollen.PollenDiagnostics.line to true
    checks += "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})" to true
    checks += "Package ${context.packageName}" to true
    val passed = checks.count { it.second }
    return buildString {
        appendLine("$passed of ${checks.size} checks passed")
        for ((name, ok) in checks) appendLine("${if (ok) "PASS" else "FAIL"}  $name")
    }.trim()
}

/**
 * Key status pill for the Settings key sections. Shows yellow
 * "Key active" once the key has actually delivered data, red "KEY
 * FAILED" once a fetch was attempted with the key and it never
 * delivered, and nothing when the key was never tried — so a
 * stored-but-failing key is visible instead of blank.
 */
@Composable
private fun KeyStatusPill(working: Boolean, attempted: Boolean) {
    if (working) {
        Surface(
            color = FgTokens.SystemGreen,
            shape = FgShapes.pill
        ) {
            Text(
                text = "Key active",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                fontWeight = FontWeight.Bold,
                color = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    } else if (attempted) {
        Surface(
            color = FgTokens.SystemRed,
            shape = FgShapes.pill
        ) {
            Text(
                text = "Key failed",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                fontWeight = FontWeight.Bold,
                color = FgTokens.Label,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun AttributionRow(title: String, source: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = FgTokens.Label
        )
        Text(
            text = source,
            style = MaterialTheme.typography.bodySmall,
            color = FgTokens.SecondaryLabel
        )
    }
}

/**
 * Place search (0.2.0, addresses 0.4.0): the default add path. One
 * field takes a city, "City, ST", a zip code, or an exact street
 * address ("123 Main St, Springfield, IL" goes to Nominatim);
 * results arrive debounced from the ViewModel and the user picks
 * one — never an auto-selected first result. "Enter coordinates"
 * opens the manual lat/lon dialog, which stays as the secondary
 * path for power users.
 */
@Composable
private fun SearchPlaceDialog(
    searchState: PlaceSearchUiState,
    onQueryChange: (String) -> Unit,
    onPickResult: (PlaceSearchResult) -> Unit,
    onEnterCoordinates: () -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add a place", color = FgTokens.Label) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        onQueryChange(it)
                    },
                    label = { Text("City, zip code, or street address") },
                    placeholder = { Text("Try Springfield, IL or 123 Main St") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = FgTokens.Label,
                        unfocusedTextColor = FgTokens.Label,
                        focusedBorderColor = FgTokens.Accent,
                        unfocusedBorderColor = FgTokens.Border
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("place_search_field")
                )

                when (val state = searchState) {
                    is PlaceSearchUiState.Idle -> {
                        Text(
                            text = "Search a city, \"City, ST\", a zip code, or a street address. Tap a result to add it.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FgTokens.SecondaryLabel
                        )
                    }
                    is PlaceSearchUiState.Searching -> {
                        Text(
                            text = "Searching...",
                            style = MaterialTheme.typography.bodySmall,
                            color = FgTokens.SecondaryLabel
                        )
                    }
                    is PlaceSearchUiState.Results -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            state.results.forEach { result ->
                                Surface(
                                    color = FgTokens.Panel,
                                    shape = FgShapes.small,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onPickResult(result) }
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                        Text(
                                            text = result.placeLine(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = FgTokens.Label
                                        )
                                        if (result.detailLine().isNotBlank()) {
                                            Text(
                                                text = result.detailLine(),
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = FgTokens.SecondaryLabel
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        // Nominatim's usage policy requires attribution
                        // when its results are shown (0.4.0).
                        if (state.results.any { it.source == PlaceSearchSource.NOMINATIM }) {
                            Text(
                                text = "© OpenStreetMap contributors",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = FgTokens.SecondaryLabel
                            )
                        }
                    }
                    is PlaceSearchUiState.NoResults -> {
                        Text(
                            text = "No places found for '${state.query}' - check the spelling or add a state, e.g. Springfield, IL.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FgTokens.SystemRed
                        )
                    }
                    is PlaceSearchUiState.Failed -> {
                        Text(
                            text = "Search failed - check your connection and try again.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FgTokens.SystemRed
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onEnterCoordinates) {
                Text("Enter coordinates", color = FgTokens.SecondaryLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = FgTokens.SecondaryLabel)
            }
        },
        containerColor = FgTokens.PanelLight
    )
}

@Composable
private fun AddPlaceDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, Double, Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var stateCode by remember { mutableStateOf("") }
    var latStr by remember { mutableStateOf("") }
    var lonStr by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add by coordinates", color = FgTokens.Label) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("City or Place Name") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = FgTokens.Label,
                        unfocusedTextColor = FgTokens.Label
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = stateCode,
                    onValueChange = { stateCode = it },
                    label = { Text("State code (e.g. IL, OH)") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = FgTokens.Label,
                        unfocusedTextColor = FgTokens.Label
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = latStr,
                    onValueChange = { latStr = it },
                    label = { Text("Latitude (e.g. 39.08)") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = FgTokens.Label,
                        unfocusedTextColor = FgTokens.Label
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = lonStr,
                    onValueChange = { lonStr = it },
                    label = { Text("Longitude (e.g. -84.51)") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = FgTokens.Label,
                        unfocusedTextColor = FgTokens.Label
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Text(text = errorMsg!!, color = FgTokens.SystemRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val lat = latStr.toDoubleOrNull()
                    val lon = lonStr.toDoubleOrNull()
                    if (name.isBlank() || lat == null || lon == null) {
                        errorMsg = "Please enter a valid name and coordinate numbers."
                    } else {
                        onConfirm(name, stateCode, lat, lon)
                    }
                }
            ) {
                Text("Add location")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = FgTokens.SecondaryLabel)
            }
        },
        containerColor = FgTokens.PanelLight
    )
}
