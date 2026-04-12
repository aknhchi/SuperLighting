package com.example.superlighting.ui.home

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.text.TextUtils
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
        } else {
            Toast.makeText(requireContext(), "Cần quyền đọc trạng thái cuộc gọi", Toast.LENGTH_SHORT).show()
            binding.switchCallerId.isChecked = false
        }
    }

    override fun initView() {
        setupSwitches()

        binding.btnCustomize.setOnSingleClickListener {
            safeNav(com.example.superlighting.R.id.action_home_to_customize)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun observeData() {
        collectFlowSafely(viewModel.configState) { config ->
            updateSettings(config)
        }

        collectFlowSafely(viewModel.events) { event ->
            when (event) {
                is HomeUiEvent.SyncServiceState -> syncServiceState(event.shouldRun)
            }
        }
    }

    private fun setupSwitches() {
        binding.switchAllApps.setOnCheckedChangeListener { buttonView, isChecked ->
            if (!buttonView.isPressed) return@setOnCheckedChangeListener

            if (isChecked && !ServiceController.canDrawOverlay(requireContext())) {
                buttonView.isChecked = false
                ServiceController.requestOverlayPermission(requireActivity())
                return@setOnCheckedChangeListener
            }

            viewModel.setAllAppsEnabled(isChecked)
        }

        binding.switchCallerId.setOnCheckedChangeListener { buttonView, isChecked ->
            if (!buttonView.isPressed) return@setOnCheckedChangeListener

            if (isChecked &&
                ContextCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.READ_PHONE_STATE
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                buttonView.isChecked = false
                phoneStatePermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                return@setOnCheckedChangeListener
            }

            viewModel.setCallerIdEnabled(isChecked)
        }

        binding.switchNotification.setOnCheckedChangeListener { buttonView, isChecked ->
            if (!buttonView.isPressed) return@setOnCheckedChangeListener

            if (isChecked && !ServiceController.canDrawOverlay(requireContext())) {
                buttonView.isChecked = false
                ServiceController.requestOverlayPermission(requireActivity())
                return@setOnCheckedChangeListener
            }

            if (isChecked && !isNotificationServiceEnabled()) {
                buttonView.isChecked = false
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                Toast.makeText(
                    requireContext(),
                    "Vui lòng cấp quyền trợ năng Thông báo",
                    Toast.LENGTH_LONG
                ).show()
                return@setOnCheckedChangeListener
            }

            viewModel.setNotificationEnabled(isChecked)
        }

        binding.switchHomeScreen.setOnCheckedChangeListener { buttonView, isChecked ->
            if (!buttonView.isPressed) return@setOnCheckedChangeListener

            if (isChecked && !ServiceController.canDrawOverlay(requireContext())) {
                buttonView.isChecked = false
                ServiceController.requestOverlayPermission(requireActivity())
                return@setOnCheckedChangeListener
            }

            if (isChecked && !HomeScreenDetector.hasUsageAccess(requireContext())) {
                buttonView.isChecked = false
                ServiceController.requestUsageAccess(requireActivity())
                Toast.makeText(
                    requireContext(),
                    "Vui lòng cấp quyền Truy cập sử dụng để chỉ hiển thị ở màn Home",
                    Toast.LENGTH_LONG
                ).show()
                return@setOnCheckedChangeListener
            }

            viewModel.setHomeScreenEnabled(isChecked)
        }
    }

    private fun syncServiceState(shouldRun: Boolean) {
        if (shouldRun) {
            ServiceController.startEdgeLighting(requireContext(), inAppForeground = true)
        } else {
            ServiceController.stopEdgeLighting(requireContext())
        }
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

    private fun updateSettings(config: EdgeLightingConfig) {
        binding.switchAllApps.isChecked = config.isAllAppsEnabled
        binding.switchCallerId.isChecked = config.isCallerIdEnabled
        binding.switchNotification.isChecked = config.isNotificationEnabled
        binding.switchHomeScreen.isChecked = config.isHomeScreenEnabled
    }
}
