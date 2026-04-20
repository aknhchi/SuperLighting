package com.example.superlighting.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.navigation.fragment.findNavController
import com.example.superlighting.R
import com.example.superlighting.base.BaseFragment
import com.example.superlighting.databinding.FragmentSettingsBinding
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class SettingsFragment : BaseFragment<FragmentSettingsBinding>(
    FragmentSettingsBinding::inflate
) {

    override fun initView() {
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }

        binding.rowLanguage.setOnClickListener {
            safeNav(R.id.action_settings_to_language)
        }

        binding.rowPrivacy.setOnClickListener {
            runCatching {
                val policyUri = Uri.parse("https://sites.google.com/view/tool-mobile-app/Policy/edge-lighting-edge-border")
                val browserIntent = Intent(Intent.ACTION_VIEW, policyUri)
                startActivity(browserIntent)
            }
        }
        try {
            val pInfo = requireContext().packageManager.getPackageInfo(requireContext().packageName, 0)
            val version = pInfo.versionName
            binding.tvVersionContent.text = "v$version"
        } catch (e: Exception) {
            binding.tvVersionContent.text = "v1.0.0"
        }
    }

    override fun observeData() = Unit
}
