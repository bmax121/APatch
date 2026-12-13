package me.bmax.apatch.ui.page.superuser

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.viewmodel.compose.viewModel
import me.bmax.apatch.R
import me.bmax.apatch.ui.LocalSnackbarHost
import me.bmax.apatch.ui.LocalUiMode
import me.bmax.apatch.ui.UiMode

@Composable
fun SuperUserScreen(
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
    isCurrentPage: Boolean = true,
    viewModel: SuperUserViewModel = viewModel()
) {
    val context = LocalContext.current
    val snackbar = LocalSnackbarHost.current
    LaunchedEffect(viewModel, snackbar, context) {
        viewModel.saveFailures.collect { pkg ->
            snackbar.showSnackbar(context.getString(R.string.su_config_save_failed, pkg))
        }
    }

    when (LocalUiMode.current) {
        UiMode.Miuix -> SuperUserScreenMiuix(bottomPadding, modifier, isCurrentPage, viewModel)
        UiMode.APatch -> SuperUserScreenAPatch(modifier, isCurrentPage, viewModel)
    }
}
