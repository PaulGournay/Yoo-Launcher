package com.perso.launcher

import androidx.compose.foundation.isSystemInDarkTheme
import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.ui.layout.ContentScale
import androidx.activity.compose.BackHandler
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.layout.Layout
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Density
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

val LocalInk = staticCompositionLocalOf { Color.White }
val LocalHalo = staticCompositionLocalOf { false }
val LocalIconBadge = staticCompositionLocalOf { false }
val LocalWide = staticCompositionLocalOf { false }

private const val LargeScreenScale = 1.15f
private val ReadableWidth = 640.dp
private val WidePopupWidth = 340.dp
private const val TouchSettleMillis = 800L

fun Modifier.readableWidth(wide: Boolean): Modifier = if (wide) fillMaxWidth().wrapContentWidth().widthIn(max = ReadableWidth) else this

val Manrope = FontFamily(
    Font(R.font.manrope, FontWeight.ExtraLight),
    Font(R.font.manrope, FontWeight.Light),
    Font(R.font.manrope, FontWeight.Normal),
    Font(R.font.manrope, FontWeight.Medium),
    Font(R.font.manrope, FontWeight.SemiBold),
    Font(R.font.manrope, FontWeight.Bold),
)
val BebasNeue = FontFamily(Font(R.font.bebas_neue))
val BigShoulders = FontFamily(Font(R.font.big_shoulders, FontWeight.Black))

private val ListFamilies = ListFont.entries.associateWith { if (it == ListFont.MANROPE) Manrope else FontFamily(Font(it.font)) }

fun listFamily(font: ListFont): FontFamily = ListFamilies.getValue(font)

private val ClockFamilies = ClockStyle.entries.associateWith { style ->
    when (style) {
        ClockStyle.RELIEF -> BebasNeue
        ClockStyle.BOLD -> BigShoulders
        ClockStyle.THIN -> null
        else -> FontFamily(Font(style.font!!))
    }
}

fun clockFamily(style: ClockStyle): FontFamily? = ClockFamilies[style]

fun clockWeight(style: ClockStyle): FontWeight? = when (style) {
    ClockStyle.THIN -> FontWeight.ExtraLight
    ClockStyle.BOLD -> FontWeight.Black
    else -> null
}

private fun Typography.withFont(f: FontFamily) = Typography(
    displayLarge = displayLarge.copy(fontFamily = f), displayMedium = displayMedium.copy(fontFamily = f),
    displaySmall = displaySmall.copy(fontFamily = f), headlineLarge = headlineLarge.copy(fontFamily = f),
    headlineMedium = headlineMedium.copy(fontFamily = f), headlineSmall = headlineSmall.copy(fontFamily = f),
    titleLarge = titleLarge.copy(fontFamily = f), titleMedium = titleMedium.copy(fontFamily = f),
    titleSmall = titleSmall.copy(fontFamily = f), bodyLarge = bodyLarge.copy(fontFamily = f),
    bodyMedium = bodyMedium.copy(fontFamily = f), bodySmall = bodySmall.copy(fontFamily = f),
    labelLarge = labelLarge.copy(fontFamily = f), labelMedium = labelMedium.copy(fontFamily = f),
    labelSmall = labelSmall.copy(fontFamily = f),
)

@Composable
fun paperColor(): Color = if (LocalInk.current.luminance() >= 0.5f) Color(0xFF111111) else Color(0xFFF7F7F7)

@Composable
fun LauncherScreen(vm: LauncherViewModel) {
    val config = LocalConfiguration.current
    val density = LocalDensity.current
    val scaled = if (config.smallestScreenWidthDp >= LARGE_SCREEN_DP) Density(density.density * LargeScreenScale, density.fontScale) else density
    CompositionLocalProvider(LocalWide provides (config.screenWidthDp >= LARGE_SCREEN_DP), LocalDensity provides scaled) {
        LauncherContent(vm)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LauncherContent(vm: LauncherViewModel) {
    val ink = vm.inkColor
    val view = LocalView.current
    val calendarPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshEvent() }
    LaunchedEffect(Unit) {
        if (vm.shouldAskCalendar()) {
            vm.markCalendarAsked()
            calendarPermission.launch(Manifest.permission.READ_CALENDAR)
        }
    }

    MaterialTheme(
        colorScheme = if (vm.inkIsDark) {
            lightColorScheme(
                primary = Color(0xFF1A1A1A), onPrimary = Color.White,
                secondaryContainer = Color(0xFFE4E4E4), onSecondaryContainer = Color(0xFF1A1A1A),
                surface = Color(0xFFFAFAFA), background = Color(0xFFFAFAFA), surfaceVariant = Color(0xFFE4E4E4),
                surfaceContainerLow = Color(0xFFF7F7F7), surfaceContainerHigh = Color(0xFFF2F2F2),
                surfaceContainerHighest = Color(0xFFE4E4E4), onSurfaceVariant = Color(0xFF6B6B6B),
                outline = Color(0xFF8A8A8A), outlineVariant = Color(0xFFD0D0D0),
            )
        } else {
            darkColorScheme(
                primary = Color(0xFFEDEDED), onPrimary = Color.Black,
                secondaryContainer = Color(0xFF333333), onSecondaryContainer = Color(0xFFEDEDED),
                surface = Color(0xFF121212), background = Color(0xFF121212), surfaceVariant = Color(0xFF333333),
                surfaceContainerLow = Color(0xFF161616), surfaceContainerHigh = Color(0xFF1E1E1E),
                surfaceContainerHighest = Color(0xFF333333), onSurfaceVariant = Color(0xFF9A9A9A),
                outline = Color(0xFF8A8A8A), outlineVariant = Color(0xFF444444),
            )
        },
        typography = Typography().withFont(Manrope),
    ) {
        CompositionLocalProvider(LocalInk provides ink, LocalIconBadge provides vm.iconBadge) {
            val listStyle = LocalTextStyle.current.copy(fontFamily = listFamily(vm.listFont))
            var menuFor by remember { mutableStateOf<Pair<AppEntry, String?>?>(null) }
            var folderMenuFor by remember { mutableStateOf<String?>(null) }
            var renaming by remember { mutableStateOf<AppEntry?>(null) }
            var renamingFolder by remember { mutableStateOf<String?>(null) }
            var deletingFolder by remember { mutableStateOf<String?>(null) }
            var settingsOpen by remember { mutableStateOf(false) }
            var categoryFor by remember { mutableStateOf<AppEntry?>(null) }
            var widgetMenuOpen by remember { mutableStateOf(false) }
            var backupOpen by remember { mutableStateOf(false) }
            val covered = vm.drawerOpen || vm.editingFavorites || vm.editingFolder != null || settingsOpen ||
                vm.editingMusic || vm.pickingIconFor != null || vm.editingSleepApps || vm.editingSocialApps
            val systemDark = isSystemInDarkTheme()
            val lightBars = when {
                covered -> vm.inkIsDark
                vm.cloudShown -> !systemDark
                vm.sleeping -> false
                else -> vm.inkIsDark
            }
            LaunchedEffect(vm.homePresses) {
                settingsOpen = false
                backupOpen = false
                widgetMenuOpen = false
                vm.creatingFolder = null
            }
            LaunchedEffect(lightBars) {
                WindowCompat.getInsetsController((view.context as Activity).window, view).run {
                    isAppearanceLightStatusBars = lightBars
                    isAppearanceLightNavigationBars = lightBars
                }
            }

            BackHandler { }
            BackHandler(enabled = vm.drawerOpen) { vm.closeDrawer() }

            val touchScope = rememberCoroutineScope()
            Box(
                Modifier.fillMaxSize().pointerInput(Unit) {
                    // Observe sans consommer (passe Initial) : aucun geste n'est modifié.
                    var release: Job? = null
                    try {
                        awaitPointerEventScope { while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.any { it.pressed }) {
                                release?.cancel()
                                release = null
                                vm.touching = true
                            } else if (vm.touching && release == null) {
                                // Laisse finir le lancer (fling) d'une liste avant de relancer les animations.
                                release = touchScope.launch { delay(TouchSettleMillis); vm.touching = false }
                            }
                        } }
                    } finally {
                        // Détecteur annulé (recomposition, sortie de l'écran) : ne jamais laisser les fonds figés.
                        release?.cancel()
                        vm.touching = false
                    }
                },
            ) {
                val homeAlpha by animateFloatAsState(
                    if (vm.drawerOpen || vm.editingFavorites || vm.editingFolder != null) 0f else 1f,
                    label = "home",
                )
                Box(Modifier.alpha(homeAlpha)) {
                    ProvideTextStyle(listStyle) {
                        Home(
                            vm,
                            covered = covered,
                            onAppMenu = { menuFor = it to null },
                            onFolderMenu = { folderMenuFor = it },
                            onSettings = { settingsOpen = true },
                            onWidgetMenu = { widgetMenuOpen = true },
                        )
                    }
                }

                AnimatedVisibility(
                    visible = vm.drawerOpen,
                    enter = slideInVertically(tween(220)) { it / 8 } + fadeIn(tween(160)),
                    exit = slideOutVertically { it / 3 } + fadeOut(),
                ) {
                    ProvideTextStyle(listStyle) {
                        Drawer(vm, onLongPress = { menuFor = it to null }, onFolderMenu = { folderMenuFor = it })
                    }
                }

                AnimatedVisibility(visible = vm.editingFavorites, enter = fadeIn(), exit = fadeOut()) {
                    FavoritesEditor(vm)
                }

                ProvideTextStyle(listStyle) {
                    FolderPopup(vm, onAppMenu = { app, folderId -> menuFor = app to folderId }, onFolderMenu = { folderMenuFor = it })
                }

                AppPopupCard(vm)

                val editing = vm.editingFolder
                AnimatedVisibility(visible = editing != null, enter = fadeIn(), exit = fadeOut()) {
                    var last by remember { mutableStateOf(editing) }
                    if (editing != null) last = editing
                    last?.let { id -> if (vm.folders.any { it.id == id }) FolderEditor(vm, id, onRename = { renamingFolder = id }) }
                }

                AnimatedVisibility(visible = vm.editingMusic, enter = fadeIn(), exit = fadeOut()) {
                    PickerScreen(
                        title = "Applis de musique",
                        onTitleClick = null,
                        selectedTitle = "Sur l'accueil quand un casque ou une enceinte est connecté",
                        selected = vm.musicApps.map { vm.appPick(it) },
                        onReorder = vm::reorderMusic,
                        onToggle = vm::toggleMusic,
                        others = vm.drawerApps.filter { it.key !in vm.musicKeys }.map { vm.appPick(it) },
                        onDone = { vm.editingMusic = false },
                        alwaysShowSelectedTitle = true,
                    )
                }

                val picking = vm.pickingIconFor
                AnimatedVisibility(visible = picking != null, enter = fadeIn(), exit = fadeOut()) {
                    var last by remember { mutableStateOf(picking) }
                    if (picking != null) last = picking
                    last?.let { id -> if (vm.folders.any { it.id == id }) IconPicker(vm, id) }
                }

                AnimatedVisibility(visible = settingsOpen, enter = fadeIn(), exit = fadeOut()) {
                    SettingsScreen(
                        vm,
                        onClose = { settingsOpen = false },
                        onBackup = { settingsOpen = false; backupOpen = true },
                        onEnableEvent = {
                            vm.updateShowEvent(true)
                            if (!vm.hasCalendarPermission()) calendarPermission.launch(Manifest.permission.READ_CALENDAR)
                        },
                    )
                }

                AnimatedVisibility(visible = vm.editingSleepApps, enter = fadeIn(), exit = fadeOut()) {
                    PickerScreen(
                        title = "Applis masquées la nuit",
                        onTitleClick = null,
                        selectedTitle = "Masquées pendant le mode dodo",
                        selected = vm.sleepApps.mapNotNull { key -> vm.drawerApps.firstOrNull { it.key == key } }.map { vm.appPick(it) },
                        onReorder = vm::reorderSleepApps,
                        onToggle = vm::toggleSleepApp,
                        others = vm.drawerApps.filter { it.key !in vm.sleepApps }.map { vm.appPick(it) },
                        onDone = { vm.editingSleepApps = false },
                        alwaysShowSelectedTitle = true,
                    )
                }

                AnimatedVisibility(visible = vm.editingSocialApps, enter = fadeIn(), exit = fadeOut()) {
                    PickerScreen(
                        title = "Réseaux sociaux",
                        onTitleClick = null,
                        selectedTitle = "Font faner les fleurs",
                        selected = vm.socialApps.map { vm.appPick(it) },
                        onReorder = vm::reorderSocialApps,
                        onToggle = vm::toggleSocialApp,
                        others = vm.drawerApps.filter { app -> vm.socialApps.none { it.key == app.key } }.map { vm.appPick(it) },
                        onDone = { vm.editingSocialApps = false },
                        alwaysShowSelectedTitle = true,
                    )
                }
            }

            menuFor?.let { (app, folderId) ->
                ModalBottomSheet(sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), onDismissRequest = { menuFor = null }) {
                    AppMenu(
                        vm, app, folderId,
                        onDone = { menuFor = null },
                        onRename = { menuFor = null; renaming = app },
                        onCategory = { menuFor = null; categoryFor = app },
                    )
                }
            }

            categoryFor?.let { app ->
                ModalBottomSheet(sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), onDismissRequest = { categoryFor = null }) {
                    CategorySheet(vm, app, onDone = { categoryFor = null })
                }
            }

            folderMenuFor?.let { id ->
                ModalBottomSheet(sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), onDismissRequest = { folderMenuFor = null }) {
                    FolderMenu(
                        vm, id,
                        onDone = { folderMenuFor = null },
                        onRename = { folderMenuFor = null; renamingFolder = id },
                        onDelete = { folderMenuFor = null; deletingFolder = id },
                    )
                }
            }

            renaming?.let { app -> RenameDialog(vm, app, onDone = { renaming = null }) }

            renamingFolder?.let { id ->
                TextDialog(
                    title = "Renommer ${vm.folder(id).name}",
                    initial = vm.folder(id).name,
                    onConfirm = { vm.renameFolder(id, it) },
                    onDone = { renamingFolder = null },
                )
            }

            vm.creatingFolder?.let { apps ->
                TextDialog(
                    title = "Nom du dossier",
                    initial = "Dossier",
                    onConfirm = { vm.editingFolder = vm.createFolder(it, apps) },
                    onDone = { vm.creatingFolder = null },
                )
            }

            deletingFolder?.let { id ->
                AlertDialog(
                    onDismissRequest = { deletingFolder = null },
                    title = { Text("Supprimer « ${vm.folder(id).name} » ?") },
                    text = { Text("Les applis qu'il contient ne sont pas supprimées.") },
                    confirmButton = { TextButton(onClick = { vm.deleteFolder(id); deletingFolder = null }) { Text("Supprimer") } },
                    dismissButton = { TextButton(onClick = { deletingFolder = null }) { Text("Annuler") } },
                )
            }

            if (widgetMenuOpen) {
                ModalBottomSheet(sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), onDismissRequest = { widgetMenuOpen = false }) {
                    WidgetSheet(
                        vm,
                        onDone = { widgetMenuOpen = false },
                        onEditFavorites = { widgetMenuOpen = false; vm.editingFavorites = true },
                        onSettings = { widgetMenuOpen = false; settingsOpen = true },
                        onEnableEvent = {
                            vm.updateShowEvent(true)
                            if (!vm.hasCalendarPermission()) calendarPermission.launch(Manifest.permission.READ_CALENDAR)
                        },
                    )
                }
            }

            if (backupOpen) {
                ModalBottomSheet(sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), onDismissRequest = { backupOpen = false }) {
                    BackupSheet(vm, onDone = { backupOpen = false })
                }
            }
        }
    }
}

@Composable
fun AppIcon(app: AppEntry, style: IconStyle, size: Dp) {
    if (style == IconStyle.NONE) return
    val badge = LocalIconBadge.current
    val inner = if (badge) size * 0.62f else size
    Box(
        Modifier.size(size).then(if (badge) Modifier.background(LocalInk.current.copy(alpha = 0.18f), CircleShape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        val mono = app.packIcon ?: app.mono
        when {
            style == IconStyle.COLOR -> Image(app.icon, null, Modifier.size(inner))
            mono != null -> Image(mono, null, Modifier.size(inner), colorFilter = ColorFilter.tint(LocalInk.current))
            else -> Image(app.icon, null, Modifier.size(inner), colorFilter = Grayscale)
        }
    }
}

val BigRowHeight = 56.dp

private val Grayscale = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ItemRow(
    label: String,
    showIcon: Boolean,
    big: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    lift: Float = 0f,
    iconScale: Float = 1f,
    labelScale: Float = 1f,
    icon: @Composable (Dp) -> Unit,
) {
    val ink = LocalInk.current
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .lifted(lift, ink, paperColor())
            .clip(RoundedCornerShape(12.dp))
            .background(if (highlighted) ink.copy(alpha = 0.1f) else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .then(if (big) Modifier.height(BigRowHeight * max(iconScale, labelScale)).padding(start = 32.dp, end = 16.dp) else Modifier.padding(horizontal = 16.dp, vertical = 8.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val halo = LocalHalo.current
        val paper = paperColor()
        val iconSize = if (big) 24.dp * iconScale else 26.dp
        if (showIcon) {
            Box(
                if (halo) Modifier.drawBehind {
                    drawCircle(Brush.radialGradient(listOf(paper, paper.copy(alpha = 0.85f), paper.copy(alpha = 0f)), center, size.minDimension * 0.95f), size.minDimension * 0.95f)
                } else Modifier,
                contentAlignment = Alignment.Center,
            ) { icon(iconSize) }
            Spacer(Modifier.width(if (big) 32.dp else 20.dp))
        }
        val fontSize = if (big) 17.sp * labelScale else 16.sp
        Box {
            if (halo) {
                Text(
                    label,
                    color = paper,
                    fontSize = fontSize,
                    fontWeight = FontWeight.Light,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = LocalTextStyle.current.copy(
                        drawStyle = Stroke(width = with(LocalDensity.current) { 5.dp.toPx() }, join = StrokeJoin.Round),
                        shadow = Shadow(paper, Offset.Zero, with(LocalDensity.current) { 6.dp.toPx() }),
                    ),
                )
            }
            Text(
                label,
                color = ink,
                fontSize = fontSize,
                fontWeight = FontWeight.Light,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun AppRow(
    app: AppEntry,
    iconStyle: IconStyle,
    big: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    lift: Float = 0f,
    iconScale: Float = 1f,
    labelScale: Float = 1f,
) = ItemRow(app.label, iconStyle != IconStyle.NONE, big, onClick, onLongClick, modifier, highlighted, lift, iconScale, labelScale) { AppIcon(app, iconStyle, it) }

@Composable
fun FolderRow(vm: LauncherViewModel, folder: Folder, big: Boolean, onLongClick: (() -> Unit)?, modifier: Modifier = Modifier, lift: Float = 0f, iconScale: Float = 1f, labelScale: Float = 1f) {
    var bounds by remember { mutableStateOf(Rect.Zero) }
    ItemRow(
        folder.name,
        vm.iconStyle != IconStyle.NONE,
        big,
        onClick = { vm.openFolder = OpenFolder(folder.id, bounds) },
        onLongClick = onLongClick,
        modifier = modifier.onGloballyPositioned { bounds = it.boundsInRoot() },
        lift = lift,
        iconScale = iconScale,
        labelScale = labelScale,
    ) { FolderIcon(vm, folder, it) }
}

@Composable
fun FolderIcon(vm: LauncherViewModel, folder: Folder, size: Dp) {
    val name = folder.icon
    val pack = vm.activePack()
    val bitmap by produceState<ImageBitmap?>(null, name, pack) {
        value = name?.let { withContext(Dispatchers.IO) { vm.loadPackDrawable(it) } }
    }
    val image = bitmap
    if (image != null) {
        Image(image, null, Modifier.size(size), colorFilter = ColorFilter.tint(LocalInk.current))
    } else {
        Glyph(Modifier.size(size)) { drawFolder(it) }
    }
}

@Composable
private fun IconPicker(vm: LauncherViewModel, id: String) {
    val ink = LocalInk.current
    val folder = vm.folder(id)
    var query by remember { mutableStateOf("") }
    val names by produceState(emptyList<String>(), vm.iconPack) {
        value = withContext(Dispatchers.IO) { vm.packDrawableNames() }
    }
    val q = normalize(query.trim()).replace(' ', '_')
    val chosen = folder.icon
    val shown = remember(names, q, chosen) {
        val filtered = if (q.isEmpty()) names else names.filter { normalize(it).contains(q) }
        if (chosen != null && q.isEmpty()) listOf(chosen) + (filtered - chosen) else filtered
    }

    BackHandler { vm.pickingIconFor = null }

    Column(
        Modifier
            .fillMaxSize()
            .background(paperColor())
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 28.dp, end = 16.dp, top = 24.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Icône de ${folder.name}", color = ink, fontSize = 28.sp, fontWeight = FontWeight.Light, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            TextButton(onClick = { vm.pickingIconFor = null }) { Text("Fait", fontSize = 17.sp) }
        }
        if (vm.activePack() == null) {
            Text(
                "Choisis d'abord un pack d'icônes dans les réglages (appui long sur l'accueil).",
                color = ink.copy(alpha = 0.7f),
                fontSize = 15.sp,
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 12.dp),
            )
        }
        BasicTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            textStyle = TextStyle(color = ink, fontSize = 17.sp, fontFamily = Manrope),
            cursorBrush = SolidColor(ink),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(ink.copy(alpha = 0.08f))
                .padding(horizontal = 20.dp, vertical = 12.dp),
            decorationBox = { field ->
                if (query.isEmpty()) Text("Rechercher (ex. book)", color = ink.copy(alpha = 0.5f), fontSize = 17.sp)
                field()
            },
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(72.dp),
            contentPadding = PaddingValues(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            item(key = "default") {
                IconCell("Icône de dossier", selected = folder.icon == null, onClick = { vm.setFolderIcon(id, null) }) {
                    Glyph(Modifier.size(32.dp)) { drawFolder(it) }
                }
            }
            items(shown, key = { it }) { name ->
                val bitmap by produceState<ImageBitmap?>(null, name) {
                    value = withContext(Dispatchers.IO) { vm.loadPackDrawable(name) }
                }
                IconCell(name.replace('_', ' '), selected = folder.icon == name, onClick = { vm.setFolderIcon(id, name) }) {
                    bitmap?.let { Image(it, null, Modifier.size(32.dp), colorFilter = ColorFilter.tint(ink)) }
                }
            }
        }
    }
}

@Composable
private fun IconCell(label: String, selected: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    val ink = LocalInk.current
    Box(
        Modifier
            .padding(4.dp)
            .size(64.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) ink.copy(alpha = 0.12f) else Color.Transparent)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label; this.selected = selected },
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun FolderPopup(vm: LauncherViewModel, onAppMenu: (AppEntry, String) -> Unit, onFolderMenu: (String) -> Unit) {
    val open = vm.openFolder
    var shown by remember { mutableStateOf(open) }
    if (open != null) shown = open
    val density = LocalDensity.current
    val ink = LocalInk.current

    BackHandler(enabled = open != null) { vm.openFolder = null }

    if (open != null) {
        Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { vm.openFolder = null } })
    }

    val current = shown ?: return
    val folder = vm.folders.firstOrNull { it.id == current.id } ?: return
    val apps = vm.folderApps(folder)
    var cardH by remember { mutableIntStateOf(0) }

    BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        var areaOrigin by remember { mutableFloatStateOf(0f) }
        val areaH = constraints.maxHeight.toFloat()
        val margin = with(density) { 8.dp.toPx() }
        val anchorTop = current.anchor.top - areaOrigin - margin
        val anchorBottom = current.anchor.bottom - areaOrigin + margin
        val top = (if (anchorTop + cardH <= areaH) anchorTop else anchorBottom - cardH).coerceIn(0f, (areaH - cardH).coerceAtLeast(0f))
        val originY = if (cardH > 0) ((current.anchor.center.y - areaOrigin - top) / cardH).coerceIn(0f, 1f) else 0f
        val cardW = if (LocalWide.current) min(with(density) { WidePopupWidth.toPx() }, constraints.maxWidth.toFloat()) else current.anchor.width - 2 * margin
        val cardX = if (LocalWide.current) (current.anchor.left + margin).coerceIn(0f, (constraints.maxWidth - cardW - margin).coerceAtLeast(0f)) else current.anchor.left + margin

        Box(Modifier.fillMaxSize().onGloballyPositioned { areaOrigin = it.positionInRoot().y })

        AnimatedVisibility(
            visible = open != null,
            enter = fadeIn(tween(150)) + scaleIn(tween(150), initialScale = 0.85f, transformOrigin = TransformOrigin(0.2f, originY)),
            exit = fadeOut(tween(250)) + scaleOut(tween(250), targetScale = 0.9f, transformOrigin = TransformOrigin(0.2f, originY)),
            modifier = Modifier
                .offset { IntOffset(cardX.roundToInt(), top.roundToInt()) }
                .width(with(density) { cardW.toDp() }),
        ) {
            Column(
                Modifier
                    .heightIn(max = with(density) { areaH.toDp() })
                    .onSizeChanged { cardH = it.height }
                    .shadow(8.dp, RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (ink.luminance() >= 0.5f) Color(0xFF222222) else Color(0xFFEDEDED))
                    .pointerInput(folder.id) { detectTapGestures(onLongPress = { onFolderMenu(folder.id) }) }
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 10.dp),
            ) {
                Row(Modifier.padding(horizontal = 28.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Glyph(Modifier.size(16.dp)) { drawArrowOut(it) }
                    Spacer(Modifier.width(10.dp))
                    Text(folder.name, color = ink, fontSize = 15.sp)
                }
                if (apps.isEmpty()) {
                    Text(
                        "Dossier vide. Appui long ici, puis « Modifier ${folder.name} » pour ajouter des applis.",
                        color = ink.copy(alpha = 0.6f),
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 12.dp),
                    )
                }
                apps.forEach { app ->
                    AppRow(
                        app, vm.iconStyle, big = true,
                        onClick = { vm.launch(app) },
                        onLongClick = { onAppMenu(app, folder.id) },
                        iconScale = vm.shownFavoriteIconSize,
                        labelScale = vm.shownFavoriteLabelSize,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppPopupCard(vm: LauncherViewModel) {
    val open = vm.appPopup
    var shown by remember { mutableStateOf(open) }
    if (open != null) shown = open
    val density = LocalDensity.current
    val ink = LocalInk.current

    BackHandler(enabled = open != null) { vm.closeAppPopup() }

    if (open != null) {
        Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { vm.closeAppPopup() } })
    }

    val current = shown ?: return
    val app = current.app
    val margin = with(density) { 8.dp.toPx() }
    val top = WindowInsets.statusBars.getTop(density).toFloat()
    val bottom = WindowInsets.navigationBars.getBottom(density).toFloat()
    val wideWidth = if (LocalWide.current) with(density) { WidePopupWidth.toPx() } else null
    var above by remember { mutableStateOf(true) }

    Layout(
        content = {
            AnimatedVisibility(
                visible = open != null,
                enter = fadeIn(tween(150)) + scaleIn(tween(150), initialScale = 0.85f, transformOrigin = TransformOrigin(0.2f, if (above) 1f else 0f)),
                exit = fadeOut(tween(200)) + scaleOut(tween(200), targetScale = 0.9f, transformOrigin = TransformOrigin(0.2f, if (above) 1f else 0f)),
            ) {
                Column(
                    Modifier
                        .shadow(8.dp, RoundedCornerShape(24.dp))
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (ink.luminance() >= 0.5f) Color(0xFF222222) else Color(0xFFEDEDED))
                        .pointerInput(Unit) { detectTapGestures { } }
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 10.dp),
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { vm.launchFromPopup(app) }
                            .padding(horizontal = 24.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppIcon(app, vm.iconStyle, 24.dp)
                        if (vm.iconStyle != IconStyle.NONE) Spacer(Modifier.width(16.dp))
                        Text(app.label, color = ink, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Glyph(Modifier.size(16.dp)) { drawArrowOut(it) }
                    }
                    if (current.shortcuts.isEmpty() && current.notifications.isEmpty()) {
                        Text(
                            if (vm.player) "Pas de raccourci ni de notif" else "Pas de raccourci",
                            color = ink.copy(alpha = 0.6f),
                            fontSize = 14.sp,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                        )
                    }
                    if (current.shortcuts.isNotEmpty()) PopupLabel("Raccourcis")
                    current.shortcuts.forEach { shortcut ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { vm.openShortcut(shortcut) }
                                .padding(horizontal = 24.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val icon = shortcut.icon
                            if (vm.iconStyle != IconStyle.NONE) {
                                Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                                    if (icon != null) {
                                        Image(icon, null, Modifier.size(22.dp), colorFilter = if (vm.iconStyle == IconStyle.COLOR) null else Grayscale)
                                    }
                                }
                                Spacer(Modifier.width(18.dp))
                            }
                            Text(shortcut.label, color = ink, fontSize = 16.sp, fontWeight = FontWeight.Light, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (current.notifications.isNotEmpty()) PopupLabel("Notifications")
                    current.notifications.forEach { n ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable { vm.openNotification(app, n) }
                                .padding(horizontal = 24.dp, vertical = 8.dp),
                        ) {
                            if (n.title.isNotBlank()) Text(n.title, color = ink, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (n.text.isNotBlank()) {
                                Text(n.text, color = ink.copy(alpha = 0.7f), fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        },
    ) { measurables, constraints ->
        val anchor = current.anchor
        val width = (wideWidth ?: (anchor.width - 2 * margin)).roundToInt().coerceIn(0, constraints.maxWidth)
        val x = (anchor.left + margin).roundToInt().coerceAtMost(constraints.maxWidth - width - margin.roundToInt()).coerceAtLeast(0)
        val maxHeight = (constraints.maxHeight - top - bottom - 2 * margin).roundToInt().coerceAtLeast(0)
        val card = measurables.firstOrNull()?.measure(constraints.copy(minWidth = width, maxWidth = width, minHeight = 0, maxHeight = maxHeight))
            ?: return@Layout layout(constraints.maxWidth, constraints.maxHeight) {}
        val fitsAbove = anchor.top - margin - card.height >= top
        above = fitsAbove
        val y = if (fitsAbove) anchor.top - margin - card.height else anchor.bottom + margin
        val clamped = y.coerceIn(top, (constraints.maxHeight - bottom - card.height).coerceAtLeast(top))
        layout(constraints.maxWidth, constraints.maxHeight) {
            card.place(x, clamped.roundToInt())
        }
    }
}

@Composable
private fun PopupLabel(text: String) {
    Text(
        text,
        color = LocalInk.current.copy(alpha = 0.55f),
        fontSize = 13.sp,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 2.dp),
    )
}

@Composable
private fun Drawer(vm: LauncherViewModel, onLongPress: (AppEntry) -> Unit, onFolderMenu: (String) -> Unit) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }
    val threshold = with(LocalDensity.current) { 90.dp.toPx() }
    val ink = LocalInk.current
    val searching = vm.query.isNotBlank()
    val context = LocalContext.current
    val typed = vm.query.trim()
    val computed = remember(typed, vm.smartCalc) { if (vm.smartCalc) calculate(typed) ?: convert(typed) else null }
    val actions = remember(typed, vm.smartActions) { if (vm.smartActions) quickActions(typed) else emptyList() }
    val contacts by produceState(emptyList<ContactHit>(), typed, vm.smartContacts, vm.contactsAccess) {
        value = if (vm.smartContacts && vm.contactsAccess && typed.isNotEmpty()) withContext(Dispatchers.IO) { vm.findContacts(typed) } else emptyList()
    }
    val contactsPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshContactsAccess() }
    val showIcons = vm.iconStyle != IconStyle.NONE

    LaunchedEffect(Unit) { if (vm.drawerFocusSearch) focus.requestFocus() }
    DisposableEffect(Unit) { onDispose { keyboard?.hide() } }

    val pullToClose = remember {
        object : NestedScrollConnection {
            var pulled = 0f
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    pulled += available.y
                    if (pulled > threshold) {
                        pulled = 0f
                        vm.closeDrawer()
                    }
                } else if (consumed.y != 0f) {
                    pulled = 0f
                }
                return Offset.Zero
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(paperColor().copy(alpha = 0.94f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .readableWidth(LocalWide.current),
    ) {
        BasicTextField(
            value = vm.query,
            onValueChange = { vm.query = it },
            singleLine = true,
            textStyle = TextStyle(color = ink, fontSize = 18.sp, fontFamily = Manrope),
            cursorBrush = SolidColor(ink),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { vm.searchResults.firstOrNull()?.let(vm::launchFromSearch) }),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(ink.copy(alpha = 0.08f))
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .focusRequester(focus),
            decorationBox = { field ->
                if (vm.query.isEmpty()) Text("Rechercher des applis", color = ink.copy(alpha = 0.5f), fontSize = 18.sp)
                field()
            },
        )

        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp, end = 28.dp),
            modifier = Modifier.weight(1f).nestedScroll(pullToClose),
        ) {
            if (!searching) {
                items(vm.suggestions, key = { it.first.key }) { (app, reason) ->
                    SuggestionRow(app, reason, vm.iconStyle, onClick = { vm.launchFromSearch(app) }, onLongClick = { onLongPress(app) })
                }
            } else {
                computed?.let { result ->
                    item(key = "smart:computed") {
                        ItemRow(result.label, showIcons, big = false, onClick = { vm.copy(result.copy) }, onLongClick = null) {
                            Glyph(Modifier.size(it)) { c -> drawEquals(c) }
                        }
                    }
                }
                items(actions, key = { "smart:" + it.javaClass.simpleName }) { action ->
                    when (action) {
                        is QuickAction.Call -> ItemRow("Appeler ${action.number}", showIcons, big = false, onClick = { vm.dial(action.number) }, onLongClick = null) {
                            Glyph(Modifier.size(it)) { c -> drawPhone(c) }
                        }
                        is QuickAction.Sms -> ItemRow("Envoyer un SMS", showIcons, big = false, onClick = { vm.sms(action.number) }, onLongClick = null) {
                            Glyph(Modifier.size(it)) { c -> drawMessage(c) }
                        }
                        is QuickAction.Timer -> ItemRow("Minuteur de ${action.label}", showIcons, big = false, onClick = { vm.startTimer(action.seconds) }, onLongClick = null) {
                            Glyph(Modifier.size(it)) { c -> drawHourglass(c) }
                        }
                        is QuickAction.Alarm -> ItemRow(
                            "Réveil à %dh%02d".format(action.hour, action.minute), showIcons, big = false,
                            onClick = { vm.setAlarm(action.hour, action.minute) }, onLongClick = null,
                        ) {
                            Glyph(Modifier.size(it)) { c -> drawClockFace(c) }
                        }
                    }
                }
                if (vm.smartContacts && !vm.contactsAccess && vm.query.any { it.isLetter() }) {
                    item(key = "smart:contacts") {
                        ItemRow(
                            "Chercher aussi dans tes contacts", showIcons, big = false,
                            onClick = {
                                val activity = context as Activity
                                if (vm.contactsAsked && !activity.shouldShowRequestPermissionRationale(Manifest.permission.READ_CONTACTS)) {
                                    context.startActivity(
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                } else {
                                    vm.markContactsAsked()
                                    contactsPermission.launch(Manifest.permission.READ_CONTACTS)
                                }
                            },
                            onLongClick = null,
                        ) { Glyph(Modifier.size(it)) { c -> drawMagnifier(c) } }
                    }
                }
                items(contacts, key = { "contact:" + it.uri }) { contact ->
                    ItemRow(contact.name, showIcons, big = false, onClick = { vm.openContact(contact) }, onLongClick = null) { size ->
                        ContactPhoto(contact, size)
                    }
                }
                items(vm.searchResults, key = { it.key }) { app ->
                    AppRow(app, vm.iconStyle, big = false, onClick = { vm.launchFromSearch(app) }, onLongClick = { onLongPress(app) })
                }
                val folders = vm.listedFolders.filter { normalize(it.folder.name).contains(normalize(vm.query.trim())) }
                if (folders.isNotEmpty()) {
                    item { SectionTitle("Dossiers") }
                    items(folders, key = { it.key }) { item ->
                        FolderRow(vm, item.folder, big = false, onLongClick = { onFolderMenu(item.folder.id) })
                    }
                }
                if (vm.searchResults.isEmpty() && folders.isEmpty() && contacts.isEmpty() && computed == null && actions.isEmpty()) {
                    vm.storeApp?.let { store ->
                        item(key = "smart:store") {
                            ItemRow("Play Store : « $typed »", showIcons, big = false, onClick = { vm.searchStore(typed) }, onLongClick = null) {
                                AppIcon(store, vm.iconStyle, it)
                            }
                        }
                    }
                    item(key = "smart:web") {
                        ItemRow("Web : « $typed »", showIcons, big = false, onClick = { vm.searchWeb(typed) }, onLongClick = null) {
                            Glyph(Modifier.size(it)) { c -> drawMagnifier(c) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactPhoto(contact: ContactHit, size: Dp) {
    val ink = LocalInk.current
    val photo = contact.photo
    if (photo != null) {
        Image(photo, null, Modifier.size(size).clip(CircleShape), contentScale = ContentScale.Crop)
    } else {
        Box(Modifier.size(size).background(ink.copy(alpha = 0.15f), CircleShape), contentAlignment = Alignment.Center) {
            Text(contact.name.take(1).uppercase(), color = ink, fontSize = 13.sp)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SuggestionRow(app: AppEntry, reason: String, style: IconStyle, onClick: () -> Unit, onLongClick: () -> Unit) {
    val ink = LocalInk.current
    Row(
        Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 28.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(app, style, 26.dp)
        Spacer(Modifier.width(24.dp))
        Column {
            Text(app.label, color = ink, fontSize = 17.sp)
            Text(reason, color = ink.copy(alpha = 0.6f), fontSize = 13.sp)
        }
    }
}

class PickItem(val key: String, val label: String, val icon: @Composable (Dp) -> Unit)

@Composable
private fun PickerScreen(
    title: String,
    onTitleClick: (() -> Unit)?,
    selectedTitle: String,
    selected: List<PickItem>,
    onReorder: (List<String>) -> Unit,
    onToggle: (String) -> Unit,
    others: List<PickItem>,
    onDone: () -> Unit,
    alwaysShowSelectedTitle: Boolean = false,
    extra: LazyListScope.() -> Unit = {},
) {
    val ink = LocalInk.current
    val rowHeight = 56.dp
    val listState = rememberLazyListState()
    val reorder = rememberReorderState(listState, selected.map { it.key }, autoScroll = true, lazyKey = { "sel:$it" }, onReorder = onReorder)

    BackHandler(onBack = onDone)

    Column(
        Modifier
            .fillMaxSize()
            .background(paperColor())
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding()
            .navigationBarsPadding()
            .readableWidth(LocalWide.current),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 28.dp, end = 16.dp, top = 24.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title, color = ink, fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.Light, maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).then(if (onTitleClick != null) Modifier.clickable(onClick = onTitleClick) else Modifier),
            )
            TextButton(onClick = onDone) { Text("Fait", fontSize = 17.sp) }
        }
        LazyColumn(Modifier.weight(1f), state = listState) {
            if (selected.isNotEmpty() || alwaysShowSelectedTitle) item { SectionTitle(selectedTitle) }
            items(reorder.arrange(selected) { it.key }, key = { "sel:" + it.key }) { item ->
                val lift = reorder.liftOf(item.key)
                Row(
                    reorderableItem(reorder, item.key, handleWidth = 56.dp)
                        .fillMaxWidth()
                        .height(rowHeight)
                        .lifted(lift, ink, paperColor())
                        .padding(start = 12.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = true, onCheckedChange = { onToggle(item.key) }, modifier = Modifier.described(item.label))
                    item.icon(28.dp)
                    Text(
                        item.label, color = ink, fontSize = 17.sp, fontWeight = FontWeight.Light, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 16.dp),
                    )
                    Box(Modifier.width(48.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        Text("≡", color = ink.copy(alpha = 0.6f), fontSize = 26.sp, modifier = Modifier.clearAndSetSemantics { contentDescription = "Déplacer ${item.label}" })
                    }
                }
            }
            extra()
            item { SectionTitle("Toutes les applis") }
            items(others, key = { "all:" + it.key }) { item ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(rowHeight)
                        .clickable { onToggle(item.key) }
                        .padding(start = 12.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = false, onCheckedChange = { onToggle(item.key) }, modifier = Modifier.described(item.label))
                    item.icon(28.dp)
                    Text(
                        item.label, color = ink, fontSize = 17.sp, fontWeight = FontWeight.Light, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 16.dp),
                    )
                }
            }
        }
    }
}

private fun LauncherViewModel.appPick(app: AppEntry) = PickItem(app.key, app.label) { AppIcon(app, iconStyle, it) }

private fun LauncherViewModel.folderPick(folder: Folder) = PickItem(folder.id, folder.name) { FolderIcon(this, folder, it) }

@Composable
private fun FavoritesEditor(vm: LauncherViewModel) {
    val ink = LocalInk.current
    PickerScreen(
        title = "Tes favoris",
        onTitleClick = null,
        selectedTitle = "Sélectionnés · appui long ou ≡ pour déplacer",
        selected = vm.favoriteItems.map { item ->
            when (item) {
                is AppItem -> vm.appPick(item.app)
                is FolderItem -> vm.folderPick(item.folder)
            }
        },
        onReorder = vm::reorderFavorites,
        onToggle = vm::toggleFavorite,
        others = vm.drawerApps.filter { it.key !in vm.favoriteKeys }.map { vm.appPick(it) },
        onDone = { vm.editingFavorites = false },
    ) {
        item { SectionTitle("Dossiers") }
        items(vm.folders.filter { it.id !in vm.favoriteKeys }, key = { "folder:" + it.id }) { folder ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clickable { vm.toggleFavorite(folder.id) }
                    .padding(start = 12.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = false, onCheckedChange = { vm.toggleFavorite(folder.id) }, modifier = Modifier.described(folder.name))
                FolderIcon(vm, folder, 28.dp)
                Text(folder.name, color = ink, fontSize = 17.sp, fontWeight = FontWeight.Light, modifier = Modifier.padding(start = 16.dp))
            }
        }
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clickable { vm.creatingFolder = emptyList() }
                    .padding(start = 26.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("+", color = ink, fontSize = 24.sp, fontWeight = FontWeight.Light)
                Text("Créer un dossier", color = ink, fontSize = 17.sp, fontWeight = FontWeight.Light, modifier = Modifier.padding(start = 30.dp))
            }
        }
    }
}

@Composable
private fun FolderEditor(vm: LauncherViewModel, id: String, onRename: () -> Unit) {
    val folder = vm.folder(id)
    PickerScreen(
        title = "Modifier ${folder.name}",
        onTitleClick = onRename,
        selectedTitle = "Dans le dossier · touche le titre pour le renommer",
        selected = vm.folderApps(folder).map { vm.appPick(it) },
        onReorder = { vm.reorderInFolder(id, it) },
        onToggle = { vm.toggleInFolder(id, it) },
        others = vm.drawerApps.filter { it.key !in folder.apps }.map { vm.appPick(it) },
        onDone = { vm.editingFolder = null },
    )
}

@Composable
private fun FolderMenu(vm: LauncherViewModel, id: String, onDone: () -> Unit, onRename: () -> Unit, onDelete: () -> Unit) {
    val folder = vm.folder(id)
    val onHome = id in vm.favoriteKeys
    MenuSheet(title = folder.name, icon = { FolderIcon(vm, folder, 28.dp) }) {
        MenuCard("Modifier ${folder.name}", icon = glyph { drawFolder(it) }, circled = true, trailing = null) {
            vm.openFolder = null; vm.editingFolder = id; onDone()
        }
        MenuCard("Renommer", icon = glyph { drawPencil(it) }, circled = true, trailing = null, onClick = onRename)
        MenuCard("Changer l'icône", icon = glyph { drawShapes(it) }, circled = true, trailing = null) {
            vm.openFolder = null; vm.pickingIconFor = id; onDone()
        }
        MenuCard(
            "Trouver dans la recherche",
            icon = glyph { drawMagnifier(it) },
            circled = true,
            trailing = { RowSwitch(checked = folder.inList, onCheckedChange = { vm.setFolderInList(id, it) }) },
        ) { vm.setFolderInList(id, !folder.inList) }
        MenuCard(if (onHome) "Retirer des favoris" else "Ajouter aux favoris", icon = glyph { drawStar(it) }, circled = true, trailing = null) {
            vm.toggleFavorite(id); onDone()
        }
        MenuCard("Modifier les favoris", icon = glyph { drawStar(it) }, circled = true, trailing = null) {
            vm.openFolder = null; vm.editingFavorites = true; onDone()
        }
        MenuCard("Supprimer", icon = glyph { drawTrash(it) }, circled = true, trailing = null, onClick = onDelete)
    }
}

@Composable
private fun CategorySheet(vm: LauncherViewModel, app: AppEntry, onDone: () -> Unit) {
    val isMusic = app.key in vm.musicKeys
    Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
        Text("Ajouter à une catégorie", fontSize = 22.sp, fontWeight = FontWeight.Light, modifier = Modifier.padding(start = 8.dp, bottom = 12.dp))
        MenuCard(
            "Applis de musique",
            if (isMusic) "Déjà dedans · visibles avec un casque ou une enceinte"
            else "Sur l'accueil quand un casque ou une enceinte est connecté",
            icon = glyph { drawHeadphones(it) },
        ) {
            if (!isMusic) vm.toggleMusic(app.key)
            vm.editingMusic = true
            onDone()
        }
        vm.folders.forEach { folder ->
            val apps = vm.folderApps(folder)
            val preview = apps.take(3).joinToString(", ") { it.label } + if (apps.size > 3) " +${apps.size - 3}" else ""
            MenuCard(folder.name, preview.ifEmpty { "Vide" }, icon = { FolderIcon(vm, folder, 24.dp) }) {
                vm.addToFolder(folder.id, app.key)
                vm.editingFolder = folder.id
                onDone()
            }
        }
        MenuCard("Créer un dossier", icon = glyph { drawFolder(it) }) {
            vm.creatingFolder = listOf(app.key)
            onDone()
        }
    }
}

private fun glyph(draw: DrawScope.(Color) -> Unit): @Composable () -> Unit = { Glyph(Modifier.size(22.dp), draw) }

@Composable
private fun MenuSheet(title: String, icon: (@Composable () -> Unit)?, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
        Row(Modifier.padding(start = 8.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            icon?.let {
                CompositionLocalProvider(LocalInk provides MaterialTheme.colorScheme.onSurface) { it() }
                Spacer(Modifier.width(16.dp))
            }
            Text(title, fontSize = 22.sp, fontWeight = FontWeight.Light)
        }
        content()
    }
}

@Composable
private fun MenuCard(
    title: String,
    subtitle: String? = null,
    icon: @Composable () -> Unit,
    circled: Boolean = false,
    trailing: (@Composable () -> Unit)? = { Text("›", fontSize = 22.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.clearAndSetSemantics { }) },
    extra: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)?,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CompositionLocalProvider(LocalInk provides MaterialTheme.colorScheme.onSurface) {
                Box(
                    Modifier.size(40.dp).then(if (circled) Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape) else Modifier),
                    contentAlignment = Alignment.Center,
                ) { icon() }
            }
            Column(Modifier.weight(1f).padding(start = 16.dp, end = 8.dp)) {
                Text(title, fontSize = 17.sp)
                subtitle?.let { Text(it, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 4, overflow = TextOverflow.Ellipsis) }
            }
            trailing?.let { CompositionLocalProvider(LocalRowTitle provides title, content = it) }
        }
        extra?.let {
            Spacer(Modifier.height(8.dp))
            Box(Modifier.padding(start = 56.dp)) { it() }
        }
    }
}

@Composable
private fun BackupSheet(vm: LauncherViewModel, onDone: () -> Unit) {
    val context = LocalContext.current
    var created by remember { mutableStateOf<Backup?>(null) }
    var pending by remember { mutableStateOf<PendingRestore?>(null) }
    var invalid by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val backup = vm.readBackup(uri)
            if (backup == null) invalid = true else pending = backup
        }
    }

    val backup = created
    if (backup != null) {
        MenuSheet(title = "Sauvegarde créée", icon = glyph { drawCheck(it) }) {
            Text(
                "Trouve ta sauvegarde dans ton dossier Téléchargements sous ${backup.name}.",
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 16.dp),
            )
            MenuCard(
                "Partager la sauvegarde",
                "Envoie-la sur un autre téléphone pour y restaurer ta configuration",
                icon = glyph { drawShare(it) },
                circled = true,
            ) {
                val send = Intent(Intent.ACTION_SEND)
                    .setType("application/json")
                    .putExtra(Intent.EXTRA_STREAM, backup.uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
        return
    }

    MenuSheet(title = "Sauvegarder & restaurer", icon = null) {
        Text(
            "Sauvegarde la configuration de ton écran d'accueil dans un fichier, et restaure-la sur n'importe quel téléphone.",
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 12.dp),
        )
        MenuCard(
            "Change de téléphone sans effort",
            "Applique ta configuration sur ton nouveau téléphone en quelques secondes.",
            icon = glyph { drawSwap(it) },
            circled = true,
            trailing = null,
            onClick = null,
        )
        MenuCard(
            "Conserve ta configuration",
            "Favoris, dossiers, noms, applis masquées, thèmes, pack d'icônes et réglages.",
            icon = glyph { drawGear(it) },
            circled = true,
            trailing = null,
            onClick = null,
        )
        MenuCard(
            "Non inclus",
            "Le fond d'écran et les autorisations (calendrier, contacts, notifications, données d'utilisation).",
            icon = glyph { drawCross(it) },
            circled = true,
            trailing = null,
            onClick = null,
        )
        Text(
            "Actions",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp, top = 16.dp, bottom = 6.dp),
        )
        MenuCard("Effectuer une sauvegarde", icon = glyph { drawFile(it) }, circled = true) { created = vm.createBackup() }
        MenuCard("Restaurer une sauvegarde", icon = glyph { drawUpload(it) }, circled = true) { picker.launch(arrayOf("*/*")) }
    }

    if (invalid) {
        AlertDialog(
            onDismissRequest = { invalid = false },
            title = { Text("Fichier non reconnu") },
            text = { Text("Ce fichier n'est pas une sauvegarde Yoo Launcher.") },
            confirmButton = { TextButton(onClick = { invalid = false }) { Text("OK") } },
        )
    }

    pending?.let { p ->
        val date = p.created.replace('T', ' ').take(16)
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("Restaurer la sauvegarde du $date ?") },
            text = {
                Text(
                    "Elle remplace ta configuration actuelle : ${p.favorites} favoris, ${p.folders} dossiers, " +
                        "${p.renamed} applis renommées, ${p.hidden} applis masquées."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.restore(p)
                    pending = null
                    Toast.makeText(context, "Configuration restaurée", Toast.LENGTH_SHORT).show()
                    onDone()
                }) { Text("Restaurer") }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("Annuler") } },
        )
    }
}

@Composable
fun TextDialog(title: String, initial: String, onConfirm: (String) -> Unit, onDone: () -> Unit) {
    var text by remember { mutableStateOf(TextFieldValue(initial, TextRange(0, initial.length))) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text(title) },
        text = { OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true, modifier = Modifier.focusRequester(focus)) },
        confirmButton = { TextButton(onClick = { onConfirm(text.text); onDone() }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDone) { Text("Annuler") } },
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        color = LocalInk.current.copy(alpha = 0.6f),
        fontSize = 14.sp,
        modifier = Modifier.padding(start = 28.dp, end = 28.dp, top = 16.dp, bottom = 6.dp),
    )
}

@Composable
private fun AppMenu(vm: LauncherViewModel, app: AppEntry, folderId: String?, onDone: () -> Unit, onRename: () -> Unit, onCategory: () -> Unit) {
    val isFavorite = app.key in vm.favoriteKeys
    val isHidden = app.key in vm.hidden
    var advanced by remember { mutableStateOf(false) }

    MenuSheet(title = app.label, icon = { AppIcon(app, vm.iconStyle, 28.dp) }) {
        if (folderId != null) {
            val folder = vm.folder(folderId)
            MenuCard("Modifier ${folder.name}", icon = glyph { drawFolder(it) }, circled = true, trailing = null) {
                vm.openFolder = null; vm.editingFolder = folderId; onDone()
            }
            MenuCard("Retirer de ${folder.name}", icon = glyph { drawFolder(it) }, circled = true, trailing = null) {
                vm.toggleInFolder(folderId, app.key); onDone()
            }
        }
        MenuCard(if (isFavorite) "Retirer des favoris" else "Ajouter aux favoris", icon = glyph { drawStar(it) }, circled = true, trailing = null) {
            vm.toggleFavorite(app.key); onDone()
        }
        if (vm.isSuggested(app)) {
            MenuCard("Ne plus suggérer", icon = glyph { drawCross(it) }, circled = true, trailing = null) { vm.stopSuggesting(app); onDone() }
        }
        MenuCard("Informations sur l'appli", icon = glyph { drawInfo(it) }, circled = true, trailing = null) { vm.openAppInfo(app); onDone() }
        MenuCard("Temps d'utilisation", icon = glyph { drawHourglass(it) }, circled = true, trailing = null) { vm.openUsage(app); onDone() }
        MenuCard("Ajouter à une catégorie", "Applis de musique ou dossier", icon = glyph { drawTag(it) }, circled = true, trailing = null, onClick = onCategory)
        MenuCard("Désinstaller", icon = glyph { drawTrash(it) }, circled = true, trailing = null) { vm.uninstall(app); onDone() }
        Spacer(Modifier.height(10.dp))
        MenuCard(
            "Paramètres avancés",
            icon = glyph { drawDots(it) },
            circled = true,
            trailing = {
                Text(
                    if (advanced) "⌃" else "⌄", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clearAndSetSemantics { contentDescription = if (advanced) "Replier" else "Déplier" },
                )
            },
        ) { advanced = !advanced }
        AnimatedVisibility(visible = advanced) {
            Column {
                MenuCard("Renommer", icon = glyph { drawPencil(it) }, circled = true, trailing = null, onClick = onRename)
                MenuCard(if (isHidden) "Ne plus masquer" else "Masquer l'appli", if (isHidden) null else "Elle reste trouvable par la recherche", icon = glyph { drawEyeOff(it) }, circled = true, trailing = null) {
                    vm.setHidden(app, !isHidden); onDone()
                }
            }
        }
    }
}

@Composable
private fun WidgetSheet(vm: LauncherViewModel, onDone: () -> Unit, onEditFavorites: () -> Unit, onSettings: () -> Unit, onEnableEvent: () -> Unit) {
    val context = LocalContext.current
    MenuSheet(title = "Widget", icon = null) {
        MenuCard(
            "Style de l'horloge",
            icon = glyph { drawClockFace(it) },
            trailing = null,
            extra = {
                ClockStylePicker(vm)
            },
        ) { }
        val eventOn = vm.showEvent && vm.hasCalendarPermission()
        MenuCard(
            "Calendrier",
            "Afficher le prochain événement",
            icon = glyph { drawCalendar(it) },
            trailing = { RowSwitch(checked = eventOn, onCheckedChange = { if (it) onEnableEvent() else vm.updateShowEvent(false) }) },
        ) { if (!eventOn) onEnableEvent() else vm.updateShowEvent(false) }
        MenuCard("Modifier le widget", icon = glyph { drawUpDown(it) }) { vm.startMovingWidget(); onDone() }
        if (vm.player) {
            MenuCard(
                "Afficher le lecteur multimédia",
                "Pendant la lecture de musique",
                icon = glyph { drawPlay(it) },
                trailing = { RowSwitch(checked = vm.showMedia, onCheckedChange = { vm.updateShowMedia(it) }) },
            ) { vm.updateShowMedia(!vm.showMedia) }
            if (vm.showMedia) {
                MenuCard(
                    "Place du lecteur",
                    "Par rapport à l'horloge",
                    icon = glyph { drawLayout(it) },
                    trailing = null,
                    extra = {
                        MediaPlacementPicker(vm)
                    },
                ) { }
                if (!vm.mediaAccess) {
                    MenuCard("Autoriser l'accès aux notifications", "Pour voir la musique en cours", icon = glyph { drawInfo(it) }) {
                        context.startActivity(notificationAccessIntent(context))
                    }
                }
            }
        }
        MenuCard(
            "Afficher le pourcentage de batterie",
            icon = glyph { drawBattery(it) },
            trailing = { RowSwitch(checked = vm.showBattery, onCheckedChange = { vm.updateShowBattery(it) }) },
        ) { vm.updateShowBattery(!vm.showBattery) }
        Spacer(Modifier.height(10.dp))
        MenuCard("Modifier les favoris", icon = glyph { drawStar(it) }, onClick = onEditFavorites)
        MenuCard("Réglages du launcher", icon = glyph { drawGear(it) }, onClick = onSettings)
    }
}

@Composable
private fun RenameDialog(vm: LauncherViewModel, app: AppEntry, onDone: () -> Unit) {
    var text by remember { mutableStateOf(app.label) }
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text("Renommer") },
        text = {
            OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true, placeholder = { Text(vm.originalLabel(app)) })
        },
        confirmButton = { TextButton(onClick = { vm.rename(app, text); onDone() }) { Text("OK") } },
        dismissButton = {
            if (app.label != vm.originalLabel(app)) TextButton(onClick = { vm.rename(app, ""); onDone() }) { Text("Nom d'origine") }
            TextButton(onClick = onDone) { Text("Annuler") }
        },
    )
}

@SuppressLint("WrongConstant")
fun expandNotifications(context: Context) {
    val statusBar = context.getSystemService("statusbar")
    Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel").invoke(statusBar)
}
