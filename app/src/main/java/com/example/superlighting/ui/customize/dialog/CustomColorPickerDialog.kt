package com.example.superlighting.ui.customize.dialog

import android.app.Dialog
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.ShapeDrawable
import android.graphics.drawable.shapes.RoundRectShape
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.SeekBar
import android.widget.TextView
import androidx.fragment.app.DialogFragment
import com.example.superlighting.R

class CustomColorPickerDialog(
    private val onColorSelected: (Int) -> Unit
) : DialogFragment() {

    private lateinit var vGradientBoard: GradientBoardView
    private lateinit var sbHue: SeekBar
    private lateinit var sbAlpha: SeekBar
    private lateinit var vColorPreview: View
    private lateinit var tvDone: TextView

    private val hueColors = intArrayOf(
        Color.RED, Color.YELLOW, Color.GREEN, Color.CYAN,
        Color.BLUE, Color.MAGENTA, Color.RED
    )

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View? {
        dialog?.window?.apply {
            requestFeature(Window.FEATURE_NO_TITLE)
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }
        return inflater.inflate(R.layout.layout_dialog_color_picker, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        vGradientBoard = view.findViewById(R.id.vGradientBoard)
        sbHue = view.findViewById(R.id.sbHue)
        sbAlpha = view.findViewById(R.id.sbAlpha)
        vColorPreview = view.findViewById(R.id.vColorPreview)
        tvDone = view.findViewById(R.id.tvDone)

        setupHueSeekBar()
        
        vGradientBoard.onColorChanged = { updatePreview() }

        sbHue.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    val hue = progress.toFloat()
                    val hsv = FloatArray(3).apply {
                        this[0] = hue
                        this[1] = 1f
                        this[2] = 1f
                    }
                    val color = Color.HSVToColor(hsv)
                    vGradientBoard.setHue(color)
                    updatePreview()
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        sbAlpha.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                updatePreview()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        tvDone.setOnClickListener {
            onColorSelected(getCurrentSelectedColorWithAlpha())
            dismiss()
        }

        // Init
        vGradientBoard.setHue(Color.RED)
        updatePreview()
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT, 
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    private fun setupHueSeekBar() {
        sbHue.post {
            val width = sbHue.width.toFloat()
            if (width > 0) {
                val shape = RoundRectShape(FloatArray(8) { 12f }, null, null)
                val shapeDrawable = ShapeDrawable(shape)
                val shader = LinearGradient(
                    0f, 0f, width, 0f,
                    hueColors,
                    null,
                    Shader.TileMode.CLAMP
                )
                shapeDrawable.paint.shader = shader
                sbHue.progressDrawable = shapeDrawable
            }
        }
    }

    private fun getCurrentSelectedColorWithAlpha(): Int {
        val baseColor = vGradientBoard.currentColor
        val alpha = sbAlpha.progress
        return Color.argb(
            alpha,
            Color.red(baseColor),
            Color.green(baseColor),
            Color.blue(baseColor)
        )
    }

    private fun updatePreview() {
        vColorPreview.setBackgroundColor(getCurrentSelectedColorWithAlpha())
    }
}
