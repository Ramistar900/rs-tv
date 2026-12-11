package com.sinjartv.rstv

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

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

/** Last good logo per URL, so a failed reload never makes a logo disappear. */
private val ramiLogoMemory = ConcurrentHashMap<String, Bitmap>()

/** Bumped after an upload so every logo reloads its picture. */
private val ramiLogoRevision = mutableIntStateOf(0)

/** Call after a logo is uploaded or removed. */
fun invalidateRamiLogos() {
    ramiLogoMemory.clear()
    ramiLogoRevision.intValue = ramiLogoRevision.intValue + 1
}

private fun fetchRamiLogo(url: String): Bitmap? = runCatching {
    val connection = java.net.URL(url).openConnection().apply {
        connectTimeout = 8000
        readTimeout = 10000
        useCaches = false
    }
    val bytes = connection.getInputStream().use { it.readBytes() }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let(::removeOuterBlackBackground)
}.getOrNull()

/**
 * Logo bitmap for a URL. It keeps the last good picture, retries with back-off until the
 * logo loads, and reloads after an upload. Null only when no logo is set or none has loaded yet.
 */
@Composable
fun rememberRamiLogoBitmap(url: String?): Bitmap? {
    val target = url.orEmpty()
    val revision = ramiLogoRevision.intValue
    var bitmap by remember(target, revision) { mutableStateOf(ramiLogoMemory[target]) }
    LaunchedEffect(target, revision) {
        if (!target.startsWith("https://")) {
            bitmap = null
            return@LaunchedEffect
        }
        bitmap = ramiLogoMemory[target]
        var attempt = 0
        while (true) {
            val loaded = withContext(Dispatchers.IO) { fetchRamiLogo(target) }
            if (loaded != null) {
                ramiLogoMemory[target] = loaded
                bitmap = loaded
                return@LaunchedEffect
            }
            bitmap = ramiLogoMemory[target]
            delay((2_000L shl attempt.coerceAtMost(4)).coerceAtMost(30_000L))
            attempt++
        }
    }
    return bitmap
}
