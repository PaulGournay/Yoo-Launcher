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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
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
fun Home(vm: LauncherViewModel, onAppMenu: (AppEntry) -> Unit, onFolderMenu: (String) -> Unit, onSettings: () -> Unit) {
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

    val sections = buildList {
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
    val items = listOf(STAR) + sections.map { it.key }
    val letter = if (scrubbing) scrubKey else vm.pinnedLetter

    BackHandler(enabled = vm.pinnedLetter != null) { vm.pinnedLetter = null }

    Box(Modifier.fillMaxSize()) {
        val homeAlpha by animateFloatAsState(if (letter == null) 1f else 0f, tween(250), label = "home")
        Box(
            Modifier
                .fillMaxSize()
                .padding(end = RailTouchWidth + RailEdgeGap)
                .alpha(homeAlpha)
                .pointerInput(letter == null) {
                    if (letter == null) detectTapGestures(onLongPress = { onSettings() })
                }
                .pointerInput(Unit) {
                    var total = 0f
                    detectVerticalDragGestures(
                        onDragStart = { total = 0f },
                        onDragEnd = {
                            if (total < -swipeThreshold) vm.openDrawer(focusSearch = false)
                            else if (total > swipeThreshold) expandNotifications(context)
                        },
                    ) { _, dy -> total += dy }
                },
        ) {
            if (homeAlpha > 0f) HomeContent(vm, onAppMenu, onFolderMenu)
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
            val depth = (baseDepth + (letterX - fingerX)).coerceIn(baseDepth * 0.8f, maxDepth) * wave.value
            val spread = 200f * dp * (baseDepth + (letterX - fingerX)).coerceIn(baseDepth * 0.8f, maxDepth)
            val ink = LocalInk.current.copy(alpha = 0.9f)
            items.forEachIndexed { i, item ->
                val d = i * itemH + itemH / 2 - fingerY
                val dx = -depth * exp(-(d * d) / spread)
                Box(
                    Modifier
                        .offset { IntOffset((letterX - itemH / 2 + dx).roundToInt(), (i * itemH).roundToInt()) }
                        .size(RailItemHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    when (item) {
                        STAR -> Glyph(Modifier.size(16.dp)) { drawStar(it) }
                        FOLDERS -> Glyph(Modifier.size(13.dp)) { drawDiamond(it) }
                        LAUNCHER -> Glyph(Modifier.size(8.dp)) { drawRing(it) }
                        else -> Text(item, color = ink, fontSize = 16.sp, fontWeight = FontWeight.Normal, softWrap = false)
                    }
                }
            }
        }

        val coords = railCoords
        if (bubbleAlpha.value > 0f && coords != null) {
            val bubble = 44f * dp
            val origin = coords.positionInRoot()
            val x = (origin.x + fingerX - 129f * dp).coerceAtLeast(14f * dp + bubble / 2) - bubble / 2
            val y = origin.y + fingerY - bubble / 2
            Box(
                Modifier
                    .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                    .alpha(bubbleAlpha.value)
                    .size(44.dp)
                    .shadow(7.dp, CircleShape)
                    .background(paperColor(), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                when (val key = scrubKey) {
                    null -> Glyph(Modifier.size(20.dp)) { drawStar(it) }
                    FOLDERS -> Glyph(Modifier.size(18.dp)) { drawDiamond(it) }
                    LAUNCHER -> Glyph(Modifier.size(10.dp)) { drawRing(it) }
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
    val othersAlpha by animateFloatAsState(if (othersVisible) 1f else 0f, tween(190), label = "others")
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
            val alpha = if (section.key == selected) 1f else othersAlpha
            item(key = "h:" + section.key) {
                Text(
                    section.title,
                    color = LocalInk.current.copy(alpha = 0.85f),
                    fontSize = 18.sp,
                    modifier = Modifier.alpha(alpha).padding(start = 49.dp, top = 8.dp, bottom = 4.dp),
                )
            }
            items(section.rows, key = { section.key + it.key }) { row ->
                Box(Modifier.alpha(alpha)) {
                    when (row) {
                        is AppSectionRow -> AppRow(row.app, vm.iconStyle, big = true, onClick = { vm.launch(row.app) }, onLongClick = { onAppMenu(row.app) })
                        is FolderSectionRow -> FolderRow(vm, row.folder, big = true, onLongClick = { onFolderMenu(row.folder.id) })
                        is ActionSectionRow -> ItemRow(row.label, true, true, onClick = row.onClick, onLongClick = row.onClick) {
                            Glyph(Modifier.size(it)) { c -> drawRing(c) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeContent(vm: LauncherViewModel, onAppMenu: (AppEntry) -> Unit, onFolderMenu: (String) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(top = 28.dp),
    ) {
        Clock(vm)
        InfoLine(vm)
        vm.event?.let { EventLine(vm, it) }
        if (vm.showMedia) {
            val media = vm.media
            when {
                !vm.mediaAccess -> MediaAccessHint()
                media != null -> MediaCard(vm, media)
            }
        }
        if (vm.audioOutputConnected && vm.musicApps.isNotEmpty()) {
            Row(Modifier.padding(start = 28.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Glyph(Modifier.size(14.dp)) { drawHeadphones(it) }
                Text("  Applis de musique", color = LocalInk.current.copy(alpha = 0.6f), fontSize = 13.sp)
            }
            vm.musicApps.forEach { app ->
                AppRow(app, vm.iconStyle, big = true, onClick = { vm.launch(app) }, onLongClick = { onAppMenu(app) })
            }
        }
        Spacer(Modifier.height(12.dp))
        if (vm.favoriteItems.isEmpty()) {
            Text(
                "Glisse sur les lettres à droite pour tes applis.\nAppui long sur l'écran pour les réglages et les favoris.",
                color = LocalInk.current.copy(alpha = 0.7f),
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 28.dp),
            )
        }
        vm.favoriteItems.forEach { item ->
            when (item) {
                is AppItem -> AppRow(item.app, vm.iconStyle, big = true, onClick = { vm.launch(item.app) }, onLongClick = { onAppMenu(item.app) })
                is FolderItem -> FolderRow(vm, item.folder, big = true, onLongClick = { onFolderMenu(item.folder.id) })
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Clock(vm: LauncherViewModel) {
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
    val openAlarms = Modifier.clickable {
        context.startActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
    val modifier = openAlarms.padding(horizontal = 28.dp)
    when (vm.clockStyle) {
        ClockStyle.RELIEF -> Text(
            time.replace(":", ""),
            fontFamily = BebasNeue,
            fontSize = 104.sp,
            lineHeight = 96.sp,
            style = androidx.compose.ui.text.TextStyle(
                brush = Brush.linearGradient(listOf(ink.copy(alpha = 0.25f), ink.copy(alpha = 0.75f), ink.copy(alpha = 0.35f))),
                shadow = androidx.compose.ui.graphics.Shadow(ink.copy(alpha = 0.35f), Offset(6f, 6f), 10f),
            ),
            modifier = modifier,
        )
        ClockStyle.BOLD -> Text(time, color = ink, fontFamily = BigShoulders, fontWeight = FontWeight.Black, fontSize = 84.sp, lineHeight = 84.sp, modifier = modifier)
        ClockStyle.THIN -> Text(time, color = ink, fontWeight = FontWeight.ExtraLight, fontSize = 66.sp, modifier = modifier)
    }
}

@Composable
private fun InfoLine(vm: LauncherViewModel) {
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
            .padding(horizontal = 28.dp, vertical = 2.dp)
            .clickable {
                context.startActivity(
                    Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(Date(now)), color = ink, fontSize = 15.sp)
        if (vm.showBattery && battery != null) {
            Spacer(Modifier.width(10.dp))
            if (battery.second) Glyph(Modifier.size(12.dp)) { drawBolt(it) }
            Text(" ${battery.first}%", color = ink, fontSize = 15.sp)
        }
    }
}

@Composable
private fun EventLine(vm: LauncherViewModel, e: EventInfo) {
    val ink = LocalInk.current
    val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
    val time = if (e.allDay) "Toute la journée" else "${fmt.format(Date(e.begin))}–${fmt.format(Date(e.end))}"
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { vm.openEvent(e) }
            .padding(horizontal = 28.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).background(ink, CircleShape))
        Spacer(Modifier.width(10.dp))
        Text(e.title, color = ink, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        Text(" · $time" + if (e.more > 0) " +${e.more}" else "", color = ink.copy(alpha = 0.7f), fontSize = 14.sp, maxLines = 1)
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
private fun MediaCard(vm: LauncherViewModel, media: MediaInfo) {
    val ink = LocalInk.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { vm.openMediaApp() }
            .padding(horizontal = 28.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(84.dp)
                .shadow(4.dp, RoundedCornerShape(10.dp))
                .clip(RoundedCornerShape(10.dp))
                .background(ink.copy(alpha = 0.1f)),
        ) {
            media.art?.let { Image(it, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
        }
        Column(Modifier.weight(1f).padding(start = 18.dp)) {
            Text(media.title, color = ink, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(media.artist, color = ink.copy(alpha = 0.7f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MediaButton(Modifier.size(40.dp), vm::mediaPrevious) { drawSkip(it, forward = false) }
                Spacer(Modifier.width(12.dp))
                Box(
                    Modifier
                        .size(48.dp)
                        .border(1.5.dp, ink, CircleShape)
                        .clip(CircleShape)
                        .clickable { vm.mediaPlayPause() },
                    contentAlignment = Alignment.Center,
                ) {
                    Glyph(Modifier.size(18.dp)) { if (media.playing) drawPause(it) else drawPlay(it) }
                }
                Spacer(Modifier.width(12.dp))
                MediaButton(Modifier.size(40.dp), vm::mediaNext) { drawSkip(it, forward = true) }
            }
        }
    }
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

fun DrawScope.drawRing(color: Color) {
    drawCircle(color, size.minDimension * 0.4f, style = Stroke(width = size.minDimension * 0.045f))
}

private fun DrawScope.drawStar(color: Color) {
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

private fun DrawScope.drawPlay(color: Color) {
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
