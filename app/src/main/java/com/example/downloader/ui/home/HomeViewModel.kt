package com.example.downloader.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.downloader.domain.Platform
import com.example.downloader.domain.PlatformDetector
import com.example.downloader.domain.UrlValidationResult
import com.example.downloader.domain.UrlValidator
import com.example.downloader.download.DownloadScheduler
import com.example.downloader.provider.MediaResponse
import com.example.downloader.provider.ProviderRegistry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class HomeUiState {
    data object Idle : HomeUiState()
    data class UrlEntered(val url: String, val platform: Platform) : HomeUiState()
    data class InvalidUrl(val reason: String) : HomeUiState()
    data object Loading : HomeUiState()
    data class Error(val reason: String) : HomeUiState()
    data class Success(val title: String, val itemCount: Int) : HomeUiState()
}

class HomeViewModel(
    private val registry: ProviderRegistry,
    private val downloadScheduler: DownloadScheduler
) : ViewModel() {

    private val _url = MutableStateFlow("")
    val url: StateFlow<String> = _url.asStateFlow()

    private val _validation = MutableStateFlow<UrlValidationResult?>(null)
    val validation: StateFlow<UrlValidationResult?> = _validation.asStateFlow()

    private val _state = MutableStateFlow<HomeUiState>(HomeUiState.Idle)
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private val _selectedPlatform = MutableStateFlow<Platform?>(null)
    val selectedPlatform: StateFlow<Platform?> = _selectedPlatform.asStateFlow()

    fun onPlatformSelect(platform: Platform) {
        _selectedPlatform.value = platform
    }

    fun onUrlChange(newUrl: String) {
        _url.value = newUrl
        val result = UrlValidator.validate(newUrl)
        _validation.value = result
        _state.value = when {
            newUrl.isBlank() -> HomeUiState.Idle
            result is UrlValidationResult.Valid -> {
                val platform = PlatformDetector.detect(newUrl)
                if (_selectedPlatform.value == null || _selectedPlatform.value == Platform.UNKNOWN) {
                    _selectedPlatform.value = platform
                }
                HomeUiState.UrlEntered(newUrl, platform)
            }
            result is UrlValidationResult.Invalid -> HomeUiState.InvalidUrl(result.reason)
            else -> HomeUiState.Idle
        }
    }

    fun onDownloadClick() {
        val currentState = _state.value
        if (currentState !is HomeUiState.UrlEntered) return
        val platform = _selectedPlatform.value?.takeIf { it != Platform.UNKNOWN } ?: currentState.platform
        if (platform == Platform.UNKNOWN) {
            _state.value = HomeUiState.Error("platform not supported")
            return
        }

        viewModelScope.launch {
            _state.value = HomeUiState.Loading
            val providers = registry.forPlatform(platform, allowFallback = false)
            val provider = providers.firstOrNull()
            if (provider == null) {
                _state.value = HomeUiState.Error("no provider for $platform")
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
                    HomeUiState.Success(result.title, result.items.size)
                }
                is MediaResponse.Failure -> HomeUiState.Error(result.reason)
            }
        }
    }
}

class HomeViewModelFactory(
    private val registry: ProviderRegistry,
    private val downloadScheduler: DownloadScheduler
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
            return HomeViewModel(registry, downloadScheduler) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
