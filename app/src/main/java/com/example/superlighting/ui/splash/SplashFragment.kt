package com.example.superlighting.ui.splash

import androidx.lifecycle.lifecycleScope
import coil3.load
import com.example.superlighting.R
import com.example.superlighting.base.BaseFragment
import com.example.superlighting.databinding.FragmentSplashBinding
import com.example.superlighting.util.setTextColorGradient
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@AndroidEntryPoint
class SplashFragment : BaseFragment<FragmentSplashBinding>(
    FragmentSplashBinding::inflate
) {

    private var navigateJob: Job? = null

    override fun initView() {
        binding.imgBg.load(R.drawable.ic_spash)
        binding.tvSplashTitle.setTextColorGradient()
        navigateJob?.cancel()
        navigateJob = viewLifecycleOwner.lifecycleScope.launch {
            delay(1000L)
            safeNav(R.id.action_splash_to_home)
        }
    }

    override fun observeData() = Unit

    override fun onDestroyView() {
        navigateJob?.cancel()
        navigateJob = null
        super.onDestroyView()
    }
}
