package com.fungast.app.ui.spots

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fungast.app.data.Route
import com.fungast.app.data.Spot
import com.fungast.app.exchange.ExportFormat
import com.fungast.app.map.MapViewport
import com.fungast.app.map.RouteTrack
import com.fungast.app.resources.Res
import com.fungast.app.resources.action_record_route
import com.fungast.app.resources.action_save_spot
import com.fungast.app.resources.action_show_list
import com.fungast.app.resources.action_show_map
import com.fungast.app.resources.exchange_all_already_saved
import com.fungast.app.resources.exchange_import_failed
import com.fungast.app.resources.exchange_imported
import com.fungast.app.resources.exchange_imported_some_present
import com.fungast.app.resources.exchange_no_spots_in_file
import com.fungast.app.resources.exchange_nothing_to_export
import com.fungast.app.resources.exchange_qr_already_saved
import com.fungast.app.resources.exchange_qr_imported
import com.fungast.app.resources.exchange_qr_invalid
import com.fungast.app.resources.home_title
import com.fungast.app.resources.map_download_done
import com.fungast.app.resources.map_download_failed
import com.fungast.app.resources.map_download_zoom_too_low
import com.fungast.app.resources.menu_export_backup
import com.fungast.app.resources.menu_export_backup_photos
import com.fungast.app.resources.menu_export_gpx
import com.fungast.app.resources.menu_guide
import com.fungast.app.resources.menu_import
import com.fungast.app.resources.menu_my_routes
import com.fungast.app.resources.menu_receive_qr
import com.fungast.app.resources.more_options
import com.fungast.app.resources.route_discarded
import com.fungast.app.resources.route_no_location_permission
import com.fungast.app.resources.route_saved
import com.fungast.app.resources.route_too_short
import com.fungast.app.resources.settings_title
import com.fungast.app.ui.routes.RecordingBanner
import com.fungast.app.ui.routes.RouteMessage
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private enum class HomeMode { List, Map }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpotsHomeScreen(
    spots: List<Spot>,
    downloadState: MapDownloadState,
    onAddSpot: () -> Unit,
    onDeleteSpot: (Spot) -> Unit,
    onGoToSpot: (Spot) -> Unit,
    onEditSpot: (Spot) -> Unit,
    photoActions: (Spot) -> PhotoActions,
    onDownloadArea: (MapViewport?) -> Unit,
    onDownloadMessageShown: () -> Unit,
    exchangeMessage: ExchangeMessage?,
    onExport: (format: ExportFormat, includePhotos: Boolean) -> Unit,
    onImport: () -> Unit,
    onScanQr: () -> Unit,
    onExchangeMessageShown: () -> Unit,
    routes: List<RouteTrack>,
    recordingRoute: Route?,
    focusedRoute: Route?,
    routeMessage: RouteMessage?,
    onStartRecording: () -> Unit,
    onStopRecording: (name: String) -> Unit,
    onDiscardRecording: () -> Unit,
    onShowRoutes: () -> Unit,
    onShowGuide: () -> Unit,
    onShowSettings: () -> Unit,
    onClearRouteFocus: () -> Unit,
    onRouteMessageShown: () -> Unit,
    /** At the bottom, under the list or the map. */
    adBanner: @Composable () -> Unit = {},
) {
    var mode by rememberSaveable { mutableStateOf(HomeMode.List) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Chosen with "Mostra sulla mappa" in the routes list
    LaunchedEffect(focusedRoute?.id) {
        if (focusedRoute != null) mode = HomeMode.Map
    }

    // Texts are looked up while composing, in the language the app is shown in
    val routeMessageText = routeMessage?.let { routeMessageText(it) }
    LaunchedEffect(routeMessage) {
        snackbarHostState.showSnackbar(routeMessageText ?: return@LaunchedEffect)
        onRouteMessageShown()
    }

    val downloadMessageText = downloadMessageText(downloadState)
    LaunchedEffect(downloadState) {
        snackbarHostState.showSnackbar(downloadMessageText ?: return@LaunchedEffect)
        onDownloadMessageShown()
    }

    val exchangeMessageText = exchangeMessage?.let { exchangeMessageText(it) }
    LaunchedEffect(exchangeMessage) {
        snackbarHostState.showSnackbar(exchangeMessageText ?: return@LaunchedEffect)
        onExchangeMessageShown()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.home_title)) },
                actions = {
                    if (recordingRoute == null) {
                        IconButton(onClick = onStartRecording) {
                            Icon(Icons.Outlined.Route, contentDescription = stringResource(Res.string.action_record_route))
                        }
                    }
                    when (mode) {
                        HomeMode.List -> IconButton(onClick = { mode = HomeMode.Map }) {
                            Icon(Icons.Outlined.Map, contentDescription = stringResource(Res.string.action_show_map))
                        }
                        HomeMode.Map -> IconButton(onClick = { mode = HomeMode.List }) {
                            Icon(Icons.AutoMirrored.Filled.ViewList, contentDescription = stringResource(Res.string.action_show_list))
                        }
                    }
                    ExchangeMenu(
                        onExport = onExport,
                        onImport = onImport,
                        onScanQr = onScanQr,
                        onShowRoutes = onShowRoutes,
                        onShowGuide = onShowGuide,
                        onShowSettings = onShowSettings,
                    )
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddSpot,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(Res.string.action_save_spot)) },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = adBanner,
    ) { innerPadding ->
          Column(modifier = Modifier.fillMaxSize().padding(top = innerPadding.calculateTopPadding())) {
            recordingRoute?.let {
                RecordingBanner(
                    route = it,
                    onStop = onStopRecording,
                    onDiscard = onDiscardRecording,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                )
            }
            // The top bar and the banner are above: only the bottom inset is left for the content
            val contentPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding())
            when (mode) {
                HomeMode.List -> SpotList(
                    spots = spots,
                    contentPadding = contentPadding,
                    onGoToSpot = onGoToSpot,
                    onEditSpot = onEditSpot,
                    onDeleteSpot = onDeleteSpot,
                    photoActions = photoActions,
                    onShowGuide = onShowGuide,
                )
                HomeMode.Map -> SpotsMapPane(
                    spots = spots,
                    downloadState = downloadState,
                    onDownloadArea = onDownloadArea,
                    onGoToSpot = onGoToSpot,
                    onEditSpot = onEditSpot,
                    photoActions = photoActions,
                    routes = routes,
                    focusedRoute = focusedRoute,
                    onClearRouteFocus = onClearRouteFocus,
                    modifier = Modifier.padding(contentPadding),
                )
            }
        }
    }
}

@Composable
private fun ExchangeMenu(
    onExport: (ExportFormat, Boolean) -> Unit,
    onImport: () -> Unit,
    onScanQr: () -> Unit,
    onShowRoutes: () -> Unit,
    onShowGuide: () -> Unit,
    onShowSettings: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    IconButton(onClick = { expanded = true }) {
        Icon(Icons.Filled.MoreVert, contentDescription = stringResource(Res.string.more_options))
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        DropdownMenuItem(
            text = { Text(stringResource(Res.string.menu_my_routes)) },
            leadingIcon = { Icon(Icons.Outlined.Route, contentDescription = null) },
            onClick = {
                expanded = false
                onShowRoutes()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(Res.string.menu_receive_qr)) },
            leadingIcon = { Icon(Icons.Outlined.QrCodeScanner, contentDescription = null) },
            onClick = {
                expanded = false
                onScanQr()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(Res.string.menu_export_backup)) },
            leadingIcon = { Icon(Icons.Outlined.FileUpload, contentDescription = null) },
            onClick = {
                expanded = false
                onExport(ExportFormat.FUNGAST, false)
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(Res.string.menu_export_backup_photos)) },
            leadingIcon = { Icon(Icons.Outlined.PhotoLibrary, contentDescription = null) },
            onClick = {
                expanded = false
                onExport(ExportFormat.FUNGAST, true)
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(Res.string.menu_export_gpx)) },
            leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
            onClick = {
                expanded = false
                onExport(ExportFormat.GPX, false)
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(Res.string.menu_import)) },
            leadingIcon = { Icon(Icons.Outlined.FileDownload, contentDescription = null) },
            onClick = {
                expanded = false
                onImport()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(Res.string.settings_title)) },
            leadingIcon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
            onClick = {
                expanded = false
                onShowSettings()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(Res.string.menu_guide)) },
            leadingIcon = { Icon(Icons.AutoMirrored.Outlined.HelpOutline, contentDescription = null) },
            onClick = {
                expanded = false
                onShowGuide()
            },
        )
    }
}

@Composable
private fun routeMessageText(message: RouteMessage): String = when (message) {
    is RouteMessage.Saved -> stringResource(Res.string.route_saved, message.name)
    RouteMessage.TooShort -> stringResource(Res.string.route_too_short)
    RouteMessage.Discarded -> stringResource(Res.string.route_discarded)
    RouteMessage.NoLocationPermission -> stringResource(Res.string.route_no_location_permission)
}

@Composable
private fun downloadMessageText(state: MapDownloadState): String? = when (state) {
    MapDownloadState.Done -> stringResource(Res.string.map_download_done)
    MapDownloadState.Failed -> stringResource(Res.string.map_download_failed)
    MapDownloadState.ZoomTooLow -> stringResource(Res.string.map_download_zoom_too_low)
    else -> null
}

@Composable
private fun exchangeMessageText(message: ExchangeMessage): String = when (message) {
    ExchangeMessage.NothingToExport -> stringResource(Res.string.exchange_nothing_to_export)
    ExchangeMessage.ImportFailed -> stringResource(Res.string.exchange_import_failed)
    is ExchangeMessage.QrImported -> stringResource(Res.string.exchange_qr_imported, message.spotName)
    is ExchangeMessage.QrAlreadySaved -> stringResource(Res.string.exchange_qr_already_saved, message.spotName)
    ExchangeMessage.QrInvalid -> stringResource(Res.string.exchange_qr_invalid)
    is ExchangeMessage.Imported -> when {
        message.added == 0 && message.alreadyPresent == 0 -> stringResource(Res.string.exchange_no_spots_in_file)
        message.added == 0 -> stringResource(Res.string.exchange_all_already_saved)
        message.alreadyPresent == 0 -> pluralStringResource(Res.plurals.exchange_imported, message.added, message.added)
        else -> pluralStringResource(
            Res.plurals.exchange_imported_some_present,
            message.added,
            message.added,
            message.alreadyPresent,
        )
    }
}
