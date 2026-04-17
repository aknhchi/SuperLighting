package com.example.superlighting.util

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process

object HomeScreenDetector {

    private const val LOOKBACK_WINDOW_MS = 15_000L

    enum class HomeScreenState {
        HOME,
        NOT_HOME,
        UNKNOWN
    }

    @Suppress("DEPRECATION")
    fun hasUsageAccess(context: Context): Boolean {
        val appOpsManager =
            context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOpsManager.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOpsManager.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }

        if (mode == AppOpsManager.MODE_ALLOWED) {
            return true
        }

        val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return false
        val endTime = System.currentTimeMillis()
        return usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            endTime - LOOKBACK_WINDOW_MS,
            endTime
        ).isNotEmpty()
    }

    fun resolveHomeScreenState(context: Context): HomeScreenState {
        if (!hasUsageAccess(context)) return HomeScreenState.NOT_HOME

        val foregroundPackage = resolveForegroundPackage(context) ?: return HomeScreenState.UNKNOWN
        return if (foregroundPackage in resolveHomePackages(context)) {
            HomeScreenState.HOME
        } else {
            HomeScreenState.NOT_HOME
        }
    }

    fun isHomeScreenForeground(context: Context): Boolean {
        return resolveHomeScreenState(context) == HomeScreenState.HOME
    }

    @Suppress("DEPRECATION")
    private fun resolveForegroundPackage(context: Context): String? {
        val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
        val endTime = System.currentTimeMillis()
        val startTime = endTime - LOOKBACK_WINDOW_MS

        val events = usageStatsManager.queryEvents(startTime, endTime)
        val event = UsageEvents.Event()
        var currentPackage: String? = null

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            ) {
                currentPackage = event.packageName
            }
        }

        return currentPackage
    }

    private fun resolveHomePackages(context: Context): Set<String> {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return context.packageManager.queryIntentActivities(
            homeIntent,
            PackageManager.MATCH_DEFAULT_ONLY
        ).mapTo(linkedSetOf()) { it.activityInfo.packageName }
    }
}
