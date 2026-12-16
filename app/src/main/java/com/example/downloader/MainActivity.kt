package com.example.downloader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.downloader.provider.ProviderFactory
import com.example.downloader.ui.home.HomeScreen
import com.example.downloader.ui.home.HomeViewModel
import com.example.downloader.ui.home.HomeViewModelFactory
import com.example.downloader.ui.theme.UniversalDownloaderTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val registry = ProviderFactory.createDefault(applicationContext)
        setContent {
            UniversalDownloaderTheme {
                val viewModel: HomeViewModel = viewModel(
                    factory = HomeViewModelFactory(registry)
                )
                HomeScreen(viewModel)
            }
        }
    }
}
