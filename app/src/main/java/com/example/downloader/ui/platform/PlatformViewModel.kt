package com.example.downloader.ui.platform

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.downloader.domain.Platform
import com.example.downloader.domain.UrlValidationResult
import com.example.downloader.domain.UrlValidator
import com.example.downloader.download.DownloadScheduler
import com.example.downloader.provider.MediaResponse
import com.example.downloader.provider.ProviderRegistry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class PlatformUiState {
    data object Idle : PlatformUiState()
    data class UrlEntered(val url: String) : PlatformUiState()
    data class InvalidUrl(val reason: String) : PlatformUiState()
    data object Loading : PlatformUiState()
    data class Error(val reason: String) : PlatformUiState()
    data class Success(val title: String, val itemCount: Int) : PlatformUiState()
}

class PlatformViewModel(
    private val platform: Platform,
    private val registry: ProviderRegistry,
    private val downloadScheduler: DownloadScheduler
) : ViewModel() {

    private val _url = MutableStateFlow("")
    val url: StateFlow<String> = _url.asStateFlow()

    private val _validation = MutableStateFlow<UrlValidationResult?>(null)
    val validation: StateFlow<UrlValidationResult?> = _validation.asStateFlow()

    private val _state = MutableStateFlow<PlatformUiState>(PlatformUiState.Idle)
    val state: StateFlow<PlatformUiState> = _state.asStateFlow()

    fun onUrlChange(newUrl: String) {
        _url.value = newUrl
        val result = UrlValidator.validate(newUrl)
        _validation.value = result
        _state.value = when {
            newUrl.isBlank() -> PlatformUiState.Idle
            result is UrlValidationResult.Valid -> PlatformUiState.UrlEntered(newUrl)
            result is UrlValidationResult.Invalid -> PlatformUiState.InvalidUrl(result.reason)
            else -> PlatformUiState.Idle
        }
    }

    fun onDownloadClick() {
        val currentState = _state.value
        if (currentState !is PlatformUiState.UrlEntered) return

        viewModelScope.launch {
            _state.value = PlatformUiState.Loading
            val providers = registry.forPlatform(platform, allowFallback = false)
            val provider = providers.firstOrNull()
            if (provider == null) {
                _state.value = PlatformUiState.Error("no provider for $platform")
                return@launch
            }
            val result = try {
                provider.scrape(currentState.url)
            } catch (e: Exception) {
                MediaResponse.Failure(e.message ?: "unexpected error")
            }
            _state.value = when (result) {
                is MediaResponse.Success -> {
                    val now = System.currentTimeMillis()
                    result.items.forEachIndexed { idx, item ->
                        val fileName = "download_${now}_$idx"
                        downloadScheduler.schedule(item.url, fileName)
                    }
                    PlatformUiState.Success(result.title, result.items.size)
                }
                is MediaResponse.Failure -> PlatformUiState.Error(result.reason)
            }
        }
    }
}

class PlatformViewModelFactory(
    private val platform: Platform,
    private val registry: ProviderRegistry,
    private val downloadScheduler: DownloadScheduler
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PlatformViewModel::class.java)) {
            return PlatformViewModel(platform, registry, downloadScheduler) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
