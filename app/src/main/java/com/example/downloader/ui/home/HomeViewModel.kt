package com.example.downloader.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.downloader.data.DownloadDao
import com.example.downloader.data.DownloadTask
import com.example.downloader.domain.Platform
import com.example.downloader.domain.PlatformDetector
import com.example.downloader.domain.UrlValidationResult
import com.example.downloader.domain.UrlValidator
import com.example.downloader.download.DownloadScheduler
import com.example.downloader.provider.MediaResponse
import com.example.downloader.provider.ProviderRegistry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed class ScrapeState {
    data object Idle : ScrapeState()
    data object Loading : ScrapeState()
    data class Error(val reason: String) : ScrapeState()
    data class Success(val title: String, val itemCount: Int) : ScrapeState()
}

class HomeViewModel(
    private val registry: ProviderRegistry,
    private val downloadScheduler: DownloadScheduler,
    downloadDao: DownloadDao
) : ViewModel() {

    private val _selectedPlatform = MutableStateFlow<Platform?>(null)
    val selectedPlatform: StateFlow<Platform?> = _selectedPlatform.asStateFlow()

    private val _url = MutableStateFlow("")
    val url: StateFlow<String> = _url.asStateFlow()

    private val _validation = MutableStateFlow<UrlValidationResult?>(null)
    val validation: StateFlow<UrlValidationResult?> = _validation.asStateFlow()

    private val _detectedPlatform = MutableStateFlow<Platform?>(null)
    val detectedPlatform: StateFlow<Platform?> = _detectedPlatform.asStateFlow()

    private val _scrapeState = MutableStateFlow<ScrapeState>(ScrapeState.Idle)
    val scrapeState: StateFlow<ScrapeState> = _scrapeState.asStateFlow()

    val recentDownloads: StateFlow<List<DownloadTask>> = downloadDao.observeAll()
        .map { tasks -> tasks.take(3) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun onPlatformSelect(platform: Platform) {
        _selectedPlatform.value = platform
    }

    fun clearPlatform() {
        _selectedPlatform.value = null
    }

    fun onUrlChange(newUrl: String) {
        _url.value = newUrl
        val result = UrlValidator.validate(newUrl)
        _validation.value = result
        _detectedPlatform.value = if (result is UrlValidationResult.Valid) {
            PlatformDetector.detect(newUrl)
        } else {
            null
        }
    }

    fun onDownloadClick() {
        if (_validation.value !is UrlValidationResult.Valid) return

        val effectivePlatform = _detectedPlatform.value ?: _selectedPlatform.value
        if (effectivePlatform == null || effectivePlatform == Platform.UNKNOWN) {
            _scrapeState.value = ScrapeState.Error("platform tidak terdeteksi")
            return
        }

        val provider = registry.forPlatform(effectivePlatform, allowFallback = false).firstOrNull()
        if (provider == null) {
            _scrapeState.value = ScrapeState.Error("platform belum tersedia")
            return
        }

        val currentUrl = _url.value
        viewModelScope.launch {
            _scrapeState.value = ScrapeState.Loading
            val result = try {
                provider.scrape(currentUrl)
            } catch (e: Exception) {
                MediaResponse.Failure(e.message ?: "unknown error")
            }

            _scrapeState.value = when (result) {
                is MediaResponse.Success -> {
                    val now = System.currentTimeMillis()
                    result.items.forEachIndexed { idx, item ->
                        val fileName = "download_${now}_$idx"
                        downloadScheduler.schedule(item.url, fileName)
                    }
                    ScrapeState.Success(result.title, result.items.size)
                }
                is MediaResponse.Failure -> ScrapeState.Error(result.reason)
            }
        }
    }
}
