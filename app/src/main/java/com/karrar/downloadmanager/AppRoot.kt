package com.karrar.downloadmanager

import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karrar.downloadmanager.core.designsystem.OfflineBanner
import com.karrar.downloadmanager.core.designsystem.rememberLayoutPane
import com.karrar.downloadmanager.core.designsystem.capsContentWidth
import com.karrar.downloadmanager.core.designsystem.usesRail
import com.karrar.downloadmanager.core.network.NetworkMonitor
import com.karrar.downloadmanager.feature.download.DownloadsScreen
import com.karrar.downloadmanager.feature.home.HomeScreen
import com.karrar.downloadmanager.feature.library.LibraryScreen
import com.karrar.downloadmanager.feature.player.PlayerScreen
import com.karrar.downloadmanager.feature.settings.SettingsScreen
import com.karrar.downloadmanager.platform.adapters.EngineAndSitesDialog
import kotlinx.coroutines.launch

internal data class NavTarget(val route: Route, val icon: ImageVector, val label: Int)

/**
 * The four primary destinations, in visual order. Kept as a plain list so a
 * unit test can prove that no destination silently disappears from the shell.
 */
internal val MAIN_NAV_TARGETS: List<NavTarget> = listOf(
    NavTarget(Route.HOME, Icons.Filled.Home, R.string.nav_home),
    NavTarget(Route.DOWNLOADS, Icons.Filled.Download, R.string.nav_downloads),
    NavTarget(Route.LIBRARY, Icons.Filled.VideoLibrary, R.string.nav_library),
    NavTarget(Route.SETTINGS, Icons.Filled.Settings, R.string.nav_settings),
)

@Composable
fun AppRoot(
    container: AppContainer,
    modifier: Modifier = Modifier,
    onRequestNotifications: () -> Unit,
) {
    val route by container.mainViewModel.route.collectAsState()
    val network by container.networkMonitor.status.collectAsState(
        NetworkMonitor.Status(online = true, onWifi = true, onMetered = false)
    )
    val showPlatforms by container.mainViewModel.showPlatforms.collectAsState()

    BackHandler { container.mainViewModel.onBack() }

    val targets = MAIN_NAV_TARGETS

    // Official Material 3 Adaptive window size class (adaptive 1.3.0 V2 API).
    // No BoxWithConstraints: window size comes from the activity window, so it is
    // available before the first composition and survives configuration changes.
    val pane = rememberLayoutPane()
    val usesRail = pane.usesRail

    Box(modifier = modifier.fillMaxSize()) {
    Row(modifier = Modifier.fillMaxSize()) {
        if (usesRail) {
            NavigationRailColumn(targets, route, container.mainViewModel)
            Spacer(Modifier.width(8.dp))
        }
        Scaffold(
            modifier = Modifier.weight(1f),
            containerColor = Color.Transparent,
            bottomBar = {
                if (!usesRail) CompactNavigationBar(targets, route, container.mainViewModel)
            }
        ) { padding ->
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = if (pane.capsContentWidth) {
                        Modifier.widthIn(max = 1100.dp).fillMaxSize()
                    } else {
                        Modifier.fillMaxSize()
                    }
                ) {
                    if (!network.online) OfflineBanner(Modifier.fillMaxWidth())
                    when (route) {
                        Route.HOME -> HomeScreen(
                            viewModel = container.homeViewModel,
                            onShowPlatforms = { container.mainViewModel.setShowPlatforms(true) },
                            onOpenBrowser = { container.mainViewModel.navigate(Route.BROWSER) },
                        )
                        Route.DOWNLOADS -> DownloadsScreen(
                            viewModel = container.downloadsViewModel,
                            onRequestNotifications = onRequestNotifications,
                        )
                        Route.LIBRARY -> LibraryScreen(
                            viewModel = container.libraryViewModel,
                            onOpen = { container.mainViewModel.play(it) },
                        )
                        Route.PLAYER -> PlayerScreen(
                            item = container.mainViewModel.selected.collectAsState().value,
                            onBack = { container.mainViewModel.onBack() },
                        )
                        Route.SETTINGS -> SettingsScreen(viewModel = container.settingsViewModel)
                        Route.BROWSER -> com.karrar.downloadmanager.feature.browser.BrowserScreen(
                            startUrl = "",
                            onHome = { container.mainViewModel.navigate(Route.HOME) },
                            onDownloadCurrentUrl = { url ->
                                container.mainViewModel.navigate(Route.HOME)
                                container.homeViewModel.onInput(url)
                                container.homeViewModel.analyze()
                            },
                        )
                    }
                }
            }
        }
    }

    if (showPlatforms) {
        EngineAndSitesDialog(
            engine = container.ytDlpAdapter,
            capabilities = container.registry.capabilities(),
            onDismiss = { container.mainViewModel.setShowPlatforms(false) },
        )
    }

    // Draw a translucent scrim under the status bar so icons stay legible while
    // content scrolls beneath it; height tracks the real status-bar inset.
    StatusBarProtection(color = MaterialTheme.colorScheme.surfaceContainer)
    } // Box
}

/** Translucent top scrim for edge-to-edge; drawn after content. */
@Composable
private fun StatusBarProtection(
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
) {
    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .height(
                with(LocalDensity.current) {
                    (WindowInsets.statusBars.getTop(this) * 1.2f).toDp()
                }
            )
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        color.copy(alpha = 1f),
                        color.copy(alpha = 0.8f),
                        Color.Transparent,
                    )
                )
            )
    )
}

@Composable
private fun CompactNavigationBar(
    targets: List<NavTarget>,
    current: Route,
    main: MainViewModel,
) {
    // Deliberately the stable Material 3 NavigationBar instead of the
    // expressive ShortNavigationBar: the short variant collapsed three of the
    // four destinations on the reported device (only "Home" was drawn), which
    // made the app look like it had a single screen. NavigationBar always
    // renders every item with a permanent label. The expressive look comes
    // from the rounded detachable container and the pill indicator.
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 3.dp,
        shadowElevation = 8.dp,
    ) {
        NavigationBar(
            modifier = Modifier.fillMaxWidth().testTag("bottom_navigation"),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            windowInsets = WindowInsets(0, 0, 0, 0),
        ) {
            targets.forEach { target ->
                val selected = current == target.route
                NavigationBarItem(
                    selected = selected,
                    onClick = { main.navigate(target.route) },
                    icon = { Icon(target.icon, contentDescription = null) },
                    label = {
                        Text(
                            text = stringResource(target.label),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    alwaysShowLabel = true,
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = MaterialTheme.colorScheme.primary,
                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier.testTag("nav_${target.route.name.lowercase()}"),
                )
            }
        }
    }
}

@Composable
private fun NavigationRailColumn(targets: List<NavTarget>, current: Route, main: MainViewModel) {
    // Material 3 Expressive wide navigation rail: starts expanded on large windows
    // and can be collapsed from its header.
    val railState = rememberWideNavigationRailState(WideNavigationRailValue.Expanded)
    val railExpanded = railState.targetValue == WideNavigationRailValue.Expanded
    val scope = rememberCoroutineScope()
    WideNavigationRail(
        modifier = Modifier.fillMaxHeight(),
        state = railState,
        header = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            ) {
                IconButton(onClick = { scope.launch { railState.toggle() } }) {
                    Icon(
                        Icons.Filled.Menu,
                        contentDescription = stringResource(R.string.nav_menu),
                    )
                }
                if (railExpanded) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
    ) {
        targets.forEach { target ->
            WideNavigationRailItem(
                selected = current == target.route,
                onClick = { main.navigate(target.route) },
                icon = { Icon(target.icon, contentDescription = null) },
                label = { Text(stringResource(target.label), maxLines = 1) },
                railExpanded = railExpanded,
            )
        }
    }
}
