package com.example.superlighting.ui.wallpaper.adapter

import androidx.fragment.app.Fragment
import com.example.superlighting.ui.wallpaper.model.WallpaperTabType
import com.example.superlighting.ui.wallpaper.WallpaperListFragment
import androidx.viewpager2.adapter.FragmentStateAdapter

class WallpaperPagerAdapter(
    fragment: Fragment
) : FragmentStateAdapter(fragment) {

    override fun getItemCount(): Int = 2

    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> WallpaperListFragment.newInstance(WallpaperTabType.LIVE)
            else -> WallpaperListFragment.newInstance(WallpaperTabType.IMAGE)
        }
    }
}
