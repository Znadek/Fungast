package com.fungast.app.ui.spots

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.unit.dp
import com.fungast.app.data.Spot
import com.fungast.app.data.SpotCategory
import com.fungast.app.data.SpotQuantity
import com.fungast.app.location.GeoPoint
import com.fungast.app.location.LinkResolver
import com.fungast.app.location.LocationProvider
import com.fungast.app.location.MapLinkResult
import com.fungast.app.location.locationFromMapLink
import com.fungast.app.photos.PhotoPicker
import com.fungast.app.ui.PlatformBackHandler
import com.fungast.app.ui.formatDate
import com.fungast.app.ui.formatLatLon
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn

sealed interface LocationState {
    data object Searching : LocationState
    data object PermissionDenied : LocationState
    data object Unavailable : LocationState
    data class Found(val point: GeoPoint) : LocationState
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddSpotScreen(
    locationProvider: LocationProvider,
    linkResolver: LinkResolver,
    /** When set, the screen starts in link mode with this text (shared from another app). */
    initialLinkText: String?,
    photoPicker: PhotoPicker,
    /** The saved spot being edited, or null for a new spot. */
    spot: Spot? = null,
    onSave: (
        name: String,
        categories: Set<SpotCategory>,
        quantity: SpotQuantity?,
        notes: String,
        findDates: List<LocalDate>,
        photos: List<String>,
        location: GeoPoint,
    ) -> Unit,
    /** Photos are stored as soon as they are taken: these were removed or left unsaved and can be deleted. */
    onDiscardPhotos: (List<String>) -> Unit,
    onBack: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(spot?.name.orEmpty()) }
    var categories by rememberSaveable { mutableStateOf(spot?.categories ?: setOf(SpotCategory.MUSHROOMS)) }
    var quantity by rememberSaveable { mutableStateOf(spot?.quantity) }
    var notes by rememberSaveable { mutableStateOf(spot?.notes.orEmpty()) }
    // Kept as the date picker's UTC millis: LocalDate cannot be saved in the instance state
    var lastFoundMillis by rememberSaveable { mutableStateOf(spot?.lastFoundOn?.let(::dateToUtcMillis)) }
    var previousFoundMillis by rememberSaveable { mutableStateOf(spot?.previousFoundOn?.let(::dateToUtcMillis)) }
    var photos by rememberSaveable { mutableStateOf(spot?.photos.orEmpty()) }
    // Only photos added here can be deleted when leaving; the spot's own go only when the edit is saved
    val savedPhotos = spot?.photos.orEmpty().toSet()
    val sources = if (spot != null) LocationSource.entries else LocationSource.entries - LocationSource.SAVED
    var source by rememberSaveable {
        mutableStateOf(
            when {
                spot != null -> LocationSource.SAVED
                initialLinkText != null -> LocationSource.LINK
                else -> LocationSource.GPS
            }
        )
    }
    var locationState by remember { mutableStateOf<LocationState>(LocationState.Searching) }
    // Bumped by "Riprova" to restart the GPS updates
    var gpsAttempt by remember { mutableStateOf(0) }
    var linkText by rememberSaveable { mutableStateOf(initialLinkText.orEmpty()) }
    var linkState by remember { mutableStateOf<LinkState>(LinkState.Empty) }
    val scope = rememberCoroutineScope()

    // The position follows the user until saving: a single fix taken on opening is often a coarse
    // network one, and the user may still be walking to the spot. Switching to the link stops the GPS.
    LaunchedEffect(source, gpsAttempt) {
        if (source != LocationSource.GPS) return@LaunchedEffect
        if (!locationProvider.requestPermission()) {
            locationState = LocationState.PermissionDenied
            return@LaunchedEffect
        }
        if (locationState !is LocationState.Found) locationState = LocationState.Searching
        val timeout = launch {
            delay(GPS_TIMEOUT_MS)
            if (locationState == LocationState.Searching) locationState = LocationState.Unavailable
        }
        locationProvider.locationUpdates().collect { locationState = LocationState.Found(it) }
        // The updates end at once when no provider is enabled
        timeout.cancel()
        if (locationState !is LocationState.Found) locationState = LocationState.Unavailable
    }

    LaunchedEffect(linkText) {
        if (linkText.isBlank()) {
            linkState = LinkState.Empty
            return@LaunchedEffect
        }
        // Wait for the user to stop typing; a paste arrives in one go
        delay(LINK_DEBOUNCE_MS)
        linkState = LinkState.Reading
        linkState = LinkState.Done(locationFromMapLink(linkText, linkResolver))
    }

    val savedPoint = spot?.let { GeoPoint(it.latitude, it.longitude, it.altitude, it.accuracyMeters) }
    val location = when (source) {
        LocationSource.SAVED -> savedPoint
        LocationSource.GPS -> (locationState as? LocationState.Found)?.point
        LocationSource.LINK -> ((linkState as? LinkState.Done)?.result as? MapLinkResult.Found)?.point
    }
    val canSave = name.isNotBlank() && categories.isNotEmpty() && location != null
    val leave = {
        onDiscardPhotos(photos - savedPhotos)
        onBack()
    }
    PlatformBackHandler(onBack = leave)
    val photoActions = PhotoActions(
        onTakePhoto = { scope.launch { photoPicker.takePhoto()?.let { photos = photos + it } } },
        onPickPhotos = { scope.launch { photos = photos + photoPicker.pickPhotos() } },
        onRemovePhoto = { photo ->
            photos = photos - photo
            if (photo !in savedPhotos) onDiscardPhotos(listOf(photo))
        },
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (spot != null) "Modifica posto" else "Nuovo posto") },
                navigationIcon = {
                    IconButton(onClick = leave) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            LocationCard(
                sources = sources,
                source = source,
                onSourceChange = { source = it },
                savedPoint = savedPoint,
                gpsState = locationState,
                onRetry = { gpsAttempt++ },
                linkText = linkText,
                onLinkTextChange = { linkText = it },
                linkState = linkState,
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nome") },
                placeholder = { Text("Es. Faggeta sopra il rifugio") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Column {
                Text("Cosa si trova", style = MaterialTheme.typography.titleSmall)
                Text(
                    if (categories.isEmpty()) "Scegli almeno una voce" else "Puoi sceglierne più di una",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (categories.isEmpty()) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SpotCategory.entries.forEach { option ->
                    FilterChip(
                        selected = option in categories,
                        onClick = { categories = if (option in categories) categories - option else categories + option },
                        label = { Text(option.label) },
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Quantità (facoltativo)", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SpotQuantity.entries.forEach { option ->
                        FilterChip(
                            selected = option == quantity,
                            // Tapping the chosen one again clears it
                            onClick = { quantity = if (option == quantity) null else option },
                            label = { Text(option.label) },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Ritrovamenti (facoltativo)", style = MaterialTheme.typography.titleSmall)
                FindDateField(
                    label = "Ultimo ritrovamento",
                    utcMillis = lastFoundMillis,
                    onChange = { lastFoundMillis = it },
                )
                FindDateField(
                    label = "Penultimo ritrovamento",
                    utcMillis = previousFoundMillis,
                    onChange = { previousFoundMillis = it },
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Foto (facoltativo)", style = MaterialTheme.typography.titleSmall)
                SpotPhotos(photos = photos, actions = photoActions, thumbnailSize = 72.dp)
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Note") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = {
                    location?.let {
                        val findDates = listOfNotNull(lastFoundMillis, previousFoundMillis).map(::utcMillisToDate)
                        onSave(name, categories, quantity, notes, findDates, photos, it)
                    }
                },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Salva")
            }
        }
    }
}

private enum class LocationSource(val label: String) {
    /** The position already stored, offered only when editing a spot. */
    SAVED("Attuale"),
    GPS("GPS"),
    LINK("Link o coordinate"),
}

private sealed interface LinkState {
    data object Empty : LinkState
    data object Reading : LinkState
    data class Done(val result: MapLinkResult) : LinkState
}

private const val LINK_DEBOUNCE_MS = 400L

/** Without a fix by then the user is told to check the GPS; the updates keep running anyway. */
private const val GPS_TIMEOUT_MS = 60_000L

/** Beyond this the fix is likely from Wi-Fi or cell towers, not the GPS. */
private const val GOOD_ACCURACY_METERS = 30f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LocationCard(
    sources: List<LocationSource>,
    source: LocationSource,
    onSourceChange: (LocationSource) -> Unit,
    savedPoint: GeoPoint?,
    gpsState: LocationState,
    onRetry: () -> Unit,
    linkText: String,
    onLinkTextChange: (String) -> Unit,
    linkState: LinkState,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Posizione", style = MaterialTheme.typography.titleSmall)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                sources.forEachIndexed { index, option ->
                    SegmentedButton(
                        selected = option == source,
                        onClick = { onSourceChange(option) },
                        shape = SegmentedButtonDefaults.itemShape(index, sources.size),
                    ) { Text(option.label) }
                }
            }
            when (source) {
                LocationSource.SAVED -> savedPoint?.let { FoundPoint(it) }
                LocationSource.GPS -> GpsLocation(gpsState, onRetry)
                LocationSource.LINK -> LinkLocation(linkText, onLinkTextChange, linkState)
            }
        }
    }
}

@Composable
private fun GpsLocation(state: LocationState, onRetry: () -> Unit) {
    when (state) {
        LocationState.Searching -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            Text("Ricerca del segnale GPS…")
        }
        LocationState.PermissionDenied ->
            Text("Permesso di posizione negato. Concedilo per salvare il posto.")
        LocationState.Unavailable ->
            Text("Posizione non disponibile. Controlla che il GPS sia attivo e riprova all'aperto.")
        is LocationState.Found -> {
            FoundPoint(state.point)
            val accuracy = state.point.accuracyMeters
            if (accuracy == null || accuracy > GOOD_ACCURACY_METERS) {
                Text(
                    "Posizione poco precisa: aspetta qualche secondo, meglio all'aperto.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Text(
                "La posizione si aggiorna mentre ti muovi: salva quando sei sul posto.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    if (state == LocationState.Unavailable || state == LocationState.PermissionDenied) {
        OutlinedButton(onClick = onRetry) {
            Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("Riprova", modifier = Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
private fun LinkLocation(text: String, onTextChange: (String) -> Unit, state: LinkState) {
    val clipboard = LocalClipboardManager.current
    OutlinedTextField(
        value = text,
        onValueChange = onTextChange,
        label = { Text("Link Google Maps o coordinate") },
        placeholder = { Text("https://maps.app.goo.gl/… o 45.4642, 9.19") },
        maxLines = 3,
        trailingIcon = {
            if (text.isEmpty()) {
                IconButton(onClick = { clipboard.getText()?.text?.let(onTextChange) }) {
                    Icon(Icons.Filled.ContentPaste, contentDescription = "Incolla")
                }
            } else {
                IconButton(onClick = { onTextChange("") }) {
                    Icon(Icons.Filled.Clear, contentDescription = "Cancella")
                }
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    when (state) {
        LinkState.Empty -> Text(
            "Su Google Maps tieni premuto sul punto, tocca Condividi e copia il link.",
            style = MaterialTheme.typography.bodySmall,
            color = secondary,
        )
        LinkState.Reading -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            Text("Lettura del link…")
        }
        is LinkState.Done -> when (state.result) {
            is MapLinkResult.Found -> FoundPoint(state.result.point)
            MapLinkResult.NotFound -> Text(
                "Nessuna posizione nel link. Su Google Maps tieni premuto sul punto esatto " +
                    "(compare una puntina rossa), poi Condividi.",
            )
            MapLinkResult.NetworkError -> Text(
                "Per leggere i link brevi (maps.app.goo.gl) serve la connessione. " +
                    "Senza rete puoi incollare le coordinate.",
            )
        }
    }
}

@Composable
private fun FoundPoint(point: GeoPoint) {
    Text(formatLatLon(point.latitude, point.longitude), style = MaterialTheme.typography.bodyLarge)
    val details = listOfNotNull(
        point.accuracyMeters?.let { "precisione ±${it.roundToInt()} m" },
        point.altitude?.let { "altitudine ${it.roundToInt()} m" },
    )
    if (details.isNotEmpty()) {
        Text(
            details.joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** A date the user can pick or leave empty; [utcMillis] is midnight UTC, as used by the date picker. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FindDateField(label: String, utcMillis: Long?, onChange: (Long?) -> Unit) {
    var picking by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = { picking = true }, modifier = Modifier.weight(1f)) {
            Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(
                "$label: ${utcMillis?.let { formatDate(utcMillisToDate(it)) } ?: "non indicato"}",
                modifier = Modifier.padding(start = 8.dp).weight(1f),
            )
        }
        if (utcMillis != null) {
            IconButton(onClick = { onChange(null) }) {
                Icon(Icons.Filled.Clear, contentDescription = "Togli data")
            }
        }
    }
    if (picking) {
        val todayMillis = remember {
            Clock.System.todayIn(TimeZone.currentSystemDefault()).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
        }
        val state = rememberDatePickerState(
            initialSelectedDateMillis = utcMillis,
            selectableDates = object : SelectableDates {
                // A find cannot be in the future
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= todayMillis
            },
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    onChange(state.selectedDateMillis)
                    picking = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { picking = false }) { Text("Annulla") }
            },
        ) {
            DatePicker(state = state)
        }
    }
}

private fun utcMillisToDate(utcMillis: Long): LocalDate =
    Instant.fromEpochMilliseconds(utcMillis).toLocalDateTime(TimeZone.UTC).date

private fun dateToUtcMillis(date: LocalDate): Long = date.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
