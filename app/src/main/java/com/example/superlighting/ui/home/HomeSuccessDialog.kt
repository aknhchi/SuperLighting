package com.example.superlighting.ui.home

import android.app.AlertDialog
import android.app.Dialog
import android.os.Bundle
import android.view.ViewGroup
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.fragment.app.DialogFragment
import com.example.superlighting.R
import com.example.superlighting.databinding.DialogHomeSuccessBinding
import com.example.superlighting.engine.EdgeLightingConfig
import com.example.superlighting.ui.permission.EdgePermissionTarget
import kotlin.math.min

class HomeSuccessDialog : DialogFragment() {

    companion object {
        const val TAG = "dialog_home_success"
        private const val PREVIEW_RING_SCALE = 0.82f

        fun newInstance(config: EdgeLightingConfig, target: EdgePermissionTarget): HomeSuccessDialog {
            return HomeSuccessDialog().apply {
                edgeConfig = config
                successTarget = target
            }
        }
    }

    private data class SuccessContent(
        @DrawableRes val iconRes: Int,
        @StringRes val titleRes: Int,
        @StringRes val descriptionRes: Int
    )

    private var _binding: DialogHomeSuccessBinding? = null
    private var edgeConfig: EdgeLightingConfig = EdgeLightingConfig()
    private var successTarget: EdgePermissionTarget = EdgePermissionTarget.NOTIFICATION

    private val binding: DialogHomeSuccessBinding
        get() = _binding
            ?: throw IllegalStateException("Binding is only available while the dialog is active.")

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogHomeSuccessBinding.inflate(layoutInflater)

        bindSuccessContent(successTarget)
        binding.edgeLightingPreview.scaleX = PREVIEW_RING_SCALE
        binding.edgeLightingPreview.scaleY = PREVIEW_RING_SCALE
        binding.edgeLightingPreview.updateConfig(edgeConfig)
        binding.btnOk.setOnClickListener {
            dismissAllowingStateLoss()
        }

        return AlertDialog.Builder(requireContext())
            .setView(binding.root)
            .create()
            .apply {
                setCanceledOnTouchOutside(true)
            }
    }

    private fun bindSuccessContent(target: EdgePermissionTarget) {
        val content = when (target) {
            EdgePermissionTarget.ALL_APPS -> SuccessContent(
                iconRes = R.drawable.ic_all_app,
                titleRes = R.string.home_success_title_over_apps,
                descriptionRes = R.string.home_success_description_over_apps
            )

            EdgePermissionTarget.CALLER_ID -> SuccessContent(
                iconRes = R.drawable.ic_call,
                titleRes = R.string.home_success_title_caller_id,
                descriptionRes = R.string.home_success_description_caller_id
            )

            EdgePermissionTarget.NOTIFICATION -> SuccessContent(
                iconRes = R.drawable.ic_setting,
                titleRes = R.string.home_success_title_notification,
                descriptionRes = R.string.home_success_description_notification
            )

            EdgePermissionTarget.HOME_SCREEN -> SuccessContent(
                iconRes = R.drawable.ic_home,
                titleRes = R.string.home_success_title_home_screen,
                descriptionRes = R.string.home_success_description_home_screen
            )
        }

        binding.ivSuccessIcon.setImageResource(content.iconRes)
        binding.tvTitle.setText(content.titleRes)
        binding.tvDescription.setText(content.descriptionRes)
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            val preferredWidth = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._240sdp)
            val maxAllowedWidth = (resources.displayMetrics.widthPixels * 0.9f).toInt()
            setLayout(
                min(preferredWidth, maxAllowedWidth),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        _binding?.edgeLightingPreview?.startAnimation()
    }

    override fun onStop() {
        _binding?.edgeLightingPreview?.stopAnimation()
        super.onStop()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    override fun onDestroy() {
        _binding = null
        super.onDestroy()
    }
}
