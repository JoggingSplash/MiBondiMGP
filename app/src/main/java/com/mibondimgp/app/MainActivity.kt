package com.mibondimgp.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AltRoute
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mibondimgp.app.core.AppConstants
import com.mibondimgp.app.ui.components.CloudflareWebViewDialog
import com.mibondimgp.app.ui.screens.ArrivalsScreen
import com.mibondimgp.app.ui.screens.ConnectionScreen
import com.mibondimgp.app.ui.screens.RoutesScreen
import com.mibondimgp.app.ui.screens.StarScreen
import com.mibondimgp.app.ui.screens.StopsScreen
import com.mibondimgp.app.ui.theme.MgpColors
import com.mibondimgp.app.ui.theme.MiBondiMGPTheme
import com.mibondimgp.app.ui.viewmodel.MiBondiViewModel

// Enum de navegacion en la app
enum class AppSection(val label: String, val icon: ImageVector) {
    ARRIBOS(AppConstants.Sections.ARRIVALS, Icons.Default.DirectionsBus),
    PARADAS(AppConstants.Sections.STOPS, Icons.Default.Place),
    RECORRIDOS(AppConstants.Sections.ROUTES, Icons.Default.AltRoute), //TODO: AltRoute es depreciado, AutoMirrored cambia values
    CONEXION(AppConstants.Sections.CONNECTION, Icons.Default.Hub),
    FAVORITOS(AppConstants.Sections.FAVORITES, Icons.Default.Star)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as MiBondiApp
        setContent {
            MiBondiMGPTheme {
                val vm: MiBondiViewModel = viewModel(
                    factory = MiBondiViewModel.Factory(app.repository)
                )
                MiBondiRootScreen(viewModel = vm)
            }
        }
    }
}

@Composable
private fun MiBondiRootScreen(viewModel: MiBondiViewModel) {
    val state by viewModel.uiState.collectAsState()
    var currentSection by rememberSaveable { mutableStateOf(AppSection.ARRIBOS) }

    if (state.showStartupModePrompt) {
        StartupModeDialog(
            onConnectApi = { viewModel.chooseStartupMode(useDemo = false) },
            onUseDemo = { viewModel.chooseStartupMode(useDemo = true) }
        )
    }

    if (state.showCloudflareDialog) {
        CloudflareWebViewDialog(
            onDismiss = viewModel::dismissCloudflareDialog,
            onSessionReady = { ua, lines -> viewModel.onCloudflareSessionReady(ua, lines) }
        )
    }

    Scaffold(
        containerColor = MgpColors.DeepOcean,
        bottomBar = {
            NavigationBar(containerColor = MgpColors.OceanSurface) {
                AppSection.entries.forEach { section ->
                    val selected = currentSection == section
                    NavigationBarItem(
                        selected = selected,
                        onClick = { currentSection = section },
                        icon = { Icon(section.icon, contentDescription = section.label) },
                        label = {
                            Text(
                                text = section.label,
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MgpColors.DeepOcean,
                            selectedTextColor = MgpColors.AtlanticCyan,
                            indicatorColor = MgpColors.AtlanticCyan,
                            unselectedIconColor = MgpColors.TextSecondary,
                            unselectedTextColor = MgpColors.TextSecondary
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        when (currentSection) {
            AppSection.ARRIBOS -> ArrivalsScreen(
                state = state,
                onSelectLine = viewModel::selectLine,
                onSelectBranch = viewModel::selectBranch,
                onSelectStreet = { idx -> state.streets.getOrNull(idx)?.let(viewModel::selectStreet) },
                onSelectIntersection = { idx ->
                    state.intersections.getOrNull(idx)?.let(viewModel::selectIntersection)
                },
                onSelectStop = { idx -> state.stops.getOrNull(idx)?.let(viewModel::selectStop) },
                onQuickStopChange = viewModel::updateQuickStopCode,
                onQueryQuickStop = viewModel::queryQuickStop,
                onRefreshArrivals = viewModel::refreshArrivals,
                onToggleFavorite = viewModel::toggleCurrentStopFavorite,
                onOpenCloudflare = viewModel::openCloudflareDialog,
                onEnableDemo = { viewModel.setDemoMode(true) },
                onConnectLive = { viewModel.chooseStartupMode(useDemo = false) },
                onOpenStops = { currentSection = AppSection.PARADAS },
                modifier = Modifier.padding(innerPadding)
            )

            AppSection.PARADAS -> StopsScreen(
                state = state,
                onSelectLine = viewModel::selectLine,
                onSelectSubline = viewModel::selectSubline,
                onSelectBranch = viewModel::selectBranch,
                onSelectStopAndOpenArrivals = { stop ->
                    viewModel.selectStop(stop)
                    currentSection = AppSection.ARRIBOS
                },
                modifier = Modifier.padding(innerPadding)
            )

            AppSection.RECORRIDOS -> RoutesScreen(
                state = state,
                onSelectLine = viewModel::selectLine,
                onSelectSubline = viewModel::selectSubline,
                onSelectBranch = viewModel::selectBranch,
                onRefreshArrivals = viewModel::refreshArrivals,
                modifier = Modifier.padding(innerPadding)
            )

            AppSection.CONEXION -> ConnectionScreen(
                state = state,
                onEnsureNetworkReady = viewModel::ensureNetworkGraphReady,
                onSelectOrigin = viewModel::setConnectionOrigin,
                onSelectDestination = viewModel::setConnectionDestination,
                onSelectPlan = viewModel::selectConnectionPlan,
                onClearPoints = viewModel::clearConnectionPoints,
                onOpenCloudflare = viewModel::openCloudflareDialog,
                modifier = Modifier.padding(innerPadding)
            )

            AppSection.FAVORITOS -> StarScreen(
                favorites = state.favorites,
                onOpenFavorite = { fav ->
                    viewModel.openFavorite(fav)
                    currentSection = AppSection.ARRIBOS
                },
                onRemoveFavorite = viewModel::removeFavorite,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}

@Composable
private fun StartupModeDialog(
    onConnectApi: () -> Unit,
    onUseDemo: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onUseDemo,
        containerColor = MgpColors.OceanSurface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = AppConstants.Messages.STARTUP_TITLE,
                color = MgpColors.TextPrimary,
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = AppConstants.Messages.STARTUP_BODY,
                    color = MgpColors.TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(
                    onClick = onConnectApi,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(AppConstants.Messages.STARTUP_CONNECT_BUTTON)
                }
                OutlinedButton(
                    onClick = onUseDemo,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(AppConstants.Messages.STARTUP_DEMO_BUTTON)
                }
            }
        },
        confirmButton = {}
    )
}
