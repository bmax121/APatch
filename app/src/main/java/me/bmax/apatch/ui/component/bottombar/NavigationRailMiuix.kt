package me.bmax.apatch.ui.component.bottombar

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import me.bmax.apatch.ui.LocalSelectedPage
import me.bmax.apatch.ui.navigation.LocalNavigator
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.basic.NavigationRailValue
import top.yukonga.miuix.kmp.basic.rememberNavigationRailState
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun NavigationRailMiuix(modifier: Modifier = Modifier) {
    val navigator = LocalNavigator.current
    val selectedPage = LocalSelectedPage.current
    val availablePages = rememberAvailablePages()
    val state = rememberNavigationRailState(NavigationRailValue.Collapsed)

    NavigationRail(
        modifier = modifier,
        state = state,
        color = MiuixTheme.colorScheme.surface,
    ) {
        availablePages.forEachIndexed { index, destination ->
            val isSelected = selectedPage == index
            NavigationRailItem(
                selected = isSelected,
                onClick = { navigator.switchToTab(index) },
                icon = if (isSelected) destination.iconSelected else destination.iconNotSelected,
                label = stringResource(destination.label),
            )
        }
    }
}
