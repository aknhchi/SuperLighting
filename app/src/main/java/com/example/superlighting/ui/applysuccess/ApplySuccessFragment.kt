package com.example.superlighting.ui.applysuccess

import android.view.View
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import coil3.load
import com.example.superlighting.R
import com.example.superlighting.base.BaseFragment
import com.example.superlighting.databinding.FragmentApplySuccessBinding
import com.example.superlighting.ui.applysuccess.adapter.SuccessRecommendedAdapter
import com.example.superlighting.util.setOnSingleClickListener
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ApplySuccessFragment : BaseFragment<FragmentApplySuccessBinding>(
    FragmentApplySuccessBinding::inflate
) {
    private val viewModel: ApplySuccessViewModel by viewModels()

    private val recommendedAdapter by lazy {
        SuccessRecommendedAdapter { item ->
            // Khi ấn vào item gợi ý, điều hướng sang trang Wallpaper Preview tương ứng
            // safeNav()
        }
    }

    override fun initView() {
        binding.rvRecommended.apply {
            layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
            adapter = recommendedAdapter
            setHasFixedSize(true)
        }

        binding.btnBack.setOnSingleClickListener {
            goHome()
        }
        
        binding.btnHomeTop.setOnSingleClickListener {
            goHome()
        }

        binding.btnDisplaySettings.setOnSingleClickListener {
            goHome()
        }
    }

    override fun observeData() {
        collectFlowSafely(viewModel.uiState) { state ->
            // Nạp list RecyclerView
            recommendedAdapter.submitList(state.recommendedBackgrounds)

            // Vẽ viền
            if (state.isEdgeMode && state.edgeConfig != null) {
                binding.edgePreviewView.setEdgeEnabled(true)
                binding.edgePreviewView.setColors(state.edgeConfig.colors)
                binding.edgePreviewView.setBorderStyle(state.edgeConfig.borderStyleDrawableResId)
            } else {
                binding.edgePreviewView.setEdgeEnabled(false)
            }

            // Nạp background trung tâm
            if (state.previewSource.isNotBlank()) {
                binding.ivPreviewBackground.visibility = View.VISIBLE
                binding.ivPreviewBackground.load(state.previewSource)
            } else {
                binding.ivPreviewBackground.visibility = View.GONE
            }
        }
    }

    private fun goHome() {
        findNavController().popBackStack(R.id.homeFragment, false)
    }
}
