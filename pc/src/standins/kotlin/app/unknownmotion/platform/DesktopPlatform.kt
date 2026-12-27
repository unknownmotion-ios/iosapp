package app.unknownmotion.platform

import app.unknownmotion.R
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.asSkiaPath
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isAltPressed
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.isMetaPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.draw.drawBehind
import app.unknownmotion.desk.DeskFiles
import app.unknownmotion.fonts.composeFamily
import java.io.ByteArrayOutputStream
import java.io.InputStream

typealias Context = android.content.Context
typealias Uri = android.net.Uri
typealias Bitmap = android.graphics.Bitmap
typealias BitmapFactory = android.graphics.BitmapFactory
typealias Color = android.graphics.Color
typealias Matrix = android.graphics.Matrix
typealias Log = android.util.Log
typealias LruCache<K, V> = android.util.LruCache<K, V>
typealias SystemClock = android.os.SystemClock
typealias ContentResolver = android.content.ContentResolver
typealias Toast = android.widget.Toast

object ViewConfiguration {
    fun get(context: Context) = this
    val scaledTouchSlop = 8
    val scaledDoubleTapSlop = 50
    fun getLongPressTimeout() = 500
    fun getDoubleTapTimeout() = 300
    fun getTapTimeout() = 100
}

val LocalContext get() = androidx.compose.ui.platform.LocalContext

fun Bitmap.asImageBitmap(): ImageBitmap = image.toComposeImageBitmap()

private val astralReference = Regex("&#(?:[xX]([0-9A-Fa-f]{1,8})|([0-9]{1,8}));")

internal fun decodeAstralReferences(xml: String): String {
    if (!xml.contains("&#")) return xml
    return astralReference.replace(xml) { m ->
        val code = m.groupValues[1].takeIf { it.isNotEmpty() }?.toIntOrNull(16) ?: m.groupValues[2].toIntOrNull()
        if (code != null && code in 0x10000..0x10FFFF) String(Character.toChars(code)) else m.value
    }
}

private class AstralXmlParser : org.kxml2.io.KXmlParser() {
    override fun setInput(reader: java.io.Reader?) = super.setInput(reader?.let { java.io.StringReader(decodeAstralReferences(it.readText())) })
}

fun xmlParser(): org.xmlpull.v1.XmlPullParser = AstralXmlParser().apply {
    runCatching { setFeature(org.xmlpull.v1.XmlPullParser.FEATURE_PROCESS_NAMESPACES, true) }
    runCatching { setFeature(org.xmlpull.v1.XmlPullParser.FEATURE_PROCESS_DOCDECL, false) }
}

@Composable
fun BackHandler(enabled: Boolean = true, onBack: () -> Unit) = app.unknownmotion.desk.DeskBack.Handler(enabled, onBack)

fun versionName(context: Context): String = app.unknownmotion.desk.DeskInfo.version

@Composable
fun appVersion(): String = app.unknownmotion.desk.DeskInfo.version

@Composable
fun SceneSurface(engine: app.unknownmotion.engine.EngineThread, divisor: Int, size: IntSize, modifier: Modifier, stillKey: Any? = null, onView: (Any) -> Unit = {}) {
    remember(engine) { onView(engine); 0 }
    val token = remember { Any() }
    androidx.compose.runtime.DisposableEffect(engine, token) { onDispose { engine.detachDesktop(token) } }
    androidx.compose.runtime.DisposableEffect(engine, token, divisor, size) {
        engine.attachDesktop(token, divisor, size)
        onDispose {}
    }
    Box(modifier.drawBehind {
        val frame = engine.frame ?: return@drawBehind
        val box = this.size
        val s = minOf(box.width / frame.width, box.height / frame.height)
        val w = Math.round(frame.width * s)
        val h = Math.round(frame.height * s)
        drawImage(frame, dstOffset = IntOffset(Math.round((box.width - w) / 2), Math.round((box.height - h) / 2)), dstSize = IntSize(w, h))
    })
}

fun fontFamily(library: app.unknownmotion.fonts.FontLibrary, name: String) = library.composeFamily(name)

fun DrawScope.drawLiveStroke(path: DrawPath, filled: Boolean, color: Int, width: Float, opacity: Float, matrix: Matrix, eraser: Boolean, softness: Float = 0f) {
    val v = matrix.v
    val paint = org.jetbrains.skia.Paint().apply {
        isAntiAlias = true
        this.color = if (eraser) 0x66FFFFFF else androidx.compose.ui.graphics.Color(color).let { it.copy(alpha = it.alpha * opacity) }.toArgb()
        if (!filled) {
            mode = org.jetbrains.skia.PaintMode.STROKE
            strokeWidth = width
            strokeCap = org.jetbrains.skia.PaintStrokeCap.ROUND
            strokeJoin = org.jetbrains.skia.PaintStrokeJoin.ROUND
        }
        if (softness > 0f) maskFilter = org.jetbrains.skia.MaskFilter.makeBlur(org.jetbrains.skia.FilterBlurMode.NORMAL, softness)
    }
    drawIntoCanvas { canvas ->
        val c = canvas.nativeCanvas
        c.save()
        c.concat(org.jetbrains.skia.Matrix33(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8]))
        c.drawPath(path.path.asSkiaPath(), paint)
        c.restore()
    }
    paint.close()
}

suspend fun slotPicture(context: Context, uri: String, video: Boolean): ImageBitmap? = DeskFiles.thumbnail(uri, video, 288)

object ActivityResultContracts {
    fun OpenDocument() = androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    fun OpenMultipleDocuments() = androidx.activity.result.contract.ActivityResultContracts.OpenMultipleDocuments()
}

@Composable
fun <I, O> rememberLauncherForActivityResult(contract: androidx.activity.result.contract.ActivityResultContract<I, O>, onResult: (O) -> Unit) =
    androidx.activity.compose.rememberLauncherForActivityResult(contract, onResult)

internal fun android.media.MediaFormat.intOr(key: String, default: Int): Int = if (containsKey(key)) getInteger(key) else default
internal fun android.media.MediaFormat.numberOf(key: String): Number? = getNumber(key)
internal val android.media.MediaCodecInfo.hardware: Boolean get() = false
internal val android.media.MediaCodecInfo.alias: Boolean get() = false
internal val android.content.pm.PackageInfo.versionCodeLong: Long get() = versionCode.toLong()
internal fun android.media.MediaMetadataRetriever.scaledFrame(timeUs: Long, option: Int, width: Int, height: Int): Bitmap? = getScaledFrameAtTime(timeUs, option, width, height)

internal fun android.media.MediaMetadataRetriever.tileFrame(timeUs: Long, nearUs: Long, width: Int, height: Int): Bitmap? = tileAt(timeUs, nearUs, width, height)
internal fun webpFormat(lossless: Boolean) = if (lossless) android.graphics.Bitmap.CompressFormat.WEBP_LOSSLESS else android.graphics.Bitmap.CompressFormat.WEBP_LOSSY

class MediaPicker(private val launchBlock: () -> Unit) { fun launch() = launchBlock() }

@Composable
fun rememberVideosPicker(onResult: (List<Uri>) -> Unit): MediaPicker {
    val latest by rememberUpdatedState(onResult)
    return remember { MediaPicker { latest(DeskFiles.chooseFiles(media = true, multiple = true, videoOnly = true).map(Uri::fromFile)) } }
}

@Composable
fun rememberMediaPicker(videoOnly: Boolean = false, imageOnly: Boolean = false, onResult: (Uri?) -> Unit): MediaPicker {
    val latest by rememberUpdatedState(onResult)
    return remember(videoOnly, imageOnly) { MediaPicker { latest(DeskFiles.chooseOne(media = true, videoOnly = videoOnly, imageOnly = imageOnly)) } }
}

class DocumentPicker(private val launchBlock: () -> Unit) { fun launch() = launchBlock() }

@Composable
fun rememberDocumentPicker(onResult: (Uri?) -> Unit): DocumentPicker {
    val latest by rememberUpdatedState(onResult)
    return remember { DocumentPicker { latest(DeskFiles.chooseOne(media = false)) } }
}

fun wheel(onScroll: (delta: androidx.compose.ui.geometry.Offset, at: androidx.compose.ui.geometry.Offset, zoom: Boolean) -> Unit): Modifier =
    Modifier.composed {
        val latest by rememberUpdatedState(onScroll)
        Modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    if (event.type != PointerEventType.Scroll) continue
                    val change = event.changes.firstOrNull()?.takeUnless { it.isConsumed } ?: continue
                    latest(change.scrollDelta, change.position, event.keyboardModifiers.isCtrlPressed || event.keyboardModifiers.isMetaPressed)
                    change.consume()
                }
            }
        }
    }

fun previewWheel(onScroll: (delta: androidx.compose.ui.geometry.Offset, at: androidx.compose.ui.geometry.Offset, zoom: Boolean, alt: Boolean, shift: Boolean) -> Unit): Modifier =
    Modifier.composed {
        val latest by rememberUpdatedState(onScroll)
        Modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    if (event.type != PointerEventType.Scroll) continue
                    val change = event.changes.firstOrNull()?.takeUnless { it.isConsumed } ?: continue
                    val keys = event.keyboardModifiers
                    latest(change.scrollDelta, change.position, keys.isCtrlPressed || keys.isMetaPressed, keys.isAltPressed, keys.isShiftPressed)
                    change.consume()
                }
            }
        }
    }

fun makeBitmap(width: Int, height: Int): Bitmap = Bitmap.createBitmap(width, height)
fun recycleBitmap(bitmap: Bitmap) = bitmap.recycle()
fun exportWork(): Long = runCatching { app.unknownmotion.pc.engine.DesktopNative.worked() }.getOrDefault(0L)

fun encodeRgba(pixels: ByteArray, width: Int, height: Int, settings: app.unknownmotion.export.ExportSettings, reuse: Bitmap?, out: java.io.OutputStream) {
    val kind = settings.image
    val source = if (kind.alpha) pixels else app.unknownmotion.export.ImageEncode.flatten(pixels, settings.background, pixels)
    if (kind == app.unknownmotion.export.ImageKind.Bmp) return app.unknownmotion.export.ImageEncode.bmp(source, width, height, out)
    val webp = kind == app.unknownmotion.export.ImageKind.Webp || kind == app.unknownmotion.export.ImageKind.WebpLossless
    val data = if (webp) app.unknownmotion.pc.engine.DesktopNative.encodeWebp(source, width, height, if (kind.lossy) settings.imageQuality else 75, !kind.lossy) else {
        val format = if (kind == app.unknownmotion.export.ImageKind.Jpeg) org.jetbrains.skia.EncodedImageFormat.JPEG else org.jetbrains.skia.EncodedImageFormat.PNG
        val info = org.jetbrains.skia.ImageInfo(width, height, org.jetbrains.skia.ColorType.RGBA_8888, org.jetbrains.skia.ColorAlphaType.UNPREMUL)
        org.jetbrains.skia.Image.makeRaster(info, source, width * 4).use { image -> image.encodeToData(format, if (kind.lossy) settings.imageQuality else 100)?.use { it.bytes } }
    }
    app.unknownmotion.export.exportCheck(data != null) {
        app.unknownmotion.i18n.txt(app.unknownmotion.R.string.export_error_encode_image, app.unknownmotion.i18n.txt(kind.label))
    }
    out.write(data!!)
}

@Composable
fun ExportBars(dark: Boolean, running: Boolean) {
    remember { app.unknownmotion.export.DeskEncoders.seedReport(android.content.Desk.context) }
}

internal const val MAX_SHARED_PICTURES = 500

fun shareExport(context: Context, result: app.unknownmotion.export.ExportResult) = DeskFiles.reveal(result.uris)

fun stagedExportDir(context: Context): java.io.File? = null

fun stagedExportUri(context: Context, file: java.io.File): Uri = Uri.fromFile(file)

@Composable
fun ExportMediaPreview(kind: app.unknownmotion.export.ExportKind, uris: List<Uri>, large: Boolean = false, onTap: (() -> Unit)? = null, window: IntRange? = null) = app.unknownmotion.ui.export.DeskExportPreview(kind, uris, large, onTap, window)

fun effectsMessageOnHome() = false

fun exportScope(own: kotlinx.coroutines.CoroutineScope): kotlinx.coroutines.CoroutineScope = app.unknownmotion.export.DeskExports.scope

fun exportEngine(engine: app.unknownmotion.engine.EngineThread): app.unknownmotion.engine.EngineThread = app.unknownmotion.export.DeskExports.engine().also { engine.trimMemory() }

fun exportDone(result: app.unknownmotion.export.ExportResult) = app.unknownmotion.export.DeskExports.saved(result)

fun exportGpuPaused(): Boolean = false

const val platformSdk: Int = Int.MAX_VALUE

object PlatformFeatures {
    const val proxies = true
    const val desktop = true
    const val desktopAi = true
    const val ai = true
    val aiFaces = app.unknownmotion.desk.DeskOs.mac
    val dragPastEdge = app.unknownmotion.desk.DeskOs.mac || app.unknownmotion.desk.DeskOs.windows || app.unknownmotion.desk.DeskOs.x11
    const val timelineSideButtons = true
    const val camera = true
    const val tools = true
    const val physics = true
    const val userFiles = true
    const val linkFolders = true
    const val deviceSend = true
    val ffamp: Boolean by lazy { runCatching { app.unknownmotion.media.FfampNative.divxDecoder() }.isSuccess }
    val opticalFlow: Boolean by lazy { app.unknownmotion.media.FfampEngine.opticalFlow() }
    const val exportFolders = true
    const val graphicsChoice = false
}

fun textFieldFocused(): Boolean = app.unknownmotion.desk.DeskTyping.active > 0

fun weakComputer(): Boolean = app.unknownmotion.engine.GpuGuard.weak()

fun systemDark(context: Context): Boolean = app.unknownmotion.desk.DeskOs.systemDark()

@androidx.compose.runtime.Composable
fun systemDarkLive(): Boolean {
    val first = androidx.compose.runtime.remember { app.unknownmotion.desk.DeskOs.systemDark() }
    return androidx.compose.runtime.produceState(first) {
        while (true) {
            kotlinx.coroutines.delay(2000)
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { app.unknownmotion.desk.DeskOs.systemDark() }
        }
    }.value
}

fun Modifier.resizeCursor(horizontal: Boolean = true): Modifier =
    pointerHoverIcon(androidx.compose.ui.input.pointer.PointerIcon(java.awt.Cursor(if (horizontal) java.awt.Cursor.E_RESIZE_CURSOR else java.awt.Cursor.N_RESIZE_CURSOR)))

fun dragPastEdgeNow(horizontal: Boolean = true, vertical: Boolean = true) = app.unknownmotion.desk.DeskWrap.edges.arm(horizontal, vertical)

fun dragPastEdge(horizontal: Boolean = true, vertical: Boolean = true): Modifier = Modifier.pointerInput(horizontal, vertical) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
        if (down.type == androidx.compose.ui.input.pointer.PointerType.Mouse) dragPastEdgeNow(horizontal, vertical)
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun Hint(text: String, content: @Composable () -> Unit) = Hint(text, Modifier, content)

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun Hint(text: String, modifier: Modifier, content: @Composable () -> Unit) = androidx.compose.foundation.TooltipArea(
    tooltip = {
        androidx.compose.material3.Text(text, color = app.unknownmotion.ui.theme.Am.OnDark, fontSize = androidx.compose.ui.unit.TextUnit(12f, androidx.compose.ui.unit.TextUnitType.Sp),
            modifier = Modifier.background(app.unknownmotion.ui.theme.Am.Field, androidx.compose.foundation.shape.RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 4.dp))
    },
    modifier = modifier,
    delayMillis = 450,
) { content() }

fun linkFolderLabel(): String = app.unknownmotion.i18n.AppText.get(R.string.desk_link_folder)

val NameLabelWindow = androidx.compose.ui.window.PopupProperties(focusable = false)

fun libraryFolderName(uri: android.net.Uri): String? = app.unknownmotion.desk.DeskLibrary.folderOf(uri)?.let { it.name.ifEmpty { it.path } }

fun removeFromLibrary(uri: android.net.Uri, unlinkFolder: Boolean) = app.unknownmotion.desk.DeskLibrary.hide(uri, unlinkFolder)

fun linkMediaFolder() { app.unknownmotion.desk.DeskLibrary.chooseFolder()?.let { app.unknownmotion.desk.DeskLibrary.link(it) } }

fun libraryFilePath(uri: android.net.Uri): String = uri.toFile()?.path.orEmpty()

fun libraryFolders(): List<String> = app.unknownmotion.desk.DeskLibrary.folders.map { it.path }

fun pinnedLibraryFolders(): Set<String> = app.unknownmotion.desk.DeskLibrary.pinned.map { it.path }.toSet()

fun pinLibraryFolder(path: String, pin: Boolean) = app.unknownmotion.desk.DeskLibrary.pin(java.io.File(path), pin)

fun unlinkLibraryFolder(path: String) = app.unknownmotion.desk.DeskLibrary.unlink(java.io.File(path))

fun revealLibraryFolder(path: String) { app.unknownmotion.desk.DeskOs.reveal(java.io.File(path)) }

fun revealFolderLabel(): String = app.unknownmotion.desk.DeskOs.revealLabel

internal const val CAPTION_MODEL_NAME = "ggml-small-q8_0.bin"
internal const val CAPTION_MODEL_BYTES = 264_464_607L
internal fun loadCaptionLibrary() {
    app.unknownmotion.pc.engine.DesktopNative.hashCode()
    if (!app.unknownmotion.ai.DeskAiNative.captionCpu()) throw UnsatisfiedLinkError("Auto Captions needs a processor with AVX2")
}
internal fun captionCpuLevel(cpuinfo: String): Int = 0

internal fun captionTextHeight(fonts: app.unknownmotion.fonts.FontLibrary, text: String, font: String, size: Float, wrap: Int): Float {
    val measurer = androidx.compose.ui.text.TextMeasurer(androidx.compose.ui.text.font.createFontFamilyResolver(), androidx.compose.ui.unit.Density(1f), androidx.compose.ui.unit.LayoutDirection.Ltr)
    return measurer.measure(text, androidx.compose.ui.text.TextStyle(fontFamily = fonts.composeFamily(font), fontSize = androidx.compose.ui.unit.TextUnit(size * 3f, androidx.compose.ui.unit.TextUnitType.Sp), textAlign = androidx.compose.ui.text.style.TextAlign.Center), constraints = androidx.compose.ui.unit.Constraints(maxWidth = wrap.coerceAtLeast(1))).size.height.toFloat()
}

internal fun fontPreviewStyle(): androidx.compose.ui.text.PlatformTextStyle? = null

internal fun readPreviewPixel(surface: Any?, x: Float, y: Float, complete: (Int?) -> Unit) {
    val engine = surface as? app.unknownmotion.engine.EngineThread
    complete(engine?.pixelAt(x, y))
}

internal fun captionDownloadDescription(context: Context, name: String, bytes: Long) =
    context.getString(app.unknownmotion.R.string.platform_caption_download, name, app.unknownmotion.export.formatBytes(bytes))

class Speech(private val context: Context) {
    val noVoices: Int get() = app.unknownmotion.desk.DeskSpeech.noVoices
    suspend fun voices(): List<app.unknownmotion.ui.editor.SpeechVoice> = app.unknownmotion.desk.DeskSpeech.voices()
    fun preview(text: String, voice: app.unknownmotion.ui.editor.SpeechVoice, rate: Float, pitch: Float) = app.unknownmotion.desk.DeskSpeech.preview(text, voice, rate, pitch)
    suspend fun toFile(text: String, voice: app.unknownmotion.ui.editor.SpeechVoice, rate: Float, pitch: Float): Uri = app.unknownmotion.desk.DeskSpeech.toFile(text, voice, rate, pitch, app.unknownmotion.ai.aiFile(context, "wav"))
    fun close() = app.unknownmotion.desk.DeskSpeech.stop()
    companion object { val MAX_CHARS = 4000 }
}

@Composable
fun DialogStatusBarIcons(darkIcons: Boolean) {}

fun sheetDialogProperties() = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)

@androidx.compose.runtime.Composable
fun InstantSheet() {}

internal fun InputStream.readAtMost(limit: Int): ByteArray {
    val out = ByteArrayOutputStream(minOf(limit, 8192))
    val buffer = ByteArray(8192)
    while (out.size() < limit) {
        val n = read(buffer, 0, minOf(buffer.size, limit - out.size()))
        if (n < 0) break
        out.write(buffer, 0, n)
    }
    return out.toByteArray()
}

internal fun InputStream.readInto(target: ByteArray, offset: Int, length: Int): Int {
    var done = 0
    while (done < length) {
        val n = read(target, offset + done, length - done)
        if (n < 0) break
        done += n
    }
    return done
}

internal fun InputStream.drain() {
    val buffer = ByteArray(8192)
    while (true) if (read(buffer) < 0) return
}

internal fun fitBitmap(full: Bitmap, width: Int, height: Int): Bitmap {
    val scale = minOf(width.toFloat() / full.width, height.toFloat() / full.height)
    if (scale >= 1f) return full
    return Bitmap.createScaledBitmap(full, maxOf(1, Math.round(full.width * scale)), maxOf(1, Math.round(full.height * scale)), true)
}

internal fun sampledBitmap(maxSide: Int, open: () -> InputStream?): Bitmap? {
    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    open()?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val options = android.graphics.BitmapFactory.Options().apply { inSampleSize = maxOf(1, maxOf(bounds.outWidth, bounds.outHeight) / maxSide) }
    return open()?.use { BitmapFactory.decodeStream(it, null, options) }
}

internal class StorageAccess {
    fun ready(retry: () -> Unit): Boolean = true
    fun answered(allowed: Boolean) {}
}

@Composable
internal fun rememberStorageAccess(): StorageAccess = remember { StorageAccess() }

internal fun deviceSounds(context: Context): List<app.unknownmotion.audio.DeviceAudio> = app.unknownmotion.desk.DeskSounds.list(context)

internal fun readSoundCover(context: Context, source: app.unknownmotion.audio.SoundCoverSource, size: Int): Bitmap? =
    Uri.parse(source.uri).toFile()?.let { app.unknownmotion.media.FfampEngine.cover(it, size) }?.let { Bitmap(it) }

fun revealDeskFile(uri: android.net.Uri) { app.unknownmotion.desk.DeskFiles.reveal(listOf(uri)) }

internal fun loadNoiseLibrary() { app.unknownmotion.pc.engine.DesktopNative.hashCode() }

internal suspend fun desktopReverse(context: android.content.Context, layer: app.unknownmotion.model.Layer, media: app.unknownmotion.model.MediaDeclaration, progress: app.unknownmotion.ai.AiProgress): app.unknownmotion.ai.ReversedClip = app.unknownmotion.ai.desktopReverse(context, layer, media, progress)

internal suspend fun desktopVideoMatte(context: android.content.Context, layer: app.unknownmotion.model.Layer, media: app.unknownmotion.model.MediaDeclaration, side: Int, keep: List<app.unknownmotion.ai.Tap>, progress: app.unknownmotion.ai.AiProgress): app.unknownmotion.ai.VideoMatte = app.unknownmotion.ai.desktopVideoMatte(context, layer, media, side, keep, progress)

internal fun loadAiLibrary() { app.unknownmotion.pc.engine.DesktopNative.hashCode() }

internal suspend fun desktopRewriteVideo(context: android.content.Context, job: app.unknownmotion.ai.VideoJob, progress: app.unknownmotion.ai.AiProgress, work: app.unknownmotion.ai.FrameWork): app.unknownmotion.ai.AiMedia = app.unknownmotion.ai.desktopRewriteVideo(context, job, progress, work)

internal suspend fun desktopClipSmooth(context: android.content.Context, engine: app.unknownmotion.engine.EngineThread, layer: app.unknownmotion.model.Layer, media: app.unknownmotion.model.MediaDeclaration, fps: Int, smoothing: app.unknownmotion.export.Smoothing, progress: app.unknownmotion.ai.AiProgress): app.unknownmotion.ai.AiMedia = app.unknownmotion.ai.desktopClipSmooth(context, layer, media, fps, smoothing, engine, progress)

internal suspend fun desktopSlowmo(context: android.content.Context, engine: app.unknownmotion.engine.EngineThread?, uri: String, media: app.unknownmotion.model.MediaDeclaration, fromMs: Int, spanMs: Int, options: app.unknownmotion.ai.SlowmoOptions, upright: Boolean, progress: app.unknownmotion.ai.AiProgress): app.unknownmotion.ai.AiMedia = app.unknownmotion.ai.desktopSlowmo(context, uri, media, fromMs, spanMs, options, upright, engine, progress)

internal fun desktopFaces(argb: IntArray, width: Int, height: Int, turn: Int): List<app.unknownmotion.ai.FaceBox> = app.unknownmotion.ai.desktopFaces(argb, width, height, turn)

internal fun systemSubjects(argb: IntArray, width: Int, height: Int, orientation: Int): ByteArray? = app.unknownmotion.ai.macSubjects(argb, width, height, orientation)

internal fun desktopCutout(handle: Long, bitmap: android.graphics.Bitmap, size: Int): Int = app.unknownmotion.ai.DeskAiNative.cutout(handle, bitmap, size)

internal suspend fun desktopGifVideo(context: Context, uri: Uri): app.unknownmotion.media.GifVideo? = app.unknownmotion.media.convertDesktopGif(context, uri)

internal fun desktopFrameReader(context: Context, uri: String): app.unknownmotion.media.DesktopFrameInput = app.unknownmotion.media.DeskFrameReader(context, uri)

fun rawFrameImage(rgba: ByteArray, width: Int, height: Int): ImageBitmap = org.jetbrains.skia.Bitmap().apply {
    installPixels(org.jetbrains.skia.ImageInfo(width, height, org.jetbrains.skia.ColorType.RGBA_8888, org.jetbrains.skia.ColorAlphaType.UNPREMUL), rgba, width * 4)
    setImmutable()
}.asComposeImageBitmap()

fun playFrames(input: java.io.InputStream, width: Int, height: Int, show: (ImageBitmap) -> Boolean) {
    val info = org.jetbrains.skia.ImageInfo(width, height, org.jetbrains.skia.ColorType.RGBA_8888, org.jetbrains.skia.ColorAlphaType.UNPREMUL)
    val ring = Array(3) { org.jetbrains.skia.Bitmap() }
    val bytes = ByteArray(width * height * 4)
    var next = 0
    while (input.readNBytes(bytes, 0, bytes.size) == bytes.size) {
        val bitmap = ring[next]
        next = (next + 1) % ring.size
        bitmap.installPixels(info, bytes, width * 4)
        bitmap.setImmutable()
        if (!show(bitmap.asComposeImageBitmap())) return
    }
}

fun releaseFrameImage(image: ImageBitmap) {
    javax.swing.SwingUtilities.invokeLater { runCatching { image.asSkiaBitmap().close() } }
}

fun videoDownloader(): app.unknownmotion.tools.VideoFetcher = app.unknownmotion.tools.DeskVideoDownloader

fun bundleStore(context: android.content.Context, folder: String?): app.unknownmotion.export.ExportStore? =
    folder?.let { app.unknownmotion.export.BundleFolder(java.io.File(it)) }

fun folderLabel(context: android.content.Context, folder: String): String = homeShort(folder)

internal fun homeShort(folder: String): String {
    val home = System.getProperty("user.home").orEmpty().ifEmpty { return folder }
    val path = runCatching { java.nio.file.Path.of(folder).normalize() }.getOrNull() ?: return folder
    val base = java.nio.file.Path.of(home).normalize()
    if (app.unknownmotion.desk.DeskOs.windows || !path.startsWith(base)) return folder
    return if (path == base) "~" else "~/" + base.relativize(path).toString()
}

fun folderReachable(context: android.content.Context, folder: String): Boolean =
    java.io.File(folder).let { it.isDirectory && java.nio.file.Files.isWritable(it.toPath()) }

fun forgetFolder(context: android.content.Context, folder: String) = Unit

@androidx.compose.runtime.Composable
fun rememberFolderPicker(start: String?, title: String, onPicked: (String) -> Unit): () -> Unit {
    return { app.unknownmotion.desk.DeskPicker.openFolder(title)?.let { onPicked(it.absolutePath) } }
}

fun mediaTrouble(context: Context, uri: android.net.Uri): String? =
    uri.toFile()?.let { file -> runCatching { app.unknownmotion.media.MediaEngine.current.trouble(file) }.getOrNull() }?.let { context.getString(it) }

internal fun systemFontFamily(file: java.io.File): String? = android.graphics.fonts.SystemFonts.familyOf(file)

internal fun engineOpensFont(bytes: ByteArray, faces: Int): Boolean = try { app.unknownmotion.pc.engine.DesktopNative.fontOpens(bytes, faces) } catch (_: LinkageError) { true }

fun markLayerCopy() = app.unknownmotion.desk.DeskTransfer.markLayers()

fun layerCopyOnClipboard(context: Context?): Boolean = app.unknownmotion.desk.DeskTransfer.layersOnClipboard()

internal suspend fun clipboardMedia(context: Context): app.unknownmotion.ui.editor.Incoming? =
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { app.unknownmotion.desk.DeskTransfer.clipboard(mediaInbox(context)) }

fun mediaInbox(context: Context): java.io.File = java.io.File(context.filesDir, "pasted")

fun addToLibrary(uris: List<android.net.Uri>) = app.unknownmotion.desk.DeskLibrary.remember(uris.mapNotNull { it.toFile() })

internal suspend fun copyPictureToClipboard(context: Context, picture: java.io.File): Boolean = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
    val image = runCatching { javax.imageio.ImageIO.read(picture) }.getOrNull() ?: return@withContext false
    val files = listOf(picture)
    val transfer = object : java.awt.datatransfer.Transferable {
        override fun getTransferDataFlavors() = arrayOf(java.awt.datatransfer.DataFlavor.imageFlavor, java.awt.datatransfer.DataFlavor.javaFileListFlavor)
        override fun isDataFlavorSupported(flavor: java.awt.datatransfer.DataFlavor) = flavor in getTransferDataFlavors()
        override fun getTransferData(flavor: java.awt.datatransfer.DataFlavor): Any = when (flavor) {
            java.awt.datatransfer.DataFlavor.imageFlavor -> image
            java.awt.datatransfer.DataFlavor.javaFileListFlavor -> files
            else -> throw java.awt.datatransfer.UnsupportedFlavorException(flavor)
        }
    }
    runCatching { java.awt.Toolkit.getDefaultToolkit().systemClipboard.setContents(transfer, null) }.isSuccess
}

fun takeQrPhoto(onPhoto: (android.net.Uri) -> Unit): Boolean = false

fun clipboardPicture(context: android.content.Context): android.net.Uri? = runCatching {
    val board = java.awt.Toolkit.getDefaultToolkit().systemClipboard
    if (board.isDataFlavorAvailable(java.awt.datatransfer.DataFlavor.javaFileListFlavor)) {
        val files = board.getData(java.awt.datatransfer.DataFlavor.javaFileListFlavor) as List<*>
        val picture = files.filterIsInstance<java.io.File>().firstOrNull { it.extension.lowercase() in setOf("png", "jpg", "jpeg", "webp", "gif", "bmp", "heic") }
        if (picture != null) return android.net.Uri.fromFile(picture)
    }
    if (!board.isDataFlavorAvailable(java.awt.datatransfer.DataFlavor.imageFlavor)) return null
    val image = board.getData(java.awt.datatransfer.DataFlavor.imageFlavor) as java.awt.Image
    val w = image.getWidth(null)
    val h = image.getHeight(null)
    if (w <= 0 || h <= 0) return null
    val copy = java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB)
    copy.createGraphics().apply { drawImage(image, 0, 0, null); dispose() }
    val out = java.io.File(context.cacheDir, "clipboard-picture.png")
    javax.imageio.ImageIO.write(copy, "png", out)
    android.net.Uri.fromFile(out)
}.getOrNull()

internal fun encodeFrames(context: android.content.Context, out: java.io.File, width: Int, height: Int, fps: Float, count: Int, stopped: () -> Boolean, frame: (Int) -> IntArray): Boolean {
    val w = maxOf(2, width and 1.inv())
    val h = maxOf(2, height and 1.inv())
    val settings = app.unknownmotion.export.ExportSettings(minOf(w, h), kotlin.math.round(fps).toInt().coerceIn(1, 120), app.unknownmotion.export.Codec.H264)
    val encoder = app.unknownmotion.export.DeskEncoders.video(app.unknownmotion.export.Codec.H264).firstOrNull { app.unknownmotion.export.DeskEncoders.works(it, settings, w, h) } ?: return false
    val log = java.io.File.createTempFile("encode", ".log")
    val sink = try {
        app.unknownmotion.media.MediaEngine.current.videoExport(encoder, settings, w, h, null, out, log)
    } catch (t: Throwable) {
        log.delete()
        throw t
    }
    try {
        val bytes = ByteArray(w * h * 4)
        for (i in 0 until count) {
            if (stopped()) return false
            val argb = frame(i)
            for (y in 0 until h) for (x in 0 until w) {
                val c = argb[y * width + x]
                val at = (y * w + x) * 4
                bytes[at] = (c shr 16).toByte()
                bytes[at + 1] = (c shr 8).toByte()
                bytes[at + 2] = c.toByte()
                bytes[at + 3] = (c ushr 24).toByte()
            }
            sink.output.write(bytes)
        }
        return sink.finish()
    } finally {
        sink.close()
        log.delete()
    }
}

fun <T> withAutoReleasePool(block: () -> T): T = block()
