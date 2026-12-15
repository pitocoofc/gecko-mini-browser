package com.example.geckominibrowser

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import android.widget.ImageView
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

object ImageLoader {

    private val cache = object : LruCache<String, Bitmap>(12 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }
    private val executor = Executors.newFixedThreadPool(2)
    private val mainHandler = Handler(Looper.getMainLooper())

    fun load(url: String?, view: ImageView, placeholderRes: Int) {
        if (placeholderRes != 0) view.setImageResource(placeholderRes) else view.setImageDrawable(null)
        view.tag = url
        if (url.isNullOrBlank()) return
        val cached = cache.get(url)
        if (cached != null) {
            view.setImageBitmap(cached)
            return
        }
        executor.execute {
            var bitmap: Bitmap? = null
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10000
                    readTimeout = 10000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "Mozilla/5.0 GeckoMiniBrowser/1.2")
                }
                if (connection.responseCode in 200..299) {
                    connection.inputStream.use { stream ->
                        bitmap = BitmapFactory.decodeStream(stream)
                    }
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    connection?.disconnect()
                } catch (_: Throwable) {
                }
            }
            val loaded = bitmap
            if (loaded != null) cache.put(url, loaded)
            mainHandler.post {
                if (view.tag == url && loaded != null) {
                    view.setImageBitmap(loaded)
                }
            }
        }
    }

    fun clear() {
        cache.evictAll()
    }
}
