package com.example.superlighting.ui.permission

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.superlighting.R

enum class EdgePermissionType(
    @StringRes val promptMessageRes: Int,
    @StringRes val deniedMessageRes: Int,
    @DrawableRes val iconRes: Int
) {
    OVERLAY(
        promptMessageRes = R.string.permission_prompt_overlay,
        deniedMessageRes = R.string.overlay_permission_required,
        iconRes = R.drawable.ic_edge_lighting
    ),
    PHONE_STATE(
        promptMessageRes = R.string.permission_prompt_phone_state,
        deniedMessageRes = R.string.permission_read_phone_required,
        iconRes = R.drawable.ic_setting
    ),
    NOTIFICATION_LISTENER(
        promptMessageRes = R.string.permission_prompt_notification_listener,
        deniedMessageRes = R.string.notification_permission_required,
        iconRes = R.drawable.ic_setting
    ),
    USAGE_ACCESS(
        promptMessageRes = R.string.permission_prompt_usage_access,
        deniedMessageRes = R.string.usage_access_required,
        iconRes = R.drawable.ic_home
    )
}

enum class EdgePermissionTarget(val requiredPermissions: List<EdgePermissionType>) {
    ALL_APPS(
        requiredPermissions = listOf(EdgePermissionType.OVERLAY)
    ),
    CALLER_ID(
        requiredPermissions = listOf(EdgePermissionType.PHONE_STATE)
    ),
    NOTIFICATION(
        requiredPermissions = listOf(
            EdgePermissionType.OVERLAY,
            EdgePermissionType.NOTIFICATION_LISTENER
        )
    ),
    HOME_SCREEN(
        requiredPermissions = listOf(
            EdgePermissionType.OVERLAY,
            EdgePermissionType.USAGE_ACCESS
        )
    )
}
