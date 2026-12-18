package com.example.downloader

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.work.WorkManager
import com.example.downloader.data.AppDatabase
import com.example.downloader.domain.Platform
import com.example.downloader.download.DownloadEngine
import com.example.downloader.download.WorkManagerDownloadScheduler
import com.example.downloader.provider.ProviderFactory
import com.example.downloader.ui.components.FloatingNavBar
import com.example.downloader.ui.components.NavTab
import com.example.downloader.ui.downloads.DownloadListScreen
import com.example.downloader.ui.downloads.DownloadListViewModel
import com.example.downloader.ui.downloads.DownloadListViewModelFactory
import com.example.downloader.ui.home.HomeScreen
import com.example.downloader.ui.platform.PlatformScreen
import com.example.downloader.ui.platform.PlatformViewModel
import com.example.downloader.ui.platform.PlatformViewModelFactory
import com.example.downloader.ui.theme.UniversalDownloaderTheme
import dev.chrisbanes.haze.HazeState

sealed class AppScreen {
    data object Home : AppScreen()
    data class PlatformDetail(val platform: Platform) : AppScreen()
    data object Downloads : AppScreen()
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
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
                    PermissionRequestEffect()

                    val hazeState = remember { HazeState() }
                    var currentScreen by remember { mutableStateOf<AppScreen>(AppScreen.Home) }

                    Box(modifier = Modifier.fillMaxSize()) {
                        when (val screen = currentScreen) {
                            AppScreen.Home -> {
                                HomeScreen(
                                    hazeState = hazeState,
                                    onPlatformSelected = { platform ->
                                        currentScreen = AppScreen.PlatformDetail(platform)
                                    }
                                )
                            }
                            is AppScreen.PlatformDetail -> {
                                val vm: PlatformViewModel = viewModel(
                                    key = "platform_${screen.platform.name}",
                                    factory = PlatformViewModelFactory(
                                        screen.platform, registry, scheduler
                                    )
                                )
                                PlatformScreen(
                                    platform = screen.platform,
                                    viewModel = vm,
                                    hazeState = hazeState,
                                    onBack = { currentScreen = AppScreen.Home }
                                )
                            }
                            AppScreen.Downloads -> {
                                val downloadViewModel: DownloadListViewModel = viewModel(
                                    factory = DownloadListViewModelFactory(db.downloadDao().observeAll())
                                )
                                DownloadListScreen(
                                    viewModel = downloadViewModel,
                                    hazeState = hazeState
                                )
                            }
                        }

                        FloatingNavBar(
                            current = when (currentScreen) {
                                AppScreen.Home -> NavTab.Home
                                AppScreen.Downloads -> NavTab.Downloads
                                else -> NavTab.Home
                            },
                            onSelect = { tab ->
                                currentScreen = when (tab) {
                                    NavTab.Home -> AppScreen.Home
                                    NavTab.Downloads -> AppScreen.Downloads
                                }
                            },
                            hazeState = hazeState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 24.dp)
                        )
                    }
                }
            }
        } catch (t: Throwable) {
            android.util.Log.e("MainActivity", "Startup crash", t)
            finish()
        }
    }

    @Composable
    private fun PermissionRequestEffect() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

        val launcher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { }

        LaunchedEffect(Unit) {
            val granted = ContextCompat.checkSelfPermission(
                this@MainActivity,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
