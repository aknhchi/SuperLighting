package com.example.superlighting.ui.customize

import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.superlighting.R
import com.example.superlighting.base.BaseFragment
import com.example.superlighting.databinding.FragmentCustomizeBinding
import com.example.superlighting.ui.customize.adapter.CustomizeSectionAdapter
import com.example.superlighting.ui.customize.dialog.CustomColorPickerDialog
import com.example.superlighting.util.setTextColorGradient
import dagger.hilt.android.AndroidEntryPoint

/**
 * Fragment cho màn Customize — 1 Fragment duy nhất cho toàn bộ màn.
 * Tuân thủ customize-screen-ui workflow:
 * - Chỉ collect uiState và gửi action lên ViewModel
 * - Không chứa business logic
 * - Một vertical scroll container (RecyclerView)
 */
@AndroidEntryPoint
class CustomizeFragment : BaseFragment<FragmentCustomizeBinding>(
    FragmentCustomizeBinding::inflate
) {

    private val viewModel: CustomizeViewModel by viewModels()
    private lateinit var sectionAdapter: CustomizeSectionAdapter
    private var loadingDialog: com.example.superlighting.ui.previewwallpaper.LoadingWallpaperDialog? = null

    override fun initView() {

        binding.tvTitle.setTextColorGradient()
        sectionAdapter = CustomizeSectionAdapter { action ->
            if (action is CustomizeAction.AddCustomColor && action.color == -1) {
                showCustomColorDialog()
            } else {
                viewModel.onAction(action)
            }
        }

        binding.rvSections.apply {
            // Prefetch chỉ 2 sections đầu (BorderColor, AnimSlider)
            // Sections ngoài màn (BorderStyle, Notch, Background) inflate khi user scroll tới
            val lm = LinearLayoutManager(requireContext()).apply {
                initialPrefetchItemCount = 1
            }
            layoutManager = lm
            adapter = sectionAdapter
            setHasFixedSize(false)
            itemAnimator = null
            // Cache tất cả 6 sections sau lần scroll đầu → re-bind nhanh không cần inflate lại
            setItemViewCacheSize(6)
        }

        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }

        binding.btnPreview.setOnClickListener {
            viewModel.onPreviewClicked()
        }
    }

    private fun showCustomColorDialog() {
        val dialog = CustomColorPickerDialog { color ->
            viewModel.onAction(CustomizeAction.AddCustomColor(color))
        }
        dialog.show(childFragmentManager, "CustomColorPickerDialog")
    }

    override fun observeData() {
        viewLifecycleOwner.lifecycleScope.launch {
            kotlinx.coroutines.delay(250)
            collectFlowSafely(viewModel.uiState) { state ->
                sectionAdapter.updateState(state)
            }
        }

        collectFlowSafely(viewModel.events) { event ->
            when (event) {
                CustomizeUiEvent.OpenGalleryPicker -> safeNav(R.id.action_customize_to_gallery_picker)
                CustomizeUiEvent.OpenBackgroundLibrary -> safeNav(R.id.action_customize_to_background_library)
                is CustomizeUiEvent.OpenPreview -> {
                    if (event.hasBackground) {
                        safeNav(R.id.action_customize_to_preview_edge_wallpaper)
                    } else {
                        safeNav(R.id.action_customize_to_preview_edge)
                    }
                }
                CustomizeUiEvent.ShowLoading -> {
                    if (loadingDialog?.isAdded != true) {
                        loadingDialog = com.example.superlighting.ui.previewwallpaper.LoadingWallpaperDialog()
                        loadingDialog?.show(parentFragmentManager, com.example.superlighting.ui.previewwallpaper.LoadingWallpaperDialog.TAG)
                    }
                }
                CustomizeUiEvent.DismissLoading -> {
                    loadingDialog?.dismissAllowingStateLoss()
                    loadingDialog = null
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.resetBackgroundOnScreenEnter()
    }
}

