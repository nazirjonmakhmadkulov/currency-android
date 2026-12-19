package com.developer.favorite

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.developer.common.FAVORITE_CONVERTER
import com.developer.designsystem.components.CurrencyCard
import com.developer.designsystem.components.EmptyState
import com.developer.designsystem.components.FintechHeader
import com.developer.designsystem.components.SegmentedControl
import com.developer.domain.model.Currency
import com.developer.favorite.favorite.FavoriteViewModel

@Composable
fun CurrencyPickerScreen(
    mode: String,
    onBack: () -> Unit,
    viewModel: FavoriteViewModel = hiltViewModel(),
) {
    val converterMode = mode == FAVORITE_CONVERTER
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val selectedFlow = remember(mode) {
        if (converterMode) viewModel.fetchConverters() else viewModel.fetchFavorites()
    }
    val allFlow = remember { viewModel.fetchCurrencies() }
    val selected by selectedFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val all by allFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val list = if (tab == 0) selected else all

    fun toggle(currency: Currency) {
        val updated = if (converterMode) {
            currency.copy(converter = if (currency.converter == 1) 0 else 1)
        } else {
            currency.copy(favorite = if (currency.favorite == 1) 0 else 1)
        }
        viewModel.updateLocalCurrency(updated)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        FintechHeader(
            title = stringResource(if (converterMode) R.string.picker_title_converter else R.string.picker_title_favorites),
            onBack = onBack,
            actions = {
                TextButton(onClick = onBack) {
                    Text(
                        text = stringResource(R.string.save),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                }
            },
        )
        SegmentedControl(
            options = listOf(0, 1),
            selected = tab,
            onSelect = { tab = it },
            label = { position ->
                stringResource(if (position == 0) R.string.favorites else R.string.all)
            },
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
        )
        if (list.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.currencies_empty_title),
                message = stringResource(R.string.currencies_empty_text),
                modifier = Modifier.padding(top = 24.dp),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(list, key = { it.valId }) { currency ->
                    val included = if (converterMode) currency.converter == 1 else currency.favorite == 1
                    CurrencyCard(
                        currency = currency,
                        onClick = { toggle(currency) },
                        trailing = {
                            IconButton(onClick = { toggle(currency) }) {
                                Icon(
                                    painter = painterResource(
                                        if (included) R.drawable.ic_favorite else R.drawable.ic_unfavorite,
                                    ),
                                    contentDescription = stringResource(
                                        if (included) R.string.remove_favorite else R.string.add_favorite,
                                    ),
                                    tint = if (included) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.outline
                                    },
                                )
                            }
                        },
                    )
                }
            }
        }
    }
}
