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
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.superlighting.base.BaseFragment
import com.example.superlighting.databinding.FragmentHomeBinding
import com.example.superlighting.engine.EdgeLightingConfig
import com.example.superlighting.service.ServiceController
import com.example.superlighting.ui.home.adapter.EdgeWallpaperPreviewAdapter
import com.example.superlighting.ui.home.adapter.LiveWallpaperPreviewAdapter
import com.example.superlighting.ui.home.adapter.ThemeEdgePreviewAdapter
import com.example.superlighting.ui.home.model.HomePreviewItemUi
import com.example.superlighting.util.HomeScreenDetector
import com.example.superlighting.util.gone
import com.example.superlighting.util.invisible
import com.example.superlighting.util.setOnSingleClickListener
import com.example.superlighting.util.visible
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class HomeFragment : BaseFragment<FragmentHomeBinding>(FragmentHomeBinding::inflate) {

    private val viewModel: HomeViewModel by viewModels()

    private val themeEdgeAdapter by lazy {
        ThemeEdgePreviewAdapter(::onThemeEdgeClicked)
    }
    private val edgeWallpaperAdapter by lazy {
        EdgeWallpaperPreviewAdapter(::onEdgeWallpaperClicked)
    }
    private val liveWallpaperAdapter by lazy {
        LiveWallpaperPreviewAdapter(::onLiveWallpaperClicked)
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) {
            Toast.makeText(
                requireContext(),
                getString(com.example.superlighting.R.string.post_notification_permission_required),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private val phoneStatePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.setCallerIdEnabled(true)
        } else {
            Toast.makeText(
                requireContext(),
                getString(com.example.superlighting.R.string.permission_read_phone_required),
                Toast.LENGTH_SHORT
            ).show()
            binding.switchCallerId.isChecked = false
        }
    }

    override fun initView() {
        setupSwitches()
        setupPreviewLists()

        binding.btnCustomize.setOnSingleClickListener {
            safeNav(com.example.superlighting.R.id.action_home_to_customize)
        }
        binding.btnModeOptions.setOnSingleClickListener {
            safeNav(com.example.superlighting.R.id.action_home_to_customize)
        }
        binding.ivThemeEdgeMore.setOnSingleClickListener {
            safeNav(com.example.superlighting.R.id.action_home_to_theme_edge_library)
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

        collectFlowSafely(viewModel.previewState) { state ->
            themeEdgeAdapter.submitList(state.themeEdgeItems)
            edgeWallpaperAdapter.submitList(state.edgeWallpaperItems)
            liveWallpaperAdapter.submitList(state.liveWallpaperItems)

            val isInitialLoading = state.isLoading &&
                state.themeEdgeItems.isEmpty() &&
                state.edgeWallpaperItems.isEmpty() &&
                state.liveWallpaperItems.isEmpty()

            if (isInitialLoading) {
                binding.rvThemeSkeleton.shimmerContainer.visible()
                binding.rvThemeSkeleton.shimmerContainer.startShimmer()
                binding.rvThemeEdge.invisible()
                binding.rvEdgeWallpaperSkeleton.shimmerContainer.visible()
                binding.rvEdgeWallpaperSkeleton.shimmerContainer.startShimmer()
                binding.rvEdgeWallpaper.invisible()
                binding.rvLiveWallpaperSkeleton.shimmerContainer.visible()
                binding.rvLiveWallpaperSkeleton.shimmerContainer.startShimmer()
                binding.rvLiveWallpaper.invisible()
            } else {
                binding.rvThemeSkeleton.shimmerContainer.stopShimmer()
                binding.rvThemeSkeleton.shimmerContainer.gone()
                binding.rvThemeEdge.visible()
                binding.rvEdgeWallpaperSkeleton.shimmerContainer.stopShimmer()
                binding.rvEdgeWallpaperSkeleton.shimmerContainer.gone()
                binding.rvEdgeWallpaper.visible()
                binding.rvLiveWallpaperSkeleton.shimmerContainer.stopShimmer()
                binding.rvLiveWallpaperSkeleton.shimmerContainer.gone()
                binding.rvLiveWallpaper.visible()
            }
        }

        collectFlowSafely(viewModel.events) { event ->
            when (event) {
                is HomeUiEvent.SyncServiceState -> syncServiceState(event.shouldRun)
            }
        }
    }

    private fun setupPreviewLists() {
        binding.rvThemeEdge.apply {
            layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
            adapter = themeEdgeAdapter
            itemAnimator = null
            setHasFixedSize(true)
        }

        binding.rvEdgeWallpaper.apply {
            layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
            adapter = edgeWallpaperAdapter
            itemAnimator = null
            setHasFixedSize(true)
        }

        binding.rvLiveWallpaper.apply {
            layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
            adapter = liveWallpaperAdapter
            itemAnimator = null
            setHasFixedSize(true)
        }
    }

    @Suppress("UNUSED_PARAMETER")
    private fun onThemeEdgeClicked(item: HomePreviewItemUi) {
        // Reserve click for next logic
    }

    @Suppress("UNUSED_PARAMETER")
    private fun onEdgeWallpaperClicked(item: HomePreviewItemUi) {
        // Reserve click for next logic
    }

    @Suppress("UNUSED_PARAMETER")
    private fun onLiveWallpaperClicked(item: HomePreviewItemUi) {
        // Reserve click for next logic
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
                    getString(com.example.superlighting.R.string.notification_permission_required),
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
                    getString(com.example.superlighting.R.string.usage_access_required),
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
