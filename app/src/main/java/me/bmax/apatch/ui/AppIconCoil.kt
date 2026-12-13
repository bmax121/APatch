package me.bmax.apatch.ui

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DataSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.key.Keyer
import coil3.request.Options
import me.zhanghai.android.appiconloader.AppIconLoader

internal data class AppIconRequest(val packageInfo: PackageInfo, val normalize: Boolean)

internal class AppIconFetcher(
    private val context: Context,
    private val applicationInfo: ApplicationInfo,
    private val iconLoader: AppIconLoader?,
) : Fetcher {

    override suspend fun fetch(): FetchResult {
        val image = try {
            iconLoader?.loadIcon(applicationInfo)?.asImage()
                ?: applicationInfo.loadIcon(context.packageManager).asImage()
        } catch (_: SecurityException) {
            applicationInfo.loadUnbadgedIcon(context.packageManager).asImage()
        }
        return ImageFetchResult(
            image = image,
            isSampled = false,
            dataSource = DataSource.DISK,
        )
    }

    class Factory(private val context: Context) : Fetcher.Factory<AppIconRequest> {
        private val iconLoader by lazy {
            val iconSize = context.resources.getDimensionPixelSize(android.R.dimen.app_icon_size)
            AppIconLoader(iconSize, false, context)
        }

        override fun create(
            data: AppIconRequest,
            options: Options,
            imageLoader: ImageLoader,
        ): Fetcher? {
            val applicationInfo = data.packageInfo.applicationInfo ?: return null
            return AppIconFetcher(context, applicationInfo, if (data.normalize) iconLoader else null)
        }
    }
}

internal class AppIconKeyer : Keyer<AppIconRequest> {
    override fun key(data: AppIconRequest, options: Options): String {
        val info = data.packageInfo
        return "${info.packageName}:${info.applicationInfo?.uid}:${info.lastUpdateTime}:${data.normalize}"
    }
}
