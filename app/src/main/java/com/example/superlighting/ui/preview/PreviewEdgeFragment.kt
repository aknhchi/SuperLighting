package com.example.superlighting.ui.preview

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.text.TextUtils
import android.view.View
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.superlighting.R
import com.example.superlighting.base.BaseFragment
import com.example.superlighting.databinding.FragmentPreviewEdgeBinding
import com.example.superlighting.service.ServiceController
import com.example.superlighting.ui.preview.model.PreviewModeSelection
import com.example.superlighting.util.HomeScreenDetector
import com.example.superlighting.util.setOnSingleClickListener
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import dagger.hilt.android.AndroidEntryPoint
import com.example.superlighting.ui.preview.PreviewEdgeFragmentDirections
import com.example.superlighting.util.setTextColorGradient

@AndroidEntryPoint
class PreviewEdgeFragment : BaseFragment<FragmentPreviewEdgeBinding>(
    FragmentPreviewEdgeBinding::inflate
) {

    private val viewModel: PreviewEdgeViewModel by viewModels()
    private var pendingSelectionAfterPhonePermission: PreviewModeSelection? = null
    private var popupSelection: PreviewModeSelection? = null

    private val phoneStatePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        val pendingSelection = pendingSelectionAfterPhonePermission
        pendingSelectionAfterPhonePermission = null

        if (isGranted && pendingSelection != null) {
            startApplyWithSelection(pendingSelection)
        } else if (!isGranted) {
            Toast.makeText(
                requireContext(),
                R.string.permission_read_phone_required,
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    override fun initView() {
        hideApplyOptionsPanel()

        binding.btnBack.setOnSingleClickListener {
            findNavController().popBackStack()
        }

        binding.btnModeOptions.setOnSingleClickListener {
            findNavController().popBackStack()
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
        var selection = PreviewModeSelection(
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
                    selection = normalizeForUi(
                        selection.copy(
                            enabled = true,
                            overApps = checked
                        )
                    )
                    bindSelectionUi()
                }

                switchCallerId.setOnSingleClickListener {
                    val checked = !selection.callerId
                    selection = normalizeForUi(
                        selection.copy(
                            enabled = true,
                            callerId = checked
                        )
                    )
                    bindSelectionUi()
                }

                switchNotify.setOnSingleClickListener {
                    val checked = !selection.notify
                    selection = normalizeForUi(
                        selection.copy(
                            enabled = true,
                            notify = checked
                        )
                    )
                    bindSelectionUi()
                }

                switchHomeScreen.setOnSingleClickListener {
                    val checked = !selection.homeScreen
                    selection = normalizeForUi(
                        selection.copy(
                            enabled = true,
                            homeScreen = checked
                        )
                    )
                    bindSelectionUi()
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
        if (!checkAndRequestPermissions(normalizedSelection)) {
            return
        }

        viewModel.onModeSelectionChanged(normalizedSelection)
        viewModel.apply(selectionOverride = normalizedSelection)
    }

    private fun checkAndRequestPermissions(selection: PreviewModeSelection): Boolean {
        if (!selection.enabled || !selection.hasAnyMode) {
            return true
        }

        if (!ServiceController.canDrawOverlay(requireContext())) {
            ServiceController.requestOverlayPermission(requireActivity())
            Toast.makeText(
                requireContext(),
                R.string.overlay_permission_required,
                Toast.LENGTH_SHORT
            ).show()
            return false
        }

        if (selection.callerId &&
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.READ_PHONE_STATE
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingSelectionAfterPhonePermission = selection
            phoneStatePermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
            return false
        }

        if (selection.notify && !isNotificationServiceEnabled()) {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            Toast.makeText(
                requireContext(),
                R.string.notification_permission_required,
                Toast.LENGTH_LONG
            ).show()
            return false
        }

        if (selection.homeScreen && !HomeScreenDetector.hasUsageAccess(requireContext())) {
            ServiceController.requestUsageAccess(requireActivity())
            Toast.makeText(
                requireContext(),
                R.string.usage_access_required,
                Toast.LENGTH_LONG
            ).show()
            return false
        }

        return true
    }

    private fun showApplySuccessDialog() {
        val action = PreviewEdgeFragmentDirections.actionPreviewEdgeToApplySuccess(
            previewSource = "",
            isEdgeMode = true
        )
        safeNav(action)
    }

    override fun onDestroyView() {
        popupSelection = null
        super.onDestroyView()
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
}
