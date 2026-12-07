package cn.gdcp.timetable

import android.content.Intent
import android.content.SharedPreferences
import android.graphics.RenderEffect
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassFloatingActionButton
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.BookCourseSchedule
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.Import
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.navBackStackOf
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.time.LocalDate
import kotlin.math.roundToInt

@Serializable
sealed interface AppRoute : NavKey {
    @Serializable
    data object Main : AppRoute

    @Serializable
    data object Settings : AppRoute

    @Serializable
    data object CustomCourse : AppRoute
}

class MainActivity : ComponentActivity() {
    private var currentDate by mutableStateOf(LocalDate.now(ScheduleData.ZONE))
    private var target by mutableStateOf<Triple<String, Int, Long>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) readTarget(intent)
        setContent {
            val systemDark = isSystemInDarkTheme()
            var themeState by remember { mutableStateOf(ThemeSettings.load(this)) }
            val dark = themeState.isDark(systemDark)
            val themeController = remember(themeState) { themeState.toController() }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightNavigationBars = !dark
                    isAppearanceLightStatusBars = !dark
                }
                @Suppress("DEPRECATION")
                if (Build.VERSION.SDK_INT < 35) {
                    window.statusBarColor = android.graphics.Color.TRANSPARENT
                    window.navigationBarColor = android.graphics.Color.TRANSPARENT
                }
                window.isNavigationBarContrastEnforced = false
            }
            MiuixTheme(controller = themeController) {
                val windowBgArgb = MiuixTheme.colorScheme.background.toArgb()
                SideEffect {
                    window.decorView.setBackgroundColor(windowBgArgb)
                }
                LaunchedEffect(Unit) {
                    while (true) {
                        currentDate = LocalDate.now(ScheduleData.ZONE)
                        delay(30_000)
                    }
                }
                TimetableRoot(
                    today = currentDate,
                    target = target,
                    dark = dark,
                    themeState = themeState,
                    onThemeChange = { next ->
                        themeState = next
                        ThemeSettings.save(this@MainActivity, next)
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        currentDate = LocalDate.now(ScheduleData.ZONE)
        BaseWidgetProvider.updateAll(this)
        JwAutoSync.syncIfNeeded(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readTarget(intent)
    }

    private fun readTarget(intent: Intent) {
        intent.getStringExtra("widget_date")?.let {
            target = Triple(it, intent.getIntExtra("widget_course", -1), System.nanoTime())
        }
    }
}

private val XiaomiLogoShape = GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    val exp = 2.0 / 3.0 // |x|^3 + |y|^3 = 1 (Xiaomi n=3 superellipse)
    val steps = 128
    for (i in 0..steps) {
        val theta = 2.0 * PI * i / steps
        val c = cos(theta)
        val s = sin(theta)
        val x = cx + cx * (sign(c) * abs(c).pow(exp)).toFloat()
        val y = cy + cy * (sign(s) * abs(s).pow(exp)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private val days = listOf("一", "二", "三", "四", "五", "六", "日")
@Suppress("DEPRECATION")
private val centeredTextStyle = TextStyle(
    textAlign = TextAlign.Center,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both,
    ),
)
private val accents = CoursePalette.ACCENTS.map { it.toLong() and 0xFFFFFFFFL }
private fun colorIndex(name: String) = CoursePalette.index(name)
private fun dateFor(week: Int, day: Int): LocalDate =
    ScheduleData.START.plusDays(((week - 1) * 7 + day - 1).toLong())

private fun dateText(date: LocalDate) = "${date.monthValue}月${date.dayOfMonth}日"
private fun weekCourses(week: Int) = (1..7).flatMap { ScheduleData.courses(dateFor(week, it)) }
private fun weekRanges(weeks: IntArray): String {
    val ranges = mutableListOf<String>()
    var start = weeks.first()
    var end = start
    for (w in weeks.drop(1)) {
        if (w == end + 1) end = w else {
            ranges += if (start == end) "$start" else "$start–$end"
            start = w
            end = w
        }
    }
    ranges += if (start == end) "$start" else "$start–$end"
    return "第 ${ranges.joinToString("、")} 周"
}

@Composable
private fun TimetableRoot(
    today: LocalDate,
    target: Triple<String, Int, Long>?,
    dark: Boolean,
    themeState: AppThemeState,
    onThemeChange: (AppThemeState) -> Unit,
) {
    val context = LocalContext.current
    val guidePrefs = remember { context.getSharedPreferences("school", 0) }
    var selectedClass by rememberSaveable { mutableIntStateOf(SchoolData.selected) }
    var selectedCampus by rememberSaveable { mutableIntStateOf(SchoolData.campus) }
    var configured by remember {
        mutableStateOf(
            !guidePrefs.getBoolean("guidePendingSetupV1", false) &&
                (SchoolData.configured(context) ||
                    PersonalImport.active(context) ||
                    ScheduleData.COURSES.isNotEmpty() ||
                    guidePrefs.getBoolean("onboardingDone", false)),
        )
    }
    var guideComplete by remember { mutableStateOf(guidePrefs.getBoolean("guideCompleteV1", false)) }
    var guideStep by remember { mutableIntStateOf(0) }
    var welcomeRun by remember { mutableIntStateOf(0) }

    val guideLifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(guideLifecycle, guideComplete) {
        var restart = false
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && !guideComplete) restart = true
            if (event == Lifecycle.Event.ON_START && restart) {
                guideStep = 0
                welcomeRun++
                restart = false
            }
        }
        guideLifecycle.addObserver(observer)
        onDispose { guideLifecycle.removeObserver(observer) }
    }

    val guideScope = rememberCoroutineScope()
    val homeReveal = remember { Animatable(1f) }
    var completingGuide by remember { mutableStateOf(false) }
    val finishGuide = {
        if (!completingGuide) {
            guideScope.launch {
                homeReveal.snapTo(0f)
                completingGuide = true
                guidePrefs.edit()
                    .putBoolean("guideCompleteV1", true)
                    .putBoolean("guidePendingSetupV1", false)
                    .putBoolean("onboardingDone", true)
                    .apply()
                guideComplete = true
                homeReveal.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
                completingGuide = false
            }
        }
        Unit
    }

    val setupContent: @Composable () -> Unit = {
        OnboardingSetupPage(
            selectedCampus = selectedCampus,
            onSelectCampus = { selectedCampus = it },
            onConfigured = {
                SchoolData.confirm(context, selectedClass, selectedCampus)
                configured = true
                BaseWidgetProvider.updateAll(context)
            },
            onSkip = {
                SchoolData.select(context, selectedClass, selectedCampus)
                configured = true
            },
        )
    }

    val nextGuideContent: @Composable () -> Unit = {
        if (configured) SetupComplete(onFinish = finishGuide, active = guideStep != 0)
        else setupContent()
    }

    if (!guideComplete) {
        if (guideStep == 0) {
            key(welcomeRun) {
                FirstWelcome(
                    onContinue = { guideStep = 1 },
                    expandedContent = nextGuideContent,
                )
            }
        } else {
            val guideTransition = updateTransition(configured, label = "guide-completion")
            val guideDepth by guideTransition.animateFloat(
                transitionSpec = { tween(500, easing = FastOutSlowInEasing) },
                label = "guide-background-depth",
            ) { if (it) 1f else 0f }
            guideTransition.AnimatedContent(
                modifier = Modifier.fillMaxSize(),
                transitionSpec = { guideLayeredTransition(targetState) },
            ) { complete ->
                val active =
                    guideTransition.currentState == guideTransition.targetState && complete == configured
                val foregroundMotion by transition.animateFloat(
                    transitionSpec = { tween(500, easing = FastOutSlowInEasing) },
                    label = "guide-foreground-shadow",
                ) { state -> if (state == EnterExitState.Visible) 0f else 1f }
                val foregroundShape = devicePageShape()
                val guideSurface = if (complete) {
                    Modifier
                        .shadow(
                            44.dp * foregroundMotion,
                            foregroundShape,
                            clip = false,
                            ambientColor = Color(0xFF353D49).copy(alpha = .75f),
                            spotColor = Color(0xFF353D49).copy(alpha = .95f),
                        )
                        .clip(foregroundShape)
                        .background(MiuixTheme.colorScheme.background)
                } else {
                    depthSurface(guideDepth)
                }
                Box(
                    Modifier
                        .fillMaxSize()
                        .then(guideSurface)
                        .then(if (!active) Modifier.clearAndSetSemantics {}.blockMotionInput() else Modifier),
                ) {
                    if (complete) SetupComplete(onFinish = { if (active) finishGuide() }, active = active)
                    else setupContent()
                }
            }
        }
        return
    }

    var courseRevision by remember { mutableIntStateOf(0) }
    fun refreshSchedule() {
        selectedClass = SchoolData.selected
        selectedCampus = SchoolData.campus
        configured = SchoolData.configured(context) ||
            PersonalImport.active(context) ||
            guidePrefs.getBoolean("onboardingDone", false)
        courseRevision++
        BaseWidgetProvider.updateAll(context)
    }

    DisposableEffect(guidePrefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "jwPersonal" || key == "jwActive") refreshSchedule()
        }
        guidePrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { guidePrefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val currentWeek = ScheduleData.week(today)
    var week by rememberSaveable { mutableIntStateOf(currentWeek.coerceIn(1, 20)) }
    var day by rememberSaveable { mutableIntStateOf(today.dayOfWeek.value) }
    var detailIndex by rememberSaveable { mutableIntStateOf(-1) }
    var showWeekPicker by remember { mutableStateOf(false) }
    var showDetailSheet by remember { mutableStateOf(false) }

    LaunchedEffect(target) {
        target?.let { (date, index) ->
            runCatching { LocalDate.parse(date) }.getOrNull()?.let {
                week = ScheduleData.week(it).coerceIn(1, 20)
                day = it.dayOfWeek.value
                detailIndex = index
                showDetailSheet = index in ScheduleData.COURSES.indices
            }
        }
    }

    fun showCourseDetail(course: ScheduleData.Course) {
        detailIndex = ScheduleData.COURSES.indexOf(course)
        if (detailIndex in ScheduleData.COURSES.indices) {
            showDetailSheet = true
        }
    }

    var customShown by rememberSaveable { mutableStateOf(false) }
    val expansion = remember { Animatable(if (customShown) 1f else 0f) }
    var customMounted by remember { mutableStateOf(customShown) }
    var addBounds by remember { mutableStateOf(Rect.Zero) }
    var expansionStart by remember { mutableStateOf(Rect.Zero) }
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val customScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val ime = WindowInsets.ime
    var closingCustom by remember { mutableStateOf(false) }

    fun closeCustom() {
        if (closingCustom) return
        closingCustom = true
        focus.clearFocus()
        keyboard?.hide()
        customScope.launch {
            withTimeoutOrNull(450) { snapshotFlow { ime.getBottom(density) }.first { it == 0 } }
            if (expansionStart == Rect.Zero && addBounds != Rect.Zero) {
                expansionStart = Rect(
                    addBounds.left - rootOrigin.x,
                    addBounds.top - rootOrigin.y,
                    addBounds.right - rootOrigin.x,
                    addBounds.bottom - rootOrigin.y,
                )
            }
            customShown = false
            closingCustom = false
        }
    }

    LaunchedEffect(customShown) {
        if (customShown) customMounted = true
        expansion.animateTo(
            if (customShown) 1f else 0f,
            tween(if (customShown) 440 else 480, easing = FastOutSlowInEasing),
        )
        if (!customShown) customMounted = false
    }

    BackHandler(enabled = customMounted) {
        closeCustom()
    }

    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var closingSettings by remember { mutableStateOf(false) }
    fun closeSettings() {
        if (closingSettings) return
        closingSettings = true
        focus.clearFocus()
        keyboard?.hide()
        customScope.launch {
            withTimeoutOrNull(450) { snapshotFlow { ime.getBottom(density) }.first { it == 0 } }
            settingsOpen = false
            closingSettings = false
        }
    }

    val settingsTransition = updateTransition(settingsOpen, label = "settings-routes")
    val settingsMounted = settingsTransition.currentState || settingsOpen
    val settingsShade by settingsTransition.animateFloat(
        transitionSpec = { tween(500, easing = FastOutSlowInEasing) },
        label = "settings-shade",
    ) { if (it) 0.20f else 0f }
    val dockHidden by settingsTransition.animateFloat(
        transitionSpec = {
            if (initialState && !targetState) {
                tween(300, delayMillis = 220, easing = FastOutSlowInEasing)
            } else {
                tween(480, easing = FastOutSlowInEasing)
            }
        },
        label = "dock-slide",
    ) { if (it) 1f else 0f }
    val backgroundDepth = maxOf(expansion.value, settingsShade / 0.20f)

    BackHandler(enabled = settingsOpen && !customMounted) {
        closeSettings()
    }

    var topToast by remember { mutableStateOf<TopToastState?>(null) }
    var topToastVisible by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val toastListener = JwAutoSync.ToastListener { id, message, ongoing, isError ->
            topToast = TopToastState(id = id, message = message, ongoing = ongoing, isError = isError)
            topToastVisible = true
        }
        JwAutoSync.addToastListener(toastListener)
        onDispose { JwAutoSync.removeToastListener(toastListener) }
    }

    LaunchedEffect(topToast?.id) {
        val current = topToast ?: return@LaunchedEffect
        delay(if (current.ongoing) 8_000L else 2_600L)
        if (topToast?.id == current.id) {
            topToastVisible = false
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.background)
            .onGloballyPositioned { rootOrigin = it.positionInRoot() },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = homeReveal.value
                    scaleX = .94f + .06f * homeReveal.value
                    scaleY = scaleX
                    shape = RoundedCornerShape(28.dp * (1f - homeReveal.value))
                    clip = true
                }
                .then(if (backgroundDepth > 0f) depthSurface(backgroundDepth) else Modifier)
                .then(
                    if (customMounted || settingsMounted) {
                        Modifier.clearAndSetSemantics {}.blockMotionInput()
                    } else {
                        Modifier
                    },
                ),
        ) {
            MainPagerScreen(
                today = today,
                currentWeek = currentWeek,
                week = week,
                onWeekChange = { week = it },
                day = day,
                onDayChange = { day = it },
                selectedCampus = selectedCampus,
                courseRevision = courseRevision,
                dark = dark,
                showWeekPicker = showWeekPicker,
                onDismissWeekPicker = { showWeekPicker = false },
                onOpenWeekPicker = { showWeekPicker = true },
                detailIndex = detailIndex,
                showDetailSheet = showDetailSheet,
                onDismissDetailSheet = {
                    showDetailSheet = false
                    detailIndex = -1
                },
                onShowCourse = ::showCourseDetail,
                onOpenSettings = {
                    if (!customMounted && !settingsMounted) {
                        settingsOpen = true
                    }
                },
                onAddBounds = {
                    if (!customMounted && !settingsMounted && backgroundDepth < 0.01f) {
                        addBounds = it
                    }
                },
                onOpenCustomCourse = {
                    if (!customMounted && !settingsMounted) {
                        expansionStart = Rect(
                            addBounds.left - rootOrigin.x,
                            addBounds.top - rootOrigin.y,
                            addBounds.right - rootOrigin.x,
                            addBounds.bottom - rootOrigin.y,
                        )
                        customShown = true
                    }
                },
                dockHidden = dockHidden,
                expansionValue = expansion.value,
                inputBlocked = customMounted || settingsMounted,
            )
        }

        if (settingsMounted) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = settingsShade)))
            settingsTransition.AnimatedContent(
                modifier = Modifier.fillMaxSize(),
                transitionSpec = { guideLayeredTransition(targetState) using null },
            ) { shown ->
                if (!shown) {
                    Box(Modifier.fillMaxSize())
                } else {
                    val active = settingsOpen && !closingSettings
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(MiuixTheme.colorScheme.background)
                            .then(
                                if (!active) {
                                    Modifier.clearAndSetSemantics {}.blockMotionInput()
                                } else {
                                    Modifier
                                },
                            ),
                    ) {
                        SettingsPage(
                            selectedCampus = selectedCampus,
                            themeState = themeState,
                            onThemeChange = onThemeChange,
                            onCampusChanged = { campus ->
                                SchoolData.select(context, selectedClass, campus)
                                selectedCampus = campus
                                courseRevision++
                                BaseWidgetProvider.updateAll(context)
                            },
                            onClose = { closeSettings() },
                            onRestored = { refreshSchedule() },
                            onReplay = {
                                guidePrefs.edit()
                                    .putBoolean("guideCompleteV1", false)
                                    .putBoolean("guidePendingSetupV1", true)
                                    .apply()
                                configured = false
                                guideStep = 0
                                welcomeRun++
                                guideComplete = false
                            },
                        )
                    }
                }
            }
        }

        if (customMounted) {
            ButtonPageExpansion(
                t = expansion.value,
                source = expansionStart,
                startColor = MiuixTheme.colorScheme.primary,
                blocked = expansion.value < .999f || closingCustom,
            ) {
                CustomCoursePage(
                    onClose = { closeCustom() },
                    onChanged = {
                        courseRevision++
                        BaseWidgetProvider.updateAll(context)
                    },
                )
            }
        }

        if (completingGuide) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = 1f - homeReveal.value
                        scaleX = 1f - .06f * homeReveal.value
                        scaleY = scaleX
                        shape = RoundedCornerShape(28.dp * homeReveal.value)
                        clip = true
                    }
                    .clearAndSetSemantics {}
                    .blockMotionInput(),
            ) {
                SetupComplete(onFinish = {}, active = false)
            }
        }

        TopInAppToast(
            visible = topToastVisible,
            state = topToast,
            dark = dark,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }


}

private data class TopToastState(
    val id: Long,
    val message: String,
    val ongoing: Boolean,
    val isError: Boolean,
)

/** 软件内顶部胶囊 Toast（不使用系统 Toast），从屏幕最顶部平滑滑下并自动收回。 */
@Composable
private fun TopInAppToast(
    visible: Boolean,
    state: TopToastState?,
    dark: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    AnimatedVisibility(
        visible = visible && state != null,
        modifier = modifier.statusBarsPadding(),
        enter = slideInVertically(
            animationSpec = tween(300, easing = FastOutSlowInEasing),
            initialOffsetY = { -it - 48 },
        ) + fadeIn(tween(220, easing = FastOutSlowInEasing)),
        exit = slideOutVertically(
            animationSpec = tween(240, easing = FastOutSlowInEasing),
            targetOffsetY = { -it - 48 },
        ) + fadeOut(tween(180, easing = FastOutSlowInEasing)),
    ) {
        val item = state ?: return@AnimatedVisibility
        val containerColor = when {
            item.isError -> if (dark) Color(0xFF3E2226) else Color(0xFFFDECEE)
            else -> colors.surfaceContainerHigh
        }
        val contentColor = when {
            item.isError -> if (dark) Color(0xFFFFB4B8) else Color(0xFFB3261E)
            else -> colors.onSurface
        }
        val dotColor = when {
            item.isError -> Color(0xFFE5484D)
            else -> colors.primary
        }

        // 外层留出充足阴影缓冲区域，防止 AnimatedVisibility 离屏合成层在滑入/滑出时裁切出方形阴影
        Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .shadow(
                        elevation = 6.dp,
                        shape = CircleShape,
                        clip = true,
                        ambientColor = Color.Black.copy(alpha = if (dark) 0.30f else 0.12f),
                        spotColor = Color.Black.copy(alpha = if (dark) 0.36f else 0.16f),
                    )
                    .background(containerColor, CircleShape)
                    .border(
                        width = 0.5.dp,
                        color = colors.outline.copy(alpha = if (dark) 0.22f else 0.12f),
                        shape = CircleShape,
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                )
                Text(
                    text = item.message,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = contentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun OnboardingSetupPage(
    selectedCampus: Int,
    onSelectCampus: (Int) -> Unit,
    onConfigured: () -> Unit,
    onSkip: () -> Unit,
) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val prefs = remember(context) { JwAutoSync.prefs(context) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current

    var revision by remember { mutableIntStateOf(0) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> revision++ }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val busy = remember(revision) { JwAutoSync.isBusy() }
    val statusMessage = remember(revision) { JwAutoSync.statusMessage(context) }

    var account by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .safeDrawingPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Text(
            "欢迎使用个人课表",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 24.dp),
        )
        Text(
            "选择所在校区并绑定教务账号，课表将通过系统硬件密钥加密保存凭证并自动同步。",
            fontSize = 14.sp,
            color = colors.onSurfaceVariantSummary,
        )

        GlassCard(insideMargin = PaddingValues(18.dp), colors = appGlassCardColors()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("1 · 选择校区作息", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                (0..1).forEach { row ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        (0..1).forEach { col ->
                            val index = row * 2 + col
                            val chosen = selectedCampus == index
                            GlassDialogButton(
                                onClick = { onSelectCampus(index) },
                                modifier = Modifier
                                    .weight(1f)
                                    .semantics {
                                        role = Role.RadioButton
                                        selected = chosen
                                    },
                                role = if (chosen) GlassDialogButtonRole.Primary else GlassDialogButtonRole.Normal,
                                minWidth = 0.dp,
                                minHeight = 44.dp,
                                insideMargin = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = (if (chosen) "✓ " else "") + SchoolData.CAMPUSES[index],
                                    style = centeredTextStyle,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }
        }

        GlassCard(insideMargin = PaddingValues(18.dp), colors = appGlassCardColors()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("2 · 绑定教务账号（自动同步）", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "验证通过后将自动拉取本学期个人课表；后续可在“关于”页一键同步。",
                    fontSize = 13.sp,
                    color = colors.onSurfaceVariantSummary,
                )
                @Suppress("DEPRECATION")
                GlassTextField(
                    value = account,
                    onValueChange = { account = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = "教务学号",
                    singleLine = true,
                    enabled = !busy,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Ascii,
                        imeAction = ImeAction.Next,
                    ),
                )
                @Suppress("DEPRECATION")
                GlassTextField(
                    value = password,
                    onValueChange = { password = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = "教务密码",
                    singleLine = true,
                    enabled = !busy,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                )
                if (statusMessage.isNotEmpty()) {
                    Text(
                        statusMessage,
                        fontSize = 13.sp,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
                GlassDialogButton(
                    onClick = {
                        focus.clearFocus()
                        keyboard?.hide()
                        SchoolData.select(context, SchoolData.selected, selectedCampus)
                        JwAutoSync.loginAndEnable(context, account, password) {
                            revision++
                            if (JwAutoSync.isEnabled(context) && !JwAutoSync.isAuthFailed(context)) {
                                password = ""
                                onConfigured()
                            }
                        }
                    },
                    enabled = !busy && account.isNotBlank() && password.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                    role = GlassDialogButtonRole.Primary,
                ) {
                    Text(if (busy) "正在验证并同步课表…" else "验证并导入个人课表")
                }
            }
        }

        GlassDialogButton(
            onClick = onSkip,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
            role = GlassDialogButtonRole.Normal,
        ) {
            Text("稍后绑定，先进入应用")
        }

        Text(
            "学号密码仅使用 AndroidKeyStore 硬件级 AES-GCM 加密存于本机。已有本地备份可进入应用后在“设置”中恢复。",
            fontSize = 12.sp,
            color = colors.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun MainPagerScreen(
    today: LocalDate,
    currentWeek: Int,
    week: Int,
    onWeekChange: (Int) -> Unit,
    day: Int,
    onDayChange: (Int) -> Unit,
    selectedCampus: Int,
    courseRevision: Int,
    dark: Boolean,
    showWeekPicker: Boolean,
    onDismissWeekPicker: () -> Unit,
    onOpenWeekPicker: () -> Unit,
    detailIndex: Int,
    showDetailSheet: Boolean,
    onDismissDetailSheet: () -> Unit,
    onShowCourse: (ScheduleData.Course) -> Unit,
    onOpenSettings: () -> Unit,
    onAddBounds: (Rect) -> Unit,
    onOpenCustomCourse: () -> Unit,
    dockHidden: Float,
    expansionValue: Float,
    inputBlocked: Boolean,
) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val mainTransition = updateTransition(page, label = "main-pages")
    val density = LocalDensity.current
    val textBlurCache = remember(density) { TextBlurCache(with(density) { 8.dp.toPx() }) }
    val scheduleScrollBehavior = MiuixScrollBehavior()
    val aboutScrollBehavior = MiuixScrollBehavior()
    val backdropBg = MiuixTheme.colorScheme.background
    val backdrop = key(backdropBg) { rememberLayerBackdrop(backgroundColor = backdropBg) }

    val navItems = remember {
        listOf(
            GlassNavigationItem(
                icon = MiuixIcons.Symbol.BookCourseSchedule.toImageVector(),
                label = "课表",
            ),
            GlassNavigationItem(
                icon = MiuixIcons.Symbol.Info.toImageVector(),
                label = "关于",
            ),
        )
    }

    Scaffold(
        containerColor = backdropBg,
        topBar = {
            mainTransition.AnimatedContent(
                modifier = Modifier.fillMaxWidth(),
                transitionSpec = {
                    fadeIn(tween(340, delayMillis = 120, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(260, easing = FastOutSlowInEasing))
                },
            ) { barPage ->
                val headerDepth by transition.animateFloat(
                    transitionSpec = {
                        if (targetState == EnterExitState.Visible) {
                            tween(360, delayMillis = 120, easing = FastOutSlowInEasing)
                        } else {
                            tween(260, easing = FastOutSlowInEasing)
                        }
                    },
                    label = "header-text-depth",
                ) { state -> if (state == EnterExitState.Visible) 0f else 1f }
                val blurEffect = textBlurCache.effect(headerDepth)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = 1f - 0.05f * headerDepth
                            scaleY = scaleX
                            transformOrigin = TransformOrigin(0.18f, 0.55f)
                            alpha = (1f - headerDepth).coerceIn(0f, 1f)
                            renderEffect = blurEffect
                            clip = false
                        },
                ) {
                    if (barPage == 0) {
                        GlassTopAppBar(
                            title = "个人课表",
                            subtitle = "广东交通职业技术学院 · ${SchoolData.CAMPUSES[selectedCampus]}",
                            progressiveBlur = true,
                            backdrop = backdrop,
                            scrollBehavior = scheduleScrollBehavior,
                        )
                    } else {
                        GlassTopAppBar(
                            title = "关于",
                            progressiveBlur = true,
                            backdrop = backdrop,
                            scrollBehavior = aboutScrollBehavior,
                            actions = {
                                GlassIconButton(
                                    onClick = onOpenSettings,
                                    modifier = Modifier.padding(end = 12.dp),
                                ) {
                                    Icon(
                                        imageVector = MiuixIcons.Symbol.Settings.toImageVector(),
                                        contentDescription = "设置",
                                        tint = MiuixTheme.colorScheme.onBackground,
                                    )
                                }
                            },
                        )
                    }
                }
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationY = dockHidden * with(density) { 160.dp.toPx() }
                        alpha = (1f - expansionValue) * (1f - dockHidden)
                    },
                contentAlignment = Alignment.Center,
            ) {
                GlassNavigationBar(
                    items = navItems,
                    selectedIndex = page,
                    onSelect = { index ->
                        if (!inputBlocked) page = index
                    },
                    backdrop = backdrop,
                    modifier = Modifier.widthIn(max = 264.dp),
                    trailingAction = {
                        GlassFloatingActionButton(
                            onClick = onOpenCustomCourse,
                            backdrop = backdrop,
                            modifier = Modifier.onGloballyPositioned { onAddBounds(it.boundsInRoot()) },
                        ) {
                            Icon(
                                imageVector = MiuixIcons.Symbol.Add.toImageVector(),
                                contentDescription = "自助添加课程",
                                tint = MiuixTheme.colorScheme.onPrimary,
                            )
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        mainTransition.AnimatedContent(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .background(backdropBg),
            transitionSpec = {
                val direction = if (targetState > initialState) 1 else -1
                slideInHorizontally(tween(420, easing = FastOutSlowInEasing)) { direction * it } togetherWith
                    slideOutHorizontally(tween(420, easing = FastOutSlowInEasing)) { -direction * it }
            },
        ) { visiblePage ->
            Box(
                Modifier
                    .fillMaxSize()
                    .background(backdropBg)
                    .then(
                        pageSwipe(visiblePage == page && !inputBlocked) { delta ->
                            page = (page + delta).coerceIn(0, 1)
                        },
                    )
                    .then(
                        if (visiblePage != page || inputBlocked) {
                            Modifier.clearAndSetSemantics {}.blockMotionInput()
                        } else {
                            Modifier
                        },
                    ),
            ) {
                if (visiblePage == 0) {
                    ScheduleTabPage(
                        today = today,
                        currentWeek = currentWeek,
                        week = week,
                        onWeekChange = onWeekChange,
                        day = day,
                        onDayChange = onDayChange,
                        selectedCampus = selectedCampus,
                        courseRevision = courseRevision,
                        dark = dark,
                        innerPadding = innerPadding,
                        scrollBehavior = scheduleScrollBehavior,
                        onOpenWeekPicker = onOpenWeekPicker,
                        onShowCourse = onShowCourse,
                    )
                } else {
                    AboutTabPage(
                        innerPadding = innerPadding,
                        scrollBehavior = aboutScrollBehavior,
                        onOpenSettings = onOpenSettings,
                    )
                }
            }
        }
    }

    GlassBottomSheet(
        show = showWeekPicker,
        onDismissRequest = onDismissWeekPicker,
        backdrop = backdrop,
        progressiveBlur = true,
        title = "选择教学周",
    ) { sheetPadding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(sheetPadding)
                .padding(bottom = 16.dp)
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            (0..4).forEach { row ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    (1..4).forEach { col ->
                        val w = row * 4 + col
                        GlassDialogButton(
                            onClick = {
                                onWeekChange(w)
                                onDismissWeekPicker()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .semantics { contentDescription = "第 $w 周" },
                            role = if (w == week) GlassDialogButtonRole.Primary else GlassDialogButtonRole.Normal,
                            minWidth = 0.dp,
                            minHeight = 44.dp,
                            insideMargin = PaddingValues(0.dp),
                        ) {
                            Text(
                                text = "$w",
                                fontSize = 15.sp,
                                fontWeight = if (w == week) FontWeight.SemiBold else FontWeight.Normal,
                                style = centeredTextStyle,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            GlassDialogButton(
                onClick = onDismissWeekPicker,
                modifier = Modifier.fillMaxWidth(),
                role = GlassDialogButtonRole.Normal,
            ) {
                Text("取消")
            }
        }
    }

    if (detailIndex in ScheduleData.COURSES.indices) {
        val course = ScheduleData.COURSES[detailIndex]
        GlassBottomSheet(
            show = showDetailSheet,
            onDismissRequest = onDismissDetailSheet,
            backdrop = backdrop,
            progressiveBlur = true,
            title = course.displayName(),
        ) { sheetPadding ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(sheetPadding)
                    .padding(bottom = 16.dp)
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                DetailRow("教师", course.teacher.ifBlank { "未填写" })
                DetailRow("教室", course.room.ifBlank { "未填写" })
                DetailRow("时间", "星期${days[course.day - 1]} · ${course.time()}")
                DetailRow("节次", "第 ${course.first}–${course.last} 节")
                DetailRow("周次", weekRanges(course.weeks))
                Spacer(Modifier.height(6.dp))
                GlassDialogButton(
                    onClick = onDismissDetailSheet,
                    modifier = Modifier.fillMaxWidth(),
                    role = GlassDialogButtonRole.Primary,
                ) {
                    Text("关闭")
                }
            }
        }
    }
}

@Composable
private fun ScheduleTabPage(
    today: LocalDate,
    currentWeek: Int,
    week: Int,
    onWeekChange: (Int) -> Unit,
    day: Int,
    onDayChange: (Int) -> Unit,
    selectedCampus: Int,
    courseRevision: Int,
    dark: Boolean,
    innerPadding: PaddingValues,
    scrollBehavior: ScrollBehavior,
    onOpenWeekPicker: () -> Unit,
    onShowCourse: (ScheduleData.Course) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val hitokotoPrefs = remember(context) { HitokotoClient.prefs(context) }
    var hitokotoRev by remember { mutableIntStateOf(0) }
    var hitokotoLoading by remember { mutableStateOf(false) }

    DisposableEffect(hitokotoPrefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "hitokotoText" || key == "hitokotoFrom" || key == "hitokotoOption") {
                hitokotoRev++
            }
        }
        hitokotoPrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { hitokotoPrefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    LaunchedEffect(Unit) {
        HitokotoClient.fetchIfStale(context)
    }
    val hitokotoEnabled = remember(hitokotoRev) { HitokotoClient.isEnabled(context) }
    val hitokotoText = remember(hitokotoRev) { HitokotoClient.text(context) }
    val hitokotoSource = remember(hitokotoRev) { HitokotoClient.source(context) }

    key(selectedCampus, courseRevision) {
        val courseColorMap = rememberCourseColorMap(ScheduleData.COURSES, colors.primary, dark)
        val coursePalette = remember(colors.primary, dark) { monetCoursePalette(colors.primary, dark) }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val defaultWide = maxWidth >= 600.dp || maxWidth >= maxHeight * 1.25f
            var wide by rememberSaveable { mutableStateOf(defaultWide) }
            // 分离星期栏显隐状态与课表内容状态，实现“先收起/展开星期栏，再平移模糊切换课表”的连贯过渡
            var contentWide by rememberSaveable { mutableStateOf(wide) }
            LaunchedEffect(wide) {
                if (wide && !contentWide) {
                    delay(230)
                    contentWide = true
                } else if (!wide && contentWide) {
                    delay(250)
                    contentWide = false
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                state = listState,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    bottom = innerPadding.calculateBottomPadding() + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    GlassCard(insideMargin = PaddingValues(18.dp), colors = appGlassCardColors()) {
                        Text("今天", fontSize = 12.sp, color = colors.onSurfaceVariantSummary)
                        Text(
                            "${dateText(today)} · 星期${days[today.dayOfWeek.value - 1]}",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 6.dp, bottom = if (hitokotoEnabled) 10.dp else 4.dp),
                        )
                        if (hitokotoEnabled) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        if (!hitokotoLoading) {
                                            hitokotoLoading = true
                                            HitokotoClient.fetchAsync(context, true) {
                                                hitokotoLoading = false
                                                hitokotoRev++
                                            }
                                        }
                                    }
                                    .padding(vertical = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = when {
                                        hitokotoText.isNotEmpty() -> "「$hitokotoText」"
                                        hitokotoLoading -> "正在获取一言…"
                                        else -> "轻点获取今日一言"
                                    },
                                    fontSize = 14.sp,
                                    lineHeight = 21.sp,
                                    color = colors.onSurface.copy(alpha = if (hitokotoLoading) 0.55f else 0.88f),
                                )
                                if (hitokotoSource.isNotEmpty()) {
                                    Text(
                                        text = "—— $hitokotoSource",
                                        fontSize = 12.sp,
                                        color = colors.onSurfaceVariantSummary,
                                        modifier = Modifier.align(Alignment.End),
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = if (currentWeek in 1..20) "第 $currentWeek 周 · 今日共 ${ScheduleData.courses(today).size} 节" else "当前日期不在本学期内",
                                fontSize = 13.sp,
                                color = colors.onSurfaceVariantSummary,
                            )
                        }
                    }
                }

                item {
                    GlassCard(insideMargin = PaddingValues(16.dp), colors = appGlassCardColors()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "第 ${week.toString().padStart(2, '0')} 周",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                GlassIconButton(
                                    onClick = { if (week > 1) onWeekChange(week - 1) },
                                    modifier = Modifier.semantics { contentDescription = "上一周" },
                                ) {
                                    Icon(
                                        imageVector = MiuixIcons.Symbol.ChevronBackward.toImageVector(),
                                        contentDescription = "上一周",
                                        tint = if (week > 1) colors.onSurface else colors.onSurface.copy(alpha = 0.35f),
                                    )
                                }
                                GlassDialogButton(
                                    onClick = onOpenWeekPicker,
                                    role = GlassDialogButtonRole.Normal,
                                    minWidth = 0.dp,
                                    minHeight = 36.dp,
                                    insideMargin = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.semantics { contentDescription = "选择教学周" },
                                ) {
                                    Text("选周", fontSize = 13.sp, style = centeredTextStyle, maxLines = 1, softWrap = false)
                                }
                                GlassIconButton(
                                    onClick = { if (week < 20) onWeekChange(week + 1) },
                                    modifier = Modifier.semantics { contentDescription = "下一周" },
                                ) {
                                    Icon(
                                        imageVector = MiuixIcons.Symbol.ChevronForward.toImageVector(),
                                        contentDescription = "下一周",
                                        tint = if (week < 20) colors.onSurface else colors.onSurface.copy(alpha = 0.35f),
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "${dateText(dateFor(week, 1))} — ${dateText(dateFor(week, 7))} · ${weekCourses(week).size} 节",
                                fontSize = 12.sp,
                                color = colors.onSurfaceVariantSummary,
                                maxLines = 1,
                                modifier = Modifier.weight(1f),
                            )
                            GlassDialogButton(
                                onClick = {
                                    onWeekChange(currentWeek.coerceIn(1, 20))
                                    onDayChange(today.dayOfWeek.value)
                                },
                                role = GlassDialogButtonRole.Primary,
                                minWidth = 0.dp,
                                minHeight = 28.dp,
                                insideMargin = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text("回到本周", fontSize = 12.sp, style = centeredTextStyle, maxLines = 1, softWrap = false)
                            }
                        }

                        if (currentWeek !in 1..20) {
                            Text(
                                "当前日期不在本学期内，可自由浏览全部教学周。",
                                fontSize = 12.sp,
                                color = colors.onSurfaceVariantSummary,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        TabRowWithContour(
                            tabs = listOf("日课表", "周课表"),
                            selectedTabIndex = if (wide) 1 else 0,
                            onTabSelected = { idx -> wide = idx == 1 },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        AnimatedVisibility(
                            visible = !wide,
                            enter = expandVertically(
                                animationSpec = tween(260, easing = FastOutSlowInEasing),
                                expandFrom = Alignment.Top,
                            ) + fadeIn(tween(200, delayMillis = 60, easing = FastOutSlowInEasing)),
                            exit = shrinkVertically(
                                animationSpec = tween(240, easing = FastOutSlowInEasing),
                                shrinkTowards = Alignment.Top,
                            ) + fadeOut(tween(180, easing = FastOutSlowInEasing)),
                        ) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                (1..7).forEach { d ->
                                    val isSelected = d == day
                                    GlassDialogButton(
                                        onClick = { onDayChange(d) },
                                        role = if (isSelected) GlassDialogButtonRole.Primary else GlassDialogButtonRole.Normal,
                                        minWidth = 0.dp,
                                        minHeight = 48.dp,
                                        insideMargin = PaddingValues(horizontal = 0.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .semantics {
                                                contentDescription = "星期${days[d - 1]}，${dateText(dateFor(week, d))}"
                                                selected = isSelected
                                            },
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = days[d - 1],
                                                fontSize = 11.sp,
                                                style = centeredTextStyle,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                            Text(
                                                text = "${dateFor(week, d).dayOfMonth}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                style = centeredTextStyle,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    val scheduleTransition = updateTransition(
                        Triple(week, day, contentWide),
                        label = "schedule-content",
                    )
                    val scheduleDensity = LocalDensity.current
                    val scheduleBlurCache = remember(scheduleDensity) {
                        TextBlurCache(with(scheduleDensity) { 10.dp.toPx() })
                    }
                    var resizeOrder by remember { mutableIntStateOf(0) }
                    scheduleTransition.AnimatedContent(
                        modifier = Modifier.fillMaxWidth(),
                        transitionSpec = {
                            val isModeSwitch = initialState.third != targetState.third
                            if (isModeSwitch) {
                                val dir = if (targetState.third) 1 else -1
                                val enter = slideInHorizontally(
                                    tween(420, easing = FastOutSlowInEasing),
                                ) { dir * it / 3 } + fadeIn(
                                    tween(380, easing = FastOutSlowInEasing),
                                )
                                val exit = slideOutHorizontally(
                                    tween(360, easing = FastOutSlowInEasing),
                                ) { -dir * it / 3 } + fadeOut(
                                    tween(300, easing = FastOutSlowInEasing),
                                )
                                (enter togetherWith exit).apply {
                                    targetContentZIndex = if (targetState.third) 1f else -1f
                                } using SizeTransform(
                                    clip = false,
                                    sizeAnimationSpec = { _, _ -> tween(360, easing = FastOutSlowInEasing) },
                                )
                            } else {
                                val forward = targetState.first > initialState.first ||
                                    (targetState.first == initialState.first && targetState.second > initialState.second)
                                scheduleLayeredTransition(forward, resizeOrder) { resizeOrder = it }
                            }
                        },
                    ) { (shownWeek, shownDay, shownWide) ->
                        val active = shownWeek == week && shownDay == day && shownWide == contentWide
                        val from = scheduleTransition.currentState
                        val to = scheduleTransition.targetState
                        val isModeSwitch = from.third != to.third
                        val forward = to.first > from.first ||
                            (to.first == from.first && (to.second > from.second || (!from.third && to.third)))
                        val modeBlurProgress by transition.animateFloat(
                            transitionSpec = { tween(380, easing = FastOutSlowInEasing) },
                            label = "schedule-mode-blur",
                        ) { state ->
                            if (isModeSwitch && state != EnterExitState.Visible) 1f else 0f
                        }
                        val modeBlurEffect = if (isModeSwitch) scheduleBlurCache.effect(modeBlurProgress) else null
                        val contentDepth by transition.animateFloat(
                            transitionSpec = {
                                tween(
                                    500,
                                    delayMillis = if (resizeOrder > 0) 180 else 0,
                                    easing = FastOutSlowInEasing,
                                )
                            },
                            label = "schedule-depth",
                        ) { state ->
                            if (!isModeSwitch &&
                                ((forward && state == EnterExitState.PostExit) ||
                                    (!forward && state == EnterExitState.PreEnter))
                            ) 1f else 0f
                        }
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .then(
                                    if (modeBlurEffect != null) {
                                        Modifier.graphicsLayer { renderEffect = modeBlurEffect }
                                    } else if (contentDepth > 0f) {
                                        depthSurface(contentDepth, deviceCorners = false, castShadow = false)
                                    } else {
                                        Modifier
                                    },
                                )
                                .then(if (!active) Modifier.clearAndSetSemantics {}.blockMotionInput() else Modifier),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (shownWide) {
                                WeeklyGrid(shownWeek, today, dark, courseColorMap, coursePalette, onShowCourse)
                            } else {
                                val courses = ScheduleData.courses(dateFor(shownWeek, shownDay))
                                if (courses.isEmpty()) {
                                    GlassCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        insideMargin = PaddingValues(24.dp),
                                        colors = appGlassCardColors(),
                                    ) {
                                        Text("这一天没有排课。", color = colors.onSurfaceVariantSummary)
                                    }
                                } else {
                                    // 日课表与周课表保持一致的外层背景容器，切换更自然连贯
                                    GlassCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        insideMargin = PaddingValues(14.dp),
                                        colors = appGlassCardColors(),
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            courses.forEach { course ->
                                                val tone = courseColorMap[course.name.trim()]
                                                    ?: fallbackCourseTone(course.name, coursePalette)
                                                Row(
                                                    Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                ) {
                                                    Column(
                                                        Modifier
                                                            .width(48.dp)
                                                            .padding(top = 16.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                    ) {
                                                        Text(
                                                            "${course.first}–${course.last}节",
                                                            fontSize = 12.sp,
                                                            color = colors.onSurfaceVariantSummary,
                                                        )
                                                        Text(
                                                            course.startTime(),
                                                            fontSize = 11.sp,
                                                            color = colors.onSurfaceVariantSummary,
                                                            modifier = Modifier.padding(top = 4.dp),
                                                        )
                                                    }
                                                    Box(Modifier.weight(1f)) {
                                                        CourseCard(course, tone, compact = false) {
                                                            onShowCourse(course)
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
                }
            }
        }
    }
}

@Composable
private fun AboutTabPage(
    innerPadding: PaddingValues,
    scrollBehavior: ScrollBehavior,
    onOpenSettings: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val jwPrefs = remember(context) { JwAutoSync.prefs(context) }
    var jwRev by remember { mutableIntStateOf(0) }

    DisposableEffect(jwPrefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> jwRev++ }
        jwPrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { jwPrefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val syncReady = remember(jwRev) {
        JwAutoSync.isEnabled(context) &&
            JwAutoSync.hasCredentials(context) &&
            !JwAutoSync.isAuthFailed(context)
    }
    val syncBusy = remember(jwRev) { JwAutoSync.isBusy() }
    val syncMsg = remember(jwRev) { JwAutoSync.statusMessage(context) }

    fun openUrl(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        state = listState,
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = innerPadding.calculateTopPadding() + 8.dp,
            bottom = innerPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher),
                    contentDescription = "应用图标",
                    modifier = Modifier
                        .size(88.dp)
                        .clip(XiaomiLogoShape),
                )
                Text(
                    "个人课表",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 18.dp),
                )
                Text(
                    "每一周，都有清晰的安排",
                    fontSize = 14.sp,
                    color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Text(
                    "版本 3.2.36 · Miuix OS4 Glass",
                    fontSize = 13.sp,
                    color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }

        item {
            SmallTitle(text = "教务同步与项目")
            GlassCard(insideMargin = PaddingValues(18.dp), colors = appGlassCardColors()) {
                Text("广交个人课表", fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "2026—2027 · 第一学期",
                    fontSize = 13.sp,
                    color = colors.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(16.dp))
                GlassDialogButton(
                    onClick = {
                        if (syncReady) {
                            JwAutoSync.syncNow(context, true) { jwRev++ }
                        } else {
                            onOpenSettings()
                        }
                    },
                    enabled = !syncBusy,
                    modifier = Modifier.fillMaxWidth(),
                    role = GlassDialogButtonRole.Primary,
                ) {
                    Text(if (syncBusy) "正在同步教务课表…" else "同步教务系统")
                }
                val hint = when {
                    syncReady && syncMsg.isNotEmpty() -> syncMsg
                    !syncReady -> "未绑定教务账号或登录已失效，点击前往设置填写。"
                    else -> ""
                }
                if (hint.isNotEmpty()) {
                    Text(
                        hint,
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariantSummary,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                HorizontalDivider()
                Spacer(Modifier.height(14.dp))
                GlassDialogButton(
                    onClick = { openUrl("https://github.com/baihuanxi552-design/GDCP-Class-Timetable") },
                    modifier = Modifier.fillMaxWidth(),
                    role = GlassDialogButtonRole.Normal,
                ) {
                    Text("GitHub 项目 ↗")
                }
            }
        }

        item {
            SmallTitle(text = "适配与数据")
            GlassCard(insideMargin = PaddingValues(18.dp), colors = appGlassCardColors()) {
                Text("安卓桌面小部件", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "自动适配小米、vivo、OPPO、华为、荣耀与魅族桌面风格。长按桌面空白处，在「安卓小部件」中添加「个人课表」。",
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Text(
                    "个人教务课表与自建课程均保存在本机，可离线查看。最新调课以教务系统为准。",
                    fontSize = 12.sp,
                    color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun SettingsPage(
    selectedCampus: Int,
    themeState: AppThemeState,
    onThemeChange: (AppThemeState) -> Unit,
    onCampusChanged: (Int) -> Unit,
    onClose: () -> Unit,
    onRestored: () -> Unit,
    onReplay: () -> Unit,
) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val scrollBehavior = MiuixScrollBehavior()
    val backdrop = key(colors.background) { rememberLayerBackdrop(backgroundColor = colors.background) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var pending by remember { mutableStateOf<String?>(null) }

    val export = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            val msg = try {
                val text = BackupData.exportData(context)
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(text.toByteArray(Charsets.UTF_8))
                } ?: error("无法写入文件")
                "备份已保存"
            } catch (e: Exception) {
                "保存失败：${e.message}"
            }
            scope.launch { snackbarHostState.showSnackbar(msg) }
        }
    }

    val importer = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val msg = try {
                val bytes = context.contentResolver.openInputStream(uri)?.use {
                    it.readBytesLimited()
                } ?: error("无法读取文件")
                val text = bytes.toString(Charsets.UTF_8)
                BackupData.validate(text)
                pending = text
                "备份有效，请点击下方确认恢复。"
            } catch (e: Exception) {
                "导入失败：${e.message}"
            }
            scope.launch { snackbarHostState.showSnackbar(msg) }
        }
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            GlassTopAppBar(
                title = "设置",
                progressiveBlur = true,
                backdrop = backdrop,
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    GlassIconButton(
                        onClick = onClose,
                        modifier = Modifier.padding(start = 12.dp),
                    ) {
                        Icon(
                            imageVector = MiuixIcons.Symbol.ChevronBackward.toImageVector(),
                            contentDescription = "返回",
                            tint = colors.onBackground,
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .background(colors.background)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    bottom = innerPadding.calculateBottomPadding() + 24.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SmallTitle(text = "基础设置")
            GlassCard(colors = appGlassCardColors()) {
                GlassDropdownPreference(
                    backdrop = backdrop,
                    items = SchoolData.CAMPUSES.toList(),
                    selectedIndex = selectedCampus,
                    title = "所在校区",
                    summary = "用于计算第 3–4 节延后作息时间",
                    onSelectedIndexChange = onCampusChanged,
                )
            }

            SmallTitle(text = "外观与配色")
            GlassCard(colors = appGlassCardColors()) {
                val modeIndex = ThemeSettings.COLOR_MODES
                    .indexOfFirst { it.first == themeState.mode }
                    .coerceAtLeast(0)
                GlassDropdownPreference(
                    backdrop = backdrop,
                    items = ThemeSettings.COLOR_MODES.map { it.second },
                    selectedIndex = modeIndex,
                    title = "配色模式",
                    summary = "支持经典浅深色与莫奈动态取色",
                    onSelectedIndexChange = { index ->
                        val nextMode = ThemeSettings.COLOR_MODES[index].first
                        onThemeChange(themeState.copy(mode = nextMode))
                    },
                )
                if (themeState.isMonet) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    GlassDropdownPreference(
                    backdrop = backdrop,
                        items = ThemeSettings.KEY_COLORS.map { it.first },
                        selectedIndex = themeState.keyColorIndex.coerceIn(0, ThemeSettings.KEY_COLORS.lastIndex),
                        title = "主题色源",
                        summary = if (themeState.keyColor == null) {
                            "自动提取系统壁纸取色，选择具体颜色可自定义规范与风格"
                        } else {
                            "基于选定主题色实时生成莫奈色板"
                        },
                        onSelectedIndexChange = { index ->
                            onThemeChange(themeState.copy(keyColorIndex = index))
                        },
                    )
                    if (themeState.keyColor != null) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        val specIndex = ThemeSettings.COLOR_SPECS
                            .indexOfFirst { it.first == themeState.colorSpec }
                            .coerceAtLeast(0)
                        GlassDropdownPreference(
                    backdrop = backdrop,
                            items = ThemeSettings.COLOR_SPECS.map { it.second },
                            selectedIndex = specIndex,
                            title = "色彩规范",
                            summary = "切换 2021 / 2025 最新莫奈色彩规范",
                            onSelectedIndexChange = { index ->
                                val nextSpec = ThemeSettings.COLOR_SPECS[index].first
                                onThemeChange(themeState.copy(colorSpec = nextSpec))
                            },
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        val styleIndex = ThemeSettings.PALETTE_STYLES
                            .indexOfFirst { it.first == themeState.paletteStyle }
                            .coerceAtLeast(0)
                        GlassDropdownPreference(
                    backdrop = backdrop,
                            items = ThemeSettings.PALETTE_STYLES.map { it.second },
                            selectedIndex = styleIndex,
                            title = "调色板风格",
                            summary = "调整莫奈色板的饱和度与层次表现",
                            onSelectedIndexChange = { index ->
                                val nextStyle = ThemeSettings.PALETTE_STYLES[index].first
                                onThemeChange(themeState.copy(paletteStyle = nextStyle))
                            },
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                var hitokotoOpt by remember { mutableIntStateOf(HitokotoClient.optionIndex(context)) }
                GlassDropdownPreference(
                    backdrop = backdrop,
                    items = HitokotoClient.OPTIONS.toList(),
                    selectedIndex = hitokotoOpt,
                    title = "首页与小部件一言",
                    summary = "在「今天」卡片底部与桌面小部件展示每日一言",
                    onSelectedIndexChange = { index ->
                        hitokotoOpt = index
                        HitokotoClient.setOptionIndex(context, index)
                    },
                )
            }

            SmallTitle(text = "教务同步")
            JwAutoSyncCard(onUpdated = onRestored)

            SmallTitle(text = "备份与恢复")
            GlassCard(colors = appGlassCardColors()) {
                ArrowPreference(
                    title = "保存到本地",
                    startAction = {
                        Icon(
                            imageVector = MiuixIcons.Symbol.Download.toImageVector(),
                            contentDescription = null,
                            modifier = Modifier.padding(end = 12.dp),
                            tint = colors.onSurface,
                        )
                    },
                    onClick = {
                        export.launch("广交课表备份-${LocalDate.now(ScheduleData.ZONE)}.json")
                    },
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                ArrowPreference(
                    title = "从本地导入",
                    startAction = {
                        Icon(
                            imageVector = MiuixIcons.Symbol.Import.toImageVector(),
                            contentDescription = null,
                            modifier = Modifier.padding(end = 12.dp),
                            tint = colors.onSurface,
                        )
                    },
                    onClick = {
                        importer.launch(
                            arrayOf("application/json", "text/plain", "application/octet-stream"),
                        )
                    },
                )
            }
            Text(
                "备份包含个人教务课表、所在校区与自建课程（不含教务账号密码）。通过系统文件选择器保存或读取，无需存储权限。",
                fontSize = 12.sp,
                color = colors.onSurfaceVariantSummary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            if (pending != null) {
                GlassDialogButton(
                    onClick = {
                        val msg = try {
                            BackupData.restore(context, pending!!)
                            pending = null
                            onRestored()
                            "恢复成功，课表和小部件已更新"
                        } catch (e: Exception) {
                            "恢复失败：${e.message}"
                        }
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    role = GlassDialogButtonRole.Primary,
                ) {
                    Text("确认恢复并替换")
                }
                GlassDialogButton(
                    onClick = {
                        pending = null
                        scope.launch { snackbarHostState.showSnackbar("已取消，原数据保持不变") }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    role = GlassDialogButtonRole.Normal,
                ) {
                    Text("取消导入")
                }
            }

            SmallTitle(text = "其他")
            GlassCard(colors = appGlassCardColors()) {
                ArrowPreference(
                    title = "重新引导",
                    summary = "重新查看欢迎流光动效与初始配置",
                    onClick = onReplay,
                )
            }
        }
    }
}

@Composable
private fun CustomCoursePage(
    onClose: () -> Unit,
    onChanged: () -> Unit,
) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val scrollBehavior = MiuixScrollBehavior()
    val backdrop = key(colors.background) { rememberLayerBackdrop(backgroundColor = colors.background) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var name by rememberSaveable { mutableStateOf("") }
    var teacher by rememberSaveable { mutableStateOf("") }
    var room by rememberSaveable { mutableStateOf("") }
    var selectedDay by rememberSaveable { mutableIntStateOf(1) }
    var firstSection by rememberSaveable { mutableIntStateOf(1) }
    var lastSection by rememberSaveable { mutableIntStateOf(2) }
    var weeks by rememberSaveable { mutableStateOf("1-20") }
    var revision by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            GlassTopAppBar(
                title = "自助添加课程",
                progressiveBlur = true,
                backdrop = backdrop,
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    GlassIconButton(
                        onClick = onClose,
                        modifier = Modifier.padding(start = 12.dp),
                    ) {
                        Icon(
                            imageVector = MiuixIcons.Symbol.ChevronBackward.toImageVector(),
                            contentDescription = "返回",
                            tint = colors.onBackground,
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .background(colors.background)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    bottom = innerPadding.calculateBottomPadding() + 24.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "仅保存到本机当前课表，保存后同步显示在日/周课表及桌面小部件中。",
                fontSize = 13.sp,
                color = colors.onSurfaceVariantSummary,
            )

            @Suppress("DEPRECATION")
            GlassTextField(
                value = name,
                onValueChange = { name = it },
                label = "课程名称（必填）",
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            @Suppress("DEPRECATION")
            GlassTextField(
                value = teacher,
                onValueChange = { teacher = it },
                label = "教师（选填）",
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            @Suppress("DEPRECATION")
            GlassTextField(
                value = room,
                onValueChange = { room = it },
                label = "教室（选填）",
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            GlassCard(insideMargin = PaddingValues(16.dp), colors = appGlassCardColors()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("星期", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        (1..7).forEach { d ->
                            val isSelected = d == selectedDay
                            GlassDialogButton(
                                onClick = { selectedDay = d },
                                modifier = Modifier
                                    .weight(1f)
                                    .semantics {
                                        contentDescription = "星期${days[d - 1]}"
                                        selected = isSelected
                                    },
                                role = if (isSelected) GlassDialogButtonRole.Primary else GlassDialogButtonRole.Normal,
                                minWidth = 0.dp,
                                minHeight = 40.dp,
                                insideMargin = PaddingValues(0.dp),
                            ) {
                                Text(
                                    text = days[d - 1],
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    style = centeredTextStyle,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SectionStepper(
                            label = "开始节次",
                            value = firstSection,
                            min = 1,
                            max = 12,
                            onChange = { next ->
                                firstSection = next
                                if (lastSection < next) lastSection = next
                            },
                            modifier = Modifier.weight(1f),
                        )
                        SectionStepper(
                            label = "结束节次",
                            value = lastSection,
                            min = firstSection,
                            max = 12,
                            onChange = { lastSection = it },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            @Suppress("DEPRECATION")
            GlassTextField(
                value = weeks,
                onValueChange = { weeks = it },
                label = "周次（如 1-16 或 1,3,5-8）",
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            GlassDialogButton(
                onClick = {
                    val msg = try {
                        CourseInput.validate(name, selectedDay, firstSection, lastSection)
                        val ws = CourseInput.weeks(weeks)
                        val conflict = ScheduleData.COURSES.any {
                            it.day == selectedDay &&
                                it.first <= lastSection &&
                                it.last >= firstSection &&
                                it.weeks.any { w -> ws.contains(w) }
                        }
                        SchoolData.addCustom(
                            context,
                            name,
                            teacher,
                            room,
                            selectedDay,
                            firstSection,
                            lastSection,
                            weeks,
                        )
                        revision++
                        onChanged()
                        name = ""
                        if (conflict) "已添加；与已有课程时间重叠，请核对。" else "已添加，课表和小部件已更新。"
                    } catch (e: IllegalArgumentException) {
                        e.message ?: "请检查输入"
                    }
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                },
                modifier = Modifier.fillMaxWidth(),
                role = GlassDialogButtonRole.Primary,
            ) {
                Text("保存课程")
            }

            SmallTitle(text = "已添加的自建课程")
            val saved = remember(revision) { SchoolData.custom(context) }
            if (saved.length() == 0) {
                Text(
                    "还没有自建课程。",
                    fontSize = 14.sp,
                    color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            } else {
                for (i in 0 until saved.length()) {
                    val row = saved.getJSONObject(i)
                    GlassCard(insideMargin = PaddingValues(16.dp), colors = appGlassCardColors()) {
                        Text(row.getString("name"), fontWeight = FontWeight.SemiBold)
                        Text(
                            "星期${days[(row.getInt("day") - 1).coerceIn(0, 6)]} · 第 ${row.getInt("first")}–${row.getInt("last")} 节 · ${row.getString("room").ifBlank { "未填教室" }}",
                            fontSize = 13.sp,
                            color = colors.onSurfaceVariantSummary,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        Text(
                            "周次 ${row.getJSONArray("weeks")}",
                            fontSize = 12.sp,
                            color = colors.onSurfaceVariantSummary,
                            modifier = Modifier.padding(top = 2.dp, bottom = 10.dp),
                        )
                        GlassDialogButton(
                            onClick = {
                                SchoolData.deleteCustom(context, i)
                                revision++
                                onChanged()
                                scope.launch { snackbarHostState.showSnackbar("课程已删除") }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            role = GlassDialogButtonRole.Normal,
                        ) {
                            Text("删除此课程")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionStepper(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, fontSize = 13.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassDialogButton(
                onClick = { if (value > min) onChange(value - 1) },
                enabled = value > min,
                role = GlassDialogButtonRole.Normal,
                modifier = Modifier.size(40.dp),
                minWidth = 40.dp,
                minHeight = 40.dp,
                insideMargin = PaddingValues(0.dp),
            ) {
                Text("−", fontSize = 16.sp, style = centeredTextStyle, maxLines = 1, softWrap = false)
            }
            Text(
                "第 $value 节",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                style = centeredTextStyle,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.weight(1f),
            )
            GlassDialogButton(
                onClick = { if (value < max) onChange(value + 1) },
                enabled = value < max,
                role = GlassDialogButtonRole.Normal,
                modifier = Modifier.size(40.dp),
                minWidth = 40.dp,
                minHeight = 40.dp,
                insideMargin = PaddingValues(0.dp),
            ) {
                Text("+", fontSize = 16.sp, style = centeredTextStyle, maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            label,
            Modifier.width(40.dp),
            fontSize = 14.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Text(value, Modifier.weight(1f), fontSize = 15.sp)
    }
}

/** 高可读莫奈莫卡龙实色课程卡片（保持不透明与清晰文字对比度）。 */
@Composable
private fun CourseCard(
    course: ScheduleData.Course,
    tone: CourseTone,
    compact: Boolean,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { role = Role.Button },
        insideMargin = PaddingValues(18.dp),
        colors = CardDefaults.defaultColors(
            color = tone.container,
            contentColor = tone.onContainer,
        ),
        pressFeedbackType = PressFeedbackType.Sink,
        onClick = onClick,
    ) {
        Box(
            Modifier
                .width(24.dp)
                .height(3.dp)
                .background(tone.accent),
        )
        Text(
            course.displayName(),
            fontWeight = FontWeight.SemiBold,
            fontSize = if (compact) 15.sp else 16.sp,
            color = tone.onContainer,
            modifier = Modifier.padding(top = 10.dp, bottom = 6.dp),
        )
        if (!compact && course.teacher.isNotBlank()) {
            Text(
                course.teacher,
                fontSize = 13.sp,
                color = tone.onContainer.copy(alpha = 0.82f),
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
        if (course.room.isNotBlank()) {
            Text(
                course.room,
                fontSize = 13.sp,
                color = tone.onContainer.copy(alpha = 0.82f),
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
        Text(
            course.time(),
            fontSize = 13.sp,
            color = tone.onContainer.copy(alpha = 0.78f),
        )
    }
}

private data class GridCourseSlot(
    val course: ScheduleData.Course,
    val colIdx: Int,
    val colCount: Int,
)

/** 将同一天内的课程按时间段重叠分组，冲突课程自动平分列宽，互不遮挡。 */
private fun layoutDayCourses(courses: List<ScheduleData.Course>): List<GridCourseSlot> {
    if (courses.isEmpty()) return emptyList()
    val sorted = courses.sortedWith(compareBy<ScheduleData.Course> { it.first }.thenBy { it.last })
    val result = mutableListOf<GridCourseSlot>()
    var cluster = mutableListOf<ScheduleData.Course>()
    var clusterEnd = 0
    fun flushCluster() {
        if (cluster.isEmpty()) return
        val columnEnds = mutableListOf<Int>()
        val assignedCols = IntArray(cluster.size)
        cluster.forEachIndexed { idx, c ->
            var placed = -1
            for (col in columnEnds.indices) {
                if (columnEnds[col] < c.first) {
                    columnEnds[col] = c.last
                    placed = col
                    break
                }
            }
            if (placed == -1) {
                placed = columnEnds.size
                columnEnds.add(c.last)
            }
            assignedCols[idx] = placed
        }
        val totalCols = columnEnds.size.coerceAtLeast(1)
        cluster.forEachIndexed { idx, c ->
            result.add(GridCourseSlot(c, assignedCols[idx], totalCols))
        }
        cluster = mutableListOf()
    }
    for (c in sorted) {
        if (cluster.isEmpty() || c.first <= clusterEnd) {
            cluster.add(c)
            if (c.last > clusterEnd) clusterEnd = c.last
        } else {
            flushCluster()
            cluster.add(c)
            clusterEnd = c.last
        }
    }
    flushCluster()
    return result
}

private val gridRoomParensRegex = Regex("[（(][^）)]*[）)]")
private val gridRoomDashRegex = Regex("\\s*[-—]+\\s*")

/** 为紧凑周课表精简教室名称，完整教室在课程详情页查看。 */
private fun shortRoomForGrid(room: String): String {
    val trimmed = room.trim()
    if (trimmed.isEmpty()) return ""
    val compact = trimmed
        .replace(gridRoomParensRegex, "")
        .replace("楼", "")
        .replace(gridRoomDashRegex, "")
        .replace(Regex("\\s+"), "")
    return compact.ifEmpty { trimmed }
}

/** 一页全览周课表：左侧时间轴 + 周一至周日七列等宽紧凑网格。 */
@Composable
private fun WeeklyGrid(
    week: Int,
    today: LocalDate,
    dark: Boolean,
    courseColorMap: Map<String, CourseTone>,
    coursePalette: List<CourseTone>,
    onCourse: (ScheduleData.Course) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val weekDates = remember(week) { (1..7).map { dateFor(week, it) } }
    val weekMonday = weekDates.first()
    val weekSlotsByDay = remember(week, ScheduleData.COURSES) {
        weekDates.map { d -> layoutDayCourses(ScheduleData.courses(d)) }
    }
    val maxPeriod = remember(weekSlotsByDay) {
        maxOf(10, weekSlotsByDay.flatten().maxOfOrNull { it.course.last } ?: 10).coerceAtMost(12)
    }
    val timeAxisWidth = 34.dp
    val slotHeight = 56.dp
    val totalHeight = slotHeight * maxPeriod
    val gridLineColor = colors.outline.copy(alpha = if (dark) 0.14f else 0.10f)

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
        colors = appGlassCardColors(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 顶部表头：左侧月份 + 周一到周日日期（当天高亮）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.width(timeAxisWidth),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "${weekMonday.monthValue}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = centeredTextStyle,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Text(
                        text = "月",
                        fontSize = 9.sp,
                        color = colors.onSurfaceVariantSummary,
                        style = centeredTextStyle,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                weekDates.forEachIndexed { idx, dDate ->
                    val isToday = dDate == today
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "周${days[idx]}",
                            fontSize = 11.sp,
                            fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isToday) colors.primary else colors.onSurface,
                            style = centeredTextStyle,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Text(
                            text = if (isToday) "今天" else "${dDate.monthValue}-${dDate.dayOfMonth}",
                            fontSize = 10.sp,
                            fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isToday) colors.primary else colors.onSurfaceVariantSummary,
                            style = centeredTextStyle,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            // 主体区域：左侧节次时间轴 + 右侧七列网格与跨节课程块
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.width(timeAxisWidth)) {
                    (1..maxPeriod).forEach { p ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(slotHeight),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = ScheduleData.STARTS[p - 1],
                                fontSize = 8.5.sp,
                                lineHeight = 10.sp,
                                color = colors.onSurfaceVariantSummary,
                                style = centeredTextStyle,
                                maxLines = 1,
                                softWrap = false,
                            )
                            Text(
                                text = "$p",
                                fontSize = 12.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                style = centeredTextStyle,
                                maxLines = 1,
                                softWrap = false,
                            )
                            Text(
                                text = ScheduleData.ENDS[p - 1],
                                fontSize = 8.5.sp,
                                lineHeight = 10.sp,
                                color = colors.onSurfaceVariantSummary,
                                style = centeredTextStyle,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(totalHeight),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 0.5.dp.toPx()
                        val colW = size.width / 7f
                        val rowH = size.height / maxPeriod
                        for (c in 0..7) {
                            val x = colW * c
                            drawLine(gridLineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = stroke)
                        }
                        for (r in 0..maxPeriod) {
                            val y = rowH * r
                            drawLine(gridLineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = stroke)
                        }
                    }

                    Row(modifier = Modifier.fillMaxSize()) {
                        weekSlotsByDay.forEach { daySlots ->
                            BoxWithConstraints(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            ) {
                                val dayWidth = maxWidth
                                daySlots.forEach { slot ->
                                    val c = slot.course
                                    val startPeriod = c.first.coerceIn(1, maxPeriod)
                                    val endPeriod = c.last.coerceIn(startPeriod, maxPeriod)
                                    val span = endPeriod - startPeriod + 1
                                    val blockWidth = dayWidth / slot.colCount
                                    val tone = courseColorMap[c.name.trim()]
                                        ?: fallbackCourseTone(c.name, coursePalette)
                                    val bg = tone.container
                                    val textColor = tone.onContainer
                                    val shortRoom = shortRoomForGrid(c.room)

                                    Box(
                                        modifier = Modifier
                                            .offset(
                                                x = blockWidth * slot.colIdx,
                                                y = slotHeight * (startPeriod - 1),
                                            )
                                            .width(blockWidth)
                                            .height(slotHeight * span)
                                            .padding(horizontal = 1.5.dp, vertical = 1.5.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(bg)
                                            .semantics {
                                                role = Role.Button
                                                contentDescription = "${c.name}，${c.room}，${c.time()}"
                                            }
                                            .clickable { onCourse(c) }
                                            .padding(horizontal = 2.dp, vertical = 3.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = c.displayName(),
                                                fontSize = 10.sp,
                                                lineHeight = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = textColor,
                                                textAlign = TextAlign.Center,
                                                maxLines = if (span >= 2) 3 else 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (span >= 2 && c.teacher.isNotBlank()) {
                                                Text(
                                                    text = c.teacher,
                                                    fontSize = 8.5.sp,
                                                    lineHeight = 10.sp,
                                                    color = textColor.copy(alpha = 0.82f),
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            if (shortRoom.isNotEmpty()) {
                                                Text(
                                                    text = shortRoom,
                                                    fontSize = 8.5.sp,
                                                    lineHeight = 10.sp,
                                                    color = textColor.copy(alpha = 0.86f),
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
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
    }
}

private class TextBlurCache(private val maximumRadius: Float) {
    private val effects = arrayOfNulls<androidx.compose.ui.graphics.RenderEffect>(33)
    fun effect(depth: Float): androidx.compose.ui.graphics.RenderEffect? {
        val step = (depth.coerceIn(0f, 1f) * 32).roundToInt()
        if (step == 0) return null
        return effects[step] ?: RenderEffect.createBlurEffect(
            maximumRadius * step / 32f,
            maximumRadius * step / 32f,
            Shader.TileMode.DECAL,
        ).asComposeRenderEffect().also { effects[step] = it }
    }
}

@Composable
private fun pageSwipe(enabled: Boolean, onSwipe: (Int) -> Unit): Modifier {
    val latest by rememberUpdatedState(onSwipe)
    val threshold = with(LocalDensity.current) { 56.dp.toPx() }
    return Modifier.pointerInput(enabled, threshold) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            var total = Offset.Zero
            var horizontal = false
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (event.changes.count { it.pressed } > 1 || change.isConsumed) break
                total = change.position - down.position
                if (!horizontal && total.getDistance() > viewConfiguration.touchSlop) {
                    if (abs(total.x) <= abs(total.y) * 1.35f) break
                    horizontal = true
                }
                if (horizontal) change.consume()
                if (!change.pressed) {
                    if (horizontal && abs(total.x) >= threshold) {
                        latest(if (total.x < 0f) 1 else -1)
                    }
                    break
                }
            }
        }
    }
}

private fun <S> AnimatedContentTransitionScope<S>.scheduleLayeredTransition(
    forward: Boolean,
    resizeOrder: Int,
    onSizeDirection: (Int) -> Unit,
): ContentTransform {
    val delay = if (resizeOrder > 0) 180 else 0
    val motion = tween<IntOffset>(500, delayMillis = delay, easing = FastOutSlowInEasing)
    val opacity = tween<Float>(500, delayMillis = delay, easing = FastOutSlowInEasing)
    val enter = if (forward) slideInHorizontally(motion) { it / 2 } + fadeIn(opacity) else fadeIn(opacity)
    val exit = if (forward) fadeOut(opacity) else slideOutHorizontally(motion) { it / 2 } + fadeOut(opacity)
    return (enter togetherWith exit).apply {
        targetContentZIndex = if (forward) 1f else -1f
    } using SizeTransform(
        clip = false,
        sizeAnimationSpec = { before, after ->
            val order = after.height.compareTo(before.height)
            onSizeDirection(order)
            if (order == 0) snap() else tween(220, delayMillis = if (order < 0) 500 else 0, easing = FastOutSlowInEasing)
        },
    )
}

private fun <S> AnimatedContentTransitionScope<S>.guideLayeredTransition(
    forward: Boolean,
): ContentTransform {
    val enter = if (forward) slideInHorizontally(tween(500, easing = FastOutSlowInEasing)) { it }
    else fadeIn(tween(240), initialAlpha = .75f)
    val exit = if (forward) fadeOut(tween(500), targetAlpha = .75f)
    else slideOutHorizontally(tween(500, easing = FastOutSlowInEasing)) { it }
    return (enter togetherWith exit).apply {
        targetContentZIndex = if (forward) 1f else -1f
    } using SizeTransform(clip = false)
}

@Composable
internal fun devicePageShape(progress: Float = 1f): RoundedCornerShape {
    val view = LocalView.current
    val density = LocalDensity.current
    var radii by remember(view) { mutableStateOf(List(4) { 0 }) }
    DisposableEffect(view) {
        fun update() {
            val insets = view.rootWindowInsets
            radii = listOf(
                android.view.RoundedCorner.POSITION_TOP_LEFT,
                android.view.RoundedCorner.POSITION_TOP_RIGHT,
                android.view.RoundedCorner.POSITION_BOTTOM_RIGHT,
                android.view.RoundedCorner.POSITION_BOTTOM_LEFT,
            ).map { insets?.getRoundedCorner(it)?.radius ?: 0 }
        }
        val listener = android.view.View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> update() }
        view.addOnLayoutChangeListener(listener)
        view.post { update() }
        onDispose { view.removeOnLayoutChangeListener(listener) }
    }
    fun corner(index: Int) = with(density) {
        val actual = if (radii[index] > 0) radii[index].toDp() else 40.dp
        28.dp + (actual - 28.dp) * progress.coerceIn(0f, 1f)
    }
    return RoundedCornerShape(
        topStart = corner(0),
        topEnd = corner(1),
        bottomEnd = corner(2),
        bottomStart = corner(3),
    )
}

@Composable
internal fun depthSurface(
    depth: Float,
    deviceCorners: Boolean = true,
    castShadow: Boolean = true,
): Modifier {
    val density = LocalDensity.current
    val pageShape = if (deviceCorners) devicePageShape(1f - depth) else RoundedCornerShape(CardDefaults.CornerRadius)
    val amount = (depth.coerceIn(0f, 1f) * 20).roundToInt() / 20f
    val effect = remember(amount, density) {
        if (amount > 0f) {
            RenderEffect.createBlurEffect(
                with(density) { (14.dp * amount).toPx() },
                with(density) { (14.dp * amount).toPx() },
                Shader.TileMode.CLAMP,
            ).asComposeRenderEffect()
        } else {
            null
        }
    }
    return Modifier.graphicsLayer {
        scaleX = 1f - .06f * depth
        scaleY = scaleX
        shape = pageShape
        clip = true
        shadowElevation = if (castShadow) with(density) { (24.dp + 20.dp * depth).toPx() } else 0f
        ambientShadowColor = Color(0xFF353D49).copy(alpha = .75f)
        spotShadowColor = Color(0xFF353D49).copy(alpha = .95f)
        renderEffect = effect
    }
}

internal fun Modifier.blockMotionInput() = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial).consume()
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            event.changes.forEach { it.consume() }
        } while (event.changes.any { it.pressed })
    }
}

private fun InputStream.readBytesLimited(): ByteArray {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val count = read(buffer)
        if (count < 0) break
        if (out.size() + count > 4 * 1024 * 1024) {
            throw IllegalArgumentException("备份文件不能超过4MB")
        }
        out.write(buffer, 0, count)
    }
    return out.toByteArray()
}
