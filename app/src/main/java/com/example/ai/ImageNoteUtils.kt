package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

object ImageNoteUtils {

    private const val MAX_IMAGE_DIMENSION_PX = 1400

    fun createTempCameraPhotoUri(context: Context): Uri {
        val photoDir = File(context.cacheDir, "study_photos").apply { mkdirs() }
        val photoFile = File(photoDir, "note_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        )
    }

    suspend fun decodeAndResizeBitmap(context: Context, uri: Uri): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val rawBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        val width = info.size.width
                        val height = info.size.height
                        val longest = max(width, height)
                        if (longest > MAX_IMAGE_DIMENSION_PX) {
                            val scale = MAX_IMAGE_DIMENSION_PX.toFloat() / longest.toFloat()
                            decoder.setTargetSize(
                                (width * scale).roundToInt().coerceAtLeast(1),
                                (height * scale).roundToInt().coerceAtLeast(1)
                            )
                        }
                    }
                } else {
                    val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, boundsOptions)
                    }
                    val longest = max(boundsOptions.outWidth, boundsOptions.outHeight)
                    var sampleSize = 1
                    while (longest / sampleSize > MAX_IMAGE_DIMENSION_PX * 2) {
                        sampleSize *= 2
                    }
                    val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                    val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, decodeOptions)
                    } ?: return@runCatching null
                    downscaleIfNeeded(decoded)
                }
                downscaleIfNeeded(rawBitmap)
            }.getOrNull()
        }

    private fun downscaleIfNeeded(bitmap: Bitmap): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= MAX_IMAGE_DIMENSION_PX) return bitmap
        val scale = MAX_IMAGE_DIMENSION_PX.toFloat() / longest.toFloat()
        val targetW = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
