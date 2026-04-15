package com.example.superlighting.ui.backgroundlibrary

import android.view.View
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.paging.LoadState
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.superlighting.base.BaseFragment
import com.example.superlighting.databinding.FragmentBackgroundLibraryBinding
import com.example.superlighting.ui.backgroundlibrary.adapter.BackgroundLibraryAdapter
import com.example.superlighting.util.setTextColorGradient
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class BackgroundLibraryFragment : BaseFragment<FragmentBackgroundLibraryBinding>(
    FragmentBackgroundLibraryBinding::inflate
) {

    private val viewModel: BackgroundLibraryViewModel by viewModels()
    private lateinit var backgroundAdapter: BackgroundLibraryAdapter

    override fun initView() {
        initAdapter()
        binding.tvAppName.setTextColorGradient()
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }

        binding.ivTop.setOnClickListener {
            binding.ivTop.visibility = View.GONE
            binding.rvTheme.smoothScrollToPosition(0)
        }

        binding.rvTheme.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)
                val layoutManager = recyclerView.layoutManager as? GridLayoutManager ?: return
                val lastVisible = layoutManager.findLastVisibleItemPosition()
                binding.ivTop.visibility = if (lastVisible >= 15) View.VISIBLE else View.GONE
            }
        })
    }

    override fun observeData() {
        collectFlowSafely(viewModel.selectedBackgroundId) { selectedId ->
            backgroundAdapter.updateSelectedBackground(selectedId)
        }

        collectFlowSafely(viewModel.events) { event ->
            if (event is BackgroundLibraryUiEvent.Close) {
                findNavController().popBackStack()
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.backgroundsPagingFlow.collectLatest(backgroundAdapter::submitData)
            }
        }
    }

    private fun initAdapter() {
        backgroundAdapter = BackgroundLibraryAdapter(viewModel::onBackgroundSelected)

        binding.rvTheme.apply {
            layoutManager = GridLayoutManager(context, 3, GridLayoutManager.VERTICAL, false)
            adapter = backgroundAdapter
        }

        backgroundAdapter.addLoadStateListener { loadState ->
            val isInitialLoading = loadState.refresh is LoadState.Loading && backgroundAdapter.itemCount == 0

            binding.lvLoading.visibility = if (isInitialLoading) View.VISIBLE else View.GONE
            binding.tvLoading.visibility = if (isInitialLoading) View.VISIBLE else View.GONE
            binding.tvWait.visibility = if (isInitialLoading) View.VISIBLE else View.GONE
            binding.rvTheme.visibility = if (isInitialLoading) View.INVISIBLE else View.VISIBLE
        }
    }
}
