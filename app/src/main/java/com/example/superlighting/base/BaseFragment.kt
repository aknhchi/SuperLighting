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
import androidx.navigation.navOptions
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

    /** Initialize view, adapters, click listeners. */
    abstract fun initView()

    /** Subscribe data from ViewModel through Flow. */
    abstract fun observeData()

    /** Safe navigate with NavDirections to avoid crash on rapid taps. */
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

    /** Safe navigate with action ID + optional bundle. */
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
     * Return to destination if it still exists in back stack.
     * If it does not exist, navigate directly to that destination as fallback.
     */
    protected fun safeReturnTo(
        @IdRes destinationId: Int,
        @IdRes fallbackPopUpToId: Int? = null,
        inclusiveFallbackPopUpTo: Boolean = true,
        bundle: Bundle? = null
    ) {
        try {
            val navController = findNavController()
            if (navController.popBackStack(destinationId, false)) return

            navController.navigate(
                destinationId,
                bundle,
                navOptions {
                    launchSingleTop = true
                    fallbackPopUpToId?.let { popUpToId ->
                        popUpTo(popUpToId) {
                            inclusive = inclusiveFallbackPopUpTo
                        }
                    }
                }
            )
        } catch (e: Exception) {
            Timber.e(e, "safeReturnTo failed for destinationId: $destinationId")
        }
    }

    /**
     * Collect Flow safely with lifecycle to avoid background leaks.
     * Usage: collectFlowSafely(viewModel.stateFlow) { state -> updateUI(state) }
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
