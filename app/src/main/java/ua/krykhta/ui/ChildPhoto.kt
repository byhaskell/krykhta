package ua.krykhta.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream

// Зберігаємо мініатюру в документі сім'ї: Firebase Storage на Spark для нових проєктів недоступний.
private const val PHOTO_PX = 256
private const val JPEG_QUALITY = 80

fun encodeChildPhoto(context: Context, uri: Uri): String {
    val source = decode(context, uri)
    val side = minOf(source.width, source.height)
    val square = Bitmap.createBitmap(source, (source.width - side) / 2, (source.height - side) / 2, side, side)
    val scaled = Bitmap.createScaledBitmap(square, PHOTO_PX, PHOTO_PX, true)
    val out = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
    return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}

fun decodeChildPhoto(photo: String): ImageBitmap {
    val bytes = Base64.decode(photo, Base64.NO_WRAP)
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size).asImageBitmap()
}

// ImageDecoder враховує EXIF-поворот; на API 26–27 його немає.
private fun decode(context: Context, uri: Uri): Bitmap =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            val scale = PHOTO_PX * 2f / minOf(info.size.width, info.size.height)
            if (scale < 1f) decoder.setTargetSize((info.size.width * scale).toInt(), (info.size.height * scale).toInt())
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    } else {
        context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it) }
    }
