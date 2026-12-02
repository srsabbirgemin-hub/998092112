package com.example.data.ai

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

data class ProcessedImage(
    val inferenceBitmap: Bitmap,
    val inferenceBase64Jpeg: String,
    val firestoreThumbBase64: String
)

object ImageProcessor {

    suspend fun processUri(context: Context, uri: Uri): ProcessedImage = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        }

        val maxDim = 1024
        var sampleSize = 1
        val rawMax = max(boundsOptions.outWidth, boundsOptions.outHeight)
        while (rawMax / sampleSize > maxDim * 2) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: throw IllegalStateException("Unable to decode selected image.")

        val inferenceBitmap = scaleBitmap(decoded, maxDim)
        if (inferenceBitmap !== decoded) {
            decoded.recycle()
        }

        val inferenceBytes = ByteArrayOutputStream().use { out ->
            inferenceBitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            out.toByteArray()
        }
        val inferenceBase64 = Base64.encodeToString(inferenceBytes, Base64.NO_WRAP)

        // Small thumbnail <= 150KB for Firestore persistence
        val thumbBitmap = scaleBitmap(inferenceBitmap, 280)
        val thumbBytes = ByteArrayOutputStream().use { out ->
            thumbBitmap.compress(Bitmap.CompressFormat.JPEG, 65, out)
            out.toByteArray()
        }
        if (thumbBitmap !== inferenceBitmap) {
            thumbBitmap.recycle()
        }
        val thumbBase64 = Base64.encodeToString(thumbBytes, Base64.NO_WRAP)

        ProcessedImage(
            inferenceBitmap = inferenceBitmap,
            inferenceBase64Jpeg = inferenceBase64,
            firestoreThumbBase64 = thumbBase64
        )
    }

    fun decodeBase64ToBitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleBitmap(source: Bitmap, maxDimension: Int): Bitmap {
        val width = source.width
        val height = source.height
        if (width <= maxDimension && height <= maxDimension) return source
        val ratio = maxDimension.toFloat() / max(width, height).toFloat()
        val targetW = (width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }
}
