package ar.gob.santacruzdellago.vscl.core.designsystem.image

import android.content.Context
import coil3.ImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.memory.MemoryCache
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.crossfade

/**
 * ImageLoader de Coil con caché en disco (las fotos de las fichas cambian poco).
 * Cada app lo registra implementando `SingletonImageLoader.Factory` en su `Application`.
 */
object VsclImageLoader {

    private const val DISK_CACHE_BYTES = 100L * 1024 * 1024
    private const val MEMORY_CACHE_PERCENT = 0.20

    fun create(context: Context): ImageLoader = ImageLoader.Builder(context)
        .components { add(KtorNetworkFetcherFactory()) }
        .memoryCache {
            MemoryCache.Builder().maxSizePercent(context, MEMORY_CACHE_PERCENT).build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(context.cacheDir.resolve("images"))
                .maxSizeBytes(DISK_CACHE_BYTES)
                .build()
        }
        .crossfade(true)
        .build()
}
