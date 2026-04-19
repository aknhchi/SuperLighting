package com.example.superlighting.ui.home

import android.app.AlertDialog
import android.app.Dialog
import android.os.Bundle
import android.view.ViewGroup
import androidx.fragment.app.DialogFragment
import com.example.superlighting.R
import com.example.superlighting.databinding.DialogHomeSuccessBinding
import com.example.superlighting.engine.EdgeLightingConfig
import kotlin.math.min

class HomeSuccessDialog : DialogFragment() {

    companion object {
        const val TAG = "dialog_home_success"

        fun newInstance(config: EdgeLightingConfig): HomeSuccessDialog {
            return HomeSuccessDialog().apply {
                edgeConfig = config
            }
        }
    }

    private var _binding: DialogHomeSuccessBinding? = null
    private var edgeConfig: EdgeLightingConfig = EdgeLightingConfig()

    private val binding: DialogHomeSuccessBinding
        get() = _binding
            ?: throw IllegalStateException("Binding is only available while the dialog is active.")

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogHomeSuccessBinding.inflate(layoutInflater)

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
