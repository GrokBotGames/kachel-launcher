package de.grokbotgames.kachel.apps

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.provider.Settings
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class InstalledAppsRepository(private val context: Context) {

    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val user = Process.myUserHandle()
    private val ownPackage = context.packageName.substringBefore(".debug").let { base ->
        // Debug-Build hat Suffix .debug — beide Varianten ausblenden
        setOf(context.packageName, base, "$base.debug")
    }

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = reload()
        override fun onPackageAdded(packageName: String, user: UserHandle) = reload()
        override fun onPackageChanged(packageName: String, user: UserHandle) = reload()
        override fun onPackagesAvailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean,
        ) = reload()
        override fun onPackagesUnavailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean,
        ) = reload()
    }

    private var registered = false

    fun start() {
        if (!registered) {
            launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
            registered = true
        }
        reload()
    }

    fun stop() {
        if (registered) {
            runCatching { launcherApps.unregisterCallback(callback) }
            registered = false
        }
    }

    fun reload() {
        val locale = Locale.GERMAN
        val list = runCatching {
            launcherApps.getActivityList(null, user).mapNotNull { info ->
                val pkg = info.applicationInfo.packageName
                val activity = info.componentName.className
                if (pkg in ownPackage) return@mapNotNull null
                val updated = runCatching {
                    context.packageManager.getPackageInfo(pkg, 0).lastUpdateTime
                }.getOrDefault(0L)
                AppInfo(
                    label = info.label?.toString()?.ifBlank { pkg } ?: pkg,
                    packageName = pkg,
                    activityName = activity,
                    icon = runCatching { info.getBadgedIcon(0) }.getOrNull(),
                    lastUpdateTime = updated,
                )
            }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
        }.getOrDefault(emptyList())
        _apps.value = list
        // locale used for future collator if needed
        locale.toString()
    }

    fun find(packageName: String, activityName: String?): AppInfo? {
        val all = _apps.value
        if (activityName != null) {
            all.firstOrNull { it.packageName == packageName && it.activityName == activityName }?.let { return it }
        }
        return all.firstOrNull { it.packageName == packageName }
    }

    fun launch(info: AppInfo) {
        runCatching {
            launcherApps.startMainActivity(info.component, user, null, null)
        }
    }

    fun launch(packageName: String, activityName: String?) {
        find(packageName, activityName)?.let { launch(it) }
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    companion object {
        /** Erster Buchstabe für die Gruppierung, Umlaute zu A/O/U. */
        fun sectionLetter(label: String): Char {
            val raw = label.trim().firstOrNull()?.uppercaseChar() ?: '#'
            return when (raw) {
                'Ä' -> 'A'
                'Ö' -> 'O'
                'Ü' -> 'U'
                'ß', 'ẞ' -> 'S'
                else -> if (raw in 'A'..'Z') raw else '#'
            }
        }
    }
}
