package com.perso.launcher

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.provider.Settings
import android.util.LruCache
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.zIndex
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class Page(val title: String) {
    MAIN("Réglages"),
    HOME("Accueil"),
    FAVORITES("Favoris"),
    MUSIC("Musique"),
    APPS("Applis & recherche"),
    THEMES("Thèmes"),
    READY("Thèmes prêts à l'emploi"),
    MINE("Mes thèmes"),
    HISTORY("Historique"),
    SLEEP("Mode dodo"),
    GESTURES("Gestes"),
    SYSTEM("Système"),
}

private val InkSwatches = listOf(
    0xFF111111 to "Noir", 0xFFFFFFFF to "Blanc", 0xFF4A2E26 to "Brun", 0xFF2F2B28 to "Anthracite", 0xFF39FF6A to "Vert",
    0xFFF3E9D8 to "Crème", 0xFFD9CCFF to "Lavande", 0xFFFFC9B5 to "Pêche", 0xFF9AD7FF to "Bleu ciel",
).map { (color, name) -> color.toInt() to name }

private val HeaderHeight = 200.dp
private val SubHeaderHeight = 112.dp
private val ShortHeaderHeight = 96.dp
private const val ShortScreenDp = 500
private const val PreviewPhoneWidth = 400f
private val PinyonScript = FontFamily(Font(R.font.pinyon_script))
private val PillThreshold = 120.dp
private val LogoBarHeight = 44.dp
/** Place de la flèche retour, gardée des deux côtés pour que le titre reste centré. */
private val BackButtonSpace = 76.dp
private const val LogoMinScale = 0.345f

@Composable
fun SettingsScreen(vm: LauncherViewModel, onClose: () -> Unit, onBackup: () -> Unit, onEnableEvent: () -> Unit) {
    var stack by remember { mutableStateOf(listOf(Page.MAIN)) }
    var editing by remember { mutableStateOf<Theme?>(null) }
    var logoPlayed by remember { mutableStateOf(false) }
    val open: (Page) -> Unit = { stack = stack + it }

    BackHandler {
        when {
            editing != null -> editing = null
            stack.size > 1 -> stack = stack.dropLast(1)
            else -> onClose()
        }
    }

    Surface(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }, color = MaterialTheme.colorScheme.surface) {
        AnimatedContent(stack.last(), transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "settings") { page ->
            val logo = if (page == Page.MAIN) rememberLogoIntro(logoPlayed) { logoPlayed = true } else null
            SettingsPage(page.title, logo, paused = { vm.touching }, onBack = { stack = stack.dropLast(1) }) {
                when (page) {
                    Page.MAIN -> MainPage(vm, open)
                    Page.HOME -> HomePage(vm, onClose, onEnableEvent)
                    Page.FAVORITES -> FavoritesPage(vm, onClose)
                    Page.MUSIC -> MusicPage(vm, onClose)
                    Page.APPS -> AppsPage(vm)
                    Page.THEMES -> ThemesPage(vm, open, onEdit = { editing = it }, onClose = onClose)
                    Page.READY -> ReadyThemesPage(vm, onEdit = { editing = it })
                    Page.MINE -> MyThemesPage(vm)
                    Page.HISTORY -> HistoryPage(vm)
                    Page.SLEEP -> SleepPage(vm)
                    Page.GESTURES -> GesturesPage(vm)
                    Page.SYSTEM -> SystemPage(vm, onBackup)
                }
            }
        }

        AnimatedVisibility(visible = editing != null, enter = fadeIn(), exit = fadeOut()) {
            var last by remember { mutableStateOf(editing) }
            if (editing != null) last = editing
            last?.let { ThemeEditor(vm, it, active = editing != null, onClose = { editing = null }) }
        }
    }
}

@Composable
private fun SettingsPage(title: String, logo: LogoIntro?, paused: () -> Boolean, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    val threshold = with(density) { PillThreshold.toPx() }
    val pinned by remember { derivedStateOf { scroll.value > threshold } }
    val surface = MaterialTheme.colorScheme.surface
    val barHeight = with(density) { LogoBarHeight.toPx() }
    val titleShift = with(density) { 8.dp.toPx() }
    var logoCenter by remember { mutableFloatStateOf(0f) }
    val collapseDistance = { (logoCenter - barHeight / 2f).coerceAtLeast(1f) }
    val collapse = { (scroll.value / collapseDistance()).coerceIn(0f, 1f) }
    val wide = LocalWide.current
    val headerHeight = if (logo == null && wide && LocalConfiguration.current.screenHeightDp < ShortScreenDp) ShortHeaderHeight else if (logo == null) SubHeaderHeight else HeaderHeight
    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(
            Modifier
                .fillMaxSize()
                .clipToBounds()
                .verticalScroll(scroll)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            Box(Modifier.fillMaxWidth().height(headerHeight).then(if (logo != null) Modifier.zIndex(1f) else Modifier)) {
                if (logo != null) AsciiGarden(logo, alpha = { (1f - collapse() * 2f).coerceIn(0f, 1f) }, modifier = Modifier.matchParentSize(), paused = paused)
                Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (logo != null) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .onPlaced { logoCenter = it.positionInParent().y + it.size.height / 2f }
                                .graphicsLayer { translationY = (scroll.value - collapseDistance()).coerceAtLeast(0f) }
                                .drawBehind {
                                    val f = collapse()
                                    if (f > 0f) drawRect(surface, Offset(0f, (size.height - barHeight) / 2f), Size(size.width, barHeight), alpha = f)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            WritingLogo(
                                "Yoo Launcher",
                                logo,
                                PinyonScript,
                                60.sp,
                                Modifier.graphicsLayer {
                                    val s = 1f - (1f - LogoMinScale) * collapse()
                                    scaleX = s
                                    scaleY = s
                                },
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                    Text(
                        title,
                        fontSize = 30.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.Light,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .semantics { heading() }
                            .padding(horizontal = if (logo == null) BackButtonSpace else 32.dp)
                            .then(
                                if (logo == null) Modifier else Modifier.graphicsLayer {
                                    val t = logo.title.value
                                    alpha = t * (1f - collapse() * 1.6f).coerceIn(0f, 1f)
                                    translationY = (1f - t) * titleShift
                                },
                            ),
                    )
                }
            }
            if (wide) Column(Modifier.readableWidth(true)) { content() } else content()
        }
        if (logo == null) AnimatedVisibility(
            visible = pinned,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp),
        ) {
            Text(
                title,
                fontSize = 20.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(horizontal = BackButtonSpace)
                    .shadow(6.dp, CircleShape)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 24.dp, vertical = 10.dp),
            )
        }
        if (logo == null) Box(Modifier.padding(start = 16.dp, top = 6.dp)) { RoundButton("Retour", onBack) { drawBack(it) } }
    }
}

@Composable
internal fun SettingRow(
    title: String,
    subtitle: String? = null,
    icon: (DrawScope.(Color) -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    below: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalInk provides onSurface) {
            Box(Modifier.widthIn(min = 22.dp), contentAlignment = Alignment.Center) {
                when {
                    leading != null -> leading()
                    icon != null -> Glyph(Modifier.size(22.dp), icon)
                }
            }
        }
        Spacer(Modifier.width(20.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 17.sp)
            subtitle?.let { Text(it, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            below?.let {
                Spacer(Modifier.height(10.dp))
                it()
            }
        }
        trailing?.let {
            Spacer(Modifier.width(12.dp))
            CompositionLocalProvider(LocalRowTitle provides title, content = it)
        }
    }
}

@Composable
private fun SettingLabel(text: String) {
    Text(
        text,
        fontSize = 14.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 4.dp),
    )
}

private fun toast(context: android.content.Context, text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

@Composable
private fun PagePreview(vm: LauncherViewModel, scene: PreviewScene) {
    Box(Modifier.fillMaxWidth().padding(bottom = 16.dp), contentAlignment = Alignment.Center) { HomePreview(vm, scene, 232.dp, if (scene == PreviewScene.THEME) 300.dp else 200.dp) }
}

@Composable
private fun MainPage(vm: LauncherViewModel, open: (Page) -> Unit) {
    SettingRow("Accueil", "Horloge, calendrier, batterie, widget", icon = { drawHouse(it) }) { open(Page.HOME) }
    SettingRow("Favoris", "Modifier, taille, pop-up, suggestions", icon = { drawStar(it) }) { open(Page.FAVORITES) }
    SettingRow("Musique", if (vm.player) "Lecteur, fond animé, applis de musique" else "Applis de musique", icon = { drawHeadphones(it) }) { open(Page.MUSIC) }
    SettingRow("Applis & recherche", "Tri, calcul, contacts, applis masquées", icon = { drawMagnifier(it) }) { open(Page.APPS) }
    SettingRow("Thèmes", "Apparence, fond, icônes, fleurs qui fanent", icon = { drawBrush(it) }) { open(Page.THEMES) }
    SettingRow("Mode dodo", "Accueil sombre la nuit", icon = { drawMoon(it) }) { open(Page.SLEEP) }
    SettingRow("Gestes", "Tout ce que tu peux faire du bout du doigt", icon = { drawTouch(it) }) { open(Page.GESTURES) }
    SettingRow("Système", if (Flavor.updates) "Accueil par défaut, sauvegarde, mises à jour" else "Accueil par défaut, sauvegarde", icon = { drawDots(it) }) { open(Page.SYSTEM) }
}

@Composable
private fun HomePage(vm: LauncherViewModel, onClose: () -> Unit, onEnableEvent: () -> Unit) {
    PagePreview(vm, PreviewScene.HOME)
    SettingRow("Style de l'horloge", icon = { drawClockFace(it) }, below = { ClockStylePicker(vm) })
    val eventOn = vm.showEvent && vm.hasCalendarPermission()
    SettingRow(
        "Calendrier",
        "Afficher le prochain événement",
        icon = { drawCalendar(it) },
        trailing = { RowSwitch(checked = eventOn, onCheckedChange = { if (it) onEnableEvent() else vm.updateShowEvent(false) }) },
    ) { if (!eventOn) onEnableEvent() else vm.updateShowEvent(false) }
    SettingRow(
        "Afficher le pourcentage de batterie",
        icon = { drawBattery(it) },
        trailing = { RowSwitch(checked = vm.showBattery, onCheckedChange = { vm.updateShowBattery(it) }) },
    ) { vm.updateShowBattery(!vm.showBattery) }
    if (!vm.largeScreen) {
        SettingRow(
            "Autoriser la rotation",
            "L'accueil passe en paysage avec le téléphone",
            icon = { drawRotatePhone(it) },
            trailing = { RowSwitch(checked = vm.allowRotation, onCheckedChange = { vm.updateAllowRotation(it) }) },
        ) { vm.updateAllowRotation(!vm.allowRotation) }
    }
    SettingRow("Modifier le widget", "Déplacer et redimensionner", icon = { drawUpDown(it) }) { onClose(); vm.startMovingWidget() }
}

@Composable
private fun WiltSettings(vm: LauncherViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    val style = vm.bouquet ?: if (vm.inkIsDark) BouquetStyle.JOUR else BouquetStyle.NUIT
    SettingRow(
        "Fleurs du jardin",
        if (vm.bouquet == null) "Touche un bouquet pour l'afficher sur l'accueil" else vm.flowers.label,
        icon = { drawFlower(it) },
        below = { FlowersPicker(vm.flowers.takeIf { vm.bouquet != null }, style, vm::pickFlowers) },
    )
    SettingRow(
        "Horloge de fleurs",
        if (vm.bouquet == null) "Choisis d'abord des fleurs pour voir l'effet" else "Chaque fleur s'ouvre et se ferme à son heure : coquelicots le matin, lys le soir",
        icon = { drawClockFace(it) },
        trailing = { RowSwitch(checked = vm.flowerClock, onCheckedChange = { vm.updateFlowerClock(it) }) },
        below = if (vm.flowerClock) ({ FlowerHours(vm) }) else null,
    ) { vm.updateFlowerClock(!vm.flowerClock) }
    if (vm.flowerClock && vm.bouquet != null) {
        SettingRow("Voir la journée", "24 heures de jardin en 12 secondes", icon = { drawPlay(it) }) { onClose(); vm.closeDrawer(); vm.pinnedLetter = null; vm.playDayDemo() }
    }
    SettingRow(
        "Fleurs qui fanent",
        if (vm.bouquet == null) "Choisis d'abord des fleurs pour voir l'effet" else "Quand tu passes trop de temps sur les réseaux",
        icon = { drawFlower(it) },
        trailing = { RowSwitch(checked = vm.wiltOn, onCheckedChange = { vm.updateWiltOn(it) }) },
    ) { vm.updateWiltOn(!vm.wiltOn) }
    if (!vm.wiltOn) return
    SettingRow(
        "Fanées à ${durationText(vm.wiltMinutes)}",
        "Fraîches jusqu'à 15 min par jour, repartent à minuit",
        icon = { drawHourglass(it) },
        below = {
            Slider(
                modifier = Modifier.semantics { contentDescription = "Fleurs fanées à"; stateDescription = durationText(vm.wiltMinutes) },
                value = vm.wiltMinutes.toFloat(),
                onValueChange = { vm.updateWiltMinutes((it / WILT_STEP_MINUTES).roundToInt() * WILT_STEP_MINUTES) },
                valueRange = MIN_WILT_MINUTES.toFloat()..MAX_WILT_MINUTES.toFloat(),
                steps = (MAX_WILT_MINUTES - MIN_WILT_MINUTES) / WILT_STEP_MINUTES - 1,
            )
            WiltStages(vm)
        },
    )
    val count = vm.socialApps.size
    SettingRow(
        "Réseaux sociaux",
        (if (count == 0) "Aucune appli" else "$count appli" + if (count > 1) "s" else "") +
            if (vm.usageAccess) " · ${durationText((vm.socialMillis / 60_000).toInt())} aujourd'hui" else "",
        icon = { drawMessage(it) },
    ) { vm.editingSocialApps = true }
    if (!vm.usageAccess) {
        SettingRow("Autoriser l'accès aux données d'utilisation", "Pour compter le temps passé", icon = { drawInfo(it) }) {
            context.startActivity(vm.usageAccessIntent())
        }
    }
    if (vm.bouquet != null) {
        SettingRow("Voir l'effet", "Les fleurs fanent puis reviennent", icon = { drawPlay(it) }) { onClose(); vm.closeDrawer(); vm.pinnedLetter = null; vm.playWiltDemo() }
    }
}

internal fun durationText(minutes: Int) = when {
    minutes < 60 -> "$minutes min"
    minutes % 60 == 0 -> "${minutes / 60} h"
    else -> "${minutes / 60} h ${"%02d".format(minutes % 60)}"
}

private fun DrawScope.drawFlower(color: Color) {
    val w = size.width
    val stroke = Stroke(width = w * 0.08f)
    for (k in 0 until 5) {
        val a = k * 2 * Math.PI / 5 - Math.PI / 2
        drawCircle(color, w * 0.17f, Offset(w / 2 + w * 0.22f * kotlin.math.cos(a).toFloat(), w * 0.42f + w * 0.22f * kotlin.math.sin(a).toFloat()), style = stroke)
    }
    drawLine(color, Offset(w / 2, w * 0.62f), Offset(w / 2, w * 0.98f), strokeWidth = w * 0.08f)
}

@Composable
private fun FavoritesPage(vm: LauncherViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    PagePreview(vm, PreviewScene.FAVORITES)
    SettingRow("Modifier les favoris", icon = { drawStar(it) }) { onClose(); vm.editingFavorites = true }
    SettingRow("Taille des favoris", icon = { drawResize(it) }, below = { FavoriteSizes(vm) })
    SettingRow(
        "Pop-up en glissant à droite",
        if (vm.player) "Sur un favori : raccourcis et notifs" else "Sur un favori : raccourcis",
        icon = { drawArrowOut(it) },
        trailing = { RowSwitch(checked = vm.popupOnSwipe, onCheckedChange = { vm.updatePopupOnSwipe(it) }) },
    ) { vm.updatePopupOnSwipe(!vm.popupOnSwipe) }
    SettingRow(
        "Suggérer une appli selon l'heure",
        "Sous tes favoris : celle que tu ouvres d'habitude à ce moment",
        icon = { drawBulb(it) },
        trailing = { RowSwitch(checked = vm.suggestUsed, onCheckedChange = { vm.updateSuggestUsed(it) }) },
    ) { vm.updateSuggestUsed(!vm.suggestUsed) }
    if (vm.suggestUsed && !vm.usageAccess) {
        SettingRow("Autoriser l'accès aux données d'utilisation", "Sans lui, aucune suggestion", icon = { drawInfo(it) }) {
            context.startActivity(vm.usageAccessIntent())
        }
    }
}

@Composable
private fun MusicPage(vm: LauncherViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    if (vm.player || vm.musicApps.isNotEmpty()) PagePreview(vm, PreviewScene.MUSIC)
    if (vm.player) {
        if (!vm.mediaAccess) {
            SettingRow("Autoriser l'accès aux notifications", "Nécessaire au lecteur, au fond animé et aux notifs des favoris", icon = { drawInfo(it) }) {
                context.startActivity(notificationAccessIntent(context))
            }
        }
        SettingRow(
            "Afficher le lecteur multimédia",
            "Pendant la lecture de musique",
            icon = { drawPlay(it) },
            trailing = { RowSwitch(checked = vm.showMedia, onCheckedChange = { vm.updateShowMedia(it) }) },
        ) { vm.updateShowMedia(!vm.showMedia) }
        if (vm.showMedia) {
            SettingRow(
                "Place du lecteur",
                "Par rapport à l'horloge",
                icon = { drawLayout(it) },
                below = {
                    MediaPlacementPicker(vm)
                },
            )
        }
        SettingRow(
            "Fond animé pendant la musique",
            if (vm.musicCloud) vm.musicBackground.hint else "Aux couleurs de la pochette",
            icon = { drawWaves(it) },
            trailing = { RowSwitch(checked = vm.musicCloud, onCheckedChange = { vm.updateMusicCloud(it) }) },
            below = if (!vm.musicCloud) null else ({
                MusicBackgroundPicker(vm)
            }),
        ) { vm.updateMusicCloud(!vm.musicCloud) }
    }
    SettingRow("Applis de musique", "Sur l'accueil quand un casque ou une enceinte est connecté", icon = { drawHeadphones(it) }) {
        onClose(); vm.editingMusic = true
    }
}

@Composable
private fun FavoriteSizes(vm: LauncherViewModel) {
    val limit = vm.favoriteSizeLimit
    SizeSlider("Taille des icônes", vm.favoriteIconSize, limit, vm::resizeFavoriteIcons, vm::saveFavoriteSizes)
    SizeSlider("Taille des noms", vm.favoriteLabelSize, limit, vm::resizeFavoriteLabels, vm::saveFavoriteSizes)
    if (limit < MaxFavoriteSize) {
        Text(
            "Max ${percent(limit)} : au-delà, tes favoris ne tiennent plus à l'écran",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    val icon = vm.shownFavoriteIconSize
    val label = vm.shownFavoriteLabelSize
    val ink = MaterialTheme.colorScheme.onSurface
    val item = vm.homeFavorites.firstOrNull() ?: vm.favoriteItems.firstOrNull()
    CompositionLocalProvider(LocalInk provides ink) {
        Row(
            Modifier
                .padding(top = 4.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .height(BigRowHeight * max(icon, label))
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val size = 24.dp * icon
            if (vm.iconStyle != IconStyle.NONE) {
                when (item) {
                    is AppItem -> AppIcon(item.app, vm.iconStyle, size)
                    is FolderItem -> FolderIcon(vm, item.folder, size)
                    null -> Glyph(Modifier.size(size)) { drawStar(it) }
                }
                Spacer(Modifier.width(32.dp))
            }
            Text(
                when (item) {
                    is AppItem -> item.app.label
                    is FolderItem -> item.folder.name
                    null -> "Favori"
                },
                color = ink,
                fontFamily = listFamily(vm.listFont),
                fontSize = 17.sp * label,
                fontWeight = FontWeight.Light,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

internal fun percent(v: Float) = "${(v * 100).roundToInt()} %"

@Composable
private fun SizeSlider(label: String, value: Float, limit: Float, onChange: (Float) -> Unit, onDone: () -> Unit) {
    val shown = min(value, limit)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(
            if (value > limit) "${percent(shown)} (réglé à ${percent(value)})" else percent(value),
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Slider(
        modifier = Modifier.semantics { contentDescription = label; stateDescription = percent(shown) },
        value = shown,
        onValueChange = { onChange(((it * 20).roundToInt() / 20f).coerceAtMost(limit)) },
        onValueChangeFinished = onDone,
        valueRange = MinFavoriteSize..limit,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SleepPage(vm: LauncherViewModel) {
    var picking by remember { mutableStateOf<Boolean?>(null) }
    SleepPreview(vm)
    SettingRow(
        "Mode dodo",
        "Accueil sombre, va dormir 😴",
        icon = { drawMoon(it) },
        trailing = { RowSwitch(checked = vm.sleepOn, onCheckedChange = { vm.updateSleepOn(it) }) },
    ) { vm.updateSleepOn(!vm.sleepOn) }
    SettingRow("Début", icon = { drawClockFace(it) }, trailing = { Text(clockText(vm.sleepStart), fontSize = 17.sp) }) { picking = true }
    SettingRow("Fin", icon = { drawClockFace(it) }, trailing = { Text(clockText(vm.sleepEnd), fontSize = 17.sp) }) { picking = false }
    SettingRow(
        "Applis masquées la nuit",
        if (vm.sleepApps.isEmpty()) "Aucune pour l'instant" else "${vm.sleepApps.size} masquée" + if (vm.sleepApps.size > 1) "s" else "",
        icon = { drawEyeOff(it) },
    ) { vm.editingSleepApps = true }
    picking?.let { start ->
        val context = LocalContext.current
        val state = rememberTimePickerState(
            (if (start) vm.sleepStart else vm.sleepEnd) / 60,
            (if (start) vm.sleepStart else vm.sleepEnd) % 60,
            is24Hour = android.text.format.DateFormat.is24HourFormat(context),
        )
        AlertDialog(
            onDismissRequest = { picking = null },
            title = { Text(if (start) "Début du mode dodo" else "Fin du mode dodo") },
            text = { TimePicker(state) },
            confirmButton = {
                TextButton(onClick = {
                    val v = state.hour * 60 + state.minute
                    if (start) vm.updateSleepStart(v) else vm.updateSleepEnd(v)
                    picking = null
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { picking = null }) { Text("Annuler") } },
        )
    }
}

private fun clockText(minutes: Int) = "%02d:%02d".format(minutes / 60, minutes % 60)

private fun DrawScope.drawMoon(color: Color) {
    val w = size.width
    val path = Path().apply {
        moveTo(w * 0.62f, w * 0.1f)
        cubicTo(w * 0.2f, w * 0.14f, w * 0.08f, w * 0.62f, w * 0.36f, w * 0.84f)
        cubicTo(w * 0.56f, w * 0.98f, w * 0.84f, w * 0.88f, w * 0.92f, w * 0.66f)
        cubicTo(w * 0.62f, w * 0.74f, w * 0.38f, w * 0.44f, w * 0.62f, w * 0.1f)
        close()
    }
    drawPath(path, color, style = Stroke(width = w * 0.08f, join = StrokeJoin.Round))
}

@Composable
private fun AppsPage(vm: LauncherViewModel) {
    val context = LocalContext.current
    SettingRow(
        "Trier chaque lettre par utilisation",
        if (vm.sortByUsage && !vm.usageAccess) "Sans effet tant que l'accès ci-dessous n'est pas autorisé" else "Les plus ouvertes en premier",
        icon = { drawUpDown(it) },
        trailing = { RowSwitch(checked = vm.sortByUsage, onCheckedChange = { vm.updateSortByUsage(it) }) },
    ) { vm.updateSortByUsage(!vm.sortByUsage) }
    if (vm.sortByUsage && !vm.usageAccess) {
        SettingRow("Autoriser l'accès aux données d'utilisation", "Pour savoir quelles applis tu ouvres le plus", icon = { drawInfo(it) }) {
            context.startActivity(vm.usageAccessIntent())
        }
    }
    SettingLabel("Recherche")
    SettingRow(
        "Calcul et conversions",
        "Tape 12×3 ou 5 km en miles",
        icon = { drawCalculator(it) },
        trailing = { RowSwitch(checked = vm.smartCalc, onCheckedChange = { vm.updateSmartCalc(it) }) },
    ) { vm.updateSmartCalc(!vm.smartCalc) }
    SettingRow(
        "Contacts dans la recherche",
        icon = { drawPerson(it) },
        trailing = { RowSwitch(checked = vm.smartContacts, onCheckedChange = { vm.updateSmartContacts(it) }) },
    ) { vm.updateSmartContacts(!vm.smartContacts) }
    SettingRow(
        "Actions rapides",
        "Appeler, SMS, minuteur, réveil",
        icon = { drawBolt(it) },
        trailing = { RowSwitch(checked = vm.smartActions, onCheckedChange = { vm.updateSmartActions(it) }) },
    ) { vm.updateSmartActions(!vm.smartActions) }
    SettingLabel("Applis masquées")
    SettingRow(
        if (vm.hiddenApps.isEmpty()) "Aucune appli masquée" else "Absentes de la liste, trouvables par la recherche",
        if (vm.hiddenApps.isEmpty()) "Appui long sur une appli, Paramètres avancés, Masquer l'appli" else null,
        icon = { drawEyeOff(it) },
    )
    vm.hiddenApps.forEach { app ->
        SettingRow(
            app.label,
            leading = { AppIcon(app, vm.iconStyle, 22.dp) },
            trailing = { TextButton(onClick = { vm.setHidden(app, false) }) { Text("Ne plus masquer") } },
        )
    }
}

@Composable
private fun SystemPage(vm: LauncherViewModel, onBackup: () -> Unit) {
    val context = LocalContext.current
    SettingRow("Écran d'accueil par défaut", icon = { drawHouse(it) }) {
        context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
    SettingRow("Sauvegarder & restaurer", "Fichier dans Téléchargements", icon = { drawSwap(it) }, onClick = onBackup)
    UpdateRow(vm)
}

@Composable
private fun ThemesPage(vm: LauncherViewModel, open: (Page) -> Unit, onEdit: (Theme) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    PagePreview(vm, PreviewScene.THEME)
    SettingRow("Modifier le thème actuel", "Affine ta configuration", icon = { drawPencil(it) }) { onEdit(vm.currentTheme()) }
    SettingRow("Thèmes prêts à l'emploi", "Choisis parmi les thèmes faits main en un seul appui", icon = { drawBrush(it) }) { open(Page.READY) }
    SettingRow("Mes thèmes", "Tes créations enregistrées", icon = { drawFolder(it) }) { open(Page.MINE) }
    SettingRow("Historique", "Retrouve les thèmes que tu as utilisés", icon = { drawReset(it) }) { open(Page.HISTORY) }
    SettingRow("Changer le fond d'écran", icon = { drawPicture(it) }) {
        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
    SettingRow(
        "Pack d'icônes",
        "Pour le style au trait",
        icon = { drawShapes(it) },
        below = {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = vm.iconPack == null, onClick = { vm.updateIconPack(null) }, label = { Text("Icônes Android") })
                vm.iconPacks.forEach { pack ->
                    FilterChip(selected = vm.iconPack == pack.packageName, onClick = { vm.updateIconPack(pack.packageName) }, label = { Text(pack.label) })
                }
            }
        },
    )
    SettingLabel("Jardin")
    WiltSettings(vm, onClose)
}

@Composable
private fun ReadyThemesPage(vm: LauncherViewModel, onEdit: (Theme) -> Unit) {
    val context = LocalContext.current
    val pager = rememberPagerState { ReadyThemes.size }
    val config = LocalConfiguration.current
    val screenHeight = config.screenHeightDp * config.densityDpi / 160f / LocalDensity.current.density
    val side = LocalWide.current && config.screenWidthDp > config.screenHeightDp
    val headerHeight = if (config.screenHeightDp < ShortScreenDp) ShortHeaderHeight else SubHeaderHeight
    val previewHeight = if (side) (screenHeight - headerHeight.value - 80f).coerceIn(160f, 520f).dp else (screenHeight.roundToInt() - 520).coerceIn(280, 440).dp
    val page = previewHeight * 9f / 19f
    val previews = @Composable { modifier: Modifier ->
        BoxWithConstraints(modifier) {
            HorizontalPager(
                pager,
                pageSize = PageSize.Fixed(page),
                contentPadding = PaddingValues(horizontal = (maxWidth - page) / 2),
                pageSpacing = 20.dp,
            ) { index ->
                val offset = abs(pager.currentPage - index + pager.currentPageOffsetFraction).coerceAtMost(1f)
                ThemePreview(
                    vm, ReadyThemes[index],
                    Modifier.height(previewHeight).graphicsLayer {
                        val k = 1f - 0.12f * offset
                        scaleX = k
                        scaleY = k
                        alpha = 1f - 0.5f * offset
                    },
                )
            }
        }
    }
    val details = @Composable {
        val theme = ReadyThemes[pager.currentPage]
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(theme.name, fontSize = 20.sp, modifier = Modifier.padding(top = 14.dp))
            Text("Horloge ${theme.clock.label} · Police ${theme.font.label}", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(ReadyThemes.size) { i ->
                    val on = i == pager.currentPage
                    Box(
                        Modifier.size(if (on) 8.dp else 6.dp).align(Alignment.CenterVertically).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = if (on) 0.9f else 0.25f)),
                    )
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            FilledTonalButton(
                onClick = {
                    vm.applyTheme(ReadyThemes[pager.currentPage])
                    toast(context, "Thème appliqué")
                },
                contentPadding = PaddingValues(horizontal = 32.dp, vertical = 16.dp),
            ) { Text("✓ Appliquer le thème", fontSize = 17.sp) }
            TextButton(onClick = { onEdit(ReadyThemes[pager.currentPage]) }) { Text("Personnaliser", fontSize = 16.sp) }
        }
    }
    if (side) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            previews(Modifier.weight(1f))
            Column(Modifier.weight(1f)) { details() }
        }
    } else {
        previews(Modifier.fillMaxWidth())
        details()
    }
}

@Composable
private fun MyThemesPage(vm: LauncherViewModel) {
    val context = LocalContext.current
    var naming by remember { mutableStateOf(false) }
    SettingRow("Enregistrer le thème actuel", icon = { drawFile(it) }) { naming = true }
    if (vm.myThemes.isEmpty()) {
        Text(
            "Aucun thème enregistré pour l'instant. Modifie ton thème puis enregistre-le ici pour le retrouver plus tard.",
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 32.dp),
        )
    }
    vm.myThemes.forEach { theme ->
        SettingRow(
            theme.name,
            "Horloge ${theme.clock.label} · Police ${theme.font.label}",
            leading = { ThemePreview(vm, theme, Modifier.size(48.dp, 100.dp)) },
            trailing = { DeleteButton(theme.name) { vm.deleteMyTheme(theme.name) } },
        ) {
            vm.applyTheme(theme)
            toast(context, "Thème appliqué")
        }
    }
    if (naming) {
        TextDialog(
            title = "Nom du thème",
            initial = vm.themeName ?: "Mon thème",
            onConfirm = { name -> name.trim().takeIf { it.isNotEmpty() }?.let(vm::saveMyTheme) },
            onDone = { naming = false },
        )
    }
}

@Composable
private fun DeleteButton(name: String, onDelete: () -> Unit) {
    var asking by remember { mutableStateOf(false) }
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text("Supprimer « $name » ?") },
            text = { Text("Ton accueil actuel ne change pas.") },
            confirmButton = { TextButton(onClick = { asking = false; onDelete() }) { Text("Supprimer") } },
            dismissButton = { TextButton(onClick = { asking = false }) { Text("Annuler") } },
        )
    }
    Box(Modifier.size(48.dp).clip(CircleShape).clickable { asking = true }.described("Supprimer $name"), contentAlignment = Alignment.Center) {
        CompositionLocalProvider(LocalInk provides MaterialTheme.colorScheme.onSurfaceVariant) {
            Glyph(Modifier.size(20.dp)) { drawCross(it) }
        }
    }
}

@Composable
private fun HistoryPage(vm: LauncherViewModel) {
    val context = LocalContext.current
    val format = remember { SimpleDateFormat("d MMM 'à' HH:mm", Locale.FRENCH) }
    var pickingFor by rememberSaveable { mutableStateOf<Long?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val until = pickingFor
        pickingFor = null
        if (uri != null && until != null) vm.attachHistoryImage(until, uri)
    }
    if (vm.themeHistory.isEmpty()) {
        Text(
            "Aucun thème dans l'historique pour l'instant. Quand tu changes de thème, l'ancien arrive ici.",
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 32.dp),
        )
    }
    vm.themeHistory.forEach { entry ->
        val theme = entry.theme
        val unknown = theme.wallpaper == null && theme.wallFile == null
        SettingRow(
            theme.name,
            "Jusqu'au ${format.format(Date(entry.until))}" + if (unknown) " · fond non enregistré" else "",
            leading = { ThemePreview(vm, theme, Modifier.size(48.dp, 100.dp)) },
            trailing = { DeleteButton(theme.name) { vm.deleteHistory(entry.until) } },
            below = if (unknown) {
                {
                    TextButton(
                        onClick = {
                            pickingFor = entry.until
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        contentPadding = PaddingValues(0.dp),
                    ) { Text("Associer une image") }
                }
            } else {
                null
            },
        ) {
            vm.applyTheme(theme)
            toast(context, "Thème remis")
        }
    }
}

private val wallCache = object : LruCache<Pair<Any, Int>, ImageBitmap>(48 * 1024 * 1024) {
    override fun sizeOf(key: Pair<Any, Int>, value: ImageBitmap) = value.width * value.height * 4
}

private fun decodeWallpaper(key: Any, targetWidth: Int, decode: (BitmapFactory.Options) -> Bitmap?): ImageBitmap {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    decode(bounds)
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= targetWidth * 0.9f) sample *= 2
    wallCache.get(key to sample)?.let { return it }
    val bitmap = decode(BitmapFactory.Options().apply { inSampleSize = sample })!!.asImageBitmap()
    wallCache.put(key to sample, bitmap)
    return bitmap
}

@Composable
internal fun WallpaperImage(wall: Wallpaper, modifier: Modifier, onDarkText: (Boolean) -> Unit = {}) {
    val resources = LocalContext.current.resources
    WallpaperBitmap(wall.res, modifier, onDarkText) { BitmapFactory.decodeResource(resources, wall.res, it) }
}

@Composable
internal fun WallpaperImage(file: File, modifier: Modifier, onDarkText: (Boolean) -> Unit = {}) =
    WallpaperBitmap(file.path, modifier, onDarkText) { BitmapFactory.decodeFile(file.path, it) }

private val darkTextCache = java.util.concurrent.ConcurrentHashMap<Any, Boolean>()

@Composable
private fun WallpaperBitmap(key: Any, modifier: Modifier, onDarkText: (Boolean) -> Unit, decode: (BitmapFactory.Options) -> Bitmap?) {
    BoxWithConstraints(modifier) {
        val target = constraints.maxWidth.coerceAtLeast(1)
        val bitmap by produceState<ImageBitmap?>(null, key, target) {
            value = withContext(Dispatchers.IO) {
                decodeWallpaper(key, target, decode).also { image ->
                    if (!darkTextCache.containsKey(key)) {
                        val hints = android.app.WallpaperColors.fromBitmap(image.asAndroidBitmap()).colorHints
                        darkTextCache[key] = hints and android.app.WallpaperColors.HINT_SUPPORTS_DARK_TEXT != 0
                    }
                }
            }
            onDarkText(darkTextCache.getValue(key))
        }
        bitmap?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    }
}

@Composable
fun ThemePreview(vm: LauncherViewModel, theme: Theme, modifier: Modifier = Modifier) {
    var imageDarkText by remember(theme.wallpaper, theme.wallFile) { mutableStateOf<Boolean?>(null) }
    val ink = theme.ink?.let { Color(it) } ?: imageDarkText?.let { if (it) Color.Black else Color.White } ?: vm.inkColor
    val density = LocalDensity.current
    val screen = if (LocalWide.current) PreviewPhoneWidth else LocalConfiguration.current.screenWidthDp.toFloat()
    val apps = vm.homeFavorites.filterIsInstance<AppItem>().take(6).map { it.app }
    BoxWithConstraints(modifier.aspectRatio(9f / 19f, matchHeightConstraintsFirst = true)) {
        val f = maxWidth.value / screen
        fun d(v: Float): Dp = (v * f).dp
        fun t(v: Float): TextUnit = with(density) { (v * f).dp.toSp() }
        val shape = RoundedCornerShape(minOf(28.dp, maxWidth * 0.14f))
        val clockWidth = maxWidth - d(58f) - d(56f)
        Box(
            Modifier
                .fillMaxSize()
                .shadow(minOf(6.dp, maxWidth * 0.03f), shape)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            val wall = theme.wallpaper
            val file = theme.wallFile
            if (wall != null) {
                WallpaperImage(wall, Modifier.fillMaxSize()) { imageDarkText = it }
            } else if (file != null) {
                WallpaperImage(file, Modifier.fillMaxSize()) { imageDarkText = it }
            } else {
                Text(
                    "Ton fond d'écran actuel",
                    fontSize = t(14f),
                    lineHeight = t(18f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(start = d(24f), end = d(24f), bottom = d(28f)),
                )
            }
            theme.garden?.let { Bouquet(it, theme.flowers, progress = { 1f }, tick = { 0 }, vivid = vm.wiltOn, modifier = Modifier.fillMaxSize().background(it.background)) }
            CompositionLocalProvider(LocalInk provides ink, LocalIconBadge provides theme.badge) {
                ProvideTextStyle(LocalTextStyle.current.copy(fontFamily = listFamily(theme.font), color = ink)) {
                    Column(Modifier.fillMaxSize().padding(top = d(44f), end = d(58f))) {
                        PreviewClock(theme.clock, ink, availableWidth = clockWidth, size = ::t, modifier = Modifier.padding(horizontal = d(28f)))
                        Text(
                            SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(Date()),
                            fontSize = t(15f),
                            softWrap = false,
                            modifier = Modifier.padding(start = d(28f), top = d(6f)),
                        )
                        Spacer(Modifier.height(d(20f)))
                        apps.forEach { app ->
                            Row(Modifier.height(d(56f)).padding(start = d(44f)), verticalAlignment = Alignment.CenterVertically) {
                                if (theme.icons != IconStyle.NONE) {
                                    AppIcon(app, theme.icons, d(24f))
                                    Spacer(Modifier.width(d(32f)))
                                }
                                Text(app.label, fontSize = t(17f), fontWeight = FontWeight.Light, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Column(Modifier.align(Alignment.BottomEnd).padding(end = d(14f), bottom = d(43f)).width(d(30f))) {
                        (listOf("★") + ('A'..'Z').map { it.toString() }).forEach { letter ->
                            Box(Modifier.fillMaxWidth().height(d(20.8f)), contentAlignment = Alignment.Center) {
                                Text(letter, fontSize = t(12f), color = ink.copy(alpha = 0.9f), softWrap = false)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PreviewClock(style: ClockStyle, ink: Color, availableWidth: Dp, size: (Float) -> TextUnit, modifier: Modifier) {
    val density = LocalDensity.current
    val now = nowText()
    val text = if (style == ClockStyle.RELIEF) now.replace(":", "") else now
    val base = when (style) {
        ClockStyle.RELIEF -> 104
        ClockStyle.BOLD -> 84
        ClockStyle.THIN -> 66
        else -> style.size
    }
    val wanted = size(base.toFloat())
    val textStyle = TextStyle(
        fontFamily = clockFamily(style) ?: FontFamily.Default,
        fontWeight = clockWeight(style),
        fontSize = wanted,
        lineHeight = wanted,
        color = ink,
    ).let {
        if (style == ClockStyle.RELIEF) {
            it.copy(brush = Brush.linearGradient(listOf(ink.copy(alpha = 0.25f), ink.copy(alpha = 0.75f), ink.copy(alpha = 0.35f))))
        } else {
            it
        }
    }
    val measurer = rememberTextMeasurer()
    val width = remember(text, textStyle) { measurer.measure(text, textStyle, softWrap = false).size.width }
    val available = with(density) { availableWidth.toPx() }
    val fit = if (width > available) wanted * (available / width) else wanted
    Text(text, style = textStyle.copy(fontSize = fit, lineHeight = fit), softWrap = false, maxLines = 1, modifier = modifier)
}

@Composable
private fun RoundButton(label: String, onClick: () -> Unit, draw: DrawScope.(Color) -> Unit) {
    Box(
        Modifier
            .size(52.dp)
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .described(label),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalInk provides MaterialTheme.colorScheme.onSurface) { Glyph(Modifier.size(22.dp), draw) }
    }
}

private class EditorTab(val label: String, val draw: DrawScope.(Color) -> Unit)

private val EditorTabs = listOf(
    EditorTab("Icônes") { drawShapes(it) },
    EditorTab("Horloge") { drawClockFace(it) },
    EditorTab("Police") { drawLetter(it) },
    EditorTab("Couleur") { drawDrop(it) },
    EditorTab("Fond") { drawPicture(it) },
)

@Composable
private fun ThemeEditor(vm: LauncherViewModel, initial: Theme, active: Boolean, onClose: () -> Unit) {
    val context = LocalContext.current
    var draft by remember(initial) { mutableStateOf(initial) }
    val initialFile = remember(initial) { initial.wallFile }
    var tab by remember { mutableIntStateOf(0) }
    var leaving by remember { mutableStateOf(false) }
    val leave = { if (draft == initial) onClose() else leaving = true }
    BackHandler(enabled = active, onBack = leave)
    if (leaving) {
        AlertDialog(
            onDismissRequest = { leaving = false },
            title = { Text("Quitter sans appliquer ?") },
            text = { Text("Tes changements sur ce thème seront perdus.") },
            confirmButton = { TextButton(onClick = { leaving = false; onClose() }) { Text("Quitter") } },
            dismissButton = { TextButton(onClick = { leaving = false }) { Text("Continuer") } },
        )
    }
    Surface(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(bottom = 12.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                RoundButton("Retour", leave) { drawBack(it) }
                RoundButton("Appliquer le thème", onClick = {
                    vm.applyTheme(draft, name = if (draft == initial) initial.name else "Personnalisé")
                    toast(context, "Thème appliqué")
                    onClose()
                }) { drawCheck(it) }
            }
            Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                ThemePreview(vm, draft, Modifier.fillMaxHeight())
            }
            Box(Modifier.fillMaxWidth().height(220.dp).padding(horizontal = 20.dp, vertical = 12.dp)) {
                when (tab) {
                    0 -> IconsTab(vm, draft) { draft = it }
                    1 -> ClockTab(draft) { draft = it }
                    2 -> FontTab(draft) { draft = it }
                    3 -> ColorTab(draft) { draft = it }
                    else -> WallpaperTab(draft, initialFile) { draft = it }
                }
            }
            Row(
                Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(6.dp),
            ) {
                EditorTabs.forEachIndexed { i, t ->
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (i == tab) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                            .clickable { tab = i }
                            .semantics { selected = i == tab }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CompositionLocalProvider(LocalInk provides MaterialTheme.colorScheme.onSurface) { Glyph(Modifier.size(20.dp), t.draw) }
                        Text(t.label, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IconsTab(vm: LauncherViewModel, draft: Theme, onChange: (Theme) -> Unit) {
    Column {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconStyle.entries.forEach { style ->
                IconStyleTile(vm, style, draft.badge, draft.icons == style) { onChange(draft.copy(icons = style)) }
            }
        }
        Row(
            Modifier.fillMaxWidth().clickable { onChange(draft.copy(badge = !draft.badge)) }.padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Pastilles", fontSize = 17.sp)
                Text("Un rond derrière chaque icône", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            CompositionLocalProvider(LocalRowTitle provides "Pastilles") { RowSwitch(checked = draft.badge, onCheckedChange = { onChange(draft.copy(badge = it)) }) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClockTab(draft: Theme, onChange: (Theme) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(ClockTileWidth),
        state = rememberLazyGridState(draft.clock.ordinal),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(ClockStyle.entries) { style -> ClockTile(style, draft.clock == style) { onChange(draft.copy(clock = style)) } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FontTab(draft: Theme, onChange: (Theme) -> Unit) {
    FlowRow(Modifier.verticalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ListFont.entries.forEach { font ->
            FilterChip(
                selected = draft.font == font,
                onClick = { onChange(draft.copy(font = font)) },
                label = { Text(font.label, fontFamily = listFamily(font), fontSize = 17.sp) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorTab(draft: Theme, onChange: (Theme) -> Unit) {
    val ring = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outlineVariant
    FlowRow(
        Modifier.verticalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.height(48.dp), contentAlignment = Alignment.Center) {
            FilterChip(selected = draft.ink == null, onClick = { onChange(draft.copy(ink = null)) }, label = { Text("Auto") })
        }
        InkSwatches.forEach { (color, name) ->
            val selected = draft.ink == color
            Box(
                Modifier
                    .size(48.dp)
                    .border(if (selected) 3.dp else 0.dp, if (selected) ring else Color.Transparent, CircleShape)
                    .padding(if (selected) 6.dp else 2.dp)
                    .clip(CircleShape)
                    .background(Color(color))
                    .border(1.dp, outline, CircleShape)
                    .clickable { onChange(draft.copy(ink = color)) }
                    .semantics { contentDescription = name; this.selected = selected },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WallpaperTab(draft: Theme, file: File?, onChange: (Theme) -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState())) {
        FlowRow(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = draft.garden == null, onClick = { onChange(draft.copy(garden = null)) }, label = { Text("Sans jardin") })
            BouquetStyle.entries.forEach { style ->
                FilterChip(selected = draft.garden == style, onClick = { onChange(draft.copy(garden = style)) }, label = { Text("Jardin ${style.label.lowercase()}") })
            }
        }
        // Le jardin a son propre fond et couvre l'image : on choisit donc soit des fleurs, soit un fond.
        draft.garden?.let { style ->
            FlowersPicker(draft.flowers, style) { onChange(draft.copy(flowers = it)) }
            return@Column
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            WallpaperChoice("Garder mon fond", draft.wallpaper == null && draft.wallpaperFile == null, { onChange(draft.copy(wallpaper = null, wallpaperFile = null)) }) {
                CompositionLocalProvider(LocalInk provides MaterialTheme.colorScheme.onSurfaceVariant) { Glyph(Modifier.size(22.dp)) { drawPicture(it) } }
            }
            if (file != null) {
                WallpaperChoice("Ton image", draft.wallpaper == null && draft.wallpaperFile == file.path, { onChange(draft.copy(wallpaper = null, wallpaperFile = file.path)) }) {
                    WallpaperImage(file, Modifier.fillMaxSize())
                }
            }
            Wallpaper.entries.forEach { wall ->
                WallpaperChoice(wall.label, draft.wallpaper == wall, { onChange(draft.copy(wallpaper = wall, wallpaperFile = null)) }) {
                    WallpaperImage(wall, Modifier.fillMaxSize())
                }
            }
        }
    }
}

@Composable
private fun WallpaperChoice(label: String, selected: Boolean, onClick: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(Modifier.width(64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(64.dp, 100.dp)
                .border(
                    if (selected) 3.dp else 1.dp,
                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    shape,
                )
                .padding(if (selected) 3.dp else 1.dp)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(onClick = onClick)
                .semantics { contentDescription = label; this.selected = selected },
            contentAlignment = Alignment.Center,
            content = content,
        )
        Text(
            label,
            fontSize = 12.sp,
            lineHeight = 14.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

private fun DrawScope.drawBack(color: Color) {
    val w = size.width
    val stroke = Stroke(width = w * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawLine(color, Offset(w * 0.15f, w * 0.5f), Offset(w * 0.85f, w * 0.5f), w * 0.08f, StrokeCap.Round)
    drawPath(Path().apply { moveTo(w * 0.42f, w * 0.22f); lineTo(w * 0.15f, w * 0.5f); lineTo(w * 0.42f, w * 0.78f) }, color, style = stroke)
}

private fun DrawScope.drawLetter(color: Color) {
    val w = size.width
    val stroke = Stroke(width = w * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawPath(Path().apply { moveTo(w * 0.18f, w * 0.88f); lineTo(w * 0.5f, w * 0.12f); lineTo(w * 0.82f, w * 0.88f) }, color, style = stroke)
    drawLine(color, Offset(w * 0.3f, w * 0.6f), Offset(w * 0.7f, w * 0.6f), w * 0.08f, StrokeCap.Round)
}

private fun DrawScope.drawDrop(color: Color) {
    val w = size.width
    drawPath(
        Path().apply {
            moveTo(w * 0.5f, w * 0.08f)
            cubicTo(w * 0.62f, w * 0.3f, w * 0.82f, w * 0.48f, w * 0.82f, w * 0.64f)
            cubicTo(w * 0.82f, w * 0.82f, w * 0.68f, w * 0.92f, w * 0.5f, w * 0.92f)
            cubicTo(w * 0.32f, w * 0.92f, w * 0.18f, w * 0.82f, w * 0.18f, w * 0.64f)
            cubicTo(w * 0.18f, w * 0.48f, w * 0.38f, w * 0.3f, w * 0.5f, w * 0.08f)
            close()
        },
        color,
        style = Stroke(width = w * 0.08f, join = StrokeJoin.Round),
    )
}

private fun DrawScope.drawPicture(color: Color) {
    val w = size.width
    val stroke = Stroke(width = w * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawRoundRect(
        color,
        Offset(w * 0.1f, w * 0.18f),
        androidx.compose.ui.geometry.Size(w * 0.8f, w * 0.64f),
        androidx.compose.ui.geometry.CornerRadius(w * 0.08f),
        style = stroke,
    )
    drawPath(Path().apply { moveTo(w * 0.14f, w * 0.74f); lineTo(w * 0.4f, w * 0.48f); lineTo(w * 0.58f, w * 0.64f); lineTo(w * 0.68f, w * 0.56f); lineTo(w * 0.86f, w * 0.74f) }, color, style = stroke)
    drawCircle(color, w * 0.07f, Offset(w * 0.68f, w * 0.36f), style = stroke)
}
