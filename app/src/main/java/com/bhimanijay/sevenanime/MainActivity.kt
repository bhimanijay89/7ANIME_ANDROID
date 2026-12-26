package com.bhimanijay.sevenanime

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.bhimanijay.sevenanime.data.api.RetrofitClient
import com.bhimanijay.sevenanime.data.local.SessionStore
import com.bhimanijay.sevenanime.navigation.AppNavigation
import com.bhimanijay.sevenanime.ui.theme._7animeTheme
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        RetrofitClient.initialize(applicationContext)
        Coil.setImageLoader(
            ImageLoader.Builder(applicationContext)
                .okHttpClient { RetrofitClient.externalHttpClient }
                .memoryCache {
                    MemoryCache.Builder(applicationContext)
                        .maxSizePercent(0.25)
                        .build()
                }
                .diskCache {
                    DiskCache.Builder()
                        .directory(File(applicationContext.cacheDir, "coil_image_cache"))
                        .maxSizeBytes(100L * 1024L * 1024L) // 100 MB image cache
                        .build()
                }
                .respectCacheHeaders(false)
                .build()
        )
        SessionStore.initialize(applicationContext)
        handleOAuthIntent(intent)

        setContent {
            _7animeTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleOAuthIntent(intent)
    }

    private fun handleOAuthIntent(intent: Intent?) {
        val data: Uri = intent?.data ?: return
        if (data.scheme == "sevenanime" && data.host == "auth") {
            lifecycleScope.launch {
                SessionStore.handleOAuthDeepLink(data)
            }
        }
    }
}
