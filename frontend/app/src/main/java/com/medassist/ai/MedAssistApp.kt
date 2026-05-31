package com.medassist.ai

import android.app.Application
import android.content.pm.ApplicationInfo
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.transform.CircleCropTransformation
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber

@HiltAndroidApp
class MedAssistApp : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()

        // 1. Initialise Timber (debug logging) dynamically based on application info flags
        val isDebuggable = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (isDebuggable) {
            Timber.plant(Timber.DebugTree())
        }

        // 2. Set global crash reporting hook
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Timber.e(throwable, "Uncaught crash on thread: %s", thread.name)
        }
    }

    // 3. Configure app-wide Coil with memory/disk cache and MedPrimary accent tinted placeholder
    override fun newImageLoader(): ImageLoader {
        val placeholderDrawable = ContextCompat.getDrawable(this, android.R.drawable.ic_menu_gallery)?.mutate()
        if (placeholderDrawable != null) {
            // Apply MedPrimary color (#0C6CF2) tint
            DrawableCompat.setTint(placeholderDrawable, 0xFF0C6CF2.toInt())
        }

        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25) // Use 25% of the application's available memory
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(this.cacheDir.resolve("image_cache"))
                    .maxSizePercent(0.02) // Use up to 2% of total disk space for image caching
                    .build()
            }
            .components {
                add(coil.intercept.Interceptor { chain ->
                    val request = chain.request
                    val newRequest = request.newBuilder()
                        .apply {
                            placeholder(placeholderDrawable)
                            error(placeholderDrawable)
                            crossfade(true)
                            if (request.transformations.isEmpty()) {
                                transformations(listOf(CircleCropTransformation()))
                            }
                        }
                        .build()
                    chain.proceed(newRequest)
                })
            }
            .build()
    }
}

