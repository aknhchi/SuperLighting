package com.example.superlighting.ui.applysuccess

import android.view.View
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import coil3.load
import com.example.superlighting.R
import com.example.superlighting.base.BaseFragment
import com.example.superlighting.databinding.FragmentApplySuccessBinding
import com.example.superlighting.ui.home.adapter.EdgeWallpaperPreviewAdapter
import com.example.superlighting.util.setOnSingleClickListener
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ApplySuccessFragment : BaseFragment<FragmentApplySuccessBinding>(
    FragmentApplySuccessBinding::inflate
) {
    private val viewModel: ApplySuccessViewModel by viewModels()

    private val recommendedAdapter by lazy {
        EdgeWallpaperPreviewAdapter(viewModel::onRecommendedSelected)
    }

    private var loadingDialog: com.example.superlighting.ui.previewwallpaper.LoadingWallpaperDialog? =
        null

    override fun initView() {
        binding.rvRecommended.apply {
            layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
            adapter = recommendedAdapter
            itemAnimator = null
            setHasFixedSize(true)
        }

        binding.btnHomeTop.setOnSingleClickListener {
            goHome()
        }

        binding.btnDisplaySettings.setOnSingleClickListener {
            safeNav(R.id.action_apply_success_to_display_settings)
        }
    }

    override fun observeData() {
        collectFlowSafely(viewModel.uiState) { state ->
            recommendedAdapter.submitList(state.recommendedEdgeItems)

            if (state.isEdgeMode && state.edgeConfig != null) {
                binding.edgePreviewView.setEdgeEnabled(true)
                binding.edgePreviewView.setColors(state.edgeConfig.colors)
                binding.edgePreviewView.setBorderStyle(state.edgeConfig.borderStyleDrawableResId)
            } else {
                binding.edgePreviewView.setEdgeEnabled(false)
            }

            if (state.previewSource.isNotBlank()) {
                binding.ivPreviewBackground.visibility = View.VISIBLE
                binding.ivPreviewBackground.load(state.previewSource)
            } else {
                binding.ivPreviewBackground.visibility = View.GONE
            }
        }

        collectFlowSafely(viewModel.events) { event ->
            when (event) {
                ApplySuccessUiEvent.ShowLoading -> {
                    if (loadingDialog?.isAdded != true) {
                        loadingDialog = com.example.superlighting.ui.previewwallpaper.LoadingWallpaperDialog()
                        loadingDialog?.show(
                            parentFragmentManager,
                            com.example.superlighting.ui.previewwallpaper.LoadingWallpaperDialog.TAG
                        )
                    }
                }

                ApplySuccessUiEvent.DismissLoading -> {
                    loadingDialog?.dismissAllowingStateLoss()
                    loadingDialog = null
                }

                ApplySuccessUiEvent.OpenPreviewEdgeWallpaper -> {
                    safeNav(R.id.action_apply_success_to_preview_edge_wallpaper)
                }
            }
        }
    }

    private fun goHome() {
        findNavController().popBackStack(R.id.homeFragment, false)
    }

    override fun onDestroyView() {
        loadingDialog?.dismissAllowingStateLoss()
        loadingDialog = null
        super.onDestroyView()
    }
}
