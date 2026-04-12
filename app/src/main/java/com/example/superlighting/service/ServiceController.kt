package com.example.superlighting.service

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

/**
 * Helper object quản lý start/stop EdgeLightingService + kiểm tra overlay permission.
 */
object ServiceController {

    /**
     * Kiểm tra xem app có quyền vẽ overlay lên các app khác không.
     * API < 23: luôn cho phép (permission trong manifest đủ).
     */
    fun canDrawOverlay(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }
    }

    /**
     * Mở Settings để user bật quyền "Display over other apps".
     */
    fun requestOverlayPermission(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${activity.packageName}")
            )
            activity.startActivity(intent)
        }
    }

    fun requestUsageAccess(activity: Activity) {
        activity.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    }

    /**
     * Khởi chạy EdgeLightingService — Foreground Service.
     * API 26+: dùng startForegroundService() theo yêu cầu hệ thống.
     */
    fun startEdgeLighting(context: Context, inAppForeground: Boolean = false) {
        val intent = Intent(context, EdgeLightingService::class.java).apply {
            if (inAppForeground) {
                action = EdgeLightingService.ACTION_APP_FOREGROUND
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }

    /**
     * Dừng EdgeLightingService.
     */
    fun stopEdgeLighting(context: Context) {
        val intent = Intent(context, EdgeLightingService::class.java)
        context.stopService(intent)
    }

    fun notifyInAppVisibility(context: Context, inAppForeground: Boolean) {
        if (!EdgeLightingService.isRunning()) return

        val intent = Intent(context, EdgeLightingService::class.java).apply {
            action = if (inAppForeground) {
                EdgeLightingService.ACTION_APP_FOREGROUND
            } else {
                EdgeLightingService.ACTION_APP_BACKGROUND
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }
}
