package com.example.data

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.provider.Telephony
import android.telecom.TelecomManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.example.model.EssentialAppTileState
import com.example.model.EssentialSlot
import com.example.model.InstalledApp
import com.example.model.LaunchResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale

class AppRepository(
    private val context: Context,
) {
    private val packageManager: PackageManager = context.packageManager

    suspend fun loadInstalledApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = queryIntentActivitiesCompat(launcherIntent)
        val collator = Collator.getInstance(Locale("vi", "VN")).apply {
            strength = Collator.PRIMARY
        }

        resolveInfos
            .asSequence()
            .filter { it.activityInfo != null && it.activityInfo.packageName != context.packageName }
            .distinctBy { "${it.activityInfo.packageName}/${it.activityInfo.name}" }
            .map { info ->
                val pkg = info.activityInfo.packageName
                val activity = info.activityInfo.name
                val label = runCatching { info.loadLabel(packageManager).toString() }
                    .getOrDefault(pkg)
                    .ifBlank { pkg }
                val bitmap = loadIconBitmap(info)
                InstalledApp(
                    packageName = pkg,
                    activityName = activity,
                    label = label,
                    iconBitmap = bitmap,
                )
            }
            .sortedWith { a, b -> collator.compare(a.label, b.label) }
            .toList()
    }

    fun resolveEssentialTiles(
        installedApps: List<InstalledApp>,
        pinnedPackages: Map<EssentialSlot, String>,
    ): List<EssentialAppTileState> {
        return EssentialSlot.entries.map { slot ->
            val customPkg = pinnedPackages[slot]
            if (customPkg != null) {
                val customMatch = installedApps.firstOrNull { it.packageName == customPkg }
                if (customMatch != null) {
                    return@map EssentialAppTileState(
                        slot = slot,
                        displayLabel = customMatch.label,
                        resolvedPackageName = customMatch.packageName,
                        resolvedActivityName = customMatch.activityName,
                        iconBitmap = customMatch.iconBitmap,
                        isInstalled = true,
                        isCustomPinned = true,
                    )
                }
            }

            val defaultApp = resolveDefaultAppForSlot(slot, installedApps)
            if (defaultApp != null) {
                EssentialAppTileState(
                    slot = slot,
                    displayLabel = context.getString(slot.defaultLabelRes),
                    resolvedPackageName = defaultApp.packageName,
                    resolvedActivityName = defaultApp.activityName,
                    iconBitmap = defaultApp.iconBitmap,
                    isInstalled = true,
                    isCustomPinned = false,
                )
            } else {
                EssentialAppTileState(
                    slot = slot,
                    displayLabel = context.getString(slot.defaultLabelRes),
                    resolvedPackageName = null,
                    resolvedActivityName = null,
                    iconBitmap = null,
                    isInstalled = false,
                    isCustomPinned = false,
                )
            }
        }
    }

    private fun resolveDefaultAppForSlot(
        slot: EssentialSlot,
        installedApps: List<InstalledApp>,
    ): InstalledApp? {
        val byPackage = installedApps.associateBy { it.packageName }

        when (slot) {
            EssentialSlot.PHONE -> {
                val defaultDialer = runCatching {
                    context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage
                }.getOrNull()
                if (defaultDialer != null && byPackage.containsKey(defaultDialer)) {
                    return byPackage[defaultDialer]
                }
                val dialIntent = Intent(Intent.ACTION_DIAL)
                resolveActivityCompat(dialIntent)?.activityInfo?.packageName?.let { pkg ->
                    byPackage[pkg]?.let { return it }
                }
            }

            EssentialSlot.MESSAGES -> {
                val defaultSms = runCatching {
                    Telephony.Sms.getDefaultSmsPackage(context)
                }.getOrNull()
                if (defaultSms != null && byPackage.containsKey(defaultSms)) {
                    return byPackage[defaultSms]
                }
                val smsIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING)
                resolveActivityCompat(smsIntent)?.activityInfo?.packageName?.let { pkg ->
                    byPackage[pkg]?.let { return it }
                }
            }

            EssentialSlot.ZALO -> {
                byPackage["com.zing.zalo"]?.let { return it }
            }

            EssentialSlot.CHROME -> {
                slot.candidatePackages.firstNotNullOfOrNull { byPackage[it] }?.let { return it }
                val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))
                resolveActivityCompat(browserIntent)?.activityInfo?.packageName?.let { pkg ->
                    byPackage[pkg]?.let { return it }
                }
            }
        }

        return slot.candidatePackages.firstNotNullOfOrNull { byPackage[it] }
    }

    fun launchEssentialTile(tile: EssentialAppTileState): LaunchResult {
        val pkg = tile.resolvedPackageName
        val activity = tile.resolvedActivityName
        if (pkg != null && activity != null) {
            if (launchComponent(pkg, activity)) {
                return LaunchResult.Launched
            }
        }
        if (pkg != null && launchPackage(pkg)) {
            return LaunchResult.Launched
        }

        // System intent fallbacks when no launcher icon entry matched directly
        val fallbackIntent = when (tile.slot) {
            EssentialSlot.PHONE -> Intent(Intent.ACTION_DIAL)
            EssentialSlot.MESSAGES -> Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_MESSAGING)
            }
            EssentialSlot.CHROME -> Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))
            EssentialSlot.ZALO -> null
        }

        if (fallbackIntent != null) {
            fallbackIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val launched = runCatching {
                if (fallbackIntent.resolveActivity(packageManager) != null) {
                    context.startActivity(fallbackIntent)
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
            if (launched) return LaunchResult.Launched
        }

        return if (!tile.isInstalled) {
            LaunchResult.NotInstalled(tile.slot)
        } else {
            LaunchResult.Failed
        }
    }

    fun launchApp(app: InstalledApp): Boolean {
        return launchComponent(app.packageName, app.activityName) || launchPackage(app.packageName)
    }

    fun openInstallPage(slot: EssentialSlot): Boolean {
        val pkgId = slot.playStorePackageId ?: return false
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkgId")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/apps/details?id=$pkgId"),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(marketIntent)
            true
        } catch (_: ActivityNotFoundException) {
            runCatching {
                context.startActivity(webIntent)
                true
            }.getOrDefault(false)
        }
    }

    fun isDefaultHomeLauncher(): Boolean {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val resolved = resolveActivityCompat(homeIntent)
        return resolved?.activityInfo?.packageName == context.packageName
    }

    fun openDefaultHomeSettings(): Boolean {
        val homeSettingsIntent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(homeSettingsIntent)
            true
        } catch (_: ActivityNotFoundException) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                true
            }.getOrDefault(false)
        }
    }

    private fun launchComponent(packageName: String, activityName: String): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(packageName, activityName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun launchPackage(packageName: String): Boolean {
        val intent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        } ?: return false
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun loadIconBitmap(resolveInfo: ResolveInfo): ImageBitmap? {
        return runCatching {
            val drawable = resolveInfo.loadIcon(packageManager)
            drawable.toBitmap(width = 144, height = 144, config = Bitmap.Config.ARGB_8888)
                .asImageBitmap()
        }.getOrNull()
    }

    private fun queryIntentActivitiesCompat(intent: Intent): List<ResolveInfo> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(0L),
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, 0)
        }
    }

    private fun resolveActivityCompat(intent: Intent): ResolveInfo? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.resolveActivity(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
    }
}
