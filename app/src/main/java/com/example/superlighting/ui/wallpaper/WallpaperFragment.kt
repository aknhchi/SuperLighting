package com.example.superlighting.ui.wallpaper

import android.view.LayoutInflater
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.navigation.fragment.findNavController
import com.example.superlighting.R
import com.example.superlighting.base.BaseFragment
import com.example.superlighting.databinding.FragmentWallpaperBinding
import com.example.superlighting.databinding.ItemWallpaperTabBinding
import com.example.superlighting.ui.wallpaper.adapter.WallpaperPagerAdapter
import com.example.superlighting.util.setTextColorGradient
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class WallpaperFragment : BaseFragment<FragmentWallpaperBinding>(FragmentWallpaperBinding::inflate) {

    private val tabTitles by lazy {
        listOf(
            getString(R.string.wallpaper_tab_live),
            getString(R.string.wallpaper_tab_image)
        )
    }

    override fun initView() {
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }
        binding.tvTitle.setTextColorGradient()
        setupViewPager()
    }

    override fun observeData() = Unit

    private fun setupViewPager() {
        binding.viewPagerWallpaper.apply {
            adapter = WallpaperPagerAdapter(this@WallpaperFragment)
            offscreenPageLimit = 2
        }

        TabLayoutMediator(binding.tabWallpaper, binding.viewPagerWallpaper) { tab, position ->
            val customView = ItemWallpaperTabBinding.inflate(
                LayoutInflater.from(requireContext()),
                binding.tabWallpaper,
                false
            )
            customView.tvName.text = tabTitles[position]
            tab.customView = customView.root
        }.attach()

        updateTabs(binding.tabWallpaper.selectedTabPosition)
        binding.tabWallpaper.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                updateTabs(tab.position)
            }

            override fun onTabUnselected(tab: TabLayout.Tab) {
                updateTabs(tab.position)
            }

            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
    }

    private fun updateTabs(selectedPosition: Int) {
        for (index in 0 until binding.tabWallpaper.tabCount) {
            val tab = binding.tabWallpaper.getTabAt(index) ?: continue
            val tabText = tab.customView?.findViewById<TextView>(R.id.tvName) ?: continue
            val isSelected = index == selectedPosition
            tabText.setBackgroundResource(
                if (isSelected) R.drawable.bg_category_selected else R.drawable.bg_category_unselected
            )
            tabText.setTextColor(
                ContextCompat.getColor(
                    requireContext(),
                    if (isSelected) R.color.white else R.color.neutral_200
                )
            )
        }
    }
}
