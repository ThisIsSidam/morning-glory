package app.morning.glory.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.morning.glory.ui.home.components.HomeAppBar

enum class HomeView(val title: String) {
    SLEEP("Sleep"),
    NAP("Nap"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen() {
    var destination by remember { mutableStateOf(HomeDestination.HOME) }
    val pagerState = rememberPagerState { HomeView.entries.size }

    // Settings and the night clock are drawn in place of the home screen, so the system has no
    // back stack for them. Without this, Back would close the app instead of returning home.
    BackHandler(enabled = destination != HomeDestination.HOME) {
        destination.backTarget()?.let { destination = it }
    }

    when (destination) {
        HomeDestination.NIGHT_CLOCK -> NightClockView(onBack = { destination = HomeDestination.HOME })
        HomeDestination.SETTINGS -> SettingsView(
            onBack = { destination = HomeDestination.HOME },
            onOpenAlarmScreen = { destination = HomeDestination.ALARM_SCREEN },
            onOpenDismissLock = { destination = HomeDestination.DISMISS_LOCK }
        )

        HomeDestination.ALARM_SCREEN ->
            AlarmScreenSettingsView(onBack = { destination = HomeDestination.SETTINGS })

        HomeDestination.DISMISS_LOCK ->
            DismissLockView(onBack = { destination = HomeDestination.SETTINGS })

        HomeDestination.HOME -> {
            Scaffold(
                topBar = {
                    HomeAppBar(
                        pagerState = pagerState,
                        onClockClick = { destination = HomeDestination.NIGHT_CLOCK },
                        onSettingsClick = { destination = HomeDestination.SETTINGS }
                    )
                }
            ) { innerPadding ->
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.padding(innerPadding)
                ) { page ->

                    val view = HomeView.entries[page]

                    when (view) {
                        HomeView.SLEEP -> SleepView()
                        HomeView.NAP -> NapView()
                    }
                }
            }
        }
    }
}
