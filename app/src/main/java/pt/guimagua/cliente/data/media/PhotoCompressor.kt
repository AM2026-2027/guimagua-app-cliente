// O ExifInterface do Android tinha falhas de segurança nas versões antigas (anteriores à 7.0); com minSdk 26
// já não se aplicam, e a versão androidx seria uma dependência nova.
@file:SuppressLint("ExifInterface")

package pt.guimagua.cliente.data.media

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import androidx.core.graphics.scale
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Comprime a fotografia no dispositivo antes do envio (RNF-COM01, máx. 1,5 MB), como a App Guimágua: lê-a já
 * reduzida, endireita-a pela orientação EXIF, limita o lado maior a 1920 px e baixa a qualidade JPEG até
 * caber no limite.
 */
class PhotoCompressor @Inject constructor() {

    fun compress(source: File, target: File) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(source.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("Fotografia ilegível")

        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight) }
        val decoded = BitmapFactory.decodeFile(source.path, options) ?: throw IOException("Fotografia ilegível")
        var bitmap = scaled(rotated(decoded, orientationOf(source)))

        var bytes = encode(bitmap)
        var attempts = 0
        // Se nem a pior qualidade cabe no limite (caso raro), reduz as dimensões e tenta de novo.
        while (bytes == null && attempts < MAX_SHRINK_ATTEMPTS) {
            bitmap = bitmap.scale((bitmap.width * SHRINK).toInt(), (bitmap.height * SHRINK).toInt())
            bytes = encode(bitmap)
            attempts++
        }
        target.parentFile?.mkdirs()
        target.writeBytes(bytes ?: throw IOException("Fotografia demasiado grande"))
    }

    private fun encode(bitmap: Bitmap): ByteArray? = (START_QUALITY downTo MIN_QUALITY step QUALITY_STEP)
        .firstNotNullOfOrNull { quality ->
            ByteArrayOutputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                out.toByteArray().takeIf { it.size <= MAX_BYTES }
            }
        }

    /** `inSampleSize` em potência de 2, sem ficar abaixo do lado maior pretendido (poupa memória). */
    private fun sampleSize(width: Int, height: Int): Int {
        val largest = max(width, height)
        var sample = 1
        while (largest / (sample * 2) >= MAX_DIMENSION) sample *= 2
        return sample
    }

    private fun scaled(bitmap: Bitmap): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= MAX_DIMENSION) return bitmap
        val ratio = MAX_DIMENSION.toDouble() / largest
        return bitmap.scale(
            (bitmap.width * ratio).roundToInt().coerceAtLeast(1),
            (bitmap.height * ratio).roundToInt().coerceAtLeast(1),
        )
    }

    private fun orientationOf(file: File): Int =
        runCatching { ExifInterface(file.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) }
            .getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    private fun rotated(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private companion object {
        const val MAX_BYTES = 1_500_000
        const val MAX_DIMENSION = 1920
        const val START_QUALITY = 85
        const val MIN_QUALITY = 45
        const val QUALITY_STEP = 10
        const val MAX_SHRINK_ATTEMPTS = 3
        const val SHRINK = 0.75f
    }
}
