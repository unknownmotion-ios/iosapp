package app.unknownmotion.ui.home

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.unknownmotion.library.ProjectQrMaxPictures
import app.unknownmotion.library.ProjectQrMaxSide
import app.unknownmotion.library.projectQrLinks
import app.unknownmotion.platform.Context
import app.unknownmotion.platform.rememberLauncherForActivityResult

internal class QrPicturePickers(val gallery: () -> Unit, val files: () -> Unit)

@Composable
internal fun rememberQrPicturePickers(onPictures: (List<Uri>) -> Unit): QrPicturePickers {
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(ProjectQrMaxPictures)) { if (it.isNotEmpty()) onPictures(it.take(ProjectQrMaxPictures)) }
    val files = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { if (it.isNotEmpty()) onPictures(it.take(ProjectQrMaxPictures)) }
    return QrPicturePickers(
        gallery = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        files = { files.launch(arrayOf("image/*")) },
    )
}

@Composable
internal fun projectQrDropTarget(enabled: Boolean, onPictures: (List<Uri>) -> Unit): Modifier = Modifier

internal fun readProjectQrPicture(context: Context, uri: Uri): List<String> {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    val longest = maxOf(bounds.outWidth, bounds.outHeight)
    if (longest <= 0) return emptyList()
    var sample = 1
    while (longest / sample > ProjectQrMaxSide * 3 / 2) sample *= 2
    val options = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) } ?: return emptyList()
    return try {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        projectQrLinks(pixels, width, height)
    } finally {
        bitmap.recycle()
    }
}
