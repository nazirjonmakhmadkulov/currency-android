package com.developer.setting

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import com.developer.designsystem.components.AppCard
import com.developer.designsystem.components.FintechHeader
import com.developer.designsystem.components.SegmentedControl
import com.developer.domain.LocaleManager
import com.developer.domain.ThemeMode
import com.developer.sync.initializers.Sync
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface LocaleManagerEntryPoint {
    fun localeManager(): LocaleManager
}

fun ThemeMode.toNightMode(): Int =
    when (this) {
        ThemeMode.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        ThemeMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
        ThemeMode.DARK -> AppCompatDelegate.MODE_NIGHT_YES
    }

@Composable
fun SettingsScreen(
    onOpenFavorites: () -> Unit,
    onOpenWidget: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val localeManager = remember(context) {
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            LocaleManagerEntryPoint::class.java,
        ).localeManager()
    }
    var autoUpdate by remember { mutableStateOf(viewModel.authUpdate == "1") }
    var themeMode by remember { mutableStateOf(viewModel.themeMode) }
    var language by remember { mutableStateOf(viewModel.currentLanguage()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        FintechHeader(title = stringResource(R.string.setting))
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { SectionTitle(stringResource(R.string.settings_data_section)) }
            item {
                AppCard {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SettingIcon(R.drawable.round_refresh)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.auto_update),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.pol_update),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = autoUpdate,
                            onCheckedChange = { checked ->
                                autoUpdate = checked
                                if (checked) {
                                    viewModel.authUpdate = "1"
                                    Sync.initialize(context)
                                } else {
                                    viewModel.authUpdate = "0"
                                    Sync.workerCancel(context)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }
            }
            item { SectionTitle(stringResource(R.string.settings_appearance_section)) }
            item {
                AppCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SettingIcon(R.drawable.baseline_color_lens)
                            Spacer(Modifier.width(14.dp))
                            Text(
                                text = stringResource(R.string.theme_app),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        SegmentedControl(
                            options = ThemeMode.entries.toList(),
                            selected = themeMode,
                            onSelect = { mode ->
                                themeMode = mode
                                viewModel.themeMode = mode
                                AppCompatDelegate.setDefaultNightMode(mode.toNightMode())
                            },
                            label = { mode ->
                                stringResource(
                                    when (mode) {
                                        ThemeMode.SYSTEM -> R.string.theme_system
                                        ThemeMode.LIGHT -> R.string.theme_light
                                        ThemeMode.DARK -> R.string.theme_dark
                                    },
                                )
                            },
                        )
                        Spacer(Modifier.height(20.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SettingIcon(R.drawable.baseline_language)
                            Spacer(Modifier.width(14.dp))
                            Text(
                                text = stringResource(R.string.language),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        SegmentedControl(
                            options = listOf("en", "ru"),
                            selected = language,
                            onSelect = { selected ->
                                if (selected != language) {
                                    language = selected
                                    viewModel.language(selected)
                                    localeManager.setNewLocale(context, selected)
                                    context.findActivity()?.recreate()
                                }
                            },
                            label = { code ->
                                stringResource(if (code == "en") R.string.eng else R.string.rus)
                            },
                        )
                    }
                }
            }
            item { SectionTitle(stringResource(R.string.settings_currencies_section)) }
            item {
                AppCard {
                    Column {
                        SettingsRow(
                            iconRes = R.drawable.ic_favorite,
                            title = stringResource(R.string.favorites),
                            subtitle = stringResource(R.string.favorites_valutes),
                            onClick = onOpenFavorites,
                        )
                        Divider()
                        SettingsRow(
                            iconRes = R.drawable.ic_widget,
                            title = stringResource(R.string.widget),
                            subtitle = stringResource(R.string.settings_widget_summary),
                            onClick = onOpenWidget,
                        )
                    }
                }
            }
            item { SectionTitle(stringResource(R.string.settings_about_section)) }
            item {
                AppCard {
                    Column {
                        SettingsRow(
                            iconRes = R.drawable.ic_share,
                            title = stringResource(R.string.share),
                            subtitle = null,
                            onClick = { shareApp(context) },
                        )
                        Divider()
                        SettingsRow(
                            iconRes = R.drawable.ic_apps,
                            title = stringResource(R.string.other),
                            subtitle = null,
                            onClick = { openMarket(context, viewModel.marketUrl) },
                        )
                        Divider()
                        Text(
                            text = stringResource(R.string.version, viewModel.appVersion),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp),
    )
}

@Composable
private fun SettingIcon(iconRes: Int) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun SettingsRow(
    iconRes: Int,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingIcon(iconRes)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Divider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        modifier = Modifier.padding(horizontal = 16.dp),
        thickness = 1.dp,
    )
}

private fun shareApp(context: Context) {
    val app = "RuStore - https://www.rustore.ru/catalog/app/com.developer.valyutaapp" +
        "\n\nGoogle Play - https://play.google.com/store/apps/details?id=com.developer.valyutaapp" +
        "\n\nAppGallery - https://appgallery.huawei.ru/#/app/C109625991"
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        type = "*/*"
        putExtra(Intent.EXTRA_TEXT, app)
    }
    context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.share)))
}

private fun openMarket(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (_: ActivityNotFoundException) {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    }
}

private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
