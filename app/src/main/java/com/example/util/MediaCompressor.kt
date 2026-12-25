package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.math.max

object MediaCompressor {
    const val MAX_AVATAR_DIM = 360
    const val MAX_AVATAR_CHARS = 100_000

    const val MAX_COVER_DIM = 820
    const val MAX_COVER_CHARS = 180_000

    const val MAX_POST_PHOTO_DIM = 720
    const val MAX_POST_PHOTO_CHARS = 145_000 // Safe for up to 5 carousel photos per 1 MiB Firestore doc

    const val MAX_STORY_REEL_DIM = 760
    const val MAX_STORY_REEL_CHARS = 210_000

    const val MAX_CHAT_PHOTO_DIM = 720
    const val MAX_CHAT_PHOTO_CHARS = 180_000

    const val MAX_SAFE_MEDIA_URL_CHARS = 250_000

    private val decodedBitmapCache = object : LruCache<String, ImageBitmap>(36) {}

    /**
     * Compresses a local content/file URI into a JPEG Base64 data URL suitable for
     * cross-device Firestore storage, preserving EXIF orientation.
     */
    suspend fun compressUriToDataUrl(
        context: Context,
        uri: Uri,
        maxDim: Int = MAX_POST_PHOTO_DIM,
        maxChars: Int = MAX_POST_PHOTO_CHARS
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@runCatching null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            val largestSide = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sampleSize = 1
            while (largestSide / sampleSize > maxDim * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                ?: return@runCatching null

            val rotationDeg = readExifRotationDegrees(rawBytes)
            val oriented = if (rotationDeg != 0f) {
                val matrix = Matrix().apply { postRotate(rotationDeg) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            var currentBitmap = scaleDownIfNeeded(oriented, maxDim)
            if (currentBitmap !== oriented) oriented.recycle()

            var result: String? = null
            val attempts = listOf(82, 72, 62, 52, 42, 34)
            for (quality in attempts) {
                val out = ByteArrayOutputStream()
                currentBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                val candidate = "data:image/jpeg;base64,$encoded"
                if (candidate.length <= maxChars) {
                    result = candidate
                    break
                }
            }

            // Fallback: shrink resolution slightly more if photo is very detailed.
            if (result == null) {
                val smaller = scaleDownIfNeeded(currentBitmap, (maxDim * 0.65f).toInt().coerceAtLeast(240))
                if (smaller !== currentBitmap) {
                    currentBitmap.recycle()
                    currentBitmap = smaller
                }
                for (quality in listOf(60, 46, 34)) {
                    val out = ByteArrayOutputStream()
                    currentBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    val candidate = "data:image/jpeg;base64,$encoded"
                    if (candidate.length <= maxChars) {
                        result = candidate
                        break
                    }
                }
            }

            currentBitmap.recycle()
            result
        }.getOrNull()
    }

    /**
     * Converts a media string if it is a local URI (content:// or file://).
     * Leaves preset keys, remote http(s) URLs, and existing data URLs unchanged.
     */
    suspend fun ensureCloudMediaKey(
        context: Context,
        rawKey: String,
        maxDim: Int = MAX_POST_PHOTO_DIM,
        maxChars: Int = MAX_POST_PHOTO_CHARS
    ): String? {
        val trimmed = rawKey.trim()
        if (trimmed.isBlank()) return null
        return if (trimmed.startsWith("content://") || trimmed.startsWith("file://")) {
            compressUriToDataUrl(context, Uri.parse(trimmed), maxDim = maxDim, maxChars = maxChars)
        } else {
            trimmed
        }
    }

    fun getCachedDataUrlBitmap(dataUrl: String): ImageBitmap? {
        if (!dataUrl.startsWith("data:image/")) return null
        return decodedBitmapCache.get(cacheKey(dataUrl))
    }

    suspend fun decodeDataUrlBitmap(dataUrl: String): ImageBitmap? = withContext(Dispatchers.IO) {
        if (!dataUrl.startsWith("data:image/")) return@withContext null
        val key = cacheKey(dataUrl)
        decodedBitmapCache.get(key)?.let { return@withContext it }
        runCatching {
            val comma = dataUrl.indexOf(',')
            val raw = if (comma >= 0) dataUrl.substring(comma + 1) else dataUrl
            val bytes = Base64.decode(raw, Base64.DEFAULT)
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            if (bitmap != null) {
                decodedBitmapCache.put(key, bitmap)
            }
            bitmap
        }.getOrNull()
    }

    /**
     * Preserves valid data:image/ URLs up to [maxDataUrlChars] without truncating them at 500 chars.
     */
    fun sanitizeMediaKey(
        raw: String,
        maxDataUrlChars: Int = MAX_SAFE_MEDIA_URL_CHARS,
        fallback: String = ""
    ): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return fallback
        if (trimmed.startsWith("data:image/")) {
            return if (trimmed.length <= maxDataUrlChars) trimmed else fallback
        }
        return trimmed.take(500)
    }

    private fun cacheKey(dataUrl: String): String =
        "${dataUrl.length}_${dataUrl.hashCode()}_${dataUrl.takeLast(24)}"

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val maxSide = max(bitmap.width, bitmap.height).coerceAtLeast(1)
        if (maxSide <= maxDim) return bitmap
        val scale = maxDim.toFloat() / maxSide
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true
        )
    }

    private fun readExifRotationDegrees(rawBytes: ByteArray): Float = runCatching {
        val exif = ExifInterface(ByteArrayInputStream(rawBytes))
        when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
    }.getOrDefault(0f)
}
