package com.perso.launcher

import android.Manifest
import android.app.Application
import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.ContentUris
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.os.UserManager
import android.provider.CalendarContract
import android.util.Xml
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.app.NotificationManagerCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.scale
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.text.Collator
import java.text.Normalizer
import java.util.Calendar
import java.util.UUID

const val FOLDER_PREFIX = "folder:"

private val EXTERNAL_AUDIO_OUTPUTS = setOf(
    AudioDeviceInfo.TYPE_WIRED_HEADSET,
    AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
    AudioDeviceInfo.TYPE_BLE_HEADSET,
    AudioDeviceInfo.TYPE_BLE_SPEAKER,
    AudioDeviceInfo.TYPE_USB_HEADSET,
)

data class AppEntry(
    val key: String,
    val label: String,
    val component: ComponentName,
    val user: UserHandle,
    val icon: ImageBitmap,
    val mono: ImageBitmap?,
    val packIcon: ImageBitmap?,
    val installed: Long,
)

sealed interface HomeItem { val key: String }

data class AppItem(val app: AppEntry) : HomeItem { override val key get() = app.key }

data class FolderItem(val folder: Folder, val apps: List<AppEntry>) : HomeItem { override val key get() = folder.id }

data class OpenFolder(val id: String, val anchor: Rect)

data class IconPack(val packageName: String, val label: String)

data class MediaInfo(val title: String, val artist: String, val art: ImageBitmap?, val playing: Boolean)

data class EventInfo(val id: Long, val title: String, val begin: Long, val end: Long, val allDay: Boolean, val more: Int)

fun normalize(s: String): String =
    Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()

fun sectionOf(label: String): String {
    val c = normalize(label).firstOrNull()?.uppercaseChar() ?: return "#"
    return if (c in 'A'..'Z') c.toString() else "#"
}

class LauncherViewModel(app: Application) : AndroidViewModel(app) {
    private val launcherApps = app.getSystemService(LauncherApps::class.java)
    private val userManager = app.getSystemService(UserManager::class.java)
    private val sessionManager = app.getSystemService(MediaSessionManager::class.java)
    private val wallpaperManager = WallpaperManager.getInstance(app)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val listenerComponent = ComponentName(app, MediaListener::class.java)
    private val prefs = Prefs(app)
    private val iconPx = (48 * app.resources.displayMetrics.density).toInt()
    private val collator = Collator.getInstance().apply { strength = Collator.PRIMARY }

    var allApps by mutableStateOf<List<AppEntry>>(emptyList()); private set
    var favoriteKeys by mutableStateOf(prefs.favorites); private set
    var folders by mutableStateOf(prefs.folders); private set
    var openFolder by mutableStateOf<OpenFolder?>(null)
    var editingFolder by mutableStateOf<String?>(null)
    var hidden by mutableStateOf(prefs.hidden); private set
    var labels by mutableStateOf(prefs.labels); private set
    var iconStyle by mutableStateOf(prefs.iconStyle); private set
    var iconPacks by mutableStateOf<List<IconPack>>(emptyList()); private set
    var iconPack by mutableStateOf(prefs.iconPack); private set
    var clockStyle by mutableStateOf(prefs.clockStyle); private set
    var showEvent by mutableStateOf(prefs.showEvent); private set
    var showMedia by mutableStateOf(prefs.showMedia); private set
    var showBattery by mutableStateOf(prefs.showBattery); private set
    var darkText by mutableStateOf(prefersDarkText(wallpaperManager.getWallpaperColors(WallpaperManager.FLAG_SYSTEM))); private set

    var drawerOpen by mutableStateOf(false); private set
    var drawerFocusSearch by mutableStateOf(false); private set
    var editingFavorites by mutableStateOf(false)
    var pinnedLetter by mutableStateOf<String?>(null)
    var query by mutableStateOf("")

    var media by mutableStateOf<MediaInfo?>(null); private set
    var mediaAccess by mutableStateOf(false); private set
    var event by mutableStateOf<EventInfo?>(null); private set

    private val named by derivedStateOf {
        allApps.map { a -> labels[a.key]?.let { a.copy(label = it) } ?: a }
            .sortedWith { x, y -> collator.compare(x.label, y.label) }
    }

    val drawerApps by derivedStateOf { named.filter { it.key !in hidden } }

    val recentApps by derivedStateOf { drawerApps.sortedByDescending { it.installed }.take(3) }

    val hiddenApps by derivedStateOf { named.filter { it.key in hidden } }

    val sections by derivedStateOf {
        drawerApps.groupBy { sectionOf(it.label) }.toSortedMap(compareBy { if (it == "#") "" else it })
    }

    private val byKey by derivedStateOf { named.associateBy { it.key } }

    fun folderApps(folder: Folder): List<AppEntry> = folder.apps.mapNotNull { byKey[it] }

    fun folder(id: String): Folder = folders.first { it.id == id }

    val favoriteItems by derivedStateOf {
        favoriteKeys.mapNotNull { key ->
            if (key.startsWith(FOLDER_PREFIX)) {
                folders.firstOrNull { it.id == key }?.let { FolderItem(it, folderApps(it)) }
            } else {
                byKey[key]?.let(::AppItem)
            }
        }
    }

    val listedFolders by derivedStateOf { folders.filter { it.inList }.map { FolderItem(it, folderApps(it)) } }

    val searchResults by derivedStateOf {
        val q = normalize(query.trim())
        named.filter { normalize(it.label).contains(q) }
            .sortedBy { if (normalize(it.label).startsWith(q)) 0 else 1 }
    }

    private val appsCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = reload()
        override fun onPackageAdded(packageName: String, user: UserHandle) = reload()
        override fun onPackageChanged(packageName: String, user: UserHandle) = reload()
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = reload()
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = reload()
    }

    private val wallpaperListener = WallpaperManager.OnColorsChangedListener { colors, which ->
        if (which and WallpaperManager.FLAG_SYSTEM != 0) darkText = prefersDarkText(colors)
    }

    private var controller: MediaController? = null
    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = updateMedia()
        override fun onPlaybackStateChanged(state: PlaybackState?) = pickController(sessionManager.getActiveSessions(listenerComponent))
        override fun onSessionDestroyed() = pickController(sessionManager.getActiveSessions(listenerComponent))
    }
    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { pickController(it.orEmpty()) }

    private val audioManager = app.getSystemService(AudioManager::class.java)
    private val audioCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) = refreshAudioOutputs()
        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) = refreshAudioOutputs()
    }

    init {
        launcherApps.registerCallback(appsCallback, mainHandler)
        wallpaperManager.addOnColorsChangedListener(wallpaperListener, mainHandler)
        audioManager.registerAudioDeviceCallback(audioCallback, mainHandler)
        reload()
    }

    override fun onCleared() {
        launcherApps.unregisterCallback(appsCallback)
        wallpaperManager.removeOnColorsChangedListener(wallpaperListener)
        audioManager.unregisterAudioDeviceCallback(audioCallback)
        if (mediaAccess) sessionManager.removeOnActiveSessionsChangedListener(sessionsListener)
        controller?.unregisterCallback(controllerCallback)
    }

    fun onResume() {
        refreshMediaAccess()
        refreshEvent()
    }

    private fun prefersDarkText(colors: WallpaperColors?): Boolean =
        colors != null && colors.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT != 0

    fun reload() {
        viewModelScope.launch {
            val packs = withContext(Dispatchers.Default) { findIconPacks() }
            iconPacks = packs
            if (allApps.isEmpty()) allApps = withContext(Dispatchers.Default) { loadApps(null) }
            allApps = withContext(Dispatchers.Default) { loadApps(iconPack?.takeIf { p -> packs.any { it.packageName == p } }) }
        }
    }

    private fun findIconPacks(): List<IconPack> {
        val pm = getApplication<Application>().packageManager
        return listOf("org.adw.launcher.THEMES", "com.novalauncher.THEME")
            .flatMap { pm.queryIntentActivities(Intent(it), 0) }
            .distinctBy { it.activityInfo.packageName }
            .map { IconPack(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
            .sortedBy { it.label }
    }

    private fun loadPackIcons(pack: String, components: Set<String>): Map<String, ImageBitmap> {
        val res = getApplication<Application>().packageManager.getResourcesForApplication(pack)
        val xmlId = res.getIdentifier("appfilter", "xml", pack)
        val parser: XmlPullParser = if (xmlId != 0) {
            res.getXml(xmlId)
        } else {
            Xml.newPullParser().apply { setInput(res.assets.open("appfilter.xml"), "UTF-8") }
        }
        val names = HashMap<String, String>()
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG && parser.name == "item") {
                val component = parser.getAttributeValue(null, "component")
                val drawable = parser.getAttributeValue(null, "drawable")
                if (component in components && drawable != null) names.putIfAbsent(component, drawable)
            }
        }
        return names.mapNotNull { (component, drawable) ->
            val id = res.getIdentifier(drawable, "drawable", pack)
            if (id == 0) null else component to res.getDrawable(id, null).toBitmap(iconPx, iconPx).asImageBitmap()
        }.toMap()
    }

    private fun loadApps(pack: String?): List<AppEntry> {
        val self = getApplication<Application>().packageName
        val activities = launcherApps.profiles
            .flatMap { launcherApps.getActivityList(null, it) }
            .filter { it.componentName.packageName != self }
        val packIcons = pack?.let { p -> loadPackIcons(p, activities.map { "ComponentInfo{${it.componentName.flattenToString()}}" }.toSet()) }.orEmpty()
        return activities
            .map { info ->
                AppEntry(
                    key = info.componentName.flattenToShortString() + "|" + userManager.getSerialNumberForUser(info.user),
                    label = info.label.toString(),
                    component = info.componentName,
                    user = info.user,
                    icon = info.getBadgedIcon(0).toBitmap(iconPx, iconPx).asImageBitmap(),
                    mono = (info.getIcon(0) as? AdaptiveIconDrawable)?.monochrome?.takeIf { pack == null }?.let { layer ->
                        val bitmap = Bitmap.createBitmap(iconPx, iconPx, Bitmap.Config.ARGB_8888)
                        val inset = iconPx / 4
                        layer.setBounds(-inset, -inset, iconPx + inset, iconPx + inset)
                        layer.draw(Canvas(bitmap))
                        bitmap.asImageBitmap()
                    },
                    packIcon = packIcons["ComponentInfo{${info.componentName.flattenToString()}}"],
                    installed = info.firstInstallTime,
                )
            }
    }

    fun openDrawer(focusSearch: Boolean) {
        pinnedLetter = null
        drawerFocusSearch = focusSearch
        drawerOpen = true
    }

    fun closeDrawer() {
        drawerOpen = false
        query = ""
    }

    fun goHome() {
        closeDrawer()
        openFolder = null
        editingFolder = null
        pickingIconFor = null
        editingMusic = false
        editingFavorites = false
        pinnedLetter = null
    }

    fun launch(app: AppEntry) {
        launcherApps.startMainActivity(app.component, app.user, null, null)
    }

    fun openAppInfo(app: AppEntry) {
        launcherApps.startAppDetailsActivity(app.component, app.user, null, null)
    }

    fun uninstall(app: AppEntry) {
        val intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.component.packageName}"))
            .putExtra(Intent.EXTRA_USER, app.user)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        getApplication<Application>().startActivity(intent)
    }

    fun toggleFavorite(key: String) {
        if (key in favoriteKeys && openFolder?.id == key) openFolder = null
        favoriteKeys = if (key in favoriteKeys) favoriteKeys - key else favoriteKeys + key
        prefs.favorites = favoriteKeys
    }

    private fun updateFolder(id: String, change: (Folder) -> Folder) {
        folders = folders.map { if (it.id == id) change(it) else it }
        prefs.folders = folders
    }

    fun createFolder(apps: List<String> = emptyList()): String {
        val folder = Folder(FOLDER_PREFIX + UUID.randomUUID(), "Dossier", apps, false)
        folders = folders + folder
        prefs.folders = folders
        toggleFavorite(folder.id)
        return folder.id
    }

    fun renameFolder(id: String, name: String) {
        val clean = name.replace(Regex("[\\t\\n]"), " ").trim()
        if (clean.isNotEmpty()) updateFolder(id) { it.copy(name = clean) }
    }

    fun deleteFolder(id: String) {
        if (openFolder?.id == id) openFolder = null
        folders = folders.filter { it.id != id }
        prefs.folders = folders
        favoriteKeys = favoriteKeys - id
        prefs.favorites = favoriteKeys
    }

    fun toggleInFolder(id: String, appKey: String) =
        updateFolder(id) { f -> f.copy(apps = if (appKey in f.apps) f.apps - appKey else f.apps + appKey) }

    fun moveInFolder(id: String, appKey: String, delta: Int) = updateFolder(id) { f ->
        val list = f.apps.toMutableList()
        val i = list.indexOf(appKey)
        list.add((i + delta).coerceIn(0, list.lastIndex), list.removeAt(i))
        f.copy(apps = list)
    }

    fun setFolderInList(id: String, v: Boolean) = updateFolder(id) { it.copy(inList = v) }

    fun setFolderIcon(id: String, icon: String?) = updateFolder(id) { it.copy(icon = icon) }

    var pickingIconFor by mutableStateOf<String?>(null)

    var musicKeys by mutableStateOf(prefs.musicApps); private set
    var editingMusic by mutableStateOf(false)
    var audioOutputConnected by mutableStateOf(false); private set

    val musicApps by derivedStateOf { musicKeys.mapNotNull { byKey[it] } }

    fun toggleMusic(key: String) {
        musicKeys = if (key in musicKeys) musicKeys - key else musicKeys + key
        prefs.musicApps = musicKeys
    }

    fun moveMusic(key: String, delta: Int) {
        val list = musicKeys.toMutableList()
        val i = list.indexOf(key)
        list.add((i + delta).coerceIn(0, list.lastIndex), list.removeAt(i))
        musicKeys = list
        prefs.musicApps = list
    }

    fun addToFolder(id: String, appKey: String) = updateFolder(id) { f -> if (appKey in f.apps) f else f.copy(apps = f.apps + appKey) }


    private fun refreshAudioOutputs() {
        audioOutputConnected = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.type in EXTERNAL_AUDIO_OUTPUTS }
    }

    private val packIconCache = java.util.concurrent.ConcurrentHashMap<String, ImageBitmap>()
    private var packNamesCache: Pair<String, List<String>>? = null

    fun activePack(): String? = iconPack?.takeIf { p -> iconPacks.any { it.packageName == p } }

    fun loadPackDrawable(name: String): ImageBitmap? {
        val pack = activePack() ?: return null
        return packIconCache.getOrPut("$pack/$name") {
            val res = getApplication<Application>().packageManager.getResourcesForApplication(pack)
            val id = res.getIdentifier(name, "drawable", pack)
            if (id == 0) return null
            res.getDrawable(id, null).toBitmap(iconPx, iconPx).asImageBitmap()
        }
    }

    fun packDrawableNames(): List<String> {
        val pack = activePack() ?: return emptyList()
        packNamesCache?.let { if (it.first == pack) return it.second }
        val res = getApplication<Application>().packageManager.getResourcesForApplication(pack)
        val xmlId = res.getIdentifier("drawable", "xml", pack)
        val parser: XmlPullParser = if (xmlId != 0) {
            res.getXml(xmlId)
        } else {
            Xml.newPullParser().apply { setInput(res.assets.open("drawable.xml"), "UTF-8") }
        }
        val folders = ArrayList<String>()
        val others = LinkedHashSet<String>()
        var category = ""
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType != XmlPullParser.START_TAG) continue
            when (parser.name) {
                "category" -> category = parser.getAttributeValue(null, "title").orEmpty()
                "item" -> parser.getAttributeValue(null, "drawable")?.let {
                    if (category.equals("Folders", ignoreCase = true) || it.startsWith("folder")) folders += it else others += it
                }
            }
        }
        val names = (folders + others.sorted()).distinct()
        packNamesCache = pack to names
        return names
    }

    fun moveFavorite(key: String, delta: Int) {
        val list = favoriteKeys.toMutableList()
        val i = list.indexOf(key)
        val j = (i + delta).coerceIn(0, list.lastIndex)
        list.add(j, list.removeAt(i))
        favoriteKeys = list
        prefs.favorites = list
    }


    fun setHidden(app: AppEntry, hide: Boolean) {
        hidden = if (hide) hidden + app.key else hidden - app.key
        prefs.hidden = hidden
    }

    fun rename(app: AppEntry, newLabel: String) {
        val clean = newLabel.replace(Regex("[\\t\\n]"), " ").trim()
        labels = if (clean.isEmpty()) labels - app.key else labels + (app.key to clean)
        prefs.labels = labels
    }

    fun originalLabel(app: AppEntry): String = allApps.first { it.key == app.key }.label

    fun updateIconStyle(v: IconStyle) { iconStyle = v; prefs.iconStyle = v }
    fun updateIconPack(v: String?) {
        iconPack = v
        prefs.iconPack = v
        reload()
    }

    fun updateClockStyle(v: ClockStyle) { clockStyle = v; prefs.clockStyle = v }
    fun updateShowEvent(v: Boolean) { showEvent = v; prefs.showEvent = v; refreshEvent() }
    fun updateShowMedia(v: Boolean) { showMedia = v; prefs.showMedia = v }
    fun updateShowBattery(v: Boolean) { showBattery = v; prefs.showBattery = v }

    fun shouldAskCalendar(): Boolean = showEvent && !hasCalendarPermission() && !prefs.calendarAsked

    fun markCalendarAsked() { prefs.calendarAsked = true }

    fun hasCalendarPermission(): Boolean =
        getApplication<Application>().checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun refreshEvent() {
        if (!showEvent || !hasCalendarPermission()) {
            event = null
            return
        }
        viewModelScope.launch {
            event = withContext(Dispatchers.IO) { loadEvent() }
        }
    }

    private fun loadEvent(): EventInfo? {
        val now = System.currentTimeMillis()
        val endOfDay = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
            .appendPath(now.toString()).appendPath(endOfDay.toString()).build()
        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
        )
        val selection = "${CalendarContract.Instances.VISIBLE} = 1 AND " +
            "${CalendarContract.Instances.SELF_ATTENDEE_STATUS} != ${CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED}"
        val events = getApplication<Application>().contentResolver
            .query(uri, projection, selection, null, "${CalendarContract.Instances.BEGIN} ASC")!!
            .use { c ->
                buildList {
                    while (c.moveToNext()) {
                        add(EventInfo(c.getLong(0), c.getString(1).orEmpty(), c.getLong(2), c.getLong(3), c.getInt(4) == 1, 0))
                    }
                }
            }
            .filter { it.allDay || it.end > now }
        val first = events.firstOrNull { !it.allDay } ?: events.firstOrNull() ?: return null
        return first.copy(more = events.size - 1)
    }

    fun openEvent(e: EventInfo) {
        val intent = Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, e.id))
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, e.begin)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, e.end)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        getApplication<Application>().startActivity(intent)
    }

    private fun refreshMediaAccess() {
        val app = getApplication<Application>()
        val granted = app.packageName in NotificationManagerCompat.getEnabledListenerPackages(app)
        if (granted == mediaAccess) return
        mediaAccess = granted
        if (granted) {
            sessionManager.addOnActiveSessionsChangedListener(sessionsListener, listenerComponent, mainHandler)
            pickController(sessionManager.getActiveSessions(listenerComponent))
        } else {
            sessionManager.removeOnActiveSessionsChangedListener(sessionsListener)
            pickController(emptyList())
        }
    }

    private fun pickController(sessions: List<MediaController>) {
        val chosen = sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: sessions.firstOrNull { it.metadata != null }
        if (chosen?.sessionToken != controller?.sessionToken) {
            controller?.unregisterCallback(controllerCallback)
            controller = chosen
            chosen?.registerCallback(controllerCallback, mainHandler)
        }
        updateMedia()
    }

    private fun updateMedia() {
        val c = controller
        val md = c?.metadata
        media = if (c == null || md == null) null else MediaInfo(
            title = md.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty(),
            artist = md.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: md.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty(),
            art = (md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: md.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: md.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON))
                ?.let { it.scale(256, 256 * it.height / it.width.coerceAtLeast(1)).asImageBitmap() },
            playing = c.playbackState?.state == PlaybackState.STATE_PLAYING,
        )
    }

    fun mediaPlayPause() {
        val c = controller!!
        if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause() else c.transportControls.play()
    }

    fun mediaNext() = controller!!.transportControls.skipToNext()

    fun mediaPrevious() = controller!!.transportControls.skipToPrevious()

    fun openMediaApp() {
        val c = controller!!
        val pending = c.sessionActivity
        if (pending != null) {
            pending.send()
        } else {
            val launch = getApplication<Application>().packageManager.getLaunchIntentForPackage(c.packageName)!!
            getApplication<Application>().startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
