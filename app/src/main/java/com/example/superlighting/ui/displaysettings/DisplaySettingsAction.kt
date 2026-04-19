package com.example.superlighting.ui.displaysettings

sealed interface DisplaySettingsAction {
    data class SetAllAppsEnabled(val enabled: Boolean) : DisplaySettingsAction
    data class SetHomeScreenEnabled(val enabled: Boolean) : DisplaySettingsAction
    data class SetNotificationEnabled(val enabled: Boolean) : DisplaySettingsAction
    data class SetNotificationSourceMode(val mode: String) : DisplaySettingsAction
    data class SetNotificationSelectedPackages(val packages: List<String>) : DisplaySettingsAction
    data class SetNotificationDurationSec(val seconds: Int) : DisplaySettingsAction
    data class SetNotificationHideContent(val enabled: Boolean) : DisplaySettingsAction
    data class SetShowWhileCharging(val enabled: Boolean) : DisplaySettingsAction
    data class SetDisableBelowBatteryEnabled(val enabled: Boolean) : DisplaySettingsAction
    data class SetDisableBelowBatteryPercent(val percent: Int) : DisplaySettingsAction
    data class SetQuietHoursEnabled(val enabled: Boolean) : DisplaySettingsAction
    data class SetQuietHoursStartMinutes(val minutes: Int) : DisplaySettingsAction
    data class SetQuietHoursEndMinutes(val minutes: Int) : DisplaySettingsAction
}
