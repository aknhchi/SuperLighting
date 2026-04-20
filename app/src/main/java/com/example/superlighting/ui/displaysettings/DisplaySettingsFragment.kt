package com.example.superlighting.ui.displaysettings

import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.graphics.drawable.Drawable
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.example.superlighting.R
import com.example.superlighting.base.BaseFragment
import com.example.superlighting.databinding.FragmentDisplaySettingsBinding
import com.example.superlighting.engine.EdgeLightingConfig
import com.example.superlighting.ui.permission.EdgePermissionCoordinator
import com.example.superlighting.ui.permission.EdgePermissionTarget
import com.example.superlighting.ui.permission.EdgePermissionType
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@AndroidEntryPoint
class DisplaySettingsFragment : BaseFragment<FragmentDisplaySettingsBinding>(
    FragmentDisplaySettingsBinding::inflate
) {

    private val viewModel: DisplaySettingsViewModel by viewModels()
    private val permissionCoordinator = EdgePermissionCoordinator(this)
    private var currentConfig: EdgeLightingConfig = EdgeLightingConfig()
    private var installedApps: List<InstalledApp> = emptyList()

    override fun initView() {
        binding.btnBack.setOnClickListener {
            safeReturnTo(
                destinationId = R.id.homeFragment,
                fallbackPopUpToId = R.id.displaySettingsFragment
            )
        }
        bindStaticDisplayScope()
        bindNotificationControls()
        bindBatteryControls()
        bindQuietHoursControls()
        loadInstalledApps()
    }

    override fun observeData() {
        collectFlowSafely(viewModel.uiState) { state ->
            currentConfig = state.config
            renderState(state.config)
        }
    }

    override fun onResume() {
        super.onResume()
        permissionCoordinator.onHostResume()
    }

    override fun onDestroyView() {
        permissionCoordinator.cancelPendingRequest()
        super.onDestroyView()
    }

    private fun bindStaticDisplayScope() {
        binding.rowAlwaysDisplay.setOnClickListener {
            if (currentConfig.isAllAppsEnabled) return@setOnClickListener
            permissionCoordinator.requestPermissionsForTarget(
                target = EdgePermissionTarget.ALL_APPS,
                onGranted = {
                    viewModel.onAction(DisplaySettingsAction.SetAllAppsEnabled(true))
                },
                onDenied = ::onPermissionDenied
            )
        }
        binding.rowHomeScreenDisplay.setOnClickListener {
            if (currentConfig.isHomeScreenEnabled && !currentConfig.isAllAppsEnabled) {
                return@setOnClickListener
            }

            val enableHomeOnly = {
                viewModel.onAction(DisplaySettingsAction.SetHomeScreenEnabled(true))
            }
            if (currentConfig.isHomeScreenEnabled) {
                enableHomeOnly()
                return@setOnClickListener
            }

            permissionCoordinator.requestPermissionsForTarget(
                target = EdgePermissionTarget.HOME_SCREEN,
                onGranted = enableHomeOnly,
                onDenied = ::onPermissionDenied
            )
        }
        renderStaticDisplayScope(currentConfig)
    }

    private fun bindNotificationControls() {
        binding.rowNotificationEnabled.setOnClickListener {
            val nextState = !currentConfig.isNotificationEnabled
            if (!nextState) {
                viewModel.onAction(DisplaySettingsAction.SetNotificationEnabled(false))
                return@setOnClickListener
            }

            permissionCoordinator.requestPermissionsForTarget(
                target = EdgePermissionTarget.NOTIFICATION,
                onGranted = {
                    viewModel.onAction(DisplaySettingsAction.SetNotificationEnabled(true))
                },
                onDenied = ::onPermissionDenied
            )
        }

        binding.rowSmsMessages.setOnClickListener {
            if (currentConfig.notificationSourceMode == EdgeLightingConfig.NOTIFICATION_SOURCE_ALL) {
                return@setOnClickListener
            }
            viewModel.onAction(
                DisplaySettingsAction.SetNotificationSourceMode(
                    EdgeLightingConfig.NOTIFICATION_SOURCE_ALL
                )
            )
        }

        binding.rowOtherApps.setOnClickListener {
            if (currentConfig.notificationSourceMode != EdgeLightingConfig.NOTIFICATION_SOURCE_SELECTED_APPS) {
                viewModel.onAction(
                    DisplaySettingsAction.SetNotificationSourceMode(
                        EdgeLightingConfig.NOTIFICATION_SOURCE_SELECTED_APPS
                    )
                )
            }
            if (currentConfig.notificationSelectedPackages.isEmpty()) {
                showAppPicker()
            }
        }

        binding.btnTimeIncrease.setOnClickListener {
            val next = viewModel.clampDuration(currentConfig.notificationDisplayDurationSec + 1)
            viewModel.onAction(DisplaySettingsAction.SetNotificationDurationSec(next))
        }

        binding.btnTimeDecrease.setOnClickListener {
            val next = viewModel.clampDuration(currentConfig.notificationDisplayDurationSec - 1)
            viewModel.onAction(DisplaySettingsAction.SetNotificationDurationSec(next))
        }

        binding.seekNotificationTime.setOnSeekBarChangeListener(object :
            SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                val seconds = viewModel.clampDuration(progress + EdgeLightingConfig.MIN_NOTIFICATION_DURATION_SEC)
                viewModel.onAction(DisplaySettingsAction.SetNotificationDurationSec(seconds))
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })

        binding.rowHideNotificationContent.setOnClickListener {
            viewModel.onAction(
                DisplaySettingsAction.SetNotificationHideContent(!currentConfig.notificationHideContent)
            )
        }
    }

    private fun bindBatteryControls() {
        binding.rowShowWhileCharging.setOnClickListener {
            viewModel.onAction(
                DisplaySettingsAction.SetShowWhileCharging(!currentConfig.showWhileCharging)
            )
        }

        binding.rowDisableBelowBattery.setOnClickListener {
            viewModel.onAction(
                DisplaySettingsAction.SetDisableBelowBatteryEnabled(!currentConfig.disableBelowBatteryEnabled)
            )
        }

        binding.seekBatteryThreshold.setOnSeekBarChangeListener(object :
            SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                val percent = viewModel.clampBatteryPercent(progress + 1)
                viewModel.onAction(DisplaySettingsAction.SetDisableBelowBatteryPercent(percent))
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })
    }

    private fun bindQuietHoursControls() {
        binding.rowQuietHours.setOnClickListener {
            viewModel.onAction(
                DisplaySettingsAction.SetQuietHoursEnabled(!currentConfig.quietHoursEnabled)
            )
        }

        binding.layoutQuietStart.setOnClickListener {
            openTimePicker(currentConfig.quietHoursStartMinutes, isStart = true)
        }

        binding.layoutQuietEnd.setOnClickListener {
            openTimePicker(currentConfig.quietHoursEndMinutes, isStart = false)
        }
    }

    private fun renderState(config: EdgeLightingConfig) {
        renderStaticDisplayScope(config)
        setSwitchIcon(binding.ivNotificationEnabled, config.isNotificationEnabled)
        setRadioIcon(
            binding.ivSmsMessages,
            config.notificationSourceMode == EdgeLightingConfig.NOTIFICATION_SOURCE_ALL
        )
        setRadioIcon(
            binding.ivOtherApps,
            config.notificationSourceMode == EdgeLightingConfig.NOTIFICATION_SOURCE_SELECTED_APPS
        )

        val durationProgress = (config.notificationDisplayDurationSec -
            EdgeLightingConfig.MIN_NOTIFICATION_DURATION_SEC).coerceIn(0, binding.seekNotificationTime.max)
        if (binding.seekNotificationTime.progress != durationProgress) {
            binding.seekNotificationTime.progress = durationProgress
        }
        binding.tvNotificationTimeValue.text = getString(
            R.string.display_settings_seconds_value,
            config.notificationDisplayDurationSec
        )
        setRadioIcon(binding.ivHideNotificationContent, config.notificationHideContent)

        setSwitchIcon(binding.ivShowWhileCharging, config.showWhileCharging)
        setRadioIcon(binding.ivDisableBelowBattery, config.disableBelowBatteryEnabled)
        val batteryProgress = (config.disableBelowBatteryPercent - 1).coerceIn(0, binding.seekBatteryThreshold.max)
        if (binding.seekBatteryThreshold.progress != batteryProgress) {
            binding.seekBatteryThreshold.progress = batteryProgress
        }
        binding.tvBatteryThresholdValue.text = getString(
            R.string.display_settings_percent_value,
            config.disableBelowBatteryPercent
        )
        binding.layoutBatteryThreshold.alpha = if (config.disableBelowBatteryEnabled) 1f else 0.5f

        setSwitchIcon(binding.ivQuietHours, config.quietHoursEnabled)
        binding.layoutQuietHoursRange.alpha = if (config.quietHoursEnabled) 1f else 0.5f

        bindQuietHoursTime(config)
        bindSelectedApps(config)
    }

    private fun bindQuietHoursTime(config: EdgeLightingConfig) {
        val start = toTimeDisplay(config.quietHoursStartMinutes)
        val end = toTimeDisplay(config.quietHoursEndMinutes)
        binding.tvQuietStartPeriod.text = start.period
        binding.tvQuietStartTime.text = start.time
        binding.tvQuietEndPeriod.text = end.period
        binding.tvQuietEndTime.text = end.time
    }

    private fun bindSelectedApps(config: EdgeLightingConfig) {
        val selectedPackages = config.notificationSelectedPackages
        val isSelectedAppsMode =
            config.notificationSourceMode == EdgeLightingConfig.NOTIFICATION_SOURCE_SELECTED_APPS

        binding.layoutSelectedApps.removeAllViews()

        val iconSize = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._20sdp)
        val iconMargin = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._6sdp)
        selectedPackages.take(5).forEach { packageName ->
            val iconView = ImageView(requireContext()).apply {
                layoutParams = ViewGroup.MarginLayoutParams(iconSize, iconSize).also {
                    it.marginEnd = iconMargin
                }
                background = ContextCompat.getDrawable(requireContext(), R.drawable.bg_notification_icon)
                val iconPadding = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._2sdp)
                setPadding(iconPadding, iconPadding, iconPadding, iconPadding)
                contentDescription = packageName
                scaleType = ImageView.ScaleType.CENTER_CROP
                setImageDrawable(resolveAppIcon(packageName))
            }
            binding.layoutSelectedApps.addView(iconView)
        }

        val hiddenCount = (selectedPackages.size - 5).coerceAtLeast(0)
        if (hiddenCount > 0) {
            val moreView = TextView(requireContext()).apply {
                layoutParams = ViewGroup.MarginLayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    iconSize
                ).also {
                    it.marginEnd = iconMargin
                }
                background = ContextCompat.getDrawable(requireContext(), R.drawable.bg_animation_metric_chip)
                setPadding(
                    resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._6sdp),
                    0,
                    resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._6sdp),
                    0
                )
                gravity = android.view.Gravity.CENTER
                text = "+$hiddenCount"
                setTextColor(ContextCompat.getColor(requireContext(), R.color.neutral_200))
                textSize = 10f
            }
            binding.layoutSelectedApps.addView(moreView)
        }

        val addButton = TextView(requireContext()).apply {
            layoutParams = ViewGroup.MarginLayoutParams(iconSize, iconSize)
            background = ContextCompat.getDrawable(requireContext(), R.drawable.bg_notification_icon)
            gravity = android.view.Gravity.CENTER
            text = "+"
            textSize = 12f
            setTextColor(ContextCompat.getColor(requireContext(), R.color.highlight_green_start))
            setOnClickListener {
                showAppPicker()
            }
            alpha = if (isSelectedAppsMode) 1f else 0.5f
            isEnabled = isSelectedAppsMode
        }
        binding.layoutSelectedApps.addView(addButton)
    }

    private fun showAppPicker() {
        if (installedApps.isEmpty()) {
            return
        }

        val selected = currentConfig.notificationSelectedPackages.toMutableSet()
        val labels = installedApps.map { it.label }.toTypedArray()
        val checkedItems = installedApps.map { selected.contains(it.packageName) }.toBooleanArray()

        AlertDialog.Builder(requireContext())
            .setTitle(R.string.display_settings_select_apps)
            .setMultiChoiceItems(labels, checkedItems) { _, which, isChecked ->
                val packageName = installedApps.getOrNull(which)?.packageName ?: return@setMultiChoiceItems
                if (isChecked) {
                    selected += packageName
                } else {
                    selected -= packageName
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.display_settings_apply) { _, _ ->
                viewModel.onAction(
                    DisplaySettingsAction.SetNotificationSelectedPackages(selected.toList())
                )
            }
            .show()
    }

    private fun openTimePicker(initialMinutes: Int, isStart: Boolean) {
        val normalized = normalizeMinutes(initialMinutes)
        val hour = normalized / 60
        val minute = normalized % 60
        TimePickerDialog(
            requireContext(),
            { _, selectedHour, selectedMinute ->
                val next = normalizeMinutes(selectedHour * 60 + selectedMinute)
                if (isStart) {
                    viewModel.onAction(DisplaySettingsAction.SetQuietHoursStartMinutes(next))
                } else {
                    viewModel.onAction(DisplaySettingsAction.SetQuietHoursEndMinutes(next))
                }
            },
            hour,
            minute,
            false
        ).show()
    }

    private fun renderStaticDisplayScope(config: EdgeLightingConfig) {
        val alwaysDisplaySelected = config.isAllAppsEnabled
        val homeScreenSelected = !alwaysDisplaySelected && config.isHomeScreenEnabled
        setRadioIcon(binding.ivAlwaysDisplay, alwaysDisplaySelected)
        setRadioIcon(binding.ivHomeScreenDisplay, homeScreenSelected)
    }

    private fun setSwitchIcon(view: ImageView, enabled: Boolean) {
        view.setImageResource(if (enabled) R.drawable.ic_swich_true else R.drawable.ic_swich_false)
    }

    private fun setRadioIcon(view: ImageView, checked: Boolean) {
        view.setImageResource(if (checked) R.drawable.radio_true else R.drawable.radio_false)
    }

    private fun toTimeDisplay(minutes: Int): TimeDisplay {
        val normalized = normalizeMinutes(minutes)
        val hour24 = normalized / 60
        val minute = normalized % 60
        val period = if (hour24 >= 12) {
            getString(R.string.display_settings_pm)
        } else {
            getString(R.string.display_settings_am)
        }
        val hour12 = when (val h = hour24 % 12) {
            0 -> 12
            else -> h
        }
        return TimeDisplay(
            period = period,
            time = String.format(Locale.US, "%02d:%02d", hour12, minute)
        )
    }

    private fun normalizeMinutes(minutes: Int): Int {
        val oneDay = 24 * 60
        return ((minutes % oneDay) + oneDay) % oneDay
    }

    private fun resolveAppIcon(packageName: String): Drawable {
        return runCatching {
            requireContext().packageManager.getApplicationIcon(packageName)
        }.getOrElse {
            ContextCompat.getDrawable(requireContext(), R.mipmap.ic_launcher)
                ?: error("Missing launcher icon drawable")
        }
    }

    private fun loadInstalledApps() {
        val context = requireContext().applicationContext
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.Default) {
            val packageManager = context.packageManager
            val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val apps = packageManager.queryIntentActivities(launcherIntent, 0)
                .mapNotNull { resolveInfo ->
                    val packageName = resolveInfo.activityInfo?.packageName ?: return@mapNotNull null
                    val label = resolveInfo.loadLabel(packageManager)?.toString().orEmpty()
                    if (packageName.isBlank() || label.isBlank()) return@mapNotNull null
                    InstalledApp(packageName = packageName, label = label)
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase(Locale.getDefault()) }

            withContext(Dispatchers.Main) {
                installedApps = apps
            }
        }
    }

    private fun onPermissionDenied(type: EdgePermissionType) {
        Toast.makeText(
            requireContext(),
            getString(type.deniedMessageRes),
            Toast.LENGTH_LONG
        ).show()
    }

    private data class TimeDisplay(
        val period: String,
        val time: String
    )

    private data class InstalledApp(
        val packageName: String,
        val label: String
    )
}
