package com.developer.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.developer.common.PATH_EXP
import com.developer.common.Utils
import com.developer.designsystem.components.CurrencyCard
import com.developer.designsystem.components.EmptyState
import com.developer.designsystem.components.FintechHeader
import com.developer.designsystem.components.HeaderIconButton
import com.developer.designsystem.components.PrimaryButton
import com.developer.domain.model.Currency

@Composable
fun HomeScreen(
    onCurrencyClick: (Currency) -> Unit,
    onEditFavorites: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val currencies by viewModel.favorites.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        FintechHeader(
            title = stringResource(R.string.rates_title),
            actions = {
                HeaderIconButton(
                    iconRes = R.drawable.round_refresh,
                    contentDescription = stringResource(R.string.refresh),
                    onClick = { viewModel.refresh(Utils.getDate(), PATH_EXP) },
                )
                HeaderIconButton(
                    iconRes = R.drawable.ic_edit,
                    contentDescription = stringResource(R.string.edit_favorites),
                    onClick = onEditFavorites,
                )
            },
        )
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { viewModel.refresh(Utils.getDate(), PATH_EXP) },
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (currencies.isEmpty()) {
                    item {
                        EmptyState(
                            title = stringResource(R.string.favorites_empty_title),
                            message = stringResource(R.string.favorites_empty_text),
                            iconRes = R.drawable.ic_favorite,
                            modifier = Modifier.padding(top = 24.dp),
                            action = {
                                PrimaryButton(
                                    text = stringResource(R.string.choose_currencies),
                                    onClick = onEditFavorites,
                                    modifier = Modifier.fillMaxWidth(0.8f),
                                )
                            },
                        )
                    }
                } else {
                    item {
                        val date = currencies.firstOrNull()?.dates.orEmpty()
                        if (date.isNotBlank()) {
                            Text(
                                text = stringResource(R.string.updated_date, date),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    items(currencies, key = { it.valId }) { currency ->
                        CurrencyCard(
                            currency = currency,
                            onClick = { onCurrencyClick(currency) },
                        )
                    }
                }
            }
        }
    }
}
