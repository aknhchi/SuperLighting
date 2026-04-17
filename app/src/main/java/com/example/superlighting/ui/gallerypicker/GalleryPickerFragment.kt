package com.example.superlighting.ui.gallerypicker

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import com.example.superlighting.R
import com.example.superlighting.base.BaseFragment
import com.example.superlighting.databinding.FragmentGalleryPickerBinding
import com.example.superlighting.ui.gallerypicker.adapter.GalleryPickerAdapter
import com.example.superlighting.util.setTextColorGradient
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class GalleryPickerFragment : BaseFragment<FragmentGalleryPickerBinding>(
    FragmentGalleryPickerBinding::inflate
) {

    private val viewModel: GalleryPickerViewModel by viewModels()
    private lateinit var adapter: GalleryPickerAdapter

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.fetchImages()
        } else {
            Toast.makeText(requireContext(), R.string.permission_denied, Toast.LENGTH_SHORT).show()
            binding.rvPhotos.visibility = View.GONE
            binding.llEmptyPhotos.visibility = View.VISIBLE
        }
    }

    override fun initView() {
        binding.ivBack.setOnClickListener {
            findNavController().popBackStack()
        }
        binding.tvCategoryName.setTextColorGradient()

        adapter = GalleryPickerAdapter(viewModel::onImageSelected)
        binding.rvPhotos.layoutManager = GridLayoutManager(requireContext(), 3)
        binding.rvPhotos.adapter = adapter

        requestStoragePermission()
    }

    override fun observeData() {
        collectFlowSafely(viewModel.images) { images ->
            adapter.updateData(images)
            if (images.isEmpty() && !viewModel.isLoading.value) {
                binding.rvPhotos.visibility = View.GONE
                binding.llEmptyPhotos.visibility = View.VISIBLE
            } else {
                binding.rvPhotos.visibility = View.VISIBLE
                binding.llEmptyPhotos.visibility = View.GONE
            }
        }

        collectFlowSafely(viewModel.isLoading) { isLoading ->
            binding.pbLoading.visibility = if (isLoading) View.VISIBLE else View.GONE
        }

        collectFlowSafely(viewModel.events) { event ->
            if (event is GalleryPickerUiEvent.Close) {
                findNavController().popBackStack()
            }
        }
    }

    private fun requestStoragePermission() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        if (ContextCompat.checkSelfPermission(requireContext(), permission) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            viewModel.fetchImages()
            return
        }

        permissionLauncher.launch(permission)
    }
}
