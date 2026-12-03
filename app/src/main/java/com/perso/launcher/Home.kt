@file:OptIn(ExperimentalFoundationApi::class)

package com.perso.launcher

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
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.basicMarquee
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandHorizontally
import kotlin.math.sign
import kotlin.math.abs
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
private const val STAR = "★"
private const val FOLDERS = "◇"
private const val LAUNCHER = "○"

private sealed interface SectionRow { val key: String }
private class AppSectionRow(val app: AppEntry) : SectionRow { override val key get() = "a:" + app.key }
private class FolderSectionRow(val folder: Folder) : SectionRow { override val key get() = "f:" + folder.id }
private class ActionSectionRow(override val key: String, val label: String, val onClick: () -> Unit) : SectionRow
private class Section(val key: String, val title: String, val rows: List<SectionRow>)

@Composable
fun Home(vm: LauncherViewModel, onAppMenu: (AppEntry) -> Unit, onFolderMenu: (String) -> Unit, onSettings: () -> Unit, onWidgetMenu: () -> Unit) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val swipeThreshold = with(density) { 60.dp.toPx() }
    val itemH = with(density) { RailItemHeight.toPx() }
    val dp = density.density
    val baseDepth = 93f * dp
    val maxDepth = 275f * dp
    val letterX = with(density) { (RailTouchWidth - RailLetterInset).toPx() }

    var scrubbing by remember { mutableStateOf(false) }
    var scrubKey by remember { mutableStateOf<String?>(null) }
    var fingerX by remember { mutableFloatStateOf(0f) }
    var fingerY by remember { mutableFloatStateOf(0f) }
    var railCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val wave = remember { Animatable(0f) }
    val bubbleAlpha = remember { Animatable(0f) }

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

    BackHandler(enabled = vm.pinnedLetter != null) { vm.pinnedLetter = null }

    Box(Modifier.fillMaxSize()) {
        val homeAlpha = animateFloatAsState(if (letter == null) 1f else 0f, tween(250), label = "home")
        val homeVisible by remember { derivedStateOf { homeAlpha.value > 0f } }
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = homeAlpha.value }
                .pointerInput(letter == null, vm.movingWidget) {
                    if (vm.movingWidget) detectTapGestures { vm.finishMovingWidget() }
                    else if (letter == null) detectTapGestures(onLongPress = { onSettings() })
                }
                .pointerInput(vm.movingWidget) {
                    if (vm.movingWidget) return@pointerInput
                    var total = 0f
                    detectVerticalDragGestures(
                        onDragStart = { total = 0f },
                        onDragEnd = {
                            if (total < -swipeThreshold) vm.openDrawer(focusSearch = true)
                            else if (total > swipeThreshold) expandNotifications(context)
                        },
                    ) { _, dy -> total += dy }
                },
        ) {
            if (homeVisible) HomeContent(vm, onAppMenu, onFolderMenu, onWidgetMenu)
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
                    .clickable { vm.openDrawer(focusSearch = true) },
                contentAlignment = Alignment.Center,
            ) { Glyph(Modifier.size(20.dp)) { drawMagnifier(it) } }
        }

        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(bottom = RailBottomGap, end = RailEdgeGap)
                .width(RailTouchWidth)
                .height(RailItemHeight * items.size)
                .systemGestureExclusion()
                .onGloballyPositioned { railCoords = it }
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
                        .size(RailItemHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    when (item) {
                        STAR -> Glyph(Modifier.size(16.dp)) { drawStar(it) }
                        FOLDERS -> Glyph(Modifier.size(13.dp)) { drawDiamond(it) }
                        LAUNCHER -> Glyph(Modifier.size(14.dp)) { drawGear(it) }
                        else -> Text(item, color = ink, fontSize = 16.sp, fontWeight = FontWeight.Normal, softWrap = false)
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
        contentPadding = PaddingValues(top = ListTop - statusTop, bottom = 160.dp),
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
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
        Column(Modifier.padding(end = RailTouchWidth + RailEdgeGap)) {
        if (vm.movingWidget) MoveBar(vm)
        if (vm.shownMusicApps.isNotEmpty()) {
            Row(Modifier.padding(start = 28.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Glyph(Modifier.size(14.dp)) { drawHeadphones(it) }
                Text("  Applis de musique", color = LocalInk.current.copy(alpha = 0.6f), fontSize = 13.sp)
            }
            vm.shownMusicApps.forEach { app ->
                AppRow(app, vm.iconStyle, big = true, onClick = { vm.launch(app) }, onLongClick = { onAppMenu(app) })
            }
        }
        Spacer(Modifier.height(10.dp))
        if (vm.favoriteItems.isEmpty() && vm.shownMusicApps.isEmpty()) {
            Text(
                "Glisse sur les lettres à droite pour tes applis.\nAppui long sur l'écran pour les réglages et les favoris.",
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
        LazyColumn(state = listState, userScrollEnabled = false, contentPadding = PaddingValues(vertical = 10.dp)) {
            items(reorder.arrange(favorites) { it.key }, key = { it.key }) { item ->
                val lift = reorder.liftOf(item.key)
                Box(reorderableItem(reorder, item.key)) {
                    when (item) {
                        is AppItem -> AppRow(item.app, vm.iconStyle, big = true, onClick = { vm.launch(item.app) }, onLongClick = null, lift = lift)
                        is FolderItem -> FolderRow(vm, item.folder, big = true, onLongClick = null, lift = lift)
                    }
                }
            }
        }
        vm.homeSuggestion?.let { app ->
            AppRow(app, vm.iconStyle, big = true, onClick = { vm.launch(app) }, onLongClick = { onAppMenu(app) })
        }
        }
    }
}

@Composable
private fun Widget(vm: LauncherViewModel, onWidgetMenu: () -> Unit) {
    val media = vm.media.takeIf { vm.showMedia && vm.mediaAccess }
    val mediaShown = media != null && !vm.mediaDismissed
    val density = LocalDensity.current
    val drag = Modifier.pointerInput(vm.movingWidget) {
        if (vm.movingWidget) detectVerticalDragGestures { change, dy ->
            change.consume()
            vm.moveWidget((vm.widgetOffset + dy / density.density).coerceIn(0f, MaxWidgetOffset))
        }
    }
    Column(drag) {
        if (vm.mediaPlacement == MediaPlacement.BESIDE) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
            ) {
                var columnHeight by remember { mutableIntStateOf(0) }
                var clockInkTop by remember { mutableFloatStateOf(0f) }
                var dateGap by remember { mutableFloatStateOf(0f) }
                var eventGap by remember { mutableFloatStateOf(0f) }
                val bottomGap = (if (vm.event != null) eventGap else dateGap) + 4f * density.density
                Column(
                    Modifier.weight(1f, fill = false).onSizeChanged { columnHeight = it.height },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Clock(vm, onWidgetMenu, scale = if (mediaShown) 0.8f else 1f, trim = true) { clockInkTop = it }
                    InfoLine(vm, onWidgetMenu, compact = true) { dateGap = it }
                    vm.event?.let { EventLine(vm, it, onWidgetMenu, compact = true) { gap -> eventGap = gap } }
                }
                MediaSlot(vm, media, horizontal = true) { CompactMediaCard(vm, it, onWidgetMenu, columnHeight, clockInkTop, bottomGap) }
            }
        } else {
            Column(Modifier.padding(end = RailTouchWidth + RailEdgeGap)) {
                Clock(vm, onWidgetMenu, scale = 1f, trim = false)
                InfoLine(vm, onWidgetMenu, compact = false)
                vm.event?.let { EventLine(vm, it, onWidgetMenu, compact = false) }
                MediaSlot(vm, media, horizontal = false) { MediaCard(vm, it, onWidgetMenu) }
            }
        }
        if (vm.showMedia && !vm.mediaAccess) MediaAccessHint()
    }
}

private const val MaxWidgetOffset = 320f

private val TrimmedLine = androidx.compose.ui.text.TextStyle(
    lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
        androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center,
        androidx.compose.ui.text.style.LineHeightStyle.Trim.Both,
    ),
)

@Composable
private fun MoveBar(vm: LauncherViewModel) {
    val ink = LocalInk.current
    val density = LocalDensity.current
    BackHandler { vm.finishMovingWidget() }
    Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(2.dp).background(ink.copy(alpha = 0.2f)))
        Row(horizontalArrangement = Arrangement.spacedBy(48.dp)) {
            Box(
                Modifier.size(40.dp).shadow(4.dp, CircleShape).background(paperColor(), CircleShape).clickable { vm.moveWidget(0f) },
                contentAlignment = Alignment.Center,
            ) { Glyph(Modifier.size(18.dp)) { drawReset(it) } }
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
                Modifier.size(40.dp).shadow(4.dp, CircleShape).background(paperColor(), CircleShape).clickable { vm.finishMovingWidget() },
                contentAlignment = Alignment.Center,
            ) { Glyph(Modifier.size(18.dp)) { drawCheck(it) } }
        }
    }
}

@Composable
private fun MediaSlot(vm: LauncherViewModel, media: MediaInfo?, horizontal: Boolean, card: @Composable (MediaInfo) -> Unit) {
    var last by remember { mutableStateOf(media) }
    if (media != null) last = media
    AnimatedVisibility(
        visible = media != null && !vm.mediaDismissed,
        enter = fadeIn(tween(250)) + if (horizontal) expandHorizontally(tween(250)) else expandVertically(tween(250)),
        exit = fadeOut(tween(150)) + if (horizontal) shrinkHorizontally(tween(200)) else shrinkVertically(tween(200)),
    ) {
        last?.let { m -> SwipeToDismiss(onDismiss = vm::dismissMedia) { card(m) } }
    }
}

@Composable
private fun Clock(vm: LauncherViewModel, onWidgetMenu: () -> Unit, scale: Float, trim: Boolean, onInkTop: (Float) -> Unit = {}) {
    val context = LocalContext.current
    val ink = LocalInk.current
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
    when (vm.clockStyle) {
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
            modifier = modifier,
        )
        ClockStyle.BOLD -> Text(time, color = ink, fontFamily = BigShoulders, fontWeight = FontWeight.Black, fontSize = 84.sp * scale, lineHeight = 84.sp * scale, softWrap = false, style = if (trim) TrimmedLine else androidx.compose.ui.text.TextStyle.Default, onTextLayout = ink2, modifier = modifier)
        ClockStyle.THIN -> Text(
            time,
            color = ink,
            fontWeight = FontWeight.ExtraLight,
            fontSize = 66.sp * scale,
            softWrap = false,
            style = if (trim) TrimmedLine.copy(lineHeight = 66.sp * scale) else androidx.compose.ui.text.TextStyle.Default,
            onTextLayout = ink2,
            modifier = modifier,
        )
        else -> FittedClock(time, vm.clockStyle, scale, trim, modifier, ink2)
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
private fun FittedClock(time: String, style: ClockStyle, scale: Float, trim: Boolean, modifier: Modifier, onTextLayout: (TextLayoutResult) -> Unit) {
    val ink = LocalInk.current
    val family = remember(style) { FontFamily(Font(style.font!!)) }
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier) {
        val wanted = style.size.sp * scale
        val base = (if (trim) TrimmedLine else androidx.compose.ui.text.TextStyle.Default)
            .copy(fontFamily = family, fontSize = wanted, lineHeight = wanted)
        val width = measurer.measure(time, base, softWrap = false).size.width
        val fit = if (width > constraints.maxWidth) wanted * (constraints.maxWidth.toFloat() / width) else wanted
        Text(time, color = ink, softWrap = false, maxLines = 1, style = base.copy(fontSize = fit, lineHeight = fit), onTextLayout = onTextLayout)
    }
}

@Composable
private fun InfoLine(vm: LauncherViewModel, onWidgetMenu: () -> Unit, compact: Boolean, onBaselineGap: (Float) -> Unit = {}) {
    val context = LocalContext.current
    val ink = LocalInk.current
    val battery = rememberBattery()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(60_000 - now % 60_000)
        }
    }
    Row(
        Modifier
            .padding(horizontal = if (compact) 0.dp else 28.dp)
            .padding(top = 6.dp, bottom = 4.dp)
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
            SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(Date(now)),
            color = ink,
            fontSize = 15.sp,
            softWrap = false,
            onTextLayout = { onBaselineGap(it.size.height - it.lastBaseline) },
        )
        if (vm.showBattery && battery != null) {
            Spacer(Modifier.width(10.dp))
            if (battery.second) Glyph(Modifier.size(12.dp)) { drawBolt(it) }
            Text(" ${battery.first}%", color = ink, fontSize = 15.sp, softWrap = false)
        }
    }
}

@Composable
private fun EventLine(vm: LauncherViewModel, e: EventInfo, onWidgetMenu: () -> Unit, compact: Boolean, onBaselineGap: (Float) -> Unit = {}) {
    val ink = LocalInk.current
    val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
    val time = (if (e.allDay) "Toute la journée" else "${fmt.format(Date(e.begin))}–${fmt.format(Date(e.end))}") +
        if (e.more > 0) " +${e.more}" else ""
    if (compact) {
        Column(
            Modifier
                .combinedClickable(onClick = { vm.openEvent(e) }, onLongClick = onWidgetMenu)
                .padding(top = 8.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(e.title, color = ink, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(
                time,
                color = ink.copy(alpha = 0.7f),
                fontSize = 14.sp,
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
                .padding(top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(e.title, color = ink, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            Text(" · $time", color = ink, fontSize = 15.sp, maxLines = 1, softWrap = false)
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
            android.content.ComponentName(context, MediaListener::class.java).flattenToString(),
        )
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

@Composable
private fun MediaCard(vm: LauncherViewModel, media: MediaInfo, onWidgetMenu: () -> Unit) {
    val ink = LocalInk.current
    Row(
        Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = vm::openMediaApp, onLongClick = onWidgetMenu)
            .padding(horizontal = 28.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumArt(media, Modifier.size(76.dp))
        Column(Modifier.weight(1f).padding(start = 18.dp)) {
            Text(media.title, color = ink, fontSize = 15.sp, maxLines = 1, modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE))
            Spacer(Modifier.height(2.dp))
            Text(media.artist, color = ink.copy(alpha = 0.7f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(10.dp))
            MediaControls(vm, media, play = 42.dp, skip = 36.dp, gap = 12.dp)
        }
    }
}

@Composable
private fun CompactMediaCard(vm: LauncherViewModel, media: MediaInfo, onWidgetMenu: () -> Unit, heightPx: Int, topPx: Float, bottomPx: Float) {
    val ink = LocalInk.current
    val density = LocalDensity.current
    val height = with(density) { heightPx.toDp() }
    Column(
        Modifier
            .width(120.dp)
            .then(if (heightPx > 0) Modifier.height(height) else Modifier)
            .combinedClickable(onClick = vm::openMediaApp, onLongClick = onWidgetMenu)
            .padding(top = with(density) { topPx.toDp() }, bottom = with(density) { bottomPx.toDp() }),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        AlbumArt(media, Modifier.weight(1f, fill = false).aspectRatio(1f, matchHeightConstraintsFirst = true))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(8.dp))
            Text(media.title, color = ink, fontSize = 13.sp, maxLines = 1, modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE))
            Spacer(Modifier.height(6.dp))
            MediaControls(vm, media, play = 34.dp, skip = 30.dp, gap = 2.dp)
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
private fun MediaControls(vm: LauncherViewModel, media: MediaInfo, play: Dp, skip: Dp, gap: Dp) {
    val ink = LocalInk.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(gap)) {
        MediaButton(Modifier.size(skip), vm::mediaPrevious) { drawSkip(it, forward = false) }
        Box(
            Modifier
                .size(play)
                .border(1.5.dp, ink, CircleShape)
                .clip(CircleShape)
                .clickable { vm.mediaPlayPause() },
            contentAlignment = Alignment.Center,
        ) {
            Glyph(Modifier.size(play * 0.38f)) { if (media.playing) drawPause(it) else drawPlay(it) }
        }
        MediaButton(Modifier.size(skip), vm::mediaNext) { drawSkip(it, forward = true) }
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
private fun MediaButton(modifier: Modifier, onClick: () -> Unit, draw: DrawScope.(Color) -> Unit) {
    Box(modifier.clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Glyph(Modifier.size(16.dp), draw)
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

private fun DrawScope.drawBolt(color: Color) {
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
