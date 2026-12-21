package com.fungast.app.ui.spots

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fungast.app.data.Spot
import com.fungast.app.data.findDates
import com.fungast.app.data.sortedCategories
import com.fungast.app.resources.Res
import com.fungast.app.resources.cancel
import com.fungast.app.resources.delete
import com.fungast.app.resources.delete_named_question
import com.fungast.app.resources.delete_spot_text
import com.fungast.app.resources.delete_spot_with_photos_text
import com.fungast.app.resources.edit
import com.fungast.app.resources.go_to_spot
import com.fungast.app.resources.spot_last_find
import com.fungast.app.resources.spot_last_finds
import com.fungast.app.resources.spot_quantity
import com.fungast.app.resources.spots_empty
import com.fungast.app.resources.spots_empty_guide
import com.fungast.app.ui.displayName
import com.fungast.app.ui.formatDate
import com.fungast.app.ui.formatDateTime
import com.fungast.app.ui.formatLatLon
import org.jetbrains.compose.resources.stringResource

@Composable
fun SpotList(
    spots: List<Spot>,
    contentPadding: PaddingValues,
    onGoToSpot: (Spot) -> Unit,
    onEditSpot: (Spot) -> Unit,
    onDeleteSpot: (Spot) -> Unit,
    photoActions: (Spot) -> PhotoActions,
    onShowGuide: () -> Unit,
) {
    var spotToDelete by remember { mutableStateOf<Spot?>(null) }

    if (spots.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().padding(contentPadding).padding(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(Res.string.spots_empty),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge,
                )
                TextButton(onClick = onShowGuide, modifier = Modifier.padding(top = 8.dp)) {
                    Text(stringResource(Res.string.spots_empty_guide))
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 8.dp,
                // Leave room so the FAB doesn't cover the last item
                bottom = contentPadding.calculateBottomPadding() + 88.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(spots, key = { it.id }) { spot ->
                SpotItem(
                    spot = spot,
                    photoActions = photoActions(spot),
                    onGoTo = { onGoToSpot(spot) },
                    onEdit = { onEditSpot(spot) },
                    onDelete = { spotToDelete = spot },
                )
            }
        }
    }

    spotToDelete?.let { spot ->
        AlertDialog(
            onDismissRequest = { spotToDelete = null },
            title = { Text(stringResource(Res.string.delete_named_question, spot.name)) },
            text = {
                Text(
                    if (spot.photos.isEmpty()) {
                        stringResource(Res.string.delete_spot_text)
                    } else {
                        stringResource(Res.string.delete_spot_with_photos_text)
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteSpot(spot)
                    spotToDelete = null
                }) { Text(stringResource(Res.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { spotToDelete = null }) { Text(stringResource(Res.string.cancel)) }
            },
        )
    }
}

@Composable
private fun SpotItem(
    spot: Spot,
    photoActions: PhotoActions,
    onGoTo: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SpotSummary(spot, modifier = Modifier.weight(1f))
                ShowSpotQrButton(spot)
                GoToSpotButton(onClick = onGoTo)
                EditSpotButton(onClick = onEdit)
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(Res.string.delete))
                }
            }
            SpotPhotos(
                photos = spot.photos,
                actions = photoActions,
                thumbnailSize = 56.dp,
                modifier = Modifier.padding(top = 8.dp, end = 12.dp),
            )
        }
    }
}

/** Opens the compass that guides the user to the spot. */
@Composable
fun GoToSpotButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(Icons.Outlined.Explore, contentDescription = stringResource(Res.string.go_to_spot))
    }
}

/** Opens the form to change a saved spot. */
@Composable
fun EditSpotButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(Icons.Outlined.Edit, contentDescription = stringResource(Res.string.edit))
    }
}

/** Name, categories, dates, coordinates and notes of a spot; shared by the list and the map. */
@Composable
fun SpotSummary(spot: Spot, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(spot.name, style = MaterialTheme.typography.titleMedium)
        Text(
            "${spot.sortedCategories.map { it.displayName() }.joinToString(", ")} · ${formatDateTime(spot.createdAt)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        spot.quantity?.let {
            Text(
                stringResource(Res.string.spot_quantity, it.displayName().lowercase()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (spot.findDates.isNotEmpty()) {
            Text(
                stringResource(
                    if (spot.findDates.size == 1) Res.string.spot_last_find else Res.string.spot_last_finds,
                    spot.findDates.joinToString(", ") { formatDate(it) },
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            formatLatLon(spot.latitude, spot.longitude),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (spot.notes.isNotEmpty()) {
            Text(spot.notes, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
        }
    }
}
