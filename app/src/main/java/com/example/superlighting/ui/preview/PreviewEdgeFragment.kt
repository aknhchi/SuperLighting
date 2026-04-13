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
import coil3.load
import com.example.superlighting.R
import com.example.superlighting.base.BaseFragment
import com.example.superlighting.databinding.FragmentPreviewEdgeBinding
import com.example.superlighting.domain.repository.WallpaperTarget
import com.example.superlighting.service.ServiceController
import com.example.superlighting.util.HomeScreenDetector
import com.example.superlighting.util.setOnSingleClickListener
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class PreviewEdgeFragment : BaseFragment<FragmentPreviewEdgeBinding>(
    FragmentPreviewEdgeBinding::inflate
) {

    private val viewModel: PreviewEdgeViewModel by viewModels()
    private var lastBackgroundSource: String = ""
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
                hideApplyOptionsPanel()
                startApplyWithSelection(selection)
            } else {
                showApplyOptionsPanel()
            }
        }
    }

    override fun observeData() {
        collectFlowSafely(viewModel.uiState) { state ->
            renderBackground(state.selectedBackgroundSource)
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

                is PreviewEdgeUiEvent.ApplyCompleted -> {
                    showApplySuccessDialog(event.wallpaperApplied)
                }

                PreviewEdgeUiEvent.WallpaperApplyFailed -> {
                    Toast.makeText(
                        requireContext(),
                        R.string.wallpaper_apply_failed,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun renderBackground(source: String) {
        if (lastBackgroundSource == source) return
        lastBackgroundSource = source

        if (source.isBlank()) {
            binding.ivPreviewBackground.setImageDrawable(null)
            return
        }

        binding.ivPreviewBackground.load(source)
    }

    private fun showApplyOptionsPanel() {
        var selection = viewModel.uiState.value.modeSelection.normalized()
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
                updateToggleIcon(switchEnable, selection.enabled)
                updateToggleIcon(switchOverApps, selection.overApps)
                updateToggleIcon(switchCallerId, selection.callerId)
                updateToggleIcon(switchNotify, selection.notify)
                updateToggleIcon(switchHomeScreen, selection.homeScreen)

                vAllDot.visibility = if (selection.overApps) View.VISIBLE else View.INVISIBLE

                val alpha = if (selection.enabled) 1f else 0.45f
                rowOverApps.alpha = alpha
                rowCallerId.alpha = alpha
                rowNotify.alpha = alpha
                rowHomeScreen.alpha = alpha

                rowOverApps.isEnabled = selection.enabled
                rowCallerId.isEnabled = selection.enabled
                rowNotify.isEnabled = selection.enabled
                rowHomeScreen.isEnabled = selection.enabled

                switchEnable.isEnabled = true
                switchOverApps.isEnabled = selection.enabled
                switchCallerId.isEnabled = selection.enabled
                switchNotify.isEnabled = selection.enabled
                switchHomeScreen.isEnabled = selection.enabled

                rowAll.setOnClickListener {
                    selection = normalizeForUi(
                        selection.copy(
                            enabled = true,
                            overApps = true,
                            callerId = false,
                            homeScreen = false
                        )
                    )
                    bindSelectionUi()
                }

                rowEnable.setOnClickListener { switchEnable.performClick() }
                rowOverApps.setOnClickListener { if (selection.enabled) switchOverApps.performClick() }
                rowCallerId.setOnClickListener { if (selection.enabled) switchCallerId.performClick() }
                rowNotify.setOnClickListener { if (selection.enabled) switchNotify.performClick() }
                rowHomeScreen.setOnClickListener { if (selection.enabled) switchHomeScreen.performClick() }

                switchEnable.setOnSingleClickListener {
                    val checked = !selection.enabled
                    selection = if (checked) {
                        val hasAnyMode = selection.hasAnyMode
                        normalizeForUi(
                            selection.copy(
                                enabled = true,
                                overApps = if (hasAnyMode) selection.overApps else true
                            )
                        )
                    } else {
                        normalizeForUi(
                            selection.copy(
                                enabled = false,
                                overApps = false,
                                callerId = false,
                                notify = false,
                                homeScreen = false
                            )
                        )
                    }
                    bindSelectionUi()
                }

                switchOverApps.setOnSingleClickListener {
                    val checked = !selection.overApps
                    selection = normalizeForUi(
                        selection.copy(
                            enabled = true,
                            overApps = checked,
                            callerId = if (checked) false else selection.callerId,
                            homeScreen = if (checked) false else selection.homeScreen
                        )
                    )
                    bindSelectionUi()
                }

                switchCallerId.setOnSingleClickListener {
                    val checked = !selection.callerId
                    selection = normalizeForUi(
                        selection.copy(
                            enabled = true,
                            overApps = if (checked) false else selection.overApps,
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
                            overApps = if (checked) false else selection.overApps,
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
    }

    private fun isApplyOptionsPanelVisible(): Boolean {
        return binding.layoutApplyOptions.root.visibility == View.VISIBLE
    }

    private fun hideApplyOptionsPanel() {
        binding.layoutApplyOptions.root.visibility = View.GONE
        popupSelection = null
    }

    private fun updateToggleIcon(view: ImageView, isEnabled: Boolean) {
        view.setImageResource(
            if (isEnabled) {
                R.drawable.ic_swich_true
            } else {
                R.drawable.ic_swich_false
            }
        )
    }

    private fun startApplyWithSelection(selection: PreviewModeSelection) {
        val normalizedSelection = selection.normalized()
        if (!checkAndRequestPermissions(normalizedSelection)) {
            return
        }

        viewModel.onModeSelectionChanged(normalizedSelection)
        val state = viewModel.uiState.value

        if (state.config.hasBackground) {
            showSetWallpaperTargetDialog { target ->
                viewModel.apply(target, normalizedSelection)
            }
        } else {
            viewModel.apply(null, normalizedSelection)
        }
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

    private fun showSetWallpaperTargetDialog(onSelected: (WallpaperTarget) -> Unit) {
        val items = arrayOf(
            getString(R.string.home_screen),
            getString(R.string.lock_screen),
            getString(R.string.home_lock_screen)
        )

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.set_wallpaper)
            .setItems(items) { _, which ->
                val target = when (which) {
                    0 -> WallpaperTarget.HOME
                    1 -> WallpaperTarget.LOCK
                    else -> WallpaperTarget.BOTH
                }
                onSelected(target)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showApplySuccessDialog(wallpaperApplied: Boolean) {
        val messageRes = if (wallpaperApplied) {
            R.string.apply_success_with_wallpaper
        } else {
            R.string.apply_success_without_wallpaper
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.apply_success_title)
            .setMessage(messageRes)
            .setPositiveButton(android.R.string.ok, null)
            .show()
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
