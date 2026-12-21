package com.fungast.app.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.fungast.app.resources.Res
import com.fungast.app.resources.back
import com.fungast.app.resources.cancel
import com.fungast.app.resources.language_phone
import com.fungast.app.resources.settings_language
import com.fungast.app.resources.settings_privacy_options
import com.fungast.app.resources.settings_privacy_options_desc
import com.fungast.app.resources.settings_theme
import com.fungast.app.resources.settings_title
import com.fungast.app.resources.theme_dark
import com.fungast.app.resources.theme_light
import com.fungast.app.resources.theme_system
import com.fungast.app.settings.SUPPORTED_LANGUAGES
import com.fungast.app.settings.ThemeMode
import org.jetbrains.compose.resources.stringResource

private enum class Choosing { Language, Theme }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    /** Code of the language chosen in the app, or null when it follows the phone. */
    language: String?,
    onLanguageChange: (code: String?) -> Unit,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    /** Only where the law asks for a way to change the ad consent. */
    privacyOptionsRequired: Boolean,
    onShowPrivacyOptions: () -> Unit,
    onBack: () -> Unit,
) {
    var choosing by rememberSaveable { mutableStateOf<Choosing?>(null) }
    val languages = listOf(null to stringResource(Res.string.language_phone)) + SUPPORTED_LANGUAGES
    val themes = listOf(
        ThemeMode.SYSTEM to stringResource(Res.string.theme_system),
        ThemeMode.LIGHT to stringResource(Res.string.theme_light),
        ThemeMode.DARK to stringResource(Res.string.theme_dark),
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.back))
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            SettingItem(
                icon = Icons.Outlined.Language,
                title = stringResource(Res.string.settings_language),
                value = languages.first { it.first == language }.second,
                onClick = { choosing = Choosing.Language },
            )
            SettingItem(
                icon = Icons.Outlined.DarkMode,
                title = stringResource(Res.string.settings_theme),
                value = themes.first { it.first == themeMode }.second,
                onClick = { choosing = Choosing.Theme },
            )
            if (privacyOptionsRequired) {
                SettingItem(
                    icon = Icons.Outlined.PrivacyTip,
                    title = stringResource(Res.string.settings_privacy_options),
                    value = stringResource(Res.string.settings_privacy_options_desc),
                    onClick = onShowPrivacyOptions,
                )
            }
        }
    }

    when (choosing) {
        Choosing.Language -> ChoiceDialog(
            title = stringResource(Res.string.settings_language),
            options = languages,
            selected = language,
            onChoose = {
                choosing = null
                onLanguageChange(it)
            },
            onDismiss = { choosing = null },
        )
        Choosing.Theme -> ChoiceDialog(
            title = stringResource(Res.string.settings_theme),
            options = themes,
            selected = themeMode,
            onChoose = {
                choosing = null
                onThemeModeChange(it)
            },
            onDismiss = { choosing = null },
        )
        null -> Unit
    }
}

@Composable
private fun SettingItem(icon: ImageVector, title: String, value: String, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(value) },
        leadingContent = { Icon(icon, contentDescription = null) },
        modifier = Modifier.clickable(onClick = onClick),
    )
}

/** One choice among a few options, applied as soon as it is tapped. */
@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onChoose: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.selectableGroup()) {
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(selected = value == selected, role = Role.RadioButton) { onChoose(value) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = value == selected, onClick = null)
                        Text(label, modifier = Modifier.padding(start = 12.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
        },
    )
}
