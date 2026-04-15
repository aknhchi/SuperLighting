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
                    safeNav(R.id.action_preview_wallpaper_to_live_wallpaper_result_placeholder)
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
        binding.videoBackground.stopPlayback()
        super.onStop()
    }

    override fun onDestroyView() {
        dismissLoadingDialog()
        currentVideoSource = null
        super.onDestroyView()
    }

    private fun renderPreview(state: PreviewWallpaperUiState) {
        binding.ivBackground.load(state.imagePreviewSource)

        if (state.isLiveWallpaper && state.wallpaperSource.isNotBlank()) {
            binding.videoBackground.visibility = View.VISIBLE
            playVideo(state.wallpaperSource)
        } else {
            binding.videoBackground.visibility = View.GONE
            binding.videoBackground.stopPlayback()
            currentVideoSource = null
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

    private fun playVideo(source: String) {
        if (currentVideoSource == source) return
        currentVideoSource = source

        binding.videoBackground.stopPlayback()
        binding.videoBackground.setVideoURI(Uri.parse(source))
        binding.videoBackground.setOnPreparedListener { mediaPlayer ->
            mediaPlayer.isLooping = true
            mediaPlayer.setVolume(0f, 0f)
            binding.videoBackground.start()
        }
        binding.videoBackground.setOnErrorListener { _, _, _ ->
            binding.videoBackground.visibility = View.GONE
            true
        }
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
