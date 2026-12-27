package com.perso.launcher

import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.key
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/*
 * Aperçus des réglages. L'accueil miniature utilise les vrais composants de l'accueil, avec une densité réduite :
 * il montre donc toujours ce que l'accueil affichera, sans second dessin à tenir à jour.
 */

/** Ce que montre l'accueil miniature d'une page de réglages. */
enum class PreviewScene { HOME, FAVORITES, MUSIC, THEME, DAY, NIGHT }

private const val PreviewScreenDp = 400
private const val DayMinutes = 24 * 60

/** Pochette d'exemple quand aucune musique n'est en cours. */
private val sampleArt: ImageBitmap by lazy {
    val n = 96
    val colors = intArrayOf(0xFFE0457B.toInt(), 0xFFF2A33A.toInt(), 0xFF3A6BD0.toInt(), 0xFF2BB59A.toInt())
    val bitmap = android.graphics.Bitmap.createBitmap(n, n, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    canvas.drawColor(colors[0])
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    listOf(Triple(0.8f, 0.2f, 0.5f), Triple(0.75f, 0.85f, 0.45f), Triple(0.15f, 0.9f, 0.35f)).forEachIndexed { i, (x, y, r) ->
        paint.color = colors[i + 1]
        canvas.drawCircle(x * n, y * n, r * n, paint)
    }
    bitmap.asImageBitmap()
}

private fun LauncherViewModel.previewMedia() = (media ?: MediaInfo("Ta musique", "Artiste", sampleArt, true)).copy(playing = true)

private fun sampleEvent(): EventInfo {
    val begin = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 14); set(Calendar.MINUTE, 30) }.timeInMillis
    return EventInfo(0, "Café avec Léa", begin, begin + 3_600_000, allDay = false, more = 0)
}

@Composable
fun nowText(): String =
    SimpleDateFormat(if (DateFormat.is24HourFormat(LocalContext.current)) "HH:mm" else "h:mm", Locale.getDefault()).format(Date())

/** Haut de l'accueil en miniature, avec les réglages en cours. Ne réagit pas au toucher. */
@Composable
fun HomePreview(vm: LauncherViewModel, scene: PreviewScene, width: Dp, height: Dp, modifier: Modifier = Modifier) {
    val config = LocalConfiguration.current
    val screen = if (LocalWide.current) PreviewScreenDp else minOf(config.screenWidthDp, config.screenHeightDp)
    val tall = maxOf(config.screenWidthDp, config.screenHeightDp)
    val full = LocalDensity.current
    val scale = width.value / screen
    val shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 10.dp, bottomEnd = 10.dp)
    val night = scene == PreviewScene.NIGHT
    val playing = scene == PreviewScene.MUSIC && vm.player
    val animated = playing && vm.musicCloud
    val media = vm.previewMedia()
    val palette by rememberArtworkPalette(if (animated) media.art else null)
    val dark = isSystemInDarkTheme()
    val ink = when {
        animated -> if (dark) Color.White else CloudInkLight
        night -> Color.White
        else -> vm.inkColor
    }
    val clockInk = if (animated && vm.musicBackground == MusicBackground.CLOUD) clockColorOf(palette, dark) else ink
    Box(
        modifier
            .size(width, height)
            .shadow(6.dp, shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clearAndSetSemantics { contentDescription = "Aperçu de l'accueil" },
    ) {
        CompositionLocalProvider(
            LocalDensity provides Density(full.density * scale, full.fontScale),
            LocalWide provides false,
            LocalInk provides ink,
            LocalClockInk provides clockInk,
            LocalHalo provides (vm.bouquet != null && !animated),
            LocalIconBadge provides vm.iconBadge,
        ) {
            Box(Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).requiredSize(screen.dp, tall.dp)) {
                CurrentWallpaper(vm, Modifier.fillMaxSize())
                if (night) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.65f)))
                if (animated) MusicBackdrop(vm.musicBackground, media.art, palette, running = !vm.touching, dark = dark)
                ProvideTextStyle(LocalTextStyle.current.copy(fontFamily = listFamily(vm.listFont))) {
                    Column(Modifier.fillMaxSize().padding(top = 28.dp)) {
                        Widget(
                            vm,
                            onWidgetMenu = {},
                            demo = WidgetDemo(
                                media = media.takeIf { playing && vm.showMedia },
                                event = if (scene != PreviewScene.FAVORITES && scene != PreviewScene.THEME && vm.showEvent && vm.hasCalendarPermission()) vm.event ?: sampleEvent() else null,
                                sleeping = night,
                            ),
                        )
                        Spacer(Modifier.height(12.dp))
                        PreviewRows(vm, scene)
                    }
                }
            }
        }
        // Couvre l'aperçu : ses boutons sont décoratifs, seul le défilement de la page passe.
        Box(Modifier.fillMaxSize().pointerInput(Unit) { })
    }
}

@Composable
private fun PreviewRows(vm: LauncherViewModel, scene: PreviewScene) {
    val favorites = vm.favoriteItems.ifEmpty { vm.drawerApps.take(4).map(::AppItem) }
        .filter { scene != PreviewScene.NIGHT || it !is AppItem || it.app.key !in vm.sleepApps }
    val icon = vm.shownFavoriteIconSize
    val label = vm.shownFavoriteLabelSize
    if (scene == PreviewScene.MUSIC) {
        vm.musicApps.take(3).forEach { AppRow(it, vm.iconStyle, big = true, onClick = {}, onLongClick = null, iconScale = icon, labelScale = label) }
        return
    }
    Box {
        Column {
            favorites.take(5).forEachIndexed { i, item ->
                if (scene == PreviewScene.FAVORITES && vm.suggestUsed && i == 2) SuggestionExample(vm, icon, label)
                when (item) {
                    is AppItem -> AppRow(item.app, vm.iconStyle, big = true, onClick = {}, onLongClick = null, iconScale = icon, labelScale = label)
                    is FolderItem -> FolderRow(vm, item.folder, big = true, onLongClick = null, iconScale = icon, labelScale = label)
                }
            }
        }
        if (scene == PreviewScene.FAVORITES && vm.popupOnSwipe) PopupExample(Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 20.dp))
    }
}

@Composable
private fun SuggestionExample(vm: LauncherViewModel, icon: Float, label: Float) {
    ItemRow("Suggestion", vm.iconStyle != IconStyle.NONE, big = true, onClick = {}, onLongClick = null, highlighted = true, iconScale = icon, labelScale = label) {
        Glyph(Modifier.size(it)) { c -> drawBulb(c) }
    }
}

/** Pop-up ouverte en glissant un favori : flèche du geste et lignes de raccourcis. */
@Composable
private fun PopupExample(modifier: Modifier) {
    val ink = LocalInk.current
    Column(modifier.width(168.dp).shadow(8.dp, RoundedCornerShape(20.dp)).background(paperColor(), RoundedCornerShape(20.dp)).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Glyph(Modifier.size(18.dp)) { drawArrowOut(it) }
            Text("Raccourcis", color = ink, fontSize = 15.sp, modifier = Modifier.padding(start = 10.dp))
        }
        listOf(0.9f, 0.6f).forEach {
            Box(Modifier.padding(top = 12.dp).fillMaxWidth(it).height(8.dp).background(ink.copy(alpha = 0.25f), CircleShape))
        }
    }
}

@Composable
private fun CurrentWallpaper(vm: LauncherViewModel, modifier: Modifier) {
    val garden = vm.bouquet
    val theme = vm.currentTheme()
    val wall = theme.wallpaper
    val file = theme.wallFile
    Box(modifier.background(if (vm.inkIsDark) Color(0xFFE4E4E4) else Color(0xFF2A2A2A))) {
        when {
            garden != null -> Bouquet(garden, vm.flowers, progress = { 1f }, tick = { 0 }, vivid = vm.wiltOn, modifier = Modifier.fillMaxSize().background(garden.background))
            wall != null -> WallpaperImage(wall, Modifier.fillMaxSize())
            file != null -> WallpaperImage(file, Modifier.fillMaxSize())
        }
    }
}

/** Fond animé pendant la musique, dans le style choisi. */
@Composable
fun MusicBackdrop(style: MusicBackground, art: ImageBitmap?, palette: androidx.palette.graphics.Palette?, running: Boolean, dark: Boolean) = when (style) {
    MusicBackground.CLOUD -> MusicCloud(art, palette, running, dark)
    MusicBackground.FLOWING -> FlowingArtwork(art, running, dark)
}

/** Vignette à choisir : dessin, nom en dessous, contour quand elle est sélectionnée. */
@Composable
fun ChoiceTile(label: String, selected: Boolean, onClick: () -> Unit, width: Dp, height: Dp, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier.width(width).clip(shape).clickable(onClick = onClick).semantics(mergeDescendants = true) { this.selected = selected }.padding(bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(width, height)
                .border(if (selected) 2.dp else 1.dp, if (selected) scheme.primary else scheme.outlineVariant, shape)
                .padding(if (selected) 4.dp else 1.dp)
                .clip(RoundedCornerShape(if (selected) 10.dp else 13.dp))
                .background(scheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) { CompositionLocalProvider(LocalInk provides scheme.onSurface, content = { content() }) }
        Text(
            label,
            fontSize = 12.sp,
            lineHeight = 14.sp,
            color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
fun ClockTile(style: ClockStyle, selected: Boolean, onClick: () -> Unit) {
    ChoiceTile(style.label, selected, onClick, ClockTileWidth, 58.dp) {
        PreviewClock(style, LocalInk.current, availableWidth = ClockTileWidth - 20.dp, size = { (it * 0.36f).sp }, modifier = Modifier)
    }
}

val ClockTileWidth = 104.dp

@Composable
fun ClockStylePicker(vm: LauncherViewModel) {
    val state = rememberLazyListState((vm.clockStyle.ordinal - 1).coerceAtLeast(0))
    LazyRow(state = state, horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(end = 16.dp)) {
        itemsIndexed(ClockStyle.entries) { _, style -> ClockTile(style, vm.clockStyle == style) { vm.updateClockStyle(style) } }
    }
}

@Composable
fun MediaPlacementPicker(vm: LauncherViewModel) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MediaPlacement.entries.forEach { p ->
            ChoiceTile(p.label, vm.mediaPlacement == p, { vm.updateMediaPlacement(p) }, 104.dp, 72.dp) {
                val ink = LocalInk.current
                Canvas(Modifier.fillMaxSize()) { drawPlacement(p, ink) }
            }
        }
    }
}

/** Schéma : l'heure et la date en barres claires, le lecteur en bloc plein. */
private fun DrawScope.drawPlacement(placement: MediaPlacement, ink: Color) {
    val soft = ink.copy(alpha = 0.35f)
    fun block(color: Color, x: Float, y: Float, w: Float, h: Float) =
        drawRoundRect(color, Offset(size.width * x, size.height * y), Size(size.width * w, size.height * h), CornerRadius(4.dp.toPx()))
    when (placement) {
        MediaPlacement.BELOW -> {
            block(soft, 0.16f, 0.16f, 0.46f, 0.2f)
            block(soft, 0.16f, 0.44f, 0.28f, 0.07f)
            block(ink, 0.16f, 0.62f, 0.68f, 0.22f)
        }
        MediaPlacement.BESIDE -> {
            block(soft, 0.14f, 0.32f, 0.38f, 0.2f)
            block(soft, 0.14f, 0.6f, 0.24f, 0.07f)
            block(ink, 0.6f, 0.2f, 0.28f, 0.6f)
        }
    }
}

@Composable
fun MusicBackgroundPicker(vm: LauncherViewModel) {
    val art = vm.media?.art ?: sampleArt
    val palette by rememberArtworkPalette(art)
    val dark = isSystemInDarkTheme()
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MusicBackground.entries.forEach { style ->
            ChoiceTile(style.label, vm.musicBackground == style, { vm.updateMusicBackground(style) }, 108.dp, 72.dp) {
                MusicBackdrop(style, art, palette, running = !vm.touching, dark = dark)
            }
        }
    }
}

/** Les jardins en vignettes, rangés par façon de planter, sur le fond de jour ou de nuit. */
@Composable
fun FlowersPicker(selected: Flowers?, style: BouquetStyle, onPick: (Flowers) -> Unit) {
    var kind by remember { mutableStateOf(selected?.kind ?: GardenKind.MASSIFS) }
    Column {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GardenKind.entries.forEach { k -> FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k.label) }) }
        }
        val choices = Flowers.entries.filter { it.kind == kind }
        key(kind) {
            LazyRow(
                state = rememberLazyListState((choices.indexOf(selected) - 1).coerceAtLeast(0)),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(end = 16.dp),
            ) {
                items(choices) { flowers ->
                    val tall = kind != GardenKind.BOUQUETS
                    ChoiceTile(flowers.label, flowers == selected, { onPick(flowers) }, if (tall) 104.dp else 88.dp, if (tall) 130.dp else 88.dp) {
                        Image(
                            painterResource(if (style == BouquetStyle.NUIT) flowers.night else flowers.day),
                            null,
                            Modifier.fillMaxSize().background(style.background).padding(if (tall) 0.dp else 4.dp),
                            alignment = Alignment.BottomCenter,
                            contentScale = if (tall) ContentScale.Crop else ContentScale.Fit,
                        )
                    }
                }
            }
        }
    }
}

/** Le jardin choisi le matin, l'après-midi et la nuit, avec l'horloge de fleurs. */
@Composable
fun FlowerHours(vm: LauncherViewModel) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(7, 14, 23).forEach { h ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                GardenPeek(vm, wilt = 0f, hour = h.toFloat(), height = 136.dp)
                Text("$h h", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

@Composable
private fun GardenPeek(vm: LauncherViewModel, wilt: Float, hour: Float = Float.NaN, height: Dp = 110.dp) {
    val style = vm.bouquet ?: BouquetStyle.NUIT
    Box(
        Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(14.dp)).background(style.background)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Bouquet(style, vm.flowers, progress = { 1f }, tick = { 0 }, vivid = true, wilt = wilt, hour = hour, modifier = Modifier.fillMaxWidth().wrapContentSize(Alignment.BottomCenter, unbounded = true).fillMaxWidth().requiredHeight(190.dp))
    }
}

/** Trois états du jardin, du début de journée au seuil choisi. */
@Composable
fun WiltStages(vm: LauncherViewModel) {
    val stages = listOf("15 min" to 0f, durationText((FRESH_MINUTES + vm.wiltMinutes) / 2 / 5 * 5) to 0.5f, durationText(vm.wiltMinutes) to 1f)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        stages.forEach { (label, wilt) ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                GardenPeek(vm, wilt)
                Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

/** Accueil de jour et accueil en mode dodo, puis la nuit choisie sur 24 heures. */
@Composable
fun SleepPreview(vm: LauncherViewModel) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf(PreviewScene.DAY to "Le jour", PreviewScene.NIGHT to "En mode dodo").forEach { (scene, label) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    HomePreview(vm, scene, 148.dp, 180.dp)
                    Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
        SleepTimeline(vm.sleepStart, vm.sleepEnd, vm.sleepOn, Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 8.dp))
    }
}

@Composable
private fun SleepTimeline(start: Int, end: Int, on: Boolean, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val night = if (on) scheme.primary else scheme.outline
    Column(modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(14.dp).clip(CircleShape).background(scheme.surfaceContainerHighest)) {
            fun part(from: Int, to: Int) =
                drawRect(night, Offset(size.width * from / DayMinutes, 0f), Size(size.width * (to - from) / DayMinutes, size.height))
            if (start < end) part(start, end) else if (start > end) { part(start, DayMinutes); part(0, end) }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("0 h", "6 h", "12 h", "18 h", "24 h").forEach { Text(it, fontSize = 12.sp, color = scheme.onSurfaceVariant) }
        }
        if (start == end) Text("Même heure de début et de fin : le mode dodo ne s'active pas.", fontSize = 13.sp, color = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
    }
}

/** Style d'icônes montré sur les vraies applis de l'accueil. */
@Composable
fun IconStyleTile(vm: LauncherViewModel, style: IconStyle, badge: Boolean, selected: Boolean, onClick: () -> Unit) {
    val apps = vm.favoriteItems.filterIsInstance<AppItem>().map { it.app }.ifEmpty { vm.drawerApps }.take(3)
    ChoiceTile(style.label, selected, onClick, 104.dp, 64.dp) {
        CompositionLocalProvider(LocalIconBadge provides badge) {
            if (style == IconStyle.NONE) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    apps.take(2).forEach { Text(it.label, color = LocalInk.current, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { apps.forEach { AppIcon(it, style, 26.dp) } }
            }
        }
    }
}
