package com.alaseel.communications

import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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

internal data class BookCatalogItem(val id: String, val title: String, val description: String = "", val imageUrl: String = "", val fileUrl: String = "", val enabled: Boolean = true, val aspect: String = "portrait") {
    fun toJson() = JSONObject().put("id", id).put("title", title).put("description", description).put("image_url", imageUrl).put("file_url", fileUrl).put("enabled", enabled).put("aspect", aspect)
    companion object {
        fun fromJson(json: JSONObject) = BookCatalogItem(json.optString("id").ifBlank { UUID.randomUUID().toString() }, json.optString("title"), json.optString("description"), json.optString("image_url"), json.optString("file_url"), json.optBoolean("enabled", true), json.optString("aspect", "portrait").takeIf { it in setOf("portrait", "square", "landscape", "rectangle") } ?: "portrait")
    }
}
internal fun booksToJson(books: List<BookCatalogItem>) = JSONArray().apply { books.forEach { put(it.toJson()) } }
internal fun booksFromJson(array: JSONArray) = (0 until array.length()).mapNotNull { array.optJSONObject(it)?.let(BookCatalogItem::fromJson) }

internal data class AppCatalogItem(val id: String, val title: String, val description: String = "", val imageUrl: String = "", val targetUrl: String = "", val enabled: Boolean = true, val cardType: String = "normal", val rechargeUnitLabel: String = "كونزة", val rechargeUnitQuantity: Double = 1000.0, val rechargeUsdPerUnit: Double? = null, val catalogType: String = "application", val aspect: String = "portrait", val priceUsd: String = "", val showPriceByDollarRate: Boolean = true, val showOrderButton: Boolean = true, val cardClickable: Boolean = true, val rectangleHeight: Float = 112f, val rectangleImageSize: Float = 88f, val rectangleTitleFontSize: Float = 17f, val rectangleDescriptionFontSize: Float = 12f, val rectangleShowImage: Boolean = true, val rectangleTitleAlign: String = "وسط", val rectangleDescriptionAlign: String = "وسط", val rectanglePriceAlign: String = "وسط", val rectangleOrderPosition: String = "bottom", val specificationsJson: String = "", val techApiSlug: String = "") {
    fun toJson() = JSONObject().put("id", id).put("title", title).put("description", description).put("image_url", imageUrl).put("target_url", targetUrl).put("enabled", enabled).put("card_type", cardType).put("recharge_unit_label", rechargeUnitLabel).put("recharge_unit_quantity", rechargeUnitQuantity).put("recharge_usd_per_unit", rechargeUsdPerUnit).put("catalog_type", catalogType).put("aspect", aspect).put("price_usd", priceUsd).put("show_price_by_dollar_rate", showPriceByDollarRate).put("show_order_button", showOrderButton).put("card_clickable", cardClickable).put("rectangle_height_dp", rectangleHeight).put("rectangle_image_size_dp", rectangleImageSize).put("rectangle_title_font_size_sp", rectangleTitleFontSize).put("rectangle_description_font_size_sp", rectangleDescriptionFontSize).put("rectangle_show_image", rectangleShowImage).put("rectangle_title_align", rectangleTitleAlign).put("rectangle_description_align", rectangleDescriptionAlign).put("rectangle_price_align", rectanglePriceAlign).put("rectangle_order_position", rectangleOrderPosition).put("specifications_json", specificationsJson).put("tech_api_slug", techApiSlug)
    companion object {
        fun fromJson(json: JSONObject) = AppCatalogItem(json.optString("id").ifBlank { UUID.randomUUID().toString() }, json.optString("title"), json.optString("description"), json.optString("image_url"), json.optString("target_url"), json.optBoolean("enabled", true), json.optString("card_type", "normal").takeIf { it in setOf("normal", "recharge") } ?: "normal", json.optString("recharge_unit_label", "كونزة"), json.optDouble("recharge_unit_quantity", 1000.0).takeIf { it.isFinite() && it > 0 } ?: 1000.0, json.optDouble("recharge_usd_per_unit", Double.NaN).takeIf { it.isFinite() && it > 0 }, json.optString("catalog_type", "application").takeIf { it in setOf("application", "device", "accessory") } ?: "application", json.optString("aspect", "portrait").takeIf { it in setOf("portrait", "square", "landscape", "rectangle") } ?: "portrait", json.optString("price_usd"), json.optBoolean("show_price_by_dollar_rate", true), json.optBoolean("show_order_button", true), json.optBoolean("card_clickable", true), json.optDouble("rectangle_height_dp", 112.0).toFloat().coerceIn(60f, 300f), json.optDouble("rectangle_image_size_dp", 88.0).toFloat().coerceIn(40f, 180f), json.optDouble("rectangle_title_font_size_sp", 17.0).toFloat().coerceIn(10f, 28f), json.optDouble("rectangle_description_font_size_sp", 12.0).toFloat().coerceIn(8f, 22f), json.optBoolean("rectangle_show_image", true), json.optString("rectangle_title_align", "وسط").takeIf { it in setOf("يمين", "وسط", "يسار") } ?: "وسط", json.optString("rectangle_description_align", "وسط").takeIf { it in setOf("يمين", "وسط", "يسار") } ?: "وسط", json.optString("rectangle_price_align", "وسط").takeIf { it in setOf("يمين", "وسط", "يسار") } ?: "وسط", json.optString("rectangle_order_position", "bottom").takeIf { it in setOf("bottom", "right", "left") } ?: "bottom", json.optString("specifications_json"), json.optString("tech_api_slug"))
    }
}
internal fun appsToJson(apps: List<AppCatalogItem>) = JSONArray().apply { apps.forEach { put(it.toJson()) } }
internal fun appsFromJson(array: JSONArray) = (0 until array.length()).mapNotNull { array.optJSONObject(it)?.let(AppCatalogItem::fromJson) }

internal data class HomePackage(
    val id: String,
    val parentId: String = "",
    val title: String,
    val description: String = "",
    val imageUrl: String = "",
    val targetUrl: String = "",
    val aspect: String = "portrait",
    val enabled: Boolean = true,
    val price: String = "",
    val cardType: String = "normal",
    val rechargeUnitLabel: String = "كونزة",
    val rechargeUnitQuantity: Double = 1000.0,
    val rechargeUsdPerUnit: Double? = null,
    val rectangleHeight: Float? = null,
    val rectangleImageSize: Float? = null,
    val rectangleTitleFontSize: Float? = null,
    val rectangleDescriptionFontSize: Float? = null,
    val rectangleShowImage: Boolean? = null,
    val rectangleTitleAlign: String? = null,
    val rectangleDescriptionAlign: String? = null,
    val rectanglePriceAlign: String? = null,
    val rectangleClickable: Boolean? = null,
    val cardClickable: Boolean = true,
    val rectangleOrderPosition: String = "bottom",
    val showOrderButton: Boolean = true,
    val catalogAppId: String = "",
    val catalogBookId: String = "",
    val columnsPerRow: Int = 0,
    val autoPriceFromDollar: Boolean = false,
    val priceUsd: String = "",
    val catalogType: String = "",
    val specificationsJson: String = "",
    val techApiSlug: String = ""
) {
    fun toJson() = JSONObject()
        .put("id", id).put("parent_id", parentId)
        .put("title", title).put("description", description)
        .put("image_url", imageUrl).put("target_url", targetUrl)
        .put("aspect", aspect).put("enabled", enabled).put("price", price)
        .put("card_type", cardType).put("recharge_unit_label", rechargeUnitLabel)
        .put("recharge_unit_quantity", rechargeUnitQuantity)
        .put("recharge_usd_per_unit", rechargeUsdPerUnit)
        .put("recharge_usd_per_1000", rechargeUsdPerUnit?.let { it * 1000.0 / rechargeUnitQuantity })
        .put("rectangle_height_dp", rectangleHeight).put("rectangle_image_size_dp", rectangleImageSize)
        .put("rectangle_title_font_size_sp", rectangleTitleFontSize).put("rectangle_description_font_size_sp", rectangleDescriptionFontSize)
        .put("rectangle_show_image", rectangleShowImage).put("rectangle_title_align", rectangleTitleAlign)
        .put("rectangle_description_align", rectangleDescriptionAlign).put("rectangle_price_align", rectanglePriceAlign).put("rectangle_clickable", rectangleClickable)
        .put("card_clickable", cardClickable)
        .put("rectangle_order_position", rectangleOrderPosition)
        .put("show_order_button", showOrderButton).put("catalog_app_id", catalogAppId).put("catalog_book_id", catalogBookId)
        .put("columns_per_row", columnsPerRow)
        .put("auto_price_from_dollar", autoPriceFromDollar).put("price_usd", priceUsd)
        .put("catalog_type", catalogType).put("specifications_json", specificationsJson).put("tech_api_slug", techApiSlug)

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
            price = json.optString("price"),
            cardType = json.optString("card_type", "normal").takeIf { it in setOf("normal", "recharge") } ?: "normal",
            rechargeUnitLabel = json.optString("recharge_unit_label", "كونزة"),
            rechargeUnitQuantity = json.optDouble("recharge_unit_quantity", 1000.0).takeIf { it.isFinite() && it > 0.0 } ?: 1000.0,
            rechargeUsdPerUnit = json.optDouble("recharge_usd_per_unit", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
                ?: json.optDouble("recharge_usd_per_1000", Double.NaN).takeIf { it.isFinite() && it > 0.0 },
            rectangleHeight = json.optDouble("rectangle_height_dp", Double.NaN).toFloat().takeIf { it.isFinite() && it in 5f..500f },
            rectangleImageSize = json.optDouble("rectangle_image_size_dp", Double.NaN).toFloat().takeIf { it.isFinite() && it in 55f..180f },
            rectangleTitleFontSize = json.optDouble("rectangle_title_font_size_sp", Double.NaN).toFloat().takeIf { it.isFinite() && it in 10f..28f },
            rectangleDescriptionFontSize = json.optDouble("rectangle_description_font_size_sp", Double.NaN).toFloat().takeIf { it.isFinite() && it in 8f..22f },
            rectangleShowImage = if (json.has("rectangle_show_image") && !json.isNull("rectangle_show_image")) json.optBoolean("rectangle_show_image") else null,
            rectangleTitleAlign = json.optString("rectangle_title_align").takeIf { it in setOf("يمين", "وسط", "يسار") },
            rectangleDescriptionAlign = json.optString("rectangle_description_align").takeIf { it in setOf("يمين", "وسط", "يسار") },
            rectanglePriceAlign = json.optString("rectangle_price_align").takeIf { it in setOf("يمين", "وسط", "يسار") },
            rectangleClickable = if (json.has("rectangle_clickable") && !json.isNull("rectangle_clickable")) json.optBoolean("rectangle_clickable") else null,
            cardClickable = if (json.has("card_clickable")) json.optBoolean("card_clickable", true) else json.optBoolean("rectangle_clickable", true),
            rectangleOrderPosition = json.optString("rectangle_order_position", "bottom").takeIf { it in setOf("bottom", "right", "left") } ?: "bottom",
            showOrderButton = json.optBoolean("show_order_button", true),
            catalogAppId = json.optString("catalog_app_id"),
            catalogBookId = json.optString("catalog_book_id"),
            columnsPerRow = json.optInt("columns_per_row", 0).takeIf { it in 2..5 } ?: 0,
            autoPriceFromDollar = json.optBoolean("auto_price_from_dollar", false),
            priceUsd = json.optString("price_usd"),
            catalogType = json.optString("catalog_type"),
            specificationsJson = json.optString("specifications_json"),
            techApiSlug = json.optString("tech_api_slug")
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
    onOrder: (HomePackage) -> Unit = {},
    titleFontSize: Float = 15f, descriptionFontSize: Float = 11f,
    rectangleHeight: Float = 112f, rectangleImageSize: Float = 88f,
    rectangleTitleFontSize: Float = 17f, rectangleDescriptionFontSize: Float = 12f,
    rectangleShowImage: Boolean = true, rectangleTitleAlign: String = "وسط", rectangleDescriptionAlign: String = "وسط", rectangleClickable: Boolean = true,
    showOrderButton: Boolean = true,
    dollarRate: Double = 0.0
) {
    val visible = packages.filter { it.enabled && it.parentId == parentId }
    val effectiveColumns = packages.firstOrNull { it.id == parentId }?.columnsPerRow?.takeIf { it in 2..5 } ?: columns.coerceIn(2, 5)
    if (visible.isEmpty()) {
        Text("لا توجد باقات ضمن هذا القسم حالياً", color = Color(0xFF68736C), modifier = Modifier.padding(16.dp))
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        visible.filter { it.aspect != "rectangle" }.chunked(effectiveColumns).forEach { line ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                line.forEach { item ->
                    val hasChildren = packages.any { it.enabled && it.parentId == item.id }
                    Box(Modifier.weight(1f)) {
                        HomePackageCard(item, onClick = { onOpen(item) }, onOrder = if (item.showOrderButton && item.cardType == "normal" && !hasChildren) ({ onOrder(item) }) else null, titleSize = titleFontSize, descriptionSize = descriptionFontSize, clickable = item.cardClickable, dollarRate = dollarRate)
                    }
                }
                repeat((effectiveColumns - line.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
            }
        }
        visible.filter { it.aspect == "rectangle" }.forEach { item ->
            val hasChildren = packages.any { it.enabled && it.parentId == item.id }
            HomePackageCard(item, onClick = { onOpen(item) }, onOrder = if (item.showOrderButton && item.cardType == "normal" && !hasChildren) ({ onOrder(item) }) else null, rectangleHeight = item.rectangleHeight ?: rectangleHeight, rectangleImageSize = item.rectangleImageSize ?: rectangleImageSize, titleSize = item.rectangleTitleFontSize ?: rectangleTitleFontSize, descriptionSize = item.rectangleDescriptionFontSize ?: rectangleDescriptionFontSize, showRectangleImage = item.rectangleShowImage ?: rectangleShowImage, titleAlign = item.rectangleTitleAlign ?: rectangleTitleAlign, descriptionAlign = item.rectangleDescriptionAlign ?: rectangleDescriptionAlign, priceAlign = item.rectanglePriceAlign ?: "وسط", clickable = item.cardClickable, orderPosition = item.rectangleOrderPosition, dollarRate = dollarRate)
        }
    }
}

@Composable
internal fun PackageSettingDropdown(
    label: String,
    selected: String,
    options: List<Pair<String, String>>,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.first == selected }?.second ?: selected
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = Color(0xFF0B3B36), fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Box {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(selectedLabel, modifier = Modifier.weight(1f), color = Color(0xFF0B3B36))
                    Text("⌄", color = Color(0xFF0B3B36), fontSize = 18.sp)
                }
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { (value, title) ->
                    DropdownMenuItem(text = { Text(title) }, onClick = {
                        onSelected(value)
                        expanded = false
                    })
                }
            }
        }
    }
}

@Composable
private fun PackagePriceDisplay(item: HomePackage, dollarRate: Double, fontSize: Float, textAlign: androidx.compose.ui.text.style.TextAlign) {
    if (item.autoPriceFromDollar) {
        val usd = item.priceUsd.replace(',', '.').toBigDecimalOrNull()
        if (usd != null && usd > java.math.BigDecimal.ZERO) {
            val local = usd.multiply(java.math.BigDecimal.valueOf(dollarRate)).setScale(0, java.math.RoundingMode.HALF_UP)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = when (textAlign) {
                    androidx.compose.ui.text.style.TextAlign.End -> Alignment.End
                    androidx.compose.ui.text.style.TextAlign.Start -> Alignment.Start
                    else -> Alignment.CenterHorizontally
                },
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text("${java.text.DecimalFormat("0.##").format(usd)} $", modifier = Modifier.fillMaxWidth(), color = Color(0xFF0B3B36), fontSize = (fontSize + 2f).sp, fontWeight = FontWeight.Bold, maxLines = 1, textAlign = textAlign)
                Text("${java.text.DecimalFormat("#,##0").format(local)} ل.س", modifier = Modifier.fillMaxWidth(), color = Color(0xFF9A742B), fontSize = fontSize.sp, fontWeight = FontWeight.Bold, maxLines = 1, textAlign = textAlign)
            }
        }
    } else if (item.priceUsd.replace(',', '.').toBigDecimalOrNull()?.let { it > java.math.BigDecimal.ZERO } == true) {
        Text("${item.priceUsd.replace(',', '.')} $", modifier = Modifier.fillMaxWidth(), color = Color(0xFF0B3B36), fontSize = (fontSize + 2f).sp, fontWeight = FontWeight.Bold, maxLines = 1, textAlign = textAlign)
    } else if (item.price.isNotBlank()) {
        Text(item.price, modifier = Modifier.fillMaxWidth(), color = Color(0xFF9A742B), fontSize = fontSize.sp, fontWeight = FontWeight.Bold, maxLines = 1, textAlign = textAlign)
    }
}

@Composable
private fun HomePackageCard(item: HomePackage, onClick: () -> Unit, onOrder: (() -> Unit)? = null, titleSize: Float = 15f, descriptionSize: Float = 11f, rectangleHeight: Float = 112f, rectangleImageSize: Float = 88f, showRectangleImage: Boolean = true, titleAlign: String = "وسط", descriptionAlign: String = "وسط", priceAlign: String = "وسط", clickable: Boolean = true, orderPosition: String = "bottom", dollarRate: Double = 0.0) {
    val rectangle = item.aspect == "rectangle"
    val ratio = when (item.aspect) { "square" -> 1f; "landscape" -> 1.55f; else -> 0.8f }
    Card(modifier = Modifier.fillMaxWidth().then(if (rectangle) Modifier.height(rectangleHeight.dp) else Modifier).then(if (clickable) Modifier.clickable(onClick = onClick) else Modifier), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(3.dp)) {
        if (rectangle) {
            Box(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxSize().padding(start = if (orderPosition == "right" && onOrder != null) 76.dp else 0.dp, end = if (orderPosition == "left" && onOrder != null) 76.dp else 0.dp), verticalAlignment = Alignment.CenterVertically) {
                if (showRectangleImage) {
                    Box(Modifier.width(rectangleImageSize.dp).fillMaxHeight().background(Color(0xFF0B3B36)), contentAlignment = Alignment.Center) {
                        if (item.imageUrl.startsWith("https://")) AsyncImage(model = item.imageUrl, contentDescription = item.title, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        else Text("✦", color = Color(0xFFD8BD7A), fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    }
                }
                val titleTextAlign = when (titleAlign) { "يمين" -> androidx.compose.ui.text.style.TextAlign.End; "يسار" -> androidx.compose.ui.text.style.TextAlign.Start; else -> androidx.compose.ui.text.style.TextAlign.Center }
                val descriptionTextAlign = when (descriptionAlign) { "يمين" -> androidx.compose.ui.text.style.TextAlign.End; "يسار" -> androidx.compose.ui.text.style.TextAlign.Start; else -> androidx.compose.ui.text.style.TextAlign.Center }
                val titleHorizontal = Alignment.CenterHorizontally
                Column(Modifier.weight(1f).fillMaxHeight().padding(8.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = titleHorizontal) {
                    Text(item.title, modifier = Modifier.fillMaxWidth(), color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold, fontSize = titleSize.sp, maxLines = 3, textAlign = titleTextAlign)
                    PackagePriceDisplay(item, dollarRate, descriptionSize, when (priceAlign) { "يمين" -> androidx.compose.ui.text.style.TextAlign.End; "يسار" -> androidx.compose.ui.text.style.TextAlign.Start; else -> androidx.compose.ui.text.style.TextAlign.Center })
                    if (item.description.isNotBlank()) Text(item.description, modifier = Modifier.fillMaxWidth(), color = Color(0xFF68736C), fontSize = descriptionSize.sp, maxLines = 5, textAlign = descriptionTextAlign)
                    if (onOrder != null && orderPosition == "bottom") TextButton(onClick = onOrder, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) { Text("اطلب الآن", color = Color(0xFF16834A), fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                }
            }
            if (onOrder != null && orderPosition == "right") TextButton(onClick = onOrder, modifier = Modifier.align(Alignment.CenterEnd), contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) { Text("اطلب الآن", color = Color(0xFF16834A), fontWeight = FontWeight.Bold, fontSize = 11.sp) }
            if (onOrder != null && orderPosition == "left") TextButton(onClick = onOrder, modifier = Modifier.align(Alignment.CenterStart), contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) { Text("اطلب الآن", color = Color(0xFF16834A), fontWeight = FontWeight.Bold, fontSize = 11.sp) }
            }
        } else {
            Column {
                Box(Modifier.fillMaxWidth().aspectRatio(ratio).background(Color(0xFF0B3B36)), contentAlignment = Alignment.Center) {
                    if (item.imageUrl.startsWith("https://")) AsyncImage(model = item.imageUrl, contentDescription = item.title, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else Text("✦", color = Color(0xFFD8BD7A), fontSize = 34.sp, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.fillMaxWidth().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(item.title, color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold, fontSize = titleSize.sp, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    PackagePriceDisplay(item, dollarRate, descriptionSize, androidx.compose.ui.text.style.TextAlign.Center)
                    if (item.description.isNotBlank()) Text(item.description, color = Color(0xFF68736C), fontSize = descriptionSize.sp, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    if (onOrder != null) TextButton(onClick = onOrder, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) { Text("اطلب الآن", color = Color(0xFF16834A), fontWeight = FontWeight.Bold, fontSize = 12.sp) }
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
    rectangleShowImage: Boolean = true, onRectangleShowImage: (Boolean) -> Unit = {}, rectangleTitleAlign: String = "وسط", onRectangleTitleAlign: (String) -> Unit = {}, rectangleDescriptionAlign: String = "وسط", onRectangleDescriptionAlign: (String) -> Unit = {}, rectangleClickable: Boolean = true, onRectangleClickable: (Boolean) -> Unit = {},
    adminAccessToken: String? = null,
    applications: List<AppCatalogItem> = emptyList(),
    books: List<BookCatalogItem> = emptyList(),
    onSaveAndPublish: () -> Unit = {}
) {
    var selectedId by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var targetUrl by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var autoPriceFromDollar by remember { mutableStateOf(false) }
    var priceUsd by remember { mutableStateOf("") }
    var cardType by remember { mutableStateOf("normal") }
    var rechargeUnitLabel by remember { mutableStateOf("كونزة") }
    var rechargeUnitQuantity by remember { mutableStateOf("1000") }
    var rechargeRate by remember { mutableStateOf("1") }
    var parentId by remember { mutableStateOf("") }
    var aspect by remember { mutableStateOf("portrait") }
    var enabled by remember { mutableStateOf(true) }
    var itemShowOrderButton by remember { mutableStateOf(true) }
    var itemRectangleHeight by remember { mutableFloatStateOf(rectangleHeight) }
    var itemRectangleImageSize by remember { mutableFloatStateOf(rectangleImageSize) }
    var itemRectangleTitleFontSize by remember { mutableFloatStateOf(rectangleTitleFontSize) }
    var itemRectangleDescriptionFontSize by remember { mutableFloatStateOf(rectangleDescriptionFontSize) }
    var itemRectangleShowImage by remember { mutableStateOf(rectangleShowImage) }
    var itemRectangleTitleAlign by remember { mutableStateOf(rectangleTitleAlign) }
    var itemRectangleDescriptionAlign by remember { mutableStateOf(rectangleDescriptionAlign) }
    var itemRectanglePriceAlign by remember { mutableStateOf("وسط") }
    var itemCardClickable by remember { mutableStateOf(true) }
    var itemRectangleOrderPosition by remember { mutableStateOf("bottom") }
    var itemColumnsPerRow by remember { mutableIntStateOf(0) }
    var itemRectangleClickable by remember { mutableStateOf(rectangleClickable) }
    var currentParentId by rememberSaveable { mutableStateOf("") }
    var editorExpanded by rememberSaveable { mutableStateOf(false) }
    var settingsPage by rememberSaveable { mutableStateOf("") }
    var showAppsPicker by remember { mutableStateOf(false) }
    var selectedAppIds by remember { mutableStateOf(setOf<String>()) }
    var selectedCatalogType by remember { mutableStateOf("application") }
    var showBooksPicker by remember { mutableStateOf(false) }
    var selectedBookIds by remember { mutableStateOf(setOf<String>()) }
    var packageToDelete by remember { mutableStateOf<HomePackage?>(null) }

    val context = LocalContext.current
    val uploadScope = rememberCoroutineScope()
    var uploadBusy by remember { mutableStateOf(false) }
    var uploadMessage by remember { mutableStateOf("") }
    val bookPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val token = adminAccessToken
            if (token.isNullOrBlank()) uploadMessage = "سجّل الدخول كمدير أولاً"
            else {
                uploadBusy = true
                uploadMessage = "جارٍ رفع الكتاب إلى التخزين السحابي..."
                uploadScope.launch {
                    val result = withContext(kotlinx.coroutines.Dispatchers.IO) {
                        RemoteAdmin.uploadBook(context, uri, token, parentId)
                    }
                    if (!result.url.isNullOrBlank()) {
                        targetUrl = result.url
                        uploadMessage = "تم رفع الكتاب بنجاح، احفظ البطاقة ثم انشر التعديلات"
                    } else uploadMessage = result.error ?: "تعذر رفع الكتاب"
                    uploadBusy = false
                }
            }
        }
    }

    fun clearForParent(parent: String = currentParentId) {
        selectedId = ""
        title = ""
        description = ""
        imageUrl = ""
        targetUrl = ""
        price = ""
        autoPriceFromDollar = false
        priceUsd = ""
        cardType = "normal"
        rechargeUnitLabel = "كونزة"
        rechargeUnitQuantity = "1000"
        rechargeRate = "1"
        parentId = parent
        aspect = "portrait"
        enabled = true
        itemShowOrderButton = true
        itemRectangleHeight = rectangleHeight
        itemRectangleImageSize = rectangleImageSize
        itemRectangleTitleFontSize = rectangleTitleFontSize
        itemRectangleDescriptionFontSize = rectangleDescriptionFontSize
        itemRectangleShowImage = rectangleShowImage
        itemRectangleTitleAlign = rectangleTitleAlign
        itemRectangleDescriptionAlign = rectangleDescriptionAlign
        itemRectanglePriceAlign = "وسط"
        itemRectangleClickable = rectangleClickable
        itemCardClickable = true
        itemRectangleOrderPosition = "bottom"
        itemColumnsPerRow = 0
        editorExpanded = true
    }

    fun load(item: HomePackage) {
        selectedId = item.id
        title = item.title
        description = item.description
        imageUrl = item.imageUrl
        targetUrl = item.targetUrl
        price = item.price
        autoPriceFromDollar = item.autoPriceFromDollar
        priceUsd = item.priceUsd
        cardType
        rechargeUnitLabel = item.rechargeUnitLabel
        rechargeUnitQuantity = item.rechargeUnitQuantity.toString()
        rechargeRate = item.rechargeUsdPerUnit?.toString() ?: "1"
        parentId = item.parentId
        aspect = item.aspect
        enabled = item.enabled
        itemShowOrderButton = item.showOrderButton
        itemRectangleHeight = item.rectangleHeight ?: rectangleHeight
        itemRectangleImageSize = item.rectangleImageSize ?: rectangleImageSize
        itemRectangleTitleFontSize = item.rectangleTitleFontSize ?: rectangleTitleFontSize
        itemRectangleDescriptionFontSize = item.rectangleDescriptionFontSize ?: rectangleDescriptionFontSize
        itemRectangleShowImage = item.rectangleShowImage ?: rectangleShowImage
        itemRectangleTitleAlign = item.rectangleTitleAlign ?: rectangleTitleAlign
        itemRectangleDescriptionAlign = item.rectangleDescriptionAlign ?: rectangleDescriptionAlign
        itemRectanglePriceAlign = item.rectanglePriceAlign ?: "وسط"
        itemRectangleClickable = item.rectangleClickable ?: rectangleClickable
        itemCardClickable = item.cardClickable
        itemRectangleOrderPosition = item.rectangleOrderPosition
        itemColumnsPerRow = item.columnsPerRow
        itemShowOrderButton = item.showOrderButton
        editorExpanded = true
    }

    fun clearEditor() {
        selectedId = ""
        title = ""
        description = ""
        imageUrl = ""
        targetUrl = ""
        price = ""
        cardType = "normal"
        rechargeUnitLabel = "كونزة"
        rechargeUnitQuantity = "1000"
        rechargeRate = "1"
        parentId = currentParentId
        aspect = "portrait"
        enabled = true
        itemShowOrderButton = true
        itemRectangleHeight = rectangleHeight
        itemRectangleImageSize = rectangleImageSize
        itemRectangleTitleFontSize = rectangleTitleFontSize
        itemRectangleDescriptionFontSize = rectangleDescriptionFontSize
        itemRectangleShowImage = rectangleShowImage
        itemRectangleTitleAlign = rectangleTitleAlign
        itemRectangleDescriptionAlign = rectangleDescriptionAlign
        itemRectanglePriceAlign = "وسط"
        itemRectangleClickable = rectangleClickable
        itemCardClickable = true
        itemRectangleOrderPosition = "bottom"
        itemColumnsPerRow = 0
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
                    Slider(value = rectangleHeight, onValueChange = onRectangleHeight, valueRange = 5f..500f)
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
        Button(
            onClick = { settingsPage = "تنسيق النصوص" },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0B3B36), contentColor = Color.White)
        ) { Text("تنسيق النصوص وأحجام الخطوط") }
        Button(
            onClick = { settingsPage = "المستطيل" },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0B3B36), contentColor = Color.White)
        ) { Text("إعدادات شكل المستطيل") }
        Button(
            onClick = { settingsPage = "تخطيط الشبكة" },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0B3B36), contentColor = Color.White)
        ) { Text("تخطيط الشبكة وعدد البطاقات") }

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
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { selectedAppIds = emptySet(); selectedCatalogType = "device"; showAppsPicker = true }, modifier = Modifier.weight(1f)) { Text("إضافة أجهزة", fontSize = 11.sp) }
                        OutlinedButton(onClick = { selectedAppIds = emptySet(); selectedCatalogType = "accessory"; showAppsPicker = true }, modifier = Modifier.weight(1f)) { Text("إضافة إكسسوارات", fontSize = 11.sp) }
                    }
                    OutlinedButton(onClick = { selectedAppIds = emptySet(); selectedCatalogType = "application"; showAppsPicker = true }, modifier = Modifier.fillMaxWidth()) { Text("إضافة تطبيقات") }
                    if (showAppsPicker) {
                        AlertDialog(
                            onDismissRequest = { showAppsPicker = false; selectedAppIds = emptySet() },
                            title = { Text("اختيار عدة عناصر") },
                            text = {
                                Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(when (selectedCatalogType) { "device" -> "اختيار عدة أجهزة"; "accessory" -> "اختيار عدة إكسسوارات"; else -> "اختيار عدة تطبيقات" }, color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold)
                                    val catalogItems = applications.filter { it.enabled && it.catalogType == selectedCatalogType }
                                    if (catalogItems.isEmpty()) Text("لا توجد عناصر مضافة بهذا القسم بعد.")
                                    catalogItems.forEach { app ->
                                        val alreadyAdded = packages.any { it.parentId == currentParentId && it.catalogAppId == app.id }
                                        val selected = alreadyAdded || app.id in selectedAppIds
                                        Row(Modifier.fillMaxWidth().clickable {
                                            if (!alreadyAdded) selectedAppIds = if (selected) selectedAppIds - app.id else selectedAppIds + app.id
                                        }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Checkbox(checked = selected, enabled = !alreadyAdded, onCheckedChange = { checked ->
                                                selectedAppIds = if (checked) selectedAppIds + app.id else selectedAppIds - app.id
                                            })
                                            if (app.imageUrl.isNotBlank()) AsyncImage(model = app.imageUrl, contentDescription = null, modifier = Modifier.size(42.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                                            Column(Modifier.weight(1f).padding(start = 8.dp)) {
                                                Text(app.title, fontWeight = FontWeight.Bold)
                                                Text(if (app.cardType == "recharge") "بطاقة شحن ذكية" else "بطاقة عادية", fontSize = 10.sp, color = Color(0xFF9A742B))
                                                if (app.description.isNotBlank()) Text(app.description, fontSize = 11.sp, color = Color.Gray)
                                            }
                                            if (alreadyAdded) Text("مضاف ✓", color = Color(0xFF16834A), fontSize = 11.sp)
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    val additions = applications.filter { app -> app.enabled && app.catalogType == selectedCatalogType && app.id in selectedAppIds && packages.none { p -> p.parentId == currentParentId && p.catalogAppId == app.id } }
                                        .map { app -> HomePackage(id = UUID.randomUUID().toString(), parentId = currentParentId, title = app.title, description = app.description, imageUrl = app.imageUrl, targetUrl = app.targetUrl, aspect = app.aspect, cardType = app.cardType, rechargeUnitLabel = app.rechargeUnitLabel, rechargeUnitQuantity = app.rechargeUnitQuantity, rechargeUsdPerUnit = app.rechargeUsdPerUnit, rectangleHeight = app.rectangleHeight, rectangleImageSize = app.rectangleImageSize, rectangleTitleFontSize = app.rectangleTitleFontSize, rectangleDescriptionFontSize = app.rectangleDescriptionFontSize, rectangleShowImage = app.rectangleShowImage, rectangleTitleAlign = app.rectangleTitleAlign, rectangleDescriptionAlign = app.rectangleDescriptionAlign, rectanglePriceAlign = app.rectanglePriceAlign, rectangleOrderPosition = app.rectangleOrderPosition, autoPriceFromDollar = app.showPriceByDollarRate && (app.priceUsd.replace(',', '.').toBigDecimalOrNull()?.let { it > java.math.BigDecimal.ZERO } ?: false), priceUsd = app.priceUsd.replace(',', '.'), showOrderButton = app.showOrderButton, cardClickable = app.cardClickable, catalogAppId = app.id, catalogType = app.catalogType, specificationsJson = app.specificationsJson, techApiSlug = app.techApiSlug) }
                                    if (additions.isNotEmpty()) { onPackages(packages + additions); onSaveAndPublish() }
                                    showAppsPicker = false
                                    selectedAppIds = emptySet()
                                }) { Text("إضافة المحدد (${selectedAppIds.size})") }
                            },
                            dismissButton = { TextButton(onClick = { showAppsPicker = false; selectedAppIds = emptySet() }) { Text("إلغاء") } }
                        )
                    }
                    OutlinedButton(onClick = { selectedBookIds = emptySet(); showBooksPicker = true }, modifier = Modifier.fillMaxWidth()) { Text("إضافة كتب من المكتبة") }
                    if (showBooksPicker) {
                        AlertDialog(
                            onDismissRequest = { showBooksPicker = false; selectedBookIds = emptySet() },
                            title = { Text("اختيار عدة كتب") },
                            text = {
                                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (books.none { it.enabled }) Text("ما في كتب مضافة بقسم الإضافات بعد.")
                                    books.filter { it.enabled }.forEach { book ->
                                        val alreadyAdded = packages.any { it.parentId == currentParentId && it.catalogBookId == book.id }
                                        val selected = alreadyAdded || book.id in selectedBookIds
                                        Row(Modifier.fillMaxWidth().clickable {
                                            if (!alreadyAdded) selectedBookIds = if (selected) selectedBookIds - book.id else selectedBookIds + book.id
                                        }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Checkbox(checked = selected, enabled = !alreadyAdded, onCheckedChange = { checked ->
                                                selectedBookIds = if (checked) selectedBookIds + book.id else selectedBookIds - book.id
                                            })
                                            if (book.imageUrl.isNotBlank()) AsyncImage(model = book.imageUrl, contentDescription = null, modifier = Modifier.size(42.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                                            Column(Modifier.weight(1f).padding(start = 8.dp)) {
                                                Text(book.title, fontWeight = FontWeight.Bold)
                                                Text(if (book.fileUrl.endsWith(".epub", true)) "كتاب EPUB" else "كتاب PDF", fontSize = 10.sp, color = Color(0xFF9A742B))
                                                if (book.description.isNotBlank()) Text(book.description, fontSize = 11.sp, color = Color.Gray)
                                            }
                                            if (alreadyAdded) Text("مضاف ✓", color = Color(0xFF16834A), fontSize = 11.sp)
                                        }
                                    }
                                }
                            },
                            confirmButton = { TextButton(onClick = {
                                val additions = books.filter { book -> book.enabled && book.id in selectedBookIds && packages.none { it.parentId == currentParentId && it.catalogBookId == book.id } }
                                    .map { book -> HomePackage(id = UUID.randomUUID().toString(), parentId = currentParentId, title = book.title, description = book.description, imageUrl = book.imageUrl, targetUrl = book.fileUrl, aspect = book.aspect, catalogBookId = book.id) }
                                if (additions.isNotEmpty()) { onPackages(packages + additions); onSaveAndPublish() }
                                showBooksPicker = false
                                selectedBookIds = emptySet()
                            }) { Text("إضافة المحدد (${selectedBookIds.size})") } },
                            dismissButton = { TextButton(onClick = { showBooksPicker = false; selectedBookIds = emptySet() }) { Text("إلغاء") } }
                        )
                    }
                    OutlinedTextField(title, { title = it }, label = { Text("اسم الباقة") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(description, { description = it }, label = { Text("وصف مختصر") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(imageUrl, { imageUrl = it }, label = { Text("رابط صورة البوستر (HTTPS)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(targetUrl, { targetUrl = it }, label = { Text("رابط صفحة أو كتاب PDF / EPUB") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedButton(onClick = { if (!uploadBusy) bookPicker.launch(arrayOf("application/pdf", "application/epub+zip", "application/epub", "application/octet-stream")) }, modifier = Modifier.fillMaxWidth(), enabled = !uploadBusy && !adminAccessToken.isNullOrBlank()) {
                        Text(if (uploadBusy) "جارٍ رفع الكتاب..." else "اختيار كتاب من ملفات الموبايل ورفعه")
                    }
                    if (uploadMessage.isNotBlank()) Text(uploadMessage, color = if (uploadMessage.contains("بنجاح")) Color(0xFF16834A) else Color(0xFF9A742B), fontSize = 11.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("احتساب السعر حسب سعر دولار الشحن", modifier = Modifier.weight(1f), color = Color(0xFF0B3B36))
                        Switch(checked = autoPriceFromDollar, onCheckedChange = { autoPriceFromDollar = it })
                    }
                    if (autoPriceFromDollar) {
                        OutlinedTextField(priceUsd, { value -> priceUsd = value.filter { it.isDigit() || it == '.' || it == ',' } }, label = { Text("سعر الباقة بالدولار — مثال: 1") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal))
                        Text("سيظهر الدولار أولاً وتحته السعر بالليرة، حسب سعر دولار شحن التطبيقات.", color = Color(0xFF68736C), fontSize = 11.sp)
                    } else {
                        OutlinedTextField(price, { price = it }, label = { Text("السعر اليدوي (اختياري)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    }
                    Text("عدد البطاقات في الصف داخل هذه الباقة", color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold)
                    Text("يُطبّق هذا الاختيار على البطاقات الموجودة داخل هذه الباقة.", color = Color(0xFF68736C), fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "افتراضي", 2 to "2", 3 to "3", 4 to "4", 5 to "5").forEach { (count, label) ->
                            FilterChip(selected = itemColumnsPerRow == count, onClick = { itemColumnsPerRow = count }, label = { Text(label) })
                        }
                    }
                    Text("نوع البطاقة", color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = cardType == "normal", onClick = { cardType = "normal" }, label = { Text("بطاقة عادية") })
                        FilterChip(selected = cardType == "recharge", onClick = { cardType = "recharge" }, label = { Text("بطاقة شحن ذكية") })
                    }
                    if (cardType == "recharge") {
                        Text("كل تطبيق تضيفه هنا يكون بطاقة مستقلة باسمه وصورته وتسعيرته، ويمكنك إضافة تطبيق آخر بنفس الطريقة.", color = Color(0xFF68736C), fontSize = 11.sp)
                        OutlinedTextField(rechargeUnitLabel, { rechargeUnitLabel = it }, label = { Text("اسم وحدة الشحن (كونزة / نقطة / UC)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(rechargeUnitQuantity, { rechargeUnitQuantity = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("كمية الوحدة التي تحدد سعرها") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal))
                        OutlinedTextField(rechargeRate, { rechargeRate = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("سعر هذه الكمية بالدولار") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal))
                        Text("مثال: كمية الوحدة 100 أو 250 أو 500، وتحدد سعرها بالدولار. يمكن للزبون طلب أي كمية حتى أقل من وحدة التسعير.", color = Color(0xFF68736C), fontSize = 11.sp)
                        Text("سعر الليرة يُحسب تلقائياً من سعر دولار الشحن المركزي.", color = Color(0xFF68736C), fontSize = 11.sp)
                    }
                    Text("شكل البطاقة", color = Color(0xFF0B3B36))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("portrait" to "بوستر", "square" to "مربع", "landscape" to "عريض", "rectangle" to "مستطيل").forEach { (key, label) ->
                            FilterChip(selected = aspect == key, onClick = { aspect = key }, label = { Text(label) })
                        }
                    }
                    if (aspect == "rectangle") {
                        Text("خيارات المستطيل لهذه الباقة فقط", color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold)
                        PackageSettingDropdown("مكان زر اطلب الآن", itemRectangleOrderPosition, listOf("bottom" to "أسفل", "right" to "داخل يمين", "left" to "داخل يسار")) { itemRectangleOrderPosition = it }
                        Text("ارتفاع البطاقة: ${itemRectangleHeight.toInt()} dp")
                        Slider(value = itemRectangleHeight, onValueChange = { itemRectangleHeight = it }, valueRange = 5f..500f)
                        Row(verticalAlignment = Alignment.CenterVertically) { Text("إظهار الصورة", modifier = Modifier.weight(1f)); Switch(checked = itemRectangleShowImage, onCheckedChange = { itemRectangleShowImage = it }) }
                        Text("حجم الصورة: ${itemRectangleImageSize.toInt()} dp")
                        Slider(value = itemRectangleImageSize, onValueChange = { itemRectangleImageSize = it }, valueRange = 55f..180f)
                        Text("حجم اسم الباقة: ${itemRectangleTitleFontSize.toInt()} sp")
                        Slider(value = itemRectangleTitleFontSize, onValueChange = { itemRectangleTitleFontSize = it }, valueRange = 10f..28f)
                        Text("حجم الوصف والسعر: ${itemRectangleDescriptionFontSize.toInt()} sp")
                        Slider(value = itemRectangleDescriptionFontSize, onValueChange = { itemRectangleDescriptionFontSize = it }, valueRange = 8f..22f)
                        PackageSettingDropdown("مكان اسم الباقة", itemRectangleTitleAlign, listOf("يمين", "وسط", "يسار").map { it to it }) { itemRectangleTitleAlign = it }
                        PackageSettingDropdown("مكان الوصف", itemRectangleDescriptionAlign, listOf("يمين", "وسط", "يسار").map { it to it }) { itemRectangleDescriptionAlign = it }
                        PackageSettingDropdown("مكان السعر", itemRectanglePriceAlign, listOf("يمين", "وسط", "يسار").map { it to it }) { itemRectanglePriceAlign = it }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("فتح البطاقة عند الضغط", modifier = Modifier.weight(1f), color = Color(0xFF0B3B36))
                        Switch(checked = itemCardClickable, onCheckedChange = { itemCardClickable = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("إظهار زر اطلب الآن لهذه البطاقة", modifier = Modifier.weight(1f), color = Color(0xFF0B3B36))
                        Switch(checked = itemShowOrderButton, onCheckedChange = { itemShowOrderButton = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("إظهار الباقة", modifier = Modifier.weight(1f), color = Color(0xFF0B3B36))
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            if (title.isNotBlank() && (!autoPriceFromDollar || (priceUsd.replace(',', '.').toDoubleOrNull()?.let { it.isFinite() && it > 0.0 } == true)) && (cardType != "recharge" || (rechargeUnitQuantity.toDoubleOrNull()?.let { it.isFinite() && it > 0.0 } == true && rechargeRate.toDoubleOrNull()?.let { it.isFinite() && it > 0.0 } == true))) {
                                val item = HomePackage(
                                    id = selectedId.ifBlank { UUID.randomUUID().toString() },
                                    parentId = if (selectedId.isBlank()) parentId else packages.firstOrNull { it.id == selectedId }?.parentId ?: parentId,
                                    title = title.trim(),
                                    description = description.trim(),
                                    imageUrl = imageUrl.trim(),
                                    targetUrl = targetUrl.trim(),
                                    aspect = aspect,
                                    enabled = enabled,
                                    price = if (autoPriceFromDollar) "" else price.trim(),
                                    autoPriceFromDollar = autoPriceFromDollar,
                                    priceUsd = if (autoPriceFromDollar) priceUsd.trim().replace(',', '.') else "",
                                    cardType = cardType,
                                    rechargeUnitLabel = rechargeUnitLabel.trim().ifBlank { "وحدة" },
                                    rechargeUnitQuantity = if (cardType == "recharge") rechargeUnitQuantity.toDoubleOrNull() ?: 1000.0 else 1000.0,
                                    rechargeUsdPerUnit = if (cardType == "recharge") rechargeRate.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 } else null,
                                    rectangleHeight = if (aspect == "rectangle") itemRectangleHeight else null,
                                    rectangleImageSize = if (aspect == "rectangle") itemRectangleImageSize else null,
                                    rectangleTitleFontSize = if (aspect == "rectangle") itemRectangleTitleFontSize else null,
                                    rectangleDescriptionFontSize = if (aspect == "rectangle") itemRectangleDescriptionFontSize else null,
                                    rectangleShowImage = if (aspect == "rectangle") itemRectangleShowImage else null,
                                    rectangleTitleAlign = if (aspect == "rectangle") itemRectangleTitleAlign else null,
                                    rectangleDescriptionAlign = if (aspect == "rectangle") itemRectangleDescriptionAlign else null,
                                    rectanglePriceAlign = if (aspect == "rectangle") itemRectanglePriceAlign else null,
                                    rectangleClickable = if (aspect == "rectangle") itemRectangleClickable else null,
                                    cardClickable = itemCardClickable,
                                    rectangleOrderPosition = if (aspect == "rectangle") itemRectangleOrderPosition else "bottom",
                                    showOrderButton = itemShowOrderButton,
                                    columnsPerRow = itemColumnsPerRow
                                )
                                onPackages(if (selectedId.isBlank()) packages + item else packages.map { if (it.id == selectedId) item else it })
                                onSaveAndPublish()
                                clearEditor()
                            }
                        }) { Text(if (selectedId.isBlank()) "حفظ ونشر البطاقة" else "حفظ ونشر التعديلات") }
                        OutlinedButton(onClick = { clearEditor() }) { Text("إلغاء") }
                    }
                }
            }
        }

        packageToDelete?.let { item ->
            val deletingIds = packageBranchIds(packages, item.id)
            AlertDialog(
                onDismissRequest = { packageToDelete = null },
                title = { Text("تأكيد حذف الباقة") },
                text = { Text("سيتم حذف «${item.title}» وكل الباقات والبطاقات الموجودة داخلها. لا يمكن التراجع عن هذا الإجراء.") },
                confirmButton = {
                    TextButton(onClick = {
                        onPackages(packages.filterNot { it.id in deletingIds })
                        onSaveAndPublish()
                        if (selectedId in deletingIds) clearEditor()
                        if (currentParentId in deletingIds) currentParentId = item.parentId
                        packageToDelete = null
                    }) { Text("حذف نهائياً", color = Color(0xFFB3261E)) }
                },
                dismissButton = { TextButton(onClick = { packageToDelete = null }) { Text("إلغاء") } }
            )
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
                val branchIds = packageBranchIds(packages, item.id)
                val childCount = (branchIds.size - 1).coerceAtLeast(0)
                var moveExpanded by remember(item.id) { mutableStateOf(false) }
                var optionsExpanded by remember(item.id) { mutableStateOf(false) }
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFF1F0EA)).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).clickable { currentParentId = item.id; clearEditor() }) {
                            Text(item.title, color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold)
                            Text("$childCount باقة ضمن هذا القسم  •  " + if (item.enabled) "ظاهرة" else "مخفية", color = Color(0xFF68736C), fontSize = 10.sp)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { currentParentId = item.id; clearEditor() }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)) { Text("فتح ←", color = Color(0xFF9A742B), fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                        TextButton(onClick = { currentParentId = item.id; clearForParent(item.id) }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)) { Text("＋ داخلية") }
                        Box {
                            TextButton(onClick = { optionsExpanded = true }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)) { Text("⋮", color = Color(0xFF0B3B36), fontSize = 25.sp, fontWeight = FontWeight.Bold) }
                            DropdownMenu(expanded = optionsExpanded, onDismissRequest = { optionsExpanded = false }) {
                                DropdownMenuItem(text = { Text("تعديل") }, onClick = { optionsExpanded = false; load(item) })
                                DropdownMenuItem(text = { Text("نسخ") }, onClick = {
                                    val originals = packages.filter { it.id in branchIds }
                                    val idMap = originals.associate { it.id to UUID.randomUUID().toString() }
                                    val copies = originals.map { original -> original.copy(
                                        id = idMap.getValue(original.id),
                                        parentId = if (original.id == item.id) currentParentId else idMap[original.parentId] ?: original.parentId,
                                        title = if (original.id == item.id) original.title + " - نسخة" else original.title
                                    ) }
                                    onPackages(packages + copies)
                                    onSaveAndPublish()
                                    optionsExpanded = false
                                })
                                DropdownMenuItem(text = { Text("تحريك للأعلى ↑") }, onClick = {
                                    val siblings = packages.filter { it.parentId == item.parentId }
                                    val index = siblings.indexOfFirst { it.id == item.id }
                                    val previous = siblings.getOrNull(index - 1)
                                    if (previous != null) {
                                        val reordered = packages.toMutableList()
                                        val a = reordered.indexOfFirst { it.id == item.id }
                                        val b = reordered.indexOfFirst { it.id == previous.id }
                                        if (a >= 0 && b >= 0) { java.util.Collections.swap(reordered, a, b); onPackages(reordered) }
                                    }
                                    optionsExpanded = false
                                })
                                DropdownMenuItem(text = { Text("تحريك للأسفل ↓") }, onClick = {
                                    val siblings = packages.filter { it.parentId == item.parentId }
                                    val index = siblings.indexOfFirst { it.id == item.id }
                                    val next = siblings.getOrNull(index + 1)
                                    if (next != null) {
                                        val reordered = packages.toMutableList()
                                        val a = reordered.indexOfFirst { it.id == item.id }
                                        val b = reordered.indexOfFirst { it.id == next.id }
                                        if (a >= 0 && b >= 0) { java.util.Collections.swap(reordered, a, b); onPackages(reordered) }
                                    }
                                    optionsExpanded = false
                                })
                                DropdownMenuItem(text = { Text("نقل إلى") }, onClick = { optionsExpanded = false; moveExpanded = true })
                                DropdownMenuItem(text = { Text("حذف", color = Color(0xFFB3261E)) }, onClick = { optionsExpanded = false; packageToDelete = item })
                            }
                            DropdownMenu(expanded = moveExpanded, onDismissRequest = { moveExpanded = false }) {
                                DropdownMenuItem(text = { Text("الباقات الرئيسية") }, onClick = {
                                    onPackages(packages.map { if (it.id == item.id) it.copy(parentId = "") else it })
                                    moveExpanded = false
                                })
                                packages.filter { it.id !in branchIds }.forEach { destination ->
                                    DropdownMenuItem(text = { Text(destination.title) }, onClick = {
                                        onPackages(packages.map { if (it.id == item.id) it.copy(parentId = destination.id) else it })
                                        moveExpanded = false
                                    })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CatalogCopyToCardDialog(packages: List<HomePackage>, selectedCount: Int, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var targetId by rememberSaveable { mutableStateOf("") }
    val destinations = packages.filter { it.enabled && it.catalogAppId.isBlank() && it.catalogBookId.isBlank() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("نسخ $selectedCount إضافات إلى بطاقة") },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("اختر البطاقة التي ستُضاف العناصر بداخلها. ستبقى الإضافات الأصلية في مكانها.")
                destinations.forEach { destination ->
                    Row(Modifier.fillMaxWidth().clickable { targetId = destination.id }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = targetId == destination.id, onClick = { targetId = destination.id })
                        Column(Modifier.weight(1f)) {
                            Text(destination.title, fontWeight = FontWeight.Bold)
                            val parentTitle = packages.firstOrNull { it.id == destination.parentId }?.title
                            if (!parentTitle.isNullOrBlank()) Text("ضمن: $parentTitle", color = Color.Gray, fontSize = 11.sp)
                        }
                    }
                }
                if (destinations.isEmpty()) Text("لا توجد بطاقات متاحة. أضف بطاقة أولاً ثم أعد المحاولة.")
            }
        },
        confirmButton = { TextButton(onClick = { if (targetId.isNotBlank()) onConfirm(targetId) }, enabled = targetId.isNotBlank()) { Text("نسخ إلى البطاقة") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
internal fun BookCatalogAdminSection(books: List<BookCatalogItem>, onBooks: (List<BookCatalogItem>) -> Unit, adminAccessToken: String?, packages: List<HomePackage> = emptyList(), onPackages: (List<HomePackage>) -> Unit = {}, onSaveAndPublish: () -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var editId by rememberSaveable { mutableStateOf("") }
    var bookTitle by rememberSaveable { mutableStateOf("") }
    var bookDescription by rememberSaveable { mutableStateOf("") }
    var bookImage by rememberSaveable { mutableStateOf("") }
    var bookFileUrl by rememberSaveable { mutableStateOf("") }
    var bookAspect by rememberSaveable { mutableStateOf("portrait") }
    var uploadBusy by remember { mutableStateOf(false) }
    var uploadMessage by remember { mutableStateOf("") }
    var selectedCopyIds by rememberSaveable { mutableStateOf(setOf<String>()) }
    var showCopyToCard by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val token = adminAccessToken
            if (token.isNullOrBlank()) uploadMessage = "سجّل الدخول كمدير أولاً"
            else {
                uploadBusy = true
                uploadMessage = "جارٍ رفع الكتاب إلى التخزين السحابي..."
                scope.launch {
                    val result = withContext(kotlinx.coroutines.Dispatchers.IO) { RemoteAdmin.uploadBook(context, uri, token, "catalog") }
                    if (!result.url.isNullOrBlank()) {
                        bookFileUrl = result.url
                        uploadMessage = "تم رفع الكتاب. أكمل بياناته ثم احفظه"
                    } else uploadMessage = result.error ?: "تعذر رفع الكتاب"
                    uploadBusy = false
                }
            }
        }
    }
    val multiPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            val token = adminAccessToken
            if (token.isNullOrBlank()) uploadMessage = "سجّل الدخول كمدير أولاً"
            else {
                uploadBusy = true
                scope.launch {
                    val added = mutableListOf<BookCatalogItem>()
                    var failed = 0
                    uris.forEachIndexed { index, uri ->
                        uploadMessage = "جارٍ رفع الكتاب ${index + 1} من ${uris.size}..."
                        val name = withContext(kotlinx.coroutines.Dispatchers.IO) {
                            runCatching {
                                context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                                    if (cursor.moveToFirst()) cursor.getString(0) else null
                                }
                            }.getOrNull()?.substringBeforeLast(".")?.takeIf { it.isNotBlank() }
                                ?: uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
                                ?: "كتاب جديد ${index + 1}"
                        }
                        val result = withContext(kotlinx.coroutines.Dispatchers.IO) { RemoteAdmin.uploadBook(context, uri, token, "catalog") }
                        if (!result.url.isNullOrBlank()) {
                            added += BookCatalogItem(UUID.randomUUID().toString(), name, fileUrl = result.url, aspect = bookAspect)
                        } else failed++
                    }
                    if (added.isNotEmpty()) { onBooks(books + added); onSaveAndPublish() }
                    uploadMessage = if (failed == 0) "تمت إضافة ${added.size} كتب بنجاح"
                        else "تمت إضافة ${added.size} كتب، وتعذر رفع $failed"
                    uploadBusy = false
                }
            }
        }
    }

    fun resetBookForm() {
        editId = ""; bookTitle = ""; bookDescription = ""; bookImage = ""; bookFileUrl = ""; bookAspect = "portrait"; uploadMessage = ""
    }

    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Text("أضف كتاباً واحداً مع بياناته، أو اختر عدة ملفات لرفعها وإضافتها دفعة واحدة", color = Color(0xFF68736C), fontSize = 12.sp)
        OutlinedButton(onClick = { multiPicker.launch(arrayOf("application/pdf", "application/epub+zip", "application/epub", "application/octet-stream")) }, enabled = !uploadBusy && !adminAccessToken.isNullOrBlank(), modifier = Modifier.fillMaxWidth()) {
            Text(if (uploadBusy) "جارٍ رفع الكتب..." else "اختيار عدة كتب دفعة واحدة")
        }
        OutlinedTextField(bookTitle, { bookTitle = it }, label = { Text("اسم الكتاب") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(bookDescription, { bookDescription = it }, label = { Text("وصف مختصر اختياري") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
        OutlinedTextField(bookImage, { bookImage = it }, label = { Text("رابط صورة غلاف الكتاب HTTPS") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Text("شكل بطاقة الكتاب", color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("portrait" to "طولي", "square" to "مربع", "landscape" to "عرضي", "rectangle" to "مستطيل").forEach { (value, label) ->
                FilterChip(selected = bookAspect == value, onClick = { bookAspect = value }, label = { Text(label, fontSize = 11.sp) })
            }
        }
        OutlinedButton(onClick = { picker.launch(arrayOf("application/pdf", "application/epub+zip")) }, enabled = !uploadBusy, modifier = Modifier.fillMaxWidth()) {
            Text(if (uploadBusy) "جارٍ الرفع..." else "اختيار ملف PDF أو EPUB من الهاتف")
        }
        OutlinedTextField(
            value = bookFileUrl,
            onValueChange = { bookFileUrl = it.trim() },
            label = { Text("أو الصق رابط الكتاب من Google Drive") },
            placeholder = { Text("https://drive.google.com/file/d/.../view") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Text("اجعل المشاركة: أي شخص لديه الرابط — مشاهد", color = Color(0xFF9A742B), fontSize = 11.sp)
        if (bookFileUrl.isNotBlank()) Text("رابط الكتاب جاهز ✓", color = Color(0xFF16834A), fontSize = 12.sp)
        if (uploadMessage.isNotBlank()) Text(uploadMessage, color = Color(0xFF68736C), fontSize = 11.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                if (bookTitle.isNotBlank() && bookFileUrl.startsWith("https://")) {
                    val item = BookCatalogItem(editId.ifBlank { UUID.randomUUID().toString() }, bookTitle.trim(), bookDescription.trim(), bookImage.trim(), bookFileUrl.trim(), true, bookAspect)
                    onBooks(if (editId.isBlank()) books + item else books.map { if (it.id == editId) item else it })
                    onSaveAndPublish()
                    resetBookForm()
                } else uploadMessage = "أدخل اسم الكتاب وارفع الملف أو الصق رابط Google Drive"
            }, modifier = Modifier.weight(1f), enabled = !uploadBusy) { Text(if (editId.isBlank()) "حفظ ونشر الكتاب" else "حفظ ونشر التعديلات") }
            OutlinedButton(onClick = { resetBookForm() }, enabled = !uploadBusy) { Text("كتاب جديد") }
        }
        if (books.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("حدد كتباً لنسخها إلى بطاقة", color = Color(0xFF0B3B36), modifier = Modifier.weight(1f), fontSize = 12.sp)
                OutlinedButton(onClick = { if (selectedCopyIds.isNotEmpty()) showCopyToCard = true }, enabled = selectedCopyIds.isNotEmpty()) { Text("نسخ المحدد (${selectedCopyIds.size})") }
            }
        }
        if (books.isEmpty()) Text("لم تتم إضافة كتب بعد.", color = Color(0xFF68736C))
        books.forEach { book ->
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F7F2))) {
                Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = book.id in selectedCopyIds, onCheckedChange = { checked -> selectedCopyIds = if (checked) selectedCopyIds + book.id else selectedCopyIds - book.id })
                        if (book.imageUrl.isNotBlank()) AsyncImage(model = book.imageUrl, contentDescription = book.title, modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)))
                        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                            Text(book.title, color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold)
                            Text("${if (book.fileUrl.endsWith(".epub", true)) "EPUB" else "PDF"} • ${when (book.aspect) { "square" -> "مربع"; "landscape" -> "عرضي"; "rectangle" -> "مستطيل"; else -> "طولي" }}", color = Color(0xFF9A742B), fontSize = 11.sp)
                        }
                        TextButton(onClick = { val duplicate = book.copy(id = UUID.randomUUID().toString(), title = book.title + " (نسخة)"); onBooks(books + duplicate); onSaveAndPublish(); editId = duplicate.id; bookTitle = duplicate.title; bookDescription = duplicate.description; bookImage = duplicate.imageUrl; bookFileUrl = duplicate.fileUrl; bookAspect = duplicate.aspect }) { Text("نسخ") }
                        TextButton(onClick = { editId = book.id; bookTitle = book.title; bookDescription = book.description; bookImage = book.imageUrl; bookFileUrl = book.fileUrl; bookAspect = book.aspect }) { Text("تعديل") }
                        TextButton(onClick = { onBooks(books.filterNot { it.id == book.id }); onSaveAndPublish() }) { Text("حذف") }
                    }
                }
            }
        }
        if (showCopyToCard) CatalogCopyToCardDialog(packages, selectedCopyIds.size, onDismiss = { showCopyToCard = false }, onConfirm = { targetId ->
            val additions = books.filter { it.id in selectedCopyIds }.map { book -> HomePackage(id = UUID.randomUUID().toString(), parentId = targetId, title = book.title, description = book.description, imageUrl = book.imageUrl, targetUrl = book.fileUrl, aspect = book.aspect, catalogBookId = book.id) }
            onPackages(packages + additions)
            onSaveAndPublish()
            selectedCopyIds = emptySet()
            showCopyToCard = false
        })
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


@Composable
internal fun SmartRechargePage(
    item: HomePackage,
    dollarRate: Double,
    whatsappNumber: String,
    extraMessage: String,
    onBack: () -> Unit
) {
    var quantityText by rememberSaveable(item.id) { mutableStateOf("") }
    val normalizedQuantityText = quantityText.trim().let { raw ->
        when {
            raw.contains(".") && raw.contains(",") -> raw.replace(",", "")
            raw.count { it == ',' } > 1 -> raw.replace(",", "")
            raw.count { it == ',' } == 1 && raw.substringAfter(",").length == 3 -> raw.replace(",", "")
            raw.contains(",") -> raw.replace(',', '.')
            else -> raw
        }
    }
    val quantity = runCatching { java.math.BigDecimal(normalizedQuantityText) }.getOrNull()?.takeIf { it >= java.math.BigDecimal.ZERO } ?: java.math.BigDecimal.ZERO
    val unitQuantity = java.math.BigDecimal.valueOf(item.rechargeUnitQuantity)
    val usdPerUnit = java.math.BigDecimal.valueOf(item.rechargeUsdPerUnit ?: 1.0)
    val usd = quantity.multiply(usdPerUnit).divide(unitQuantity, java.math.MathContext.DECIMAL128).stripTrailingZeros()
    val local = usd.multiply(java.math.BigDecimal.valueOf(dollarRate))
    val numberFormat = remember { java.text.DecimalFormat("#,##0.############################") }
    val context = androidx.compose.ui.platform.LocalContext.current

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = onBack) { Text("رجوع", color = Color(0xFF9A742B)) }
        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (item.imageUrl.startsWith("https://")) {
                    AsyncImage(item.imageUrl, contentDescription = item.title, modifier = Modifier.fillMaxWidth().height(150.dp), contentScale = ContentScale.Fit)
                }
                Text(item.title, color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold, fontSize = 21.sp)
                Text("سعر كل ${numberFormat.format(unitQuantity)} ${item.rechargeUnitLabel}: ${numberFormat.format(usdPerUnit)} $", color = Color(0xFF68736C), fontSize = 13.sp)
                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { value -> quantityText = value.filter { it.isDigit() || it == '.' || it == ',' } },
                    label = { Text("أدخل كمية ${item.rechargeUnitLabel} المطلوبة") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
                )
                Divider(color = Color(0xFFE5E1D8))
                Text("السعر بالدولار", color = Color(0xFF68736C), fontSize = 12.sp)
                Text("${numberFormat.format(usd)} $", color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold, fontSize = 22.sp)
                Text("السعر بالليرة السورية", color = Color(0xFF68736C), fontSize = 12.sp)
                Text("${numberFormat.format(local)} ل.س", color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold, fontSize = 25.sp)
                if (item.showOrderButton) Button(
                    onClick = {
                        val phone = whatsappNumber.filter { it.isDigit() }
                        if (phone.isNotBlank() && quantity > java.math.BigDecimal.ZERO) {
                            val message = buildString {
                                append("طلب جديد من مركز الأصيل للاتصالات\n")
                                append("البرنامج: ${item.title}\n")
                                append("الكمية: ${numberFormat.format(quantity)} ${item.rechargeUnitLabel}\n")
                                append("السعر بالدولار: ${numberFormat.format(usd)} $\n")
                                append("السعر بالليرة: ${numberFormat.format(local)} ل.س")
                                if (extraMessage.isNotBlank()) append("\n$extraMessage")
                            }
                            val url = "https://wa.me/$phone?text=" + java.net.URLEncoder.encode(message, "UTF-8")
                            context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)))
                        }
                    },
                    enabled = quantity > java.math.BigDecimal.ZERO && whatsappNumber.filter { it.isDigit() }.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16834A))
                ) { Text("اطلب عبر واتساب", color = Color.White, fontWeight = FontWeight.Bold) }
                if (whatsappNumber.isBlank()) Text("سيتم تفعيل الطلب بعد إضافة رقم واتساب من معلومات الطلب في الإدارة.", color = Color(0xFF9A742B), fontSize = 11.sp)
            }
        }
    }
}


@Composable
internal fun PackageOrderPage(
    item: HomePackage,
    whatsappNumber: String,
    extraMessage: String,
    onBack: () -> Unit,
    dollarRate: Double = 0.0
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack) { Text("رجوع", color = Color(0xFF9A742B)) }
        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (item.imageUrl.startsWith("https://")) AsyncImage(item.imageUrl, contentDescription = item.title, modifier = Modifier.fillMaxWidth().height(170.dp), contentScale = ContentScale.Fit)
                Text(item.title, color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold, fontSize = 21.sp)
                if (item.description.isNotBlank()) Text(item.description, color = Color(0xFF68736C))
                PackagePriceDisplay(item, dollarRate, 22f, androidx.compose.ui.text.style.TextAlign.Start)
                if (item.showOrderButton) Button(
                    onClick = {
                        val phone = whatsappNumber.filter { it.isDigit() }
                        if (phone.isNotBlank()) {
                            val message = buildString {
                                append("طلب جديد من مركز الأصيل للاتصالات\n")
                                append("الباقة: ${item.title}\n")
                                if (item.autoPriceFromDollar) {
                                    val usd = item.priceUsd.replace(',', '.').toBigDecimalOrNull()
                                    if (usd != null) {
                                        append("السعر بالدولار: ${java.text.DecimalFormat("0.##").format(usd)} $\n")
                                        append("السعر بالليرة: ${java.text.DecimalFormat("#,##0").format(usd.multiply(java.math.BigDecimal.valueOf(dollarRate)).setScale(0, java.math.RoundingMode.HALF_UP))} ل.س\n")
                                    }
                                } else if (item.price.isNotBlank()) append("السعر: ${item.price}\n")
                                if (item.description.isNotBlank()) append("التفاصيل: ${item.description}\n")
                                if (extraMessage.isNotBlank()) append(extraMessage)
                            }
                            val url = "https://wa.me/$phone?text=" + java.net.URLEncoder.encode(message, "UTF-8")
                            context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)))
                        }
                    },
                    enabled = whatsappNumber.filter { it.isDigit() }.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16834A))
                ) { Text("اطلب عبر واتساب", color = Color.White, fontWeight = FontWeight.Bold) }
                if (whatsappNumber.isBlank()) Text("أضف رقم واتساب من صفحة معلومات الطلب في الإدارة لتفعيل الطلبات.", color = Color(0xFF9A742B), fontSize = 11.sp)
            }
        }
    }
}
