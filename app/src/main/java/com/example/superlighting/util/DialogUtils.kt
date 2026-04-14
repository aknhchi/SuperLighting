package com.example.superlighting.util

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.WindowManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.superlighting.databinding.DialogSetBinding

object DialogUtils {

    fun Context.showDialogSet(
        lifecycle: Lifecycle,
        onSetHomeScreen: () -> Unit,
        onSetLockScreen: () -> Unit,
        onSetHomeAndLockScreen: () -> Unit
    ) {
        val binding = DialogSetBinding.inflate(LayoutInflater.from(this))
        val dialog = Dialog(this).apply {
            setContentView(binding.root)
            window?.apply {
                setGravity(Gravity.BOTTOM)
                setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.WRAP_CONTENT
                )
            }
        }

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_DESTROY,
                Lifecycle.Event.ON_STOP,
                Lifecycle.Event.ON_PAUSE -> dialog.dismiss()

                else -> Unit
            }
        }
        lifecycle.addObserver(lifecycleObserver)

        dialog.setOnDismissListener {
            lifecycle.removeObserver(lifecycleObserver)
        }

        binding.lnHomeScreen.setOnSingleClickListener {
            dialog.dismiss()
            onSetHomeScreen()
        }
        binding.lnLockScreen.setOnSingleClickListener {
            dialog.dismiss()
            onSetLockScreen()
        }
        binding.lnHomeAndLock.setOnSingleClickListener {
            dialog.dismiss()
            onSetHomeAndLockScreen()
        }

        if (!dialog.isShowing) {
            runCatching { dialog.show() }
        }
    }
}
