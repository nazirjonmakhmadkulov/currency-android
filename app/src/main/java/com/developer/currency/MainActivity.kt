package com.developer.currency

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.developer.chart.ChartScreen
import com.developer.common.FAVORITE_CONVERTER
import com.developer.common.FAVORITE_VALUTE
import com.developer.common.PATH_EXP
import com.developer.common.Utils
import com.developer.converter.ConverterScreen
import com.developer.currencies.CurrenciesScreen
import com.developer.currency.ui.widget.WidgetScreen
import com.developer.designsystem.theme.ValyutaTheme
import com.developer.favorite.CurrencyPickerScreen
import com.developer.home.HomeScreen
import com.developer.navigation.ChartRoute
import com.developer.navigation.ConverterRoute
import com.developer.navigation.CurrenciesRoute
import com.developer.navigation.CurrencyPickerRoute
import com.developer.navigation.HomeRoute
import com.developer.navigation.SettingsRoute
import com.developer.navigation.WidgetRoute
import com.developer.setting.SettingsScreen
import com.developer.ui.network.NetworkStatus
import com.developer.ui.network.NetworkStatusViewModel
import com.yandex.mobile.ads.common.AdRequest
import com.yandex.mobile.ads.compose.Banner
import com.yandex.mobile.ads.compose.BannerSize
import com.yandex.mobile.ads.compose.rememberBannerAdState
import dagger.hilt.android.AndroidEntryPoint
import timber.log.Timber

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    private val viewModel: MainViewModel by viewModels()
    private val networkStatusViewModel: NetworkStatusViewModel by viewModels()

    private val pushNotificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            Timber.d("Permission POST_NOTIFICATION isGranted:$granted")
        }

    override fun attachBaseContext(newBase: Context?) {
        super.attachBaseContext(newBase?.let { CurrencyApp.localeManager.setLocale(it) })
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
        checkStatusPostNotification()
        setupViewModel()
        viewModel.startMinuteTicker()
        setContent {
            ValyutaTheme(darkTheme = isSystemInDarkTheme()) {
                val networkStatus by networkStatusViewModel.state.collectAsStateWithLifecycle(
                    initialValue = NetworkStatus.Available,
                )
                val useFirstUnit by viewModel.minuteChannel.collectAsStateWithLifecycle()
                val adUnitId = if (useFirstUnit) BuildConfig.UNIT_ID1 else BuildConfig.UNIT_ID2
                MainScreen(networkStatus = networkStatus, adUnitId = adUnitId)
            }
        }
    }

    private fun checkStatusPostNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            when {
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED -> {
                    Timber.d("Permission POST_NOTIFICATION GRANTED")
                }

                shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) -> {
                    Timber.d("Permission POST_NOTIFICATION blocked")
                }

                else -> {
                    pushNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    private fun setupViewModel() {
        viewModel.getRemoteCurrencies(Utils.getDate(), PATH_EXP)
    }
}

@Composable
private fun MainScreen(
    networkStatus: NetworkStatus,
    adUnitId: String,
) {
    val backStack = rememberNavBackStack(HomeRoute)
    val currentRoute = backStack.lastOrNull()
    val isHome = currentRoute is HomeRoute
    val isConverter = currentRoute is ConverterRoute
    val isCurrencies = currentRoute is CurrenciesRoute
    val isSettings = currentRoute is SettingsRoute
    val showBottomBar = isHome || isConverter || isCurrencies || isSettings

    fun navigateTopLevel(route: NavKey) {
        if (backStack.lastOrNull() == route) return
        backStack.clear()
        backStack.add(route)
    }

    fun navigate(route: NavKey) {
        backStack.add(route)
    }

    fun popBack() {
        backStack.removeLastOrNull()
    }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showBottomBar) {
                    Column(Modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest)) {
                        BannerAd(unitId = adUnitId)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets(0, 0, 0, 0),
                            modifier =
                                Modifier
                                    .navigationBarsPadding()
                                    .height(60.dp),
                        ) {
                            BottomNavItem(
                                selected = isHome,
                                iconRes = R.drawable.ic_home_outlined,
                                selectedIconRes = R.drawable.ic_home_filled,
                                onClick = { navigateTopLevel(HomeRoute) },
                            )
                            BottomNavItem(
                                selected = isConverter,
                                iconRes = R.drawable.ic_converter_outlined,
                                selectedIconRes = R.drawable.ic_converter_filled,
                                onClick = { navigateTopLevel(ConverterRoute) },
                            )
                            BottomNavItem(
                                selected = isCurrencies,
                                iconRes = R.drawable.ic_all_outlined,
                                selectedIconRes = R.drawable.ic_all_filled,
                                onClick = { navigateTopLevel(CurrenciesRoute) },
                            )
                            BottomNavItem(
                                selected = isSettings,
                                iconRes = R.drawable.ic_settings_outlined,
                                selectedIconRes = R.drawable.ic_settings_filled,
                                onClick = { navigateTopLevel(SettingsRoute) },
                            )
                        }
                    }
                } else {
                    Column(Modifier.background(MaterialTheme.colorScheme.background)) {
                        BannerAd(unitId = adUnitId)
                        Spacer(Modifier.navigationBarsPadding())
                    }
                }
            },
        ) { innerPadding ->
            NavDisplay(
                backStack = backStack,
                onBack = { popBack() },
                entryDecorators =
                    listOf(
                        rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
                        rememberViewModelStoreNavEntryDecorator<NavKey>(),
                    ),
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                entryProvider =
                    entryProvider {
                        entry<HomeRoute> {
                            HomeScreen(
                                onCurrencyClick = { currency ->
                                    navigate(ChartRoute(currency.valId, currency.charCode))
                                },
                                onEditFavorites = {
                                    navigate(CurrencyPickerRoute(FAVORITE_VALUTE))
                                },
                            )
                        }
                        entry<ConverterRoute> {
                            ConverterScreen(
                                onEditCurrencies = {
                                    navigate(CurrencyPickerRoute(FAVORITE_CONVERTER))
                                },
                            )
                        }
                        entry<CurrenciesRoute> {
                            CurrenciesScreen(
                                onCurrencyClick = { currency ->
                                    navigate(ChartRoute(currency.valId, currency.charCode))
                                },
                            )
                        }
                        entry<SettingsRoute> {
                            SettingsScreen(
                                onOpenFavorites = {
                                    navigate(CurrencyPickerRoute(FAVORITE_VALUTE))
                                },
                                onOpenWidget = {
                                    navigate(WidgetRoute)
                                },
                            )
                        }
                        entry<ChartRoute> { route ->
                            ChartScreen(
                                valId = route.valId,
                                charCode = route.charCode,
                                onBack = { popBack() },
                            )
                        }
                        entry<CurrencyPickerRoute> { route ->
                            CurrencyPickerScreen(
                                mode = route.mode,
                                onBack = { popBack() },
                            )
                        }
                        entry<WidgetRoute> {
                            WidgetScreen(onBack = { popBack() })
                        }
                    },
                transitionSpec = {
                    fadeIn(animationSpec = tween(500)) togetherWith fadeOut(animationSpec = tween(500))
                },
                popTransitionSpec = {
                    fadeIn(animationSpec = tween(500)) togetherWith fadeOut(animationSpec = tween(500))
                },
                predictivePopTransitionSpec = {
                    fadeIn(animationSpec = tween(500)) togetherWith fadeOut(animationSpec = tween(500))
                }
            )
        }
        if (networkStatus == NetworkStatus.Unavailable) {
            Surface(
                color = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
                shape = RoundedCornerShape(16.dp),
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, top = 64.dp)
                        .fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.not_connected),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun RowScope.BottomNavItem(
    selected: Boolean,
    iconRes: Int,
    selectedIconRes: Int,
    onClick: () -> Unit,
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = {
            Icon(
                painter = painterResource(if (selected) selectedIconRes else iconRes),
                contentDescription = null,
            )
        },
        colors =
            NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = Color.Transparent,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
    )
}

@Composable
private fun BannerAd(
    unitId: String,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val bannerState = rememberBannerAdState(adSize = BannerSize.Sticky(width = maxWidth))
        LaunchedEffect(unitId) {
            bannerState.loadAd(AdRequest.Builder(unitId).build())
        }
        Banner(
            state = bannerState,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
