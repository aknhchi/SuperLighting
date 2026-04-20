package com.example.superlighting.ui.home

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.superlighting.base.BaseFragment
import com.example.superlighting.databinding.FragmentHomeBinding
import com.example.superlighting.engine.EdgeLightingConfig
import com.example.superlighting.service.ServiceController
import com.example.superlighting.ui.home.adapter.EdgeWallpaperPreviewAdapter
import com.example.superlighting.ui.home.adapter.LiveWallpaperPreviewAdapter
import com.example.superlighting.ui.home.adapter.ThemeEdgePreviewAdapter
import com.example.superlighting.ui.home.model.HomePreviewItemUi
import com.example.superlighting.ui.permission.EdgePermissionCoordinator
import com.example.superlighting.ui.permission.EdgePermissionTarget
import com.example.superlighting.ui.permission.EdgePermissionType
import com.example.superlighting.ui.previewwallpaper.PreviewWallpaperNav
import com.example.superlighting.util.gone
import com.example.superlighting.util.invisible
import com.example.superlighting.util.setOnSingleClickListener
import com.example.superlighting.util.setTextColorGradient
import com.example.superlighting.util.visible
import com.facebook.shimmer.ShimmerFrameLayout
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class HomeFragment : BaseFragment<FragmentHomeBinding>(FragmentHomeBinding::inflate) {

    private val viewModel: HomeViewModel by viewModels()
    private val permissionCoordinator = EdgePermissionCoordinator(this)
    private var currentConfig: EdgeLightingConfig = EdgeLightingConfig()
    private var pendingSuccessDialogTarget: EdgePermissionTarget? = null
    private var hasResumedOnce = false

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

    override fun initView() {
        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    requireActivity().finish()
                }
            }
        )

        setupSwitches()
        setupPreviewLists()
        binding.tvHomeTitle.setTextColorGradient()

        binding.btnCustomize.setOnSingleClickListener {
            safeNav(com.example.superlighting.R.id.action_home_to_customize)
        }
        binding.layoutHomeTopIcon.setOnSingleClickListener {
            safeNav(com.example.superlighting.R.id.action_home_to_settings)
        }
        binding.btnModeOptions.setOnSingleClickListener {
            safeNav(com.example.superlighting.R.id.action_home_to_display_settings)
        }
        binding.ivThemeEdgeMore.setOnSingleClickListener {
            safeNav(com.example.superlighting.R.id.action_home_to_theme_edge_library)
        }
        binding.ivEdgeWallpaperMore.setOnSingleClickListener {
            safeNav(com.example.superlighting.R.id.action_home_to_edge_wallpaper_library)
        }
        binding.ivLiveWallpaperMore.setOnSingleClickListener {
            safeNav(com.example.superlighting.R.id.action_home_to_wallpaper_library)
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

            val showThemeSkeleton = state.isLoading && state.themeEdgeItems.isEmpty()
            val showEdgeSkeleton = state.isLoading && state.edgeWallpaperItems.isEmpty()
            val showLiveSkeleton = state.isLoading && state.liveWallpaperItems.isEmpty()

            updateSectionSkeleton(
                shouldShowSkeleton = showThemeSkeleton,
                skeleton = binding.rvThemeSkeleton.shimmerContainer,
                listView = binding.rvThemeEdge
            )
            updateSectionSkeleton(
                shouldShowSkeleton = showEdgeSkeleton,
                skeleton = binding.rvEdgeWallpaperSkeleton.shimmerContainer,
                listView = binding.rvEdgeWallpaper
            )
            updateSectionSkeleton(
                shouldShowSkeleton = showLiveSkeleton,
                skeleton = binding.rvLiveWallpaperSkeleton.shimmerContainer,
                listView = binding.rvLiveWallpaper
            )
        }

        collectFlowSafely(viewModel.events) { event ->
            when (event) {
                is HomeUiEvent.SyncServiceState -> syncServiceState(event.shouldRun)
                HomeUiEvent.OpenPreviewEdge -> {
                    safeNav(com.example.superlighting.R.id.action_home_to_preview_edge)
                }
                is HomeUiEvent.ShowLoading -> {
                    if (loadingDialog?.isAdded != true) {
                        loadingDialog = com.example.superlighting.ui.previewwallpaper.LoadingWallpaperDialog()
                        loadingDialog?.show(parentFragmentManager, com.example.superlighting.ui.previewwallpaper.LoadingWallpaperDialog.TAG)
                    }
                }
                is HomeUiEvent.DismissLoading -> {
                    loadingDialog?.dismissAllowingStateLoss()
                    loadingDialog = null
                }
                is HomeUiEvent.NavigateToPreviewWallpaper -> {
                    safeNav(
                        com.example.superlighting.R.id.action_home_to_preview_wallpaper,
                        PreviewWallpaperNav.bundle(
                            wallpaperId = event.wallpaperId,
                            wallpaperSource = event.wallpaperSource,
                            wallpaperThumb = event.wallpaperThumb,
                            wallpaperType = event.wallpaperType
                        )
                    )
                }
                HomeUiEvent.OpenPreviewEdgeWallpaper -> {
                    safeNav(com.example.superlighting.R.id.action_home_to_preview_edge_wallpaper)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        permissionCoordinator.onHostResume()
        if (hasResumedOnce) {
            viewModel.refreshPreviewSections()
            return
        }
        hasResumedOnce = true
    }

    override fun onDestroyView() {
        pendingSuccessDialogTarget = null
        permissionCoordinator.cancelPendingRequest()
        (parentFragmentManager.findFragmentByTag(HomeSuccessDialog.TAG) as? HomeSuccessDialog)
            ?.dismissAllowingStateLoss()
        super.onDestroyView()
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

    private fun onThemeEdgeClicked(item: HomePreviewItemUi) {
        viewModel.onThemeEdgeSelected(item)
    }

    private fun onEdgeWallpaperClicked(item: HomePreviewItemUi) {
        viewModel.onEdgeWallpaperSelected(item)
    }

    private var loadingDialog: com.example.superlighting.ui.previewwallpaper.LoadingWallpaperDialog? = null

    private fun onLiveWallpaperClicked(item: HomePreviewItemUi) {
        viewModel.onLiveWallpaperSelected(item)
    }

    private fun setupSwitches() {
        binding.switchAllApps.setOnSingleClickListener {
            val nextState = !currentConfig.isAllAppsEnabled
            if (!nextState) {
                pendingSuccessDialogTarget = null
                viewModel.setAllAppsEnabled(false)
                return@setOnSingleClickListener
            }

            requestEnableFromHome(
                target = EdgePermissionTarget.ALL_APPS,
                onEnable = { viewModel.setAllAppsEnabled(true) }
            )
        }

        binding.switchCallerId.setOnSingleClickListener {
            val nextState = !currentConfig.isCallerIdEnabled
            if (!nextState) {
                pendingSuccessDialogTarget = null
                viewModel.setCallerIdEnabled(false)
                return@setOnSingleClickListener
            }

            requestEnableFromHome(
                target = EdgePermissionTarget.CALLER_ID,
                onEnable = { viewModel.setCallerIdEnabled(true) }
            )
        }

        binding.switchNotification.setOnSingleClickListener {
            val nextState = !currentConfig.isNotificationEnabled
            if (!nextState) {
                pendingSuccessDialogTarget = null
                viewModel.setNotificationEnabled(false)
                return@setOnSingleClickListener
            }

            requestEnableFromHome(
                target = EdgePermissionTarget.NOTIFICATION,
                onEnable = { viewModel.setNotificationEnabled(true) }
            )
        }

        binding.switchHomeScreen.setOnSingleClickListener {
            val nextState = !currentConfig.isHomeScreenEnabled
            if (!nextState) {
                pendingSuccessDialogTarget = null
                viewModel.setHomeScreenEnabled(false)
                return@setOnSingleClickListener
            }

            requestEnableFromHome(
                target = EdgePermissionTarget.HOME_SCREEN,
                onEnable = { viewModel.setHomeScreenEnabled(true) }
            )
        }
    }

    private fun requestEnableFromHome(
        target: EdgePermissionTarget,
        onEnable: () -> Unit
    ) {
        pendingSuccessDialogTarget = target
        val accepted = permissionCoordinator.requestPermissionsForTarget(
            target = target,
            onGranted = onEnable,
            onDenied = { deniedType ->
                pendingSuccessDialogTarget = null
                onPermissionDenied(deniedType)
            }
        )
        if (!accepted) {
            pendingSuccessDialogTarget = null
        }
    }

    private fun syncServiceState(shouldRun: Boolean) {
        if (shouldRun) {
            ServiceController.startEdgeLighting(requireContext(), inAppForeground = true)
        } else {
            ServiceController.stopEdgeLighting(requireContext())
        }
    }

    private fun onPermissionDenied(type: EdgePermissionType) {
        Toast.makeText(
            requireContext(),
            getString(type.deniedMessageRes),
            Toast.LENGTH_LONG
        ).show()
    }

    private fun updateSettings(config: EdgeLightingConfig) {
        currentConfig = config
        updateToggleIcon(binding.switchAllApps, config.isAllAppsEnabled)
        updateToggleIcon(binding.switchCallerId, config.isCallerIdEnabled)
        updateToggleIcon(binding.switchNotification, config.isNotificationEnabled)
        updateToggleIcon(binding.switchHomeScreen, config.isHomeScreenEnabled)
        maybeShowHomeSuccessDialog(config)
    }

    private fun maybeShowHomeSuccessDialog(config: EdgeLightingConfig) {
        val target = pendingSuccessDialogTarget ?: return
        val enabled = when (target) {
            EdgePermissionTarget.ALL_APPS -> config.isAllAppsEnabled
            EdgePermissionTarget.CALLER_ID -> config.isCallerIdEnabled
            EdgePermissionTarget.NOTIFICATION -> config.isNotificationEnabled
            EdgePermissionTarget.HOME_SCREEN -> config.isHomeScreenEnabled
        }
        if (!enabled) return

        pendingSuccessDialogTarget = null
        if (parentFragmentManager.findFragmentByTag(HomeSuccessDialog.TAG) != null) return
        HomeSuccessDialog.newInstance(config, target).show(
            parentFragmentManager,
            HomeSuccessDialog.TAG
        )
    }

    private fun updateToggleIcon(view: ImageView, isEnabled: Boolean) {
        view.setImageResource(
            if (isEnabled) {
                com.example.superlighting.R.drawable.ic_swich_true
            } else {
                com.example.superlighting.R.drawable.ic_swich_false
            }
        )
    }

    private fun updateSectionSkeleton(
        shouldShowSkeleton: Boolean,
        skeleton: ShimmerFrameLayout,
        listView: RecyclerView
    ) {
        if (shouldShowSkeleton) {
            skeleton.visible()
            skeleton.startShimmer()
            listView.invisible()
        } else {
            skeleton.stopShimmer()
            skeleton.gone()
            listView.visible()
        }
    }
}
