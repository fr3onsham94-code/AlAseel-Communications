package com.alaseel.communications

import android.os.Bundle
import android.os.Build
import android.content.pm.PackageManager
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.text.Html
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Home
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.clip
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import org.json.JSONObject
import org.json.JSONArray

private val Black = Color(0xFFF3F0E7)
private val Gold = Color(0xFFD8BD7A)
private val Cream = Color(0xFF0B3B36)
private val DeepGreen = Color(0xFF0B3B36)
private val CardWhite = Color(0xFFFFFFFF)
private val MutedText = Color(0xFF68736C)

class MainActivity : ComponentActivity() {
    private var recoveryUri by mutableStateOf<android.net.Uri?>(null)
    private var notificationScreen by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        recoveryUri = intent?.data
        notificationScreen = intent?.getStringExtra("notification_screen") ?: intent?.getStringExtra("screen")
        PushNotifications.createNotificationChannel(this)
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 9101)
        }
        setContent { AlAseelApp(recoveryUri, notificationScreen) }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        recoveryUri = intent.data
        notificationScreen = intent.getStringExtra("notification_screen") ?: intent.getStringExtra("screen")
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlAseelApp(recoveryUri: android.net.Uri? = null, notificationScreen: String? = null) {
    val recoveryToken = remember(recoveryUri) {
        val fragment = recoveryUri?.fragment.orEmpty()
        Regex("(?:^|&)access_token=([^&]+)").find(fragment)?.groupValues?.getOrNull(1)
            ?.let { java.net.URLDecoder.decode(it, "UTF-8") }
    }
    var recoveryPassword by rememberSaveable(recoveryToken) { mutableStateOf("") }
    var recoveryMessage by rememberSaveable(recoveryToken) { mutableStateOf("") }
    var recoveryBusy by rememberSaveable(recoveryToken) { mutableStateOf(false) }
    val recoveryScope = rememberCoroutineScope()
    if (recoveryToken != null) {
        MaterialTheme(colorScheme = lightColorScheme(primary = Gold, background = Black, surface = CardWhite, onPrimary = DeepGreen, onBackground = DeepGreen, onSurface = DeepGreen)) {
            Column(Modifier.fillMaxSize().background(Black).padding(22.dp), verticalArrangement = Arrangement.Center) {
                Text("تعيين كلمة مرور جديدة", color = DeepGreen, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(recoveryPassword, { recoveryPassword = it }, label = { Text("كلمة المرور الجديدة") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), singleLine = true)
                GoldButton(if (recoveryBusy) "جارٍ الحفظ..." else "حفظ كلمة المرور", {
                    if (!recoveryBusy && recoveryPassword.length >= 8) {
                        recoveryBusy = true
                        recoveryScope.launch {
                            recoveryMessage = withContext(Dispatchers.IO) { RemoteAdmin.updatePassword(recoveryToken, recoveryPassword) }
                            recoveryBusy = false
                        }
                    } else if (recoveryPassword.length < 8) recoveryMessage = "كلمة المرور يجب أن تكون 8 أحرف على الأقل"
                })
                Text(recoveryMessage, color = MutedText, fontSize = 13.sp)
            }
        }
        return
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("alaseel_local", android.content.Context.MODE_PRIVATE) }
    var remoteConfig by remember { mutableStateOf(RemoteAppConfig()) }
    var updateVersionCode by rememberSaveable { mutableIntStateOf(prefs.getInt("update_version_code", BuildConfig.VERSION_CODE)) }
    var updateVersionName by rememberSaveable { mutableStateOf(prefs.getString("update_version_name", BuildConfig.VERSION_NAME) ?: BuildConfig.VERSION_NAME) }
    var forceUpdate by rememberSaveable { mutableStateOf(prefs.getBoolean("force_update", false)) }
    var updateReleaseNotes by rememberSaveable { mutableStateOf(prefs.getString("update_release_notes", "") ?: "") }
    var updateBusy by remember { mutableStateOf(false) }
    var updateDismissedVersion by rememberSaveable { mutableIntStateOf(0) }
    var updateError by remember { mutableStateOf("") }
    val updateScope = rememberCoroutineScope()
    var initialRemoteConfigLoaded by remember { mutableStateOf(false) }
    var splashDurationSeconds by remember { mutableIntStateOf(prefs.getInt("splash_duration_seconds", 5).coerceIn(3, 50)) }
    var promoOffers by remember { mutableStateOf(emptyList<PromoOffer>()) }
    var promoVisible by remember { mutableStateOf(false) }
    var promoHasShown by remember { mutableStateOf(false) }
    var splashVisible by remember { mutableStateOf(true) }
    val splashWindow = (context as? Activity)?.window
    val originalSystemUiVisibility = remember { splashWindow?.decorView?.systemUiVisibility ?: 0 }
    SideEffect {
        val decor = splashWindow?.decorView
        if (decor != null) {
            decor.systemUiVisibility = if (!initialRemoteConfigLoaded || splashVisible) {
                android.view.View.SYSTEM_UI_FLAG_FULLSCREEN or
                    android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                    android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                    android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            } else originalSystemUiVisibility
        }
    }
    var page by rememberSaveable { mutableStateOf(notificationScreen ?: "home") }
    LaunchedEffect(notificationScreen) {
        when (notificationScreen) {
            "packages" -> page = "packages"
            "exchange" -> page = "exchange"
            "home" -> page = "home"
        }
    }
    var isAdmin by rememberSaveable { mutableStateOf(false) }
    var adminAccessToken by remember { mutableStateOf<String?>(null) }
    var adminMessage by remember { mutableStateOf("") }
    val adminScope = rememberCoroutineScope()
    var adminSessionJob by remember { mutableStateOf<Job?>(null) }
    fun beginAdminSession(initialRefreshToken: String, refreshImmediately: Boolean = true, initialWaitSeconds: Long = 45L * 60L) {
        adminSessionJob?.cancel()
        adminSessionJob = adminScope.launch {
            var currentRefreshToken = initialRefreshToken
            var waitSeconds = if (refreshImmediately) 0L else initialWaitSeconds.coerceAtLeast(1L)
            while (isActive) {
                if (waitSeconds > 0) delay(waitSeconds * 1000L)
                val refreshed = withContext(Dispatchers.IO) { RemoteAdmin.refreshSession(currentRefreshToken) }
                if (refreshed.accessToken != null && refreshed.refreshToken != null) {
                    adminAccessToken = refreshed.accessToken
                    isAdmin = true
                    PushNotifications.registerCurrent(context, "admin", refreshed.accessToken)
                    currentRefreshToken = refreshed.refreshToken
                    AdminSessionStore.save(context, currentRefreshToken)
                    waitSeconds = (refreshed.expiresInSeconds - 300).coerceAtLeast(60).toLong()
                } else if (refreshed.invalidSession) {
                    AdminSessionStore.clear(context)
                    PushNotifications.registerCurrent(context, "customer")
                    adminAccessToken = null
                    isAdmin = false
                    adminSessionJob = null
                    break
                } else {
                    // Keep the encrypted refresh token and retry later; temporary network errors are not logout.
                    waitSeconds = 5L
                }
            }
        }
    }
    var rechargeDollarRate by remember { mutableStateOf(prefs.getFloat("recharge_dollar_rate", 16000f).toDouble()) }
    var orderWhatsapp by remember { mutableStateOf(prefs.getString("order_whatsapp", "") ?: "") }
    var orderMessage by remember { mutableStateOf(prefs.getString("order_message", "") ?: "") }
    var showOrderButton by remember { mutableStateOf(prefs.getBoolean("show_order_button", true)) }
    var selectedRechargePackage by remember { mutableStateOf<HomePackage?>(null) }
    var selectedOrderPackage by remember { mutableStateOf<HomePackage?>(null) }
    var tickerDuration by remember { mutableFloatStateOf(prefs.getFloat("ticker_duration", 24f)) }
    var tickerHeight by remember { mutableFloatStateOf(prefs.getFloat("ticker_height", 46f)) }
    var tickerTopSpacing by remember { mutableFloatStateOf(prefs.getFloat("ticker_top_spacing", 0f).coerceIn(0f, 80f)) }
    var tickerSeparator by remember { mutableStateOf(prefs.getString("ticker_separator", "🦅") ?: "🦅") }
    var tickerFontSize by remember { mutableFloatStateOf(prefs.getFloat("ticker_font_size", 13f)) }
    var tickerDirection by remember { mutableStateOf(prefs.getString("ticker_direction", "من اليسار لليمين") ?: "من اليسار لليمين") }
    var tickerCurrencies by remember { mutableStateOf((prefs.getStringSet("ticker_currencies", setOf("USD", "EUR", "TRY")) ?: setOf("USD", "EUR", "TRY")).toSet()) }
    var tickerLayout by remember { mutableStateOf(prefs.getString("ticker_layout", "العلم ثم السعرين") ?: "العلم ثم السعرين") }
    var backgroundOpacity by remember { mutableFloatStateOf(prefs.getFloat("background_opacity", 22f)) }
    var cardBorderWidth by remember { mutableFloatStateOf(prefs.getFloat("card_border_width", 1.5f)) }
    var currencyCardHeight by remember { mutableFloatStateOf(prefs.getFloat("currency_card_height", 60f).coerceIn(30f, 90f)) }
    var showTicker by remember { mutableStateOf(true) }
    var showHomeIntro by remember { mutableStateOf(true) }
    var homeGreeting by remember { mutableStateOf("أهلاً بكم في") }
    var homeIntroTitle by remember { mutableStateOf("الأصيل للاتصالات") }
    var homeIntroDescription by remember { mutableStateOf("بيع الموبايلات والإكسسوارات وخدمات الصيانة") }
    var homeIntroTitleSize by remember { mutableFloatStateOf(29f) }
    var homeIntroDescriptionSize by remember { mutableFloatStateOf(14f) }
    var homeTopSpacing by remember { mutableFloatStateOf(prefs.getFloat("home_top_spacing", 20f).coerceIn(0f, 120f)) }
    LaunchedEffect(splashVisible) {
        if (splashVisible) {
            delay(splashDurationSeconds.coerceIn(3, 50) * 1000L)
            splashVisible = false
        }
    }
    LaunchedEffect(initialRemoteConfigLoaded, splashVisible, promoOffers) {
        if (initialRemoteConfigLoaded && !splashVisible && !promoHasShown) {
            delay(500L)
            val active = promoOffers.any { it.enabled }
            if (active) promoVisible = true
            promoHasShown = true
        }
    }
    var marketRefreshSignal by remember { mutableIntStateOf(0) }
    var homePackages by remember { mutableStateOf(emptyList<HomePackage>()) }
    var applications by remember { mutableStateOf(emptyList<AppCatalogItem>()) }
    var books by remember { mutableStateOf(emptyList<BookCatalogItem>()) }
    var supportWhatsapp by remember { mutableStateOf(prefs.getString("support_whatsapp", "") ?: "") }
    var supportButtonEnabled by remember { mutableStateOf(prefs.getBoolean("support_button_enabled", true)) }
    var supportButtonPosition by remember { mutableStateOf(prefs.getString("support_button_position", "أسفل اليمين") ?: "أسفل اليمين") }
    var supportButtonSize by remember { mutableFloatStateOf(prefs.getFloat("support_button_size", 58f).coerceIn(40f, 90f)) }
    var supportButtonGap by remember { mutableFloatStateOf(prefs.getFloat("support_button_gap", 18f).coerceIn(8f, 80f)) }
    var supportButtonLabel by remember { mutableStateOf(prefs.getString("support_button_label", "واتس") ?: "واتس") }
    var supportButtonIconUrl by remember { mutableStateOf(prefs.getString("support_button_icon_url", "") ?: "") }
    var bottomBarHeight by remember { mutableFloatStateOf(prefs.getFloat("bottom_bar_height", 78f)) }
    var bottomBarIconSize by remember { mutableFloatStateOf(prefs.getFloat("bottom_bar_icon_size", 24f)) }
    var bottomBarLabelSize by remember { mutableFloatStateOf(prefs.getFloat("bottom_bar_label_size", 11f)) }
    var bottomBarItemSpacing by remember { mutableFloatStateOf(prefs.getFloat("bottom_bar_item_spacing", 0f)) }
    var bottomBarShowLabels by remember { mutableStateOf(prefs.getBoolean("bottom_bar_show_labels", true)) }
    var bottomBarAutoHideEnabled by remember { mutableStateOf(prefs.getBoolean("bottom_bar_auto_hide_enabled", false)) }
    var bottomBarVisible by remember { mutableStateOf(true) }
    val bottomBarScrollConnection = remember(bottomBarAutoHideEnabled) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (bottomBarAutoHideEnabled) {
                    if (consumed.y < -1f) bottomBarVisible = false
                    else if (consumed.y > 1f) bottomBarVisible = true
                }
                return Offset.Zero
            }
        }
    }
    var homePackageColumns by remember { mutableIntStateOf(3) }
    var packageTitleFontSize by remember { mutableFloatStateOf(15f) }
    var packageDescriptionFontSize by remember { mutableFloatStateOf(11f) }
    var rectangleHeight by remember { mutableFloatStateOf(112f) }
    var rectangleImageSize by remember { mutableFloatStateOf(88f) }
    var rectangleTitleFontSize by remember { mutableFloatStateOf(17f) }
    var rectangleDescriptionFontSize by remember { mutableFloatStateOf(12f) }
    var rectangleShowImage by remember { mutableStateOf(true) }
    var rectangleTitleAlign by remember { mutableStateOf("وسط") }
    var rectangleDescriptionAlign by remember { mutableStateOf("وسط") }
    var rectangleClickable by remember { mutableStateOf(true) }
    var packageParentId by rememberSaveable { mutableStateOf("") }
    var packageWebUrl by rememberSaveable { mutableStateOf("") }
    var selectedDevicePackage by remember { mutableStateOf<HomePackage?>(null) }

    LaunchedEffect(Unit) {
        val savedAdminRefreshToken = AdminSessionStore.load(context)
        if (savedAdminRefreshToken != null) {
            beginAdminSession(savedAdminRefreshToken, refreshImmediately = true)
        } else {
            PushNotifications.registerCurrent(context, "customer")
        }
    }

    BackHandler(enabled = page != "home") {
        when (page) {
            "packages" -> {
                if (packageParentId.isNotBlank()) {
                    packageParentId = homePackages.firstOrNull { it.id == packageParentId }?.parentId.orEmpty()
                } else page = "home"
            }
            "packageWeb", "recharge", "packageOrder", "deviceDetails" -> page = "packages"
            "admin" -> page = "home"
            else -> page = "home"
        }
    }

    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) { RemoteAppConfig.load(context) }
        remoteConfig = loaded
        // A published remote value takes precedence at startup without overwriting
        // the user's saved local preferences. Missing remote fields keep local values.
        loaded.tickerDuration?.let { tickerDuration = it }
        loaded.tickerHeight?.let { tickerHeight = it }
        loaded.tickerTopSpacing?.let { tickerTopSpacing = it }
        loaded.tickerSeparator?.let { tickerSeparator = it }
        loaded.tickerFontSize?.let { tickerFontSize = it }
        loaded.tickerDirection?.let { tickerDirection = it }
        loaded.tickerLayout?.let { tickerLayout = it }
        loaded.backgroundOpacity?.let { backgroundOpacity = it }
        loaded.cardBorderWidth?.let { cardBorderWidth = it }
        loaded.currencyCardHeight?.let { currencyCardHeight = it }
        loaded.showTicker?.let { showTicker = it }
        loaded.showHomeIntro?.let { showHomeIntro = it }
        loaded.homeGreeting?.let { homeGreeting = it }
        loaded.homeIntroTitle?.let { homeIntroTitle = it }
        loaded.homeIntroDescription?.let { homeIntroDescription = it }
        loaded.homeIntroTitleSize?.let { homeIntroTitleSize = it }
        loaded.homeIntroDescriptionSize?.let { homeIntroDescriptionSize = it }
        loaded.homeTopSpacing?.let { homeTopSpacing = it }
        loaded.splashDurationSeconds?.let { splashDurationSeconds = it }
        loaded.promoOffers?.let { promoOffers = it }
        loaded.rechargeDollarRate?.let { rechargeDollarRate = it }
        loaded.orderWhatsapp?.let { orderWhatsapp = it }
        loaded.orderMessage?.let { orderMessage = it }
        loaded.showOrderButton?.let { showOrderButton = it }
        loaded.homePackages?.let { homePackages = it }
        loaded.applications?.let { applications = it }
        loaded.books?.let { books = it }
        loaded.homePackageColumns?.let { homePackageColumns = it }
        loaded.packageTitleFontSize?.let { packageTitleFontSize = it }
        loaded.packageDescriptionFontSize?.let { packageDescriptionFontSize = it }
        loaded.rectangleHeight?.let { rectangleHeight = it }
        loaded.rectangleImageSize?.let { rectangleImageSize = it }
        loaded.rectangleTitleFontSize?.let { rectangleTitleFontSize = it }
        loaded.rectangleDescriptionFontSize?.let { rectangleDescriptionFontSize = it }
        loaded.rectangleShowImage?.let { rectangleShowImage = it }
        loaded.rectangleTitleAlign?.let { rectangleTitleAlign = it }
        loaded.rectangleDescriptionAlign?.let { rectangleDescriptionAlign = it }
        loaded.rectangleClickable?.let { rectangleClickable = it }
        bottomBarHeight = loaded.bottomBarHeight ?: bottomBarHeight
        bottomBarIconSize = loaded.bottomBarIconSize ?: bottomBarIconSize
        bottomBarLabelSize = loaded.bottomBarLabelSize ?: bottomBarLabelSize
        bottomBarItemSpacing = loaded.bottomBarItemSpacing ?: bottomBarItemSpacing
        bottomBarShowLabels = loaded.bottomBarShowLabels ?: bottomBarShowLabels
        loaded.supportWhatsappNumber?.let { supportWhatsapp = it }
        loaded.supportButtonEnabled?.let { supportButtonEnabled = it }
        loaded.supportButtonPosition?.let { supportButtonPosition = it }
        loaded.supportButtonSize?.let { supportButtonSize = it }
        loaded.supportButtonGap?.let { supportButtonGap = it }
        loaded.supportButtonLabel?.let { supportButtonLabel = it }
        loaded.supportButtonIconUrl?.let { supportButtonIconUrl = it }
        initialRemoteConfigLoaded = true

        // Recheck published settings periodically while the app remains open.
        while (true) {
            delay(5 * 60 * 1000L)
            val refreshed = withContext(Dispatchers.IO) { RemoteAppConfig.load(context) }
            remoteConfig = refreshed
            refreshed.tickerDuration?.let { tickerDuration = it }
            refreshed.splashDurationSeconds?.let { splashDurationSeconds = it }
            refreshed.promoOffers?.let { promoOffers = it }
            refreshed.tickerHeight?.let { tickerHeight = it }
            refreshed.tickerFontSize?.let { tickerFontSize = it }
            refreshed.tickerDirection?.let { tickerDirection = it }
            refreshed.tickerLayout?.let { tickerLayout = it }
            refreshed.backgroundOpacity?.let { backgroundOpacity = it }
            refreshed.cardBorderWidth?.let { cardBorderWidth = it }
            refreshed.currencyCardHeight?.let { currencyCardHeight = it }
            refreshed.showTicker?.let { showTicker = it }
            refreshed.showHomeIntro?.let { showHomeIntro = it }
            refreshed.homeGreeting?.let { homeGreeting = it }
            refreshed.homeIntroTitle?.let { homeIntroTitle = it }
            refreshed.homeIntroDescription?.let { homeIntroDescription = it }
            refreshed.homeIntroTitleSize?.let { homeIntroTitleSize = it }
            refreshed.homeIntroDescriptionSize?.let { homeIntroDescriptionSize = it }
            refreshed.homeTopSpacing?.let { homeTopSpacing = it }
            refreshed.rechargeDollarRate?.let { rechargeDollarRate = it }
            refreshed.orderWhatsapp?.let { orderWhatsapp = it }
            refreshed.orderMessage?.let { orderMessage = it }
            refreshed.showOrderButton?.let { showOrderButton = it }
            refreshed.homePackages?.let { homePackages = it }
            refreshed.applications?.let { applications = it }
            refreshed.books?.let { books = it }
            refreshed.homePackageColumns?.let { homePackageColumns = it }
            refreshed.packageTitleFontSize?.let { packageTitleFontSize = it }
            refreshed.packageDescriptionFontSize?.let { packageDescriptionFontSize = it }
            refreshed.rectangleHeight?.let { rectangleHeight = it }
            refreshed.rectangleImageSize?.let { rectangleImageSize = it }
            refreshed.rectangleTitleFontSize?.let { rectangleTitleFontSize = it }
            refreshed.rectangleDescriptionFontSize?.let { rectangleDescriptionFontSize = it }
            refreshed.rectangleShowImage?.let { rectangleShowImage = it }
            refreshed.rectangleTitleAlign?.let { rectangleTitleAlign = it }
            refreshed.rectangleDescriptionAlign?.let { rectangleDescriptionAlign = it }
            refreshed.rectangleClickable?.let { rectangleClickable = it }
            bottomBarHeight = refreshed.bottomBarHeight ?: bottomBarHeight
            bottomBarIconSize = refreshed.bottomBarIconSize ?: bottomBarIconSize
            bottomBarLabelSize = refreshed.bottomBarLabelSize ?: bottomBarLabelSize
            bottomBarItemSpacing = refreshed.bottomBarItemSpacing ?: bottomBarItemSpacing
            bottomBarShowLabels = refreshed.bottomBarShowLabels ?: bottomBarShowLabels
            refreshed.supportWhatsappNumber?.let { supportWhatsapp = it }
            refreshed.supportButtonEnabled?.let { supportButtonEnabled = it }
            refreshed.supportButtonPosition?.let { supportButtonPosition = it }
            refreshed.supportButtonSize?.let { supportButtonSize = it }
            refreshed.supportButtonGap?.let { supportButtonGap = it }
            refreshed.supportButtonLabel?.let { supportButtonLabel = it }
            refreshed.supportButtonIconUrl?.let { supportButtonIconUrl = it }
        }
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = Gold, background = Black, surface = CardWhite, onPrimary = DeepGreen, onBackground = DeepGreen, onSurface = DeepGreen)) {
        CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
            Box(
                Modifier.fillMaxSize().pointerInput(bottomBarAutoHideEnabled) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (bottomBarAutoHideEnabled && event.changes.any { it.pressed && !it.previousPressed }) {
                                bottomBarVisible = true
                            }
                        }
                    }
                }
            ) {
                AsyncImage(
                    model = remoteConfig.backgroundImageUrl ?: "https://pma.sy/assets/bg-BChKB1it.png",
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().graphicsLayer { alpha = backgroundOpacity / 100f }
                )
            Scaffold(
                modifier = Modifier.fillMaxSize().nestedScroll(bottomBarScrollConnection),
                containerColor = Color.Transparent,
                topBar = {},
                bottomBar = {
                    AnimatedVisibility(
                        visible = initialRemoteConfigLoaded && !splashVisible && (!bottomBarAutoHideEnabled || bottomBarVisible),
                        enter = slideInVertically { it },
                        exit = slideOutVertically { it }
                    ) {
                        NavigationBar(modifier = Modifier.height(bottomBarHeight.dp), containerColor = DeepGreen) {
                            listOf(Triple("home", "الرئيسية", Icons.Default.Home), Triple("exchange", "البورصة", Icons.Default.ShowChart), Triple("admin", "الإدارة", Icons.Default.Settings)).forEach { item ->
                                NavigationBarItem(modifier = Modifier.padding(horizontal = bottomBarItemSpacing.dp), selected = page == item.first, onClick = { page = item.first; bottomBarVisible = true }, icon = { Icon(item.third, null, modifier = Modifier.size(bottomBarIconSize.dp)) }, label = if (bottomBarShowLabels) ({ Text(item.second, fontSize = bottomBarLabelSize.sp) }) else null, alwaysShowLabel = bottomBarShowLabels, colors = NavigationBarItemDefaults.colors(selectedIconColor = DeepGreen, selectedTextColor = Color.White, indicatorColor = Gold, unselectedIconColor = Color(0xFFE8E1D0), unselectedTextColor = Color(0xFFE8E1D0)))
                            }
                        }
                    }
                }
            ) { padding ->
                Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().padding(padding)) {
                    if (showTicker) {
                        // نحجز مساحة ثابتة للشريط؛ تغيير المسافة يحركه داخلها فقط ولا يزيح الباقات.
                        Box(
                            modifier = Modifier.fillMaxWidth().height((if (page == "home") tickerTopSpacing + tickerHeight else 80f + tickerHeight).dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(top = tickerTopSpacing.dp)
                            ) {
                                CurrencyTicker(tickerDuration.toInt(), tickerHeight, tickerFontSize, tickerDirection, tickerCurrencies, tickerLayout, tickerSeparator, marketRefreshSignal, onOpenExchange = { page = "exchange" })
                            }
                        }
                    }
                    Column(Modifier.fillMaxSize().padding(16.dp)) {
                    when (page) {
                        "exchange" -> ExchangePage(cardBorderWidth, currencyCardHeight, marketRefreshSignal, onRefreshAll = { marketRefreshSignal++ })
                        "home" -> HomePage(showIntro = showHomeIntro, greeting = homeGreeting, introTitle = homeIntroTitle, description = homeIntroDescription, titleSize = homeIntroTitleSize, descriptionSize = homeIntroDescriptionSize, topSpacing = homeTopSpacing, packages = homePackages, dollarRate = rechargeDollarRate, packageColumns = homePackageColumns, packageTitleFontSize = packageTitleFontSize, packageDescriptionFontSize = packageDescriptionFontSize, rectangleHeight = rectangleHeight, rectangleImageSize = rectangleImageSize, rectangleTitleFontSize = rectangleTitleFontSize, rectangleDescriptionFontSize = rectangleDescriptionFontSize, rectangleShowImage = rectangleShowImage, rectangleTitleAlign = rectangleTitleAlign, rectangleDescriptionAlign = rectangleDescriptionAlign, rectangleClickable = rectangleClickable, showOrderButton = showOrderButton, onOrder = { item -> selectedOrderPackage = item; page = "packageOrder" }, onPackage = { item ->
                            val hasChildren = homePackages.any { it.enabled && it.parentId == item.id }
                            if (item.catalogType == "device" && item.specificationsJson.isNotBlank()) {
                                selectedDevicePackage = item
                                page = "deviceDetails"
                            } else if (hasChildren || (item.targetUrl.isBlank() && item.price.isBlank() && !item.autoPriceFromDollar)) {
                                packageParentId = item.id
                                page = "packages"
                            } else if (item.price.isNotBlank() || item.autoPriceFromDollar) {
                                selectedOrderPackage = item
                                page = "packageOrder"
                            } else {
                                packageWebUrl = item.targetUrl
                                page = "packageWeb"
                            }
                        })
                        "packages" -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                            Text(homePackages.firstOrNull { it.id == packageParentId }?.title ?: "الباقات والخدمات", modifier = Modifier.fillMaxWidth(), color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            HomePackagesGrid(homePackages, packageParentId, homePackageColumns, onOpen = { item ->
                                if (item.cardType == "recharge") {
                                    selectedRechargePackage = item
                                    page = "recharge"
                                } else {
                                val hasChildren = homePackages.any { it.enabled && it.parentId == item.id }
                                if (item.catalogType == "device" && item.specificationsJson.isNotBlank()) {
                                    selectedDevicePackage = item
                                    page = "deviceDetails"
                                } else if (hasChildren || (item.targetUrl.isBlank() && item.price.isBlank() && !item.autoPriceFromDollar)) packageParentId = item.id
                                else if (item.price.isNotBlank() || item.autoPriceFromDollar) {
                                    selectedOrderPackage = item
                                    page = "packageOrder"
                                } else { packageWebUrl = item.targetUrl; page = "packageWeb" }
                                }
                            }, onOrder = { item -> selectedOrderPackage = item; page = "packageOrder" }, titleFontSize = packageTitleFontSize, descriptionFontSize = packageDescriptionFontSize, rectangleHeight = rectangleHeight, rectangleImageSize = rectangleImageSize, rectangleTitleFontSize = rectangleTitleFontSize, rectangleDescriptionFontSize = rectangleDescriptionFontSize, rectangleShowImage = rectangleShowImage, rectangleTitleAlign = rectangleTitleAlign, rectangleDescriptionAlign = rectangleDescriptionAlign, rectangleClickable = rectangleClickable, showOrderButton = showOrderButton, dollarRate = rechargeDollarRate)
                        }
                        "recharge" -> selectedRechargePackage?.let { item ->
                            SmartRechargePage(item, rechargeDollarRate, orderWhatsapp, orderMessage) {
                                page = "packages"
                            }
                        }
                        "packageOrder" -> selectedOrderPackage?.let { item ->
                            PackageOrderPage(item, orderWhatsapp, orderMessage, onBack = {
                                page = "packages"
                            }, dollarRate = rechargeDollarRate)
                        }
                        "packageWeb" -> Column(Modifier.fillMaxSize()) {
                            EbookReaderPage(packageWebUrl)
                        }
                        "deviceDetails" -> selectedDevicePackage?.let { device -> DeviceDetailsPage(device) { page = "packages" } }
                        "admin" -> AdminPage(
                            isAdmin = isAdmin,
                            adminAccessToken = adminAccessToken,
                            backgroundOpacity = backgroundOpacity,
                            cardBorderWidth = cardBorderWidth,
                            onCardBorderWidth = { cardBorderWidth = it; prefs.edit().putFloat("card_border_width", it).apply() },
                            currencyCardHeight = currencyCardHeight,
                            onCurrencyCardHeight = { currencyCardHeight = it.coerceIn(30f, 90f); prefs.edit().putFloat("currency_card_height", currencyCardHeight).apply() },
                            splashDurationSeconds = splashDurationSeconds,
                            onSplashDurationSeconds = { splashDurationSeconds = it.coerceIn(3, 50); prefs.edit().putInt("splash_duration_seconds", it.coerceIn(3, 50)).apply() },
                            showTicker = showTicker,
                            onShowTicker = { showTicker = it },
                            showHomeIntro = showHomeIntro,
                            onShowHomeIntro = { showHomeIntro = it },
                            homeGreeting = homeGreeting,
                            onHomeGreeting = { homeGreeting = it.take(80) },
                            homeIntroTitle = homeIntroTitle,
                            onHomeIntroTitle = { homeIntroTitle = it.take(80) },
                            homeIntroDescription = homeIntroDescription,
                            onHomeIntroDescription = { homeIntroDescription = it.take(180) },
                            homeIntroTitleSize = homeIntroTitleSize,
                            onHomeIntroTitleSize = { homeIntroTitleSize = it.coerceIn(18f, 40f) },
                            homeIntroDescriptionSize = homeIntroDescriptionSize,
                            onHomeIntroDescriptionSize = { homeIntroDescriptionSize = it.coerceIn(12f, 24f) },
                            homeTopSpacing = homeTopSpacing,
                            onHomeTopSpacing = { homeTopSpacing = it.coerceIn(0f, 120f); prefs.edit().putFloat("home_top_spacing", it.coerceIn(0f, 120f)).apply() },
                            onBackgroundOpacity = { backgroundOpacity = it; prefs.edit().putFloat("background_opacity", it).apply() },
                            tickerDuration = tickerDuration,
                            onTickerDuration = { tickerDuration = it; prefs.edit().putFloat("ticker_duration", it).apply() },
                            tickerHeight = tickerHeight,
                            onTickerHeight = { tickerHeight = it; prefs.edit().putFloat("ticker_height", it).apply() },
                            tickerTopSpacing = tickerTopSpacing,
                            onTickerTopSpacing = { tickerTopSpacing = it.coerceIn(0f, 80f); prefs.edit().putFloat("ticker_top_spacing", it.coerceIn(0f, 80f)).apply() },
                            tickerSeparator = tickerSeparator,
                            onTickerSeparator = { tickerSeparator = it.take(20); prefs.edit().putString("ticker_separator", it.take(20)).apply() },
                            tickerFontSize = tickerFontSize,
                            onTickerFontSize = { tickerFontSize = it; prefs.edit().putFloat("ticker_font_size", it).apply() },
                            tickerDirection = tickerDirection,
                            onTickerDirection = { tickerDirection = it; prefs.edit().putString("ticker_direction", it).apply() },
                            tickerCurrencies = tickerCurrencies,
                            tickerLayout = tickerLayout,
                            onTickerLayout = { tickerLayout = it; prefs.edit().putString("ticker_layout", it).apply() },
                            onToggleCurrency = { code -> if (code !in tickerCurrencies || tickerCurrencies.size > 1) { tickerCurrencies = if (code in tickerCurrencies) tickerCurrencies - code else tickerCurrencies + code; prefs.edit().putStringSet("ticker_currencies", tickerCurrencies).apply() } },
                            onAddCurrency = { code -> tickerCurrencies = tickerCurrencies + code.uppercase(); prefs.edit().putStringSet("ticker_currencies", tickerCurrencies).apply() },
                            onForgotPassword = { email ->
                                adminScope.launch {
                                    adminMessage = "جارٍ إرسال رابط الاستعادة..."
                                    adminMessage = withContext(Dispatchers.IO) { RemoteAdmin.requestPasswordReset(email) }
                                }
                            },
                            onLogin = { email, pass ->
                                adminScope.launch {
                                    adminMessage = "جارٍ التحقق من حساب المدير..."
                                    val result = withContext(Dispatchers.IO) { RemoteAdmin.signIn(email, pass) }
                                    if (result.accessToken != null && result.refreshToken != null) {
                                        AdminSessionStore.save(context, result.refreshToken)
                                        adminAccessToken = result.accessToken
                                        isAdmin = true
                                        PushNotifications.registerCurrent(context, "admin", result.accessToken)
                                        beginAdminSession(result.refreshToken, refreshImmediately = false, initialWaitSeconds = (result.expiresInSeconds - 300).coerceAtLeast(60).toLong())
                                        adminMessage = "تم تسجيل الدخول بنجاح"
                                    } else {
                                        adminMessage = result.error ?: "تعذر تسجيل الدخول"
                                    }
                                }
                            },
                            onPublish = {
                                val token = adminAccessToken
                                if (token == null) {
                                    adminMessage = "سجّل الدخول أولاً"
                                } else {
                                    adminScope.launch {
                                        adminMessage = "جارٍ حفظ ونشر الإعدادات..."
                                        val config = RemoteAdmin.buildConfig(
                                            tickerDuration, tickerHeight, tickerFontSize, tickerDirection,
                                            tickerLayout, tickerTopSpacing, tickerSeparator, backgroundOpacity, cardBorderWidth, currencyCardHeight,
                                            showTicker, showHomeIntro,
                                            homeGreeting, homeIntroTitle, homeIntroDescription, homeIntroTitleSize, homeIntroDescriptionSize, homeTopSpacing, "", splashDurationSeconds,
                                            homePackages, homePackageColumns, applications, books,
                                            packageTitleFontSize, packageDescriptionFontSize, rectangleHeight, rectangleImageSize, rectangleTitleFontSize, rectangleDescriptionFontSize,
                                            rectangleShowImage, rectangleTitleAlign, rectangleDescriptionAlign, rectangleClickable,
                                            rechargeDollarRate, orderWhatsapp, orderMessage, showOrderButton, supportWhatsapp,
                                            supportButtonEnabled, supportButtonPosition, supportButtonSize, supportButtonGap, supportButtonLabel, supportButtonIconUrl,
                                            bottomBarHeight, bottomBarIconSize, bottomBarLabelSize, bottomBarItemSpacing, bottomBarShowLabels,
                                            promoOffers,
                                            updateVersionCode, updateVersionName, forceUpdate, updateReleaseNotes
                                        )
                                        val result = withContext(Dispatchers.IO) { RemoteAdmin.publish(token, config) }
                                        adminMessage = result
                                    }
                                }
                            },
                            publishMessage = adminMessage,
                            supportWhatsappNumber = supportWhatsapp,

                            onSupportWhatsappNumber = { supportWhatsapp = it; prefs.edit().putString("support_whatsapp", it).apply() },
                            supportButtonEnabled = supportButtonEnabled,
                            onSupportButtonEnabled = { supportButtonEnabled = it; prefs.edit().putBoolean("support_button_enabled", it).apply() },
                            supportButtonPosition = supportButtonPosition,
                            onSupportButtonPosition = { supportButtonPosition = it; prefs.edit().putString("support_button_position", it).apply() },
                            supportButtonSize = supportButtonSize,
                            onSupportButtonSize = { supportButtonSize = it; prefs.edit().putFloat("support_button_size", it).apply() },
                            supportButtonGap = supportButtonGap,
                            onSupportButtonGap = { supportButtonGap = it; prefs.edit().putFloat("support_button_gap", it).apply() },
                            supportButtonLabel = supportButtonLabel,
                            onSupportButtonLabel = { supportButtonLabel = it.take(12); prefs.edit().putString("support_button_label", it.take(12)).apply() },
                            supportButtonIconUrl = supportButtonIconUrl,
                            onSupportButtonIconUrl = { supportButtonIconUrl = it.take(2048); prefs.edit().putString("support_button_icon_url", it.take(2048)).apply() },
                            applications = applications,
                            onApplications = { applications = it },
                            books = books,
                            onBooks = { books = it },
                            promoOffers = promoOffers,
                            onPromoOffers = { promoOffers = it },
                            homePackages = homePackages,
                            homePackageColumns = homePackageColumns,
                            onHomePackages = { homePackages = it },
                            onHomePackageColumns = { homePackageColumns = it },
                            packageTitleFontSize = packageTitleFontSize, onPackageTitleFontSize = { packageTitleFontSize = it.coerceIn(10f, 28f) },
                            packageDescriptionFontSize = packageDescriptionFontSize, onPackageDescriptionFontSize = { packageDescriptionFontSize = it.coerceIn(8f, 22f) },
                            rectangleHeight = rectangleHeight, onRectangleHeight = { rectangleHeight = it.coerceIn(5f, 500f) },
                            rectangleImageSize = rectangleImageSize, onRectangleImageSize = { rectangleImageSize = it.coerceIn(55f, 180f) },
                            rectangleTitleFontSize = rectangleTitleFontSize, onRectangleTitleFontSize = { rectangleTitleFontSize = it.coerceIn(10f, 28f) },
                            rectangleDescriptionFontSize = rectangleDescriptionFontSize, onRectangleDescriptionFontSize = { rectangleDescriptionFontSize = it.coerceIn(8f, 22f) },
                            rectangleShowImage = rectangleShowImage, onRectangleShowImage = { rectangleShowImage = it },
                            rectangleTitleAlign = rectangleTitleAlign, onRectangleTitleAlign = { rectangleTitleAlign = it },
                            rectangleDescriptionAlign = rectangleDescriptionAlign, onRectangleDescriptionAlign = { rectangleDescriptionAlign = it },
                            rectangleClickable = rectangleClickable, onRectangleClickable = { rectangleClickable = it },
                            rechargeDollarRate = rechargeDollarRate,
                            onRechargeDollarRate = { value -> if (value.isFinite() && value > 0.0) { rechargeDollarRate = value; prefs.edit().putFloat("recharge_dollar_rate", rechargeDollarRate.toFloat()).apply() } },
                            orderWhatsapp = orderWhatsapp,
                            onOrderWhatsapp = { orderWhatsapp = it; prefs.edit().putString("order_whatsapp", it).apply() },
                            orderMessage = orderMessage,
                            onOrderMessage = { orderMessage = it; prefs.edit().putString("order_message", it).apply() },
                            showOrderButton = showOrderButton,
                            onShowOrderButton = { showOrderButton = it; prefs.edit().putBoolean("show_order_button", it).apply() },
                            onAddAdmin = { email, password ->
                                val token = adminAccessToken
                                if (token != null) adminScope.launch { adminMessage = "جارٍ إنشاء المدير..."; adminMessage = withContext(Dispatchers.IO) { RemoteAdmin.addAdmin(token, email, password) } } else adminMessage = "سجّل الدخول أولاً"
                            },
                            onLogout = {
                                val token = adminAccessToken
                                adminScope.launch {
                                    if (token != null) withContext(Dispatchers.IO) {
                                        PushNotifications.unregisterCurrent(context, "admin", token)
                                    }
                                    adminSessionJob?.cancel()
                                    adminSessionJob = null
                                    AdminSessionStore.clear(context)
                                    isAdmin = false
                                    adminAccessToken = null
                                    adminMessage = "تم تسجيل الخروج"
                                }
                            },
                            bottomBarHeight = bottomBarHeight, onBottomBarHeight = { bottomBarHeight = it; prefs.edit().putFloat("bottom_bar_height", it).apply() },
                            bottomBarIconSize = bottomBarIconSize, onBottomBarIconSize = { bottomBarIconSize = it; prefs.edit().putFloat("bottom_bar_icon_size", it).apply() },
                            bottomBarLabelSize = bottomBarLabelSize, onBottomBarLabelSize = { bottomBarLabelSize = it; prefs.edit().putFloat("bottom_bar_label_size", it).apply() },
                            bottomBarItemSpacing = bottomBarItemSpacing, onBottomBarItemSpacing = { bottomBarItemSpacing = it; prefs.edit().putFloat("bottom_bar_item_spacing", it).apply() },
                            bottomBarShowLabels = bottomBarShowLabels, onBottomBarShowLabels = { bottomBarShowLabels = it; prefs.edit().putBoolean("bottom_bar_show_labels", it).apply() },
                            bottomBarAutoHideEnabled = bottomBarAutoHideEnabled, onBottomBarAutoHideEnabled = { bottomBarAutoHideEnabled = it; bottomBarVisible = true; prefs.edit().putBoolean("bottom_bar_auto_hide_enabled", it).apply() },
                            updateVersionCode = updateVersionCode,
                            onUpdateVersionCode = { updateVersionCode = it.coerceAtLeast(BuildConfig.VERSION_CODE + 1); prefs.edit().putInt("update_version_code", updateVersionCode).apply() },
                            updateVersionName = updateVersionName,
                            onUpdateVersionName = { updateVersionName = it.take(40); prefs.edit().putString("update_version_name", it.take(40)).apply() },
                            forceUpdate = forceUpdate,
                            onForceUpdate = { forceUpdate = it; prefs.edit().putBoolean("force_update", it).apply() },
                            updateReleaseNotes = updateReleaseNotes,
                            onUpdateReleaseNotes = { updateReleaseNotes = it.take(1000); prefs.edit().putString("update_release_notes", it.take(1000)).apply() },
                            onSendNotification = { title, body, imageUrl, category, screen ->
                                val token = adminAccessToken
                                if (token == null) {
                                    adminMessage = "سجّل الدخول أولاً"
                                } else {
                                    adminScope.launch {
                                        adminMessage = "جارٍ إرسال الإشعار إلى الزبائن..."
                                        adminMessage = withContext(Dispatchers.IO) {
                                            PushNotifications.sendToCustomers(token, title, body, imageUrl, category, screen)
                                        }
                                    }
                                }
                            }
                        )
                    }
                    }
                }
                if (!initialRemoteConfigLoaded || splashVisible) {
                    Box(Modifier.fillMaxSize().background(Color.White), contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(id = R.drawable.entry_screen),
                            contentDescription = "شاشة دخول الأصيل للاتصالات",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
                if (!splashVisible && initialRemoteConfigLoaded && supportButtonEnabled) CustomerWhatsAppSupportButton(context, supportWhatsapp, supportButtonPosition, supportButtonSize, bottomBarHeight, supportButtonGap, supportButtonLabel, supportButtonIconUrl)
                val availableUpdate = remoteConfig.updateVersionCode?.takeIf { it > BuildConfig.VERSION_CODE }
                if (!splashVisible && initialRemoteConfigLoaded && availableUpdate != null && (remoteConfig.forceUpdate == true || updateDismissedVersion != availableUpdate)) {
                    val mandatory = remoteConfig.forceUpdate == true
                    AlertDialog(
                        onDismissRequest = { if (!mandatory && !updateBusy) { updateDismissedVersion = availableUpdate; updateError = "" } },
                        title = { Text("يتوفر تحديث جديد للتطبيق") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("الإصدار ${remoteConfig.updateVersionName ?: availableUpdate.toString()} متاح الآن.")
                                remoteConfig.updateReleaseNotes?.takeIf { it.isNotBlank() }?.let { Text(it) }
                                if (mandatory) Text("هذا التحديث مطلوب لمتابعة استخدام التطبيق.")
                                if (updateError.isNotBlank()) Text(updateError, color = Color(0xFFB3261E))
                            }
                        },
                        confirmButton = {
                            Button(
                                enabled = !updateBusy,
                                onClick = {
                                    val activity = AppUpdater.findActivity(context)
                                    if (activity == null) {
                                        updateError = "تعذر فتح مثبت أندرويد"
                                    } else if (!AppUpdater.canInstallPackages(context)) {
                                        AppUpdater.openInstallPermissionSettings(activity)
                                        updateError = "اسمح للتطبيق بالتثبيت من هذا المصدر، ثم اضغط تحديث الآن مجدداً."
                                    } else {
                                        updateScope.launch {
                                            updateBusy = true
                                            updateError = ""
                                            val result = try {
                                                AppUpdater.downloadAndInstall(
                                                    activity,
                                                    remoteConfig.updateApkUrl ?: "https://github.com/fr3onsham94-code/AlAseel-Communications/releases/latest/download/alaseel-release.apk",
                                                    availableUpdate
                                                )
                                            } catch (e: Exception) {
                                                "فشل تجهيز التحديث: ${e.message ?: "حاول مجدداً"}"
                                            }
                                            updateError = result.orEmpty()
                                            updateBusy = false
                                        }
                                    }
                                }
                            ) { Text(if (updateBusy) "جارٍ التحديث..." else "تحديث الآن") }
                        },
                        dismissButton = {
                            if (!mandatory) {
                                TextButton(onClick = { updateDismissedVersion = availableUpdate; updateError = "" }, enabled = !updateBusy) { Text("لاحقاً") }
                            }
                        }
                    )
                }
                if (promoVisible && page != "admin") {
                    val activeOffer = promoOffers.firstOrNull { it.enabled }
                    if (activeOffer != null) PromoOfferDialog(activeOffer, orderWhatsapp, orderMessage, onDismiss = { promoVisible = false })
                }
                }
            }
            }
        }
    }
}

data class PromoOffer(
    val id: String,
    val title: String = "",
    val text: String = "",
    val imageUrl: String = "",
    val enabled: Boolean = false,
    val showImage: Boolean = true,
    val showOrderButton: Boolean = true,
    val imageShape: String = "مربعة",
    val imageWidthDp: Float = 240f,
    val imageHeightDp: Float = 180f,
    val windowWidthDp: Float = 320f,
    val windowHeightDp: Float = 460f,
    val cropImage: Boolean = false
)

@Composable
private fun PromoOfferDialog(offer: PromoOffer, whatsapp: String, extraMessage: String, onDismiss: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.widthIn(min = 240.dp, max = offer.windowWidthDp.coerceIn(260f, 380f).dp)
                .heightIn(max = offer.windowHeightDp.coerceIn(300f, 650f).dp),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = onDismiss) { Text("×", color = DeepGreen, fontSize = 28.sp, fontWeight = FontWeight.Bold) }
                }
                if (offer.title.isNotBlank()) Text(offer.title, color = DeepGreen, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                if (offer.showImage && offer.imageUrl.startsWith("https://")) {
                    AsyncImage(model = offer.imageUrl, contentDescription = offer.title, modifier = Modifier.widthIn(max = offer.imageWidthDp.coerceIn(80f, 340f).dp).width(offer.imageWidthDp.coerceIn(80f, 340f).dp).height(offer.imageHeightDp.coerceIn(80f, 360f).dp).clip(RoundedCornerShape(12.dp)), contentScale = if (offer.cropImage) ContentScale.Crop else ContentScale.Fit)
                }
                if (offer.text.isNotBlank()) Text(offer.text, color = DeepGreen, fontSize = 15.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp))
                if (offer.showOrderButton) {
                    GoldButton("اطلب الآن") {
                        val number = whatsapp.filter { it.isDigit() || it == '+' }
                        if (number.isNotBlank()) {
                            val message = buildString {
                                append("طلب عرض من مركز الأصيل للاتصالات")
                                if (offer.title.isNotBlank()) append("\nالعرض: ${offer.title}")
                                if (offer.text.isNotBlank()) append("\nالتفاصيل: ${offer.text}")
                                if (extraMessage.isNotBlank()) append("\n$extraMessage")
                            }
                            val uri = android.net.Uri.parse("https://wa.me/${number.filter { it.isDigit() }}?text=" + java.net.URLEncoder.encode(message, "UTF-8"))
                            runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, uri)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CurrencyTicker(speedSeconds: Int, heightDp: Float, fontSizeSp: Float, direction: String, selectedCurrencies: Set<String>, layout: String, separator: String, refreshSignal: Int, onOpenExchange: () -> Unit) {
    var rates by remember { mutableStateOf(listOf<CurrencyMarketRow>()) }
    var loadingError by remember { mutableStateOf(false) }

    LaunchedEffect(selectedCurrencies, refreshSignal) {
        while (true) {
            try {
                val fresh = fetchSpTodayCurrencies().filter { it.code in selectedCurrencies }
                if (fresh.isEmpty()) throw IllegalStateException("لا توجد أسعار للعملات المحددة")
                rates = fresh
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
                                        Text("   $separator   ", color = Gold, fontSize = fontSizeSp.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                    val flag = @Composable { Text(tickerFlagEmoji[rate.code] ?: "💱", fontSize = (fontSizeSp + 3f).sp, maxLines = 1) }
                                    val buyPrice = @Composable { Row(verticalAlignment = Alignment.CenterVertically) { Text("▲", color = Color(0xFF20C56B), fontSize = (fontSizeSp + 1f).sp, fontWeight = FontWeight.Black); Spacer(Modifier.width(3.dp)); Text(rate.buy, color = Color.White, fontSize = fontSizeSp.sp, fontWeight = FontWeight.Bold, maxLines = 1) } }
                                    val sellPrice = @Composable { Row(verticalAlignment = Alignment.CenterVertically) { Text("▼", color = Color(0xFFE53935), fontSize = (fontSizeSp + 1f).sp, fontWeight = FontWeight.Black); Spacer(Modifier.width(3.dp)); Text(rate.sell, color = Color.White, fontSize = fontSizeSp.sp, fontWeight = FontWeight.Bold, maxLines = 1) } }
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
                                Text(separator, color = Gold, fontSize = (fontSizeSp + 2f).sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun ExchangePage(cardBorderWidth: Float, currencyCardHeight: Float, refreshSignal: Int, onRefreshAll: () -> Unit) {
    var section by rememberSaveable { mutableStateOf("العملات") }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("البورصة", color = Gold, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            TextButton(onClick = onRefreshAll) { Text("تحديث كل الأسعار", color = Gold, fontWeight = FontWeight.Bold) }
        }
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
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds()
        ) {
            // Compose only the selected market page. Keeping inactive pages in
            // zero-sized Boxes can still measure/draw their fillMaxSize children,
            // causing the gold screen to cover the currencies screen.
            when (section) {
                "العملات" -> CurrencyMarketList(cardBorderWidth, currencyCardHeight, refreshSignal)
                "الذهب" -> GoldMarketList(refreshSignal)
                "الطاقة" -> EnergyPage(refreshSignal)
                else -> CurrencyMarketList(cardBorderWidth, currencyCardHeight, refreshSignal)
            }
        }
    }
}


private val currencyNames = mapOf(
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

private val tickerFlagEmoji = mapOf(
    "USD" to "🇺🇸", "EUR" to "🇪🇺", "TRY" to "🇹🇷", "SAR" to "🇸🇦", "AED" to "🇦🇪",
    "EGP" to "🇪🇬", "LYD" to "🇱🇾", "JOD" to "🇯🇴", "KWD" to "🇰🇼", "GBP" to "🇬🇧",
    "QAR" to "🇶🇦", "BHD" to "🇧🇭", "SEK" to "🇸🇪", "CAD" to "🇨🇦", "OMR" to "🇴🇲",
    "NOK" to "🇳🇴", "DKK" to "🇩🇰", "DZD" to "🇩🇿", "MAD" to "🇲🇦", "TND" to "🇹🇳",
    "RUB" to "🇷🇺", "MYR" to "🇲🇾", "BRL" to "🇧🇷", "NZD" to "🇳🇿", "CHF" to "🇨🇭",
    "AUD" to "🇦🇺", "ZAR" to "🇿🇦", "IQD" to "🇮🇶", "IRR" to "🇮🇷", "SGD" to "🇸🇬"
)

private suspend fun fetchSpTodayCurrencies(): List<CurrencyMarketRow> = withContext(Dispatchers.IO) {
    val urls = listOf("https://sp-today.com/currencies", "https://sp-today.com/")
    var lastError: Exception? = null
    for (sourceUrl in urls) {
        val connection = (URL(sourceUrl).openConnection() as java.net.HttpURLConnection).apply {
            connectTimeout = 20000
            readTimeout = 20000
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
            setRequestProperty("Accept", "text/html,application/xhtml+xml")
            setRequestProperty("Accept-Language", "ar,en;q=0.8")
            setRequestProperty("Cache-Control", "no-cache")
        }
        try {
            val status = connection.responseCode
            if (status !in 200..299) throw IllegalStateException("SP-Today HTTP $status")
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val result = mutableListOf<CurrencyMarketRow>()
            val rowPattern = Regex("(?is)<tr\\b[^>]*>(.*?)</tr>")
            val cellPattern = Regex("(?is)<t[dh]\\b[^>]*>(.*?)</t[dh]>")
            val anchorPattern = Regex("""(?is)<a\b[^>]*href=["'][^"']*/currenc(?:y|ies)/[^"']*["'][^>]*>(.*?)</a>""")
            val hrefCodePattern = Regex("""(?i)/currenc(?:y|ies)/([A-Z]{3})(?:/|[?#]|$)""")
            val numberPattern = Regex("([0-9][0-9,]*(?:\\.[0-9]+)?)")
            val changePattern = Regex("([▲▼↑↓]?\\s*[+-]?\\s*[0-9]+(?:\\.[0-9]+)?)\\s*%\\s*([▲▼↑↓]?)")
            for (rowMatch in rowPattern.findAll(body)) {
                val htmlRow = rowMatch.groupValues[1]
                val decodedRow = Html.fromHtml(htmlRow, Html.FROM_HTML_MODE_LEGACY).toString()
                    .replace('\u00A0', ' ').replace(Regex("\\s+"), " ").trim()
                val cells = cellPattern.findAll(htmlRow).map { cell ->
                    Html.fromHtml(cell.groupValues[1], Html.FROM_HTML_MODE_LEGACY).toString()
                        .replace('\u00A0', ' ').replace(Regex("\\s+"), " ").trim()
                }.toList()
                if (cells.size < 3) continue
                val hrefCode = hrefCodePattern.find(htmlRow)?.groupValues?.get(1)
                val code = (hrefCode ?: currencyNames.keys.firstOrNull { currencyCode ->
                    Regex("(?i)(?<![A-Z])" + currencyCode + "(?![A-Z])").containsMatchIn(decodedRow)
                })?.uppercase(java.util.Locale.ROOT) ?: continue
                val anchorText = anchorPattern.find(htmlRow)?.groupValues?.get(1)
                val label = (anchorText?.let { Html.fromHtml(it, Html.FROM_HTML_MODE_LEGACY).toString() }
                    ?: cells.first()).replace(Regex("\\s+"), " ").trim()
                fun price(value: String): Double? = numberPattern.find(value)?.groupValues?.get(1)
                    ?.replace(",", "")?.toDoubleOrNull()
                val buy = price(cells[1]) ?: continue
                val sell = price(cells[2]) ?: continue
                val changeMatch = changePattern.find(decodedRow)
                val rawChange = changeMatch?.let { it.groupValues[1] + it.groupValues[2] }.orEmpty()
                val parsedChange = rawChange.replace("▲", "").replace("▼", "").replace("+", "").replace(" ", "").toDoubleOrNull()
                val changeValue = parsedChange?.let { value ->
                    when {
                        rawChange.contains("-") || rawChange.contains("▼") || rawChange.contains("↓") -> -kotlin.math.abs(value)
                        rawChange.contains("▲") || rawChange.contains("↑") -> kotlin.math.abs(value)
                        else -> value
                    }
                }
                val change = changeValue?.let { (if (it > 0) "+" else "") + "%.2f%%".format(java.util.Locale.US, it) } ?: "0.00%"
                val meta = currencyNames[code]
                val country = meta?.second ?: label.replace(Regex("(?i)\\b$code\\b"), "").trim().ifBlank { code }
                result.add(CurrencyMarketRow(code, meta?.first.orEmpty(), country, change,
                    "%.2f".format(java.util.Locale.US, buy), "%.2f".format(java.util.Locale.US, sell), "", ""))
            }
            val unique = result.distinctBy { it.code }
            if (unique.isNotEmpty()) return@withContext unique
            lastError = IllegalStateException("لم يتم العثور على صفوف عملات صالحة في $sourceUrl")
        } catch (e: Exception) {
            lastError = e
        } finally {
            connection.disconnect()
        }
    }
    // Independent fallback: LiraScope public API (market rates).
    val fallbackConnection = (URL("https://lirascope.syria-cloud.sy/api/v1/rates/latest?lang=ar").openConnection() as java.net.HttpURLConnection).apply {
        connectTimeout = 20000
        readTimeout = 20000
        instanceFollowRedirects = true
        requestMethod = "GET"
        setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
        setRequestProperty("Accept", "application/json")
        setRequestProperty("Accept-Language", "ar")
        setRequestProperty("Cache-Control", "no-cache")
    }
    try {
        val status = fallbackConnection.responseCode
        if (status !in 200..299) throw IllegalStateException("LiraScope HTTP $status")
        val jsonText = fallbackConnection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val payload = JSONObject(jsonText)
        val marketRates = payload.optJSONArray("marketRates")
            ?.takeIf { it.length() > 0 }
            ?: payload.optJSONArray("effectiveRates")
            ?: JSONArray()
        val result = mutableListOf<CurrencyMarketRow>()
        for (index in 0 until marketRates.length()) {
            val item = marketRates.optJSONObject(index) ?: continue
            val code = item.optString("currency").uppercase(java.util.Locale.ROOT)
            if (code.length != 3 || code == "SYP") continue
            val buy = item.optDouble("buy", Double.NaN)
            val sell = item.optDouble("sell", Double.NaN)
            if (!buy.isFinite() || !sell.isFinite() || buy <= 0.0 || sell <= 0.0) continue
            val meta = currencyNames[code]
            result.add(
                CurrencyMarketRow(
                    code,
                    meta?.first.orEmpty(),
                    meta?.second ?: code,
                    "0.00%",
                    "%.4f".format(java.util.Locale.US, buy).trimEnd('0').trimEnd('.'),
                    "%.4f".format(java.util.Locale.US, sell).trimEnd('0').trimEnd('.'),
                    "",
                    ""
                )
            )
        }
        val unique = result.distinctBy { it.code }
        if (unique.isNotEmpty()) return@withContext unique
        throw IllegalStateException("لم يعثر LiraScope على أسعار سوق صالحة")
    } catch (e: Exception) {
        throw IllegalStateException(
            "تعذر جلب أسعار العملات من SP-Today وLiraScope",
            e
        )
    } finally {
        fallbackConnection.disconnect()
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
private fun CurrencyMarketList(cardBorderWidth: Float, currencyCardHeight: Float, refreshSignal: Int) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("alaseel_local", android.content.Context.MODE_PRIVATE) }
    val listState = rememberLazyListState()
    var draggingCurrency by remember { mutableStateOf<String?>(null) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var rows by remember { mutableStateOf(listOf<CurrencyMarketRow>()) }
    val currentRows by rememberUpdatedState(rows)
    var failed by remember { mutableStateOf(false) }
    var lastUpdated by remember { mutableStateOf("لم يتم التحديث بعد") }

    LaunchedEffect(refreshSignal) {
        while (true) {
            try {
                val fresh = fetchSpTodayCurrencies()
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
                    val compactScale = (currencyCardHeight / 60f).coerceIn(0.7f, 1.2f)
                    Card(
                        modifier = Modifier.fillMaxWidth().height(currencyCardHeight.dp)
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
                            modifier = Modifier.fillMaxWidth().fillMaxHeight().padding(horizontal = 12.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (row.flag.isNotBlank()) {
                                    AsyncImage(model = "https://flagcdn.com/w80/${row.flag.lowercase(java.util.Locale.ROOT)}.png", contentDescription = row.country, contentScale = ContentScale.Crop, modifier = Modifier.size(width = (36f * compactScale).dp, height = (24f * compactScale).dp))
                                } else {
                                    Text("💱", fontSize = (20f * compactScale).sp)
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(0.dp)
                                ) {
                                    Text(
                                        row.country,
                                        color = Color(0xFF0B3B36),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = (if (currencyCardHeight <= 38f) 10f else 13f * compactScale).sp,
                                        maxLines = 1
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            row.code,
                                            color = Color(0xFF0B3B36),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = (if (currencyCardHeight <= 38f) 9f else 11f * compactScale).sp,
                                            maxLines = 1
                                        )
                                        val changeValue = row.change.replace("%", "").replace("+", "").toDoubleOrNull()
                                        Text(
                                            row.change,
                                            color = when { changeValue == null -> Color(0xFF68736C); changeValue >= 0 -> Color(0xFF23834E); else -> Color(0xFFB33B35) },
                                            fontWeight = FontWeight.Bold,
                                            fontSize = (if (currencyCardHeight <= 38f) 9f else 11f * compactScale).sp,
                                            maxLines = 1
                                        )
                                        if (changeValue != null) Text(
                                            if (changeValue >= 0) "▲" else "▼",
                                            color = if (changeValue >= 0) Color(0xFF23834E) else Color(0xFFB33B35),
                                            fontSize = (if (currencyCardHeight <= 38f) 8f else 9f * compactScale).sp
                                        )
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.width(70.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(row.buy, color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold, fontSize = (13f * compactScale).sp, maxLines = 1)
                                }
                                Column(Modifier.width(70.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(row.sell, color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold, fontSize = (13f * compactScale).sp, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class GoldPriceRow(
    val id: String,
    val title: String,
    val unit: String,
    val buySyp: String,
    val sellSyp: String,
    val buyUsd: String,
    val sellUsd: String
)

private data class GoldMarketData(
    val rows: List<GoldPriceRow>,
    val goldOunceUsd: String,
    val silverOunceUsd: String
)

private suspend fun fetchPmaGoldPricesJson(): GoldMarketData = withContext(Dispatchers.IO) {
    val connection = (URL("https://pma.gov.sy/prices/bulletin.json").openConnection() as java.net.HttpURLConnection).apply {
        connectTimeout = 20000
        readTimeout = 20000
        instanceFollowRedirects = true
        requestMethod = "GET"
        setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
        setRequestProperty("Accept", "application/json,text/plain,*/*")
        setRequestProperty("Cache-Control", "no-cache")
    }
    try {
        val status = connection.responseCode
        if (status !in 200..299) throw IllegalStateException("PMA HTTP " + status)
        val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val root = JSONObject(body)
        val found = linkedMapOf<String, GoldPriceRow>()
        val karats = listOf("24", "22", "21", "18", "14")

        fun number(value: Any?): String? {
            val raw = when (value) {
                is Number -> value.toString()
                is String -> value
                is JSONObject -> {
                    var result: String? = null
                    for (key in listOf("value", "price", "amount", "syp", "usd")) {
                        if (value.has(key)) {
                            result = number(value.opt(key))
                            if (result != null) break
                        }
                    }
                    result
                }
                else -> null
            } ?: return null
            return Regex("""[0-9][0-9,]*(?:\.[0-9]+)?""").find(raw)?.value?.replace(",", "")
        }

        fun flatten(value: Any?, path: String, output: MutableMap<String, String>) {
            when (value) {
                is JSONObject -> {
                    val keys = value.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        flatten(value.opt(key), if (path.isBlank()) key.lowercase(java.util.Locale.ROOT) else path + "/" + key.lowercase(java.util.Locale.ROOT), output)
                    }
                }
                is JSONArray -> for (i in 0 until value.length()) flatten(value.opt(i), path + "/" + i, output)
                else -> number(value)?.let { output[path.lowercase(java.util.Locale.ROOT)] = it }
            }
        }

        val allValues = linkedMapOf<String, String>()
        flatten(root, "", allValues)

        fun ouncePrice(metal: String): String {
            val metalMatch: (String) -> Boolean = if (metal == "gold") {
                { path -> path.contains("gold") || path.contains("xau") }
            } else {
                { path -> path.contains("silver") || path.contains("xag") }
            }
            val candidates = allValues.entries.filter { (path, _) ->
                metalMatch(path) &&
                    (path.contains("ounce") || path.contains("global") || path.contains("/oz") || path.contains("troy")) &&
                    !path.contains("change") && !path.contains("percent") &&
                    !path.contains("high") && !path.contains("low")
            }
            return candidates.maxByOrNull { (path, _) ->
                when {
                    path.contains("price_usd") || path.contains("usd_price") -> 5
                    path.endsWith("/usd") || path.contains("_usd") -> 4
                    path.contains("price") -> 3
                    path.contains("value") || path.contains("rate") -> 2
                    else -> 1
                }
            }?.value.orEmpty()
        }

        fun visit(value: Any?, path: String) {
            when (value) {
                is JSONObject -> {
                    val descriptor = buildString {
                        append(path).append(" ")
                        for (key in listOf("karat", "purity", "name", "title", "label", "type", "عيار", "metal", "symbol")) {
                            if (value.has(key)) append(value.opt(key).toString()).append(" ")
                        }
                    }.lowercase(java.util.Locale.ROOT)

                    val karat = karats.firstOrNull {
                        Regex("(^|[^0-9])" + it + "([^0-9]|$)").containsMatchIn(descriptor)
                    }
                    val isSilver = descriptor.contains("silver") || descriptor.contains("فضة")
                    val isPlatinum = descriptor.contains("platinum") || descriptor.contains("بلاتين")
                    val rowId = when {
                        karat != null -> "gold_$karat"
                        isSilver -> "silver"
                        isPlatinum -> "platinum"
                        else -> null
                    }

                    if (rowId != null && !found.containsKey(rowId)) {
                        val flat = linkedMapOf<String, String>()
                        flatten(value, "", flat)
                        fun pick(side: String, currency: String): String? {
                            val sideTokens = if (side == "buy") listOf("buy", "purchase", "bid", "شراء") else listOf("sell", "sale", "ask", "مبيع")
                            val currencyTokens = if (currency == "syp") listOf("syp", "syr", "ليرة", "ل.س") else listOf("usd", "dollar", "دولار")
                            val matches = flat.entries.filter { entry ->
                                val key = entry.key
                                sideTokens.any { key.contains(it) } &&
                                    (currencyTokens.any { key.contains(it) } ||
                                        (currency == "syp" && !listOf("usd", "dollar", "دولار").any { key.contains(it) }))
                            }
                            return matches.firstOrNull()?.value
                        }
                        val buySyp = pick("buy", "syp")
                        val sellSyp = pick("sell", "syp")
                        if (buySyp != null && sellSyp != null) {
                            val title = when {
                                karat != null -> "ذهب عيار $karat"
                                isSilver -> "فضة"
                                else -> "بلاتين"
                            }
                            found[rowId] = GoldPriceRow(
                                rowId, title, "غرام", buySyp, sellSyp,
                                pick("buy", "usd").orEmpty(), pick("sell", "usd").orEmpty()
                            )
                        }
                    }

                    val keys = value.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        visit(value.opt(key), if (path.isBlank()) key else "$path/$key")
                    }
                }
                is JSONArray -> for (i in 0 until value.length()) visit(value.opt(i), "$path/$i")
            }
        }

        visit(root, "")
        val goldOunce = ouncePrice("gold")
        val silverOunce = ouncePrice("silver")
        if (found.isEmpty() && goldOunce.isBlank() && silverOunce.isBlank()) {
            throw IllegalStateException("لم يتم التعرف على بيانات المعادن من PMA")
        }

        val order = listOf("gold_21", "gold_18", "gold_24", "gold_22", "gold_14", "silver", "platinum")
        val orderedRows = found.values.sortedBy { row -> order.indexOf(row.id).let { if (it < 0) Int.MAX_VALUE else it } }
        GoldMarketData(orderedRows, goldOunce, silverOunce)
    } finally {
        connection.disconnect()
    }
}

private suspend fun fetchPmaGoldPrices(): GoldMarketData = withContext(Dispatchers.IO) {
    try {
        fetchPmaGoldPricesJson()
    } catch (jsonError: Exception) {
        val connection = (URL("https://pma.sy/").openConnection() as java.net.HttpURLConnection).apply {
            connectTimeout = 20000
            readTimeout = 20000
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
            setRequestProperty("Accept", "text/html,application/xhtml+xml")
            setRequestProperty("Accept-Language", "ar,en;q=0.8")
            setRequestProperty("Cache-Control", "no-cache")
        }
        try {
            if (connection.responseCode !in 200..299) throw IllegalStateException("تعذر الوصول إلى نشرة الذهب")
            val html = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val text = Html.fromHtml(html, Html.FROM_HTML_MODE_LEGACY).toString()
                .replace('\u00A0', ' ').replace(Regex("\\s+"), " ").trim()
            val titles = listOf("ذهب عيار 24", "ذهب عيار 22", "ذهب عيار 21", "ذهب عيار 18", "ذهب عيار 14", "فضة", "بلاتين")
            fun extract(label: String, nextLabels: List<String>): String {
                val start = text.indexOf(label, ignoreCase = true)
                if (start < 0) return ""
                val from = start + label.length
                val end = nextLabels.mapNotNull { text.indexOf(it, from, ignoreCase = true).takeIf { p -> p >= 0 } }.minOrNull() ?: (from + 1800).coerceAtMost(text.length)
                return text.substring(from, end)
            }
            fun price(block: String, label: String): String {
                val match = Regex(Regex.escape(label) + "\\s*(?:[0-9.,+-]+\\s*%\\s*[↑↓▲▼]?\\s*)?([0-9][0-9,]*(?:\\.[0-9]+)?)", RegexOption.IGNORE_CASE).find(block)
                return match?.groupValues?.get(1)?.replace(",", "").orEmpty()
            }
            val rows = mutableListOf<GoldPriceRow>()
            for (karat in listOf("21", "18", "24", "22", "14")) {
                val title = "ذهب عيار $karat"
                val block = extract(title, titles.filter { it != title } + listOf("أونصة الذهب العالمية"))
                val buySyp = price(block, "شراء (SYP)")
                val sellSyp = price(block, "مبيع (SYP)")
                if (buySyp.isNotBlank() && sellSyp.isNotBlank()) rows.add(GoldPriceRow("gold_$karat", title, "غرام", buySyp, sellSyp, price(block, "شراء (USD)"), price(block, "مبيع (USD)")))
            }
            for ((label, id) in listOf("فضة" to "silver", "بلاتين" to "platinum")) {
                val block = extract(label, titles.filter { it != label } + listOf("أونصة الذهب العالمية"))
                val buySyp = price(block, "شراء (SYP)")
                val sellSyp = price(block, "مبيع (SYP)")
                if (buySyp.isNotBlank() && sellSyp.isNotBlank()) rows.add(GoldPriceRow(id, label, "غرام", buySyp, sellSyp, price(block, "شراء (USD)"), price(block, "مبيع (USD)")))
            }
            fun ounce(label: String): String {
                val block = extract(label, listOf(if (label.contains("الذهب")) "أونصة الفضة العالمية" else "ذهب عيار 21"))
                return Regex("([0-9][0-9,]*(?:\\.[0-9]+)?)\\s*USD", RegexOption.IGNORE_CASE).find(block)?.groupValues?.get(1)?.replace(",", "").orEmpty()
            }
            val result = GoldMarketData(rows, ounce("أونصة الذهب العالمية"), ounce("أونصة الفضة العالمية"))
            if (result.rows.isEmpty() && result.goldOunceUsd.isBlank() && result.silverOunceUsd.isBlank()) throw IllegalStateException("لم يتم التعرف على بيانات نشرة الذهب")
            result
        } finally {
            connection.disconnect()
        }
    }
}

@Composable
private fun GlobalOunceCard(title: String, price: String, symbol: String) {
    Card(
            modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFD8BD7A), RoundedCornerShape(15.dp)),
            shape = RoundedCornerShape(15.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(title, color = Color(0xFF0B3B36), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    Text("السعر العالمي بالدولار", color = Color(0xFF68736C), fontSize = 11.sp)
                }
                Text("$symbol ${price.ifBlank { "غير متاح" }}", color = Color(0xFF0B3B36), fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
            }
        }
    }

@Composable
private fun GoldMarketList(refreshSignal: Int) {
    var market by remember { mutableStateOf(GoldMarketData(emptyList(), "", "")) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var lastUpdated by remember { mutableStateOf("لم يتم التحديث بعد") }

    LaunchedEffect(refreshSignal) {
        while (true) {
            try {
                market = fetchPmaGoldPrices()
                lastUpdated = java.text.SimpleDateFormat("yyyy/MM/dd  HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
                failed = false
            } catch (_: Exception) {
                if (market.rows.isEmpty()) failed = true
            } finally {
                loading = false
            }
            delay(60_000)
        }
    }

    Column(
        Modifier.fillMaxSize()
            .background(Color(0xFFF4F1E8), RoundedCornerShape(18.dp))
            .padding(10.dp)
    ) {
        Text("أسعار الذهب والمعادن الثمينة", color = Color(0xFF0B3B36), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        Text("آخر تحديث: $lastUpdated", color = Color(0xFF68736C), fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp, bottom = 8.dp))

        if (market.rows.isEmpty() && market.goldOunceUsd.isBlank() && market.silverOunceUsd.isBlank()) {
            EmptyMessage(if (failed) "تعذر تحميل النشرة حالياً" else if (loading) "جاري تحميل الأسعار..." else "لا توجد بيانات متاحة")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 10.dp)) {
                item(key = "global_gold_ounce") {
                    GlobalOunceCard("أونصة الذهب العالمية", market.goldOunceUsd, "$")
                }
                item(key = "global_silver_ounce") {
                    GlobalOunceCard("أونصة الفضة العالمية", market.silverOunceUsd, "$")
                }
                items(market.rows, key = { it.id }) { row ->
                    Card(
                        modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFD8BD7A), RoundedCornerShape(15.dp)),
                        shape = RoundedCornerShape(15.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(row.title, color = Color(0xFF0B3B36), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                                Text(row.unit, color = Color(0xFF68736C), fontSize = 12.sp)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(Modifier.weight(1f).background(Color(0xFFF3F0E7), RoundedCornerShape(10.dp)).padding(9.dp)) {
                                    Text("شراء (ل.س)", color = Color(0xFF68736C), fontSize = 11.sp)
                                    Text(row.buySyp, color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                }
                                Column(Modifier.weight(1f).background(Color(0xFFF3F0E7), RoundedCornerShape(10.dp)).padding(9.dp)) {
                                    Text("مبيع (ل.س)", color = Color(0xFF68736C), fontSize = 11.sp)
                                    Text(row.sellSyp, color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                }
                            }
                            if (row.buyUsd.isNotBlank() || row.sellUsd.isNotBlank()) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Column(Modifier.weight(1f)) {
                                        Text("شراء بالدولار", color = Color(0xFF68736C), fontSize = 10.sp)
                                        Text(row.buyUsd.ifBlank { "—" }, color = Color(0xFF0B3B36), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text("مبيع بالدولار", color = Color(0xFF68736C), fontSize = 10.sp)
                                        Text(row.sellUsd.ifBlank { "—" }, color = Color(0xFF0B3B36), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


private data class EnergyPriceRow(
    val name: String,
    val unit: String,
    val newPrice: String,
    val oldPrice: String?,
    val usdPrice: String?
)

private data class EnergyMarketData(
    val fuel: List<EnergyPriceRow>,
    val electricity: List<EnergyPriceRow>,
    val updatedAt: String
)

private suspend fun fetchSpTodayEnergy(): EnergyMarketData = withContext(Dispatchers.IO) {
    val connection = (URL("https://sp-today.com/energy").openConnection() as java.net.HttpURLConnection).apply {
        connectTimeout = 20000
        readTimeout = 20000
        instanceFollowRedirects = true
        requestMethod = "GET"
        setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
        setRequestProperty("Accept", "text/html,application/xhtml+xml")
        setRequestProperty("Accept-Language", "ar,en;q=0.8")
        setRequestProperty("Cache-Control", "no-cache")
    }
    try {
        val status = connection.responseCode
        if (status !in 200..299) throw IllegalStateException("SP-Today HTTP $status")
        val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val anchors = Regex("(?is)<a\\b[^>]*>(.*?)</a>")
        val rows = anchors.findAll(body).mapNotNull { match ->
            val text = Html.fromHtml(match.groupValues[1], Html.FROM_HTML_MODE_LEGACY)
                .toString().replace('\u00A0', ' ').replace(Regex("\\s+"), " ").trim()
            val category = when {
                Regex("بنزين|مازوت|غاز").containsMatchIn(text) -> "fuel"
                Regex("منازل|صناعي").containsMatchIn(text) -> "electricity"
                else -> return@mapNotNull null
            }
            val perIndex = text.indexOf("لكل")
            if (perIndex < 0) return@mapNotNull null
            val name = text.substring(0, perIndex).replace(Regex("^[^\\p{L}\\p{N}]+"), "").trim()
            val afterUnit = text.substring(perIndex + "لكل".length).trim()
            val numberPattern = Regex("[0-9][0-9,]*(?:\\.[0-9]+)?")
            val priceMatch = numberPattern.find(afterUnit) ?: return@mapNotNull null
            val newPrice = priceMatch.value
            val unit = afterUnit.substring(0, priceMatch.range.first).trim().ifBlank { if (category == "fuel") "لتر" else "ك.و.س" }
            val remainder = afterUnit.substring(priceMatch.range.last + 1)
            val oldPrice = Regex("([0-9][0-9,]*(?:\\.[0-9]+)?)\\s*قديمة").find(remainder)?.groupValues?.get(1)
            val usdPrice = Regex("\\$\\s*([0-9][0-9,]*(?:\\.[0-9]+)?)").find(remainder)?.groupValues?.get(1)
            category to EnergyPriceRow(name, unit, newPrice, oldPrice, usdPrice)
        }.toList()
        val updated = Regex("(?is)آخر تحديث\\s*:\\s*(?:<[^>]+>\\s*)*([^<]+)")
            .find(body)?.groupValues?.get(1)?.trim()
            ?.let { Html.fromHtml(it, Html.FROM_HTML_MODE_LEGACY).toString().trim() }
            .orEmpty().ifBlank { "وقت جلب البيانات" }
        val fuel = rows.filter { it.first == "fuel" }.map { it.second }.distinctBy { it.name }
        val electricity = rows.filter { it.first == "electricity" }.map { it.second }.distinctBy { it.name }
        if (fuel.isEmpty() || electricity.isEmpty()) throw IllegalStateException("تعذر قراءة بيانات الطاقة من الموقع")
        EnergyMarketData(fuel, electricity, updated)
    } finally {
        connection.disconnect()
    }
}

@Composable
private fun EnergyPage(refreshSignal: Int) {
    var category by rememberSaveable { mutableStateOf("الوقود") }
    var data by remember { mutableStateOf<EnergyMarketData?>(null) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(refreshSignal, refreshKey) {
        while (true) {
            try {
                val fresh = fetchSpTodayEnergy()
                data = fresh
                failed = false
                loading = false
            } catch (_: Exception) {
                failed = data == null
                loading = false
            }
            delay(5 * 60 * 1000L)
        }
    }

    val visibleRows = if (category == "الوقود") data?.fuel.orEmpty() else data?.electricity.orEmpty()
    Column(
        Modifier.fillMaxSize()
            .background(Color(0xFFF3F0E7), RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("أسعار الطاقة الرسمية في سوريا", color = DeepGreen, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = { loading = true; refreshKey++ }) { Text("تحديث", color = DeepGreen) }
        }
        data?.let {
            Text("آخر تحديث من الموقع: ${it.updatedAt}", color = MutedText, fontSize = 11.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("الوقود", "الكهرباء").forEach { tab ->
                Box(
                    Modifier.weight(1f).height(44.dp)
                        .background(if (category == tab) Color(0xFFD8BD7A) else Color(0xFFE5DFD1), RoundedCornerShape(11.dp))
                        .clickable { category = tab },
                    contentAlignment = Alignment.Center
                ) {
                    Text(tab, color = DeepGreen, fontWeight = FontWeight.Bold)
                }
            }
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (visibleRows.isEmpty()) {
                EmptyMessage(if (loading) "جاري تحميل أسعار الطاقة..." else if (failed) "تعذر تحميل الأسعار حالياً، حاول التحديث" else "لا توجد بيانات متاحة")
            } else {
                visibleRows.forEach { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFD8BD7A), RoundedCornerShape(14.dp)),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(item.name, color = DeepGreen, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("السعر: ${item.newPrice} ل.س جديدة / ${item.unit}", color = Cream, fontWeight = FontWeight.SemiBold)
                            item.oldPrice?.let { Text("بالليرة القديمة: $it", color = MutedText, fontSize = 12.sp) }
                            item.usdPrice?.let { Text("تقريباً: $it دولار", color = MutedText, fontSize = 12.sp) }
                        }
                    }
                }
            }
        }
        Text("المصدر: SP-Today", color = MutedText, fontSize = 11.sp)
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
private fun HomePage(showIntro: Boolean, greeting: String, introTitle: String, description: String, titleSize: Float, descriptionSize: Float, topSpacing: Float, packages: List<HomePackage>, dollarRate: Double, packageColumns: Int, packageTitleFontSize: Float, packageDescriptionFontSize: Float, rectangleHeight: Float, rectangleImageSize: Float, rectangleTitleFontSize: Float, rectangleDescriptionFontSize: Float, rectangleShowImage: Boolean, rectangleTitleAlign: String, rectangleDescriptionAlign: String, rectangleClickable: Boolean, showOrderButton: Boolean, onOrder: (HomePackage) -> Unit, onPackage: (HomePackage) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    Spacer(Modifier.height(topSpacing.dp))
    if (showIntro) {
        Text(greeting, color = DeepGreen, fontSize = 20.sp)
        Text(introTitle, color = DeepGreen, fontSize = titleSize.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(10.dp))
        Text(description, color = Cream, fontSize = descriptionSize.sp)
    }
    Spacer(Modifier.height(18.dp))
    Text("الباقات والخدمات", color = DeepGreen, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
    HomePackagesGrid(packages, columns = packageColumns, onOpen = onPackage, onOrder = onOrder, showOrderButton = showOrderButton, titleFontSize = packageTitleFontSize, descriptionFontSize = packageDescriptionFontSize, rectangleHeight = rectangleHeight, rectangleImageSize = rectangleImageSize, rectangleTitleFontSize = rectangleTitleFontSize, rectangleDescriptionFontSize = rectangleDescriptionFontSize, rectangleShowImage = rectangleShowImage, rectangleTitleAlign = rectangleTitleAlign, rectangleDescriptionAlign = rectangleDescriptionAlign, rectangleClickable = rectangleClickable, dollarRate = dollarRate)
    Spacer(Modifier.height(20.dp))
    Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun AdminPage(isAdmin: Boolean, adminAccessToken: String?, splashDurationSeconds: Int, onSplashDurationSeconds: (Int) -> Unit, showTicker: Boolean, onShowTicker: (Boolean) -> Unit, showHomeIntro: Boolean, onShowHomeIntro: (Boolean) -> Unit, homeGreeting: String, onHomeGreeting: (String) -> Unit, homeIntroTitle: String, onHomeIntroTitle: (String) -> Unit, homeIntroDescription: String, onHomeIntroDescription: (String) -> Unit, homeIntroTitleSize: Float, onHomeIntroTitleSize: (Float) -> Unit, homeIntroDescriptionSize: Float, onHomeIntroDescriptionSize: (Float) -> Unit, homeTopSpacing: Float, onHomeTopSpacing: (Float) -> Unit, backgroundOpacity: Float, onBackgroundOpacity: (Float) -> Unit, cardBorderWidth: Float, onCardBorderWidth: (Float) -> Unit, currencyCardHeight: Float, onCurrencyCardHeight: (Float) -> Unit, onLogin: (String, String) -> Unit, onForgotPassword: (String) -> Unit, rechargeDollarRate: Double, onRechargeDollarRate: (Double) -> Unit, orderWhatsapp: String, onOrderWhatsapp: (String) -> Unit, orderMessage: String, onOrderMessage: (String) -> Unit, showOrderButton: Boolean, onShowOrderButton: (Boolean) -> Unit, onLogout: () -> Unit, tickerDuration: Float, onTickerDuration: (Float) -> Unit, tickerHeight: Float, onTickerHeight: (Float) -> Unit, tickerTopSpacing: Float, onTickerTopSpacing: (Float) -> Unit, tickerSeparator: String, onTickerSeparator: (String) -> Unit, tickerFontSize: Float, onTickerFontSize: (Float) -> Unit, tickerDirection: String, onTickerDirection: (String) -> Unit, tickerCurrencies: Set<String>, tickerLayout: String, onTickerLayout: (String) -> Unit, onToggleCurrency: (String) -> Unit, onAddCurrency: (String) -> Unit, onPublish: () -> Unit, publishMessage: String, supportWhatsappNumber: String, onSupportWhatsappNumber: (String) -> Unit, supportButtonEnabled: Boolean, onSupportButtonEnabled: (Boolean) -> Unit, supportButtonPosition: String, onSupportButtonPosition: (String) -> Unit, supportButtonSize: Float, onSupportButtonSize: (Float) -> Unit, supportButtonGap: Float, onSupportButtonGap: (Float) -> Unit, supportButtonLabel: String, onSupportButtonLabel: (String) -> Unit, supportButtonIconUrl: String, onSupportButtonIconUrl: (String) -> Unit, homePackages: List<HomePackage>, homePackageColumns: Int, onHomePackages: (List<HomePackage>) -> Unit, onHomePackageColumns: (Int) -> Unit, packageTitleFontSize: Float, onPackageTitleFontSize: (Float) -> Unit, packageDescriptionFontSize: Float, onPackageDescriptionFontSize: (Float) -> Unit, rectangleHeight: Float, onRectangleHeight: (Float) -> Unit, rectangleImageSize: Float, onRectangleImageSize: (Float) -> Unit, rectangleTitleFontSize: Float, onRectangleTitleFontSize: (Float) -> Unit, rectangleDescriptionFontSize: Float, onRectangleDescriptionFontSize: (Float) -> Unit, rectangleShowImage: Boolean, onRectangleShowImage: (Boolean) -> Unit, rectangleTitleAlign: String, onRectangleTitleAlign: (String) -> Unit, rectangleDescriptionAlign: String, onRectangleDescriptionAlign: (String) -> Unit, rectangleClickable: Boolean, onRectangleClickable: (Boolean) -> Unit, onAddAdmin: (String, String) -> Unit, bottomBarHeight: Float = 78f, onBottomBarHeight: (Float) -> Unit = {}, bottomBarIconSize: Float = 24f, onBottomBarIconSize: (Float) -> Unit = {}, bottomBarLabelSize: Float = 11f, onBottomBarLabelSize: (Float) -> Unit = {}, bottomBarItemSpacing: Float = 0f, onBottomBarItemSpacing: (Float) -> Unit = {}, bottomBarShowLabels: Boolean = true, onBottomBarShowLabels: (Boolean) -> Unit = {}, bottomBarAutoHideEnabled: Boolean = false, onBottomBarAutoHideEnabled: (Boolean) -> Unit = {}, applications: List<AppCatalogItem> = emptyList(), onApplications: (List<AppCatalogItem>) -> Unit = {}, books: List<BookCatalogItem> = emptyList(), onBooks: (List<BookCatalogItem>) -> Unit = {}, promoOffers: List<PromoOffer> = emptyList(), onPromoOffers: (List<PromoOffer>) -> Unit = {}, onSendNotification: (String, String, String, String, String) -> Unit = { _, _, _, _, _ -> }, updateVersionCode: Int = BuildConfig.VERSION_CODE, onUpdateVersionCode: (Int) -> Unit = {}, updateVersionName: String = BuildConfig.VERSION_NAME, onUpdateVersionName: (String) -> Unit = {}, forceUpdate: Boolean = false, onForceUpdate: (Boolean) -> Unit = {}, updateReleaseNotes: String = "", onUpdateReleaseNotes: (String) -> Unit = {}) {
    if (!isAdmin) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            var user by rememberSaveable { mutableStateOf("") }
            var pass by rememberSaveable { mutableStateOf("") }
            var adminMessage by rememberSaveable { mutableStateOf("") }
            Text("دخول المدير", color = DeepGreen, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(user, { user = it.trim() }, label = { Text("البريد الإلكتروني للمدير") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(pass, { pass = it }, label = { Text("كلمة المرور") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), singleLine = true)
            GoldButton("تسجيل الدخول الآمن", { if (user.isNotBlank() && pass.isNotBlank()) onLogin(user, pass) })
            Text("نسيت كلمة المرور؟ إرسال رابط استعادة", color = Gold, modifier = Modifier.fillMaxWidth().clickable { if (user.isNotBlank()) onForgotPassword(user.trim()) else adminMessage = "اكتب البريد الإلكتروني أولاً" }.padding(8.dp))
            Text(adminMessage.ifBlank { publishMessage }, color = MutedText, fontSize = 12.sp)
            Text("الدخول محمي عبر Supabase Auth، ولا تُحفظ كلمة المرور داخل التطبيق.", color = MutedText, fontSize = 11.sp)
        }
        return
    }

    var section by rememberSaveable { mutableStateOf("الرئيسية") }
    BackHandler(enabled = isAdmin && section != "الرئيسية") {
        section = when (section) {
            "إدارة الباقات", "إدارة الإضافات" -> "الإضافات والباقات"
            "الهوية والمقدمة", "الخلفية والمظهر", "شريط أسعار العملات", "الشريط السفلي" -> "إعدادات شكل التطبيق"
            else -> "الرئيسية"
        }
    }
    var newAdminEmail by rememberSaveable { mutableStateOf("") }
    var newAdminPassword by rememberSaveable { mutableStateOf("") }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (section == "الرئيسية") {
            Text("لوحة الإدارة", color = DeepGreen, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text("اختر القسم الذي تريد إدارته. كل قسم يفتح بصفحة مستقلة لتسهيل العمل.", color = MutedText, fontSize = 12.sp)
            AdminNavigationCard("الإضافات والباقات", "إدارة الباقات والإضافات والأجهزة والكتب", "apps") { section = "الإضافات والباقات" }
            AdminNavigationCard("إعدادات شكل التطبيق", "الهوية والخلفية وشريط العملات والشريط السفلي", "palette") { section = "إعدادات شكل التطبيق" }
            AdminNavigationCard("العروض", "إضافة عروض منبثقة بصور ونصوص وأزرار طلب", "campaign") { section = "العروض" }
            AdminNavigationCard("الإشعارات", "إرسال تنبيه للزبائن مع صورة وفتح القسم المرتبط", "campaign") { section = "الإشعارات" }
            AdminNavigationCard("تحديث التطبيق", "تحديد الإصدار الجديد وفرض التحديث عند الحاجة", "system_update") { section = "تحديث التطبيق" }
            AdminNavigationCard("الدعم الفني", "رقم واتساب الدعم والتحكم بالزر العائم ومكانه", "message") { section = "الدعم الفني" }
            AdminNavigationCard("معلومات الطلب", "سعر دولار الشحن ورقم واتساب ورسالة الطلب", "message") { section = "معلومات الطلب" }
            AdminNavigationCard("إدارة المديرين", "إضافة حساب مدير جديد", "admin") { section = "إدارة المديرين" }
            AdminNavigationCard("النشر", "حفظ الإعدادات ونشرها على جميع الأجهزة", "cloud_upload") { section = "النشر" }
            GoldButton("تسجيل الخروج", onLogout)
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(section, color = DeepGreen, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Button(onClick = onPublish, modifier = Modifier.wrapContentWidth(), colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Black)) { Text("حفظ ونشر التعديلات", fontWeight = FontWeight.Bold) }
            }
            if (publishMessage.isNotBlank()) Text(publishMessage, color = MutedText, fontSize = 11.sp)

            when (section) {
                "الإضافات والباقات" -> {
                    AdminNavigationCard("إدارة الباقات", "إضافة وتعديل ونسخ وترتيب الباقات والبطاقات", "layers") { section = "إدارة الباقات" }
                    AdminNavigationCard("إدارة الإضافات", "إدارة الأجهزة والإكسسوارات والتطبيقات والكتب", "apps") { section = "إدارة الإضافات" }
                }
                "إعدادات شكل التطبيق" -> {
                    AdminNavigationCard("الهوية والمقدمة", "صورة شاشة البداية ومحتوى الرئيسية", "badge") { section = "الهوية والمقدمة" }
                    AdminNavigationCard("الخلفية والمظهر", "الخلفية والإطارات وأحجام البطاقات", "palette") { section = "الخلفية والمظهر" }
                    AdminNavigationCard("شريط أسعار العملات", "المسافة والارتفاع والحركة والفاصل والعملات", "trending_up") { section = "شريط أسعار العملات" }
                    AdminNavigationCard("الشريط السفلي", "التحكم بارتفاع الشريط والأيقونات والأسماء والمسافات", "settings") { section = "الشريط السفلي" }
                }
                "تحديث التطبيق" -> AdminSection("تحديث التطبيق", "إدارة تحديثات التطبيق الاختيارية والإجبارية", true) {
                    OutlinedTextField(updateVersionCode.toString(), { it.toIntOrNull()?.let(onUpdateVersionCode) }, label = { Text("رقم الإصدار (Version Code)") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(updateVersionName, onUpdateVersionName, label = { Text("اسم الإصدار") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(updateReleaseNotes, onUpdateReleaseNotes, label = { Text("ملاحظات التحديث للزبائن") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("فرض التحديث (لن يستطيع الزبون المتابعة قبل التحديث)", modifier = Modifier.weight(1f), color = Cream)
                        Switch(forceUpdate, onForceUpdate)
                    }
                    Text("رابط ملف APK يُؤخذ من GitHub Releases تلقائياً. انشر إعدادات التحديث بعد نشر النسخة الجديدة والتأكد من وجود ملفها.", color = MutedText, fontSize = 11.sp)
                    Text("الإصدار المثبت حالياً: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", color = MutedText, fontSize = 11.sp)
                }
                "الدعم الفني" -> AdminSection("الدعم الفني", "رقم واتساب الدعم والتحكم بالزر العائم", true) {
                    OutlinedTextField(supportWhatsappNumber, onSupportWhatsappNumber, label = { Text("رقم واتساب الدعم مع رمز الدولة") }, placeholder = { Text("مثال: 9639XXXXXXXX") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
                    Divider(color = MutedText.copy(alpha = 0.25f))
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("إظهار زر الدعم للزبائن", modifier = Modifier.weight(1f), color = Cream); Switch(supportButtonEnabled, onSupportButtonEnabled) }
                    Text("مكان الزر", color = DeepGreen, fontWeight = FontWeight.Bold)
                    listOf("أسفل اليمين", "أسفل اليسار", "أعلى اليمين", "أعلى اليسار").forEach { pos -> FilterChip(selected = supportButtonPosition == pos, onClick = { onSupportButtonPosition(pos) }, label = { Text(pos) }) }
                    Text("حجم الزر: ${supportButtonSize.toInt()} dp", color = Cream)
                    Slider(value = supportButtonSize, onValueChange = onSupportButtonSize, valueRange = 40f..90f)
                    Text("المسافة بين الزر والشريط السفلي: ${supportButtonGap.toInt()} dp", color = Cream)
                    Slider(value = supportButtonGap, onValueChange = onSupportButtonGap, valueRange = 8f..80f)
                    OutlinedTextField(supportButtonLabel, onSupportButtonLabel, label = { Text("النص داخل الزر") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(supportButtonIconUrl, onSupportButtonIconUrl, label = { Text("رابط صورة الزر HTTPS (اختياري)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Text("إذا تركت رابط الصورة فارغاً سيظهر النص داخل الزر. المسافة عن الشريط السفلي تُحسب تلقائياً مع ارتفاعه، ويمكنك زيادتها من هنا.", color = MutedText, fontSize = 11.sp)
                    Text("انشر التعديلات ليتم تطبيقها على أجهزة الزبائن.", color = MutedText, fontSize = 11.sp)
                }
                "العروض" -> AdminSection("العروض", "إدارة النوافذ الترويجية التي تظهر بعد شاشة البداية", true) {
                    var editPromoId by rememberSaveable { mutableStateOf("") }
                    var promoTitle by rememberSaveable { mutableStateOf("") }
                    var promoText by rememberSaveable { mutableStateOf("") }
                    var promoImage by rememberSaveable { mutableStateOf("") }
                    var promoEnabled by rememberSaveable { mutableStateOf(true) }
                    var promoShowImage by rememberSaveable { mutableStateOf(true) }
                    var promoShowOrder by rememberSaveable { mutableStateOf(true) }
                    var promoShape by rememberSaveable { mutableStateOf("مربعة") }
                    var promoImageWidth by rememberSaveable { mutableFloatStateOf(240f) }
                    var promoImageHeight by rememberSaveable { mutableFloatStateOf(180f) }
                    var promoWindowWidth by rememberSaveable { mutableFloatStateOf(320f) }
                    var promoWindowHeight by rememberSaveable { mutableFloatStateOf(460f) }
                    var promoCrop by rememberSaveable { mutableStateOf(false) }
                    var promoToDelete by remember { mutableStateOf<PromoOffer?>(null) }
                    Text("العرض الحالي يظهر تلقائياً بعد شاشة البداية. فعّل عرضاً واحداً فقط ليظهر للزبائن.", color = MutedText, fontSize = 12.sp)
                    OutlinedTextField(promoTitle, { promoTitle = it.take(100) }, label = { Text("عنوان العرض") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(promoText, { promoText = it.take(1000) }, label = { Text("تفاصيل العرض أو الكتابة") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("إظهار صورة العرض", Modifier.weight(1f), color = Cream); Switch(promoShowImage, { promoShowImage = it }) }
                    if (promoShowImage) {
                        OutlinedTextField(promoImage, { promoImage = it.trim().take(2048) }, label = { Text("رابط صورة العرض HTTPS") }, modifier = Modifier.fillMaxWidth())
                        Text("شكل الصورة", color = Cream, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("مربعة","عرضية","طولية","مستطيلة").forEach { shape -> FilterChip(selected = promoShape == shape, onClick = { promoShape = shape; when (shape) { "مربعة" -> { promoImageWidth = 220f; promoImageHeight = 220f }; "عرضية" -> { promoImageWidth = 300f; promoImageHeight = 160f }; "طولية" -> { promoImageWidth = 180f; promoImageHeight = 280f }; else -> { promoImageWidth = 280f; promoImageHeight = 190f } } }, label = { Text(shape) }) } }
                        Text("عرض الصورة: ${promoImageWidth.toInt()} dp", color = Cream)
                        Slider(value = promoImageWidth, onValueChange = { promoImageWidth = it }, valueRange = 80f..340f)
                        Text("ارتفاع الصورة: ${promoImageHeight.toInt()} dp", color = Cream)
                        Slider(value = promoImageHeight, onValueChange = { promoImageHeight = it }, valueRange = 80f..360f)
                        Row(verticalAlignment = Alignment.CenterVertically) { Text("ملء الصورة مع القص (إيقاف = عرض كاملة)", Modifier.weight(1f), color = Cream); Switch(promoCrop, { promoCrop = it }) }
                    }
                    Text("عرض نافذة العرض: ${promoWindowWidth.toInt()} dp", color = Cream)
                    Slider(value = promoWindowWidth, onValueChange = { promoWindowWidth = it }, valueRange = 260f..380f)
                    Text("ارتفاع نافذة العرض: ${promoWindowHeight.toInt()} dp", color = Cream)
                    Slider(value = promoWindowHeight, onValueChange = { promoWindowHeight = it }, valueRange = 300f..650f)
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("إظهار زر اطلب الآن", Modifier.weight(1f), color = Cream); Switch(promoShowOrder, { promoShowOrder = it }) }
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("تفعيل هذا العرض", Modifier.weight(1f), color = Cream); Switch(promoEnabled, { promoEnabled = it }) }
                    Text("معاينة العرض قبل النشر", color = DeepGreen, fontWeight = FontWeight.Bold)
                    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { Text("×", color = DeepGreen, fontSize = 24.sp) }
                            if (promoTitle.isNotBlank()) Text(promoTitle, color = DeepGreen, fontWeight = FontWeight.Bold, fontSize = 18.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            if (promoShowImage && promoImage.startsWith("https://")) AsyncImage(model = promoImage, contentDescription = "معاينة صورة العرض", modifier = Modifier.width(promoImageWidth.coerceIn(80f, 340f).dp).height(promoImageHeight.coerceIn(80f, 360f).dp), contentScale = if (promoCrop) ContentScale.Crop else ContentScale.Fit)
                            if (promoText.isNotBlank()) Text(promoText, color = DeepGreen, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            if (promoShowOrder) Text("اطلب الآن", color = DeepGreen, fontWeight = FontWeight.Bold, modifier = Modifier.padding(8.dp))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GoldButton(if (editPromoId.isBlank()) "إضافة العرض" else "حفظ التعديل") {
                            if (promoTitle.isNotBlank() || promoText.isNotBlank() || promoImage.startsWith("https://")) {
                                val offer = PromoOffer(editPromoId.ifBlank { UUID.randomUUID().toString() }, promoTitle.trim(), promoText.trim(), promoImage.trim(), promoEnabled, promoShowImage, promoShowOrder, promoShape, promoImageWidth, promoImageHeight, promoWindowWidth, promoWindowHeight, promoCrop)
                                val next = if (editPromoId.isBlank()) promoOffers.map { it.copy(enabled = false) } + offer else promoOffers.map { if (it.id == editPromoId) offer else if (offer.enabled) it.copy(enabled = false) else it }
                                onPromoOffers(next)
                                editPromoId = ""; promoTitle = ""; promoText = ""; promoImage = ""; promoEnabled = true; promoShowImage = true; promoShowOrder = true; promoShape = "مربعة"; promoImageWidth = 240f; promoImageHeight = 180f; promoWindowWidth = 320f; promoWindowHeight = 460f; promoCrop = false
                            }
                        }
                        OutlinedButton(onClick = { editPromoId = ""; promoTitle = ""; promoText = ""; promoImage = ""; promoEnabled = true; promoShowImage = true; promoShowOrder = true; promoShape = "مربعة"; promoImageWidth = 240f; promoImageHeight = 180f; promoWindowWidth = 320f; promoWindowHeight = 460f; promoCrop = false }) { Text("عرض جديد") }
                    }
                    promoOffers.forEach { offer ->
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F7F2))) {
                            Column(Modifier.fillMaxWidth().padding(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) { Text(offer.title.ifBlank { "عرض بدون عنوان" }, color = DeepGreen, fontWeight = FontWeight.Bold); Text(if (offer.enabled) "مفعّل" else "متوقف", color = MutedText, fontSize = 11.sp) }
                                    Switch(checked = offer.enabled, onCheckedChange = { checked -> onPromoOffers(promoOffers.map { it.copy(enabled = it.id == offer.id && checked) }) })
                                }
                                Row {
                                    TextButton(onClick = { editPromoId = offer.id; promoTitle = offer.title; promoText = offer.text; promoImage = offer.imageUrl; promoEnabled = offer.enabled; promoShowImage = offer.showImage; promoShowOrder = offer.showOrderButton; promoShape = offer.imageShape; promoImageWidth = offer.imageWidthDp; promoImageHeight = offer.imageHeightDp; promoWindowWidth = offer.windowWidthDp; promoWindowHeight = offer.windowHeightDp; promoCrop = offer.cropImage }) { Text("تعديل") }
                                    TextButton(onClick = { promoToDelete = offer }) { Text("حذف", color = Color(0xFFB3261E)) }
                                }
                            }
                        }
                    }
                    if (promoOffers.isEmpty()) Text("ما في عروض مضافة حالياً.", color = MutedText)
                    promoToDelete?.let { target -> AlertDialog(onDismissRequest = { promoToDelete = null }, title = { Text("حذف العرض؟") }, text = { Text(target.title) }, confirmButton = { TextButton(onClick = { onPromoOffers(promoOffers.filterNot { it.id == target.id }); promoToDelete = null }) { Text("حذف") } }, dismissButton = { TextButton(onClick = { promoToDelete = null }) { Text("إلغاء") } }) }
                }

                "الإشعارات" -> AdminSection("الإشعارات", "إرسال إشعار إلى أجهزة الزبائن المسجلة في التطبيق", true) {
                    var notificationTitle by rememberSaveable { mutableStateOf("") }
                    var notificationBody by rememberSaveable { mutableStateOf("") }
                    var notificationImage by rememberSaveable { mutableStateOf("") }
                    var notificationCategory by rememberSaveable { mutableStateOf("general") }
                    var notificationTarget by rememberSaveable { mutableStateOf("home") }
                    Text("نوع الإشعار", color = Cream, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = notificationCategory == "general", onClick = { notificationCategory = "general" }, label = { Text("عام") })
                        FilterChip(selected = notificationCategory == "offer", onClick = { notificationCategory = "offer" }, label = { Text("عرض جديد") })
                        FilterChip(selected = notificationCategory == "package", onClick = { notificationCategory = "package" }, label = { Text("باقة أو إضافة") })
                    }
                    OutlinedTextField(notificationTitle, { notificationTitle = it.take(80) }, label = { Text("عنوان الإشعار") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(notificationBody, { notificationBody = it.take(500) }, label = { Text("نص الإشعار") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                    OutlinedTextField(notificationImage, { notificationImage = it.trim().take(2048) }, label = { Text("رابط صورة HTTPS (اختياري)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Text("القسم الذي يفتح عند الضغط على الإشعار", color = Cream, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = notificationTarget == "home", onClick = { notificationTarget = "home" }, label = { Text("الرئيسية") })
                        FilterChip(selected = notificationTarget == "packages", onClick = { notificationTarget = "packages" }, label = { Text("الباقات") })
                        FilterChip(selected = notificationTarget == "exchange", onClick = { notificationTarget = "exchange" }, label = { Text("العملات") })
                    }
                    Text("سيصل الإشعار لكل جهاز زبون سجّل استقبال الإشعارات. المدير لا يستقبل هذا النوع.", color = MutedText, fontSize = 11.sp)
                    GoldButton("إرسال الإشعار للزبائن") {
                        if (notificationTitle.isNotBlank() && notificationBody.isNotBlank() &&
                            (notificationImage.isBlank() || notificationImage.startsWith("https://"))
                        ) {
                            onSendNotification(notificationTitle.trim(), notificationBody.trim(), notificationImage.trim(), notificationCategory, notificationTarget)
                        }
                    }
                }

                "الشريط السفلي" -> AdminSection("الشريط السفلي", "تحكم مستقل بشكل شريط التنقل أسفل التطبيق", true) {
                    Text("ارتفاع الشريط: ${bottomBarHeight.toInt()} dp", color = Cream)
                    Slider(value = bottomBarHeight, onValueChange = onBottomBarHeight, valueRange = 64f..110f)
                    Text("حجم الأيقونات: ${bottomBarIconSize.toInt()} dp", color = Cream)
                    Slider(value = bottomBarIconSize, onValueChange = onBottomBarIconSize, valueRange = 16f..34f)
                    Text("حجم أسماء الأقسام: ${bottomBarLabelSize.toInt()} sp", color = Cream)
                    Slider(value = bottomBarLabelSize, onValueChange = onBottomBarLabelSize, valueRange = 8f..16f)
                    Text("المسافة الجانبية بين أزرار الشريط: ${bottomBarItemSpacing.toInt()} dp", color = Cream)
                    Slider(value = bottomBarItemSpacing, onValueChange = onBottomBarItemSpacing, valueRange = 0f..10f)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("إظهار أسماء الأقسام", modifier = Modifier.weight(1f), color = Cream)
                        Switch(checked = bottomBarShowLabels, onCheckedChange = onBottomBarShowLabels)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("إخفاء الشريط السفلي تلقائياً", color = Cream)
                            Text("يختفي عند التمرير للأسفل ويظهر عند التمرير للأعلى", color = MutedText, fontSize = 11.sp)
                        }
                        Switch(checked = bottomBarAutoHideEnabled, onCheckedChange = onBottomBarAutoHideEnabled)
                    }
                    Text("انشر التعديلات من صفحة النشر لتصل إلى جميع الأجهزة.", color = MutedText, fontSize = 11.sp)
                }
                "معلومات الطلب" -> AdminSection("معلومات الطلب", "إعدادات موحدة لجميع بطاقات الشحن والطلبات", true) {
                    OutlinedTextField(rechargeDollarRate.toString(), { onRechargeDollarRate(it.toDoubleOrNull() ?: rechargeDollarRate) }, label = { Text("سعر دولار شحن التطبيقات بالليرة السورية") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    Text("هذا السعر يتضمن ربحك، ولا تضاف عليه أي عمولة أخرى.", color = MutedText, fontSize = 11.sp)
                    OutlinedTextField(orderWhatsapp, onOrderWhatsapp, label = { Text("رقم واتساب مع رمز الدولة، بدون +") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(orderMessage, onOrderMessage, label = { Text("رسالة إضافية اختيارية للطلب") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                }
                "إدارة الإضافات" -> AdminSection("إدارة الإضافات", "أضف العناصر مرة واحدة ثم اختر عدة عناصر منها داخل الباقات", true) {
                    var catalogType by rememberSaveable { mutableStateOf("application") }
                    var editId by rememberSaveable { mutableStateOf("") }
                    var appTitle by rememberSaveable { mutableStateOf("") }
                    var appDescription by rememberSaveable { mutableStateOf("") }
                    var appImage by rememberSaveable { mutableStateOf("") }
                    var appTarget by rememberSaveable { mutableStateOf("") }
                    var appType by rememberSaveable { mutableStateOf("normal") }
                    var unitLabel by rememberSaveable { mutableStateOf("كونزة") }
                    var unitQuantity by rememberSaveable { mutableStateOf("1000") }
                    var usdRate by rememberSaveable { mutableStateOf("") }
                    var itemPriceUsd by rememberSaveable { mutableStateOf("") }
                    var itemShowPriceByDollarRate by rememberSaveable { mutableStateOf(true) }
                    var itemAspect by rememberSaveable { mutableStateOf("portrait") }
                    var itemRectHeight by rememberSaveable { mutableFloatStateOf(112f) }
                    var itemImageSize by rememberSaveable { mutableFloatStateOf(88f) }
                    var itemTitleSize by rememberSaveable { mutableFloatStateOf(17f) }
                    var itemDescriptionSize by rememberSaveable { mutableFloatStateOf(12f) }
                    var itemShowImage by rememberSaveable { mutableStateOf(true) }
                    var itemTitleAlign by rememberSaveable { mutableStateOf("وسط") }
                    var itemDescriptionAlign by rememberSaveable { mutableStateOf("وسط") }
                    var itemPriceAlign by rememberSaveable { mutableStateOf("وسط") }
                    var itemOrderPosition by rememberSaveable { mutableStateOf("bottom") }
                    var itemShowOrderButton by rememberSaveable { mutableStateOf(true) }
                    var itemCardClickable by rememberSaveable { mutableStateOf(true) }
                    var appToDelete by remember { mutableStateOf<AppCatalogItem?>(null) }
                    var selectedCopyIds by rememberSaveable { mutableStateOf(setOf<String>()) }
                    var showCopyToCard by remember { mutableStateOf(false) }
                    var deviceSearchQuery by rememberSaveable { mutableStateOf("") }
                    var deviceSearchBusy by remember { mutableStateOf(false) }
                    var deviceSearchMessage by remember { mutableStateOf("") }
                    var deviceTechResults by remember { mutableStateOf(emptyList<DeviceCatalogSearchResult>()) }
                    var deviceImageResults by remember { mutableStateOf(emptyList<DeviceImageSearchResult>()) }
                    var deviceSpecsJson by rememberSaveable { mutableStateOf("") }
                    var deviceTechSlug by rememberSaveable { mutableStateOf("") }
                    val deviceSearchScope = rememberCoroutineScope()
                    val deviceSearchContext = androidx.compose.ui.platform.LocalContext.current
                    val catalogTitle = when (catalogType) { "device" -> "الجهاز"; "accessory" -> "الإكسسوار"; else -> "التطبيق" }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf("device" to "الأجهزة", "accessory" to "الإكسسوارات", "application" to "التطبيقات", "books" to "الكتب").forEach { (type, label) ->
                            FilterChip(selected = catalogType == type, onClick = { catalogType = type; selectedCopyIds = emptySet(); showCopyToCard = false; deviceSpecsJson = ""; deviceTechSlug = ""; deviceSearchQuery = ""; deviceTechResults = emptyList(); deviceImageResults = emptyList(); deviceSearchMessage = ""; editId = ""; appTitle = ""; appDescription = ""; appImage = ""; appTarget = ""; appType = "normal"; unitLabel = "كونزة"; unitQuantity = "1000"; usdRate = ""; itemPriceUsd = ""; itemShowPriceByDollarRate = true; itemAspect = "portrait"; itemRectHeight = 112f; itemImageSize = 88f; itemTitleSize = 17f; itemDescriptionSize = 12f; itemShowImage = true; itemTitleAlign = "وسط"; itemDescriptionAlign = "وسط"; itemPriceAlign = "وسط"; itemOrderPosition = "bottom"; itemShowOrderButton = true; itemCardClickable = true }, label = { Text(label, fontSize = 11.sp) })
                        }
                    }
                    if (catalogType == "books") {
                        BookCatalogAdminSection(books, onBooks, adminAccessToken, homePackages, onHomePackages, onPublish)
                    } else {
                        if (catalogType == "device") {
                            Text("ابحث عن الهاتف لجلب مواصفاته وصورته تلقائياً", color = DeepGreen, fontWeight = FontWeight.Bold)
                            OutlinedTextField(deviceSearchQuery, { deviceSearchQuery = it }, label = { Text("اسم الهاتف أو الموديل") }, placeholder = { Text("مثال: Samsung Galaxy A56") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            Button(enabled = !deviceSearchBusy && deviceSearchQuery.trim().length >= 2, onClick = {
                                deviceSearchScope.launch {
                                    deviceSearchBusy = true
                                    deviceSearchMessage = "جاري البحث عن المواصفات والصور..."
                                    deviceTechResults = emptyList(); deviceImageResults = emptyList()
                                    try {
                                        deviceTechResults = withContext(Dispatchers.IO) { RemoteAdmin.searchTechDevices(deviceSearchContext, deviceSearchQuery) }
                                        deviceSearchMessage = if (deviceTechResults.isEmpty()) "لم نجد موديلات مطابقة في TechAPI." else "اختر الموديل الصحيح من النتائج."
                                    } catch (e: Exception) { deviceSearchMessage = e.message ?: "تعذر البحث في TechAPI" }
                                    try {
                                        deviceImageResults = withContext(Dispatchers.IO) { RemoteAdmin.searchMobileDeviceImages(deviceSearchContext, deviceSearchQuery, adminAccessToken.orEmpty()) }
                                        if (deviceImageResults.isEmpty()) deviceSearchMessage += "\nلم تُرجع خدمة الصور صورة قابلة للعرض."
                                    } catch (e: Exception) { deviceSearchMessage += "\nالصور: " + (e.message ?: "تعذر البحث") }
                                    deviceSearchBusy = false
                                }
                            }) { Text(if (deviceSearchBusy) "جاري البحث..." else "بحث تلقائي") }
                            if (deviceSearchMessage.isNotBlank()) Text(deviceSearchMessage, color = MutedText, fontSize = 11.sp)
                            deviceTechResults.forEach { result ->
                                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F7F2)), modifier = Modifier.fillMaxWidth().clickable {
                                    deviceSearchScope.launch {
                                        deviceSearchBusy = true
                                        deviceSearchMessage = "جاري جلب مواصفات الموديل..."
                                        try {
                                            val detail = withContext(Dispatchers.IO) { RemoteAdmin.fetchTechDeviceDetail(result.slug) }
                                            appTitle = detail.name
                                            appDescription = detail.brand
                                            deviceSpecsJson = detail.detailJson
                                            deviceTechSlug = detail.slug
                                            val detailObject = JSONObject(detail.detailJson)
                                            val fallbackImage = detailObject.optString("image_url").ifBlank { detailObject.optJSONArray("images")?.optString(0).orEmpty() }
                                            if (appImage.isBlank() && fallbackImage.startsWith("https://")) appImage = fallbackImage
                                            deviceSearchMessage = if (appImage.isNotBlank()) "تم جلب المواصفات والصورة ✓ يمكنك تغيير الصورة قبل الحفظ." else "تم جلب المواصفات ✓ اختر صورة الجهاز ثم احفظ."
                                        } catch (e: Exception) { deviceSearchMessage = e.message ?: "تعذر جلب مواصفات الجهاز" }
                                        deviceSearchBusy = false
                                    }
                                }) {
                                    Column(Modifier.fillMaxWidth().padding(10.dp)) { Text(result.name, color = DeepGreen, fontWeight = FontWeight.Bold); Text(result.brand, color = MutedText, fontSize = 11.sp); Text("المصدر: TechAPI — اضغط للاختيار", color = Color(0xFF9A742B), fontSize = 10.sp) }
                                }
                            }
                            if (deviceImageResults.isNotEmpty()) {
                                Text("صور الجهاز من MobileAPI — اختر الصورة المناسبة")
                                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    deviceImageResults.forEach { image ->
                                        Column(Modifier.width(112.dp).clickable { appImage = image.imageUrl }.padding(4.dp)) {
                                            AsyncImage(model = image.imageUrl, contentDescription = image.name, modifier = Modifier.fillMaxWidth().height(105.dp), contentScale = ContentScale.Fit)
                                            Text(image.name, color = DeepGreen, fontSize = 10.sp, maxLines = 2)
                                            if (appImage == image.imageUrl) Text("تم الاختيار ✓", color = Color(0xFF16834A), fontSize = 10.sp)
                                        }
                                    }
                                }
                            }
                            if (appImage.isNotBlank()) {
                                Text("معاينة الصورة المختارة", color = DeepGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                AsyncImage(model = appImage, contentDescription = appTitle, modifier = Modifier.fillMaxWidth().height(170.dp), contentScale = ContentScale.Fit)
                            }
                            if (deviceSpecsJson.isNotBlank()) Text("تم جلب المواصفات ✓ — يمكنك تعديل الاسم والوصف والصورة قبل الحفظ.", color = Color(0xFF16834A), fontSize = 11.sp)
                        }
                        OutlinedTextField(appTitle, { appTitle = it }, label = { Text("اسم $catalogTitle") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(appDescription, { appDescription = it }, label = { Text("وصف اختياري") }, modifier = Modifier.fillMaxWidth())
                        if (catalogType == "device" && appImage.startsWith("data:image/")) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("تم اختيار صورة من MobileAPI", color = Color(0xFF16834A), modifier = Modifier.weight(1f), fontSize = 11.sp)
                                TextButton(onClick = { appImage = "" }) { Text("تغيير الصورة") }
                            }
                        } else {
                            OutlinedTextField(appImage, { appImage = it }, label = { Text("رابط صورة $catalogTitle HTTPS") }, modifier = Modifier.fillMaxWidth())
                        }
                        OutlinedTextField(appTarget, { appTarget = it }, label = { Text(if (catalogType == "device" || catalogType == "accessory") "رابط تفاصيل أو صفحة المنتج (اختياري)" else "رابط التطبيق أو التحميل") }, modifier = Modifier.fillMaxWidth())
                        Text("سعر الإضافة بالدولار (اختياري)")
                        OutlinedTextField(itemPriceUsd, { itemPriceUsd = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } }, label = { Text("السعر بالدولار") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Row(verticalAlignment = Alignment.CenterVertically) { Text("عرض السعر حسب سعر الدولار المعتمد", modifier = Modifier.weight(1f)); Switch(checked = itemShowPriceByDollarRate, onCheckedChange = { itemShowPriceByDollarRate = it }) }
                        Text(if (itemShowPriceByDollarRate) "سيظهر السعر بالدولار وتحته بالليرة حسب سعر دولار الشحن المعتمد." else "سيظهر السعر الأساسي فقط بدون تحويل حسب سعر الدولار.")
                        Row(verticalAlignment = Alignment.CenterVertically) { Text("فتح الإضافة عند الضغط", modifier = Modifier.weight(1f)); Switch(checked = itemCardClickable, onCheckedChange = { itemCardClickable = it }) }
                        Row(verticalAlignment = Alignment.CenterVertically) { Text("إظهار زر اطلب الآن", modifier = Modifier.weight(1f)); Switch(checked = itemShowOrderButton, onCheckedChange = { itemShowOrderButton = it }) }
                        Text("شكل بطاقة الإضافة")
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf("portrait" to "عمودية", "square" to "مربعة", "landscape" to "أفقية", "rectangle" to "مستطيلة").forEach { (shape, label) ->
                                FilterChip(selected = itemAspect == shape, onClick = { itemAspect = shape }, label = { Text(label, fontSize = 10.sp) })
                            }
                        }
                        if (itemAspect == "rectangle") {
                            PackageSettingDropdown("مكان زر اطلب الآن", itemOrderPosition, listOf("bottom" to "أسفل", "right" to "داخل يمين", "left" to "داخل يسار")) { itemOrderPosition = it }
                            Text("ارتفاع البطاقة: ${itemRectHeight.toInt()} dp")
                            Slider(value = itemRectHeight, onValueChange = { itemRectHeight = it }, valueRange = 60f..300f)
                            Text("حجم الصورة: ${itemImageSize.toInt()} dp")
                            Slider(value = itemImageSize, onValueChange = { itemImageSize = it }, valueRange = 40f..180f)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("إظهار الصورة", modifier = Modifier.weight(1f))
                                Switch(checked = itemShowImage, onCheckedChange = { itemShowImage = it })
                            }
                            Text("حجم اسم الإضافة: ${itemTitleSize.toInt()} sp")
                            Slider(value = itemTitleSize, onValueChange = { itemTitleSize = it }, valueRange = 10f..28f)
                            Text("حجم الوصف: ${itemDescriptionSize.toInt()} sp")
                            Slider(value = itemDescriptionSize, onValueChange = { itemDescriptionSize = it }, valueRange = 8f..22f)
                            PackageSettingDropdown("مكان اسم الإضافة", itemTitleAlign, listOf("يمين", "وسط", "يسار").map { it to it }) { itemTitleAlign = it }
                            PackageSettingDropdown("مكان الوصف", itemDescriptionAlign, listOf("يمين", "وسط", "يسار").map { it to it }) { itemDescriptionAlign = it }
                            PackageSettingDropdown("مكان السعر", itemPriceAlign, listOf("يمين", "وسط", "يسار").map { it to it }) { itemPriceAlign = it }
                        }
                        if (catalogType == "application") {
                            Text("نوع البطاقة")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(selected = appType == "normal", onClick = { appType = "normal" }, label = { Text("بطاقة عادية") })
                                FilterChip(selected = appType == "recharge", onClick = { appType = "recharge" }, label = { Text("بطاقة شحن ذكية") })
                            }
                            if (appType == "recharge") {
                                OutlinedTextField(unitLabel, { unitLabel = it }, label = { Text("اسم وحدة الشحن") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(unitQuantity, { unitQuantity = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("كمية الوحدة") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(usdRate, { usdRate = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("سعر الكمية بالدولار") }, modifier = Modifier.fillMaxWidth())
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GoldButton(if (editId.isBlank()) "حفظ ونشر $catalogTitle" else "حفظ ونشر التعديل") {
                                val qty = unitQuantity.toDoubleOrNull()
                                val rate = usdRate.toDoubleOrNull()
                                if (appTitle.isNotBlank() && (catalogType != "application" || appType != "recharge" || (qty != null && qty > 0 && rate != null && rate > 0))) {
                                    val saveCatalogItem = {
                                        val item = AppCatalogItem(id = editId.ifBlank { UUID.randomUUID().toString() }, title = appTitle.trim(), description = appDescription.trim(), imageUrl = appImage.trim(), targetUrl = appTarget.trim(), cardType = if (catalogType == "application") appType else "normal", rechargeUnitLabel = unitLabel.trim().ifBlank { "وحدة" }, rechargeUnitQuantity = qty ?: 1000.0, rechargeUsdPerUnit = rate, catalogType = catalogType, aspect = itemAspect, priceUsd = itemPriceUsd.replace(',', '.').trim(), showPriceByDollarRate = itemShowPriceByDollarRate, rectangleHeight = itemRectHeight, rectangleImageSize = itemImageSize, rectangleTitleFontSize = itemTitleSize, rectangleDescriptionFontSize = itemDescriptionSize, rectangleShowImage = itemShowImage, rectangleTitleAlign = itemTitleAlign, rectangleDescriptionAlign = itemDescriptionAlign, rectanglePriceAlign = itemPriceAlign, rectangleOrderPosition = itemOrderPosition, showOrderButton = itemShowOrderButton, cardClickable = itemCardClickable, specificationsJson = if (catalogType == "device") deviceSpecsJson else "", techApiSlug = if (catalogType == "device") deviceTechSlug else "")
                                        onApplications(if (editId.isBlank()) applications + item else applications.map { if (it.id == editId) item else it })
                                        onPublish()
                                        editId = ""; appTitle = ""; appDescription = ""; appImage = ""; appTarget = ""; appType = "normal"; unitLabel = "كونزة"; unitQuantity = "1000"; usdRate = ""; itemPriceUsd = ""; itemAspect = "portrait"; itemRectHeight = 112f; itemImageSize = 88f; itemTitleSize = 17f; itemDescriptionSize = 12f; itemShowImage = true; itemTitleAlign = "وسط"; itemDescriptionAlign = "وسط"; itemPriceAlign = "وسط"; itemOrderPosition = "bottom"; itemShowOrderButton = true; itemCardClickable = true; deviceSpecsJson = ""; deviceTechSlug = ""; deviceSearchQuery = ""; deviceTechResults = emptyList(); deviceImageResults = emptyList(); deviceSearchMessage = ""
                                    }
                                    if (catalogType == "device" && appImage.startsWith("data:image/")) {
                                        deviceSearchScope.launch {
                                            deviceSearchBusy = true
                                            deviceSearchMessage = "جاري حفظ الصورة في التخزين السحابي..."
                                            try {
                                                appImage = withContext(Dispatchers.IO) { RemoteAdmin.uploadDeviceImage(appImage, deviceTechSlug.ifBlank { appTitle }, adminAccessToken.orEmpty()) }
                                                saveCatalogItem()
                                                deviceSearchMessage = "تم حفظ الجهاز وصورته بنجاح."
                                            } catch (e: Exception) {
                                                deviceSearchMessage = e.message ?: "تعذر رفع صورة الجهاز"
                                            }
                                            deviceSearchBusy = false
                                        }
                                    } else {
                                        saveCatalogItem()
                                    }
                                }
                            }
                            OutlinedButton(onClick = { editId = ""; appTitle = ""; appDescription = ""; appImage = ""; appTarget = ""; appType = "normal"; unitLabel = "كونزة"; unitQuantity = "1000"; usdRate = ""; itemPriceUsd = ""; itemAspect = "portrait"; itemRectHeight = 112f; itemImageSize = 88f; itemTitleSize = 17f; itemDescriptionSize = 12f; itemShowImage = true; itemTitleAlign = "وسط"; itemDescriptionAlign = "وسط"; itemPriceAlign = "وسط"; itemOrderPosition = "bottom"; itemShowOrderButton = true; itemCardClickable = true }) { Text("عنصر جديد") }
                        }
                        val catalogItems = applications.filter { it.catalogType == catalogType }
                        if (catalogItems.isNotEmpty()) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("حدد إضافات لنسخها إلى بطاقة", color = DeepGreen, modifier = Modifier.weight(1f), fontSize = 12.sp)
                                OutlinedButton(onClick = { if (selectedCopyIds.isNotEmpty()) showCopyToCard = true }, enabled = selectedCopyIds.isNotEmpty()) { Text("نسخ المحدد (${selectedCopyIds.size})") }
                            }
                        }
                        if (catalogItems.isEmpty()) Text("لم تتم إضافة عناصر بعد.", color = MutedText)
                        catalogItems.forEach { app ->
                            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F7F2))) {
                                Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = app.id in selectedCopyIds, onCheckedChange = { checked -> selectedCopyIds = if (checked) selectedCopyIds + app.id else selectedCopyIds - app.id })
                                    if (app.imageUrl.isNotBlank()) coil.compose.AsyncImage(model = app.imageUrl, contentDescription = app.title, modifier = Modifier.size(48.dp))
                                    Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                                        Text(app.title, color = DeepGreen, fontWeight = FontWeight.Bold)
                                        if (catalogType == "application") Text(if (app.cardType == "recharge") "بطاقة شحن ذكية" else "بطاقة عادية", color = Gold, fontSize = 11.sp)
                                        if (app.description.isNotBlank()) Text(app.description, color = MutedText, fontSize = 11.sp)
                                    }
                                    TextButton(onClick = { val duplicate = app.copy(id = UUID.randomUUID().toString(), title = app.title + " (نسخة)"); onApplications(applications + duplicate); onPublish(); editId = duplicate.id; appTitle = duplicate.title; appDescription = duplicate.description; appImage = duplicate.imageUrl; appTarget = duplicate.targetUrl; appType = duplicate.cardType; unitLabel = duplicate.rechargeUnitLabel; unitQuantity = duplicate.rechargeUnitQuantity.toString(); usdRate = duplicate.rechargeUsdPerUnit?.toString().orEmpty(); itemPriceUsd = duplicate.priceUsd; itemShowPriceByDollarRate = duplicate.showPriceByDollarRate; itemAspect = duplicate.aspect; itemRectHeight = duplicate.rectangleHeight; itemImageSize = duplicate.rectangleImageSize; itemTitleSize = duplicate.rectangleTitleFontSize; itemDescriptionSize = duplicate.rectangleDescriptionFontSize; itemShowImage = duplicate.rectangleShowImage; itemTitleAlign = duplicate.rectangleTitleAlign; itemDescriptionAlign = duplicate.rectangleDescriptionAlign; itemPriceAlign = duplicate.rectanglePriceAlign; itemOrderPosition = duplicate.rectangleOrderPosition; itemShowOrderButton = duplicate.showOrderButton; itemCardClickable = duplicate.cardClickable; deviceSpecsJson = duplicate.specificationsJson; deviceTechSlug = duplicate.techApiSlug }) { Text("نسخ") }
                                    TextButton(onClick = { editId = app.id; appTitle = app.title; appDescription = app.description; appImage = app.imageUrl; appTarget = app.targetUrl; appType = app.cardType; unitLabel = app.rechargeUnitLabel; unitQuantity = app.rechargeUnitQuantity.toString(); usdRate = app.rechargeUsdPerUnit?.toString().orEmpty(); itemPriceUsd = app.priceUsd; itemShowPriceByDollarRate = app.showPriceByDollarRate; itemAspect = app.aspect; itemRectHeight = app.rectangleHeight; itemImageSize = app.rectangleImageSize; itemTitleSize = app.rectangleTitleFontSize; itemDescriptionSize = app.rectangleDescriptionFontSize; itemShowImage = app.rectangleShowImage; itemTitleAlign = app.rectangleTitleAlign; itemDescriptionAlign = app.rectangleDescriptionAlign; itemPriceAlign = app.rectanglePriceAlign; itemOrderPosition = app.rectangleOrderPosition; itemShowOrderButton = app.showOrderButton; itemCardClickable = app.cardClickable; deviceSpecsJson = app.specificationsJson; deviceTechSlug = app.techApiSlug; deviceSearchQuery = app.title }) { Text("تعديل") }
                                    TextButton(onClick = { appToDelete = app }) { Text("حذف", color = Color(0xFFB3261E)) }
                                }
                            }
                        }
                        if (showCopyToCard) CatalogCopyToCardDialog(homePackages, selectedCopyIds.size, onDismiss = { showCopyToCard = false }, onConfirm = { targetId ->
                            val additions = catalogItems.filter { it.id in selectedCopyIds }.map { app ->
                                HomePackage(id = UUID.randomUUID().toString(), parentId = targetId, title = app.title, description = app.description, imageUrl = app.imageUrl, targetUrl = app.targetUrl, aspect = app.aspect, cardType = app.cardType, rechargeUnitLabel = app.rechargeUnitLabel, rechargeUnitQuantity = app.rechargeUnitQuantity, rechargeUsdPerUnit = app.rechargeUsdPerUnit, rectangleHeight = app.rectangleHeight, rectangleImageSize = app.rectangleImageSize, rectangleTitleFontSize = app.rectangleTitleFontSize, rectangleDescriptionFontSize = app.rectangleDescriptionFontSize, rectangleShowImage = app.rectangleShowImage, rectangleTitleAlign = app.rectangleTitleAlign, rectangleDescriptionAlign = app.rectangleDescriptionAlign, rectanglePriceAlign = app.rectanglePriceAlign, rectangleOrderPosition = app.rectangleOrderPosition, autoPriceFromDollar = app.showPriceByDollarRate && (app.priceUsd.replace(',', '.').toBigDecimalOrNull()?.let { it > java.math.BigDecimal.ZERO } ?: false), priceUsd = app.priceUsd.replace(',', '.'), showOrderButton = app.showOrderButton, cardClickable = app.cardClickable, catalogAppId = app.id, catalogType = app.catalogType, specificationsJson = app.specificationsJson, techApiSlug = app.techApiSlug)
                            }
                            onHomePackages(homePackages + additions)
                            onPublish()
                            selectedCopyIds = emptySet()
                            showCopyToCard = false
                        })
                        appToDelete?.let { app ->
                            AlertDialog(
                                onDismissRequest = { appToDelete = null },
                                title = { Text("تأكيد حذف العنصر") },
                                text = { Text("سيتم حذف «${app.title}» من المكتبة وحذف بطاقاته المرتبطة من جميع الأقسام. هل تريد المتابعة؟") },
                                confirmButton = {
                                    TextButton(onClick = {
                                        val linkedIds = homePackages.filter { it.catalogAppId == app.id }.map { it.id }.toMutableSet()
                                        var changed: Boolean
                                        do {
                                            changed = false
                                            homePackages.filter { it.parentId in linkedIds }.forEach { child -> if (linkedIds.add(child.id)) changed = true }
                                        } while (changed)
                                        if (linkedIds.isNotEmpty()) onHomePackages(homePackages.filterNot { it.id in linkedIds })
                                        onApplications(applications.filterNot { it.id == app.id })
                                        onPublish()
                                        appToDelete = null
                                    }) { Text("حذف نهائياً", color = Color(0xFFB3261E)) }
                                },
                                dismissButton = { TextButton(onClick = { appToDelete = null }) { Text("إلغاء") } }
                            )
                        }
                    }
                }
                "إدارة الباقات" -> {
                    Text("إدارة الباقات", color = MutedText, fontSize = 12.sp)
                    GoldButton("حفظ ونشر التعديلات", onPublish)
                    if (publishMessage.isNotBlank()) {
                        Text(publishMessage, color = if (publishMessage.contains("نجاح")) Color(0xFF16834A) else MutedText, fontSize = 12.sp)
                    }
                    HomePackagesAdminSection(homePackages, homePackageColumns, onHomePackageColumns, onHomePackages, packageTitleFontSize, onPackageTitleFontSize, packageDescriptionFontSize, onPackageDescriptionFontSize, rectangleHeight, onRectangleHeight, rectangleImageSize, onRectangleImageSize, rectangleTitleFontSize, onRectangleTitleFontSize, rectangleDescriptionFontSize, onRectangleDescriptionFontSize, rectangleShowImage, onRectangleShowImage, rectangleTitleAlign, onRectangleTitleAlign, rectangleDescriptionAlign, onRectangleDescriptionAlign, rectangleClickable, onRectangleClickable, adminAccessToken, applications, books, onPublish)
                }
                "الهوية والمقدمة" -> AdminSection("الهوية والمقدمة", "اسم المركز ومحتوى الصفحة الرئيسية", true) {
                    Text("مدة ظهور شاشة البداية: $splashDurationSeconds ثانية", color = Cream, fontWeight = FontWeight.Bold)
                    Slider(value = splashDurationSeconds.toFloat(), onValueChange = { onSplashDurationSeconds(it.toInt().coerceIn(3, 50)) }, valueRange = 3f..50f, steps = 46)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("إظهار المقدمة ومعلومات المركز", modifier = Modifier.weight(1f), color = Cream)
                        Switch(checked = showHomeIntro, onCheckedChange = onShowHomeIntro)
                    }
                    OutlinedTextField(homeGreeting, onHomeGreeting, label = { Text("عبارة الترحيب") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(homeIntroTitle, onHomeIntroTitle, label = { Text("عنوان المقدمة") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Text("حجم عنوان المقدمة: ${homeIntroTitleSize.toInt()} sp", color = Cream)
                    Slider(value = homeIntroTitleSize, onValueChange = onHomeIntroTitleSize, valueRange = 18f..40f)
                    OutlinedTextField(homeIntroDescription, onHomeIntroDescription, label = { Text("معلومات المركز") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                    Text("حجم معلومات المركز: ${homeIntroDescriptionSize.toInt()} sp", color = Cream)
                    Slider(value = homeIntroDescriptionSize, onValueChange = onHomeIntroDescriptionSize, valueRange = 12f..24f)
                    Divider(color = Color(0xFFD8D1C3))
                    Text("المسافة قبل بداية الكتابة والباقات: ${homeTopSpacing.toInt()} dp", color = Cream, fontWeight = FontWeight.Bold)
                    Slider(value = homeTopSpacing, onValueChange = onHomeTopSpacing, valueRange = 0f..120f, steps = 23)
                }
                "الخلفية والمظهر" -> AdminSection("الخلفية والمظهر", "إعدادات المظهر", true) {
                    Text("شفافية الخلفية: ${backgroundOpacity.toInt()}%", color = Cream)
                    Slider(value = backgroundOpacity, onValueChange = onBackgroundOpacity, valueRange = 0f..100f)
                    Divider(color = Color(0xFFD8D1C3))
                    Text("إطار بطاقات العملات: ${cardBorderWidth} dp", color = Cream)
                    Slider(value = cardBorderWidth, onValueChange = onCardBorderWidth, valueRange = 0.5f..4f)
                    Text("ارتفاع بطاقة العملة: ${currencyCardHeight.toInt()} dp", color = Cream)
                    Slider(value = currencyCardHeight, onValueChange = onCurrencyCardHeight, valueRange = 30f..90f, steps = 59)
                }
                "شريط أسعار العملات" -> AdminSection("شريط أسعار العملات", "إعدادات الشريط", true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("إظهار شريط أسعار العملات", modifier = Modifier.weight(1f), color = Cream)
                        Switch(checked = showTicker, onCheckedChange = onShowTicker)
                    }
                    Text("سرعة الشريط: ${tickerDuration.toInt()} ثانية للدورة", color = Cream)
                    Slider(value = tickerDuration, onValueChange = onTickerDuration, valueRange = 8f..40f)
                    Text("المسافة عن الحافة العلوية: ${tickerTopSpacing.toInt()} dp", color = Cream)
                    Slider(value = tickerTopSpacing, onValueChange = onTickerTopSpacing, valueRange = 0f..80f)
                    Text("ارتفاع الشريط: ${tickerHeight.toInt()} dp", color = Cream)
                    Slider(value = tickerHeight, onValueChange = onTickerHeight, valueRange = 36f..70f)
                    Text("حجم الكتابة: ${tickerFontSize.toInt()} sp", color = Cream)
                    Slider(value = tickerFontSize, onValueChange = onTickerFontSize, valueRange = 10f..20f)
                    Text("ترتيب العلم وأسعار الشراء والمبيع", color = DeepGreen, fontWeight = FontWeight.Bold)
                    listOf("العلم ثم السعرين", "السعرين ثم العلم", "سعر ثم العلم ثم سعر").forEach { style ->
                        FilterChip(selected = tickerLayout == style, onClick = { onTickerLayout(style) }, label = { Text(style) })
                    }
                    Text("الفاصل بين العملات", color = DeepGreen, fontWeight = FontWeight.Bold)
                    listOf("🦅", "😊", "الأصيل", "•", "★").forEach { item ->
                        FilterChip(selected = tickerSeparator == item, onClick = { onTickerSeparator(item) }, label = { Text(if (item == "الأصيل") "اسم الأصيل" else item) })
                    }
                    OutlinedTextField(tickerSeparator, onTickerSeparator, label = { Text("فاصل مخصص (رمز أو اسم)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Text("اتجاه حركة الأسعار", color = DeepGreen, fontWeight = FontWeight.Bold)
                    listOf("من اليسار لليمين", "من اليمين لليسار").forEach { dir ->
                        FilterChip(selected = tickerDirection == dir, onClick = { onTickerDirection(dir) }, label = { Text(dir) })
                    }
                    Text("اختر العملات التي تريد ظهورها في الشريط (اضغط لتفعيل أو إلغاء)", color = DeepGreen, fontWeight = FontWeight.Bold)
                    val availableCurrencies = listOf("USD" to "🇺🇸 الدولار", "EUR" to "🇪🇺 اليورو", "TRY" to "🇹🇷 التركي", "SAR" to "🇸🇦 السعودي", "AED" to "🇦🇪 الإماراتي", "GBP" to "🇬🇧 الإسترليني", "JOD" to "🇯🇴 الأردني", "KWD" to "🇰🇼 الكويتي", "EGP" to "🇪🇬 المصري", "QAR" to "🇶🇦 القطري", "CHF" to "🇨🇭 السويسري", "CAD" to "🇨🇦 الكندي", "AUD" to "🇦🇺 الأسترالي")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(availableCurrencies) { item ->
                            FilterChip(selected = item.first in tickerCurrencies, onClick = { onToggleCurrency(item.first) }, label = { Text(item.second) })
                        }
                    }
                    var extraCurrency by rememberSaveable { mutableStateOf("") }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(extraCurrency, { extraCurrency = it.uppercase().take(3) }, label = { Text("رمز عملة من 3 أحرف (اختياري)") }, modifier = Modifier.weight(1f), singleLine = true)
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = { if (extraCurrency.length == 3) { onAddCurrency(extraCurrency); extraCurrency = "" } }) { Text("إضافة الرمز") }
                    }
                }
                "إدارة المديرين" -> AdminSection("إضافة مدير جديد", "إنشاء حساب مدير إضافي بشكل آمن", true) {
                    OutlinedTextField(newAdminEmail, { newAdminEmail = it.trim() }, label = { Text("البريد الإلكتروني") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(newAdminPassword, { newAdminPassword = it }, label = { Text("كلمة المرور (8 أحرف على الأقل)") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), singleLine = true)
                    GoldButton("إنشاء المدير", { if (newAdminEmail.contains("@") && newAdminPassword.length >= 8) { onAddAdmin(newAdminEmail, newAdminPassword); newAdminPassword = "" } })
                }
                "النشر" -> AdminSection("نشر الإعدادات", "تطبيق التعديلات على جميع الأجهزة", true) {
                    Text("استخدم زر «نشر التعديلات» الموجود أعلى هذه الصفحة لتطبيق الإعدادات على جميع الأجهزة.", color = MutedText)
                }
            }
        }
    }
}

@Composable
private fun AdminNavigationCard(title: String, subtitle: String, iconName: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F7F2)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = DeepGreen, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(subtitle, color = MutedText, fontSize = 11.sp)
            }
            Text("‹", color = Gold, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AdminSection(
    title: String,
    subtitle: String,
    initiallyExpanded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by rememberSaveable(title) { mutableStateOf(initiallyExpanded) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F7F2)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(title, color = DeepGreen, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(subtitle, color = MutedText, fontSize = 11.sp)
                }
                Text(if (expanded) "−" else "+", color = Gold, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            }
            if (expanded) {
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
            }
        }
    }
    Spacer(Modifier.height(10.dp))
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


@Composable
private fun DeviceDetailsPage(device: HomePackage, onBack: () -> Unit) {
    val specs = remember(device.specificationsJson) { runCatching { JSONObject(device.specificationsJson) }.getOrNull() }
    val brand = specs?.optJSONObject("brand")?.optString("name").orEmpty()
    val soc = specs?.optJSONObject("soc")?.optString("name").orEmpty()
    val display = specs?.optJSONObject("display") ?: JSONObject()
    val cameras = specs?.optJSONArray("cameras") ?: JSONArray()
    val storage = specs?.optJSONArray("storage_options_gb") ?: JSONArray()
    fun value(vararg keys: String): String {
        for (key in keys) {
            val v = specs?.opt(key)
            if (v != null && v != JSONObject.NULL && v.toString().isNotBlank() && v.toString() != "0") return v.toString()
        }
        return ""
    }
    fun displayValue(vararg keys: String): String {
        for (key in keys) {
            val v = display.opt(key)
            if (v != null && v != JSONObject.NULL && v.toString().isNotBlank()) return v.toString()
        }
        return ""
    }
    val rows = buildList {
        if (brand.isNotBlank()) add("الشركة" to brand)
        if (soc.isNotBlank()) add("المعالج" to soc)
        value("ram_gb").takeIf { it.isNotBlank() }?.let { add("الذاكرة العشوائية" to "$it GB") }
        if (storage.length() > 0) add("التخزين" to (0 until storage.length()).map { storage.opt(it).toString() + " GB" }.distinct().joinToString(" / "))
        displayValue("size_inch", "diagonal_inch", "screen_size_inch").takeIf { it.isNotBlank() }?.let { add("حجم الشاشة" to "$it بوصة") }
        displayValue("resolution", "resolution_text").takeIf { it.isNotBlank() }?.let { add("دقة الشاشة" to it) }
        displayValue("type", "technology").takeIf { it.isNotBlank() }?.let { add("تقنية الشاشة" to it) }
        displayValue("refresh_hz", "refresh_rate_hz").takeIf { it.isNotBlank() }?.let { add("معدل التحديث" to "$it Hz") }
        displayValue("brightness_nits").takeIf { it.isNotBlank() }?.let { add("السطوع" to "$it nits") }
        displayValue("ppi", "pixel_density_ppi").takeIf { it.isNotBlank() }?.let { add("كثافة البكسلات" to "$it ppi") }
        value("battery_mah").takeIf { it.isNotBlank() }?.let { add("البطارية" to "$it mAh") }
        value("charging_wired_w").takeIf { it.isNotBlank() }?.let { add("الشحن السلكي" to "$it W") }
        value("os", "os_version").takeIf { it.isNotBlank() }?.let { add("نظام التشغيل" to it) }
        value("weight_g").takeIf { it.isNotBlank() }?.let { add("الوزن" to "$it g") }
        value("ip_rating").takeIf { it.isNotBlank() }?.let { add("مقاومة الماء والغبار" to it) }
        if (cameras.length() > 0) {
            fun cameraSummary(camera: JSONObject): String {
                val mp = camera.optString("resolution_mp").ifBlank { camera.optString("megapixels").ifBlank { camera.optString("mp") } }
                val sensor = camera.optString("sensor")
                return listOf(mp.takeIf { it.isNotBlank() }?.let { "$it MP" }, sensor.takeIf { it.isNotBlank() }).filterNotNull().joinToString(" — ")
            }
            val front = (0 until cameras.length()).mapNotNull { cameras.optJSONObject(it) }.filter {
                val position = it.optString("position").ifBlank { it.optString("type") }.lowercase()
                position.contains("front") || position.contains("selfie") || position.contains("أمامية")
            }.map { cameraSummary(it) }.filter { it.isNotBlank() }
            val rear = (0 until cameras.length()).mapNotNull { cameras.optJSONObject(it) }.filter {
                val position = it.optString("position").ifBlank { it.optString("type") }.lowercase()
                position.contains("rear") || position.contains("back") || position.contains("main") || position.contains("خلفية")
            }.map { cameraSummary(it) }.filter { it.isNotBlank() }
            if (front.isNotEmpty()) add("الكاميرا الأمامية" to front.joinToString(" / "))
            if (rear.isNotEmpty()) add("الكاميرا الخلفية" to rear.joinToString(" / "))
            if (front.isEmpty() && rear.isEmpty()) {
                val all = (0 until cameras.length()).mapNotNull { cameras.optJSONObject(it)?.let { cam -> cameraSummary(cam) } }.filter { it.isNotBlank() }
                if (all.isNotEmpty()) add("الكاميرات" to all.joinToString(" / "))
            }
        }
    }
    Column(Modifier.fillMaxSize().background(Color(0xFFF3F0E7)).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("رجوع") }
            Text("مواصفات الجهاز", color = Color(0xFF0B3B36), fontWeight = FontWeight.Bold, fontSize = 19.sp)
        }
        if (device.imageUrl.isNotBlank()) {
            AsyncImage(model = device.imageUrl, contentDescription = device.title, modifier = Modifier.fillMaxWidth().height(230.dp), contentScale = ContentScale.Fit)
        }
        Text(device.title, color = Color(0xFF0B3B36), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        if (device.description.isNotBlank()) Text(device.description, color = Color(0xFF68736C), fontSize = 13.sp)
        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (rows.isEmpty()) Text("لا توجد مواصفات متاحة لهذا الجهاز.", color = Color(0xFF68736C))
                rows.forEach { (label, content) ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(label, color = Color(0xFF9A742B), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(content, color = Color(0xFF0B3B36), fontSize = 14.sp)
                    }
                }
                Text("مصدر المواصفات: TechAPI — ترخيص البيانات CC BY-SA 4.0", color = Color(0xFF68736C), fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun CustomerWhatsAppSupportButton(
    context: android.content.Context,
    phoneNumber: String,
    position: String,
    sizeDp: Float,
    bottomBarHeight: Float,
    gapDp: Float,
    label: String,
    iconUrl: String
) {
    val alignment = when (position) {
        "أسفل اليسار" -> Alignment.BottomStart
        "أعلى اليمين" -> Alignment.TopEnd
        "أعلى اليسار" -> Alignment.TopStart
        else -> Alignment.BottomEnd
    }
    val isBottom = position.startsWith("أسفل")
    Box(Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier
                .align(alignment)
                .padding(horizontal = 16.dp)
                .then(if (isBottom) Modifier.padding(bottom = (bottomBarHeight + gapDp).dp) else Modifier.padding(top = 16.dp))
                .size(sizeDp.dp)
                .clickable {
                    val digits = phoneNumber.filter { it.isDigit() }
                    if (digits.length >= 8) {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits")))
                        }.onFailure {
                            android.widget.Toast.makeText(context, "تعذر فتح واتساب", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        android.widget.Toast.makeText(context, "رقم واتساب الدعم غير مضاف من الإعدادات", android.widget.Toast.LENGTH_SHORT).show()
                    }
                },
            shape = RoundedCornerShape(50),
            color = Color(0xFF168A55),
            shadowElevation = 8.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (iconUrl.startsWith("https://")) {
                    AsyncImage(model = iconUrl, contentDescription = "زر واتساب الدعم", modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(50)), contentScale = ContentScale.Crop)
                } else {
                    Text(label.ifBlank { "واتس" }, color = Color.White, fontSize = (sizeDp / 4.4f).sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}