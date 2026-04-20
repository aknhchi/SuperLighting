package com.example.superlighting.ui.preview

import android.view.View
import android.widget.ImageView
import android.widget.Toast
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.superlighting.R
import com.example.superlighting.base.BaseFragment
import com.example.superlighting.databinding.FragmentPreviewEdgeBinding
import com.example.superlighting.service.ServiceController
import com.example.superlighting.ui.permission.EdgePermissionCoordinator
import com.example.superlighting.ui.permission.EdgePermissionTarget
import com.example.superlighting.ui.permission.EdgePermissionType
import com.example.superlighting.ui.preview.model.PreviewModeSelection
import com.example.superlighting.util.setOnSingleClickListener
import dagger.hilt.android.AndroidEntryPoint
import com.example.superlighting.ui.preview.PreviewEdgeFragmentDirections

@AndroidEntryPoint
class PreviewEdgeFragment : BaseFragment<FragmentPreviewEdgeBinding>(
    FragmentPreviewEdgeBinding::inflate
) {

    private val viewModel: PreviewEdgeViewModel by viewModels()
    private val permissionCoordinator = EdgePermissionCoordinator(this)
    private var popupSelection: PreviewModeSelection? = null

    override fun initView() {
        hideApplyOptionsPanel()

        binding.btnBack.setOnSingleClickListener {
            findNavController().popBackStack()
        }

        binding.btnModeOptions.setOnSingleClickListener {
            safeReturnTo(
                destinationId = R.id.customizeFragment,
                fallbackPopUpToId = R.id.previewEdgeFragment
            )
        }

        binding.btnApply.setOnSingleClickListener {
            if (isApplyOptionsPanelVisible()) {
                val selection = popupSelection ?: viewModel.uiState.value.modeSelection.normalized()
                if (!selection.hasAnyMode) {
                    Toast.makeText(
                        requireContext(),
                        R.string.preview_select_at_least_one_mode,
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setOnSingleClickListener
                }
                hideApplyOptionsPanel()
                startApplyWithSelection(selection)
            } else {
                showApplyOptionsPanel()
            }
        }
    }

    override fun observeData() {
        collectFlowSafely(viewModel.uiState) { state ->
            binding.progressApply.visibility = if (state.isApplying) {
                View.VISIBLE
            } else {
                View.GONE
            }
            binding.btnApply.isEnabled = !state.isApplying
            if (state.isApplying) {
                hideApplyOptionsPanel()
            }
        }

        collectFlowSafely(viewModel.events) { event ->
            when (event) {
                is PreviewEdgeUiEvent.SyncServiceState -> {
                    if (event.shouldRun) {
                        ServiceController.startEdgeLighting(requireContext(), inAppForeground = true)
                    } else {
                        ServiceController.stopEdgeLighting(requireContext())
                    }
                }

                PreviewEdgeUiEvent.ApplyCompleted -> {
                    showApplySuccessDialog()
                }
            }
        }
    }

    private fun showApplyOptionsPanel() {
        var selection = popupSelection ?: PreviewModeSelection(
            enabled = false,
            overApps = false,
            callerId = false,
            notify = false,
            homeScreen = false
        )
        popupSelection = selection

        fun normalizeForUi(next: PreviewModeSelection): PreviewModeSelection {
            val normalized = next.normalized()
            return if (normalized.hasAnyMode) {
                normalized
            } else {
                normalized.copy(enabled = false)
            }
        }

        fun bindSelectionUi() {
            popupSelection = selection
            with(binding.layoutApplyOptions) {
                updateToggleIcon(switchOverApps, selection.overApps)
                updateToggleIcon(switchCallerId, selection.callerId)
                updateToggleIcon(switchNotify, selection.notify)
                updateToggleIcon(switchHomeScreen, selection.homeScreen)
                rowOverApps.alpha = 1f
                rowCallerId.alpha = 1f
                rowNotify.alpha = 1f
                rowHomeScreen.alpha = 1f

                rowOverApps.isEnabled = true
                rowCallerId.isEnabled = true
                rowNotify.isEnabled = true
                rowHomeScreen.isEnabled = true

                switchOverApps.isEnabled = true
                switchCallerId.isEnabled = true
                switchNotify.isEnabled = true
                switchHomeScreen.isEnabled = true

                rowOverApps.setOnClickListener { switchOverApps.performClick() }
                rowCallerId.setOnClickListener { switchCallerId.performClick() }
                rowNotify.setOnClickListener { switchNotify.performClick() }
                rowHomeScreen.setOnClickListener { switchHomeScreen.performClick() }

                switchOverApps.setOnSingleClickListener {
                    val checked = !selection.overApps
                    if (!checked) {
                        selection = normalizeForUi(
                            selection.copy(
                                enabled = true,
                                overApps = false
                            )
                        )
                        bindSelectionUi()
                        return@setOnSingleClickListener
                    }

                    permissionCoordinator.requestPermissionsForTarget(
                        target = EdgePermissionTarget.ALL_APPS,
                        onGranted = {
                            selection = normalizeForUi(
                                selection.copy(
                                    enabled = true,
                                    overApps = true,
                                    callerId = false,
                                    homeScreen = false
                                )
                            )
                            bindSelectionUi()
                        },
                        onDenied = { deniedType ->
                            onPermissionDenied(deniedType)
                            selection = normalizeForUi(
                                selection.copy(
                                    enabled = true,
                                    overApps = false
                                )
                            )
                            bindSelectionUi()
                        }
                    )
                }

                switchCallerId.setOnSingleClickListener {
                    val checked = !selection.callerId
                    if (!checked) {
                        selection = normalizeForUi(
                            selection.copy(
                                enabled = true,
                                callerId = false
                            )
                        )
                        bindSelectionUi()
                        return@setOnSingleClickListener
                    }

                    permissionCoordinator.requestPermissionsForTarget(
                        target = EdgePermissionTarget.CALLER_ID,
                        onGranted = {
                            selection = normalizeForUi(
                                selection.copy(
                                    enabled = true,
                                    overApps = false,
                                    callerId = true
                                )
                            )
                            bindSelectionUi()
                        },
                        onDenied = { deniedType ->
                            onPermissionDenied(deniedType)
                            selection = normalizeForUi(
                                selection.copy(
                                    enabled = true,
                                    callerId = false
                                )
                            )
                            bindSelectionUi()
                        }
                    )
                }

                switchNotify.setOnSingleClickListener {
                    val checked = !selection.notify
                    if (!checked) {
                        selection = normalizeForUi(
                            selection.copy(
                                enabled = true,
                                notify = false
                            )
                        )
                        bindSelectionUi()
                        return@setOnSingleClickListener
                    }

                    permissionCoordinator.requestPermissionsForTarget(
                        target = EdgePermissionTarget.NOTIFICATION,
                        onGranted = {
                            selection = normalizeForUi(
                                selection.copy(
                                    enabled = true,
                                    notify = true
                                )
                            )
                            bindSelectionUi()
                        },
                        onDenied = { deniedType ->
                            onPermissionDenied(deniedType)
                            selection = normalizeForUi(
                                selection.copy(
                                    enabled = true,
                                    notify = false
                                )
                            )
                            bindSelectionUi()
                        }
                    )
                }

                switchHomeScreen.setOnSingleClickListener {
                    val checked = !selection.homeScreen
                    if (!checked) {
                        selection = normalizeForUi(
                            selection.copy(
                                enabled = true,
                                homeScreen = false
                            )
                        )
                        bindSelectionUi()
                        return@setOnSingleClickListener
                    }

                    permissionCoordinator.requestPermissionsForTarget(
                        target = EdgePermissionTarget.HOME_SCREEN,
                        onGranted = {
                            selection = normalizeForUi(
                                selection.copy(
                                    enabled = true,
                                    overApps = false,
                                    homeScreen = true
                                )
                            )
                            bindSelectionUi()
                        },
                        onDenied = { deniedType ->
                            onPermissionDenied(deniedType)
                            selection = normalizeForUi(
                                selection.copy(
                                    enabled = true,
                                    homeScreen = false
                                )
                            )
                            bindSelectionUi()
                        }
                    )
                }
            }
        }

        bindSelectionUi()
        binding.layoutApplyOptions.root.visibility = View.VISIBLE
        binding.layoutApplyOptions.root.bringToFront()
        binding.btnApply.text = getString(R.string.preview_apply_action)
    }

    private fun isApplyOptionsPanelVisible(): Boolean {
        return binding.layoutApplyOptions.root.visibility == View.VISIBLE
    }

    private fun hideApplyOptionsPanel() {
        binding.layoutApplyOptions.root.visibility = View.GONE
        popupSelection = null
        binding.btnApply.text = getString(R.string.preview_set_edge_lighting)
    }

    private fun updateToggleIcon(view: ImageView, isEnabled: Boolean) {
        view.setImageResource(
            if (isEnabled) {
                R.drawable.radio_true
            } else {
                R.drawable.radio_false
            }
        )
    }

    private fun startApplyWithSelection(selection: PreviewModeSelection) {
        val normalizedSelection = selection.normalized()
        viewModel.onModeSelectionChanged(normalizedSelection)
        viewModel.apply(selectionOverride = normalizedSelection)
    }

    private fun showApplySuccessDialog() {
        val action = PreviewEdgeFragmentDirections.actionPreviewEdgeToApplySuccess(
            previewSource = "",
            isEdgeMode = true
        )
        safeNav(action)
    }

    private fun onPermissionDenied(type: EdgePermissionType) {
        Toast.makeText(
            requireContext(),
            getString(type.deniedMessageRes),
            Toast.LENGTH_LONG
        ).show()
    }

    override fun onResume() {
        super.onResume()
        permissionCoordinator.onHostResume()
    }

    override fun onDestroyView() {
        permissionCoordinator.cancelPendingRequest()
        popupSelection = null
        super.onDestroyView()
    }
}
