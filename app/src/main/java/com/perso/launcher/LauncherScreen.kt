package com.perso.launcher

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.provider.Settings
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.foundation.layout.ColumnScope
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
            var widgetMenuOpen by remember { mutableStateOf(false) }
            var backupOpen by remember { mutableStateOf(false) }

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
                        onWidgetMenu = { widgetMenuOpen = true },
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

            if (settingsOpen) {
                ModalBottomSheet(sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), onDismissRequest = { settingsOpen = false }) {
                    SettingsSheet(
                        vm,
                        onEditFavorites = { settingsOpen = false; vm.editingFavorites = true },
                        onEnableEvent = {
                            vm.updateShowEvent(true)
                            if (!vm.hasCalendarPermission()) calendarPermission.launch(Manifest.permission.READ_CALENDAR)
                        },
                        onBackup = { settingsOpen = false; backupOpen = true },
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
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        val mono = app.packIcon ?: app.mono
        when {
            style == IconStyle.COLOR -> Image(app.icon, null, Modifier.size(size))
            mono != null -> Image(mono, null, Modifier.size(size), colorFilter = ColorFilter.tint(LocalInk.current))
            else -> Image(app.icon, null, Modifier.size(size), colorFilter = Grayscale)
        }
    }
}

private val Grayscale = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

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
    val focus = remember { FocusRequester() }
    val threshold = with(LocalDensity.current) { 90.dp.toPx() }
    val ink = LocalInk.current
    val searching = vm.query.isNotBlank()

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
            }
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
    MenuSheet(title = folder.name, icon = { FolderIcon(vm, folder, 28.dp) }) {
        MenuCard("Modifier ${folder.name}", icon = glyph { drawFolder(it) }, circled = true, trailing = null) {
            vm.openFolder = null; vm.editingFolder = id; onDone()
        }
        MenuCard("Renommer", icon = glyph { drawPencil(it) }, circled = true, trailing = null, onClick = onRename)
        MenuCard("Changer l'icône", icon = glyph { drawShapes(it) }, circled = true, trailing = null) {
            vm.openFolder = null; vm.pickingIconFor = id; onDone()
        }
        MenuCard(
            "Afficher dans la liste des applis",
            icon = glyph { drawEyeOff(it) },
            circled = true,
            trailing = { Switch(checked = folder.inList, onCheckedChange = { vm.setFolderInList(id, it) }) },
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
    val isHidden = app.key in vm.hidden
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
        MenuCard(
            "Applications masquées",
            if (isHidden) "Déjà masquée · touche pour l'afficher à nouveau" else "Range ta liste d'applis pour retrouver plus vite les autres",
            icon = glyph { drawEyeOff(it) },
        ) {
            vm.setHidden(app, !isHidden)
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
        MenuCard("Créer un dossier pop-up", icon = glyph { drawFolder(it) }) {
            vm.editingFolder = vm.createFolder(listOf(app.key))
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
    trailing: (@Composable () -> Unit)? = { Text("›", fontSize = 22.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) },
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
            trailing?.invoke()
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
            "Favoris, dossiers, noms, applis masquées, pack d'icônes et réglages.",
            icon = glyph { drawGear(it) },
            circled = true,
            trailing = null,
            onClick = null,
        )
        MenuCard(
            "Non inclus",
            "Le fond d'écran et les autorisations (agenda, musique en cours).",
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
        MenuCard("Restaurer une sauvegarde", icon = glyph { drawReset(it) }, circled = true) { picker.launch(arrayOf("*/*")) }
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
        MenuCard("Ajouter à une catégorie", icon = glyph { drawShapes(it) }, circled = true, trailing = null, onClick = onCategory)
        MenuCard("Désinstaller", icon = glyph { drawTrash(it) }, circled = true, trailing = null) { vm.uninstall(app); onDone() }
        Spacer(Modifier.height(10.dp))
        MenuCard(
            "Paramètres avancés",
            icon = glyph { drawDots(it) },
            circled = true,
            trailing = { Text(if (advanced) "⌃" else "⌄", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) },
        ) { advanced = !advanced }
        AnimatedVisibility(visible = advanced) {
            Column {
                MenuCard("Renommer", icon = glyph { drawPencil(it) }, circled = true, trailing = null, onClick = onRename)
                MenuCard(if (isHidden) "Ne plus masquer" else "Masquer des lettres", icon = glyph { drawEyeOff(it) }, circled = true, trailing = null) {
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
            trailing = { Switch(checked = eventOn, onCheckedChange = { if (it) onEnableEvent() else vm.updateShowEvent(false) }) },
        ) { if (!eventOn) onEnableEvent() else vm.updateShowEvent(false) }
        MenuCard("Déplacer le widget", icon = glyph { drawUpDown(it) }) { vm.startMovingWidget(); onDone() }
        MenuCard(
            "Afficher le lecteur multimédia",
            "Pendant la lecture de musique",
            icon = glyph { drawPlay(it) },
            trailing = { Switch(checked = vm.showMedia, onCheckedChange = { vm.updateShowMedia(it) }) },
        ) { vm.updateShowMedia(!vm.showMedia) }
        if (vm.showMedia) {
            MenuCard(
                "Place du lecteur",
                "Par rapport à l'horloge",
                icon = glyph { drawShapes(it) },
                trailing = null,
                extra = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MediaPlacement.entries.forEach { p ->
                            FilterChip(selected = vm.mediaPlacement == p, onClick = { vm.updateMediaPlacement(p) }, label = { Text(p.label) })
                        }
                    }
                },
            ) { }
            if (!vm.mediaAccess) {
                MenuCard("Autoriser l'accès aux notifications", "Pour voir la musique en cours", icon = glyph { drawInfo(it) }) {
                    context.startActivity(notificationAccessIntent(context))
                }
            }
        }
        MenuCard(
            "Afficher le pourcentage de batterie",
            icon = glyph { drawBattery(it) },
            trailing = { Switch(checked = vm.showBattery, onCheckedChange = { vm.updateShowBattery(it) }) },
        ) { vm.updateShowBattery(!vm.showBattery) }
        Spacer(Modifier.height(10.dp))
        MenuCard("Modifier les favoris", icon = glyph { drawStar(it) }, onClick = onEditFavorites)
        MenuCard("Réglages du launcher", icon = glyph { drawGear(it) }, onClick = onSettings)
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
private fun SettingsSheet(vm: LauncherViewModel, onEditFavorites: () -> Unit, onEnableEvent: () -> Unit, onBackup: () -> Unit) {
    val context = LocalContext.current
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        Text("Réglages", fontSize = 22.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))

        SettingLabel("Style de l'horloge")
        ClockStylePicker(vm, Modifier.padding(horizontal = 24.dp))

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
        SwitchRow("Suggérer des applis souvent utilisées", vm.suggestUsed) { vm.updateSuggestUsed(it) }
        SwitchRow("Trier chaque lettre par utilisation", vm.sortByUsage) { vm.updateSortByUsage(it) }
        if ((vm.suggestUsed || vm.sortByUsage) && !vm.usageAccess) {
            MenuItem("Autoriser l'accès aux données d'utilisation") { context.startActivity(vm.usageAccessIntent()) }
        }

        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        MenuItem("Modifier les favoris", onEditFavorites)
        MenuItem("Applis de musique (casque ou enceintes)") { onEditFavorites(); vm.editingFavorites = false; vm.editingMusic = true }
        MenuItem("Changer le fond d'écran") {
            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        MenuItem("Sauvegarder & restaurer", onBackup)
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

@Composable
fun ClockStylePicker(vm: LauncherViewModel, modifier: Modifier = Modifier) {
    Row(modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ClockStyle.entries.forEach { style ->
            val family = remember(style) {
                when (style) {
                    ClockStyle.RELIEF -> BebasNeue
                    ClockStyle.BOLD -> BigShoulders
                    ClockStyle.THIN -> null
                    else -> FontFamily(Font(style.font!!))
                }
            }
            FilterChip(
                selected = vm.clockStyle == style,
                onClick = { vm.updateClockStyle(style) },
                label = {
                    Text(
                        style.label,
                        fontFamily = family,
                        fontWeight = when (style) {
                            ClockStyle.THIN -> FontWeight.ExtraLight
                            ClockStyle.BOLD -> FontWeight.Black
                            else -> null
                        },
                        fontSize = 18.sp,
                    )
                },
            )
        }
    }
}
