package com.example.data.zakat

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object ZakatImageEncoder {
    private const val MAX_DIMENSION_PX = 960
    private const val FALLBACK_DIMENSION_PX = 680
    private const val MAX_ENCODED_CHARS = 520_000

    suspend fun encodeUriToBase64(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: return@withContext Result.failure(IllegalStateException("Unable to read image"))

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return@withContext Result.failure(IllegalStateException("Invalid image format"))
            }

            var inSampleSize = 1
            val maxSide = max(bounds.outWidth, bounds.outHeight)
            while (maxSide / inSampleSize > MAX_DIMENSION_PX * 2) {
                inSampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
            val decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext Result.failure(IllegalStateException("Unable to decode image"))

            val scaledPrimary = scaleDownIfNeeded(decoded, MAX_DIMENSION_PX)
            if (scaledPrimary !== decoded) decoded.recycle()

            var encoded = compressJpegBase64(scaledPrimary, quality = 74)
            if (encoded.length > MAX_ENCODED_CHARS) {
                encoded = compressJpegBase64(scaledPrimary, quality = 56)
            }
            if (encoded.length > MAX_ENCODED_CHARS) {
                val smaller = scaleDownIfNeeded(scaledPrimary, FALLBACK_DIMENSION_PX)
                if (smaller !== scaledPrimary) scaledPrimary.recycle()
                encoded = compressJpegBase64(smaller, quality = 50)
                smaller.recycle()
            } else {
                scaledPrimary.recycle()
            }

            if (encoded.length < 100 || encoded.length > MAX_ENCODED_CHARS) {
                return@withContext Result.failure(IllegalStateException("Image size out of supported range"))
            }
            Result.success(encoded)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun decodeBase64ToBitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val longest = max(w, h)
        if (longest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / longest.toFloat()
        val newW = (w * ratio).roundToInt().coerceAtLeast(1)
        val newH = (h * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    private fun compressJpegBase64(bitmap: Bitmap, quality: Int): String {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }
}
