package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.LauncherUiState
import com.example.ui.LauncherViewModel
import com.example.ui.components.CoverScreenViewport
import com.example.ui.components.CustomizeSlotOverlay
import com.example.ui.components.LauncherSettingsOverlay
import com.example.ui.components.MissingAppOverlay
import com.example.ui.screens.AppDrawerScreen
import com.example.ui.screens.CoverHomeScreen
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.FlipCoverTheme
import com.example.ui.theme.IceMint
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(Color.BLACK),
        )
        setContent {
            FlipCoverTheme {
                FlipCoverLauncherRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.onHomeIntentReceived()
        }
    }
}

@Composable
private fun FlipCoverLauncherRoot(
    viewModel: LauncherViewModel,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val homeNavigationTick by viewModel.homeNavigationTick.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDefaultHomeStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        containerColor = AmoledBlack,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        when (val state = uiState) {
            LauncherUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(AmoledBlack)
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        color = IceMint,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }

            is LauncherUiState.Ready -> {
                val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
                val coroutineScope = rememberCoroutineScope()

                androidx.compose.runtime.LaunchedEffect(homeNavigationTick) {
                    if (homeNavigationTick > 0 && pagerState.currentPage != 0) {
                        pagerState.animateScrollToPage(0)
                    }
                }

                // Keep Home Launcher anchored and handle back navigation cleanly
                BackHandler(enabled = true) {
                    when {
                        state.missingAppSlot != null -> viewModel.dismissMissingAppDialog()
                        state.slotToCustomize != null -> viewModel.closeSlotCustomizer()
                        state.isSettingsOpen -> viewModel.closeSettings()
                        pagerState.currentPage != 0 -> {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(0)
                            }
                        }
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(AmoledBlack)
                        .padding(innerPadding),
                ) {
                    val isHardwareCover = maxHeight < 500.dp || (maxWidth / maxHeight) in 0.85f..1.18f

                    CoverScreenViewport(
                        coverPreviewEnabled = state.prefs.coverPreviewMode,
                        onExitPreview = { viewModel.setCoverPreviewMode(false) },
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxSize(),
                            ) { page ->
                                if (page == 0) {
                                    CoverHomeScreen(
                                        clock = state.clock,
                                        showSeconds = state.prefs.showSeconds,
                                        essentialTiles = state.essentialTiles,
                                        onTileClick = viewModel::onEssentialTileClick,
                                        onTileLongClick = viewModel::openSlotCustomizer,
                                        onOpenDrawer = {
                                            coroutineScope.launch {
                                                pagerState.animateScrollToPage(1)
                                            }
                                        },
                                        onOpenSettings = viewModel::openSettings,
                                    )
                                } else {
                                    AppDrawerScreen(
                                        apps = state.filteredApps,
                                        totalCount = state.installedApps.size,
                                        searchQuery = state.searchQuery,
                                        onSearchQueryChange = viewModel::onSearchQueryChange,
                                        onAppClick = viewModel::onAppClick,
                                        onBackHome = {
                                            coroutineScope.launch {
                                                pagerState.animateScrollToPage(0)
                                            }
                                        },
                                        onOpenSettings = viewModel::openSettings,
                                    )
                                }
                            }

                            if (state.isSettingsOpen) {
                                LauncherSettingsOverlay(
                                    prefs = state.prefs,
                                    isDefaultHome = state.isDefaultHome,
                                    showPreviewToggle = !isHardwareCover,
                                    onSetDefaultHome = viewModel::openDefaultHomeSettings,
                                    onToggle24Hour = viewModel::setUse24HourFormat,
                                    onToggleSeconds = viewModel::setShowSeconds,
                                    onToggleCoverPreview = viewModel::setCoverPreviewMode,
                                    onDismiss = viewModel::closeSettings,
                                )
                            }

                            val customSlot = state.slotToCustomize
                            if (customSlot != null) {
                                CustomizeSlotOverlay(
                                    slot = customSlot,
                                    installedApps = state.installedApps,
                                    onSelectApp = { app ->
                                        viewModel.pinAppToSlot(customSlot, app.packageName)
                                    },
                                    onResetDefault = {
                                        viewModel.resetSlotToDefault(customSlot)
                                    },
                                    onDismiss = viewModel::closeSlotCustomizer,
                                )
                            }

                            val missingSlot = state.missingAppSlot
                            if (missingSlot != null) {
                                MissingAppOverlay(
                                    slot = missingSlot,
                                    onInstall = { viewModel.installMissingApp(missingSlot) },
                                    onCustomizeSlot = { viewModel.openSlotCustomizer(missingSlot) },
                                    onDismiss = viewModel::dismissMissingAppDialog,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
