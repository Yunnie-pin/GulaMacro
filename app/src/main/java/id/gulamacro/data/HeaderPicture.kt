package id.gulamacro.data

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt

/** The user's own picture for the header: a small copy, so the original may be moved or deleted. */
class HeaderPicture(private val file: File) {

    /** Returns false when the picture cannot be read or saved. ImageDecoder also turns photos the right way up. */
    @RequiresApi(Build.VERSION_CODES.P)
    fun save(resolver: ContentResolver, uri: Uri): Boolean = try {
        val picture = ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
            val size = sizeWithin(info.size.width, info.size.height)
            decoder.setTargetSize(size.first, size.second)
            // Pictures in graphics memory cannot be compressed.
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        val bytes = ByteArrayOutputStream().also { picture.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }
        file.writeAtomically(bytes.toByteArray())
        true
    } catch (e: IOException) {
        false
    } catch (e: SecurityException) {
        false
    }

    /** Null when there is no readable picture. */
    fun load(): Bitmap? = BitmapFactory.decodeFile(file.path)

    fun delete() {
        file.delete()
    }

    companion object {
        private const val LONGEST_SIDE = 1440
        private const val QUALITY = 80

        /** Keeps the shape and never enlarges. */
        internal fun sizeWithin(width: Int, height: Int, longest: Int = LONGEST_SIDE): Pair<Int, Int> {
            val scale = minOf(1f, longest / maxOf(width, height).toFloat())
            return (width * scale).roundToInt().coerceAtLeast(1) to (height * scale).roundToInt().coerceAtLeast(1)
        }
    }
}
