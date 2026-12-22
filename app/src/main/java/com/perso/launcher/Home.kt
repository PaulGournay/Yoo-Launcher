@file:OptIn(ExperimentalFoundationApi::class)

package com.perso.launcher

import androidx.compose.foundation.isSystemInDarkTheme
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.provider.AlarmClock
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.Density
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.basicMarquee
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandHorizontally
import kotlin.math.sign
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.ceil
import kotlin.math.floor
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.max
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberUpdatedState
import kotlin.math.min
import androidx.compose.ui.unit.min
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.text.drawText
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.ui.zIndex
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.exp
import kotlin.math.roundToInt

private val RailItemHeight = 20.8.dp
private val RailEdgeGap = 14.dp
private val RailTouchWidth = 44.dp
private val RailLetterInset = 15.dp
private val RailBottomGap = 43.dp
private val ListTop = 268.dp
private val RailWideGap = 8.dp
private val WideListTop = 16.dp
private val WideListWidth = 560.dp
private val WideWidgetWidth = 560.dp
private val SideInsets @Composable get() = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
private val BarInsets @Composable get() = WindowInsets.systemBars.union(WindowInsets.displayCutout)
private val WideTopInsets @Composable get() = BarInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
private const val PullResistance = 0.4f
private const val STAR = "★"
private const val FOLDERS = "◇"
private const val LAUNCHER = "○"
private const val HomeHint =
    "Glisse sur les lettres à droite pour tes applis.\nAppui long sur l'écran pour les réglages, les favoris et tous les gestes."

private sealed interface SectionRow { val key: String }
private class AppSectionRow(val app: AppEntry) : SectionRow { override val key get() = "a:" + app.key }
private class FolderSectionRow(val folder: Folder) : SectionRow { override val key get() = "f:" + folder.id }
private class ActionSectionRow(override val key: String, val label: String, val onClick: () -> Unit) : SectionRow
private class Section(val key: String, val title: String, val rows: List<SectionRow>)

@Composable
fun Home(vm: LauncherViewModel, covered: Boolean, onAppMenu: (AppEntry) -> Unit, onFolderMenu: (String) -> Unit, onSettings: () -> Unit, onWidgetMenu: () -> Unit) {
    val themeInk = LocalInk.current
    val resumed by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val media = vm.media
    val cloud = vm.cloudShown
    val art = remember(media?.title, media?.artist, media?.art != null) { media?.art }
    var cloudArt by remember { mutableStateOf<ImageBitmap?>(null) }
    if (cloud) cloudArt = art
    val palette by rememberArtworkPalette(cloudArt)
    val dark = isSystemInDarkTheme()
    val homeInk = when {
        cloud -> if (dark) Color.White else CloudInkLight
        vm.sleeping -> Color.White
        else -> themeInk
    }
    val ink by animateColorAsState(homeInk, tween(600), label = "homeInk")
    // Sur la pochette animée, une horloge de la même couleur se confondrait avec le fond.
    val tintedClock = cloud && vm.musicBackground == MusicBackground.CLOUD
    val clockInk by animateColorAsState(if (tintedClock) clockColorOf(palette, dark) else homeInk, tween(600), label = "clockInk")

    LaunchedEffect(Unit) {
        while (true) {
            vm.refreshSleep()
            if (resumed.isAtLeast(Lifecycle.State.RESUMED)) vm.refreshSocialTime()
            delay(60_000 - System.currentTimeMillis() % 60_000)
        }
    }

    CompositionLocalProvider(LocalInk provides ink, LocalClockInk provides clockInk, LocalHalo provides (vm.bouquet != null)) {
        Box(Modifier.fillMaxSize()) {
            vm.bouquet?.let { HomeBouquet(it, running = !covered && !vm.touching && resumed.isAtLeast(Lifecycle.State.RESUMED), wilt = vm.wilt, vivid = vm.wiltOn, demo = vm.wiltDemo) }
            AnimatedVisibility(vm.sleeping, enter = fadeIn(tween(600)), exit = fadeOut(tween(600))) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.65f)))
            }
            AnimatedVisibility(cloud, enter = fadeIn(tween(600)), exit = fadeOut(tween(600))) {
                val running = cloud && !covered && !vm.touching && resumed.isAtLeast(Lifecycle.State.RESUMED)
                MusicBackdrop(vm.musicBackground, cloudArt, palette, running, dark)
            }
            HomeLayers(vm, onAppMenu, onFolderMenu, onSettings, onWidgetMenu)
        }
    }
}

@Composable
private fun HomeLayers(vm: LauncherViewModel, onAppMenu: (AppEntry) -> Unit, onFolderMenu: (String) -> Unit, onSettings: () -> Unit, onWidgetMenu: () -> Unit) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val swipeThreshold = with(density) { 48.dp.toPx() }
    val flingMin = with(density) { 16.dp.toPx() }
    val flingVelocity = with(density) { 400.dp.toPx() }
    val dp = density.density
    val baseDepth = 93f * dp
    val maxDepth = 275f * dp
    val letterX = with(density) { (RailTouchWidth - RailLetterInset).toPx() }
    val wide = LocalWide.current
    val grid = rememberLazyGridState()
    var rootHeight by remember { mutableIntStateOf(0) }
    val barsHeight = BarInsets.getTop(density) + BarInsets.getBottom(density)

    var scrubbing by remember { mutableStateOf(false) }
    var scrubKey by remember { mutableStateOf<String?>(null) }
    var fingerX by remember { mutableFloatStateOf(0f) }
    var fingerY by remember { mutableFloatStateOf(0f) }
    var railCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val wave = remember { Animatable(0f) }
    val bubbleAlpha = remember { Animatable(0f) }
    val pull = remember { Animatable(0f) }

    val sections = remember(vm.sections, vm.folders, vm.recentApps, onSettings) {
        buildList {
            vm.sections.forEach { (letter, apps) -> add(Section(letter, letter, apps.map(::AppSectionRow))) }
            if (vm.folders.isNotEmpty()) add(Section(FOLDERS, "Dossiers", vm.folders.map(::FolderSectionRow)))
            add(
                Section(
                    LAUNCHER,
                    "Launcher",
                    vm.recentApps.map(::AppSectionRow) + ActionSectionRow("settings", "Réglages du launcher", onSettings),
                )
            )
        }
    }
    val items = remember(sections) { listOf(STAR) + sections.map { it.key } }
    val letter = if (scrubbing) scrubKey else vm.pinnedLetter
    val railItem = if (wide) with(density) { ((rootHeight - barsHeight).toDp() - RailWideGap * 2) / items.size }.coerceAtLeast(0.dp) else RailItemHeight
    val itemH = with(density) { railItem.toPx() }
    val glyphScale = min(1f, railItem / RailItemHeight)

    BackHandler(enabled = vm.pinnedLetter != null) { vm.pinnedLetter = null }
    LaunchedEffect(vm.homePresses) { if (wide) grid.scrollToItem(0) }

    Box(Modifier.fillMaxSize().onSizeChanged { rootHeight = it.height }) {
        val homeAlpha = animateFloatAsState(if (letter == null) 1f else 0f, tween(250), label = "home")
        val homeVisible by remember { derivedStateOf { homeAlpha.value > 0f } }
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = homeAlpha.value }
                .then(
                    if (letter != null) Modifier else Modifier.described("Accueil").actions(
                        "Rechercher" to { vm.openDrawer(focusSearch = true) },
                        "Notifications" to { expandNotifications(context) },
                        "Réglages du launcher" to onSettings,
                    ),
                )
                .pointerInput(letter == null, vm.movingWidget) {
                    if (vm.movingWidget) detectTapGestures { vm.finishMovingWidget() }
                    else if (letter == null) detectTapGestures(onLongPress = { onSettings() })
                }
                .pointerInput(vm.movingWidget) {
                    if (vm.movingWidget) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val tracker = VelocityTracker()
                        tracker.addPosition(down.uptimeMillis, down.position)
                        val slop = viewConfiguration.touchSlop
                        var pulling = false
                        while (true) {
                            val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                            if (!pulling && change.isConsumed) break
                            tracker.addPosition(change.uptimeMillis, change.position)
                            val dx = change.position.x - down.position.x
                            val dy = change.position.y - down.position.y
                            if (!pulling) {
                                if (!change.pressed) break
                                if (change.uptimeMillis - down.uptimeMillis > viewConfiguration.longPressTimeoutMillis) break
                                if (abs(dx) > slop && abs(dx) > abs(dy)) break
                                if (abs(dy) <= slop && abs(dx) <= slop) continue
                                if (wide && (if (dy < 0) grid.canScrollForward else grid.canScrollBackward)) break
                                pulling = true
                            }
                            change.consume()
                            if (change.pressed) {
                                scope.launch { pull.snapTo(dy * PullResistance) }
                                continue
                            }
                            val vy = tracker.calculateVelocity().y
                            val up = dy < -swipeThreshold || (dy < -flingMin && vy < -flingVelocity)
                            val downSwipe = dy > swipeThreshold || (dy > flingMin && vy > flingVelocity)
                            if (up || downSwipe) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (up) {
                                vm.openDrawer(focusSearch = true)
                                scope.launch { pull.animateTo(0f, tween(250)) }
                            } else {
                                if (downSwipe) expandNotifications(context)
                                scope.launch { pull.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium)) }
                            }
                            break
                        }
                    }
                },
        ) {
            if (homeVisible) {
                Box(Modifier.graphicsLayer { translationY = pull.value }) {
                    if (wide) WideHomeContent(vm, grid, onAppMenu, onFolderMenu, onWidgetMenu) else HomeContent(vm, onAppMenu, onFolderMenu, onWidgetMenu)
                }
            }
        }

        var shownLetter by remember { mutableStateOf(letter) }
        if (letter != null) shownLetter = letter
        AnimatedVisibility(
            visible = letter != null,
            enter = fadeIn(tween(250)) + slideInVertically(spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow)) {
                (35f * dp).roundToInt()
            },
            exit = fadeOut(tween(200)),
            modifier = Modifier.padding(end = RailTouchWidth + RailEdgeGap),
        ) {
            shownLetter?.let { selected ->
                SectionList(
                    vm,
                    sections,
                    selected,
                    othersVisible = !scrubbing && vm.pinnedLetter != null,
                    wide = wide,
                    onAppMenu = onAppMenu,
                    onFolderMenu = onFolderMenu,
                )
            }
        }

        AnimatedVisibility(
            visible = vm.pinnedLetter != null && !scrubbing,
            enter = fadeIn(tween(190)),
            exit = fadeOut(tween(120)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = RailTouchWidth + RailEdgeGap + 8.dp, bottom = RailBottomGap),
        ) {
            Box(
                Modifier
                    .size(52.dp)
                    .shadow(6.dp, CircleShape)
                    .background(paperColor(), CircleShape)
                    .clip(CircleShape)
                    .clickable { vm.openDrawer(focusSearch = true) }
                    .described("Rechercher"),
                contentAlignment = Alignment.Center,
            ) { Glyph(Modifier.size(20.dp)) { drawMagnifier(it) } }
        }

        if (vm.movingWidget) {
            MoveBar(
                vm,
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 12.dp, end = RailTouchWidth + RailEdgeGap, bottom = 16.dp),
            )
        }

        Box(
            Modifier
                .then(
                    if (wide) {
                        Modifier.align(Alignment.TopEnd).windowInsetsPadding(WideTopInsets).padding(top = RailWideGap, end = RailEdgeGap)
                    } else {
                        Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(bottom = RailBottomGap, end = RailEdgeGap)
                    },
                )
                .width(RailTouchWidth)
                .height(railItem * items.size)
                .systemGestureExclusion()
                .onGloballyPositioned { railCoords = it }
                .clearAndSetSemantics {
                    contentDescription = "Barre de lettres"
                    customActions = items.map { item ->
                        val name = when (item) {
                            STAR -> "Favoris"
                            FOLDERS -> "Dossiers"
                            LAUNCHER -> "Launcher"
                            else -> "Applis en $item"
                        }
                        CustomAccessibilityAction(name) { vm.pinnedLetter = item.takeIf { it != STAR }; true }
                    }
                }
                .pointerInput(items) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        scrubbing = true
                        scope.launch { wave.animateTo(1f, tween(150, easing = LinearOutSlowInEasing)) }
                        scope.launch { bubbleAlpha.animateTo(1f, tween(120)) }
                        var current: String? = null

                        fun update(p: Offset) {
                            fingerX = p.x
                            fingerY = p.y
                            val item = items[(p.y / itemH).toInt().coerceIn(0, items.lastIndex)]
                            if (item != current) {
                                current = item
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scrubKey = item.takeIf { it != STAR }
                            }
                        }

                        update(down.position)
                        while (true) {
                            val change = awaitPointerEvent().changes.first()
                            if (!change.pressed) break
                            update(change.position)
                            change.consume()
                        }

                        vm.pinnedLetter = current.takeIf { it != STAR }
                        scrubbing = false
                        scope.launch { bubbleAlpha.snapTo(0f) }
                        scope.launch { wave.animateTo(0f, tween(130, easing = FastOutLinearInEasing)) }
                    }
                },
        ) {
            val ink = LocalInk.current.copy(alpha = 0.9f)
            items.forEachIndexed { i, item ->
                Box(
                    Modifier
                        .offset {
                            val reach = (baseDepth + (letterX - fingerX)).coerceIn(baseDepth * 0.8f, maxDepth)
                            val d = i * itemH + itemH / 2 - fingerY
                            val dx = -reach * wave.value * exp(-(d * d) / (200f * dp * reach))
                            IntOffset((letterX - itemH / 2 + dx).roundToInt(), (i * itemH).roundToInt())
                        }
                        .size(railItem),
                    contentAlignment = Alignment.Center,
                ) {
                    when (item) {
                        STAR -> Glyph(Modifier.size(16.dp * glyphScale)) { drawStar(it) }
                        FOLDERS -> Glyph(Modifier.size(13.dp * glyphScale)) { drawDiamond(it) }
                        LAUNCHER -> Glyph(Modifier.size(14.dp * glyphScale)) { drawGear(it) }
                        else -> Text(item, color = ink, fontSize = 16.sp * glyphScale, fontWeight = FontWeight.Normal, softWrap = false)
                    }
                }
            }
        }

        val bubbleVisible by remember { derivedStateOf { bubbleAlpha.value > 0f } }
        val coords = railCoords
        if (bubbleVisible && coords != null) {
            Box(
                Modifier
                    .offset {
                        val bubble = 44f * dp
                        val origin = coords.positionInRoot()
                        val x = (origin.x + fingerX - 129f * dp).coerceAtLeast(14f * dp + bubble / 2) - bubble / 2
                        val y = origin.y + fingerY - bubble / 2
                        IntOffset(x.roundToInt(), y.roundToInt())
                    }
                    .graphicsLayer { alpha = bubbleAlpha.value }
                    .size(44.dp)
                    .shadow(7.dp, CircleShape)
                    .background(paperColor(), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                when (val key = scrubKey) {
                    null -> Glyph(Modifier.size(20.dp)) { drawStar(it) }
                    FOLDERS -> Glyph(Modifier.size(18.dp)) { drawDiamond(it) }
                    LAUNCHER -> Glyph(Modifier.size(20.dp)) { drawGear(it) }
                    else -> Text(key, color = Color(0xFF767676), fontSize = 22.sp)
                }
            }
        }
    }
}

@Composable
private fun SectionList(
    vm: LauncherViewModel,
    sections: List<Section>,
    selected: String,
    othersVisible: Boolean,
    wide: Boolean,
    onAppMenu: (AppEntry) -> Unit,
    onFolderMenu: (String) -> Unit,
) {
    val listState = rememberLazyListState()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val othersAlpha = animateFloatAsState(if (othersVisible) 1f else 0f, tween(190), label = "others")
    val headerIndex = remember(sections) {
        var index = 0
        sections.associate { section -> (section.key to index).also { index += 1 + section.rows.size } }
    }
    LaunchedEffect(selected, headerIndex) { headerIndex[selected]?.let { listState.scrollToItem(it) } }

    LazyColumn(
        state = listState,
        userScrollEnabled = othersVisible,
        contentPadding = PaddingValues(top = if (wide) WideListTop else ListTop - statusTop, bottom = 160.dp),
        modifier = Modifier.fillMaxSize().then(if (wide) Modifier.windowInsetsPadding(WideTopInsets).widthIn(max = WideListWidth) else Modifier.statusBarsPadding()),
    ) {
        sections.forEach { section ->
            val fade = if (section.key == selected) Modifier else Modifier.graphicsLayer { alpha = othersAlpha.value }
            item(key = "h:" + section.key) {
                Text(
                    section.title,
                    color = LocalInk.current.copy(alpha = 0.85f),
                    fontSize = 18.sp,
                    modifier = fade.padding(start = 49.dp, top = 8.dp, bottom = 4.dp),
                )
            }
            items(section.rows, key = { section.key + it.key }) { row ->
                Box(fade) {
                    when (row) {
                        is AppSectionRow -> AppRow(row.app, vm.iconStyle, big = true, onClick = { vm.launch(row.app) }, onLongClick = { onAppMenu(row.app) })
                        is FolderSectionRow -> FolderRow(vm, row.folder, big = true, onLongClick = { onFolderMenu(row.folder.id) })
                        is ActionSectionRow -> ItemRow(row.label, true, true, onClick = row.onClick, onLongClick = row.onClick) {
                            Glyph(Modifier.size(it)) { c -> drawGear(c) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeContent(vm: LauncherViewModel, onAppMenu: (AppEntry) -> Unit, onFolderMenu: (String) -> Unit, onWidgetMenu: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(top = if (vm.mediaPlacement == MediaPlacement.BESIDE) 0.dp else 8.dp),
    ) {
        Spacer(Modifier.height(vm.widgetOffset.dp))
        Widget(vm, onWidgetMenu)
        var free by remember { mutableIntStateOf(0) }
        Column(Modifier.weight(1f).padding(end = RailTouchWidth + RailEdgeGap)) {
        if (vm.shownMusicApps.isNotEmpty()) {
            Row(Modifier.padding(start = 28.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Glyph(Modifier.size(14.dp)) { drawHeadphones(it) }
                Text("  Applis de musique", color = LocalInk.current.copy(alpha = 0.6f), fontSize = 13.sp)
            }
            vm.shownMusicApps.forEach { app ->
                AppRow(app, vm.iconStyle, big = true, onClick = { vm.launch(app) }, onLongClick = { onAppMenu(app) })
            }
        }
        Box(Modifier.fillMaxWidth().height((vm.favoritesGap - FavoritesPadding).coerceAtLeast(0f).dp)) {
            if (vm.movingWidget) GapHandle(vm, free, Modifier.align(Alignment.TopCenter))
        }
        if (vm.favoriteItems.isEmpty() && vm.shownMusicApps.isEmpty()) {
            Text(
                HomeHint,
                color = LocalInk.current.copy(alpha = 0.7f),
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 28.dp),
            )
        }
        val favorites = vm.homeFavorites
        val listState = rememberLazyListState()
        val reorder = rememberReorderState(
            listState,
            favorites.map { it.key },
            autoScroll = false,
            onHold = { key ->
                when (val item = vm.homeFavorites.firstOrNull { it.key == key }) {
                    is AppItem -> onAppMenu(item.app)
                    is FolderItem -> onFolderMenu(item.folder.id)
                    null -> {}
                }
            },
            onReorder = vm::reorderFavorites,
        )
        val haptic = LocalHapticFeedback.current
        val suggestion = vm.homeSuggestion
        BoxWithConstraints(Modifier.weight(1f)) {
            val rows = favorites.size + if (suggestion != null) 1 else 0
            val limit = if (rows == 0) MaxFavoriteSize else with(LocalDensity.current) {
                val room = maxHeight.toPx() - (min(vm.favoritesGap, FavoritesPadding) + FavoritesPadding).dp.toPx() - rows
                (floor(room / (rows * BigRowHeight.toPx()) * 20) / 20).coerceIn(1f, MaxFavoriteSize)
            }
            SideEffect { vm.favoriteSizeLimit = limit }
            val icon = min(vm.favoriteIconSize, limit)
            val label = min(vm.favoriteLabelSize, limit)
            Column(Modifier.fillMaxSize()) {
                LazyColumn(state = listState, userScrollEnabled = false, contentPadding = PaddingValues(top = min(vm.favoritesGap, FavoritesPadding).dp, bottom = FavoritesPadding.dp)) {
                    items(reorder.arrange(favorites) { it.key }, key = { it.key }) { item ->
                        val lift = reorder.liftOf(item.key)
                        var bounds by remember { mutableStateOf(Rect.Zero) }
                        val popup = if (vm.popupOnSwipe && item is AppItem) {
                            Modifier
                                .onGloballyPositioned { bounds = it.boundsInRoot() }
                                .swipeRight(item) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    vm.openAppPopup(item.app, bounds)
                                }
                        } else {
                            Modifier
                        }
                        val menu = when (item) {
                            is AppItem -> Modifier.actions(
                                "Options" to { onAppMenu(item.app) },
                                "Raccourcis" to { vm.openAppPopup(item.app, bounds) },
                            )
                            is FolderItem -> Modifier.actions("Options" to { onFolderMenu(item.folder.id) })
                        }
                        Box(reorderableItem(reorder, item.key).then(popup)) {
                            when (item) {
                                is AppItem -> AppRow(item.app, vm.iconStyle, big = true, onClick = { vm.launch(item.app) }, onLongClick = null, modifier = menu, lift = lift, iconScale = icon, labelScale = label)
                                is FolderItem -> FolderRow(vm, item.folder, big = true, onLongClick = null, modifier = menu, lift = lift, iconScale = icon, labelScale = label)
                            }
                        }
                    }
                }
                suggestion?.let { app ->
                    AppRow(app, vm.iconStyle, big = true, onClick = { vm.launch(app) }, onLongClick = { onAppMenu(app) }, iconScale = icon, labelScale = label)
                }
                Spacer(Modifier.weight(1f).onSizeChanged { free = it.height })
            }
        }
        }
    }
}

@Composable
private fun WideHomeContent(vm: LauncherViewModel, grid: LazyGridState, onAppMenu: (AppEntry) -> Unit, onFolderMenu: (String) -> Unit, onWidgetMenu: () -> Unit) {
    val ink = LocalInk.current
    val haptic = LocalHapticFeedback.current
    val favorites = vm.homeFavorites
    val reorder = rememberGridReorderState(
        grid,
        favorites.map { it.key },
        onHold = { key ->
            when (val item = vm.homeFavorites.firstOrNull { it.key == key }) {
                is AppItem -> onAppMenu(item.app)
                is FolderItem -> onFolderMenu(item.folder.id)
                null -> {}
            }
        },
        onReorder = vm::reorderFavorites,
    )
    SideEffect { vm.favoriteSizeLimit = MaxFavoriteSize }
    val bars = WindowInsets.systemBars.asPaddingValues()
    val full: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        state = grid,
        contentPadding = PaddingValues(
            top = bars.calculateTopPadding() + if (vm.mediaPlacement == MediaPlacement.BESIDE) 0.dp else 8.dp,
            bottom = bars.calculateBottomPadding() + FavoritesPadding.dp,
        ),
        modifier = Modifier.fillMaxSize().windowInsetsPadding(SideInsets).padding(end = RailTouchWidth + RailEdgeGap),
    ) {
        item(key = "widget", span = full) {
            Column {
                Spacer(Modifier.height(vm.widgetOffset.dp))
                Box(if (vm.mediaPlacement == MediaPlacement.BESIDE) Modifier.fillMaxWidth() else Modifier.widthIn(max = WideWidgetWidth)) { Widget(vm, onWidgetMenu, railInside = false) }
            }
        }
        if (vm.shownMusicApps.isNotEmpty()) {
            item(key = "musicTitle", span = full) {
                Row(Modifier.padding(start = 28.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Glyph(Modifier.size(14.dp)) { drawHeadphones(it) }
                    Text("  Applis de musique", color = ink.copy(alpha = 0.6f), fontSize = 13.sp)
                }
            }
            items(vm.shownMusicApps, key = { "music:" + it.key }) { app ->
                WideCell { AppRow(app, vm.iconStyle, big = true, onClick = { vm.launch(app) }, onLongClick = { onAppMenu(app) }) }
            }
        }
        item(key = "gap", span = full) {
            Box(Modifier.fillMaxWidth().height(vm.favoritesGap.dp)) {
                if (vm.movingWidget) GapHandle(vm, Int.MAX_VALUE / 4, Modifier.align(Alignment.TopCenter))
            }
        }
        if (vm.favoriteItems.isEmpty() && vm.shownMusicApps.isEmpty()) {
            item(key = "hint", span = full) {
                Text(
                    HomeHint,
                    color = ink.copy(alpha = 0.7f),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 28.dp),
                )
            }
        }
        items(reorder.arrange(favorites) { it.key }, key = { it.key }) { item ->
            val lift = reorder.liftOf(item.key)
            var bounds by remember { mutableStateOf(Rect.Zero) }
            val popup = if (vm.popupOnSwipe && item is AppItem) {
                Modifier
                    .onGloballyPositioned { bounds = it.boundsInRoot() }
                    .swipeRight(item) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        vm.openAppPopup(item.app, bounds)
                    }
            } else {
                Modifier
            }
            Box(
                Modifier
                    .zIndex(if (reorder.isLifted(item.key)) 1f else 0f)
                    .animateItem(
                        fadeInSpec = null,
                        placementSpec = if (reorder.isLifted(item.key)) null else spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset.VisibilityThreshold),
                        fadeOutSpec = null,
                    ),
            ) {
                Box(
                    Modifier
                        .width(IntrinsicSize.Max)
                        .gridReorderGesture(reorder, item.key)
                        .then(popup)
                        .graphicsLayer {
                            val o = reorder.offsetOf(item.key)
                            translationX = o.x
                            translationY = o.y
                        },
                ) {
                    when (item) {
                        is AppItem -> AppRow(item.app, vm.iconStyle, big = true, onClick = { vm.launch(item.app) }, onLongClick = null, modifier = Modifier.actions("Options" to { onAppMenu(item.app) }), lift = lift, iconScale = vm.favoriteIconSize, labelScale = vm.favoriteLabelSize)
                        is FolderItem -> FolderRow(vm, item.folder, big = true, onLongClick = null, modifier = Modifier.actions("Options" to { onFolderMenu(item.folder.id) }), lift = lift, iconScale = vm.favoriteIconSize, labelScale = vm.favoriteLabelSize)
                    }
                }
            }
        }
        vm.homeSuggestion?.let { app ->
            item(key = "suggestion:" + app.key) {
                WideCell { AppRow(app, vm.iconStyle, big = true, onClick = { vm.launch(app) }, onLongClick = { onAppMenu(app) }, iconScale = vm.favoriteIconSize, labelScale = vm.favoriteLabelSize) }
            }
        }
    }
}

/** Une case de la grille qui ne prend que la largeur de son contenu : l'appui long à côté ouvre les réglages. */
@Composable
private fun WideCell(content: @Composable () -> Unit) {
    Box(Modifier.width(IntrinsicSize.Max)) { content() }
}

/** Contenu d'exemple pour les aperçus des réglages, à la place de la musique, de l'événement et du mode dodo réels. */
internal class WidgetDemo(val media: MediaInfo?, val event: EventInfo?, val sleeping: Boolean)

@Composable
internal fun Widget(vm: LauncherViewModel, onWidgetMenu: () -> Unit, railInside: Boolean = true, demo: WidgetDemo? = null) {
    val media = if (demo != null) demo.media else vm.media.takeIf { vm.showMedia && vm.mediaAccess }
    val mediaShown = media != null && (demo != null || !vm.mediaDismissed)
    val sleeping = demo?.sleeping ?: vm.sleeping
    val event = if (demo != null) demo.event else vm.event
    val density = LocalDensity.current
    val drag = Modifier.pointerInput(vm.movingWidget) {
        if (vm.movingWidget) detectVerticalDragGestures { change, dy ->
            change.consume()
            vm.moveWidget((vm.widgetOffset + dy / density.density).coerceIn(0f, MaxWidgetOffset))
        }
    }
    val frames = remember { WidgetFrames() }
    val editing = frames.takeIf { vm.movingWidget }
    val inset = if (vm.mediaPlacement == MediaPlacement.BESIDE) 0.dp else 28.dp
    Column(
        Modifier
            .then(if (editing != null) Modifier.resizeFrames(vm, editing) else Modifier)
            .then(drag),
    ) {
        if (vm.mediaPlacement == MediaPlacement.BESIDE) {
            var columnHeight by remember { mutableIntStateOf(0) }
            var clockInkTop by remember { mutableFloatStateOf(0f) }
            var dateGap by remember { mutableFloatStateOf(0f) }
            var eventGap by remember { mutableFloatStateOf(0f) }
            val bottomGap = (if (event != null) eventGap else dateGap) + 4f * density.density
            val wants = remember { WidgetWants() }
            SideEffect {
                if (!sleeping) wants.sleep = 0f
            }
            Layout(
                content = {
                    Column(Modifier.onSizeChanged { columnHeight = it.height }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.framed(editing, WidgetPart.CLOCK, inset)) {
                            Clock(
                                vm, onWidgetMenu, scale = (if (mediaShown) 0.8f else 1f) * vm.clockSize, trim = true,
                                onWant = { wants.clock = it }, onFit = { editing.report(WidgetPart.CLOCK, vm.clockSize, it) },
                            ) { clockInkTop = it.coerceAtLeast(0f) }
                        }
                        if (sleeping) Box(Modifier.onSizeChanged { wants.sleep = it.width.toFloat() }) { SleepLine(compact = true) }
                        Box(Modifier.framed(editing, WidgetPart.DATE, inset)) {
                            InfoLine(vm, onWidgetMenu, compact = true, onWant = { wants.date = it }, onFit = { editing.report(WidgetPart.DATE, vm.dateSize, it) }) { dateGap = it }
                        }
                        event?.let {
                            Box(Modifier.framed(editing, WidgetPart.EVENT, inset)) {
                                EventLine(vm, it, onWidgetMenu, compact = true, onFit = { r -> editing.report(WidgetPart.EVENT, vm.eventSize, r) }) { gap -> eventGap = gap }
                            }
                        }
                    }
                    MediaSlot(vm, media, mediaShown, horizontal = true) {
                        // On large screens there is room for the horizontal card used below the clock.
                        if (railInside) CompactMediaCard(vm, it, onWidgetMenu, columnHeight, clockInkTop, bottomGap, editing)
                        else Box(Modifier.widthIn(max = WideMediaWidth)) { MediaCard(vm, it, onWidgetMenu, editing, boost = WideMediaBoost) }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { measurables, constraints ->
                val width = constraints.maxWidth
                val edge = 12.dp.roundToPx()
                val gap = (if (railInside) 16.dp else 48.dp).roundToPx()
                val cardWidth = (if (railInside) 120.dp else WideMediaWidth).roundToPx()
                val card = if (mediaShown) cardWidth else 0
                val rail = width - if (railInside) (RailTouchWidth + RailEdgeGap).roundToPx() else 0
                val avail = width - 2 * edge
                val known = wants.clock > 0f
                val ref = ceil(maxOf(wants.clock / vm.clockSize, wants.date / vm.dateSize, wants.sleep)).toInt()
                val refColumn = (if (known) ref else 0).coerceAtMost(avail - if (mediaShown) card + gap else 0)
                val start = edge + ((avail - refColumn - if (mediaShown) card + gap else 0) / 2f).roundToInt()
                val columnCenter = start + refColumn / 2f
                val cardCenter = start + refColumn + gap + cardWidth / 2f
                val near = MinEdge.roundToPx()
                val apart = MinGap.roundToPx()
                fun place(center: Float, size: Int, low: Int, high: Int) = (center - size / 2f).roundToInt().coerceAtMost(high - size).coerceAtLeast(low)
                val columnWant = if (known) ceil(maxOf(wants.clock, wants.date, wants.sleep)).toInt() + 2 else Int.MAX_VALUE
                val columnGrows = !known || columnWant > ref + 2 && columnWant.toFloat() / (ref + 2) >= max(vm.mediaSize, vm.artSize)
                val cardSlot = measurables.getOrNull(1)
                val column: Placeable
                val slot: Placeable?
                val columnX: Int
                val slotX: Int
                if (cardSlot == null) {
                    column = measurables[0].measure(Constraints(maxWidth = min(rail - near, columnWant).coerceAtLeast(0)))
                    columnX = place(columnCenter, column.width, near, rail)
                    slot = null
                    slotX = 0
                } else if (columnGrows) {
                    slot = cardSlot.measure(Constraints(maxWidth = (rail - near).coerceAtLeast(0)))
                    slotX = place(cardCenter, slot.width, near, rail)
                    column = measurables[0].measure(Constraints(maxWidth = min(slotX - apart - near, columnWant).coerceAtLeast(0)))
                    columnX = place(columnCenter, column.width, near, slotX - apart)
                } else {
                    column = measurables[0].measure(Constraints(maxWidth = min(rail - near, columnWant).coerceAtLeast(0)))
                    columnX = place(columnCenter, column.width, near, rail)
                    slot = cardSlot.measure(Constraints(maxWidth = (rail - columnX - column.width - apart).coerceAtLeast(0)))
                    slotX = place(cardCenter, slot.width, columnX + column.width + apart, rail)
                }
                val height = max(column.height, slot?.height ?: 0)
                fun top(p: Placeable) = if (railInside) 0 else (height - p.height) / 2
                // Large screens: centre the clock and the card as one row from their measured widths.
                val rowStart = if (railInside || slot == null) 0 else max(near, (width - column.width - gap - slot.width) / 2)
                layout(width, height) {
                    if (rowStart > 0 && slot != null) {
                        column.place(rowStart, top(column))
                        slot.place(rowStart + column.width + gap, top(slot))
                    } else {
                        column.place(columnX, top(column))
                        slot?.place(slotX, top(slot))
                    }
                }
            }
        } else {
            Column(if (railInside) Modifier.padding(end = RailTouchWidth + RailEdgeGap) else Modifier) {
                Box(Modifier.framed(editing, WidgetPart.CLOCK, inset)) { Clock(vm, onWidgetMenu, scale = vm.clockSize, trim = false, onFit = { editing.report(WidgetPart.CLOCK, vm.clockSize, it) }) }
                if (sleeping) SleepLine(compact = false)
                Box(Modifier.framed(editing, WidgetPart.DATE, inset)) { InfoLine(vm, onWidgetMenu, compact = false, onFit = { editing.report(WidgetPart.DATE, vm.dateSize, it) }) }
                event?.let { Box(Modifier.framed(editing, WidgetPart.EVENT, inset)) { EventLine(vm, it, onWidgetMenu, compact = false, onFit = { r -> editing.report(WidgetPart.EVENT, vm.eventSize, r) }) } }
                MediaSlot(vm, media, mediaShown, horizontal = false) { MediaCard(vm, it, onWidgetMenu, editing) }
            }
        }
        if (demo == null && vm.player && vm.showMedia && !vm.mediaAccess) MediaAccessHint()
    }
}

private const val MaxWidgetOffset = 320f
private const val FavoritesPadding = 10f
private const val MaxFavoritesGap = 300f

private enum class WidgetPart { CLOCK, DATE, EVENT, MEDIA, ART }

private class WidgetWants {
    var clock by mutableFloatStateOf(0f)
    var date by mutableFloatStateOf(0f)
    var sleep by mutableFloatStateOf(0f)
}

private class WidgetFrames {
    val parts = mutableMapOf<WidgetPart, Pair<LayoutCoordinates, Dp>>()
    var column: LayoutCoordinates? = null
    var tick by mutableIntStateOf(0)
    var active by mutableStateOf<WidgetPart?>(null)
    val fit = mutableStateMapOf<WidgetPart, Pair<Float, Float>>()
}

private fun WidgetFrames?.report(part: WidgetPart, wanted: Float, ratio: Float) {
    this?.fit?.put(part, wanted to wanted * ratio)
}

private fun LauncherViewModel.sizeOf(part: WidgetPart) = when (part) {
    WidgetPart.CLOCK -> clockSize
    WidgetPart.DATE -> dateSize
    WidgetPart.EVENT -> eventSize
    WidgetPart.MEDIA -> mediaSize
    WidgetPart.ART -> artSize
}

private fun LauncherViewModel.resize(part: WidgetPart, v: Float) = when (part) {
    WidgetPart.CLOCK -> resizeClock(v)
    WidgetPart.DATE -> resizeDate(v)
    WidgetPart.EVENT -> resizeEvent(v)
    WidgetPart.MEDIA -> resizeMedia(v)
    WidgetPart.ART -> resizeArt(v)
}

private fun Modifier.framed(frames: WidgetFrames?, part: WidgetPart, inset: Dp = 0.dp): Modifier =
    if (frames == null) this else onGloballyPositioned {
        frames.parts[part] = it to inset
        frames.tick++
    }

private class FrameBox(val part: WidgetPart, val topLeft: Offset, val size: Size) {
    val corner get() = Offset(topLeft.x + size.width, topLeft.y + size.height)
}

private fun Density.frameBoxes(frames: WidgetFrames): List<FrameBox> {
    val column = frames.column?.takeIf { it.isAttached } ?: return emptyList()
    val out = FrameOutset.toPx()
    return frames.parts.mapNotNull { (part, entry) ->
        val (coords, inset) = entry
        if (!coords.isAttached || coords.size.width == 0 || coords.size.height == 0) return@mapNotNull null
        val x = inset.toPx()
        val topLeft = column.localPositionOf(coords, Offset(x, 0f)) - Offset(out, out)
        FrameBox(part, topLeft, Size(coords.size.width - 2 * x + 2 * out, coords.size.height + 2 * out))
    }
}

@Composable
private fun Modifier.resizeFrames(vm: LauncherViewModel, frames: WidgetFrames): Modifier {
    val ink = LocalInk.current
    val paper = paperColor()
    val haptic = LocalHapticFeedback.current
    val measurer = rememberTextMeasurer()
    return onGloballyPositioned { frames.column = it }
        .drawWithContent {
            drawContent()
            frames.tick
            val radius = CornerRadius(8.dp.toPx())
            frameBoxes(frames).forEach { box ->
                drawRoundRect(ink.copy(alpha = 0.3f), box.topLeft, box.size, radius, Stroke(1.dp.toPx()))
                drawCircle(paper, 7.dp.toPx(), box.corner)
                drawCircle(ink, 7.dp.toPx(), box.corner, style = Stroke(1.5.dp.toPx()))
                if (frames.active == box.part) {
                    val label = measurer.measure("${(vm.sizeOf(box.part) * 100).roundToInt()} %", androidx.compose.ui.text.TextStyle(color = ink, fontSize = 12.sp))
                    val pad = 6.dp.toPx()
                    val origin = Offset(box.corner.x - label.size.width - 2 * pad - 12.dp.toPx(), box.corner.y - label.size.height - 2 * pad - 12.dp.toPx())
                    drawRoundRect(paper, origin, Size(label.size.width + 2 * pad, label.size.height + 2 * pad), CornerRadius(label.size.height.toFloat()))
                    drawText(label, topLeft = origin + Offset(pad, pad))
                }
            }
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val reach = HandleReach.toPx()
                val box = frameBoxes(frames)
                    .map { it to (it.corner - down.position).getDistance() }
                    .filter { it.second <= reach }
                    .minByOrNull { it.second }?.first ?: return@awaitEachGesture
                down.consume()
                val out = 2 * FrameOutset.toPx()
                val start = vm.sizeOf(box.part)
                val diagonal = Offset(box.size.width - out, box.size.height - out)
                val length = diagonal.getDistance()
                var total = Offset.Zero
                var ceiling = MaxPartSize
                fun reached() {
                    val (wanted, real) = frames.fit[box.part] ?: return
                    if (real < wanted - 0.01f) ceiling = min(ceiling, max(start.coerceAtMost(1f), floor((real + 0.001f) * 20f) / 20f))
                }
                frames.active = box.part
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                    total += change.positionChangeIgnoreConsumed()
                    change.consume()
                    reached()
                    if (!change.pressed) break
                    val along = (total.x * diagonal.x + total.y * diagonal.y) / length
                    val size = ((start * (1f + along / length)) * 20f).roundToInt().div(20f).coerceIn(0.7f, MaxPartSize).coerceAtMost(ceiling)
                    if (size != vm.sizeOf(box.part)) {
                        vm.resize(box.part, size)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
                if (vm.sizeOf(box.part) > ceiling) vm.resize(box.part, ceiling)
                frames.active = null
                vm.saveWidgetSizes()
            }
        }
}

private val FrameOutset = (-2).dp
private val MinEdge = 4.dp
private val MinGap = 6.dp
private const val MaxPartSize = 2f
private val HandleReach = 24.dp
private val CompactArtMin = 32.dp
private const val WideMediaBoost = 1.4f
private val WideMediaWidth = 400.dp
private val CompactControls = 98.dp


private fun Modifier.swipeRight(key: Any, onSwipe: () -> Unit): Modifier = pointerInput(key) {
    val trigger = 48.dp.toPx()
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var total = Offset.Zero
        var claimed = false
        var opened = false
        while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed || (!claimed && change.isConsumed)) break
            total += change.positionChangeIgnoreConsumed()
            if (!claimed) {
                if (total.getDistance() < viewConfiguration.touchSlop) continue
                if (total.x < 2 * abs(total.y)) break
                claimed = true
            }
            change.consume()
            if (!opened && total.x > trigger) {
                opened = true
                onSwipe()
            }
        }
    }
}

@Composable
private fun SleepLine(compact: Boolean) {
    Text(
        "va dormir 😴",
        color = LocalInk.current.copy(alpha = 0.85f),
        fontSize = 15.sp,
        softWrap = false,
        modifier = Modifier.padding(horizontal = if (compact) 0.dp else 28.dp).padding(top = 4.dp),
    )
}

private val TrimmedLine = androidx.compose.ui.text.TextStyle(
    lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
        androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center,
        androidx.compose.ui.text.style.LineHeightStyle.Trim.Both,
    ),
)

@Composable
private fun MoveBar(vm: LauncherViewModel, modifier: Modifier) {
    val ink = LocalInk.current
    val density = LocalDensity.current
    BackHandler { vm.finishMovingWidget() }
    Box(
        modifier
            .fillMaxWidth()
            .height(56.dp)
            .shadow(6.dp, RoundedCornerShape(28.dp))
            .background(paperColor(), RoundedCornerShape(28.dp))
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(2.dp).background(ink.copy(alpha = 0.2f)))
        Row(horizontalArrangement = Arrangement.spacedBy(48.dp)) {
            Box(
                Modifier
                    .height(40.dp)
                    .shadow(4.dp, CircleShape)
                    .background(paperColor(), CircleShape)
                    .clickable {
                        vm.moveWidget(0f)
                        vm.resetWidgetSizes()
                    }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) { Text("Par défaut", color = ink, fontSize = 14.sp) }
            Box(
                Modifier
                    .size(40.dp)
                    .shadow(4.dp, CircleShape)
                    .background(paperColor(), CircleShape)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures { change, dy ->
                            change.consume()
                            vm.moveWidget((vm.widgetOffset + dy / density.density).coerceIn(0f, MaxWidgetOffset))
                        }
                    },
                contentAlignment = Alignment.Center,
            ) { Glyph(Modifier.size(18.dp)) { drawUpDown(it) } }
            Box(
                Modifier.size(40.dp).shadow(4.dp, CircleShape).background(paperColor(), CircleShape).clickable { vm.finishMovingWidget() }.described("Terminer"),
                contentAlignment = Alignment.Center,
            ) { Glyph(Modifier.size(18.dp)) { drawCheck(it) } }
        }
    }
}

@Composable
private fun GapHandle(vm: LauncherViewModel, freePx: Int, modifier: Modifier) {
    val ink = LocalInk.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val gap = vm.favoritesGap
    val free by rememberUpdatedState(freePx)
    Box(
        modifier
            .wrapContentHeight(Alignment.Top, unbounded = true)
            .width(160.dp)
            .height(max(48f, gap).dp)
            .pointerInput(Unit) {
                var limit = MaxFavoritesGap
                detectVerticalDragGestures(
                    onDragStart = { limit = min(MaxFavoritesGap, vm.favoritesGap + free / density.density) },
                    onDragEnd = { vm.saveWidgetSizes() },
                    onDragCancel = { vm.saveWidgetSizes() },
                ) { change, dy ->
                    change.consume()
                    val before = vm.favoritesGap
                    val after = (before + dy / density.density).coerceIn(0f, limit)
                    vm.moveFavorites(after)
                    if (floor(after / 8f) != floor(before / 8f)) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            },
    ) {
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = (gap / 2f).dp - 2.dp)
                .size(36.dp, 4.dp)
                .background(ink, RoundedCornerShape(2.dp)),
        )
    }
}

@Composable
private fun MediaSlot(vm: LauncherViewModel, media: MediaInfo?, visible: Boolean, horizontal: Boolean, card: @Composable (MediaInfo) -> Unit) {
    var last by remember { mutableStateOf(media) }
    if (media != null) last = media
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(250)) + if (horizontal) expandHorizontally(tween(250)) else expandVertically(tween(250)),
        exit = fadeOut(tween(150)) + if (horizontal) shrinkHorizontally(tween(200)) else shrinkVertically(tween(200)),
    ) {
        last?.let { m -> SwipeToDismiss(onDismiss = vm::dismissMedia) { card(m) } }
    }
}

@Composable
private fun Clock(vm: LauncherViewModel, onWidgetMenu: () -> Unit, scale: Float, trim: Boolean, onWant: (Float) -> Unit = {}, onFit: (Float) -> Unit = {}, onInkTop: (Float) -> Unit = {}) {
    val context = LocalContext.current
    val ink = LocalClockInk.current ?: LocalInk.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            vm.refreshEvent()
            delay(60_000 - now % 60_000)
        }
    }
    val pattern = if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm"
    val time = SimpleDateFormat(pattern, Locale.getDefault()).format(Date(now))
    val modifier = Modifier
        .combinedClickable(
            onClick = { context.startActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
            onLongClick = onWidgetMenu,
        )
        .padding(horizontal = if (trim) 0.dp else 28.dp)
    val ink2 = { layout: TextLayoutResult -> onInkTop(inkTop(context, vm.clockStyle, layout)) }
    if (vm.clockStyle.font != null) {
        FittedClock(time, vm.clockStyle, scale, trim, modifier, onWant, onFit, ink2)
        return
    }
    val measurer = rememberTextMeasurer()
    val textStyle = LocalTextStyle.current
    BoxWithConstraints(modifier) {
        val (family, weight, size) = when (vm.clockStyle) {
            ClockStyle.RELIEF -> Triple(BebasNeue, null, 104)
            ClockStyle.BOLD -> Triple(BigShoulders, FontWeight.Black, 84)
            else -> Triple(textStyle.fontFamily, FontWeight.ExtraLight, 66)
        }
        val shown = if (vm.clockStyle == ClockStyle.RELIEF) time.replace(":", "") else time
        val width = measurer.measure(shown, textStyle.copy(fontFamily = family, fontWeight = weight, fontSize = size.sp * scale), softWrap = false).size.width
        val fitted = if (constraints.hasBoundedWidth && width > constraints.maxWidth) scale * constraints.maxWidth / width else scale
        SideEffect {
            onWant(width.toFloat())
            onFit(fitted / scale)
        }
        BuiltInClock(vm.clockStyle, time, fitted, trim, ink, ink2)
    }
}

@Composable
private fun BuiltInClock(style: ClockStyle, time: String, scale: Float, trim: Boolean, ink: Color, ink2: (TextLayoutResult) -> Unit) {
    when (style) {
        ClockStyle.RELIEF -> Text(
            time.replace(":", ""),
            fontFamily = BebasNeue,
            fontSize = 104.sp * scale,
            lineHeight = 96.sp * scale,
            softWrap = false,
            style = (if (trim) TrimmedLine else androidx.compose.ui.text.TextStyle.Default).copy(
                brush = Brush.linearGradient(listOf(ink.copy(alpha = 0.25f), ink.copy(alpha = 0.75f), ink.copy(alpha = 0.35f))),
                shadow = androidx.compose.ui.graphics.Shadow(ink.copy(alpha = 0.35f), Offset(6f, 6f), 10f),
            ),
            onTextLayout = ink2,
        )
        ClockStyle.BOLD -> Text(time, color = ink, fontFamily = BigShoulders, fontWeight = FontWeight.Black, fontSize = 84.sp * scale, lineHeight = 84.sp * scale, softWrap = false, style = if (trim) TrimmedLine else androidx.compose.ui.text.TextStyle.Default, onTextLayout = ink2)
        ClockStyle.THIN -> Text(
            time,
            color = ink,
            fontWeight = FontWeight.ExtraLight,
            fontSize = 66.sp * scale,
            softWrap = false,
            style = if (trim) TrimmedLine.copy(lineHeight = 66.sp * scale) else androidx.compose.ui.text.TextStyle.Default,
            onTextLayout = ink2,
        )
        else -> {}
    }
}

/** Distance entre le haut du texte de l'horloge et le haut réel de ses chiffres. */
private fun inkTop(context: Context, style: ClockStyle, layout: TextLayoutResult): Float {
    val (font, weight) = when (style) {
        ClockStyle.RELIEF -> R.font.bebas_neue to 400
        ClockStyle.BOLD -> R.font.big_shoulders to 900
        ClockStyle.THIN -> R.font.manrope to 200
        else -> style.font!! to 400
    }
    val text = layout.layoutInput.text.text
    val paint = android.graphics.Paint().apply {
        typeface = ResourcesCompat.getFont(context, font)
        fontVariationSettings = "'wght' $weight"
        textSize = with(layout.layoutInput.density) { layout.layoutInput.style.fontSize.toPx() }
    }
    val bounds = android.graphics.Rect()
    paint.getTextBounds(text, 0, text.length, bounds)
    return layout.firstBaseline + bounds.top
}

@Composable
private fun FittedClock(time: String, style: ClockStyle, scale: Float, trim: Boolean, modifier: Modifier, onWant: (Float) -> Unit, onFit: (Float) -> Unit, onTextLayout: (TextLayoutResult) -> Unit) {
    val ink = LocalClockInk.current ?: LocalInk.current
    val family = remember(style) { FontFamily(Font(style.font!!)) }
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier) {
        val wanted = style.size.sp * scale
        val base = (if (trim) TrimmedLine else androidx.compose.ui.text.TextStyle.Default)
            .copy(fontFamily = family, fontSize = wanted, lineHeight = wanted)
        val width = measurer.measure(time, base, softWrap = false).size.width
        val fit = if (width > constraints.maxWidth) wanted * (constraints.maxWidth.toFloat() / width) else wanted
        SideEffect {
            onWant(width.toFloat())
            onFit(fit.value / wanted.value)
        }
        Text(time, color = ink, softWrap = false, maxLines = 1, style = base.copy(fontSize = fit, lineHeight = fit), onTextLayout = onTextLayout)
    }
}

@Composable
private fun InfoLine(vm: LauncherViewModel, onWidgetMenu: () -> Unit, compact: Boolean, onWant: (Float) -> Unit = {}, onFit: (Float) -> Unit = {}, onBaselineGap: (Float) -> Unit = {}) {
    val context = LocalContext.current
    val ink = LocalInk.current
    val battery = rememberBattery()
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val textStyle = LocalTextStyle.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(60_000 - now % 60_000)
        }
    }
    val date = SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(Date(now))
    val shownBattery = battery?.takeIf { vm.showBattery }
    BoxWithConstraints {
        val wanted = vm.dateSize
        val needed = with(density) {
            measurer.measure(date, textStyle.copy(fontSize = 15.sp * wanted), softWrap = false).size.width +
                if (shownBattery != null) {
                    measurer.measure(" ${shownBattery.first}%", textStyle.copy(fontSize = 15.sp * wanted), softWrap = false).size.width +
                        (10.dp * wanted).roundToPx() + if (shownBattery.second) (12.dp * wanted).roundToPx() else 0
                } else 0
        }.toFloat()
        SideEffect { onWant(needed) }
        val room = constraints.maxWidth - with(density) { (if (compact) 0.dp else 56.dp).toPx() }
        val s = if (constraints.hasBoundedWidth && needed > room) wanted * room / needed else wanted
        SideEffect { onFit(s / wanted) }
        Row(
            Modifier
                .padding(horizontal = if (compact) 0.dp else 28.dp)
                .padding(top = 6.dp * s, bottom = 4.dp * s)
                .combinedClickable(
                    onClick = {
                        context.startActivity(
                            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    },
                    onLongClick = onWidgetMenu,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                date,
                color = ink,
                fontSize = 15.sp * s,
                softWrap = false,
                onTextLayout = { onBaselineGap(it.size.height - it.lastBaseline) },
            )
            if (shownBattery != null) {
                Spacer(Modifier.width(10.dp * s))
                if (shownBattery.second) Glyph(Modifier.size(12.dp * s)) { drawBolt(it) }
                Text(" ${shownBattery.first}%", color = ink, fontSize = 15.sp * s, softWrap = false)
            }
        }
    }
}

@Composable
private fun EventLine(vm: LauncherViewModel, e: EventInfo, onWidgetMenu: () -> Unit, compact: Boolean, onFit: (Float) -> Unit = {}, onBaselineGap: (Float) -> Unit = {}) {
    val ink = LocalInk.current
    val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
    val time = (if (e.allDay) "Toute la journée" else "${fmt.format(Date(e.begin))}–${fmt.format(Date(e.end))}") +
        if (e.more > 0) " +${e.more}" else ""
    val measurer = rememberTextMeasurer()
    val textStyle = LocalTextStyle.current
    val density = LocalDensity.current
    BoxWithConstraints {
        val wanted = vm.eventSize
        val needed = if (compact) {
            measurer.measure(time, textStyle.copy(fontSize = 14.sp * wanted), softWrap = false).size.width.toFloat()
        } else {
            measurer.measure(" · $time", textStyle.copy(fontSize = 15.sp * wanted), softWrap = false).size.width.toFloat()
        }
        val room = constraints.maxWidth - with(density) { (if (compact) 0.dp else 56.dp).toPx() }
        val s = if (constraints.hasBoundedWidth && needed > room) wanted * room / needed else wanted
        SideEffect { onFit(s / wanted) }
        if (compact) {
            Column(
                Modifier
                    .combinedClickable(onClick = { vm.openEvent(e) }, onLongClick = onWidgetMenu)
                    .padding(top = 8.dp * s, bottom = 4.dp * s),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(e.title, color = ink, fontSize = 15.sp * s, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp * s))
                Text(
                    time,
                    color = ink.copy(alpha = 0.7f),
                    fontSize = 14.sp * s,
                    maxLines = 1,
                    softWrap = false,
                    onTextLayout = { onBaselineGap(it.size.height - it.lastBaseline) },
                )
            }
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .combinedClickable(onClick = { vm.openEvent(e) }, onLongClick = onWidgetMenu)
                    .padding(horizontal = 28.dp)
                    .padding(top = 8.dp * s, bottom = 4.dp * s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(e.title, color = ink, fontSize = 15.sp * s, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                Text(" · $time", color = ink, fontSize = 15.sp * s, maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun MediaAccessHint() {
    val context = LocalContext.current
    Text(
        "♪  Afficher la musique en cours",
        color = LocalInk.current.copy(alpha = 0.6f),
        fontSize = 13.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { context.startActivity(notificationAccessIntent(context)) }
            .padding(horizontal = 28.dp, vertical = 10.dp),
    )
}

fun notificationAccessIntent(context: Context): Intent =
    Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
        .putExtra(
            Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
            android.content.ComponentName(context, Flavor.listenerClass!!).flattenToString(),
        )
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

@Composable
private fun MediaCard(vm: LauncherViewModel, media: MediaInfo, onWidgetMenu: () -> Unit, frames: WidgetFrames?, boost: Float = 1f) {
    val ink = LocalInk.current
    val s = vm.mediaSize * boost
    Row(
        Modifier
            .then(if (boost > 1f) Modifier else Modifier.fillMaxWidth())
            .combinedClickable(onClick = vm::openMediaApp, onLongClick = onWidgetMenu)
            .padding(horizontal = 28.dp, vertical = 10.dp * s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumArt(media, Modifier.framed(frames, WidgetPart.ART).size(76.dp * vm.artSize * boost))
        Column((if (boost > 1f) Modifier.width(IntrinsicSize.Max) else Modifier.weight(1f)).padding(start = 18.dp * s).framed(frames, WidgetPart.MEDIA)) {
            Text(media.title, color = ink, fontSize = 15.sp * s, maxLines = 1, modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE))
            Spacer(Modifier.height(2.dp * s))
            Text(media.artist, color = ink.copy(alpha = 0.7f), fontSize = 13.sp * s, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(10.dp * s))
            MediaControls(vm, media, play = 42.dp * s, skip = 36.dp * s, gap = 12.dp * s, glyph = 16.dp * s)
        }
    }
}

@Composable
private fun CompactMediaCard(vm: LauncherViewModel, media: MediaInfo, onWidgetMenu: () -> Unit, heightPx: Int, topPx: Float, bottomPx: Float, frames: WidgetFrames?) {
    val ink = LocalInk.current
    val density = LocalDensity.current
    val height = with(density) { heightPx.toDp() }
    val titleHeight = with(density) { rememberTextMeasurer().measure("Ag", LocalTextStyle.current.copy(fontSize = 13.sp)).size.height.toDp() }
    val block = 48.dp + titleHeight
    val room = height - with(density) { (topPx + bottomPx).toDp() }
    BoxWithConstraints {
        val width = min(120.dp * max(vm.mediaSize, vm.artSize), maxWidth)
        val known = heightPx > 0
        val base = if (known) min(1f, (room - CompactArtMin) / block).coerceAtLeast(0.4f) else 1f
        val s = min(vm.mediaSize * base, width / CompactControls)
        val baseArt = if (known) min(room - block * base, 120.dp).coerceAtLeast(0.dp) else 120.dp
        val art = min(baseArt * vm.artSize, width)
        val needed = with(density) { (topPx + bottomPx).toDp() } + art + block * s
        SideEffect {
            frames.report(WidgetPart.MEDIA, vm.mediaSize, s / (vm.mediaSize * base))
            if (baseArt > 0.dp) frames.report(WidgetPart.ART, vm.artSize, art / (baseArt * vm.artSize))
        }
        Column(
            Modifier
                .width(width)
                .then(if (known) Modifier.height(max(height, needed)) else Modifier)
                .combinedClickable(onClick = vm::openMediaApp, onLongClick = onWidgetMenu)
                .padding(top = with(density) { topPx.toDp() }, bottom = with(density) { bottomPx.toDp() }),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            AlbumArt(media, Modifier.framed(frames, WidgetPart.ART).weight(1f, fill = false).sizeIn(maxWidth = art, maxHeight = art).aspectRatio(1f, matchHeightConstraintsFirst = true))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(8.dp * s))
                Column(Modifier.framed(frames, WidgetPart.MEDIA), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(media.title, color = ink, fontSize = 13.sp * s, maxLines = 1, modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE))
                    Spacer(Modifier.height(6.dp * s))
                    MediaControls(vm, media, play = 34.dp * s, skip = 30.dp * s, gap = 2.dp * s, glyph = 16.dp * s)
                }
            }
        }
    }
}

@Composable
private fun AlbumArt(media: MediaInfo, modifier: Modifier) {
    Box(
        modifier
            .shadow(4.dp, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(LocalInk.current.copy(alpha = 0.1f)),
    ) {
        media.art?.let { Image(it, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
    }
}

@Composable
private fun MediaControls(vm: LauncherViewModel, media: MediaInfo, play: Dp, skip: Dp, gap: Dp, glyph: Dp) {
    val ink = LocalInk.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(gap)) {
        MediaButton("Morceau précédent", Modifier.size(skip), glyph, vm::mediaPrevious) { drawSkip(it, forward = false) }
        Box(
            Modifier
                .size(play)
                .border(1.5.dp, ink, CircleShape)
                .clip(CircleShape)
                .clickable { vm.mediaPlayPause() }
                .described(if (media.playing) "Pause" else "Lecture"),
            contentAlignment = Alignment.Center,
        ) {
            Glyph(Modifier.size(play * 0.38f)) { if (media.playing) drawPause(it) else drawPlay(it) }
        }
        MediaButton("Morceau suivant", Modifier.size(skip), glyph, vm::mediaNext) { drawSkip(it, forward = true) }
    }
}

@Composable
private fun SwipeToDismiss(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    var width by remember { mutableFloatStateOf(1f) }
    Box(
        Modifier
            .onGloballyPositioned { width = it.size.width.toFloat() }
            .offset { IntOffset(offset.value.roundToInt(), 0) }
            .alpha(1f - (abs(offset.value) / width).coerceIn(0f, 1f))
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        scope.launch {
                            if (abs(offset.value) > width * 0.3f) {
                                offset.animateTo(width * sign(offset.value), tween(150))
                                onDismiss()
                                offset.snapTo(0f)
                            } else {
                                offset.animateTo(0f, spring())
                            }
                        }
                    },
                    onDragCancel = { scope.launch { offset.animateTo(0f, spring()) } },
                ) { change, dx ->
                    change.consume()
                    scope.launch { offset.snapTo(offset.value + dx) }
                }
            },
    ) { content() }
}

@Composable
private fun MediaButton(label: String, modifier: Modifier, glyph: Dp, onClick: () -> Unit, draw: DrawScope.(Color) -> Unit) {
    Box(modifier.clip(CircleShape).clickable(onClick = onClick).described(label), contentAlignment = Alignment.Center) {
        Glyph(Modifier.size(glyph), draw)
    }
}

@Composable
private fun rememberBattery(): Pair<Int, Boolean>? {
    val context = LocalContext.current
    var state by remember { mutableStateOf<Pair<Int, Boolean>?>(null) }
    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 /
                    intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                val charging = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
                state = level to charging
            }
        }
        ContextCompat.registerReceiver(context, receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { context.unregisterReceiver(receiver) }
    }
    return state
}

@Composable
fun Glyph(modifier: Modifier, draw: DrawScope.(Color) -> Unit) {
    val ink = LocalInk.current
    Canvas(modifier) { draw(ink) }
}

fun DrawScope.drawFolder(color: Color) {
    val w = size.width
    val h = size.height
    val path = Path().apply {
        moveTo(w * 0.08f, h * 0.2f)
        lineTo(w * 0.4f, h * 0.2f)
        lineTo(w * 0.5f, h * 0.32f)
        lineTo(w * 0.92f, h * 0.32f)
        lineTo(w * 0.92f, h * 0.82f)
        lineTo(w * 0.08f, h * 0.82f)
        close()
    }
    drawPath(path, color, style = Stroke(width = w * 0.05f, join = androidx.compose.ui.graphics.StrokeJoin.Round))
}

fun DrawScope.drawArrowOut(color: Color) {
    val w = size.width
    val stroke = Stroke(width = w * 0.1f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
    val box = Path().apply {
        moveTo(w * 0.45f, w * 0.15f); lineTo(w * 0.15f, w * 0.15f); lineTo(w * 0.15f, w * 0.85f)
        lineTo(w * 0.85f, w * 0.85f); lineTo(w * 0.85f, w * 0.55f)
    }
    drawPath(box, color, style = stroke)
    drawLine(color, Offset(w * 0.45f, w * 0.55f), Offset(w * 0.88f, w * 0.12f), w * 0.1f, androidx.compose.ui.graphics.StrokeCap.Round)
    drawLine(color, Offset(w * 0.6f, w * 0.12f), Offset(w * 0.88f, w * 0.12f), w * 0.1f, androidx.compose.ui.graphics.StrokeCap.Round)
    drawLine(color, Offset(w * 0.88f, w * 0.12f), Offset(w * 0.88f, w * 0.4f), w * 0.1f, androidx.compose.ui.graphics.StrokeCap.Round)
}

fun DrawScope.drawHeadphones(color: Color) {
    val w = size.width
    val stroke = Stroke(width = w * 0.1f)
    drawArc(color, 180f, 180f, false, Offset(w * 0.1f, w * 0.1f), androidx.compose.ui.geometry.Size(w * 0.8f, w * 0.8f), style = stroke)
    drawRect(color, Offset(w * 0.05f, w * 0.5f), androidx.compose.ui.geometry.Size(w * 0.2f, w * 0.4f))
    drawRect(color, Offset(w * 0.75f, w * 0.5f), androidx.compose.ui.geometry.Size(w * 0.2f, w * 0.4f))
}

fun DrawScope.drawEyeOff(color: Color) {
    val w = size.width
    val stroke = Stroke(width = w * 0.08f)
    drawOval(color, Offset(w * 0.08f, w * 0.28f), androidx.compose.ui.geometry.Size(w * 0.84f, w * 0.44f), style = stroke)
    drawCircle(color, w * 0.12f, Offset(w / 2, w / 2), style = stroke)
    drawLine(color, Offset(w * 0.12f, w * 0.12f), Offset(w * 0.88f, w * 0.88f), w * 0.08f)
}

fun DrawScope.drawDiamond(color: Color) {
    val w = size.width
    val path = Path().apply { moveTo(w / 2, w * 0.05f); lineTo(w * 0.95f, w / 2); lineTo(w / 2, w * 0.95f); lineTo(w * 0.05f, w / 2); close() }
    drawPath(path, color, style = Stroke(width = w * 0.09f))
}

fun DrawScope.drawStar(color: Color) {
    val path = Path()
    val cx = size.width / 2
    val cy = size.height / 2 + size.height * 0.04f
    val outer = size.minDimension / 2
    val inner = outer * 0.45f
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outer else inner
        val a = Math.toRadians(-90.0 + i * 36.0)
        val x = cx + (r * kotlin.math.cos(a)).toFloat()
        val y = cy + (r * kotlin.math.sin(a)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color, style = Stroke(width = size.minDimension * 0.09f))
}

fun DrawScope.drawMagnifier(color: Color) {
    val stroke = size.minDimension * 0.11f
    val r = size.minDimension * 0.32f
    val c = Offset(size.width * 0.42f, size.height * 0.42f)
    drawCircle(color, r, c, style = Stroke(stroke))
    drawLine(color, Offset(c.x + r * 0.7f, c.y + r * 0.7f), Offset(size.width * 0.95f, size.height * 0.95f), stroke)
}

fun DrawScope.drawBolt(color: Color) {
    val w = size.width
    val h = size.height
    val path = Path().apply {
        moveTo(w * 0.6f, 0f); lineTo(w * 0.15f, h * 0.58f); lineTo(w * 0.5f, h * 0.58f)
        lineTo(w * 0.4f, h); lineTo(w * 0.85f, h * 0.42f); lineTo(w * 0.5f, h * 0.42f); close()
    }
    drawPath(path, color, style = Stroke(width = w * 0.08f))
}

fun DrawScope.drawPlay(color: Color) {
    val w = size.width
    val h = size.height
    val path = Path().apply { moveTo(w * 0.22f, 0f); lineTo(w, h / 2); lineTo(w * 0.22f, h); close() }
    drawPath(path, color, style = Stroke(width = w * 0.1f))
}

private fun DrawScope.drawPause(color: Color) {
    val w = size.width
    val h = size.height
    drawLine(color, Offset(w * 0.3f, 0f), Offset(w * 0.3f, h), w * 0.12f)
    drawLine(color, Offset(w * 0.7f, 0f), Offset(w * 0.7f, h), w * 0.12f)
}

private fun DrawScope.drawSkip(color: Color, forward: Boolean) {
    val w = size.width
    val h = size.height
    val path = if (forward) {
        Path().apply { moveTo(w * 0.1f, h * 0.1f); lineTo(w * 0.75f, h / 2); lineTo(w * 0.1f, h * 0.9f); close() }
    } else {
        Path().apply { moveTo(w * 0.9f, h * 0.1f); lineTo(w * 0.25f, h / 2); lineTo(w * 0.9f, h * 0.9f); close() }
    }
    drawPath(path, color)
    val x = if (forward) w * 0.85f else w * 0.15f
    drawLine(color, Offset(x, h * 0.1f), Offset(x, h * 0.9f), w * 0.12f)
}

fun DrawScope.drawReset(color: Color) {
    val w = size.width
    val stroke = Stroke(width = w * 0.1f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
    drawArc(color, -60f, 300f, false, Offset(w * 0.12f, w * 0.12f), androidx.compose.ui.geometry.Size(w * 0.76f, w * 0.76f), style = stroke)
    drawLine(color, Offset(w * 0.69f, w * 0.17f), Offset(w * 0.72f, w * 0.42f), w * 0.1f, androidx.compose.ui.graphics.StrokeCap.Round)
    drawLine(color, Offset(w * 0.69f, w * 0.17f), Offset(w * 0.45f, w * 0.2f), w * 0.1f, androidx.compose.ui.graphics.StrokeCap.Round)
}

fun DrawScope.drawUpDown(color: Color) {
    val w = size.width
    val stroke = Stroke(width = w * 0.1f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
    drawPath(Path().apply { moveTo(w * 0.25f, w * 0.38f); lineTo(w * 0.5f, w * 0.12f); lineTo(w * 0.75f, w * 0.38f) }, color, style = stroke)
    drawPath(Path().apply { moveTo(w * 0.25f, w * 0.62f); lineTo(w * 0.5f, w * 0.88f); lineTo(w * 0.75f, w * 0.62f) }, color, style = stroke)
}

fun DrawScope.drawCheck(color: Color) {
    val w = size.width
    val stroke = Stroke(width = w * 0.1f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
    drawPath(Path().apply { moveTo(w * 0.15f, w * 0.52f); lineTo(w * 0.4f, w * 0.76f); lineTo(w * 0.86f, w * 0.26f) }, color, style = stroke)
}

fun DrawScope.drawInfo(color: Color) {
    val w = size.width
    drawCircle(color, w * 0.42f, style = Stroke(width = w * 0.08f))
    drawLine(color, Offset(w / 2, w * 0.45f), Offset(w / 2, w * 0.72f), w * 0.09f, androidx.compose.ui.graphics.StrokeCap.Round)
    drawCircle(color, w * 0.06f, Offset(w / 2, w * 0.3f))
}

fun DrawScope.drawHourglass(color: Color) {
    val w = size.width
    val stroke = Stroke(width = w * 0.08f, join = androidx.compose.ui.graphics.StrokeJoin.Round)
    drawPath(Path().apply { moveTo(w * 0.25f, w * 0.1f); lineTo(w * 0.75f, w * 0.1f); lineTo(w * 0.5f, w * 0.5f); close() }, color, style = stroke)
    drawPath(Path().apply { moveTo(w * 0.25f, w * 0.9f); lineTo(w * 0.75f, w * 0.9f); lineTo(w * 0.5f, w * 0.5f); close() }, color, style = stroke)
}

fun DrawScope.drawShapes(color: Color) {
    val w = size.width
    val stroke = Stroke(width = w * 0.08f, join = androidx.compose.ui.graphics.StrokeJoin.Round)
    drawPath(Path().apply { moveTo(w * 0.5f, w * 0.08f); lineTo(w * 0.72f, w * 0.44f); lineTo(w * 0.28f, w * 0.44f); close() }, color, style = stroke)
    drawCircle(color, w * 0.18f, Offset(w * 0.27f, w * 0.72f), style = stroke)
    drawRect(color, Offset(w * 0.57f, w * 0.56f), androidx.compose.ui.geometry.Size(w * 0.32f, w * 0.32f), style = stroke)
}

fun DrawScope.drawTrash(color: Color) {
    val w = size.width
    val stroke = Stroke(width = w * 0.08f, join = androidx.compose.ui.graphics.StrokeJoin.Round)
    drawLine(color, Offset(w * 0.12f, w * 0.24f), Offset(w * 0.88f, w * 0.24f), w * 0.08f)
    drawPath(Path().apply { moveTo(w * 0.38f, w * 0.24f); lineTo(w * 0.38f, w * 0.1f); lineTo(w * 0.62f, w * 0.1f); lineTo(w * 0.62f, w * 0.24f) }, color, style = stroke)
    drawPath(Path().apply { moveTo(w * 0.22f, w * 0.24f); lineTo(w * 0.28f, w * 0.9f); lineTo(w * 0.72f, w * 0.9f); lineTo(w * 0.78f, w * 0.24f) }, color, style = stroke)
}

fun DrawScope.drawDots(color: Color) {
    val w = size.width
    listOf(0.2f, 0.5f, 0.8f).forEach { drawCircle(color, w * 0.08f, Offset(w / 2, w * it)) }
}

fun DrawScope.drawPencil(color: Color) {
    val w = size.width
    val stroke = Stroke(width = w * 0.08f, join = androidx.compose.ui.graphics.StrokeJoin.Round)
    drawPath(Path().apply { moveTo(w * 0.12f, w * 0.88f); lineTo(w * 0.16f, w * 0.66f); lineTo(w * 0.68f, w * 0.14f); lineTo(w * 0.86f, w * 0.32f); lineTo(w * 0.34f, w * 0.84f); close() }, color, style = stroke)
}

fun DrawScope.drawClockFace(color: Color) {
    val w = size.width
    drawCircle(color, w * 0.42f, style = Stroke(width = w * 0.08f))
    drawLine(color, Offset(w / 2, w / 2), Offset(w / 2, w * 0.24f), w * 0.08f, androidx.compose.ui.graphics.StrokeCap.Round)
    drawLine(color, Offset(w / 2, w / 2), Offset(w * 0.7f, w * 0.6f), w * 0.08f, androidx.compose.ui.graphics.StrokeCap.Round)
}

fun DrawScope.drawCalendar(color: Color) {
    val w = size.width
    val stroke = Stroke(width = w * 0.08f)
    drawRoundRect(color, Offset(w * 0.12f, w * 0.18f), androidx.compose.ui.geometry.Size(w * 0.76f, w * 0.7f), androidx.compose.ui.geometry.CornerRadius(w * 0.08f), style = stroke)
    drawLine(color, Offset(w * 0.12f, w * 0.38f), Offset(w * 0.88f, w * 0.38f), w * 0.08f)
    drawLine(color, Offset(w * 0.32f, w * 0.08f), Offset(w * 0.32f, w * 0.26f), w * 0.08f)
    drawLine(color, Offset(w * 0.68f, w * 0.08f), Offset(w * 0.68f, w * 0.26f), w * 0.08f)
}

fun DrawScope.drawBattery(color: Color) {
    val w = size.width
    drawRoundRect(color, Offset(w * 0.08f, w * 0.3f), androidx.compose.ui.geometry.Size(w * 0.76f, w * 0.4f), androidx.compose.ui.geometry.CornerRadius(w * 0.08f), style = Stroke(width = w * 0.08f))
    drawRect(color, Offset(w * 0.86f, w * 0.42f), androidx.compose.ui.geometry.Size(w * 0.08f, w * 0.16f))
    drawRect(color, Offset(w * 0.18f, w * 0.4f), androidx.compose.ui.geometry.Size(w * 0.4f, w * 0.2f))
}

fun DrawScope.drawGear(color: Color) {
    val w = size.width
    val c = Offset(w / 2, w / 2)
    drawCircle(color, w * 0.28f, c, style = Stroke(width = w * 0.08f))
    drawCircle(color, w * 0.1f, c, style = Stroke(width = w * 0.08f))
    for (i in 0 until 8) {
        val a = Math.toRadians(i * 45.0)
        val dx = kotlin.math.cos(a).toFloat()
        val dy = kotlin.math.sin(a).toFloat()
        drawLine(color, Offset(c.x + dx * w * 0.3f, c.y + dy * w * 0.3f), Offset(c.x + dx * w * 0.44f, c.y + dy * w * 0.44f), w * 0.1f)
    }
}

fun DrawScope.drawFile(color: Color) {
    val w = size.width
    val stroke = Stroke(width = w * 0.08f, join = androidx.compose.ui.graphics.StrokeJoin.Round)
    drawPath(Path().apply { moveTo(w * 0.2f, w * 0.08f); lineTo(w * 0.58f, w * 0.08f); lineTo(w * 0.8f, w * 0.3f); lineTo(w * 0.8f, w * 0.92f); lineTo(w * 0.2f, w * 0.92f); close() }, color, style = stroke)
    drawPath(Path().apply { moveTo(w * 0.58f, w * 0.08f); lineTo(w * 0.58f, w * 0.3f); lineTo(w * 0.8f, w * 0.3f) }, color, style = stroke)
}

fun DrawScope.drawShare(color: Color) {
    val w = size.width
    val a = Offset(w * 0.72f, w * 0.2f)
    val b = Offset(w * 0.25f, w * 0.5f)
    val c = Offset(w * 0.72f, w * 0.8f)
    drawLine(color, a, b, w * 0.07f)
    drawLine(color, b, c, w * 0.07f)
    listOf(a, b, c).forEach { drawCircle(color, w * 0.13f, it, style = Stroke(width = w * 0.07f)) }
}

fun DrawScope.drawSwap(color: Color) {
    val w = size.width
    val cap = androidx.compose.ui.graphics.StrokeCap.Round
    drawLine(color, Offset(w * 0.15f, w * 0.35f), Offset(w * 0.85f, w * 0.35f), w * 0.08f, cap)
    drawLine(color, Offset(w * 0.85f, w * 0.35f), Offset(w * 0.65f, w * 0.17f), w * 0.08f, cap)
    drawLine(color, Offset(w * 0.15f, w * 0.65f), Offset(w * 0.85f, w * 0.65f), w * 0.08f, cap)
    drawLine(color, Offset(w * 0.15f, w * 0.65f), Offset(w * 0.35f, w * 0.83f), w * 0.08f, cap)
}

fun DrawScope.drawCross(color: Color) {
    val w = size.width
    val cap = androidx.compose.ui.graphics.StrokeCap.Round
    drawLine(color, Offset(w * 0.22f, w * 0.22f), Offset(w * 0.78f, w * 0.78f), w * 0.08f, cap)
    drawLine(color, Offset(w * 0.78f, w * 0.22f), Offset(w * 0.22f, w * 0.78f), w * 0.08f, cap)
}

fun DrawScope.drawHouse(color: Color) {
    val w = size.width
    val stroke = Stroke(width = w * 0.08f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
    drawPath(Path().apply { moveTo(w * 0.1f, w * 0.48f); lineTo(w * 0.5f, w * 0.12f); lineTo(w * 0.9f, w * 0.48f) }, color, style = stroke)
    drawPath(Path().apply { moveTo(w * 0.22f, w * 0.38f); lineTo(w * 0.22f, w * 0.88f); lineTo(w * 0.78f, w * 0.88f); lineTo(w * 0.78f, w * 0.38f) }, color, style = stroke)
    drawPath(Path().apply { moveTo(w * 0.42f, w * 0.88f); lineTo(w * 0.42f, w * 0.64f); lineTo(w * 0.58f, w * 0.64f); lineTo(w * 0.58f, w * 0.88f) }, color, style = stroke)
}

fun DrawScope.drawBrush(color: Color) {
    val w = size.width
    val stroke = Stroke(width = w * 0.08f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
    drawLine(color, Offset(w * 0.88f, w * 0.12f), Offset(w * 0.52f, w * 0.5f), w * 0.08f, androidx.compose.ui.graphics.StrokeCap.Round)
    drawPath(
        Path().apply {
            moveTo(w * 0.44f, w * 0.48f)
            lineTo(w * 0.54f, w * 0.58f)
            cubicTo(w * 0.56f, w * 0.78f, w * 0.36f, w * 0.9f, w * 0.12f, w * 0.88f)
            cubicTo(w * 0.2f, w * 0.8f, w * 0.18f, w * 0.7f, w * 0.24f, w * 0.62f)
            cubicTo(w * 0.3f, w * 0.54f, w * 0.38f, w * 0.5f, w * 0.44f, w * 0.48f)
            close()
        },
        color,
        style = stroke,
    )
}
