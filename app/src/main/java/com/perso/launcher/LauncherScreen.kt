package com.perso.launcher

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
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
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

val LocalInk = staticCompositionLocalOf { Color.White }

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
fun paperColor(): Color = if (LocalInk.current == Color.White) Color(0xFF111111) else Color(0xFFF7F7F7)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LauncherScreen(vm: LauncherViewModel) {
    val ink = if (vm.darkText) Color.Black else Color.White
    val view = LocalView.current
    LaunchedEffect(vm.darkText) {
        WindowCompat.getInsetsController((view.context as Activity).window, view).run {
            isAppearanceLightStatusBars = vm.darkText
            isAppearanceLightNavigationBars = vm.darkText
        }
    }
    val calendarPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshEvent() }
    LaunchedEffect(Unit) {
        if (vm.shouldAskCalendar()) {
            vm.markCalendarAsked()
            calendarPermission.launch(Manifest.permission.READ_CALENDAR)
        }
    }

    MaterialTheme(
        colorScheme = if (vm.darkText) {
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
        CompositionLocalProvider(LocalInk provides ink) {
            var menuFor by remember { mutableStateOf<Pair<AppEntry, String?>?>(null) }
            var folderMenuFor by remember { mutableStateOf<String?>(null) }
            var renaming by remember { mutableStateOf<AppEntry?>(null) }
            var renamingFolder by remember { mutableStateOf<String?>(null) }
            var deletingFolder by remember { mutableStateOf<String?>(null) }
            var settingsOpen by remember { mutableStateOf(false) }
            var categoryFor by remember { mutableStateOf<AppEntry?>(null) }

            BackHandler { }
            BackHandler(enabled = vm.drawerOpen) { vm.closeDrawer() }

            Box(Modifier.fillMaxSize()) {
                val homeAlpha by animateFloatAsState(
                    if (vm.drawerOpen || vm.editingFavorites || vm.editingFolder != null) 0f else 1f,
                    label = "home",
                )
                Box(Modifier.alpha(homeAlpha)) {
                    Home(
                        vm,
                        onAppMenu = { menuFor = it to null },
                        onFolderMenu = { folderMenuFor = it },
                        onSettings = { settingsOpen = true },
                    )
                }

                AnimatedVisibility(
                    visible = vm.drawerOpen,
                    enter = slideInVertically { it / 3 } + fadeIn(),
                    exit = slideOutVertically { it / 3 } + fadeOut(),
                ) {
                    Drawer(vm, onLongPress = { menuFor = it to null }, onFolderMenu = { folderMenuFor = it })
                }

                AnimatedVisibility(visible = vm.editingFavorites, enter = fadeIn(), exit = fadeOut()) {
                    FavoritesEditor(vm)
                }

                FolderPopup(vm, onAppMenu = { app, folderId -> menuFor = app to folderId }, onFolderMenu = { folderMenuFor = it })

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
                        selectedTitle = "Sur l'accueil quand un casque ou des enceintes sont connectés",
                        selected = vm.musicApps.map { vm.appPick(it) },
                        currentOrder = { vm.musicKeys },
                        onMove = vm::moveMusic,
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

            deletingFolder?.let { id ->
                AlertDialog(
                    onDismissRequest = { deletingFolder = null },
                    title = { Text("Supprimer « ${vm.folder(id).name} » ?") },
                    text = { Text("Les applis qu'il contient ne sont pas supprimées.") },
                    confirmButton = { TextButton(onClick = { vm.deleteFolder(id); deletingFolder = null }) { Text("Supprimer") } },
                    dismissButton = { TextButton(onClick = { deletingFolder = null }) { Text("Annuler") } },
                )
            }

            if (settingsOpen) {
                ModalBottomSheet(sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), onDismissRequest = { settingsOpen = false }) {
                    SettingsSheet(
                        vm,
                        onEditFavorites = { settingsOpen = false; vm.editingFavorites = true },
                        onEnableEvent = {
                            vm.updateShowEvent(true)
                            if (!vm.hasCalendarPermission()) calendarPermission.launch(Manifest.permission.READ_CALENDAR)
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun AppIcon(app: AppEntry, style: IconStyle, size: Dp) {
    if (style == IconStyle.NONE) return
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        val mono = app.packIcon ?: app.mono
        when {
            style == IconStyle.COLOR -> Image(app.icon, null, Modifier.size(size))
            mono != null -> Image(mono, null, Modifier.size(size), colorFilter = ColorFilter.tint(LocalInk.current))
            else -> Glyph(Modifier.size(size)) { drawRing(it) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ItemRow(
    label: String,
    showIcon: Boolean,
    big: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    icon: @Composable (Dp) -> Unit,
) {
    val ink = LocalInk.current
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (highlighted) ink.copy(alpha = 0.1f) else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .then(if (big) Modifier.height(56.dp).padding(start = 32.dp, end = 16.dp) else Modifier.padding(horizontal = 16.dp, vertical = 8.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showIcon) {
            icon(if (big) 24.dp else 26.dp)
            Spacer(Modifier.width(if (big) 32.dp else 20.dp))
        }
        Text(
            label,
            color = ink,
            fontSize = if (big) 17.sp else 16.sp,
            fontWeight = FontWeight.Light,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun AppRow(
    app: AppEntry,
    iconStyle: IconStyle,
    big: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
) = ItemRow(app.label, iconStyle != IconStyle.NONE, big, onClick, onLongClick, modifier, highlighted) { AppIcon(app, iconStyle, it) }

@Composable
fun FolderRow(vm: LauncherViewModel, folder: Folder, big: Boolean, onLongClick: () -> Unit) {
    var bounds by remember { mutableStateOf(Rect.Zero) }
    ItemRow(
        folder.name,
        vm.iconStyle != IconStyle.NONE,
        big,
        onClick = { vm.openFolder = OpenFolder(folder.id, bounds) },
        onLongClick = onLongClick,
        modifier = Modifier.onGloballyPositioned { bounds = it.boundsInRoot() },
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
                IconCell(selected = folder.icon == null, onClick = { vm.setFolderIcon(id, null) }) {
                    Glyph(Modifier.size(32.dp)) { drawFolder(it) }
                }
            }
            items(shown, key = { it }) { name ->
                val bitmap by produceState<ImageBitmap?>(null, name) {
                    value = withContext(Dispatchers.IO) { vm.loadPackDrawable(name) }
                }
                IconCell(selected = folder.icon == name, onClick = { vm.setFolderIcon(id, name) }) {
                    bitmap?.let { Image(it, name, Modifier.size(32.dp), colorFilter = ColorFilter.tint(ink)) }
                }
            }
        }
    }
}

@Composable
private fun IconCell(selected: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    val ink = LocalInk.current
    Box(
        Modifier
            .padding(4.dp)
            .size(64.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) ink.copy(alpha = 0.12f) else Color.Transparent)
            .clickable(onClick = onClick),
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

        Box(Modifier.fillMaxSize().onGloballyPositioned { areaOrigin = it.positionInRoot().y })

        AnimatedVisibility(
            visible = open != null,
            enter = fadeIn(tween(150)) + scaleIn(tween(150), initialScale = 0.85f, transformOrigin = TransformOrigin(0.2f, originY)),
            exit = fadeOut(tween(250)) + scaleOut(tween(250), targetScale = 0.9f, transformOrigin = TransformOrigin(0.2f, originY)),
            modifier = Modifier
                .offset { IntOffset((current.anchor.left + margin).roundToInt(), top.roundToInt()) }
                .width(with(density) { (current.anchor.width - 2 * margin).toDp() }),
        ) {
            Column(
                Modifier
                    .heightIn(max = with(density) { areaH.toDp() })
                    .onSizeChanged { cardH = it.height }
                    .shadow(8.dp, RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (ink == Color.White) Color(0xFF222222) else Color(0xFFEDEDED))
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
                    )
                }
            }
        }
    }
}

@Composable
private fun Drawer(vm: LauncherViewModel, onLongPress: (AppEntry) -> Unit, onFolderMenu: (String) -> Unit) {
    val keyboard = LocalSoftwareKeyboardController.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val focus = remember { FocusRequester() }
    val threshold = with(LocalDensity.current) { 90.dp.toPx() }
    var activeLetter by remember { mutableStateOf<String?>(null) }
    val ink = LocalInk.current

    val searching = vm.query.isNotBlank()
    val apps = if (searching) vm.searchResults else vm.drawerApps
    val firstIndex = remember(apps) {
        apps.withIndex().groupBy({ sectionOf(it.value.label) }, { it.index }).mapValues { it.value.first() }
    }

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
            .imePadding(),
    ) {
        BasicTextField(
            value = vm.query,
            onValueChange = { vm.query = it },
            singleLine = true,
            textStyle = TextStyle(color = ink, fontSize = 18.sp, fontFamily = Manrope),
            cursorBrush = SolidColor(ink),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { vm.searchResults.firstOrNull()?.let(vm::launch) }),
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

        Box(Modifier.weight(1f)) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = 24.dp, end = 28.dp),
                modifier = Modifier.fillMaxSize().nestedScroll(pullToClose),
            ) {
                items(apps, key = { it.key }) { app ->
                    AppRow(app, vm.iconStyle, big = false, onClick = { vm.launch(app) }, onLongClick = { onLongPress(app) })
                }
                val folders = vm.listedFolders.filter { !searching || normalize(it.folder.name).contains(normalize(vm.query.trim())) }
                if (folders.isNotEmpty()) {
                    item { SectionTitle("Dossiers") }
                    items(folders, key = { it.key }) { item ->
                        FolderRow(vm, item.folder, big = false, onLongClick = { onFolderMenu(item.folder.id) })
                    }
                }
            }

            if (!searching) {
                Scrubber(
                    letters = firstIndex.keys.sortedBy { if (it == "#") "~" else it },
                    active = activeLetter,
                    onLetter = { letter ->
                        activeLetter = letter
                        if (letter != null) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch { listState.scrollToItem(firstIndex.getValue(letter)) }
                        }
                    },
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }

            activeLetter?.let {
                Text(it, color = ink, fontSize = 72.sp, fontWeight = FontWeight.Light, modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}

@Composable
private fun Scrubber(letters: List<String>, active: String?, onLetter: (String?) -> Unit, modifier: Modifier) {
    var heightPx by remember { mutableIntStateOf(1) }
    val currentOnLetter by rememberUpdatedState(onLetter)
    val ink = LocalInk.current

    Column(
        modifier
            .width(32.dp)
            .fillMaxHeight()
            .padding(vertical = 8.dp)
            .onSizeChanged { heightPx = it.height }
            .pointerInput(letters) {
                awaitEachGesture {
                    var picked: String? = null
                    fun pick(y: Float) {
                        val letter = letters[(y / heightPx * letters.size).toInt().coerceIn(0, letters.lastIndex)]
                        if (letter != picked) {
                            picked = letter
                            currentOnLetter(letter)
                        }
                    }
                    val down = awaitFirstDown()
                    pick(down.position.y)
                    down.consume()
                    while (true) {
                        val change = awaitPointerEvent().changes.first()
                        if (!change.pressed) break
                        pick(change.position.y)
                        change.consume()
                    }
                    currentOnLetter(null)
                }
            },
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        letters.forEach {
            Text(
                it,
                color = if (it == active) ink else ink.copy(alpha = 0.45f),
                fontSize = 11.sp,
                fontWeight = if (it == active) FontWeight.Bold else FontWeight.Normal,
            )
        }
    }
}

private class PickItem(val key: String, val label: String, val icon: @Composable (Dp) -> Unit)

@Composable
private fun PickerScreen(
    title: String,
    onTitleClick: (() -> Unit)?,
    selectedTitle: String,
    selected: List<PickItem>,
    currentOrder: () -> List<String>,
    onMove: (String, Int) -> Unit,
    onToggle: (String) -> Unit,
    others: List<PickItem>,
    onDone: () -> Unit,
    alwaysShowSelectedTitle: Boolean = false,
    extra: LazyListScope.() -> Unit = {},
) {
    val ink = LocalInk.current
    val rowHeight = 56.dp
    val rowPx = with(LocalDensity.current) { rowHeight.toPx() }
    var dragKey by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }

    BackHandler(onBack = onDone)

    Column(
        Modifier
            .fillMaxSize()
            .background(paperColor())
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding()
            .navigationBarsPadding(),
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
        LazyColumn(Modifier.weight(1f)) {
            if (selected.isNotEmpty() || alwaysShowSelectedTitle) item { SectionTitle(selectedTitle) }
            items(selected, key = { "sel:" + it.key }) { item ->
                val dragging = item.key == dragKey
                Row(
                    Modifier
                        .zIndex(if (dragging) 1f else 0f)
                        .offset { IntOffset(0, if (dragging) dragOffset.roundToInt() else 0) }
                        .fillMaxWidth()
                        .height(rowHeight)
                        .background(if (dragging) ink.copy(alpha = 0.08f) else Color.Transparent)
                        .padding(start = 12.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = true, onCheckedChange = { onToggle(item.key) })
                    item.icon(28.dp)
                    Text(
                        item.label, color = ink, fontSize = 17.sp, fontWeight = FontWeight.Light, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 16.dp),
                    )
                    Text(
                        "≡",
                        color = ink.copy(alpha = 0.6f),
                        fontSize = 26.sp,
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .pointerInput(item.key) {
                                detectDragGestures(
                                    onDragStart = { dragKey = item.key; dragOffset = 0f },
                                    onDragEnd = { dragKey = null; dragOffset = 0f },
                                    onDragCancel = { dragKey = null; dragOffset = 0f },
                                ) { change, amount ->
                                    change.consume()
                                    dragOffset += amount.y
                                    val order = currentOrder()
                                    val index = order.indexOf(item.key)
                                    if (dragOffset > rowPx / 2 && index < order.lastIndex) {
                                        onMove(item.key, +1)
                                        dragOffset -= rowPx
                                    } else if (dragOffset < -rowPx / 2 && index > 0) {
                                        onMove(item.key, -1)
                                        dragOffset += rowPx
                                    }
                                }
                            },
                    )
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
                    Checkbox(checked = false, onCheckedChange = { onToggle(item.key) })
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
        selectedTitle = "Sélectionnés · fais glisser ≡ pour changer l'ordre",
        selected = vm.favoriteItems.map { item ->
            when (item) {
                is AppItem -> vm.appPick(item.app)
                is FolderItem -> vm.folderPick(item.folder)
            }
        },
        currentOrder = { vm.favoriteKeys },
        onMove = vm::moveFavorite,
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
                Checkbox(checked = false, onCheckedChange = { vm.toggleFavorite(folder.id) })
                Glyph(Modifier.size(28.dp)) { drawFolder(it) }
                Text(folder.name, color = ink, fontSize = 17.sp, fontWeight = FontWeight.Light, modifier = Modifier.padding(start = 16.dp))
            }
        }
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clickable { vm.editingFolder = vm.createFolder() }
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
        currentOrder = { vm.folder(id).apps },
        onMove = { key, delta -> vm.moveInFolder(id, key, delta) },
        onToggle = { vm.toggleInFolder(id, it) },
        others = vm.drawerApps.filter { it.key !in folder.apps }.map { vm.appPick(it) },
        onDone = { vm.editingFolder = null },
    )
}

@Composable
private fun FolderMenu(vm: LauncherViewModel, id: String, onDone: () -> Unit, onRename: () -> Unit, onDelete: () -> Unit) {
    val folder = vm.folder(id)
    val onHome = id in vm.favoriteKeys
    Column(Modifier.padding(bottom = 24.dp)) {
        Row(
            Modifier.clickable(onClick = onRename).padding(horizontal = 24.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompositionLocalProvider(LocalInk provides MaterialTheme.colorScheme.onSurface) {
                FolderIcon(vm, folder, 28.dp)
            }
            Text(folder.name, fontSize = 20.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 14.dp))
        }
        HorizontalDivider()
        MenuItem("Modifier ${folder.name}") { vm.openFolder = null; vm.editingFolder = id; onDone() }
        MenuItem("Renommer", onRename)
        MenuItem("Changer l'icône") { vm.openFolder = null; vm.pickingIconFor = id; onDone() }
        SwitchRow("Afficher dans la liste des applis", folder.inList) { vm.setFolderInList(id, it) }
        MenuItem(if (onHome) "Retirer des favoris" else "Ajouter aux favoris") { vm.toggleFavorite(id); onDone() }
        MenuItem("Modifier les favoris") { vm.openFolder = null; vm.editingFavorites = true; onDone() }
        MenuItem("Supprimer", onDelete)
    }
}

@Composable
private fun CategorySheet(vm: LauncherViewModel, app: AppEntry, onDone: () -> Unit) {
    val isMusic = app.key in vm.musicKeys
    val isHidden = app.key in vm.hidden
    Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
        Text("Ajouter à une catégorie", fontSize = 22.sp, fontWeight = FontWeight.Light, modifier = Modifier.padding(start = 8.dp, bottom = 12.dp))
        CategoryCard(
            "Applis de musique",
            if (isMusic) "Déjà dedans · visibles avec un casque ou une enceinte"
            else "Sur l'accueil quand un casque ou une enceinte est connecté",
            icon = { Glyph(Modifier.size(24.dp)) { drawHeadphones(it) } },
        ) {
            if (!isMusic) vm.toggleMusic(app.key)
            vm.editingMusic = true
            onDone()
        }
        CategoryCard(
            "Applications masquées",
            if (isHidden) "Déjà masquée · touche pour l'afficher à nouveau" else "Range ta liste d'applis pour retrouver plus vite les autres",
            icon = { Glyph(Modifier.size(24.dp)) { drawEyeOff(it) } },
        ) {
            vm.setHidden(app, !isHidden)
            onDone()
        }
        vm.folders.forEach { folder ->
            val apps = vm.folderApps(folder)
            val preview = apps.take(3).joinToString(", ") { it.label } + if (apps.size > 3) " +${apps.size - 3}" else ""
            CategoryCard(folder.name, preview.ifEmpty { "Vide" }, icon = { FolderIcon(vm, folder, 24.dp) }) {
                vm.addToFolder(folder.id, app.key)
                vm.editingFolder = folder.id
                onDone()
            }
        }
        CategoryCard("Créer un dossier pop-up", null, icon = { Glyph(Modifier.size(24.dp)) { drawFolder(it) } }) {
            vm.editingFolder = vm.createFolder(listOf(app.key))
            onDone()
        }
    }
}

@Composable
private fun CategoryCard(title: String, subtitle: String?, icon: @Composable () -> Unit, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f))
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalInk provides MaterialTheme.colorScheme.onSurface) { icon() }
        Column(Modifier.weight(1f).padding(start = 20.dp)) {
            Text(title, fontSize = 17.sp)
            subtitle?.let { Text(it, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis) }
        }
        Text("›", fontSize = 22.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun TextDialog(title: String, initial: String, onConfirm: (String) -> Unit, onDone: () -> Unit) {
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

    Column(Modifier.padding(bottom = 24.dp)) {
        Row(Modifier.padding(horizontal = 24.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            CompositionLocalProvider(LocalInk provides MaterialTheme.colorScheme.onSurface) {
                AppIcon(app, vm.iconStyle, 28.dp)
            }
            Text(app.label, fontSize = 20.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 14.dp))
        }
        HorizontalDivider()
        if (folderId != null) {
            val folder = vm.folder(folderId)
            MenuItem("Modifier ${folder.name}") { vm.openFolder = null; vm.editingFolder = folderId; onDone() }
            MenuItem("Retirer de ${folder.name}") { vm.toggleInFolder(folderId, app.key); onDone() }
        }
        MenuItem(if (isFavorite) "Retirer des favoris" else "Ajouter aux favoris") { vm.toggleFavorite(app.key); onDone() }
        MenuItem("Ajouter à une catégorie", onCategory)
        MenuItem("Renommer", onRename)
        MenuItem(if (isHidden) "Ne plus masquer" else "Masquer des lettres") { vm.setHidden(app, !isHidden); onDone() }
        MenuItem("Infos de l'appli") { vm.openAppInfo(app); onDone() }
        MenuItem("Désinstaller") { vm.uninstall(app); onDone() }
    }
}

@Composable
private fun MenuItem(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        Text(label, fontSize = 17.sp, modifier = Modifier.fillMaxWidth())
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
        dismissButton = { TextButton(onClick = { vm.rename(app, ""); onDone() }) { Text("Nom d'origine") } },
    )
}

@Composable
private fun SettingsSheet(vm: LauncherViewModel, onEditFavorites: () -> Unit, onEnableEvent: () -> Unit) {
    val context = LocalContext.current
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        Text("Réglages", fontSize = 22.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))

        SettingLabel("Style de l'horloge")
        Row(Modifier.padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ClockStyle.entries.forEach { style ->
                FilterChip(selected = vm.clockStyle == style, onClick = { vm.updateClockStyle(style) }, label = { Text(style.label) })
            }
        }

        SettingLabel("Icônes")
        Row(Modifier.padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconStyle.entries.forEach { style ->
                FilterChip(selected = vm.iconStyle == style, onClick = { vm.updateIconStyle(style) }, label = { Text(style.label) })
            }
        }

        SettingLabel("Pack d'icônes (style au trait)")
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(selected = vm.iconPack == null, onClick = { vm.updateIconPack(null) }, label = { Text("Icônes Android") })
            vm.iconPacks.forEach { pack ->
                FilterChip(
                    selected = vm.iconPack == pack.packageName,
                    onClick = { vm.updateIconPack(pack.packageName) },
                    label = { Text(pack.label) },
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        SwitchRow("Prochain événement de l'agenda", vm.showEvent && vm.hasCalendarPermission()) { on ->
            if (on) onEnableEvent() else vm.updateShowEvent(false)
        }
        SwitchRow("Musique en cours", vm.showMedia) { vm.updateShowMedia(it) }
        if (vm.showMedia && !vm.mediaAccess) {
            MenuItem("Autoriser l'accès aux notifications (pour la musique)") { context.startActivity(notificationAccessIntent(context)) }
        }
        SwitchRow("Batterie", vm.showBattery) { vm.updateShowBattery(it) }

        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        MenuItem("Modifier les favoris", onEditFavorites)
        MenuItem("Applis de musique (casque ou enceintes)") { onEditFavorites(); vm.editingFavorites = false; vm.editingMusic = true }
        MenuItem("Changer le fond d'écran") {
            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        MenuItem("Choisir l'écran d'accueil par défaut") {
            context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }

        if (vm.hiddenApps.isNotEmpty()) {
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SettingLabel("Applis masquées")
            vm.hiddenApps.forEach { app ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(app.label, fontSize = 17.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { vm.setHidden(app, false) }) { Text("Afficher") }
                }
            }
        }
    }
}

@Composable
private fun SettingLabel(text: String) {
    Text(
        text,
        fontSize = 14.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 4.dp),
    )
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(start = 20.dp, end = 24.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 17.sp, modifier = Modifier.weight(1f).padding(end = 12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@SuppressLint("WrongConstant")
fun expandNotifications(context: Context) {
    val statusBar = context.getSystemService("statusbar")
    Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel").invoke(statusBar)
}
