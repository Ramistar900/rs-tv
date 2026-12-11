package com.sinjartv.rstv

import android.content.Context
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.widget.ImageView
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition

/**
 * Removes the solid dark background around a logo. Pixels are cleared only when they are
 * dark AND connected to the image edge, so dark details inside the logo are kept.
 */
fun removeOuterBlackBackground(source: Bitmap): Bitmap {
    val width = source.width
    val height = source.height
    if (width <= 0 || height <= 0) return source
    val bitmap = source.copy(Bitmap.Config.ARGB_8888, true) ?: return source
    val pixels = IntArray(width * height)
    bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

    fun isDark(color: Int): Boolean {
        val r = (color shr 16) and 0xFF
        val g = (color shr 8) and 0xFF
        val b = color and 0xFF
        return maxOf(r, maxOf(g, b)) <= 36
    }

    val visited = BooleanArray(pixels.size)
    val queue = IntArray(pixels.size)
    var head = 0
    var tail = 0
    fun enqueue(index: Int) {
        if (!visited[index] && isDark(pixels[index])) {
            visited[index] = true
            queue[tail++] = index
        }
    }
    for (x in 0 until width) {
        enqueue(x)
        enqueue((height - 1) * width + x)
    }
    for (y in 0 until height) {
        enqueue(y * width)
        enqueue(y * width + width - 1)
    }
    while (head < tail) {
        val index = queue[head++]
        pixels[index] = pixels[index] and 0x00FFFFFF // alpha 0
        val x = index % width
        val y = index / width
        if (x > 0) enqueue(index - 1)
        if (x < width - 1) enqueue(index + 1)
        if (y > 0) enqueue(index - width)
        if (y < height - 1) enqueue(index + width)
    }
    bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
    return bitmap
}

/** Loads a logo into an ImageView with its outer black background removed. */
fun loadRamiLogoInto(context: Context, url: String, view: ImageView) {
    Glide.with(context).asBitmap().load(url).into(object : CustomTarget<Bitmap>() {
        override fun onResourceReady(resource: Bitmap, transition: Transition<in Bitmap>?) {
            view.setImageBitmap(removeOuterBlackBackground(resource))
        }

        override fun onLoadCleared(placeholder: Drawable?) {
            view.setImageDrawable(placeholder)
        }
    })
}

/** Downloads a channel logo as a bitmap, with its outer black background removed. Null while loading or on error. */
@Composable
fun rememberRamiLogoBitmap(url: String): android.graphics.Bitmap? {
    var bitmap by remember(url) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(url) {
        bitmap = if (!url.startsWith("https://")) null else withContext(Dispatchers.IO) {
            runCatching {
                val connection = java.net.URL(url).openConnection().apply {
                    connectTimeout = 8000
                    readTimeout = 10000
                }
                val bytes = connection.getInputStream().use { it.readBytes() }
                android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let(::removeOuterBlackBackground)
            }.getOrNull()
        }
    }
    return bitmap
}
