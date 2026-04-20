package com.example.superlighting.ui.language

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.superlighting.base.BaseFragment
import com.example.superlighting.databinding.FragmentLanguageBinding
import com.example.superlighting.util.LanguagePrefs
import com.example.superlighting.util.setTextColorGradient
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class LanguageFragment : BaseFragment<FragmentLanguageBinding>(
    FragmentLanguageBinding::inflate
) {

    private val adapter = LanguageAdapter(::onLanguageSelected)
    private val languages = listOf(
        "Tiếng Anh" to "en",
        "Tiếng Español" to "es",
        "Tiếng Indonesia" to "id",
        "Tiếng हिन्दी" to "hi",
        "Tiếng Português" to "pt",
        "Tiếng Français" to "fr",
        "Tiếng 한국어" to "ko",
        "Tiếng 日本語" to "ja",
        "Tiếng Filipino" to "fil",
        "Tiếng Deutsch" to "de",
        "Tiếng Turkish" to "tr",
        "Tiếng ภาษาไทย" to "th"
    )

    private var appliedCode: String = "en"
    private var pendingCode: String = "en"

    override fun initView() {
        binding.btnDone.setTextColorGradient()

        appliedCode = LanguagePrefs.getLanguageCode(requireContext())
        pendingCode = appliedCode

        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }
        binding.btnDone.setOnClickListener {
            onDoneClicked()
        }

        binding.rvLanguage.layoutManager = LinearLayoutManager(requireContext())
        binding.rvLanguage.adapter = adapter
        renderLanguages()
        updateDoneState()
    }

    override fun observeData() = Unit

    private fun onLanguageSelected(item: LanguageItem) {
        if (item.code == pendingCode) return
        pendingCode = item.code
        updateDoneState()
        renderLanguages()
    }

    private fun onDoneClicked() {
        if (pendingCode != appliedCode) {
            appliedCode = pendingCode
            LanguagePrefs.saveLanguageCode(requireContext(), appliedCode)
            AppCompatDelegate.setApplicationLocales(
                LocaleListCompat.forLanguageTags(appliedCode)
            )
        }
        findNavController().popBackStack()
    }

    private fun updateDoneState() {
        binding.btnDone.alpha = if (pendingCode == appliedCode) 0.55f else 1f
    }

    private fun renderLanguages() {
        val items = languages.map { (name, code) ->
            LanguageItem(
                name = name,
                code = code,
                isSelected = code == pendingCode
            )
        }
        adapter.submitList(items)
    }
}
