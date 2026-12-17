package com.example.downloader.ui.downloads

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.downloader.data.DownloadTask
import kotlinx.coroutines.flow.Flow

class DownloadListViewModelFactory(
    private val tasksFlow: Flow<List<DownloadTask>>
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DownloadListViewModel::class.java)) {
            return DownloadListViewModel(tasksFlow) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
