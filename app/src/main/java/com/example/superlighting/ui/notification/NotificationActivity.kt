package com.example.superlighting.ui.notification

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.example.superlighting.R
import com.example.superlighting.databinding.ActivityNotificationBinding
import com.example.superlighting.domain.repository.EdgeConfigRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class NotificationActivity : AppCompatActivity() {

    @Inject
    lateinit var edgeConfigRepository: EdgeConfigRepository

    private lateinit var binding: ActivityNotificationBinding
    private var dismissJob: Job? = null
    private var dismissDurationMs: Long = 10_000L
    private var hideNotificationContent: Boolean = false
    private var currentItem: NotificationDisplayItem? = null

    companion object {
        fun start(context: Context) {
            val intent = Intent(context, NotificationActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION
                )
            }
            context.startActivity(intent)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureWindowForLockScreen()

        binding = ActivityNotificationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.root.setOnClickListener { finish() }
        binding.currentNotificationCard.root.setOnClickListener { finish() }

        observeConfig()
        observeCurrentNotification()
        restartDismissTimer()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        restartDismissTimer()
    }

    override fun onDestroy() {
        dismissJob?.cancel()
        super.onDestroy()
    }

    private fun configureWindowForLockScreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.attributes = window.attributes.apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        @Suppress("DEPRECATION")
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY

        ViewCompat.requestApplyInsets(window.decorView)
    }

    private fun observeConfig() {
        lifecycleScope.launch {
            edgeConfigRepository.getEdgeConfig().collect { config ->
                if (!config.isNotificationEnabled) {
                    finish()
                    return@collect
                }
                hideNotificationContent = config.notificationHideContent
                dismissDurationMs = (config.notificationDisplayDurationSec * 1000L)
                    .coerceAtLeast(1_000L)
                renderNotificationCard()
                restartDismissTimer()
            }
        }
    }

    private fun observeCurrentNotification() {
        lifecycleScope.launch {
            NotificationDisplayStore.currentItem.collect { item ->
                if (item == null) {
                    finish()
                    return@collect
                }
                currentItem = item
                renderNotificationCard()
            }
        }
    }

    private fun restartDismissTimer() {
        dismissJob?.cancel()
        dismissJob = lifecycleScope.launch {
            delay(dismissDurationMs)
            finish()
        }
    }

    private fun renderNotificationCard() {
        val item = currentItem ?: return
        if (hideNotificationContent) {
            binding.currentNotificationCard.tvAppName.text = item.appName
            binding.currentNotificationCard.tvNotificationCount.text =
                getString(R.string.display_settings_hidden_content)
        } else {
            binding.currentNotificationCard.tvAppName.text = item.title
            binding.currentNotificationCard.tvNotificationCount.text = item.text
        }
        binding.currentNotificationCard.ivAppIcon.setImageBitmap(item.iconBitmap)
        if (item.iconBitmap == null) {
            binding.currentNotificationCard.ivAppIcon.setImageDrawable(
                ContextCompat.getDrawable(this@NotificationActivity, R.mipmap.ic_launcher)
            )
        }
        binding.tvAppLabel.text = item.appName
        binding.tvAppLabel.visibility = View.VISIBLE
    }
}
