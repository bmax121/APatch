package me.bmax.apatch.ui.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import me.bmax.apatch.BuildConfig
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.APBadge
import me.bmax.apatch.ui.component.APButton
import me.bmax.apatch.ui.component.APButtonVariant
import me.bmax.apatch.ui.component.APCard
import me.bmax.apatch.ui.component.APIcon
import me.bmax.apatch.ui.component.APScaffold
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.APTopBar
import me.bmax.apatch.ui.theme.APatchTheme
import me.bmax.apatch.util.Version

@Destination<RootGraph>
@Composable
fun AboutScreen(navigator: DestinationsNavigator) {
    val uriHandler = LocalUriHandler.current
    val colors = APatchTheme.colors

    APScaffold(
        topBar = {
            APTopBar(
                title = stringResource(R.string.about),
                onBack = dropUnlessResumed { navigator.popBackStack() },
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(
                    top = innerPadding.calculateTopPadding() + 18.dp,
                    bottom = innerPadding.calculateBottomPadding() + 28.dp,
                    start = 20.dp,
                    end = 20.dp,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .shadow(16.dp, CircleShape, ambientColor = colors.accent.copy(alpha = 0.35f), spotColor = colors.accent.copy(alpha = 0.35f))
                    .clip(CircleShape)
                    .background(colorResource(id = R.color.ic_launcher_background))
                    .border(2.dp, colors.accentBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = "icon",
                    modifier = Modifier.scale(1.4f),
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            APText(
                text = stringResource(id = R.string.app_name),
                style = APatchTheme.typography.display,
                color = colors.textPrimary,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                APBadge(
                    text = stringResource(
                        id = R.string.about_app_version,
                        if (BuildConfig.VERSION_NAME.contains(BuildConfig.VERSION_CODE.toString())) {
                            "${BuildConfig.VERSION_CODE}"
                        } else {
                            "${BuildConfig.VERSION_CODE} (${BuildConfig.VERSION_NAME})"
                        }
                    ),
                    containerColor = colors.accentSubtle,
                    contentColor = colors.accent,
                )
                APBadge(
                    text = "KP ${Version.buildKPVString()}",
                    containerColor = colors.surfaceVariant,
                    contentColor = colors.textSecondary,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            APText(
                text = stringResource(
                    id = R.string.about_powered_by,
                    "KernelPatch (${Version.buildKPVString()})"
                ),
                style = APatchTheme.typography.bodySmall,
                color = colors.textSecondary,
            )

            Spacer(modifier = Modifier.height(24.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    APButton(
                        onClick = { uriHandler.openUri("https://github.com/bmax121/APatch") },
                        variant = APButtonVariant.Tonal,
                        modifier = Modifier.weight(1f),
                    ) {
                        APIcon(
                            painter = painterResource(id = R.drawable.github),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        APText(
                            text = stringResource(id = R.string.about_github),
                            style = APatchTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    APButton(
                        onClick = { uriHandler.openUri("https://t.me/APatchChannel") },
                        variant = APButtonVariant.Tonal,
                        modifier = Modifier.weight(1f),
                    ) {
                        APIcon(
                            painter = painterResource(id = R.drawable.telegram),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        APText(
                            text = stringResource(id = R.string.about_telegram_channel),
                            style = APatchTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    APButton(
                        onClick = { uriHandler.openUri("https://hosted.weblate.org/engage/APatch") },
                        variant = APButtonVariant.Secondary,
                        modifier = Modifier.weight(1f),
                    ) {
                        APIcon(
                            painter = painterResource(id = R.drawable.weblate),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        APText(
                            text = stringResource(id = R.string.about_weblate),
                            style = APatchTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    APButton(
                        onClick = { uriHandler.openUri("https://t.me/apatch_discuss") },
                        variant = APButtonVariant.Secondary,
                        modifier = Modifier.weight(1f),
                    ) {
                        APIcon(
                            painter = painterResource(id = R.drawable.telegram),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        APText(
                            text = stringResource(id = R.string.about_telegram_group),
                            style = APatchTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            APCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(18.dp),
            ) {
                APText(
                    text = stringResource(id = R.string.about_app_desc),
                    style = APatchTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
        }
    }
}
