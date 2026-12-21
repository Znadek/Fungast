package com.fungast.app.ui.guide

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Forest
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.fungast.app.resources.Res
import com.fungast.app.resources.back
import com.fungast.app.resources.close
import com.fungast.app.resources.guide_backup_text
import com.fungast.app.resources.guide_backup_title
import com.fungast.app.resources.guide_find_spot_text
import com.fungast.app.resources.guide_find_spot_title
import com.fungast.app.resources.guide_offline_map_text
import com.fungast.app.resources.guide_offline_map_title
import com.fungast.app.resources.guide_photos_text
import com.fungast.app.resources.guide_photos_title
import com.fungast.app.resources.guide_privacy_text
import com.fungast.app.resources.guide_privacy_title
import com.fungast.app.resources.guide_purpose_text
import com.fungast.app.resources.guide_purpose_title
import com.fungast.app.resources.guide_reopen
import com.fungast.app.resources.guide_routes_text
import com.fungast.app.resources.guide_routes_title
import com.fungast.app.resources.guide_save_spot_text
import com.fungast.app.resources.guide_save_spot_title
import com.fungast.app.resources.guide_share_qr_text
import com.fungast.app.resources.guide_share_qr_title
import com.fungast.app.resources.guide_start
import com.fungast.app.resources.guide_welcome
import com.fungast.app.resources.menu_guide
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private class GuideSection(val icon: ImageVector, val title: StringResource, val text: StringResource)

private val SECTIONS = listOf(
    GuideSection(
        Icons.Outlined.Forest,
        Res.string.guide_purpose_title,
        Res.string.guide_purpose_text,
    ),
    GuideSection(
        Icons.Filled.AddLocationAlt,
        Res.string.guide_save_spot_title,
        Res.string.guide_save_spot_text,
    ),
    GuideSection(
        Icons.Outlined.Explore,
        Res.string.guide_find_spot_title,
        Res.string.guide_find_spot_text,
    ),
    GuideSection(
        Icons.Outlined.Download,
        Res.string.guide_offline_map_title,
        Res.string.guide_offline_map_text,
    ),
    GuideSection(
        Icons.Outlined.PhotoCamera,
        Res.string.guide_photos_title,
        Res.string.guide_photos_text,
    ),
    GuideSection(
        Icons.Outlined.Route,
        Res.string.guide_routes_title,
        Res.string.guide_routes_text,
    ),
    GuideSection(
        Icons.Outlined.QrCode2,
        Res.string.guide_share_qr_title,
        Res.string.guide_share_qr_text,
    ),
    GuideSection(
        Icons.Outlined.Backup,
        Res.string.guide_backup_title,
        Res.string.guide_backup_text,
    ),
    GuideSection(
        Icons.Outlined.Lock,
        Res.string.guide_privacy_title,
        Res.string.guide_privacy_text,
    ),
)

/** What the app is for and how to use it; opened on first launch and from the menu. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideScreen(firstLaunch: Boolean, onClose: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (firstLaunch) Res.string.guide_welcome else Res.string.menu_guide)) },
                navigationIcon = {
                    if (!firstLaunch) {
                        IconButton(onClick = onClose) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.back))
                        }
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SECTIONS.forEach { GuideCard(it) }
            Text(
                stringResource(Res.string.guide_reopen),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(if (firstLaunch) Res.string.guide_start else Res.string.close))
            }
        }
    }
}

@Composable
private fun GuideCard(section: GuideSection) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    section.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Text(stringResource(section.title), style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(section.text), style = MaterialTheme.typography.bodyMedium)
        }
    }
}
