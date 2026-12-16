package com.example.downloader

import android.os.Bundle
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.work.WorkManager
import com.example.downloader.data.AppDatabase
import com.example.downloader.download.DownloadEngine
import com.example.downloader.download.WorkManagerDownloadScheduler
import com.example.downloader.provider.ProviderFactory
import com.example.downloader.ui.home.HomeScreen
import com.example.downloader.ui.home.HomeViewModel
import com.example.downloader.ui.home.HomeViewModelFactory
import com.example.downloader.ui.theme.UniversalDownloaderTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val context = applicationContext
        val registry = ProviderFactory.createDefault(context)
        val db = AppDatabase.get(context)
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: throw IllegalStateException("downloads dir unavailable")
        val engine = DownloadEngine(db.downloadDao(), dir)
        val workManager = WorkManager.getInstance(context)
        val scheduler = WorkManagerDownloadScheduler(engine, workManager)

        setContent {
            UniversalDownloaderTheme {
                val viewModel: HomeViewModel = viewModel(
                    factory = HomeViewModelFactory(registry, scheduler)
                )
                HomeScreen(viewModel)
            }
        }
    }
}
