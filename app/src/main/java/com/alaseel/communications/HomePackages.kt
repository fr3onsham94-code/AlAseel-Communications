package com.alaseel.communications

import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

internal data class HomePackage(
    val id: String,
    val parentId: String = "",
    val title: String,
    val description: String = "",
    val imageUrl: String = "",
    val targetUrl: String = "",
    val aspect: String = "portrait",
    val enabled: Boolean = true,
    val price: String = ""
) {
    fun toJson() = JSONObject()
        .put("id", id).put("parent_id", parentId)
        .put("title", title).put("description", description)
        .put("image_url", imageUrl).put("target_url", targetUrl)
        .put("aspect", aspect).put("enabled", enabled).put("price", price)

    companion object {
        fun fromJson(json: JSONObject) = HomePackage(
            id = json.optString("id").ifBlank { UUID.randomUUID().toString() },
            parentId = json.optString("parent_id"),
            title = json.optString("title"),
            description = json.optString("description"),
            imageUrl = json.optString("image_url"),
            targetUrl = json.optString("target_url"),
            aspect = json.optString("aspect", "portrait").takeIf { it in setOf("portrait", "square", "landscape", "rectangle") } ?: "portrait",
            enabled = json.optBoolean("enabled", true),
            price = json.optString("price")
        )
    }
}

internal fun defaultHomePackages() = listOf(
    HomePackage("quran", title = "القرآن الكريم", description = "قراءة القرآن الكريم", targetUrl = "https://quran.com/ar", aspect = "portrait"),
    HomePackage("hisn", title = "حصن المسلم", description = "الأذكار والأدعية", targetUrl = "https://www.hisnmuslim.com/", aspect = "portrait"),
    HomePackage("games", title = "شحن التطبيقات والألعاب", description = "باقات الشحن", aspect = "portrait"),
    HomePackage("telecom", title = "شركات الاتصالات", description = "خدمات الاتصالات", aspect = "portrait"),
    HomePackage("library", title = "مكتبة الطالب", description = "مستلزمات ومواد دراسية", aspect = "portrait")
)

internal fun packagesToJson(packages: List<HomePackage>) = JSONArray().apply {
    packages.forEach { put(it.toJson()) }
}

internal fun packagesFromJson(array: JSONArray): List<HomePackage> =
    (0 until array.length()).mapNotNull { array.optJSONObject(it)?.let(HomePackage::fromJson) }

private fun packageBranchIds(packages: List<HomePackage>, rootId: String): Set<String> {
    val result = mutableSetOf(rootId)
    var changed = true
    while (changed) {
        changed = false
        packages.filter { it.parentId in result }.forEach {
            if (result.add(it.id)) changed = true
        }
    }
    return result
}

@Composable
internal fun HomePackagesGrid(
    packages: List<HomePackage>,
    parentId: String = "",
    columns: Int,
    onOpen: (HomePackage) -> Unit,
    titleFontSize: Float = 15f, descriptionFontSize: Float = 11f,
    rectangleHeight: Float = 112f, rectangleImageSize: Float = 88f,
    rectangleTitleFontSize: Float = 17f, rectangleDescriptionFontSize: Float = 12f,
    rectangleShowImage: Boolean = true, rectangleTitleAlign: String = "وسط", rectangleDescriptionAlign: String = "وسط", rectangleClickable: Boolean = true
) {
    val visible = packages.filter { it.enabled && it.parentId == parentId }
    if (visible.isEmpty()) {
        Text("لا توجد باقات ضمن هذا القسم حالياً", color = Color(0xFF68736C), modifier = Modifier.padding(16.dp))
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        visible.filter { it.aspect != "rectangle" }.chunked(columns.coerceIn(2, 4)).forEach { line ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                line.forEach { item -> Box(Modifier.weight(1f)) { HomePackageCard(item, onClick = { onOpen(item) }, titleSize = titleFontSize, descriptionSize = descriptionFontSize) } }
                repeat((columns.coerceIn(2, 4) - line.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
            }
        }
        visible.filter { it.aspect == "rectangle" }.forEach { item ->
            HomePackageCard(item, onClick = { onOpen(item) }, rectangleHeight = rectangleHeight, rectangleImageSize = rectangleImageSize, titleSize = rectangleTitleFontSize, descriptionSize = rectangleDescriptionFontSize, showRectangleImage = rectangleShowImage, titleAlign = rectangleTitleAlign, descriptionAlign = rectangleDescriptionAlign, clickable = rectangleClickable)
        }
    }
}

@Composable
private fun HomePackageCard(item: HomePackage, onClick: () -> Unit, titleSize: Float = 15f, descriptionSize: Float = 11f, rectangleHeight: Float = 112f, rectangleImageSize: Float = 88f, showRectangleImage: Boolean = true, titleAlign: String = "وسط", descriptionAlign: String = "وسط", clickable: Boolean = true) {
    val rectangle = item.aspect == "rectangle"
    val ratio = when (item.aspect) { "square" -> 1f; "landscape" -> 1.55f; else -> 0.8f }
    Card(modifier = Modifier.fillMaxWidth().then(if (rectangle) Modifier.height(rectangleHeight.dp) else Modifier).then(if (!rectangle || clickable) Modifier.clickable(onClick = onClick) else Modifier), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(3.dp)) {
        if (rectangle) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                if (showRectangleImage) {
                    Box(Modifier.width(rectangleImageSize.dp).fillMaxHeight().background(Color(0xFF0B3B36)), contentAlignment = Alignment.Center) {
                        if (item.imageUrl.startsWith("https://")) AsyncImage(model = item.imageUrl, contentDescription = item.title, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        else Text("✦", color = Color(0xFFD8BD7A), fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    }
                }
                val titleTextAlign = when (titleAlign) { "يمين" -> androidx.compose.ui.text.style.TextAlign.End; "يسار" -> androidx.compose.ui.text.style.TextAlign.Start; else -> androidx.compose.ui.text.style.TextAlign.Center }
                val descriptionTextAlign = when (descriptionAlign) { "يمين" -> androidx.compose.ui.text.style.TextAlign.End; "يسار" -> androidx.compose.ui.text.style.TextAlign.Start; else -> androidx.compose.ui.text.style.TextAlign.Center }
                val titleHorizontal = when (titleAlign) { "يمين" -> Alignment.End; "يسار" -> Alignment.Start; else -> Alignment.CenterHorizontally }
                Column(Modifier.weight(1f).fillMaxHeight().padding(8.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = titleHorizontal) {
                    Text(item.title, modifier = Modifier.fillMaxWidth(), color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold, fontSize = titleSize.sp, maxLines = 3, textAlign = titleTextAlign)
                    if (item.price.isNotBlank()) Text(item.price, modifier = Modifier.fillMaxWidth(), color = Color(0xFF9A742B), fontSize = descriptionSize.sp, fontWeight = FontWeight.Bold, maxLines = 1, textAlign = descriptionTextAlign)
                    if (item.description.isNotBlank()) Text(item.description, modifier = Modifier.fillMaxWidth(), color = Color(0xFF68736C), fontSize = descriptionSize.sp, maxLines = 5, textAlign = descriptionTextAlign)
                }
            }
        } else {
            Column {
                Box(Modifier.fillMaxWidth().aspectRatio(ratio).background(Color(0xFF0B3B36)), contentAlignment = Alignment.Center) {
                    if (item.imageUrl.startsWith("https://")) AsyncImage(model = item.imageUrl, contentDescription = item.title, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else Text("✦", color = Color(0xFFD8BD7A), fontSize = 34.sp, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.fillMaxWidth().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(item.title, color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold, fontSize = titleSize.sp, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    if (item.price.isNotBlank()) Text(item.price, color = Color(0xFF9A742B), fontSize = descriptionSize.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    if (item.description.isNotBlank()) Text(item.description, color = Color(0xFF68736C), fontSize = descriptionSize.sp, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
        }
    }
}

@Composable
internal fun HomePackagesAdminSection(
    packages: List<HomePackage>,
    columns: Int,
    onColumns: (Int) -> Unit,
    onPackages: (List<HomePackage>) -> Unit,
    titleFontSize: Float = 15f, onTitleFontSize: (Float) -> Unit = {},
    descriptionFontSize: Float = 11f, onDescriptionFontSize: (Float) -> Unit = {},
    rectangleHeight: Float = 112f, onRectangleHeight: (Float) -> Unit = {},
    rectangleImageSize: Float = 88f, onRectangleImageSize: (Float) -> Unit = {},
    rectangleTitleFontSize: Float = 17f, onRectangleTitleFontSize: (Float) -> Unit = {},
    rectangleDescriptionFontSize: Float = 12f, onRectangleDescriptionFontSize: (Float) -> Unit = {},
    rectangleShowImage: Boolean = true, onRectangleShowImage: (Boolean) -> Unit = {}, rectangleTitleAlign: String = "وسط", onRectangleTitleAlign: (String) -> Unit = {}, rectangleDescriptionAlign: String = "وسط", onRectangleDescriptionAlign: (String) -> Unit = {}, rectangleClickable: Boolean = true, onRectangleClickable: (Boolean) -> Unit = {}
) {
    var selectedId by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var targetUrl by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var parentId by remember { mutableStateOf("") }
    var aspect by remember { mutableStateOf("portrait") }
    var enabled by remember { mutableStateOf(true) }
    var currentParentId by rememberSaveable { mutableStateOf("") }
    var editorExpanded by rememberSaveable { mutableStateOf(false) }
    var settingsPage by rememberSaveable { mutableStateOf("") }

    fun clearForParent(parent: String = currentParentId) {
        selectedId = ""
        title = ""
        description = ""
        imageUrl = ""
        targetUrl = ""
        price = ""
        parentId = parent
        aspect = "portrait"
        enabled = true
        editorExpanded = true
    }

    fun load(item: HomePackage) {
        selectedId = item.id
        title = item.title
        description = item.description
        imageUrl = item.imageUrl
        targetUrl = item.targetUrl
        price = item.price
        parentId = item.parentId
        aspect = item.aspect
        enabled = item.enabled
        editorExpanded = true
    }

    fun clearEditor() {
        selectedId = ""
        title = ""
        description = ""
        imageUrl = ""
        targetUrl = ""
        price = ""
        parentId = currentParentId
        aspect = "portrait"
        enabled = true
        editorExpanded = false
    }

    val currentItems = packages.filter { it.parentId == currentParentId }
    val currentFolder = packages.firstOrNull { it.id == currentParentId }

    if (settingsPage.isNotBlank()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = { settingsPage = "" }) { Text("رجوع لإعدادات الباقات") }
            Text(settingsPage, color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold)
            when (settingsPage) {
                "تنسيق النصوص" -> {
                    Text("حجم خط اسم الباقة: ${titleFontSize.toInt()} sp")
                    Slider(value = titleFontSize, onValueChange = onTitleFontSize, valueRange = 10f..28f)
                    Text("حجم خط الوصف: ${descriptionFontSize.toInt()} sp")
                    Slider(value = descriptionFontSize, onValueChange = onDescriptionFontSize, valueRange = 8f..22f)
                }
                "المستطيل" -> {
                    Text("ارتفاع المستطيل: ${rectangleHeight.toInt()} dp")
                    Slider(value = rectangleHeight, onValueChange = onRectangleHeight, valueRange = 80f..500f)
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("إظهار الصورة", modifier = Modifier.weight(1f)); Switch(checked = rectangleShowImage, onCheckedChange = onRectangleShowImage) }
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("فتح البطاقة عند الضغط", modifier = Modifier.weight(1f)); Switch(checked = rectangleClickable, onCheckedChange = onRectangleClickable) }
                    Text("موضع اسم الباقة")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("يمين", "وسط", "يسار").forEach { v -> FilterChip(selected = rectangleTitleAlign == v, onClick = { onRectangleTitleAlign(v) }, label = { Text(v) }) } }
                    Text("موضع الوصف")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("يمين", "وسط", "يسار").forEach { v -> FilterChip(selected = rectangleDescriptionAlign == v, onClick = { onRectangleDescriptionAlign(v) }, label = { Text(v) }) } }
                    Text("حجم الصورة: ${rectangleImageSize.toInt()} dp")
                    Slider(value = rectangleImageSize, onValueChange = onRectangleImageSize, valueRange = 55f..180f)
                    Text("حجم اسم الباقة: ${rectangleTitleFontSize.toInt()} sp")
                    Slider(value = rectangleTitleFontSize, onValueChange = onRectangleTitleFontSize, valueRange = 10f..28f)
                    Text("حجم الوصف والسعر: ${rectangleDescriptionFontSize.toInt()} sp")
                    Slider(value = rectangleDescriptionFontSize, onValueChange = onRectangleDescriptionFontSize, valueRange = 8f..22f)
                }
                else -> {
                    Text("عدد البطاقات في الصف: $columns", color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (2..4).forEach { count -> FilterChip(selected = columns == count, onClick = { onColumns(count) }, label = { Text("$count بطاقات") }) }
                    }
                }
            }
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("إعدادات عرض الباقات", color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold)
        OutlinedButton(onClick = { settingsPage = "تنسيق النصوص" }, modifier = Modifier.fillMaxWidth()) { Text("تنسيق النصوص وأحجام الخطوط") }
        OutlinedButton(onClick = { settingsPage = "المستطيل" }, modifier = Modifier.fillMaxWidth()) { Text("إعدادات شكل المستطيل") }
        OutlinedButton(onClick = { settingsPage = "تخطيط الشبكة" }, modifier = Modifier.fillMaxWidth()) { Text("تخطيط الشبكة وعدد البطاقات") }

        Text("إدارة الباقات حسب المستويات", color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold)
        if (currentParentId.isNotBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { currentParentId = currentFolder?.parentId.orEmpty(); clearEditor() }) {
                    Text("رجوع للمستوى السابق")
                }
                Text(
                    currentFolder?.title ?: "الباقات",
                    color = Color(0xFF0B3B36),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            Text(
                "الرئيسية  ←  " + generateSequence(currentFolder) { item ->
                    packages.firstOrNull { it.id == item.parentId }
                }.toList().asReversed().joinToString("  ←  ") { it.title },
                color = Color(0xFF68736C),
                fontSize = 11.sp
            )
        } else {
            Text("الباقات الرئيسية", color = Color(0xFF68736C), fontSize = 12.sp)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { clearForParent(currentParentId) }, modifier = Modifier.weight(1f)) {
                Text(if (currentParentId.isBlank()) "＋ إضافة باقة رئيسية" else "＋ إضافة باقة داخلية")
            }
            if (editorExpanded) {
                OutlinedButton(onClick = { clearEditor() }) { Text("إغلاق المحرر") }
            }
        }

        if (editorExpanded) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F7F2)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (selectedId.isBlank()) "إضافة باقة جديدة" else "تعديل الباقة",
                        color = Color(0xFF0B3B36),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "الموقع: " + (packages.firstOrNull { it.id == parentId }?.title ?: "الباقات الرئيسية"),
                        color = Color(0xFF68736C),
                        fontSize = 11.sp
                    )
                    OutlinedTextField(title, { title = it }, label = { Text("اسم الباقة") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(description, { description = it }, label = { Text("وصف مختصر") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(imageUrl, { imageUrl = it }, label = { Text("رابط صورة البوستر (HTTPS)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(targetUrl, { targetUrl = it }, label = { Text("رابط صفحة أو كتاب PDF / EPUB") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(price, { price = it }, label = { Text("السعر (اختياري) — مثال: 150$ أو 250,000 ل.س") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Text("شكل البطاقة", color = Color(0xFF0B3B36))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("portrait" to "بوستر", "square" to "مربع", "landscape" to "عريض", "rectangle" to "مستطيل").forEach { (key, label) ->
                            FilterChip(selected = aspect == key, onClick = { aspect = key }, label = { Text(label) })
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("إظهار الباقة", modifier = Modifier.weight(1f), color = Color(0xFF0B3B36))
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            if (title.isNotBlank()) {
                                val item = HomePackage(
                                    id = selectedId.ifBlank { UUID.randomUUID().toString() },
                                    parentId = if (selectedId.isBlank()) parentId else packages.firstOrNull { it.id == selectedId }?.parentId ?: parentId,
                                    title = title.trim(),
                                    description = description.trim(),
                                    imageUrl = imageUrl.trim(),
                                    targetUrl = targetUrl.trim(),
                                    aspect = aspect,
                                    enabled = enabled,
                                    price = price.trim()
                                )
                                onPackages(if (selectedId.isBlank()) packages + item else packages.map { if (it.id == selectedId) item else it })
                                clearEditor()
                            }
                        }) { Text(if (selectedId.isBlank()) "إضافة الباقة" else "حفظ التعديلات") }
                        OutlinedButton(onClick = { clearEditor() }) { Text("إلغاء") }
                    }
                }
            }
        }

        if (currentItems.isEmpty()) {
            Text(
                if (currentParentId.isBlank()) "لا توجد باقات رئيسية بعد. أضف أول باقة للبدء." else "هذا القسم فارغ حالياً. يمكنك إضافة باقة داخلية.",
                color = Color(0xFF68736C),
                fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 10.dp)
            )
        } else {
            currentItems.forEach { item ->
                val childCount = (packageBranchIds(packages, item.id).size - 1).coerceAtLeast(0)
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF1F0EA)).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            currentParentId = item.id
                            clearEditor()
                        },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(item.title, color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold)
                            Text(
                                "$childCount باقة ضمن هذا القسم  •  " + if (item.enabled) "ظاهرة" else "مخفية",
                                color = Color(0xFF68736C),
                                fontSize = 10.sp
                            )
                        }
                        Text("فتح  ←", color = Color(0xFF9A742B), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { load(item) }) { Text("تعديل") }
                        TextButton(onClick = { currentParentId = item.id; clearForParent(item.id) }) { Text("＋ داخلية") }
                        TextButton(onClick = {
                            val branch = packageBranchIds(packages, item.id)
                            onPackages(packages.filterNot { it.id in branch })
                            if (selectedId in branch) clearEditor()
                        }) { Text("حذف") }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PackageWebPage(url: String) {
    if (!url.startsWith("https://")) {
        Text("رابط الباقة غير مضبوط. يمكن للمدير إضافته من لوحة الإدارة.", color = Color(0xFF0B3B36))
        return
    }
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                webViewClient = WebViewClient()
                loadUrl(url)
            }
        },
        update = { view -> if (view.url != url) view.loadUrl(url) }
    )
}
