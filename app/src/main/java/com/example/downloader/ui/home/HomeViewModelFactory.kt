package com.example.downloader.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.downloader.data.DownloadDao
import com.example.downloader.download.DownloadScheduler
import com.example.downloader.provider.ProviderRegistry

class HomeViewModelFactory(
    private val registry: ProviderRegistry,
    private val downloadScheduler: DownloadScheduler,
    private val downloadDao: DownloadDao
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
            return HomeViewModel(registry, downloadScheduler, downloadDao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
