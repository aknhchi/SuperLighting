package com.example.superlighting.ui.home

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.provider.Settings
import android.text.TextUtils
import android.widget.SeekBar
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.viewModels
import com.example.superlighting.base.BaseFragment
import com.example.superlighting.databinding.FragmentHomeBinding
import com.example.superlighting.engine.EdgeLightingConfig
import com.example.superlighting.service.ServiceController
import com.example.superlighting.util.HomeScreenDetector
import com.example.superlighting.util.setOnSingleClickListener
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class HomeFragment : BaseFragment<FragmentHomeBinding>(FragmentHomeBinding::inflate) {

    private val viewModel: HomeViewModel by viewModels()

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) {
            Toast.makeText(requireContext(), "Cần quyền thông báo để chạy service", Toast.LENGTH_SHORT).show()
        }
    }

    private val phoneStatePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.setCallerIdEnabled(true)
            startServiceIfAnyEnabled()
        } else {
            Toast.makeText(requireContext(), "Cần quyền đọc trạng thái cuộc gọi", Toast.LENGTH_SHORT).show()
            binding.switchCallerId.isChecked = false
        }
    }

    override fun initView() {
        setupColorPresets()
        setupSeekBars()
        setupSwitches()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    override fun observeData() {
        collectFlowSafely(viewModel.configState) { config ->
            updatePreview(config)
            updateControls(config)
        }
    }

    private fun setupColorPresets() {
        val presetViews = listOf(
            binding.presetNeon,
            binding.presetFire,
            binding.presetOcean,
            binding.presetRainbow
        )

        viewModel.colorPresets.forEachIndexed { index, preset ->
            if (index < presetViews.size) {
                val view = presetViews[index]
                val gradientDrawable = GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    preset.colors.toIntArray()
                ).apply {
                    shape = GradientDrawable.OVAL
                    setStroke(2, Color.WHITE)
                }
                view.background = gradientDrawable

                view.setOnSingleClickListener {
                    viewModel.selectColorPreset(index)
                }
            }
        }
    }

    private fun setupSeekBars() {
        binding.seekBarWidth.max =
            (EdgeLightingConfig.MAX_BORDER_WIDTH - EdgeLightingConfig.MIN_BORDER_WIDTH).toInt()
        binding.seekBarWidth.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    val width = progress + EdgeLightingConfig.MIN_BORDER_WIDTH
                    viewModel.updateBorderWidth(width)
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit

            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })

        binding.seekBarSpeed.max =
            ((EdgeLightingConfig.MAX_ANIMATION_DURATION - EdgeLightingConfig.MIN_ANIMATION_DURATION) / 100).toInt()
        binding.seekBarSpeed.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    val maxProgress = binding.seekBarSpeed.max
                    val invertedProgress = maxProgress - progress
                    val duration = EdgeLightingConfig.MIN_ANIMATION_DURATION + (invertedProgress * 100L)
                    viewModel.updateAnimationDuration(duration)
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit

            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })
    }

    private fun setupSwitches() {
        binding.switchAllApps.setOnCheckedChangeListener { buttonView, isChecked ->
            if (buttonView.isPressed) {
                if (isChecked && !ServiceController.canDrawOverlay(requireContext())) {
                    buttonView.isChecked = false
                    ServiceController.requestOverlayPermission(requireActivity())
                } else {
                    viewModel.setAllAppsEnabled(isChecked)
                    if (isChecked) {
                        startServiceIfAnyEnabled()
                    }
                }
            }
        }

        binding.switchCallerId.setOnCheckedChangeListener { buttonView, isChecked ->
            if (buttonView.isPressed) {
                if (isChecked) {
                    if (ContextCompat.checkSelfPermission(
                            requireContext(),
                            Manifest.permission.READ_PHONE_STATE
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        buttonView.isChecked = false
                        phoneStatePermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                    } else {
                        viewModel.setCallerIdEnabled(true)
                        startServiceIfAnyEnabled()
                    }
                } else {
                    viewModel.setCallerIdEnabled(false)
                }
            }
        }

        binding.switchNotification.setOnCheckedChangeListener { buttonView, isChecked ->
            if (buttonView.isPressed) {
                if (isChecked && !ServiceController.canDrawOverlay(requireContext())) {
                    buttonView.isChecked = false
                    ServiceController.requestOverlayPermission(requireActivity())
                } else if (isChecked && !isNotificationServiceEnabled()) {
                    buttonView.isChecked = false
                    startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    Toast.makeText(
                        requireContext(),
                        "Vui lòng cấp quyền trợ năng Thông báo",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    viewModel.setNotificationEnabled(isChecked)
                    if (isChecked) {
                        startServiceIfAnyEnabled()
                    }
                }
            }
        }

        binding.switchHomeScreen.setOnCheckedChangeListener { buttonView, isChecked ->
            if (buttonView.isPressed) {
                if (isChecked && !ServiceController.canDrawOverlay(requireContext())) {
                    buttonView.isChecked = false
                    ServiceController.requestOverlayPermission(requireActivity())
                } else if (isChecked && !HomeScreenDetector.hasUsageAccess(requireContext())) {
                    buttonView.isChecked = false
                    ServiceController.requestUsageAccess(requireActivity())
                    Toast.makeText(
                        requireContext(),
                        "Vui lòng cấp quyền Truy cập sử dụng để chỉ hiển thị ở màn Home",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    viewModel.setHomeScreenEnabled(isChecked)
                    if (isChecked) {
                        startServiceIfAnyEnabled()
                    }
                }
            }
        }
    }

    private fun startServiceIfAnyEnabled() {
        ServiceController.startEdgeLighting(requireContext())
    }

    private fun isNotificationServiceEnabled(): Boolean {
        val packageName = requireContext().packageName
        val flat = Settings.Secure.getString(
            requireContext().contentResolver,
            "enabled_notification_listeners"
        )
        if (!TextUtils.isEmpty(flat)) {
            val names = flat.split(":")
            for (name in names) {
                val component = ComponentName.unflattenFromString(name)
                if (component != null && TextUtils.equals(packageName, component.packageName)) {
                    return true
                }
            }
        }
        return false
    }

    private fun updatePreview(config: EdgeLightingConfig) {
        binding.edgeLightingPreview.updateConfig(config)
    }

    private fun updateControls(config: EdgeLightingConfig) {
        binding.seekBarWidth.progress =
            (config.borderWidth - EdgeLightingConfig.MIN_BORDER_WIDTH).toInt()

        val maxSpeedProgress = binding.seekBarSpeed.max
        val durationProgress =
            ((config.animationDuration - EdgeLightingConfig.MIN_ANIMATION_DURATION) / 100).toInt()
        binding.seekBarSpeed.progress = maxSpeedProgress - durationProgress

        binding.tvWidthValue.text = "${config.borderWidth.toInt()} dp"
        binding.tvSpeedValue.text = "${config.animationDuration / 1000.0}s"

        binding.switchAllApps.isChecked = config.isAllAppsEnabled
        binding.switchCallerId.isChecked = config.isCallerIdEnabled
        binding.switchNotification.isChecked = config.isNotificationEnabled
        binding.switchHomeScreen.isChecked = config.isHomeScreenEnabled

        val presetViews = listOf(
            binding.presetNeon,
            binding.presetFire,
            binding.presetOcean,
            binding.presetRainbow
        )
        presetViews.forEachIndexed { index, view ->
            view.alpha = if (index == config.colorPresetIndex) 1.0f else 0.5f
            view.scaleX = if (index == config.colorPresetIndex) 1.2f else 1.0f
            view.scaleY = if (index == config.colorPresetIndex) 1.2f else 1.0f
        }
    }
}
