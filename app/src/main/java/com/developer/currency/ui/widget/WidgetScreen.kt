package com.developer.currency.ui.widget

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.developer.common.Utils
import com.developer.currency.R
import com.developer.currency.core.widget.AppWidget
import com.developer.designsystem.components.AppCard
import com.developer.designsystem.components.FintechHeader
import com.developer.designsystem.components.FlagImage
import com.developer.designsystem.components.HeaderIconButton
import com.developer.designsystem.components.PrimaryButton
import com.developer.domain.model.Currency
import io.paperdb.Paper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetScreen(
    onBack: () -> Unit,
    viewModel: WidgetViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val currencies by viewModel.currencies.collectAsStateWithLifecycle()
    var selectedId by rememberSaveable { mutableIntStateOf(-1) }
    var showPicker by remember { mutableStateOf(false) }
    val selected =
        remember(currencies, selectedId) {
            currencies.firstOrNull { it.valId == selectedId }
                ?: currencies.firstOrNull { it.charCode == "USD" }
                ?: currencies.firstOrNull()
        }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
    ) {
        FintechHeader(
            title = stringResource(R.string.widget_title),
            onBack = onBack,
        )
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (selected != null) {
                AppCard(onClick = { showPicker = true }) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FlagImage(charCode = selected.charCode, size = 60.dp)
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selected.charCode,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = selected.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = stringResource(R.string.change),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                AppCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        InfoRow(
                            label = stringResource(R.string.widget_currency),
                            value = "${selected.nominal} ${selected.charCode}",
                        )
                        Spacer(Modifier.height(12.dp))
                        InfoRow(
                            label = stringResource(R.string.widget_value),
                            value = "${selected.value} TJS",
                        )
                        if (selected.dates.isNotBlank()) {
                            Spacer(Modifier.height(12.dp))
                            InfoRow(
                                label = stringResource(R.string.update),
                                value = selected.dates,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            PrimaryButton(
                text = stringResource(R.string.save),
                enabled = selected != null,
                onClick = {
                    selected?.let { currency ->
                        saveWidget(context, currency)
                        Toast.makeText(context, R.string.widget_saved, Toast.LENGTH_SHORT).show()
                        onBack()
                    }
                },
            )
        }
    }

    if (showPicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPicker = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            WidgetCurrencyPicker(
                currencies = currencies,
                selectedId = selected?.valId,
                onSelect = { currency ->
                    selectedId = currency.valId
                    showPicker = false
                },
                onClose = { showPicker = false },
            )
        }
    }
}

@Composable
private fun WidgetCurrencyPicker(
    currencies: List<Currency>,
    selectedId: Int?,
    onSelect: (Currency) -> Unit,
    onClose: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered =
        remember(currencies, query) {
            if (query.isBlank()) {
                currencies
            } else {
                currencies.filter {
                    it.charCode.contains(query, ignoreCase = true) || it.name.contains(query, ignoreCase = true)
                }
            }
        }
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.widget_select_currency),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            HeaderIconButton(
                iconRes = R.drawable.ic_close,
                contentDescription = stringResource(R.string.back),
                onClick = onClose,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        PickerSearchField(
            value = query,
            onValueChange = { query = it },
            hint = stringResource(R.string.search_hint),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        if (filtered.isEmpty()) {
            Text(
                text = stringResource(R.string.nothing_found),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(24.dp),
            )
        } else {
            LazyColumn(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp),
            ) {
                items(filtered, key = { it.valId }) { currency ->
                    val isSelected = currency.valId == selectedId
                    PickerRow(
                        currency = currency,
                        selected = isSelected,
                        onClick = { onSelect(currency) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PickerRow(
    currency: Currency,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 3.dp)
                .clip(shape)
                .background(
                    if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
                )
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FlagImage(charCode = currency.charCode, size = 36.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = currency.charCode,
                style = MaterialTheme.typography.titleMedium,
                color =
                    if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
            )
            if (currency.name.isNotBlank()) {
                Text(
                    text = currency.name,
                    style = MaterialTheme.typography.bodySmall,
                    color =
                        if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (selected) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun PickerSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), shape)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_search),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Box(
            modifier =
                Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty()) {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle =
                    TextStyle(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 16.sp,
                    ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            Box(
                modifier =
                    Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .clickable { onValueChange("") },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun InfoRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun saveWidget(
    context: Context,
    currency: Currency,
) {
    Paper.init(context)
    Paper.book().write("charcode", currency.charCode)
    Paper.book().write("charcode2", "TJS")
    Paper.book().write("nominal", currency.nominal.toString())
    Paper.book().write("value", currency.value)
    Paper.book().write("dat", Utils.getDate())
    AppWidget.refresh(context)
}