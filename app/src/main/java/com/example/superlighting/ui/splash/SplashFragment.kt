package com.example.superlighting.ui.splash

import androidx.lifecycle.lifecycleScope
import coil3.load
import com.example.superlighting.R
import com.example.superlighting.base.BaseFragment
import com.example.superlighting.databinding.FragmentSplashBinding
import com.example.superlighting.util.setTextColorGradient
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@AndroidEntryPoint
class SplashFragment : BaseFragment<FragmentSplashBinding>(
    FragmentSplashBinding::inflate
) {

    private var navigateJob: Job? = null
    private var interstitialAd: InterstitialAd? = null
    private var hasNavigated = false
    private var isAdShowing = false

    override fun initView() {
        binding.imgBg.load(R.drawable.ic_spash)
        binding.tvSplashTitle.setTextColorGradient()
        startSplashInterstitialFlow()
    }

    override fun observeData() = Unit

    private fun startSplashInterstitialFlow() {
        hasNavigated = false
        isAdShowing = false
        interstitialAd = null

        MobileAds.initialize(requireContext())

        navigateJob?.cancel()
        navigateJob = viewLifecycleOwner.lifecycleScope.launch {
            delay(SPLASH_INTER_TIMEOUT_MS)
            if (!isAdShowing) {
                navigateToHome()
            }
        }

        loadSplashInterstitial()
    }

    private fun loadSplashInterstitial() {
        val appContext = context ?: run {
            navigateToHome()
            return
        }

        val adRequest = AdRequest.Builder().build()
        InterstitialAd.load(
            appContext,
            SPLASH_INTER_AD_UNIT_ID,
            adRequest,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    if (!isAdded || hasNavigated) return
                    interstitialAd = ad
                    showSplashInterstitial()
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    interstitialAd = null
                    navigateToHome()
                }
            }
        )
    }

    private fun showSplashInterstitial() {
        val ad = interstitialAd ?: return
        if (!isAdded || hasNavigated) return

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                isAdShowing = true
            }

            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                isAdShowing = false
                navigateToHome()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                interstitialAd = null
                isAdShowing = false
                navigateToHome()
            }
        }
        ad.show(requireActivity())
    }

    private fun navigateToHome() {
        if (hasNavigated || !isAdded) return
        hasNavigated = true
        navigateJob?.cancel()
        safeNav(R.id.action_splash_to_home)
    }

    override fun onDestroyView() {
        navigateJob?.cancel()
        navigateJob = null
        interstitialAd?.fullScreenContentCallback = null
        interstitialAd = null
        super.onDestroyView()
    }

    companion object {
        private const val SPLASH_INTER_AD_UNIT_ID = "ca-app-pub-9084327244941949/6445292642"
        private const val SPLASH_INTER_TIMEOUT_MS = 16_000L
    }
}
