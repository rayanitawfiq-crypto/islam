package com.example.core.navigation

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.designsystem.NocturnalNavBarDark
import com.example.core.designsystem.NocturnalStarBackdrop
import com.example.ui.dhikr.DhikrScreen
import com.example.ui.dhikr.DhikrSectionTab
import com.example.ui.dhikr.DhikrViewModel
import com.example.ui.learn.LearnScreen
import com.example.ui.learn.LearnViewModel
import com.example.ui.mosques.NearbyMosquesScreen
import com.example.ui.mosques.NearbyMosquesViewModel
import com.example.ui.notifications.NotificationSettingsScreen
import com.example.ui.notifications.SoundPickerScreen
import com.example.ui.prayer.CalculationSettingsScreen
import com.example.ui.prayer.CitySearchScreen
import com.example.ui.prayer.MonthlyTimetableScreen
import com.example.ui.prayer.PrayerScreen
import com.example.ui.prayer.PrayerViewModel
import com.example.ui.qibla.QiblaScreen
import com.example.ui.qibla.QiblaViewModel
import com.example.ui.quran.QuranScreen
import com.example.ui.quran.QuranViewModel
import com.example.ui.settings.DonateScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.zakat.ZakatAdminRoute
import com.example.ui.zakat.ZakatOverviewRoute
import com.example.ui.zakat.ZakatSendRoute

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslamAppRoot(
    prayerViewModel: PrayerViewModel,
    quranViewModel: QuranViewModel,
    qiblaViewModel: QiblaViewModel,
    dhikrViewModel: DhikrViewModel,
    learnViewModel: LearnViewModel,
    nearbyMosquesViewModel: NearbyMosquesViewModel
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination

    val currentTopTab = TopLevelTab.entries.firstOrNull { tab ->
        destination?.hasRoute(tab.route::class) == true
    }
    val isTopLevel = currentTopTab != null || destination == null
    val activeTab = currentTopTab ?: TopLevelTab.PRAYER

    fun navigateToTab(tab: TopLevelTab) {
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    NocturnalStarBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 700.dp

            Scaffold(
                containerColor = Color.Transparent,
                topBar = {
                    if (isTopLevel && activeTab != TopLevelTab.PRAYER) {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = Color.Transparent,
                                titleContentColor = MaterialTheme.colorScheme.onBackground
                            ),
                            title = {
                                Text(
                                    text = stringResource(activeTab.labelRes),
                                    style = MaterialTheme.typography.headlineSmall
                                )
                            },
                            actions = {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(end = 12.dp)
                                ) {
                                    Surface(
                                        onClick = { navController.navigate(IslamRoute.NearbyMosques) },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .testTag("top_bar_mosques_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                painter = painterResource(R.drawable.ms_mosque),
                                                contentDescription = stringResource(R.string.mosques_nearby_title),
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = { navController.navigate(IslamRoute.Settings) },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .testTag("top_settings_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                painter = painterResource(R.drawable.ms_settings),
                                                contentDescription = stringResource(R.string.nav_settings),
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        )
                    }
                },
                bottomBar = {
                    if (isTopLevel && !useNavRail) {
                        NocturnalBottomBar(
                            activeTab = activeTab,
                            onSelectTab = ::navigateToTab
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = innerPadding.calculateBottomPadding())
                        .then(
                            if (isTopLevel && activeTab != TopLevelTab.PRAYER) {
                                Modifier.padding(top = innerPadding.calculateTopPadding())
                            } else {
                                Modifier
                            }
                        )
                ) {
                    if (isTopLevel && useNavRail) {
                        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                        NavigationRail(
                            containerColor = if (isDark) NocturnalNavBarDark else MaterialTheme.colorScheme.surface
                        ) {
                            TopLevelTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab) },
                                    icon = {
                                        Icon(
                                            painter = painterResource(tab.iconRes),
                                            contentDescription = stringResource(tab.labelRes),
                                            modifier = Modifier.size(24.dp)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    modifier = Modifier.testTag("${tab.testTag}_rail")
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = IslamRoute.Prayer,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable<IslamRoute.Prayer> {
                            PrayerScreen(
                                viewModel = prayerViewModel,
                                onOpenCitySearch = { navController.navigate(IslamRoute.CitySearch) },
                                onOpenMonthlyTimetable = { navController.navigate(IslamRoute.MonthlyTimetable) },
                                onOpenNotificationSettings = { navController.navigate(IslamRoute.NotificationSettings) },
                                onOpenNearbyMosques = { navController.navigate(IslamRoute.NearbyMosques) },
                                onOpenZakat = { navController.navigate(IslamRoute.ZakatOverview) },
                                onOpenSettings = { navController.navigate(IslamRoute.Settings) }
                            )
                        }
                        composable<IslamRoute.Quran> {
                            QuranScreen(viewModel = quranViewModel)
                        }
                        composable<IslamRoute.Qibla> {
                            QiblaScreen(viewModel = qiblaViewModel)
                        }
                        composable<IslamRoute.Dhikr> {
                            DhikrScreen(viewModel = dhikrViewModel)
                        }
                        composable<IslamRoute.Learn> {
                            LearnScreen(viewModel = learnViewModel)
                        }

                        composable<IslamRoute.CitySearch> {
                            CitySearchScreen(
                                viewModel = prayerViewModel,
                                onOpenNearbyMosques = { navController.navigate(IslamRoute.NearbyMosques) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<IslamRoute.MonthlyTimetable> {
                            MonthlyTimetableScreen(
                                viewModel = prayerViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<IslamRoute.CalculationSettings> {
                            CalculationSettingsScreen(
                                viewModel = prayerViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<IslamRoute.NotificationSettings> {
                            NotificationSettingsScreen(
                                viewModel = prayerViewModel,
                                onOpenSoundPicker = { prayer ->
                                    navController.navigate(IslamRoute.SoundPicker(prayer?.name)) {
                                        popUpTo<IslamRoute.SoundPicker> { inclusive = true }
                                        launchSingleTop = true
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<IslamRoute.SoundPicker> { entry ->
                            val args = entry.toRoute<IslamRoute.SoundPicker>()
                            SoundPickerScreen(
                                viewModel = prayerViewModel,
                                initialPrayerName = args.prayerName,
                                onOpenAdvancedSettings = {
                                    navController.navigate(IslamRoute.NotificationSettings) {
                                        launchSingleTop = true
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<IslamRoute.NearbyMosques> {
                            NearbyMosquesScreen(
                                viewModel = nearbyMosquesViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<IslamRoute.Settings> {
                            val dhikrState by dhikrViewModel.uiState.collectAsStateWithLifecycle()
                            val mosqueState by nearbyMosquesViewModel.uiState.collectAsStateWithLifecycle()
                            val prayerState by prayerViewModel.uiState.collectAsStateWithLifecycle()
                            val localizedCity = prayerState.preferences.selectedLocation.cityName
                                .ifBlank { mosqueState.cityName }
                            val nearest = mosqueState.mosques.firstOrNull()
                            val nearestHint = if (nearest != null) {
                                val distLabel = if (nearest.distanceMeters < 1000) {
                                    stringResource(R.string.distance_meters, nearest.distanceMeters)
                                } else {
                                    stringResource(
                                        R.string.distance_km,
                                        String.format("%.1f", nearest.distanceMeters / 1000.0)
                                    )
                                }
                                "$localizedCity ($distLabel)"
                            } else {
                                localizedCity
                            }
                            SettingsScreen(
                                viewModel = prayerViewModel,
                                tasbihCount = dhikrState.tasbih.currentCount,
                                nearestMosqueHint = nearestHint,
                                onOpenCitySearch = { navController.navigate(IslamRoute.CitySearch) },
                                onOpenNearbyMosques = { navController.navigate(IslamRoute.NearbyMosques) },
                                onOpenCalculationSettings = { navController.navigate(IslamRoute.CalculationSettings) },
                                onOpenNotificationSettings = { navController.navigate(IslamRoute.SoundPicker()) },
                                onOpenTasbih = {
                                    dhikrViewModel.selectSectionTab(DhikrSectionTab.TASBIH)
                                    navigateToTab(TopLevelTab.DHIKR)
                                },
                                onOpenDonate = { navController.navigate(IslamRoute.Donate) },
                                onOpenZakat = { navController.navigate(IslamRoute.ZakatOverview) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<IslamRoute.Donate> {
                            DonateScreen(onBack = { navController.popBackStack() })
                        }
                        composable<IslamRoute.ZakatOverview> {
                            ZakatOverviewRoute(
                                onOpenSendZakat = { navController.navigate(IslamRoute.ZakatSend) },
                                onOpenAdminPanel = { navController.navigate(IslamRoute.ZakatAdmin) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<IslamRoute.ZakatSend> {
                            ZakatSendRoute(
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<IslamRoute.ZakatAdmin> {
                            ZakatAdminRoute(
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NocturnalBottomBar(
    activeTab: TopLevelTab,
    onSelectTab: (TopLevelTab) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val barBg = if (isDark) NocturnalNavBarDark else MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(barBg)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(
            thickness = 0.85.dp,
            color = MaterialTheme.colorScheme.outline
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TopLevelTab.entries.forEach { tab ->
                val selected = activeTab == tab
                val lift by animateDpAsState(
                    targetValue = if (selected) (-12).dp else 0.dp,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "nav_lift_${tab.name}"
                )
                val interactionSource = remember { MutableInteractionSource() }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onSelectTab(tab) }
                        )
                        .testTag(tab.testTag),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .offset(y = lift)
                                    .size(48.dp)
                                    .shadow(8.dp, CircleShape, clip = false)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(tab.iconRes),
                                    contentDescription = stringResource(tab.labelRes),
                                    tint = Color.White,
                                    modifier = Modifier.size(25.dp)
                                )
                            }
                            Text(
                                text = stringResource(tab.labelRes),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.offset(y = (-8).dp)
                            )
                        }
                    } else {
                        Icon(
                            painter = painterResource(tab.iconRes),
                            contentDescription = stringResource(tab.labelRes),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }
    }
}
