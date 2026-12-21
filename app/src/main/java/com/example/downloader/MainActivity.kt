package com.example.downloader

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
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
import com.example.downloader.download.DownloadEngine
import com.example.downloader.download.WorkManagerDownloadScheduler
import com.example.downloader.provider.ProviderFactory
import com.example.downloader.ui.components.FloatingNavBar
import com.example.downloader.ui.components.NavTab
import com.example.downloader.ui.downloads.DownloadListScreen
import com.example.downloader.ui.downloads.DownloadListViewModel
import com.example.downloader.ui.downloads.DownloadListViewModelFactory
import com.example.downloader.ui.gallery.GalleryScreen
import com.example.downloader.ui.home.HomeScreen
import com.example.downloader.ui.home.HomeViewModel
import com.example.downloader.ui.home.HomeViewModelFactory
import com.example.downloader.ui.platforms.PlatformsScreen
import com.example.downloader.ui.settings.SettingsScreen
import com.example.downloader.ui.theme.UniversalDownloaderTheme
import dev.chrisbanes.haze.HazeState

sealed class AppScreen {
    data object Home : AppScreen()
    data object Gallery : AppScreen()
    data object Downloads : AppScreen()
    data object Settings : AppScreen()
    data object PlatformsAll : AppScreen()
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

                    BackHandler(enabled = currentScreen != AppScreen.Home) {
                        currentScreen = AppScreen.Home
                    }

                    val homeViewModel: HomeViewModel = viewModel(
                        factory = HomeViewModelFactory(
                            registry = registry,
                            downloadScheduler = scheduler,
                            downloadDao = db.downloadDao()
                        )
                    )
                    val downloadViewModel: DownloadListViewModel = viewModel(
                        factory = DownloadListViewModelFactory(db.downloadDao().observeAll())
                    )

                    Box(modifier = Modifier.fillMaxSize()) {
                        when (currentScreen) {
                            AppScreen.Home -> {
                                HomeScreen(
                                    viewModel = homeViewModel,
                                    hazeState = hazeState,
                                    onNavigateToPlatforms = { currentScreen = AppScreen.PlatformsAll },
                                    onNavigateToDownloads = { currentScreen = AppScreen.Downloads },
                                    onNavigateToSettings = { currentScreen = AppScreen.Settings }
                                )
                            }
                            AppScreen.Gallery -> {
                                GalleryScreen()
                            }
                            AppScreen.Downloads -> {
                                DownloadListScreen(
                                    viewModel = downloadViewModel,
                                    hazeState = hazeState
                                )
                            }
                            AppScreen.Settings -> {
                                SettingsScreen()
                            }
                            AppScreen.PlatformsAll -> {
                                PlatformsScreen(
                                    onBack = { currentScreen = AppScreen.Home },
                                    onPlatformSelected = { platform ->
                                        homeViewModel.onPlatformSelect(platform)
                                        currentScreen = AppScreen.Home
                                    },
                                    hazeState = hazeState
                                )
                            }
                        }

                        FloatingNavBar(
                            current = when (currentScreen) {
                                AppScreen.Home, AppScreen.PlatformsAll -> NavTab.Home
                                AppScreen.Gallery -> NavTab.Gallery
                                AppScreen.Downloads -> NavTab.Downloads
                                AppScreen.Settings -> NavTab.Settings
                            },
                            onSelect = { tab ->
                                currentScreen = when (tab) {
                                    NavTab.Home -> AppScreen.Home
                                    NavTab.Gallery -> AppScreen.Gallery
                                    NavTab.Downloads -> AppScreen.Downloads
                                    NavTab.Settings -> AppScreen.Settings
                                }
                            },
                            hazeState = hazeState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(start = 10.dp, end = 10.dp, bottom = 24.dp)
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
