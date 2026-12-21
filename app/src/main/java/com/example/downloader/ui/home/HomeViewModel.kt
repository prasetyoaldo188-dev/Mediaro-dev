package com.example.downloader.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.downloader.data.DownloadDao
import com.example.downloader.data.DownloadTask
import com.example.downloader.domain.Platform
import com.example.downloader.domain.PlatformDetector
import com.example.downloader.domain.SupportedPlatforms
import com.example.downloader.domain.UrlValidationResult
import com.example.downloader.domain.UrlValidator
import com.example.downloader.download.DownloadScheduler
import com.example.downloader.provider.MediaResponse
import com.example.downloader.provider.Provider
import com.example.downloader.provider.ProviderRegistry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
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

private fun platformLabel(platform: Platform): String = when (platform) {
    Platform.TIKTOK -> "TikTok"
    Platform.INSTAGRAM -> "Instagram"
    Platform.YOUTUBE -> "YouTube"
    Platform.FACEBOOK -> "Facebook"
    Platform.TWITTER -> "X / Twitter"
    Platform.PINTEREST -> "Pinterest"
    Platform.REDDIT -> "Reddit"
    Platform.SOUNDCLOUD -> "SoundCloud"
    Platform.SPOTIFY -> "Spotify"
    Platform.UNKNOWN -> "tidak dikenal"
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

    private var scrapeJob: Job? = null

    val recentDownloads: StateFlow<List<DownloadTask>> = downloadDao.observeAll()
        .map { tasks -> tasks.take(3) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun onPlatformSelect(platform: Platform) {
        _selectedPlatform.value = platform
        resetScrape()
    }

    fun clearPlatform() {
        _selectedPlatform.value = null
        resetScrape()
    }

    fun onUrlChange(newUrl: String) {
        if (newUrl != _url.value) {
            resetScrape()
        }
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

        val selected = _selectedPlatform.value
        val detected = _detectedPlatform.value

        if (selected != null && detected != null &&
            detected != Platform.UNKNOWN && detected != selected
        ) {
            _scrapeState.value = ScrapeState.Error(
                "URL ini dari ${platformLabel(detected)}, bukan ${platformLabel(selected)}. " +
                    "Hapus pilihan platform atau ganti URL."
            )
            return
        }

        val effectivePlatform = when {
            selected != null && (detected == selected || detected == null ||
                detected == Platform.UNKNOWN) -> selected
            selected == null && detected != null && detected != Platform.UNKNOWN -> detected
            else -> {
                _scrapeState.value = ScrapeState.Error(
                    "Platform tidak terdeteksi. Pilih platform atau gunakan URL yang didukung."
                )
                return
            }
        }

        if (!SupportedPlatforms.isSupported(effectivePlatform)) {
            _scrapeState.value = ScrapeState.Error(
                "Platform ${platformLabel(effectivePlatform)} belum tersedia. Saat ini hanya Reddit."
            )
            return
        }

        val provider = registry.forPlatform(effectivePlatform, allowFallback = false).firstOrNull()
        if (provider == null) {
            _scrapeState.value = ScrapeState.Error("platform belum tersedia")
            return
        }

        startScrape(provider)
    }

    private fun resetScrape() {
        scrapeJob?.cancel()
        scrapeJob = null
        _scrapeState.value = ScrapeState.Idle
    }

    private fun startScrape(provider: Provider) {
        val currentUrl = _url.value
        scrapeJob?.cancel()
        scrapeJob = viewModelScope.launch {
            _scrapeState.value = ScrapeState.Loading
            val result = try {
                provider.scrape(currentUrl)
            } catch (e: CancellationException) {
                throw e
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
