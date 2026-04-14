package com.example.superlighting.ui.previewedgewallpaper

import android.app.WallpaperManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.viewModels
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import coil3.load
import com.example.superlighting.R
import com.example.superlighting.base.BaseFragment
import com.example.superlighting.databinding.FragmentPreviewEdgeWallpaperBinding
import com.example.superlighting.domain.repository.WallpaperTarget
import com.example.superlighting.service.EdgeLiveWallpaperService
import com.example.superlighting.service.ServiceController
import com.example.superlighting.ui.previewedgewallpaper.adapter.PreviewEdgeOptionAdapter
import com.example.superlighting.ui.previewedgewallpaper.adapter.PreviewWallpaperOptionAdapter
import com.example.superlighting.util.DialogUtils.showDialogSet
import com.example.superlighting.util.gone
import com.example.superlighting.util.setOnSingleClickListener
import com.example.superlighting.util.visible
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class PreviewEdgeWallpaperFragment : BaseFragment<FragmentPreviewEdgeWallpaperBinding>(
    FragmentPreviewEdgeWallpaperBinding::inflate
) {

    private val viewModel: PreviewEdgeWallpaperViewModel by viewModels()
    private var player: ExoPlayer? = null
    private var currentVideoSource: String? = null

    private val liveWallpaperResultLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.onLiveWallpaperPickerResult(result.resultCode)
    }

    private val edgeAdapter by lazy {
        PreviewEdgeOptionAdapter { item ->
            viewModel.onEdgeOptionSelected(item.itemId)
        }
    }

    private val wallpaperAdapter by lazy {
        PreviewWallpaperOptionAdapter { item ->
            viewModel.onWallpaperSelected(item.id)
        }
    }

    override fun initView() {
        binding.btnBack.setOnSingleClickListener {
            findNavController().popBackStack()
        }

        binding.btnApply.setOnSingleClickListener {
            viewModel.onApplyClicked(canSetLiveWallpaper())
        }

        binding.tvTabEdge.setOnSingleClickListener {
            viewModel.onTabSelected(PreviewOptionTab.EDGE)
        }

        binding.tvTabWallpaper.setOnSingleClickListener {
            viewModel.onTabSelected(PreviewOptionTab.WALLPAPER)
        }

        binding.rvEdgeOptions.apply {
            layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
            adapter = edgeAdapter
            itemAnimator = null
            setHasFixedSize(true)
        }

        binding.rvWallpaperOptions.apply {
            layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
            adapter = wallpaperAdapter
            itemAnimator = null
            setHasFixedSize(true)
        }
    }

    override fun observeData() {
        collectFlowSafely(viewModel.uiState) { state ->
            edgeAdapter.submitList(state.edgeOptions)
            edgeAdapter.updateSelection(state.selectedEdgeItemId)

            wallpaperAdapter.submitList(state.wallpaperOptions)
            wallpaperAdapter.updateSelection(state.selectedWallpaperId)

            renderPreviewTheme(state.previewBackgroundSource, state.previewBackgroundIsVideo)

            renderTabState(state.selectedTab)
            binding.btnApply.isEnabled = !state.isApplying
            binding.progressLoading.visibility =
                if (state.isLoading || state.isApplying) View.VISIBLE else View.GONE
        }

        collectFlowSafely(viewModel.events) { event ->
            when (event) {
                PreviewEdgeWallpaperUiEvent.ShowSetWallpaperTargetDialog -> {
                    requireContext().showDialogSet(
                        lifecycle = viewLifecycleOwner.lifecycle,
                        onSetHomeScreen = {
                            viewModel.onWallpaperTargetSelected(WallpaperTarget.HOME)
                        },
                        onSetLockScreen = {
                            viewModel.onWallpaperTargetSelected(WallpaperTarget.LOCK)
                        },
                        onSetHomeAndLockScreen = {
                            viewModel.onWallpaperTargetSelected(WallpaperTarget.BOTH)
                        }
                    )
                }

                PreviewEdgeWallpaperUiEvent.LaunchLiveWallpaperPicker -> {
                    launchLiveWallpaperPicker()
                }

                PreviewEdgeWallpaperUiEvent.ShowLiveWallpaperUnsupportedDialog -> {
                    MaterialAlertDialogBuilder(requireContext())
                        .setTitle(R.string.live_wallpaper_not_supported_title)
                        .setMessage(R.string.live_wallpaper_not_supported_message)
                        .setPositiveButton(android.R.string.ok, null)
                        .show()
                }

                PreviewEdgeWallpaperUiEvent.StaticApplySuccess -> {
                    Toast.makeText(
                        requireContext(),
                        R.string.apply_success_with_wallpaper,
                        Toast.LENGTH_SHORT
                    ).show()
                }

                PreviewEdgeWallpaperUiEvent.StaticApplyFailed -> {
                    Toast.makeText(
                        requireContext(),
                        R.string.wallpaper_apply_failed,
                        Toast.LENGTH_SHORT
                    ).show()
                }

                is PreviewEdgeWallpaperUiEvent.SyncServiceState -> {
                    if (event.shouldRun) {
                        ServiceController.startEdgeLighting(requireContext(), inAppForeground = true)
                    } else {
                        ServiceController.stopEdgeLighting(requireContext())
                    }
                }

                PreviewEdgeWallpaperUiEvent.NavigateToLiveResultPlaceholder -> {
                    safeNav(R.id.action_preview_edge_wallpaper_to_live_wallpaper_result_placeholder)
                }
            }
        }
    }

    override fun onStop() {
        releasePlayer()
        super.onStop()
    }

    override fun onDestroyView() {
        releasePlayer()
        super.onDestroyView()
    }

    private fun renderTabState(tab: PreviewOptionTab) {
        val activeColor = ContextCompat.getColor(requireContext(), R.color.highlight_green_start)
        val inactiveColor = ContextCompat.getColor(requireContext(), R.color.neutral_400)

        if (tab == PreviewOptionTab.EDGE) {
            binding.tvTabEdge.setTextColor(activeColor)
            binding.tvTabWallpaper.setTextColor(inactiveColor)
            binding.rvEdgeOptions.visible()
            binding.rvWallpaperOptions.gone()
        } else {
            binding.tvTabEdge.setTextColor(inactiveColor)
            binding.tvTabWallpaper.setTextColor(activeColor)
            binding.rvEdgeOptions.gone()
            binding.rvWallpaperOptions.visible()
        }
    }

    private fun renderPreviewTheme(source: String, isVideo: Boolean) {
        if (source.isBlank()) {
            releasePlayer()
            binding.pvPreviewVideo.gone()
            binding.ivPreviewBackground.visible()
            binding.ivPreviewBackground.setImageDrawable(null)
            return
        }

        if (!isVideo) {
            releasePlayer()
            binding.pvPreviewVideo.gone()
            binding.ivPreviewBackground.visible()
            binding.ivPreviewBackground.load(source)
            return
        }

        binding.ivPreviewBackground.gone()
        binding.pvPreviewVideo.visible()
        startVideoPreview(source)
    }

    private fun startVideoPreview(source: String) {
        val exoPlayer = player ?: ExoPlayer.Builder(requireContext()).build().also { created ->
            created.repeatMode = Player.REPEAT_MODE_ONE
            binding.pvPreviewVideo.player = created
            player = created
        }

        if (currentVideoSource != source) {
            exoPlayer.setMediaItem(MediaItem.fromUri(source))
            exoPlayer.prepare()
            currentVideoSource = source
        }
        exoPlayer.playWhenReady = true
    }

    private fun releasePlayer() {
        binding.pvPreviewVideo.player = null
        player?.release()
        player = null
        currentVideoSource = null
    }

    private fun canSetLiveWallpaper(): Boolean {
        val packageManager = requireContext().packageManager
        val hasFeature = packageManager.hasSystemFeature(PackageManager.FEATURE_LIVE_WALLPAPER)
        if (!hasFeature) return false

        val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
        return intent.resolveActivity(packageManager) != null
    }

    private fun launchLiveWallpaperPicker() {
        val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
            putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                ComponentName(requireContext(), EdgeLiveWallpaperService::class.java)
            )
        }

        try {
            liveWallpaperResultLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            viewModel.onLivePickerLaunchFailed()
        } catch (_: Exception) {
            viewModel.onLivePickerLaunchFailed()
        }
    }
}
