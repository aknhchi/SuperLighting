package com.example.superlighting.ui.permission

import android.app.Dialog
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.example.superlighting.R
import kotlin.math.min

object PermissionPromptDialog {

    fun show(
        fragment: Fragment,
        permissionType: EdgePermissionType,
        onAllow: () -> Unit,
        onSkip: () -> Unit
    ): Dialog {
        val context = fragment.requireContext()
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_permission_prompt, null, false)

        val icon = view.findViewById<ImageView>(R.id.ivPermissionIcon)
        val title = view.findViewById<TextView>(R.id.tvPermissionTitle)
        val message = view.findViewById<TextView>(R.id.tvPermissionMessage)
        val skip = view.findViewById<TextView>(R.id.btnPermissionSkip)
        val allow = view.findViewById<TextView>(R.id.btnPermissionAllow)

        icon.setImageResource(permissionType.iconRes)
        title.text = context.getString(R.string.permission_dialog_title)
        message.text = context.getString(permissionType.promptMessageRes)
        skip.text = context.getString(R.string.permission_dialog_skip)
        allow.text = context.getString(R.string.permission_dialog_allow)

        val dialog = AlertDialog.Builder(context)
            .setView(view)
            .setCancelable(true)
            .create()

        dialog.setOnCancelListener { onSkip() }

        skip.setOnClickListener {
            dialog.dismiss()
            onSkip()
        }
        allow.setOnClickListener {
            dialog.dismiss()
            onAllow()
        }

        dialog.show()
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            val preferredWidth = context.resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._240sdp)
            val maxAllowedWidth = (context.resources.displayMetrics.widthPixels * 0.9f).toInt()
            setLayout(min(preferredWidth, maxAllowedWidth), ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        return dialog
    }
}
