package com.example.superlighting.ui.customize.section

import android.widget.ImageView
import com.example.superlighting.R

object CustomizeToggleUi {
    fun setToggleIcon(view: ImageView, isEnabled: Boolean) {
        view.setImageResource(
            if (isEnabled) {
                R.drawable.ic_swich_true
            } else {
                R.drawable.ic_swich_false
            }
        )
    }
}
