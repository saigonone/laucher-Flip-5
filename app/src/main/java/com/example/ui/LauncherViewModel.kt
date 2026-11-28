package com.example.ui

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppRepository
import com.example.data.LauncherPreferencesRepository
import com.example.model.ClockSnapshot
import com.example.model.EssentialAppTileState
import com.example.model.EssentialSlot
import com.example.model.InstalledApp
import com.example.model.LaunchResult
import com.example.model.LauncherPrefs
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface LauncherUiState {
    data object Loading : LauncherUiState

    data class Ready(
        val clock: ClockSnapshot,
        val essentialTiles: List<EssentialAppTileState>,
        val installedApps: List<InstalledApp>,
        val filteredApps: List<InstalledApp>,
        val searchQuery: String,
        val prefs: LauncherPrefs,
        val isDefaultHome: Boolean,
        val isSettingsOpen: Boolean,
        val slotToCustomize: EssentialSlot?,
        val missingAppSlot: EssentialSlot?,
    ) : LauncherUiState
}

class LauncherViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val appRepository = AppRepository(application)
    private val prefsRepository = LauncherPreferencesRepository(application)

    private val _uiState = MutableStateFlow<LauncherUiState>(LauncherUiState.Loading)
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private val _homeNavigationTick = MutableStateFlow(0)
    val homeNavigationTick: StateFlow<Int> = _homeNavigationTick.asStateFlow()

    private var cachedInstalledApps: List<InstalledApp> = emptyList()
    private var latestPrefs: LauncherPrefs = LauncherPrefs()
    private var batteryPercent: Int = 100
    private var isCharging: Boolean = false
    private var searchQuery: String = ""
    private var isDefaultHome: Boolean = false
    private var isSettingsOpen: Boolean = false
    private var slotToCustomize: EssentialSlot? = null
    private var missingAppSlot: EssentialSlot? = null

    private val viLocale = Locale("vi", "VN")
    private val time24Formatter = SimpleDateFormat("HH:mm", viLocale)
    private val time12Formatter = SimpleDateFormat("hh:mm", viLocale)
    private val secondsFormatter = SimpleDateFormat("ss", viLocale)
    private val amPmFormatter = SimpleDateFormat("a", viLocale)
    private val dateFormatter = SimpleDateFormat("EEEE, dd/MM", viLocale)

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent == null) return
            updateBatteryFromIntent(intent)
        }
    }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshApps()
        }
    }

    init {
        readInitialBattery()
        registerReceivers()
        isDefaultHome = appRepository.isDefaultHomeLauncher()

        viewModelScope.launch {
            prefsRepository.preferencesFlow.collectLatest { prefs ->
                latestPrefs = prefs
                if (cachedInstalledApps.isNotEmpty() || _uiState.value is LauncherUiState.Ready) {
                    emitReadyState()
                }
            }
        }

        viewModelScope.launch {
            cachedInstalledApps = appRepository.loadInstalledApps()
            emitReadyState()
        }

        viewModelScope.launch {
            while (isActive) {
                if (_uiState.value is LauncherUiState.Ready) {
                    emitReadyState()
                }
                delay(1000L)
            }
        }
    }

    fun refreshApps() {
        viewModelScope.launch {
            cachedInstalledApps = appRepository.loadInstalledApps()
            isDefaultHome = appRepository.isDefaultHomeLauncher()
            emitReadyState()
        }
    }

    fun refreshDefaultHomeStatus() {
        isDefaultHome = appRepository.isDefaultHomeLauncher()
        if (_uiState.value is LauncherUiState.Ready) {
            emitReadyState()
        }
    }

    fun onEssentialTileClick(tile: EssentialAppTileState) {
        when (val result = appRepository.launchEssentialTile(tile)) {
            LaunchResult.Launched -> Unit
            is LaunchResult.NotInstalled -> {
                missingAppSlot = result.slot
                emitReadyState()
            }
            LaunchResult.Failed -> {
                missingAppSlot = tile.slot
                emitReadyState()
            }
        }
    }

    fun onAppClick(app: InstalledApp) {
        appRepository.launchApp(app)
    }

    fun onSearchQueryChange(query: String) {
        searchQuery = query
        emitReadyState()
    }

    fun openSettings() {
        isDefaultHome = appRepository.isDefaultHomeLauncher()
        isSettingsOpen = true
        emitReadyState()
    }

    fun closeSettings() {
        isSettingsOpen = false
        emitReadyState()
    }

    fun openSlotCustomizer(slot: EssentialSlot) {
        missingAppSlot = null
        slotToCustomize = slot
        emitReadyState()
    }

    fun closeSlotCustomizer() {
        slotToCustomize = null
        emitReadyState()
    }

    fun dismissMissingAppDialog() {
        missingAppSlot = null
        emitReadyState()
    }

    fun installMissingApp(slot: EssentialSlot) {
        missingAppSlot = null
        emitReadyState()
        appRepository.openInstallPage(slot)
    }

    fun onHomeIntentReceived() {
        isSettingsOpen = false
        slotToCustomize = null
        missingAppSlot = null
        searchQuery = ""
        _homeNavigationTick.update { it + 1 }
        if (_uiState.value is LauncherUiState.Ready) {
            emitReadyState()
        }
    }

    fun openDefaultHomeSettings() {
        appRepository.openDefaultHomeSettings()
    }

    fun setUse24HourFormat(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setUse24HourFormat(enabled)
        }
    }

    fun setShowSeconds(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setShowSeconds(enabled)
        }
    }

    fun setCoverPreviewMode(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setCoverPreviewMode(enabled)
        }
    }

    fun pinAppToSlot(slot: EssentialSlot, packageName: String) {
        slotToCustomize = null
        viewModelScope.launch {
            prefsRepository.setPinnedPackage(slot, packageName)
        }
        emitReadyState()
    }

    fun resetSlotToDefault(slot: EssentialSlot) {
        slotToCustomize = null
        viewModelScope.launch {
            prefsRepository.clearPinnedPackage(slot)
        }
        emitReadyState()
    }

    private fun emitReadyState() {
        val trimmedQuery = searchQuery.trim()
        val filtered = if (trimmedQuery.isEmpty()) {
            cachedInstalledApps
        } else {
            cachedInstalledApps.filter {
                it.label.contains(trimmedQuery, ignoreCase = true) ||
                    it.packageName.contains(trimmedQuery, ignoreCase = true)
            }
        }

        val tiles = appRepository.resolveEssentialTiles(
            installedApps = cachedInstalledApps,
            pinnedPackages = latestPrefs.pinnedPackages,
        )

        val snapshot = buildClockSnapshot()
        _uiState.update {
            LauncherUiState.Ready(
                clock = snapshot,
                essentialTiles = tiles,
                installedApps = cachedInstalledApps,
                filteredApps = filtered,
                searchQuery = searchQuery,
                prefs = latestPrefs,
                isDefaultHome = isDefaultHome,
                isSettingsOpen = isSettingsOpen,
                slotToCustomize = slotToCustomize,
                missingAppSlot = missingAppSlot,
            )
        }
    }

    private fun buildClockSnapshot(): ClockSnapshot {
        val now = Date()
        val timeText = if (latestPrefs.use24HourFormat) {
            time24Formatter.format(now)
        } else {
            time12Formatter.format(now)
        }
        val amPmText = if (latestPrefs.use24HourFormat) {
            ""
        } else {
            amPmFormatter.format(now).uppercase(viLocale)
        }
        val rawDate = dateFormatter.format(now)
        val formattedDate = rawDate.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(viLocale) else ch.toString()
        }

        return ClockSnapshot(
            hourMinute = timeText,
            seconds = secondsFormatter.format(now),
            amPm = amPmText,
            dateLabel = formattedDate,
            batteryPercent = batteryPercent,
            isCharging = isCharging,
        )
    }

    private fun readInitialBattery() {
        val ctx = getApplication<Application>()
        val stickyIntent = ContextCompat.registerReceiver(
            ctx,
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        if (stickyIntent != null) {
            updateBatteryFromIntent(stickyIntent)
        }
    }

    private fun updateBatteryFromIntent(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        if (level >= 0 && scale > 0) {
            batteryPercent = ((level * 100f) / scale).toInt().coerceIn(0, 100)
        }
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        if (_uiState.value is LauncherUiState.Ready) {
            emitReadyState()
        }
    }

    private fun registerReceivers() {
        val ctx = getApplication<Application>()
        ContextCompat.registerReceiver(
            ctx,
            batteryReceiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        val pkgFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(
            ctx,
            packageReceiver,
            pkgFilter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    override fun onCleared() {
        super.onCleared()
        val ctx = getApplication<Application>()
        runCatching { ctx.unregisterReceiver(batteryReceiver) }
        runCatching { ctx.unregisterReceiver(packageReceiver) }
    }
}
