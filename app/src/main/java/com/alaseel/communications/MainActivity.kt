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
    var tickerLayout by remember { mutableStateOf(prefs.getString("ticker_layout", "العلم ثم السعرين") ?: "العلم ثم السعرين") }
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
                    CurrencyTicker(tickerDuration.toInt(), tickerHeight, tickerFontSize, tickerDirection, tickerCurrencies, tickerLayout, onOpenExchange = { page = "exchange" })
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
                            tickerLayout = tickerLayout,
                            onTickerLayout = { tickerLayout = it; prefs.edit().putString("ticker_layout", it).apply() },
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
private fun CurrencyTicker(speedSeconds: Int, heightDp: Float, fontSizeSp: Float, direction: String, selectedCurrencies: Set<String>, layout: String, onOpenExchange: () -> Unit) {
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
                val flags = mapOf(
                    "USD" to "🇺🇸", "EUR" to "🇪🇺", "TRY" to "🇹🇷", "SAR" to "🇸🇦", "AED" to "🇦🇪",
                    "GBP" to "🇬🇧", "JOD" to "🇯🇴", "KWD" to "🇰🇼", "EGP" to "🇪🇬", "QAR" to "🇶🇦",
                    "CHF" to "🇨🇭", "CAD" to "🇨🇦", "AUD" to "🇦🇺", "BHD" to "🇧🇭", "OMR" to "🇴🇲",
                    "IQD" to "🇮🇶", "LYD" to "🇱🇾", "DZD" to "🇩🇿", "MAD" to "🇲🇦", "TND" to "🇹🇳",
                    "RUB" to "🇷🇺", "SEK" to "🇸🇪", "NOK" to "🇳🇴", "DKK" to "🇩🇰", "NZD" to "🇳🇿",
                    "ZAR" to "🇿🇦", "BRL" to "🇧🇷", "MYR" to "🇲🇾", "SGD" to "🇸🇬", "IRR" to "🇮🇷",
                    "INR" to "🇮🇳", "CNY" to "🇨🇳", "JPY" to "🇯🇵", "KRW" to "🇰🇷", "HKD" to "🇭🇰",
                    "PKR" to "🇵🇰", "AFN" to "🇦🇫", "PLN" to "🇵🇱", "CZK" to "🇨🇿", "HUF" to "🇭🇺"
                )
                val found = mutableListOf<Triple<String, String, String>>()
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val code = item.optString("currency")
                    if (code !in selectedCurrencies) continue
                    val flag = flags[code] ?: "💱"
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
                                    val flag = @Composable { Text(rate.first, fontSize = (fontSizeSp + 3f).sp, maxLines = 1) }
                                    val buyPrice = @Composable { Row(verticalAlignment = Alignment.CenterVertically) { Text("▲", color = Color(0xFF20C56B), fontSize = (fontSizeSp + 1f).sp, fontWeight = FontWeight.Black); Spacer(Modifier.width(3.dp)); Text(rate.second, color = Color.White, fontSize = fontSizeSp.sp, fontWeight = FontWeight.Bold, maxLines = 1) } }
                                    val sellPrice = @Composable { Row(verticalAlignment = Alignment.CenterVertically) { Text("▼", color = Color(0xFFE53935), fontSize = (fontSizeSp + 1f).sp, fontWeight = FontWeight.Black); Spacer(Modifier.width(3.dp)); Text(rate.third, color = Color.White, fontSize = fontSizeSp.sp, fontWeight = FontWeight.Bold, maxLines = 1) } }
                                    when (layout) {
                                        "السعرين ثم العلم" -> {
                                            buyPrice(); Spacer(Modifier.width(5.dp)); sellPrice(); Spacer(Modifier.width(7.dp)); flag()
                                        }
                                        "سعر ثم العلم ثم سعر" -> {
                                            buyPrice(); Spacer(Modifier.width(7.dp)); flag(); Spacer(Modifier.width(7.dp)); sellPrice()
                                        }
                                        else -> {
                                            flag(); Spacer(Modifier.width(7.dp)); buyPrice(); Spacer(Modifier.width(5.dp)); sellPrice()
                                        }
                                    }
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
                    "USD" to ("us" to "الولايات المتحدة"),
                    "EUR" to ("eu" to "الاتحاد الأوروبي"),
                    "TRY" to ("tr" to "تركيا"),
                    "SAR" to ("sa" to "السعودية"),
                    "AED" to ("ae" to "الإمارات"),
                    "EGP" to ("eg" to "مصر"),
                    "LYD" to ("ly" to "ليبيا"),
                    "JOD" to ("jo" to "الأردن"),
                    "KWD" to ("kw" to "الكويت"),
                    "GBP" to ("gb" to "بريطانيا"),
                    "QAR" to ("qa" to "قطر"),
                    "BHD" to ("bh" to "البحرين"),
                    "SEK" to ("se" to "السويد"),
                    "CAD" to ("ca" to "كندا"),
                    "OMR" to ("om" to "عُمان"),
                    "NOK" to ("no" to "النرويج"),
                    "DKK" to ("dk" to "الدنمارك"),
                    "DZD" to ("dz" to "الجزائر"),
                    "MAD" to ("ma" to "المغرب"),
                    "TND" to ("tn" to "تونس"),
                    "RUB" to ("ru" to "روسيا"),
                    "MYR" to ("my" to "ماليزيا"),
                    "BRL" to ("br" to "البرازيل"),
                    "NZD" to ("nz" to "نيوزيلندا"),
                    "CHF" to ("ch" to "سويسرا"),
                    "AUD" to ("au" to "أستراليا"),
                    "ZAR" to ("za" to "جنوب أفريقيا"),
                    "IQD" to ("iq" to "العراق"),
                    "IRR" to ("ir" to "إيران"),
                    "SGD" to ("sg" to "سنغافورة"),
                    "INR" to ("in" to "الهند"),
                    "CNY" to ("cn" to "الصين"),
                    "JPY" to ("jp" to "اليابان"),
                    "KRW" to ("kr" to "كوريا الجنوبية"),
                    "HKD" to ("hk" to "هونغ كونغ"),
                    "PKR" to ("pk" to "باكستان"),
                    "AFN" to ("af" to "أفغانستان"),
                    "PLN" to ("pl" to "بولندا"),
                    "CZK" to ("cz" to "التشيك"),
                    "HUF" to ("hu" to "المجر"),
                    "UAH" to ("ua" to "أوكرانيا"),
                    "RON" to ("ro" to "رومانيا"),
                    "BGN" to ("bg" to "بلغاريا"),
                    "ISK" to ("is" to "آيسلندا"),
                    "ARS" to ("ar" to "الأرجنتين"),
                    "MXN" to ("mx" to "المكسيك"),
                    "CLP" to ("cl" to "تشيلي"),
                    "PEN" to ("pe" to "بيرو"),
                    "THB" to ("th" to "تايلاند"),
                    "IDR" to ("id" to "إندونيسيا"),
                    "PHP" to ("ph" to "الفلبين"),
                    "VND" to ("vn" to "فيتنام"),
                    "KZT" to ("kz" to "كازاخستان"),
                    "GEL" to ("ge" to "جورجيا"),
                    "AZN" to ("az" to "أذربيجان"),
                    "AMD" to ("am" to "أرمينيا"),
                    "ALL" to ("al" to "ألبانيا"),
                    "RSD" to ("rs" to "صربيا"),
                    "BAM" to ("ba" to "البوسنة والهرسك"),
                    "ETB" to ("et" to "إثيوبيا"),
                    "KES" to ("ke" to "كينيا"),
                    "NGN" to ("ng" to "نيجيريا"),
                    "GHS" to ("gh" to "غانا"),
                    "TWD" to ("tw" to "تايوان"),
                    "UYU" to ("uy" to "أوروغواي"),
                    "BOB" to ("bo" to "بوليفيا"),
                    "CRC" to ("cr" to "كوستاريكا"),
                    "JMD" to ("jm" to "جامايكا"),
                    "LKR" to ("lk" to "سريلانكا"),
                    "BDT" to ("bd" to "بنغلادش"),
                    "NPR" to ("np" to "نيبال"),
                    "MUR" to ("mu" to "موريشيوس"),
                    "XOF" to ("un" to "غرب أفريقيا"),
                    "XAF" to ("cm" to "الكاميرون ومجموعة وسط أفريقيا"),
                    "USD" to ("us" to "الولايات المتحدة"),
                    "EUR" to ("eu" to "الاتحاد الأوروبي"),
                    "XCD" to ("ag" to "دول شرق الكاريبي"),
                    "XPF" to ("pf" to "فرنك المحيط الهادئ"),
                    "BWP" to ("bw" to "بوتسوانا"),
                    "MZN" to ("mz" to "موزمبيق"),
                    "ZMW" to ("zm" to "زامبيا"),
                    "UGX" to ("ug" to "أوغندا"),
                    "TZS" to ("tz" to "تنزانيا"),
                    "RWF" to ("rw" to "رواندا"),
                    "BIF" to ("bi" to "بوروندي"),
                    "CDF" to ("cd" to "الكونغو الديمقراطية"),
                    "AOA" to ("ao" to "أنغولا"),
                    "NAD" to ("na" to "ناميبيا"),
                    "MGA" to ("mg" to "مدغشقر"),
                    "MWK" to ("mw" to "ملاوي"),
                    "SLL" to ("sl" to "سيراليون"),
                    "LRD" to ("lr" to "ليبيريا"),
                    "GMD" to ("gm" to "غامبيا"),
                    "GNF" to ("gn" to "غينيا"),
                    "MRU" to ("mr" to "موريتانيا"),
                    "DJF" to ("dj" to "جيبوتي"),
                    "SOS" to ("so" to "الصومال"),
                    "SDG" to ("sd" to "السودان"),
                    "SSP" to ("ss" to "جنوب السودان"),
                    "YER" to ("ye" to "اليمن"),
                    "KPW" to ("kp" to "كوريا الشمالية"),
                    "MNT" to ("mn" to "منغوليا"),
                    "LAK" to ("la" to "لاوس"),
                    "KHR" to ("kh" to "كمبوديا"),
                    "MMK" to ("mm" to "ميانمار"),
                    "BND" to ("bn" to "بروناي"),
                    "FJD" to ("fj" to "فيجي"),
                    "PGK" to ("pg" to "بابوا غينيا الجديدة"),
                    "WST" to ("ws" to "ساموا"),
                    "TOP" to ("to" to "تونغا"),
                    "VUV" to ("vu" to "فانواتو"),
                    "SBD" to ("sb" to "جزر سليمان"),
                    "KGS" to ("kg" to "قيرغيزستان"),
                    "UZS" to ("uz" to "أوزبكستان"),
                    "TJS" to ("tj" to "طاجيكستان"),
                    "TMT" to ("tm" to "تركمانستان"),
                    "MDL" to ("md" to "مولدوفا"),
                    "BYN" to ("by" to "بيلاروس"),
                    "GIP" to ("gi" to "جبل طارق"),
                    "JEP" to ("je" to "جيرزي"),
                    "GGP" to ("gg" to "غيرنزي"),
                    "IMP" to ("im" to "جزيرة مان"),
                    "BZD" to ("bz" to "بليز"),
                    "BSD" to ("bs" to "جزر البهاما"),
                    "BBD" to ("bb" to "بربادوس"),
                    "JOD" to ("jo" to "الأردن"),
                    "DOP" to ("do" to "جمهورية الدومينيكان"),
                    "HTG" to ("ht" to "هايتي"),
                    "GTQ" to ("gt" to "غواتيمالا"),
                    "HNL" to ("hn" to "هندوراس"),
                    "NIO" to ("ni" to "نيكاراغوا"),
                    "PAB" to ("pa" to "بنما"),
                    "PYG" to ("py" to "باراغواي"),
                    "VES" to ("ve" to "فنزويلا"),
                    "GYD" to ("gy" to "غيانا"),
                    "SRD" to ("sr" to "سورينام"),
                    "TTD" to ("tt" to "ترينيداد وتوباغو"),
                    "XOF" to ("sn" to "السنغال ودول غرب أفريقيا")
                )
                val fresh = mutableListOf<CurrencyMarketRow>()
                val rowPattern = Regex("(?is)<tr[^>]*>(.*?)</tr>")
                val cellPattern = Regex("(?is)<td[^>]*>(.*?)</td>")
                val decimalPattern = Regex("([0-9][0-9,]*\\.[0-9]+)")
                val changePattern = Regex("([▲▼]?\\s*[+-]?\\s*[0-9]+(?:\\.[0-9]+)?)\\s*%", RegexOption.IGNORE_CASE)
                for (match in rowPattern.findAll(body)) {
                    val htmlRow = match.groupValues[1]
                    val sourceCode = Regex("(?i)/currency/([a-z]{3})").find(htmlRow)?.groupValues?.get(1)?.uppercase() ?: continue
                    val code = mapOf("SAU" to "SAR", "UAE" to "AED", "TUR" to "TRY", "USA" to "USD", "UK" to "GBP").getOrDefault(sourceCode, sourceCode)
                    val cells = cellPattern.findAll(htmlRow).map { cell ->
                        Html.fromHtml(cell.groupValues[1], Html.FROM_HTML_MODE_LEGACY).toString()
                            .replace('\u00A0', ' ').replace(Regex("\\s+"), " ").trim()
                    }.toList()
                    if (cells.size < 4) continue
                    val buyCell = cells[1]
                    val sellCell = cells[2]
                    val buy = decimalPattern.find(buyCell)?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull()
                    val sell = decimalPattern.find(sellCell)?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull()
                    if (buy == null || sell == null) continue
                    val changeCell = cells.firstOrNull { it.contains("%") }.orEmpty()
                    val rawChange = changePattern.find(changeCell)?.groupValues?.get(1).orEmpty()
                    val changeNumber = rawChange.replace("▲", "").replace("▼", "").replace("+", "").replace(" ", "").toDoubleOrNull()
                    val change = changeNumber?.let { (if (it > 0) "+" else "") + "%.2f%%".format(java.util.Locale.US, it) } ?: "0.00%"
                    // اقرأ العلم واسم الدولة من عناصر الصف نفسها في موقع SP-Today.
                    val imageTag = Regex("(?is)<img\\b[^>]*>").find(htmlRow)?.value.orEmpty()
                    fun imageAttribute(attribute: String): String? =
                        Regex("(?is)\\\\b" + Regex.escape(attribute) + "\\\\s*=\\\\s*[\"']([^\"']+)[\"']")
                            .find(imageTag)?.groupValues?.get(1)
                    val sourceImage = imageAttribute("src") ?: imageAttribute("data-src")
                    val sourceFlag = sourceImage?.let { image ->
                        when {
                            image.startsWith("https://") || image.startsWith("http://") -> image
                            image.startsWith("//") -> "https:$image"
                            image.startsWith("/") -> "https://sp-today.com$image"
                            else -> "https://sp-today.com/$image"
                        }
                    }
                    val arabicCountry = sequenceOf(imageAttribute("alt"), imageAttribute("title"))
                        .filterNotNull()
                        .firstOrNull { value -> value.any { it in '\\u0600'..'\\u06FF' } }
                    val fallbackInfo = names[code] ?: ("un" to "دولة غير محددة")
                    val flagValue = sourceFlag ?: fallbackInfo.first
                    val countryValue = arabicCountry ?: fallbackInfo.second
                    fresh.add(CurrencyMarketRow(code, flagValue, countryValue, change,
                        "%.2f".format(java.util.Locale.US, buy), "%.2f".format(java.util.Locale.US, sell), "", ""))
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
                                AsyncImage(model = if (row.flag.startsWith("http")) row.flag else "https://flagcdn.com/w80/${row.flag.lowercase(java.util.Locale.ROOT)}.png", contentDescription = row.country, contentScale = ContentScale.Crop, modifier = Modifier.size(width = 36.dp, height = 24.dp))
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
                                    Text(row.buy, color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                                Column(Modifier.width(70.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(row.sell, color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
private fun GoldMarketList() {
    Column(
        Modifier.fillMaxSize()
            .background(Color(0xFFF4F1E8), RoundedCornerShape(18.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(5) {
            Card(
                modifier = Modifier.fillMaxWidth().height(76.dp)
                    .border(1.dp, Color(0xFFD8BD7A), RoundedCornerShape(15.dp)),
                shape = RoundedCornerShape(15.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) { Box(Modifier.fillMaxSize()) }
        }
    }
}

@Composable
private fun EnergyPage() {
    var category by rememberSaveable { mutableStateOf("الوقود") }
    val count = if (category == "الوقود") 4 else 3
    Column(
        Modifier.fillMaxSize()
            .background(Color(0xFFF3F0E7), RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            repeat(count) {
                Card(
                    modifier = Modifier.fillMaxWidth().height(76.dp)
                        .border(1.dp, Color(0xFFD8BD7A), RoundedCornerShape(14.dp)),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) { Box(Modifier.fillMaxSize()) }
            }
        }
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
private fun AdminPage(isAdmin: Boolean, backgroundOpacity: Float, onBackgroundOpacity: (Float) -> Unit, cardBorderWidth: Float, onCardBorderWidth: (Float) -> Unit, onLogin: (String, String) -> Unit, products: List<Product>, repairs: List<Repair>, exchange: String, onExchange: (String) -> Unit, onAddProduct: (String, Double, Double) -> Unit, onStatus: (String, String) -> Unit, onLogout: () -> Unit, tickerDuration: Float, onTickerDuration: (Float) -> Unit, tickerHeight: Float, onTickerHeight: (Float) -> Unit, tickerFontSize: Float, onTickerFontSize: (Float) -> Unit, tickerDirection: String, onTickerDirection: (String) -> Unit, tickerCurrencies: Set<String>, tickerLayout: String, onTickerLayout: (String) -> Unit, onToggleCurrency: (String) -> Unit, onAddCurrency: (String) -> Unit) {
    if (!isAdmin) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        var user by rememberSaveable { mutableStateOf("اسلام") }
        var pass by rememberSaveable { mutableStateOf("") }
        Text("دخول المدير", color = DeepGreen, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text("اسم المستخدم: اسلام", color = Cream)
        OutlinedTextField(pass, { pass = it }, label = { Text("كلمة المرور (أول دخول ينشئها المدير)") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        GoldButton("دخول / إعداد كلمة المرور", { if (pass.isNotBlank()) onLogin(user, pass) })
        Text("احفظ كلمة المرور ولا تشاركها. هذه الحماية محلية على هذا الجهاز فقط.", color = MutedText, fontSize = 11.sp)
        }
        return
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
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
    Text("طريقة عرض العملة في الشريط", color = DeepGreen, fontWeight = FontWeight.Bold)
    Text("اختر مكان العلم بالنسبة لسعري العملة", color = MutedText, fontSize = 12.sp)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("العلم ثم السعرين", "السعرين ثم العلم", "سعر ثم العلم ثم سعر").forEach { style ->
            FilterChip(
                selected = tickerLayout == style,
                onClick = { onTickerLayout(style) },
                label = {
                    Text(
                        when (style) {
                            "العلم ثم السعرين" -> "🇸🇾  15000.00  15100.00"
                            "السعرين ثم العلم" -> "15000.00  15100.00  🇸🇾"
                            else -> "15000.00  🇸🇾  15100.00"
                        }
                    )
                }
            )
        }
    }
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
