package com.example.superlighting.ui.previewwallpaper

import android.app.AlertDialog
import android.app.Dialog
import android.os.Bundle
import android.view.ViewGroup
import androidx.fragment.app.DialogFragment
import com.example.superlighting.R

class LoadingWallpaperDialog : DialogFragment() {

    companion object {
        const val TAG = "LoadingWallpaperDialog"
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = layoutInflater.inflate(R.layout.dialog_loading_wallpaper, null)

        return AlertDialog.Builder(context)
            .setView(view)
            .create()
            .apply {
                setCanceledOnTouchOutside(false)
                setCancelable(false)
            }
    }

    override fun onStart() {
        super.onStart()
        isCancelable = false
        dialog?.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setLayout(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
    }
}
