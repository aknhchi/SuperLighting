package com.example.superlighting.ui.previewwallpaper

import android.app.WallpaperManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import coil3.load
import com.example.superlighting.R
import com.example.superlighting.base.BaseFragment
import com.example.superlighting.databinding.FragmentPreviewWallpaperBinding
import com.example.superlighting.domain.repository.WallpaperTarget
import com.example.superlighting.service.livewallpaper.VideoWallpaperService
import com.example.superlighting.util.DialogUtils.showDialogSet
import com.example.superlighting.util.setOnSingleClickListener
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import dagger.hilt.android.AndroidEntryPoint
import com.example.superlighting.ui.previewwallpaper.PreviewWallpaperFragmentDirections
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

@AndroidEntryPoint
class PreviewWallpaperFragment : BaseFragment<FragmentPreviewWallpaperBinding>(
    FragmentPreviewWallpaperBinding::inflate
) {

    private val viewModel: PreviewWallpaperViewModel by viewModels()
    private var loadingDialog: LoadingWallpaperDialog? = null
    private var currentVideoSource: String? = null

    private val liveWallpaperResultLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.onLiveWallpaperPickerResult(result.resultCode)
    }

    override fun initView() {
        binding.btnBack.setOnSingleClickListener {
            findNavController().popBackStack()
        }

        binding.btnApply.setOnSingleClickListener {
            onApplyClicked()
        }
    }

    override fun observeData() {
        collectFlowSafely(viewModel.uiState, ::renderPreview)

        collectFlowSafely(viewModel.isApplying) { isApplying ->
            if (isApplying) {
                showLoadingDialog()
            } else {
                dismissLoadingDialog()
            }
        }

        collectFlowSafely(viewModel.events) { event ->
            when (event) {
                PreviewWallpaperEvent.LaunchLiveWallpaperPicker -> launchLiveWallpaperPicker()
                PreviewWallpaperEvent.ApplySuccess -> {
                    val action = PreviewWallpaperFragmentDirections.actionPreviewWallpaperToApplySuccess(
                        previewSource = viewModel.uiState.value.imagePreviewSource,
                        isEdgeMode = false
                    )
                    safeNav(action)
                }
                PreviewWallpaperEvent.ApplyFailed -> {
                    Toast.makeText(
                        requireContext(),
                        R.string.wallpaper_apply_failed,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    override fun onStop() {
        exoPlayer?.pause()
        super.onStop()
    }

    override fun onDestroyView() {
        exoPlayer?.release()
        exoPlayer = null
        dismissLoadingDialog()
        currentVideoSource = null
        super.onDestroyView()
    }

    private fun renderPreview(state: PreviewWallpaperUiState) {
        if (state.isLiveWallpaper) {
            binding.ivBackground.visibility = View.GONE
            if (state.wallpaperSource.isNotBlank()) {
                binding.videoBackground.visibility = View.VISIBLE
                playVideo(state.wallpaperSource)
            }
        } else {
            binding.ivBackground.visibility = View.VISIBLE
            binding.videoBackground.visibility = View.GONE
            exoPlayer?.pause()
            currentVideoSource = null
            binding.ivBackground.load(state.imagePreviewSource)
        }
    }

    private fun onApplyClicked() {
        val state = viewModel.uiState.value

        if (state.isLiveWallpaper) {
            if (!canSetLiveWallpaper()) {
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.live_wallpaper_not_supported_title)
                    .setMessage(R.string.live_wallpaper_not_supported_message)
                    .setPositiveButton(android.R.string.ok, null)
                    .show()
                return
            }
            viewModel.applyVideoWallpaper()
            return
        }

        requireContext().showDialogSet(
            lifecycle = viewLifecycleOwner.lifecycle,
            onSetHomeScreen = {
                viewModel.applyImageWallpaper(WallpaperTarget.HOME)
            },
            onSetLockScreen = {
                viewModel.applyImageWallpaper(WallpaperTarget.LOCK)
            },
            onSetHomeAndLockScreen = {
                viewModel.applyImageWallpaper(WallpaperTarget.BOTH)
            }
        )
    }

    private var exoPlayer: ExoPlayer? = null

    private fun playVideo(source: String) {
        if (currentVideoSource == source) return
        currentVideoSource = source

        exoPlayer?.release()
        val player = ExoPlayer.Builder(requireContext()).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0f
            setMediaItem(MediaItem.fromUri(source))
            prepare()
            playWhenReady = true
        }
        exoPlayer = player
        binding.videoBackground.player = player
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
                ComponentName(requireContext(), VideoWallpaperService::class.java)
            )
        }

        try {
            liveWallpaperResultLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            viewModel.onLiveWallpaperPickerLaunchFailed()
        } catch (_: Exception) {
            viewModel.onLiveWallpaperPickerLaunchFailed()
        }
    }

    private fun showLoadingDialog() {
        if (loadingDialog?.isAdded == true) return
        loadingDialog = LoadingWallpaperDialog()
        loadingDialog?.show(parentFragmentManager, LoadingWallpaperDialog.TAG)
    }

    private fun dismissLoadingDialog() {
        loadingDialog?.dismissAllowingStateLoss()
        loadingDialog = null
    }
}
