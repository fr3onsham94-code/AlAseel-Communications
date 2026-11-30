package com.alaseel.communications

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.view.View
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import java.util.zip.ZipFile
import javax.xml.parsers.DocumentBuilderFactory

private data class EpubChapter(val title: String, val html: String, val baseUrl: String)
private data class EpubBook(val title: String, val chapters: List<EpubChapter>)

@Composable
internal fun EbookReaderPage(url: String) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val path = remember(url) { runCatching { java.net.URI(url).path.orEmpty().lowercase() }.getOrDefault("") }
    val driveId = remember(url) { googleDriveFileId(url) }
    val type = when {
        path.endsWith(".pdf") -> "pdf"
        path.endsWith(".epub") -> "epub"
        driveId != null -> "drive"
        else -> "web"
    }
    var resolvedType by remember(url) { mutableStateOf(type) }
    var localFile by remember(url) { mutableStateOf<File?>(null) }
    var epub by remember(url) { mutableStateOf<EpubBook?>(null) }
    var error by remember(url) { mutableStateOf("") }
    var loading by remember(url) { mutableStateOf(true) }
    var pageIndex by remember(url) { mutableIntStateOf(0) }

    LaunchedEffect(url, type) {
        if (type == "web") {
            loading = false
        } else {
            loading = true
            error = ""
            try {
                val result = withContext(Dispatchers.IO) {
                    val cache = File(context.cacheDir, "ebooks")
                    cache.mkdirs()
                    val downloaded = downloadEbook(url, cache, driveId)
                    if (downloaded.second == "pdf") downloaded.first to null
                    else downloaded.first to extractEpub(downloaded.first, cache)
                }
                localFile = result.first
                epub = result.second
                resolvedType = if (result.second == null) "pdf" else "epub"
            } catch (e: Exception) {
                error = "تعذر فتح الكتاب: ${e.message ?: "تحقق من الرابط"}"
            } finally {
                loading = false
            }
        }
    }

    when {
        type == "web" -> PackageWebPage(url)
        loading -> Text("جارٍ تحميل الكتاب...", color = Color(0xFF0B3B36))
        error.isNotBlank() -> Text(error, color = Color(0xFFB3261E))
        resolvedType == "pdf" && localFile != null -> {
            val file = localFile!!
            Column(Modifier.fillMaxSize()) {
                var totalPages by remember(file) { mutableIntStateOf(0) }
                AndroidView(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    factory = { context -> PdfPageView(context, file).also { totalPages = it.pageCount } },
                    update = { it.showPage(pageIndex) }
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { pageIndex = (pageIndex - 1).coerceAtLeast(0) }, enabled = pageIndex > 0) { Text("السابقة") }
                    Text("${pageIndex + 1} / ${totalPages.coerceAtLeast(1)}", color = Color(0xFF0B3B36))
                    TextButton(onClick = { pageIndex = (pageIndex + 1).coerceAtMost(totalPages - 1) }, enabled = pageIndex < totalPages - 1) { Text("التالية") }
                }
            }
        }
        resolvedType == "epub" && epub != null -> {
            val book = epub!!
            Column(Modifier.fillMaxSize()) {
                Text(book.title, color = Color(0xFF0B3B36), style = MaterialTheme.typography.titleMedium)
                AndroidView(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    factory = { context ->
                        WebView(context).apply {
                            settings.javaScriptEnabled = false
                            settings.domStorageEnabled = false
                            settings.allowFileAccess = true
                            settings.allowContentAccess = false
                            webViewClient = WebViewClient()
                            val chapter = book.chapters.getOrNull(pageIndex) ?: book.chapters.first()
                            loadDataWithBaseURL(chapter.baseUrl, chapter.html, "text/html", "UTF-8", null)
                        }
                    },
                    update = { view ->
                        val chapter = book.chapters.getOrNull(pageIndex)
                        if (chapter != null && view.tag != pageIndex) {
                            view.tag = pageIndex
                            view.loadDataWithBaseURL(chapter.baseUrl, chapter.html, "text/html", "UTF-8", null)
                        }
                    }
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { pageIndex = (pageIndex - 1).coerceAtLeast(0) }, enabled = pageIndex > 0) { Text("الفصل السابق") }
                    Text("${pageIndex + 1} / ${book.chapters.size}", color = Color(0xFF0B3B36))
                    TextButton(onClick = { pageIndex = (pageIndex + 1).coerceAtMost(book.chapters.lastIndex) }, enabled = pageIndex < book.chapters.lastIndex) { Text("الفصل التالي") }
                }
            }
        }
    }
}

private fun googleDriveFileId(url: String): String? {
    if (!url.contains("drive.google.com", ignoreCase = true)) return null
    val uri = runCatching { java.net.URI(url) }.getOrNull() ?: return null
    val fromPath = Regex("/file/d/([A-Za-z0-9_-]+)").find(uri.path.orEmpty())?.groupValues?.getOrNull(1)
    val fromQuery = uri.rawQuery.orEmpty().split("&").mapNotNull {
        val parts = it.split("=", limit = 2)
        if (parts.size == 2 && parts[0] == "id") parts[1] else null
    }.firstOrNull()
    return (fromPath ?: fromQuery)?.takeIf { it.isNotBlank() }
}

private fun downloadEbook(url: String, cache: File, driveId: String?): Pair<File, String> {
    require(url.startsWith("https://")) { "يجب أن يكون رابط الكتاب آمناً HTTPS" }
    val downloadUrl = if (driveId != null)
        "https://drive.google.com/uc?export=download&id=$driveId"
    else url
    val baseName = Integer.toHexString(url.hashCode())
    val connection = URL(downloadUrl).openConnection().apply {
        connectTimeout = 20000
        readTimeout = 90000
        setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36")
    }
    val temp = File(cache, "$baseName.download")
    connection.getInputStream().use { input ->
        FileOutputStream(temp).use { output -> input.copyTo(output) }
    }
    require(temp.exists() && temp.length() > 0) { "الملف فارغ" }
    val header = ByteArray(8)
    val count = temp.inputStream().use { it.read(header) }
    val detectedType = when {
        count >= 4 && header[0] == 0x25.toByte() && header[1] == 0x50.toByte() &&
            header[2] == 0x44.toByte() && header[3] == 0x46.toByte() -> "pdf"
        count >= 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte() -> "epub"
        else -> {
            temp.delete()
            throw IllegalArgumentException("تعذر تنزيل الملف ككتاب. تأكد أن رابط Drive متاح لأي شخص لديه الرابط وأن الملف PDF أو EPUB")
        }
    }
    val destination = File(cache, "$baseName.$detectedType")
    if (destination.exists()) destination.delete()
    if (!temp.renameTo(destination)) {
        temp.copyTo(destination, overwrite = true)
        temp.delete()
    }
    return destination to detectedType
}

private fun extractEpub(file: File, cache: File): EpubBook {
    val destination = File(cache, "epub_${file.nameWithoutExtension}")
    if (!File(destination, ".ready").exists()) {
        destination.deleteRecursively()
        destination.mkdirs()
        ZipFile(file).use { zip ->
            val entries = zip.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                val out = File(destination, entry.name).canonicalFile
                require(out.path.startsWith(destination.canonicalPath + File.separator) || out == destination.canonicalFile) { "ملف EPUB غير صالح" }
                if (entry.isDirectory) out.mkdirs() else {
                    out.parentFile?.mkdirs()
                    zip.getInputStream(entry).use { input -> FileOutputStream(out).use { output -> input.copyTo(output) } }
                }
            }
        }
        File(destination, ".ready").writeText("ok")
    }
    val factory = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = true
        setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        setFeature("http://xml.org/sax/features/external-general-entities", false)
        setFeature("http://xml.org/sax/features/external-parameter-entities", false)
        setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
    }
    val container = factory.newDocumentBuilder().parse(File(destination, "META-INF/container.xml"))
    val opfPath = container.getElementsByTagNameNS("*", "rootfile").item(0).attributes.getNamedItem("full-path").nodeValue
    val opfFile = File(destination, opfPath)
    val opf = factory.newDocumentBuilder().parse(opfFile)
    val manifest = mutableMapOf<String, String>()
    val items = opf.getElementsByTagNameNS("*", "item")
    for (i in 0 until items.length) {
        val item = items.item(i)
        val id = item.attributes.getNamedItem("id")?.nodeValue ?: continue
        val href = item.attributes.getNamedItem("href")?.nodeValue ?: continue
        manifest[id] = href
    }
    val spine = opf.getElementsByTagNameNS("*", "itemref")
    val baseDir = opfFile.parentFile ?: destination
    val chapters = mutableListOf<EpubChapter>()
    for (i in 0 until spine.length) {
        val id = spine.item(i).attributes.getNamedItem("idref")?.nodeValue ?: continue
        val href = manifest[id] ?: continue
        val chapterFile = File(baseDir, java.net.URLDecoder.decode(href.substringBefore("#").substringBefore("?"), "UTF-8")).canonicalFile
        if (!chapterFile.path.startsWith(destination.canonicalPath + File.separator) || !chapterFile.isFile) continue
        val html = chapterFile.readText(Charsets.UTF_8)
        val title = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(html)?.groupValues?.getOrNull(1)?.replace(Regex("<[^>]+>"), "")?.trim()
            ?.takeIf { it.isNotBlank() } ?: "الفصل ${i + 1}"
        chapters += EpubChapter(title, html, "file://${chapterFile.parentFile?.absolutePath}/")
    }
    require(chapters.isNotEmpty()) { "لم يتم العثور على فصول قابلة للقراءة" }
    val title = opf.getElementsByTagNameNS("*", "title").item(0)?.textContent?.trim().orEmpty().ifBlank { file.nameWithoutExtension }
    return EpubBook(title, chapters)
}

private class PdfPageView(context: Context, file: File) : View(context) {
    private val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    private val renderer = PdfRenderer(descriptor)
    private var bitmap: Bitmap? = null
    private var currentPage = -1
    private var requestedPage = 0
    val pageCount: Int get() = renderer.pageCount

    fun showPage(index: Int) {
        if (index !in 0 until renderer.pageCount) return
        requestedPage = index
        if (index == currentPage || width <= 0 || height <= 0) return
        val page = renderer.openPage(index)
        val scale = minOf(width.toFloat() / page.width, height.toFloat() / page.height)
        val w = (page.width * scale).toInt().coerceAtLeast(1)
        val h = (page.height * scale).toInt().coerceAtLeast(1)
        val next = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        next.eraseColor(AndroidColor.WHITE)
        page.render(next, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        page.close()
        bitmap?.recycle()
        bitmap = next
        currentPage = index
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(AndroidColor.LTGRAY)
        bitmap?.let {
            val left = (width - it.width) / 2f
            val top = (height - it.height) / 2f
            canvas.drawBitmap(it, left, top, Paint(Paint.ANTI_ALIAS_FLAG))
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        currentPage = -1
        showPage(requestedPage)
    }

    override fun onDetachedFromWindow() {
        bitmap?.recycle()
        renderer.close()
        descriptor.close()
        super.onDetachedFromWindow()
    }
}
