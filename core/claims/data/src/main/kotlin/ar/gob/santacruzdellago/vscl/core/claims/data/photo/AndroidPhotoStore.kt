package ar.gob.santacruzdellago.vscl.core.claims.data.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import ar.gob.santacruzdellago.vscl.core.claims.domain.LocalPhoto
import ar.gob.santacruzdellago.vscl.core.claims.domain.PhotoStore
import ar.gob.santacruzdellago.vscl.core.common.dispatchers.DispatcherProvider
import ar.gob.santacruzdellago.vscl.core.common.error.asAppError
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext

/**
 * Copia la foto elegida al almacenamiento privado, reducida y recomprimida. Al volver a codificar el
 * bitmap se pierde el EXIF, incluida la ubicación GPS: al servidor llega solo la ubicación del pin.
 */
class AndroidPhotoStore(private val context: Context, private val dispatchers: DispatcherProvider) : PhotoStore {

    private val directory: File get() = File(context.filesDir, DIRECTORY).apply { mkdirs() }

    @Suppress("TooGenericExceptionCaught") // decodificar imágenes de terceros puede fallar de muchas formas
    override suspend fun import(source: String): Result<LocalPhoto> = withContext(dispatchers.io) {
        try {
            val bitmap = decode(Uri.parse(source)) ?: error("No se pudo leer la imagen")
            val file = File(directory, "${UUID.randomUUID()}.jpg")
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
            bitmap.recycle()
            Result.success(LocalPhoto(file.absolutePath))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e.asAppError())
        }
    }

    override suspend fun delete(photo: LocalPhoto) {
        withContext(dispatchers.io) { File(photo.path).takeIf { it.parentFile == directory }?.delete() }
    }

    private fun decode(uri: Uri): Bitmap? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        // ImageDecoder aplica la orientación del EXIF antes de descartarlo.
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            val (width, height) = targetSize(info.size.width, info.size.height)
            decoder.setTargetSize(width, height)
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    } else {
        decodeLegacy(uri)
    }

    /** Android 8: sin ImageDecoder. Se reduce en dos pasos (inSampleSize y escalado exacto). */
    private fun decodeLegacy(uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight) }
        val sampled =
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                ?: return null
        val (width, height) = targetSize(sampled.width, sampled.height)
        return if (width == sampled.width) sampled else Bitmap.createScaledBitmap(sampled, width, height, true)
    }

    companion object {
        const val MAX_SIDE = 1600
        const val JPEG_QUALITY = 80
        private const val DIRECTORY = "claim-photos"

        /** Tamaño final con el lado mayor ≤ [MAX_SIDE], sin agrandar. */
        fun targetSize(width: Int, height: Int): Pair<Int, Int> {
            val longest = max(width, height)
            if (longest <= MAX_SIDE) return width to height
            val scale = MAX_SIDE.toDouble() / longest
            return (width * scale).roundToInt() to (height * scale).roundToInt()
        }

        /** Mayor potencia de 2 que deja el lado mayor en al menos [MAX_SIDE]. */
        fun sampleSize(width: Int, height: Int): Int {
            var sample = 1
            while (max(width, height) / (sample * 2) >= MAX_SIDE) sample *= 2
            return sample
        }
    }
}
