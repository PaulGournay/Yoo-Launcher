package com.perso.launcher

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridItemInfo
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.toOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class ReorderState internal constructor(
    private val list: LazyListState,
    private val scope: CoroutineScope,
    private val haptic: HapticFeedback,
    private val lazyKey: (String) -> Any,
    private val autoScroll: Boolean,
    private val edgePx: Float,
    private val maxSpeedPx: Float,
    internal val holdSlopPx: Float,
) {
    internal var keys: List<String> = emptyList()
    internal var onReorder: (List<String>) -> Unit = {}
    internal var onHold: (String) -> Unit = {}

    var draggingKey by mutableStateOf<String?>(null); private set
    private var order by mutableStateOf<List<String>?>(null)
    private var byLazyKey: Map<Any, String> = emptyMap()
    private var startTop = 0f
    private var dragged by mutableFloatStateOf(0f)
    private var settlingKey by mutableStateOf<String?>(null)
    private var settleOffset by mutableFloatStateOf(0f)
    private var scrollJob: Job? = null
    private var settleJob: Job? = null

    fun <T> arrange(items: List<T>, key: (T) -> String): List<T> {
        val current = order ?: return items
        val byKey = items.associateBy(key)
        return current.mapNotNull { byKey[it] }
    }

    fun isLifted(key: String) = key == draggingKey || key == settlingKey

    fun offsetOf(key: String): Float = when (key) {
        draggingKey -> info(key)?.let { visualTop(it) - it.offset } ?: 0f
        settlingKey -> settleOffset
        else -> 0f
    }

    private fun info(key: String): LazyListItemInfo? {
        val k = lazyKey(key)
        return list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == k }
    }

    private fun visualTop(item: LazyListItemInfo): Float {
        val layout = list.layoutInfo
        val current = order ?: keys
        val first = current.firstOrNull()?.let(::info)
        val last = current.lastOrNull()?.let(::info)
        val min = maxOf(layout.viewportStartOffset, first?.offset ?: layout.viewportStartOffset).toFloat()
        val end = minOf(layout.viewportEndOffset, last?.let { it.offset + it.size } ?: layout.viewportEndOffset)
        return (startTop + dragged).coerceIn(min, maxOf(min, (end - item.size).toFloat()))
    }

    internal fun start(key: String): Boolean {
        if (draggingKey != null || key !in keys) return false
        val item = info(key) ?: return false
        startTop = item.offset + offsetOf(key)
        settleJob?.cancel()
        settlingKey = null
        dragged = 0f
        order = keys
        byLazyKey = keys.associateBy(lazyKey)
        draggingKey = key
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (autoScroll) scrollJob = scope.launch { autoScroll() }
        return true
    }

    internal fun dragBy(dy: Float) {
        dragged += dy
        swapIfNeeded()
    }

    internal fun drop() {
        val key = draggingKey ?: return
        val final = order ?: keys
        scrollJob?.cancel()
        val from = offsetOf(key)
        settleOffset = from
        settlingKey = key
        draggingKey = null
        order = null
        if (final != keys) onReorder(final)
        settleJob = scope.launch {
            animate(from, 0f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) { v, _ -> settleOffset = v }
            settlingKey = null
        }
    }

    private fun swapIfNeeded() {
        val key = draggingKey ?: return
        val current = order ?: return
        val item = info(key) ?: return
        val center = visualTop(item) + item.size / 2f
        val from = current.indexOf(key)
        var to = -1
        val target = list.layoutInfo.visibleItemsInfo.firstOrNull { other ->
            val index = byLazyKey[other.key]?.let(current::indexOf) ?: -1
            // Tant que la mise en page n'a pas suivi le dernier échange, l'ordre affiché contredit `order` : on attend.
            val ok = index >= 0 && other.index != item.index && center >= other.offset && center < other.offset + other.size &&
                (other.index > item.index) == (index > from)
            if (ok) to = index
            ok
        } ?: return
        if (list.firstVisibleItemIndex == item.index || list.firstVisibleItemIndex == target.index) {
            list.requestScrollToItem(list.firstVisibleItemIndex, list.firstVisibleItemScrollOffset)
        }
        order = current.toMutableList().apply { add(to, removeAt(from)) }
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    private suspend fun autoScroll() {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val seconds = (now - last) / 1_000_000_000f
            last = now
            val key = draggingKey ?: return
            val current = order ?: return
            val item = info(key) ?: continue
            val layout = list.layoutInfo
            val top = visualTop(item)
            val bottom = top + item.size
            val index = current.indexOf(key)
            val speed = when {
                index > 0 && top < layout.viewportStartOffset + edgePx -> (top - layout.viewportStartOffset - edgePx) / edgePx
                index < current.lastIndex && bottom > layout.viewportEndOffset - edgePx -> (bottom - layout.viewportEndOffset + edgePx) / edgePx
                else -> 0f
            }
            if (speed != 0f) {
                list.scrollBy(speed.coerceIn(-1f, 1f) * maxSpeedPx * seconds)
                swapIfNeeded()
            }
        }
    }
}

@Composable
fun rememberReorderState(
    list: LazyListState,
    keys: List<String>,
    autoScroll: Boolean,
    lazyKey: (String) -> Any = { it },
    onHold: (String) -> Unit = {},
    onReorder: (List<String>) -> Unit,
): ReorderState {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val state = remember(list) {
        with(density) { ReorderState(list, scope, haptic, lazyKey, autoScroll, 56.dp.toPx(), 800.dp.toPx(), 8.dp.toPx()) }
    }
    SideEffect {
        state.keys = keys
        state.onReorder = onReorder
        state.onHold = onHold
    }
    return state
}

@Composable
fun ReorderState.liftOf(key: String): Float = animateFloatAsState(if (draggingKey == key) 1f else 0f, label = "lift").value

/** Racine d'un élément : appui long puis glisser, ou glisser direct depuis les [handleWidth] de droite ; lâcher sans bouger appelle `onHold`. */
fun LazyItemScope.reorderableItem(state: ReorderState, key: String, handleWidth: Dp = 0.dp): Modifier {
    val lifted = state.isLifted(key)
    return Modifier
        .reorderGesture(state, key, handleWidth)
        .zIndex(if (lifted) 1f else 0f)
        .animateItem(
            fadeInSpec = null,
            placementSpec = if (lifted) null else spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset.VisibilityThreshold),
            fadeOutSpec = null,
        )
        .graphicsLayer { translationY = state.offsetOf(key) }
}

private val LiftShape = RoundedCornerShape(12.dp)

fun Modifier.lifted(lift: Float, ink: Color, paper: Color): Modifier = if (lift == 0f) this else this
    .graphicsLayer {
        scaleX = 1f + 0.03f * lift
        scaleY = scaleX
        shadowElevation = 6.dp.toPx() * lift
        shape = LiftShape
        clip = true
    }
    .background(lerp(paper, ink, 0.05f).copy(alpha = lift), LiftShape)

private fun Modifier.reorderGesture(state: ReorderState, key: String, handleWidth: Dp): Modifier = pointerInput(state, key) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val onHandle = handleWidth > 0.dp && down.position.x >= size.width - handleWidth.toPx()
        val firstDy = if (onHandle) {
            val slop = awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() } ?: return@awaitEachGesture
            slop.position.y - down.position.y
        } else {
            if (!awaitHold(down)) return@awaitEachGesture
            0f
        }
        if (!state.start(key)) return@awaitEachGesture
        var moved = onHandle
        var travel = Offset.Zero
        try {
            state.dragBy(firstDy)
            // Passe Initial : le glisser consomme tout avant les clics de la ligne, donc lâcher n'ouvre pas l'appli.
            while (true) {
                val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                val delta = change.positionChangeIgnoreConsumed()
                change.consume()
                if (!change.pressed) break
                travel += delta
                if (travel.getDistance() > state.holdSlopPx) moved = true
                state.dragBy(delta.y)
            }
        } finally {
            state.drop()
        }
        if (!moved) state.onHold(key)
    }
}

private suspend fun AwaitPointerEventScope.awaitHold(down: PointerInputChange): Boolean =
    withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
        while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed || change.isConsumed || (change.position - down.position).getDistance() > viewConfiguration.touchSlop) break
        }
    } == null

class GridReorderState internal constructor(
    private val grid: LazyGridState,
    private val scope: CoroutineScope,
    private val haptic: HapticFeedback,
    internal val holdSlopPx: Float,
) {
    internal var keys: List<String> = emptyList()
    internal var onReorder: (List<String>) -> Unit = {}
    internal var onHold: (String) -> Unit = {}

    var draggingKey by mutableStateOf<String?>(null); private set
    private var order by mutableStateOf<List<String>?>(null)
    private var startPos = Offset.Zero
    private var dragged by mutableStateOf(Offset.Zero)
    private var settlingKey by mutableStateOf<String?>(null)
    private var settleOffset by mutableStateOf(Offset.Zero)
    private var settleJob: Job? = null

    fun <T> arrange(items: List<T>, key: (T) -> String): List<T> {
        val current = order ?: return items
        val byKey = items.associateBy(key)
        return current.mapNotNull { byKey[it] }
    }

    fun isLifted(key: String) = key == draggingKey || key == settlingKey

    fun offsetOf(key: String): Offset = when (key) {
        draggingKey -> info(key)?.let { startPos + dragged - it.offset.toOffset() } ?: Offset.Zero
        settlingKey -> settleOffset
        else -> Offset.Zero
    }

    private fun info(key: String): LazyGridItemInfo? = grid.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }

    internal fun start(key: String): Boolean {
        if (draggingKey != null || key !in keys) return false
        val item = info(key) ?: return false
        startPos = item.offset.toOffset() + offsetOf(key)
        settleJob?.cancel()
        settlingKey = null
        dragged = Offset.Zero
        order = keys
        draggingKey = key
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        return true
    }

    internal fun dragBy(delta: Offset) {
        dragged += delta
        swapIfNeeded()
    }

    internal fun drop() {
        val key = draggingKey ?: return
        val final = order ?: keys
        val from = offsetOf(key)
        settleOffset = from
        settlingKey = key
        draggingKey = null
        order = null
        if (final != keys) onReorder(final)
        settleJob = scope.launch {
            animate(Offset.VectorConverter, from, Offset.Zero, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) { v, _ -> settleOffset = v }
            settlingKey = null
        }
    }

    private fun swapIfNeeded() {
        val key = draggingKey ?: return
        val current = order ?: return
        val item = info(key) ?: return
        val center = startPos + dragged + Offset(item.size.width / 2f, item.size.height / 2f)
        val from = current.indexOf(key)
        var to = -1
        grid.layoutInfo.visibleItemsInfo.firstOrNull { other ->
            val index = current.indexOf(other.key)
            val ok = index >= 0 && other.index != item.index &&
                center.x >= other.offset.x && center.x < other.offset.x + other.size.width &&
                center.y >= other.offset.y && center.y < other.offset.y + other.size.height &&
                (other.index > item.index) == (index > from)
            if (ok) to = index
            ok
        } ?: return
        order = current.toMutableList().apply { add(to, removeAt(from)) }
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
}

@Composable
fun rememberGridReorderState(grid: LazyGridState, keys: List<String>, onHold: (String) -> Unit, onReorder: (List<String>) -> Unit): GridReorderState {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val state = remember(grid) { with(density) { GridReorderState(grid, scope, haptic, 8.dp.toPx()) } }
    SideEffect {
        state.keys = keys
        state.onReorder = onReorder
        state.onHold = onHold
    }
    return state
}

@Composable
fun GridReorderState.liftOf(key: String): Float = animateFloatAsState(if (draggingKey == key) 1f else 0f, label = "lift").value

/** Appui long puis glisser dans les deux sens ; lâcher sans bouger appelle `onHold`. */
fun Modifier.gridReorderGesture(state: GridReorderState, key: String): Modifier = pointerInput(state, key) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        if (!awaitHold(down) || !state.start(key)) return@awaitEachGesture
        var moved = false
        var travel = Offset.Zero
        try {
            while (true) {
                val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                val delta = change.positionChangeIgnoreConsumed()
                change.consume()
                if (!change.pressed) break
                travel += delta
                if (travel.getDistance() > state.holdSlopPx) moved = true
                state.dragBy(delta)
            }
        } finally {
            state.drop()
        }
        if (!moved) state.onHold(key)
    }
}
