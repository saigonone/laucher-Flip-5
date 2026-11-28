package com.example.model

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import com.example.R
import com.example.ui.theme.AccentChrome
import com.example.ui.theme.AccentMessages
import com.example.ui.theme.AccentPhone
import com.example.ui.theme.AccentZalo

enum class EssentialSlot(
    val key: String,
    @StringRes val defaultLabelRes: Int,
    val accentColor: Color,
    val candidatePackages: List<String>,
    val playStorePackageId: String?,
) {
    PHONE(
        key = "phone",
        defaultLabelRes = R.string.slot_phone,
        accentColor = AccentPhone,
        candidatePackages = listOf(
            "com.samsung.android.dialer",
            "com.google.android.dialer",
            "com.android.dialer",
            "com.android.contacts",
        ),
        playStorePackageId = "com.google.android.dialer",
    ),
    MESSAGES(
        key = "messages",
        defaultLabelRes = R.string.slot_messages,
        accentColor = AccentMessages,
        candidatePackages = listOf(
            "com.samsung.android.messaging",
            "com.google.android.apps.messaging",
            "com.android.mms",
        ),
        playStorePackageId = "com.google.android.apps.messaging",
    ),
    ZALO(
        key = "zalo",
        defaultLabelRes = R.string.slot_zalo,
        accentColor = AccentZalo,
        candidatePackages = listOf(
            "com.zing.zalo",
        ),
        playStorePackageId = "com.zing.zalo",
    ),
    CHROME(
        key = "chrome",
        defaultLabelRes = R.string.slot_chrome,
        accentColor = AccentChrome,
        candidatePackages = listOf(
            "com.android.chrome",
            "com.chrome.beta",
            "com.chrome.dev",
            "com.sec.android.app.sbrowser",
        ),
        playStorePackageId = "com.android.chrome",
    ),
}

data class InstalledApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val iconBitmap: ImageBitmap?,
)

data class EssentialAppTileState(
    val slot: EssentialSlot,
    val displayLabel: String,
    val resolvedPackageName: String?,
    val resolvedActivityName: String?,
    val iconBitmap: ImageBitmap?,
    val isInstalled: Boolean,
    val isCustomPinned: Boolean,
)

data class LauncherPrefs(
    val use24HourFormat: Boolean = true,
    val showSeconds: Boolean = false,
    val coverPreviewMode: Boolean = false,
    val pinnedPackages: Map<EssentialSlot, String> = emptyMap(),
)

data class ClockSnapshot(
    val hourMinute: String = "00:00",
    val seconds: String = "00",
    val amPm: String = "",
    val dateLabel: String = "",
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
)

sealed interface LaunchResult {
    data object Launched : LaunchResult
    data class NotInstalled(val slot: EssentialSlot) : LaunchResult
    data object Failed : LaunchResult
}
