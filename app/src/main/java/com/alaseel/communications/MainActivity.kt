package com.alaseel.communications

import android.os.Bundle
import android.text.Html
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.UUID
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject

private val Black = Color(0xFFF3F0E7)
private val Gold = Color(0xFFD8BD7A)
private val Cream = Color(0xFF0B3B36)
private val DeepGreen = Color(0xFF0B3B36)
private val CardWhite = Color(0xFFFFFFFF)
private val MutedText = Color(0xFF68736C)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AlAseelApp() }
    }
}

private data class Product(val id: String, val name: String, val buyUsd: Double, val sellUsd: Double, val sellSyp: Double)
private data class Repair(val id: String, val customer: String, val phone: String, val device: String, val issue: String, val status: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlAseelApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("alaseel_local", android.content.Context.MODE_PRIVATE) }
    var page by rememberSaveable { mutableStateOf("home") }
    var isAdmin by rememberSaveable { mutableStateOf(false) }
    var products by remember { mutableStateOf(listOf<Product>()) }
    var repairs by remember { mutableStateOf(listOf<Repair>()) }
    var exchange by remember { mutableStateOf(prefs.getString("exchange", "15000") ?: "15000") }
    var currency by rememberSaveable { mutableStateOf("العملتان") }
    var tickerDuration by remember { mutableFloatStateOf(prefs.getFloat("ticker_duration", 24f)) }
    var tickerHeight by remember { mutableFloatStateOf(prefs.getFloat("ticker_height", 46f)) }
    var tickerFontSize by remember { mutableFloatStateOf(prefs.getFloat("ticker_font_size", 13f)) }
    var tickerDirection by remember { mutableStateOf(prefs.getString("ticker_direction", "من اليسار لليمين") ?: "من اليسار لليمين") }
    var tickerCurrencies by remember { mutableStateOf((prefs.getStringSet("ticker_currencies", setOf("USD", "EUR", "TRY")) ?: setOf("USD", "EUR", "TRY")).toSet()) }
    var backgroundOpacity by remember { mutableFloatStateOf(prefs.getFloat("background_opacity", 22f)) }
    var cardBorderWidth by remember { mutableFloatStateOf(prefs.getFloat("card_border_width", 1.5f)) }

    MaterialTheme(colorScheme = lightColorScheme(primary = Gold, background = Black, surface = CardWhite, onPrimary = DeepGreen, onBackground = DeepGreen, onSurface = DeepGreen)) {
        CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
            Box(Modifier.fillMaxSize()) {
                AsyncImage(
                    model = "https://pma.sy/assets/bg-BChKB1it.png",
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().graphicsLayer { alpha = backgroundOpacity / 100f }
                )
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                topBar = {
                    if (page == "home") CenterAlignedTopAppBar(
                        title = { Text("مركز الأصيل للاتصالات", color = Gold, fontWeight = FontWeight.Bold) },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = DeepGreen, titleContentColor = Color.White)
                    )
                },
                bottomBar = {
                    NavigationBar(containerColor = DeepGreen) {
                        listOf(Triple("home", "الرئيسية", Icons.Default.Home), Triple("exchange", "البورصة", Icons.Default.ShowChart), Triple("products", "المنتجات", Icons.Default.Inventory2), Triple("repair", "الصيانة", Icons.Default.Build), Triple("admin", "الإدارة", Icons.Default.Settings)).forEach { item ->
                            NavigationBarItem(selected = page == item.first, onClick = { page = item.first }, icon = { Icon(item.third, null) }, label = { Text(item.second) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = DeepGreen, selectedTextColor = Color.White, indicatorColor = Gold, unselectedIconColor = Color(0xFFE8E1D0), unselectedTextColor = Color(0xFFE8E1D0)))
                        }
                    }
                }
            ) { padding ->
                Column(Modifier.fillMaxSize().padding(padding)) {
                    CurrencyTicker(tickerDuration.toInt(), tickerHeight, tickerFontSize, tickerDirection, tickerCurrencies, onOpenExchange = { page = "exchange" })
                    Column(Modifier.fillMaxSize().padding(16.dp)) {
                    when (page) {
                        "exchange" -> ExchangePage(cardBorderWidth)
                        "home" -> HomePage(onProducts = { page = "products" }, onRepair = { page = "repair" }, onAdmin = { page = "admin" })
                        "products" -> ProductsPage(products, exchange.toDoubleOrNull() ?: 0.0, currency, onCurrency = { currency = it })
                        "repair" -> RepairPage(repairs, onAdd = { c, p, d, i -> repairs = repairs + Repair(UUID.randomUUID().toString(), c, p, d, i, "تم استلام الجهاز") })
                        "admin" -> AdminPage(
                            isAdmin = isAdmin,
                            backgroundOpacity = backgroundOpacity,
                            cardBorderWidth = cardBorderWidth,
                            onCardBorderWidth = { cardBorderWidth = it; prefs.edit().putFloat("card_border_width", it).apply() },
                            onBackgroundOpacity = { backgroundOpacity = it; prefs.edit().putFloat("background_opacity", it).apply() },
                            tickerDuration = tickerDuration,
                            onTickerDuration = { tickerDuration = it; prefs.edit().putFloat("ticker_duration", it).apply() },
                            tickerHeight = tickerHeight,
                            onTickerHeight = { tickerHeight = it; prefs.edit().putFloat("ticker_height", it).apply() },
                            tickerFontSize = tickerFontSize,
                            onTickerFontSize = { tickerFontSize = it; prefs.edit().putFloat("ticker_font_size", it).apply() },
                            tickerDirection = tickerDirection,
                            onTickerDirection = { tickerDirection = it; prefs.edit().putString("ticker_direction", it).apply() },
                            tickerCurrencies = tickerCurrencies,
                            onToggleCurrency = { code -> if (code !in tickerCurrencies || tickerCurrencies.size > 1) { tickerCurrencies = if (code in tickerCurrencies) tickerCurrencies - code else tickerCurrencies + code; prefs.edit().putStringSet("ticker_currencies", tickerCurrencies).apply() } },
                            onAddCurrency = { code -> tickerCurrencies = tickerCurrencies + code.uppercase(); prefs.edit().putStringSet("ticker_currencies", tickerCurrencies).apply() },
                            onLogin = { user, pass ->
                                val saved = prefs.getString("admin_password", null)
                                if (user == "اسلام" && (saved == null || pass == saved)) {
                                    if (saved == null) prefs.edit().putString("admin_password", pass).apply()
                                    isAdmin = true
                                }
                            },
                            products = products,
                            repairs = repairs,
                            exchange = exchange,
                            onExchange = { exchange = it; prefs.edit().putString("exchange", it).apply() },
                            onAddProduct = { name, buy, margin ->
                                val usd = buy * (1.0 + margin / 100.0)
                                val rate = exchange.toDoubleOrNull() ?: 0.0
                                products = products + Product(UUID.randomUUID().toString(), name, buy, usd, usd * rate)
                            },
                            onStatus = { id, status -> repairs = repairs.map { if (it.id == id) it.copy(status = status) else it } },
                            onLogout = { isAdmin = false }
                        )
                    }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun CurrencyTicker(speedSeconds: Int, heightDp: Float, fontSizeSp: Float, direction: String, selectedCurrencies: Set<String>, onOpenExchange: () -> Unit) {
    var rates by remember { mutableStateOf(listOf<Triple<String, String, String>>()) }
    var loadingError by remember { mutableStateOf(false) }

    LaunchedEffect(selectedCurrencies) {
        while (true) {
            try {
                val response = withContext(Dispatchers.IO) {
                    URL("https://lirascope.syria-cloud.sy/api/v1/rates/latest?currencies=" + selectedCurrencies.joinToString(",") + "&lang=ar")
                        .openConnection().apply {
                            connectTimeout = 12000
                            readTimeout = 12000
                            setRequestProperty("Accept", "application/json")
                        }.getInputStream().bufferedReader().use { it.readText() }
                }
                val root = JSONObject(response)
                val array = root.optJSONArray("effectiveRates")
                    ?: root.optJSONArray("marketRates")
                    ?: root.optJSONArray("cbsRates")
                if (array == null) throw IllegalStateException("لا توجد بيانات أسعار")
                val flags = mapOf("USD" to "🇺🇸", "EUR" to "🇪🇺", "TRY" to "🇹🇷", "SAR" to "🇸🇦", "AED" to "🇦🇪", "GBP" to "🇬🇧", "JOD" to "🇯🇴", "KWD" to "🇰🇼", "EGP" to "🇪🇬", "QAR" to "🇶🇦", "CHF" to "🇨🇭", "CAD" to "🇨🇦", "AUD" to "🇦🇺")
                val found = mutableListOf<Triple<String, String, String>>()
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val code = item.optString("currency")
                    if (code !in selectedCurrencies) continue
                    val flag = flags[code] ?: code
                    val buy = item.optDouble("buy", Double.NaN)
                    val sell = item.optDouble("sell", Double.NaN)
                    if (!buy.isNaN() && !sell.isNaN()) {
                        found.add(Triple(flag, "%.2f".format(buy), "%.2f".format(sell)))
                    }
                }
                if (found.isEmpty()) throw IllegalStateException("لا توجد أسعار")
                rates = found
                loadingError = false
            } catch (e: Exception) {
                if (rates.isEmpty()) loadingError = true
            }
            delay(60_000)
        }
    }

    val density = LocalDensity.current
    var segmentWidthPx by remember { mutableFloatStateOf(0f) }
    val offset = remember { Animatable(0f) }

    LaunchedEffect(segmentWidthPx, rates, speedSeconds, direction) {
        if (segmentWidthPx > 0f && rates.isNotEmpty()) {
            offset.snapTo(if (direction == "من اليسار لليمين") -segmentWidthPx else 0f)
            while (true) {
                offset.animateTo(
                    targetValue = if (direction == "من اليسار لليمين") 0f else -segmentWidthPx,
                    animationSpec = tween(
                        durationMillis = (speedSeconds * 1000).coerceAtLeast(1000),
                        easing = LinearEasing
                    )
                )
                // النسختان متطابقتان تماماً؛ نرجع للصفر دون حركة مرئية.
                offset.snapTo(if (direction == "من اليسار لليمين") -segmentWidthPx else 0f)
            }
        }
    }

    CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = Modifier.fillMaxWidth().height(heightDp.dp)
                .background(Color(0xFF0B3B36))
                .clipToBounds()
                .clickable { onOpenExchange() },
            contentAlignment = Alignment.CenterStart
        ) {
            if (rates.isEmpty()) {
                Text(
                    if (loadingError) "تعذر تحميل الأسعار حالياً — تحقق من اتصال الإنترنت" else "جاري تحميل أسعار العملات...",
                    color = Color.White,
                    fontSize = fontSizeSp.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Row(
                    modifier = Modifier.wrapContentWidth(unbounded = true)
                        .graphicsLayer { translationX = offset.value },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(2) {
                        CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(
                                modifier = Modifier.wrapContentWidth(unbounded = true)
                                    .onSizeChanged { segmentWidthPx = it.width.toFloat() },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                rates.forEachIndexed { index, rate ->
                                    if (index > 0) {
                                        Text("   🦅   ", color = Gold, fontSize = fontSizeSp.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                    Text("▲", color = Color(0xFF36D477), fontSize = fontSizeSp.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.width(3.dp))
                                    Text(rate.second, color = Color.White, fontSize = fontSizeSp.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    Spacer(Modifier.width(7.dp))
                                    // العلم بين سعري الشراء والبيع.
                                    Text(rate.first, fontSize = (fontSizeSp + 2f).sp, maxLines = 1)
                                    Spacer(Modifier.width(7.dp))
                                    Text("▼", color = Color(0xFFFF5252), fontSize = fontSizeSp.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.width(3.dp))
                                    Text(rate.third, color = Color.White, fontSize = fontSizeSp.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                                // عقاب في نهاية كل دورة للشريط.
                                Spacer(Modifier.width(12.dp))
                                Text("🦅", color = Gold, fontSize = (fontSizeSp + 3f).sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun ExchangePage(cardBorderWidth: Float) {
    var section by rememberSaveable { mutableStateOf("العملات") }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("البورصة", color = Gold, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("العملات", "الذهب", "الطاقة").forEach { item ->
                Box(
                    modifier = Modifier.weight(1f).height(48.dp)
                        .background(
                            if (section == item) Gold else Color(0xFFE5DFD1),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { section = item },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        item,
                        color = if (section == item) Black else Cream,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        key(section) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds()
            ) {
                when (section) {
                    "العملات" -> CurrencyMarketList(cardBorderWidth)
                    "الذهب" -> GoldMarketList()
                    else -> EnergyPage()
                }
            }
        }
    }
}

private data class CurrencyMarketRow(
    val code: String,
    val flag: String,
    val country: String,
    val change: String,
    val buy: String,
    val sell: String,
    val buyOld: String,
    val sellOld: String
)

@Composable
private fun CurrencyMarketList(cardBorderWidth: Float) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("alaseel_local", android.content.Context.MODE_PRIVATE) }
    val listState = rememberLazyListState()
    var draggingCurrency by remember { mutableStateOf<String?>(null) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var rows by remember { mutableStateOf(listOf<CurrencyMarketRow>()) }
    val currentRows by rememberUpdatedState(rows)
    var failed by remember { mutableStateOf(false) }
    var lastUpdated by remember { mutableStateOf("لم يتم التحديث بعد") }
    var currencyAge by rememberSaveable { mutableStateOf(prefs.getString("currency_age", "جديدة") ?: "جديدة") }

    LaunchedEffect(Unit) {
        while (true) {
            try {
                val body = withContext(Dispatchers.IO) {
                    URL("https://sp-today.com/currencies").openConnection()
                        .apply {
                            connectTimeout = 15000
                            readTimeout = 15000
                            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
                            setRequestProperty("Accept", "text/html")
                        }.getInputStream().bufferedReader().use { it.readText() }
                }
                val names = mapOf(
                    "USD" to ("🇺🇸" to "الولايات المتحدة"),
                    "EUR" to ("🇪🇺" to "الاتحاد الأوروبي"),
                    "TRY" to ("🇹🇷" to "تركيا"),
                    "SAR" to ("🇸🇦" to "السعودية"),
                    "AED" to ("🇦🇪" to "الإمارات"),
                    "EGP" to ("🇪🇬" to "مصر"),
                    "LYD" to ("🇱🇾" to "ليبيا"),
                    "JOD" to ("🇯🇴" to "الأردن"),
                    "KWD" to ("🇰🇼" to "الكويت"),
                    "GBP" to ("🇬🇧" to "بريطانيا"),
                    "QAR" to ("🇶🇦" to "قطر"),
                    "BHD" to ("🇧🇭" to "البحرين"),
                    "SEK" to ("🇸🇪" to "السويد"),
                    "CAD" to ("🇨🇦" to "كندا"),
                    "OMR" to ("🇴🇲" to "عُمان"),
                    "NOK" to ("🇳🇴" to "النرويج"),
                    "DKK" to ("🇩🇰" to "الدنمارك"),
                    "DZD" to ("🇩🇿" to "الجزائر"),
                    "MAD" to ("🇲🇦" to "المغرب"),
                    "TND" to ("🇹🇳" to "تونس"),
                    "RUB" to ("🇷🇺" to "روسيا"),
                    "MYR" to ("🇲🇾" to "ماليزيا"),
                    "BRL" to ("🇧🇷" to "البرازيل"),
                    "NZD" to ("🇳🇿" to "نيوزيلندا"),
                    "CHF" to ("🇨🇭" to "سويسرا"),
                    "AUD" to ("🇦🇺" to "أستراليا"),
                    "ZAR" to ("🇿🇦" to "جنوب أفريقيا"),
                    "IQD" to ("🇮🇶" to "العراق"),
                    "IRR" to ("🇮🇷" to "إيران"),
                    "SGD" to ("🇸🇬" to "سنغافورة")
                )
                val fresh = mutableListOf<CurrencyMarketRow>()
                val rowPattern = Regex("(?is)<tr[^>]*>(.*?)</tr>")
                val cellPattern = Regex("(?is)<td[^>]*>(.*?)</td>")
                val decimalPattern = Regex("([0-9][0-9,]*\\.[0-9]+)")
                val oldPricePattern = Regex("([0-9][0-9,]*)\\s*قديمة", RegexOption.IGNORE_CASE)
                val changePattern = Regex("([▲▼]?\\s*[+-]?\\s*[0-9]+(?:\\.[0-9]+)?)\\s*%", RegexOption.IGNORE_CASE)
                for (match in rowPattern.findAll(body)) {
                    val htmlRow = match.groupValues[1]
                    val code = Regex("(?i)/currency/([a-z]{3})").find(htmlRow)?.groupValues?.get(1)?.uppercase() ?: continue
                    val cells = cellPattern.findAll(htmlRow).map { cell ->
                        Html.fromHtml(cell.groupValues[1], Html.FROM_HTML_MODE_LEGACY).toString()
                            .replace('\u00A0', ' ').replace(Regex("\\s+"), " ").trim()
                    }.toList()
                    if (cells.size < 4) continue
                    val buyCell = cells[1]
                    val sellCell = cells[2]
                    val buy = decimalPattern.find(buyCell)?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull()
                    val sell = decimalPattern.find(sellCell)?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull()
                    val oldBuy = oldPricePattern.find(buyCell)?.groupValues?.get(1)?.replace(",", "")?.toLongOrNull()
                    val oldSell = oldPricePattern.find(sellCell)?.groupValues?.get(1)?.replace(",", "")?.toLongOrNull()
                    if (buy == null || sell == null || oldBuy == null || oldSell == null) continue
                    val changeCell = cells.firstOrNull { it.contains("%") }.orEmpty()
                    val rawChange = changePattern.find(changeCell)?.groupValues?.get(1).orEmpty()
                    val changeNumber = rawChange.replace("▲", "").replace("▼", "").replace("+", "").replace(" ", "").toDoubleOrNull()
                    val change = changeNumber?.let { (if (it > 0) "+" else "") + "%.2f%%".format(java.util.Locale.US, it) } ?: "0.00%"
                    val info = names[code] ?: ("🏳️" to code)
                    fresh.add(CurrencyMarketRow(code, info.first, info.second, change,
                        "%.2f".format(java.util.Locale.US, buy), "%.2f".format(java.util.Locale.US, sell),
                        "%,d".format(java.util.Locale.US, oldBuy), "%,d".format(java.util.Locale.US, oldSell)))
                }
                if (fresh.isEmpty()) throw IllegalStateException("لم نتمكن من قراءة جدول العملات من المصدر")
                val savedOrder = prefs.getString("currency_market_order", "").orEmpty().split("|").filter { it.isNotBlank() }
                rows = fresh.sortedBy { row ->
                    val position = savedOrder.indexOf(row.code)
                    if (position < 0) Int.MAX_VALUE else position
                }
                lastUpdated = java.text.SimpleDateFormat("yyyy/MM/dd  HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
                failed = false
            } catch (_: Exception) {
                if (rows.isEmpty()) failed = true
            }
            delay(60_000)
        }
    }

    Column(Modifier.fillMaxSize()) {
        Text(
            "آخر تحديث للأسعار: $lastUpdated",
            color = Color(0xFF0B3B36),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 5.dp)
        )
        Text(
            "يمكنك الضغط مطولاً وسحب العملات وإفلاتها لترتيبها بالشكل الذي يناسبك",
            color = Color(0xFF0B3B36),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp)
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("جديدة", "قديمة", "كلاهما").forEach { option ->
                FilterChip(selected = currencyAge == option, onClick = { currencyAge = option; prefs.edit().putString("currency_age", option).apply() }, label = { Text(option) }, modifier = Modifier.weight(1f))
            }
        }
        if (rows.isEmpty()) {
            EmptyMessage(if (failed) "تعذر تحميل الأسعار حالياً" else "جاري تحميل الأسعار...")
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("اسم العملة", modifier = Modifier.weight(1f), color = Color(0xFF0B3B36), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                Text("شراء", modifier = Modifier.width(70.dp), color = Color(0xFF0B3B36), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Start)
                Text("مبيع", modifier = Modifier.width(70.dp), color = Color(0xFF0B3B36), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Start)
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(9.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(rows, key = { it.code }) { row ->
                    val isDragging = draggingCurrency == row.code
                    Card(
                        modifier = Modifier.fillMaxWidth()
                            .border(cardBorderWidth.dp, Color(0xFF0B3B36), RoundedCornerShape(12.dp))
                            .graphicsLayer {
                                translationY = if (isDragging) dragOffsetPx else 0f
                                shadowElevation = if (isDragging) 12.dp.toPx() else 0f
                                alpha = if (isDragging) 0.94f else 1f
                            }
                            .pointerInput(row.code) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        draggingCurrency = row.code
                                        dragOffsetPx = 0f
                                    },
                                    onDragEnd = {
                                        draggingCurrency = null
                                        dragOffsetPx = 0f
                                    },
                                    onDragCancel = {
                                        draggingCurrency = null
                                        dragOffsetPx = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val activeKey = draggingCurrency ?: return@detectDragGesturesAfterLongPress
                                        dragOffsetPx += dragAmount.y
                                        val visible = listState.layoutInfo.visibleItemsInfo
                                        val activeInfo = visible.firstOrNull { it.key == activeKey } ?: return@detectDragGesturesAfterLongPress
                                        val draggedCenter = activeInfo.offset + activeInfo.size / 2f + dragOffsetPx
                                        val targetInfo = visible.firstOrNull { info ->
                                            info.key != activeKey && draggedCenter >= info.offset && draggedCenter <= info.offset + info.size
                                        }
                                        val from = currentRows.indexOfFirst { it.code == activeKey }
                                        val target = targetInfo?.let { info -> currentRows.indexOfFirst { it.code == info.key } } ?: -1
                                        if (from >= 0 && target >= 0 && target != from) {
                                            val reordered = currentRows.toMutableList().apply { add(target, removeAt(from)) }
                                            rows = reordered
                                            prefs.edit().putString("currency_market_order", reordered.joinToString("|") { it.code }).apply()
                                            dragOffsetPx = targetInfo?.let { draggedCenter - (it.offset + it.size / 2f) } ?: 0f
                                        }
                                    }
                                )
                            },
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (isDragging) 8.dp else 1.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(row.flag, fontSize = 27.sp, maxLines = 1)
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(row.country, color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(row.code, color = Color(0xFF68736C), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                        val changeValue = row.change.replace("%", "").replace("+", "").toDoubleOrNull()
                                        Text(
                                            row.change,
                                            color = when { changeValue == null -> Color(0xFF68736C); changeValue >= 0 -> Color(0xFF23834E); else -> Color(0xFFB33B35) },
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                        if (changeValue != null) Text(if (changeValue >= 0) "▲" else "▼", color = if (changeValue >= 0) Color(0xFF23834E) else Color(0xFFB33B35), fontSize = 10.sp)
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.width(70.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    if (currencyAge != "قديمة") Text(row.buy, color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    if (currencyAge == "قديمة") Text(row.buyOld, color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    if (currencyAge == "كلاهما") Text(row.buyOld, color = Color(0xFF68736C), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                                Column(Modifier.width(70.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    if (currencyAge != "قديمة") Text(row.sell, color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    if (currencyAge == "قديمة") Text(row.sellOld, color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    if (currencyAge == "كلاهما") Text(row.sellOld, color = Color(0xFF68736C), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class PreciousMetalRate(
    val title: String,
    val buySyp: String,
    val sellSyp: String,
    val buyUsd: String,
    val sellUsd: String,
    val change: String
)

private fun jsonValue(obj: JSONObject, vararg keys: String): String {
    for (key in keys) {
        if (obj.has(key) && !obj.isNull(key)) {
            val value = obj.opt(key)
            if (value is JSONObject || value is org.json.JSONArray) continue
            val text = value.toString().trim()
            if (text.isNotEmpty() && text != "null") return text
        }
    }
    return ""
}

private fun collectPreciousRates(value: Any?, out: MutableList<PreciousMetalRate>) {
    when (value) {
        is JSONObject -> {
            val title = jsonValue(value, "title", "name", "label", "metal", "karat", "product", "item")
            val buySyp = jsonValue(value, "buy_syp", "buySyp", "syp_buy", "buy_lbp", "buy")
            val sellSyp = jsonValue(value, "sell_syp", "sellSyp", "syp_sell", "sell_lbp", "sell")
            val buyUsd = jsonValue(value, "buy_usd", "buyUsd", "usd_buy")
            val sellUsd = jsonValue(value, "sell_usd", "sellUsd", "usd_sell")
            val change = jsonValue(value, "change_percent", "changePercent", "change", "percentage")
            if (title.isNotBlank() && (buySyp.isNotBlank() || sellSyp.isNotBlank() || buyUsd.isNotBlank() || sellUsd.isNotBlank())) {
                out.add(PreciousMetalRate(title, buySyp, sellSyp, buyUsd, sellUsd, change))
            }
            val keys = value.keys()
            while (keys.hasNext()) collectPreciousRates(value.opt(keys.next()), out)
        }
        is org.json.JSONArray -> for (i in 0 until value.length()) collectPreciousRates(value.opt(i), out)
    }
}

@Composable
private fun GoldMarketList() {
    var rates by remember { mutableStateOf(listOf<PreciousMetalRate>()) }
    var updatedAt by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            try {
                val pageText = withContext(Dispatchers.IO) {
                    val html = URL("https://sp-today.com/gold").openConnection().apply {
                        connectTimeout = 15000
                        readTimeout = 15000
                        setRequestProperty("User-Agent", "Mozilla/5.0")
                    }.getInputStream().bufferedReader().use { it.readText() }
                    Html.fromHtml(html, Html.FROM_HTML_MODE_LEGACY).toString()
                        .replace(160.toChar(), ' ').replace(Regex("\\s+"), " ")
                }
                val found = mutableListOf<PreciousMetalRate>()
                val rowPattern = Regex("(?is)<tr[^>]*>(.*?)</tr>")
                val cellPattern = Regex("(?is)<td[^>]*>(.*?)</td>")
                val numberPattern = Regex("([0-9][0-9,]*\\.[0-9]{2})")
                listOf(24, 22, 21, 18, 14).forEach { karat ->
                    val row = rowPattern.findAll(html).firstOrNull { it.value.contains("\${karat}K", ignoreCase = true) }
                    if (row != null) {
                        val cells = cellPattern.findAll(row.groupValues[1]).map { cell ->
                            Html.fromHtml(cell.groupValues[1], Html.FROM_HTML_MODE_LEGACY).toString()
                                .replace('\u00A0', ' ').replace(Regex("\\s+"), " ").trim()
                        }.toList()
                        val priceCells = cells.filter { it.contains("قديمة") }
                        val buy = priceCells.getOrNull(0)?.let { numberPattern.find(it)?.groupValues?.get(1) }.orEmpty()
                        val sell = priceCells.getOrNull(1)?.let { numberPattern.find(it)?.groupValues?.get(1) }.orEmpty()
                        if (buy.isNotBlank() && sell.isNotBlank()) found.add(PreciousMetalRate("ذهب عيار $karat", buy, sell, "", "", ""))
                    }
                }
                rates = found
                updatedAt = Regex("آخر تحديث:\\s*([^|]+)").find(pageText)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                failed = false
                loading = false
            } catch (_: Exception) {
                failed = true
                loading = false
            }
            delay(5 * 60 * 1000L)
        }
    }

    Column(
        Modifier.fillMaxSize().background(Color(0xFFF4F1E8), RoundedCornerShape(18.dp)).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().background(Color(0xFF0B3B36), RoundedCornerShape(16.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text("أسعار الذهب في سوريا", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Text("أسعار عيارات الذهب — عرض مستقل داخل التطبيق", color = Color(0xFFE8E1D0), fontSize = 12.sp)
            if (updatedAt.isNotBlank()) Text(updatedAt, color = Color(0xFFD9BD79), fontSize = 11.sp)
        }
        when {
            rates.isNotEmpty() -> Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                rates.forEach { rate ->
                    Card(
                        modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFD8BD7A), RoundedCornerShape(15.dp)),
                        shape = RoundedCornerShape(15.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(rate.title, color = Color(0xFF0B3B36), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                                if (rate.change.isNotBlank()) Text(rate.change, color = if (rate.change.contains("-") || rate.change.contains("↓")) Color(0xFFB33B35) else Color(0xFF23834E), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(Modifier.weight(1f).background(Color(0xFFF4F1E8), RoundedCornerShape(10.dp)).padding(10.dp)) {
                                    Text("شراء", color = Color(0xFF68736C), fontSize = 12.sp)
                                    if (rate.buySyp.isNotBlank()) Text(rate.buySyp + " ل.س", color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold)
                                    if (rate.buyUsd.isNotBlank()) Text("$" + rate.buyUsd, color = Color(0xFF68736C), fontSize = 12.sp)
                                }
                                Column(Modifier.weight(1f).background(Color(0xFFF4F1E8), RoundedCornerShape(10.dp)).padding(10.dp)) {
                                    Text("مبيع", color = Color(0xFF68736C), fontSize = 12.sp)
                                    if (rate.sellSyp.isNotBlank()) Text(rate.sellSyp + " ل.س", color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold)
                                    if (rate.sellUsd.isNotBlank()) Text("$" + rate.sellUsd, color = Color(0xFF68736C), fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
            loading -> EmptyMessage("جاري تحميل نشرة المعادن الثمينة...")
            failed -> EmptyMessage("تعذر تحميل النشرة الرسمية حالياً. تحقق من اتصال الإنترنت.")
        }
        Text("المصدر: الليرة اليوم — أسعار الذهب المنشورة", color = Color(0xFF68736C), fontSize = 10.sp)
    }
}

private data class EnergyPrice(val name: String, val unit: String, val price: String)

@Composable
private fun EnergyPage() {
    var category by rememberSaveable { mutableStateOf("الوقود") }
    var prices by remember { mutableStateOf(listOf<EnergyPrice>()) }
    var sourceUpdated by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            try {
                val text = withContext(Dispatchers.IO) {
                    val html = URL("https://sp-today.com/energy").openConnection().apply {
                        connectTimeout = 15000
                        readTimeout = 15000
                        setRequestProperty("User-Agent", "Mozilla/5.0")
                    }.getInputStream().bufferedReader().use { it.readText() }
                    Html.fromHtml(html, Html.FROM_HTML_MODE_LEGACY).toString()
                        .replace(160.toChar(), ' ').replace(Regex("\\s+"), " ")
                }
                val fresh = mutableListOf<EnergyPrice>()
                val linkPattern = Regex("(?is)<a\\b[^>]*>(.*?)</a>")
                val pricePattern = Regex("([0-9][0-9,]*(?:\\.[0-9]+)?)\\s*ل\\.س")
                for (link in linkPattern.findAll(html)) {
                    val label = Html.fromHtml(link.groupValues[1], Html.FROM_HTML_MODE_LEGACY).toString()
                        .replace(160.toChar(), ' ').replace(Regex("\\s+"), " ").trim()
                    val price = pricePattern.find(label)?.groupValues?.get(1) ?: continue
                    val item = when {
                        label.contains("بنزين 95") -> EnergyPrice("بنزين 95", "لتر", price)
                        label.contains("بنزين 90") -> EnergyPrice("بنزين 90", "لتر", price)
                        label.contains("مازوت", ignoreCase = true) -> EnergyPrice("المازوت", "لتر", price)
                        label.contains("غاز") && label.contains("أسطوانة") -> EnergyPrice("الغاز المنزلي", "أسطوانة 10 كيلو", price)
                        label.contains("منازل") && label.contains("أقل من 300") -> EnergyPrice("الكهرباء المنزلية حتى 300", "كيلوواط ساعي", price)
                        label.contains("منازل") && label.contains("أكثر من 300") -> EnergyPrice("الكهرباء المنزلية فوق 300", "كيلوواط ساعي", price)
                        label.contains("صناعي") -> EnergyPrice("الكهرباء الصناعية", "كيلوواط ساعي", price)
                        else -> null
                    }
                    if (item != null && fresh.none { it.name == item.name }) fresh.add(item)
                }
                if (fresh.isEmpty()) throw IllegalStateException("لم يتم العثور على أسعار الطاقة")
                prices = fresh
                sourceUpdated = Regex("آخر تحديث:\\s*([^|]+)").find(text)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                failed = false
                loading = false
            } catch (_: Exception) {
                failed = true
                loading = false
            }
            delay(10 * 60 * 1000L)
        }
    }

    val fuelItems = listOf(
        "بنزين 95" to "لتر",
        "بنزين 90" to "لتر",
        "المازوت" to "لتر",
        "الغاز المنزلي" to "أسطوانة"
    )
    val electricityItems = listOf(
        "الكهرباء المنزلية حتى 300" to "كيلوواط ساعي",
        "الكهرباء المنزلية فوق 300" to "كيلوواط ساعي",
        "الكهرباء الصناعية" to "كيلوواط ساعي"
    )
    val items = if (category == "الوقود") fuelItems else electricityItems
    val visiblePrices = prices.filter { if (category == "الوقود") it.name.contains("بنزين") || it.name.contains("مازوت") || it.name.contains("غاز") else it.name.contains("الكهرباء") }

    Column(
        Modifier.fillMaxSize()
            .background(Color(0xFFF3F0E7), RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            Modifier.fillMaxWidth()
                .background(Color(0xFF0B3B36), RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text("أسعار الطاقة في سوريا", color = Color(0xFFD9BD79), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Text("الوقود والغاز والكهرباء — كل سعر ببطاقة مستقلة", color = Color(0xFFE8E1D0), fontSize = 12.sp)
            if (sourceUpdated.isNotBlank()) Text("آخر تحديث: $sourceUpdated", color = Color(0xFFD9BD79), fontSize = 11.sp)
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("الوقود", "الكهرباء").forEach { tab ->
                Box(
                    Modifier.weight(1f).height(44.dp)
                        .background(
                            if (category == tab) Color(0xFFD8BD7A) else Color(0xFFE5DFD1),
                            RoundedCornerShape(11.dp)
                        )
                        .clickable { category = tab },
                    contentAlignment = Alignment.Center
                ) {
                    Text(tab, color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold)
                }
            }
        }

        Text(if (category == "الوقود") "المشتقات النفطية والغاز" else "تعرفة الكهرباء", color = Color(0xFF0B3B36), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)

        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items.forEach { item ->
                val live = visiblePrices.firstOrNull { it.name == item.first }
                Card(
                    modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFD8BD7A), RoundedCornerShape(14.dp)),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(item.first, color = Color(0xFF0B3B36), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("وحدة التسعير: ${item.second}", color = Color(0xFF77766F), fontSize = 11.sp)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(live?.price?.plus(" ل.س") ?: "—", color = Color(0xFF0B3B36), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                            Text(if (live != null) "حسب آخر نشرة منشورة" else "السعر غير متاح حالياً", color = Color(0xFF9A6D32), fontSize = 10.sp)
                        }
                    }
                }
            }
        }
        Text(
            when { prices.isNotEmpty() -> "المصدر: الليرة اليوم — الأسعار المنشورة. ${if (sourceUpdated.isNotBlank()) "آخر تحديث $sourceUpdated" else ""}"; loading -> "جاري جلب الأسعار من المصدر..."; failed -> "تعذر جلب الأسعار حالياً؛ حاول لاحقاً."; else -> "لا توجد أسعار منشورة حالياً." },
            color = Color(0xFF68736C),
            fontSize = 10.sp
        )
    }
}

@Composable
private fun MarketInfoCard(title: String, description: String) {
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = CardWhite)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = Gold, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(description, color = Cream)
        }
    }
}

@Composable
private fun HomePage(onProducts: () -> Unit, onRepair: () -> Unit, onAdmin: () -> Unit) {
    Spacer(Modifier.height(22.dp))
    Text("أهلاً بكم في", color = DeepGreen, fontSize = 20.sp)
    Text("مركز الأصيل للاتصالات", color = DeepGreen, fontSize = 29.sp, fontWeight = FontWeight.ExtraBold)
    Spacer(Modifier.height(10.dp))
    Text("بيع الموبايلات والإكسسوارات وخدمات الصيانة", color = Cream)
    Spacer(Modifier.height(28.dp))
    GoldButton("تصفح المنتجات", onProducts)
    GoldButton("طلب صيانة ومتابعة الجهاز", onRepair)
    GoldButton("دخول الإدارة", onAdmin)
    Spacer(Modifier.height(28.dp))
    Text("نسخة تجريبية أولية — الأسعار والطلبات محفوظة محلياً أثناء تشغيل التطبيق", color = MutedText, fontSize = 11.sp)
}

@Composable
private fun ProductsPage(products: List<Product>, rate: Double, currency: String, onCurrency: (String) -> Unit) {
    Text("المنتجات", color = DeepGreen, fontSize = 23.sp, fontWeight = FontWeight.Bold)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("عرض الأسعار:", color = Cream)
        Spacer(Modifier.width(8.dp))
        listOf("العملتان", "دولار", "ليرة").forEach { value ->
            FilterChip(selected = currency == value, onClick = { onCurrency(value) }, label = { Text(value) })
        }
    }
    if (products.isEmpty()) EmptyMessage("لا توجد منتجات حالياً. يمكن للمدير إضافتها من لوحة الإدارة.")
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(products) { p ->
            Card(colors = CardDefaults.cardColors(containerColor = CardWhite), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text(p.name, color = DeepGreen, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    if (currency != "ليرة") Text("$" + "%.2f".format(p.sellUsd), color = Cream)
                    if (currency != "دولار") Text("%.0f ل.س".format(p.sellSyp), color = Cream)
                }
            }
        }
    }
}

@Composable
private fun RepairPage(repairs: List<Repair>, onAdd: (String, String, String, String) -> Unit) {
    var customer by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var device by rememberSaveable { mutableStateOf("") }
    var issue by rememberSaveable { mutableStateOf("") }
    Text("طلب صيانة", color = DeepGreen, fontSize = 23.sp, fontWeight = FontWeight.Bold)
    OutlinedTextField(customer, { customer = it }, label = { Text("اسم الزبون") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(phone, { phone = it }, label = { Text("رقم الهاتف") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
    OutlinedTextField(device, { device = it }, label = { Text("نوع الجهاز") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(issue, { issue = it }, label = { Text("العطل أو المشكلة") }, modifier = Modifier.fillMaxWidth())
    GoldButton("إرسال طلب الصيانة", { if (customer.isNotBlank() && device.isNotBlank() && issue.isNotBlank()) { onAdd(customer, phone, device, issue); customer = ""; phone = ""; device = ""; issue = "" } })
    Text("متابعة طلبات الصيانة", color = DeepGreen, fontWeight = FontWeight.Bold)
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(repairs) { r ->
            Card(colors = CardDefaults.cardColors(containerColor = CardWhite)) {
                Column(Modifier.padding(12.dp)) {
                    Text(r.device + " — " + r.customer, color = DeepGreen, fontWeight = FontWeight.Bold)
                    Text(r.issue, color = Cream)
                    Text("الحالة: " + r.status, color = Gold)
                }
            }
        }
    }
}

@Composable
private fun AdminPage(isAdmin: Boolean, backgroundOpacity: Float, onBackgroundOpacity: (Float) -> Unit, cardBorderWidth: Float, onCardBorderWidth: (Float) -> Unit, onLogin: (String, String) -> Unit, products: List<Product>, repairs: List<Repair>, exchange: String, onExchange: (String) -> Unit, onAddProduct: (String, Double, Double) -> Unit, onStatus: (String, String) -> Unit, onLogout: () -> Unit, tickerDuration: Float, onTickerDuration: (Float) -> Unit, tickerHeight: Float, onTickerHeight: (Float) -> Unit, tickerFontSize: Float, onTickerFontSize: (Float) -> Unit, tickerDirection: String, onTickerDirection: (String) -> Unit, tickerCurrencies: Set<String>, onToggleCurrency: (String) -> Unit, onAddCurrency: (String) -> Unit) {
    if (!isAdmin) {
        var user by rememberSaveable { mutableStateOf("اسلام") }
        var pass by rememberSaveable { mutableStateOf("") }
        Text("دخول المدير", color = DeepGreen, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text("اسم المستخدم: اسلام", color = Cream)
        OutlinedTextField(pass, { pass = it }, label = { Text("كلمة المرور (أول دخول ينشئها المدير)") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        GoldButton("دخول / إعداد كلمة المرور", { if (pass.isNotBlank()) onLogin(user, pass) })
        Text("احفظ كلمة المرور ولا تشاركها. هذه الحماية محلية على هذا الجهاز فقط.", color = MutedText, fontSize = 11.sp)
        return
    }
    var name by rememberSaveable { mutableStateOf("") }
    var buy by rememberSaveable { mutableStateOf("") }
    var margin by rememberSaveable { mutableStateOf("20") }
    Text("لوحة الإدارة", color = DeepGreen, fontSize = 23.sp, fontWeight = FontWeight.Bold)
    Text("إطار صفوف العملات فقط", color = DeepGreen, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    Text("سماكة إطار كل عملة بقسم العملات: %.1f dp".format(cardBorderWidth), color = Cream)
    Slider(value = cardBorderWidth, onValueChange = onCardBorderWidth, valueRange = 0.5f..4f)
    Text("التحكم بالخلفية", color = DeepGreen, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    Text("شفافية الخلفية: ${backgroundOpacity.toInt()}%", color = Cream)
    Slider(value = backgroundOpacity, onValueChange = onBackgroundOpacity, valueRange = 0f..100f)
    Text("التحكم بشريط العملات", color = DeepGreen, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    Text("سرعة الشريط: ${tickerDuration.toInt()} ثانية للدورة (الأقل أسرع)", color = Cream)
    Slider(value = tickerDuration, onValueChange = onTickerDuration, valueRange = 8f..40f)
    Text("ارتفاع الشريط: ${tickerHeight.toInt()} dp", color = Cream)
    Slider(value = tickerHeight, onValueChange = onTickerHeight, valueRange = 36f..70f)
    Text("حجم الكتابة: ${tickerFontSize.toInt()}", color = DeepGreen)
    Slider(value = tickerFontSize, onValueChange = onTickerFontSize, valueRange = 10f..20f)
    Text("اتجاه حركة الشريط", color = DeepGreen, fontWeight = FontWeight.Bold)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("من اليسار لليمين", "من اليمين لليسار").forEach { dir ->
            FilterChip(selected = tickerDirection == dir, onClick = { onTickerDirection(dir) }, label = { Text(dir) })
        }
    }
    Text("العملات الظاهرة في الشريط", color = DeepGreen, fontWeight = FontWeight.Bold)
    val availableCurrencies = listOf("USD" to "🇺🇸 الدولار", "EUR" to "🇪🇺 اليورو", "TRY" to "🇹🇷 التركي", "SAR" to "🇸🇦 السعودي", "AED" to "🇦🇪 الإماراتي", "GBP" to "🇬🇧 الإسترليني", "JOD" to "🇯🇴 الأردني", "KWD" to "🇰🇼 الكويتي", "EGP" to "🇪🇬 المصري", "QAR" to "🇶🇦 القطري", "CHF" to "🇨🇭 السويسري", "CAD" to "🇨🇦 الكندي", "AUD" to "🇦🇺 الأسترالي")
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(availableCurrencies) { item ->
            FilterChip(selected = item.first in tickerCurrencies, onClick = { onToggleCurrency(item.first) }, label = { Text(item.second) })
        }
    }
    var extraCurrency by rememberSaveable { mutableStateOf("") }
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(extraCurrency, { extraCurrency = it.uppercase().take(3) }, label = { Text("رمز عملة إضافية مثل CAD") }, modifier = Modifier.weight(1f), singleLine = true)
        Spacer(Modifier.width(8.dp))
        Button(onClick = { if (extraCurrency.length == 3) { onAddCurrency(extraCurrency); extraCurrency = "" } }) { Text("إضافة") }
    }
    Divider(color = Color(0xFFD8D1C3))

    OutlinedTextField(exchange, onExchange, label = { Text("سعر صرف الدولار بالليرة") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
    Text("إضافة منتج", color = DeepGreen, fontWeight = FontWeight.Bold)
    OutlinedTextField(name, { name = it }, label = { Text("اسم المنتج") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(buy, { buy = it }, label = { Text("سعر الشراء بالدولار") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
    OutlinedTextField(margin, { margin = it }, label = { Text("نسبة الربح %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
    GoldButton("حفظ المنتج", {
        val b = buy.toDoubleOrNull(); val m = margin.toDoubleOrNull()
        if (name.isNotBlank() && b != null && m != null && b >= 0 && m >= 0) { onAddProduct(name, b, m); name = ""; buy = "" }
    })
    Text("المنتجات المسجلة: ${products.size}", color = Cream)
    Text("طلبات الصيانة", color = DeepGreen, fontWeight = FontWeight.Bold)
    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(repairs) { r ->
            Card(colors = CardDefaults.cardColors(containerColor = CardWhite)) {
                Column(Modifier.padding(10.dp)) {
                    Text("${r.customer} — ${r.device}", color = Cream)
                    Text("الحالة الحالية: ${r.status}", color = Gold)
                    var expanded by remember { mutableStateOf(false) }
                    Box {
                        Text("تغيير الحالة ▼", color = Gold, modifier = Modifier.clickable { expanded = true }.padding(6.dp))
                        DropdownMenu(expanded, { expanded = false }) {
                            listOf("تم استلام الجهاز", "قيد الفحص", "قيد الإصلاح", "جاهز للاستلام", "تم التسليم").forEach { s ->
                                DropdownMenuItem(text = { Text(s) }, onClick = { onStatus(r.id, s); expanded = false })
                            }
                        }
                    }
                }
            }
        }
    }
    GoldButton("تسجيل الخروج", onLogout)
}

@Composable
private fun GoldButton(label: String, action: () -> Unit) {
    Button(onClick = action, modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp), colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Black), shape = RoundedCornerShape(12.dp)) {
        Text(label, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun EmptyMessage(message: String) {
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(message, color = MutedText)
    }
}
