package com.example.superlighting.base

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.IdRes
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavDirections
import androidx.navigation.fragment.findNavController
import androidx.viewbinding.ViewBinding
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import timber.log.Timber

typealias Inflate<T> = (LayoutInflater, ViewGroup?, Boolean) -> T

abstract class BaseFragment<VB : ViewBinding>(
    private val inflate: Inflate<VB>
) : Fragment() {

    private var _binding: VB? = null
    protected val binding: VB
        get() = _binding ?: throw IllegalStateException(
            "ViewBinding is null. Access binding only between onCreateView and onDestroyView."
        )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = inflate.invoke(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initView()
        observeData()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    /** Khởi tạo view, setup adapter, click listeners */
    abstract fun initView()

    /** Subscribe data từ ViewModel thông qua Flow */
    abstract fun observeData()

    /**
     * Điều hướng an toàn bằng NavDirections — có try-catch chống crash khi spam click
     */
    protected fun safeNav(directions: NavDirections) {
        try {
            val navController = findNavController()
            navController.currentDestination?.let {
                navController.navigate(directions)
            }
        } catch (e: Exception) {
            Timber.e(e, "Navigation failed for directions: $directions")
        }
    }

    /**
     * Điều hướng an toàn bằng action ID + bundle
     */
    protected fun safeNav(@IdRes actionId: Int, bundle: Bundle? = null) {
        try {
            val navController = findNavController()
            navController.currentDestination?.let {
                navController.navigate(actionId, bundle)
            }
        } catch (e: Exception) {
            Timber.e(e, "Navigation failed for actionId: $actionId")
        }
    }

    /**
     * Thu thập Flow an toàn với lifecycle — tránh leak khi fragment ở background.
     * Sử dụng: collectFlowSafely(viewModel.stateFlow) { state -> updateUI(state) }
     */
    protected fun <T> collectFlowSafely(flow: Flow<T>, collector: suspend (T) -> Unit) {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                flow.collect { value ->
                    collector(value)
                }
            }
        }
    }
}
