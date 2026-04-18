package com.example.superlighting.ui.permission

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.text.TextUtils
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.superlighting.service.ServiceController
import com.example.superlighting.util.HomeScreenDetector

class EdgePermissionCoordinator(
    private val fragment: Fragment
) {

    private data class PendingRequest(
        val steps: List<EdgePermissionType>,
        var index: Int,
        val onGranted: () -> Unit,
        val onDenied: (EdgePermissionType) -> Unit
    ) {
        val currentStep: EdgePermissionType?
            get() = steps.getOrNull(index)
    }

    private var pendingRequest: PendingRequest? = null
    private var waitingExternalResult = false
    private var promptDialog: android.app.Dialog? = null

    private val phoneStatePermissionLauncher = fragment.registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        val currentStep = pendingRequest?.currentStep ?: return@registerForActivityResult
        if (currentStep != EdgePermissionType.PHONE_STATE) return@registerForActivityResult
        onStepResult(isGranted)
    }

    private val settingsLauncher = fragment.registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (!waitingExternalResult) return@registerForActivityResult
        waitingExternalResult = false
        val currentStep = pendingRequest?.currentStep ?: return@registerForActivityResult
        onStepResult(isStepGranted(currentStep))
    }

    fun requestPermissionsForTarget(
        target: EdgePermissionTarget,
        onGranted: () -> Unit,
        onDenied: (EdgePermissionType) -> Unit
    ): Boolean {
        if (pendingRequest != null) return false

        val missingSteps = target.requiredPermissions.filterNot(::isStepGranted)
        if (missingSteps.isEmpty()) {
            onGranted()
            return true
        }

        pendingRequest = PendingRequest(
            steps = missingSteps,
            index = 0,
            onGranted = onGranted,
            onDenied = onDenied
        )

        proceedNextStep()
        return true
    }

    fun onHostResume() {
        if (!waitingExternalResult) return
        val currentStep = pendingRequest?.currentStep ?: return
        waitingExternalResult = false
        onStepResult(isStepGranted(currentStep))
    }

    fun cancelPendingRequest() {
        waitingExternalResult = false
        pendingRequest = null
        promptDialog?.dismiss()
        promptDialog = null
    }

    private fun proceedNextStep() {
        val request = pendingRequest ?: return
        val step = request.currentStep
        if (step == null) {
            finishRequest(success = true, deniedStep = null)
            return
        }

        if (isStepGranted(step)) {
            request.index += 1
            proceedNextStep()
            return
        }

        promptDialog?.dismiss()
        promptDialog = PermissionPromptDialog.show(
            fragment = fragment,
            permissionType = step,
            onAllow = { launchSystemRequest(step) },
            onSkip = { finishRequest(success = false, deniedStep = step) }
        )
    }

    private fun launchSystemRequest(step: EdgePermissionType) {
        when (step) {
            EdgePermissionType.PHONE_STATE -> {
                phoneStatePermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
            }

            EdgePermissionType.OVERLAY -> {
                openSettings(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${fragment.requireContext().packageName}")
                    ),
                    step
                )
            }

            EdgePermissionType.NOTIFICATION_LISTENER -> {
                openSettings(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS), step)
            }

            EdgePermissionType.USAGE_ACCESS -> {
                openSettings(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS), step)
            }
        }
    }

    private fun openSettings(intent: Intent, deniedStep: EdgePermissionType) {
        try {
            waitingExternalResult = true
            settingsLauncher.launch(intent)
        } catch (_: Exception) {
            waitingExternalResult = false
            finishRequest(success = false, deniedStep = deniedStep)
        }
    }

    private fun onStepResult(isGranted: Boolean) {
        val request = pendingRequest ?: return
        val currentStep = request.currentStep ?: return
        if (isGranted || isStepGranted(currentStep)) {
            request.index += 1
            proceedNextStep()
            return
        }
        finishRequest(success = false, deniedStep = currentStep)
    }

    private fun finishRequest(success: Boolean, deniedStep: EdgePermissionType?) {
        promptDialog?.dismiss()
        promptDialog = null

        val request = pendingRequest ?: return
        pendingRequest = null
        waitingExternalResult = false

        if (success) {
            request.onGranted()
            return
        }

        request.onDenied(deniedStep ?: request.steps.first())
    }

    private fun isStepGranted(step: EdgePermissionType): Boolean {
        val context = fragment.context ?: return false
        return when (step) {
            EdgePermissionType.OVERLAY -> ServiceController.canDrawOverlay(context)
            EdgePermissionType.PHONE_STATE -> {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_PHONE_STATE
                ) == PackageManager.PERMISSION_GRANTED
            }

            EdgePermissionType.NOTIFICATION_LISTENER -> isNotificationServiceEnabled(context)
            EdgePermissionType.USAGE_ACCESS -> HomeScreenDetector.hasUsageAccess(context)
        }
    }

    private fun isNotificationServiceEnabled(context: Context): Boolean {
        val packageName = context.packageName
        val flat = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        )
        if (TextUtils.isEmpty(flat)) return false

        val names = flat.split(":")
        for (name in names) {
            val component = ComponentName.unflattenFromString(name)
            if (component != null && TextUtils.equals(packageName, component.packageName)) {
                return true
            }
        }
        return false
    }
}
