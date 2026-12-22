package com.perso.launcher

import android.Manifest
import android.app.ActivityOptions
import android.app.Application
import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.ContentValues
import android.app.Notification
import android.app.PendingIntent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.pm.ShortcutInfo
import android.graphics.BitmapFactory
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.MediaStore
import org.json.JSONException
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.os.Process
import android.content.ContentUris
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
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
import android.provider.Settings
import android.util.Xml
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.luminance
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
import java.io.File
import java.io.FileInputStream

const val FOLDER_PREFIX = "folder:"
const val LARGE_SCREEN_DP = 600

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

private const val MONO_FILL = 0.82f
private const val BACKUP_FORMAT = "yoo-launcher-backup"
private const val CONTEXT_MIN_OPENS = 6
private const val CONTEXT_MIN_SHARE = 0.3f
private const val USAGE_WINDOW_MS = 14L * 24 * 60 * 60 * 1000
private const val USAGE_REFRESH_MS = 10L * 60 * 1000
private const val THEME_HISTORY_SIZE = 20
internal const val FRESH_MINUTES = 15
const val MIN_WILT_MINUTES = 30
const val MAX_WILT_MINUTES = 240
const val WILT_STEP_MINUTES = 15

private val SOCIAL_PACKAGES = setOf(
    "com.instagram.android",
    "com.instagram.barcelona",
    "com.zhiliaoapp.musically",
    "com.ss.android.ugc.trill",
    "com.snapchat.android",
    "com.twitter.android",
    "com.facebook.katana",
    "com.facebook.lite",
    "com.google.android.youtube",
    "com.reddit.frontpage",
    "com.pinterest",
    "com.bereal.ft",
    "tv.twitch.android.app",
    "com.tumblr",
    "xyz.blueskyweb.app",
    "org.joinmastodon.android",
    "com.ninegag.android.app",
)

private fun packageOf(key: String) = key.substringBefore('/')

class Backup(val name: String, val uri: Uri)

class PendingRestore(
    val prefs: JSONObject,
    val created: String,
    val favorites: Int,
    val folders: Int,
    val renamed: Int,
    val hidden: Int,
)

data class MediaInfo(val title: String, val artist: String, val art: ImageBitmap?, val playing: Boolean)

class PopupShortcut(val info: ShortcutInfo, val label: String, val icon: ImageBitmap?)

class PopupNotification(val key: String, val title: String, val text: String, val intent: PendingIntent?, val autoCancel: Boolean)

class AppPopup(val app: AppEntry, val anchor: Rect, val shortcuts: List<PopupShortcut>, val notifications: List<PopupNotification>)

class ContactHit(val uri: Uri, val name: String, val photo: ImageBitmap?)

data class EventInfo(val id: Long, val title: String, val begin: Long, val end: Long, val allDay: Boolean, val more: Int)

fun normalize(s: String): String =
    Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()

fun sectionOf(label: String): String {
    val c = normalize(label).firstOrNull()?.uppercaseChar() ?: return "#"
    return if (c in 'A'..'Z') c.toString() else "#"
}

/** Remet [visibleOrder] dans les places qu'occupent ses clés dans [all] ; les autres clés ne bougent pas. */
private fun reorderWithin(all: List<String>, visibleOrder: List<String>): List<String> {
    val shown = visibleOrder.toSet()
    val next = visibleOrder.iterator()
    return all.map { if (it in shown) next.next() else it }
}

class LauncherViewModel(app: Application) : AndroidViewModel(app) {
    private val launcherApps = app.getSystemService(LauncherApps::class.java)
    private val userManager = app.getSystemService(UserManager::class.java)
    private val sessionManager = app.getSystemService(MediaSessionManager::class.java)
    private val wallpaperManager = WallpaperManager.getInstance(app)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val listenerComponent = Flavor.listenerClass?.let { ComponentName(app, it) }
    val player = listenerComponent != null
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
    var mediaPlacement by mutableStateOf(prefs.mediaPlacement); private set
    var widgetOffset by mutableStateOf(prefs.widgetOffset); private set
    var clockSize by mutableStateOf(prefs.clockSize); private set
    var dateSize by mutableStateOf(prefs.dateSize); private set
    var eventSize by mutableStateOf(prefs.eventSize); private set
    var mediaSize by mutableStateOf(prefs.mediaSize); private set
    var artSize by mutableStateOf(prefs.artSize); private set
    var favoritesGap by mutableStateOf(prefs.favoritesGap); private set
    var favoriteIconSize by mutableStateOf(prefs.favoriteIconSize); private set
    var favoriteLabelSize by mutableStateOf(prefs.favoriteLabelSize); private set
    var favoriteSizeLimit by mutableStateOf(MaxFavoriteSize)
    // Vrai pendant qu'un doigt touche l'écran (et un court instant après) : les fonds animés se figent
    // pour laisser tout le GPU à l'interface, qui reste fluide même sur un appareil peu puissant.
    var touching by mutableStateOf(false)
    val shownFavoriteIconSize get() = min(favoriteIconSize, favoriteSizeLimit)
    val shownFavoriteLabelSize get() = min(favoriteLabelSize, favoriteSizeLimit)
    var movingWidget by mutableStateOf(false); private set
    private var searchLaunches by mutableStateOf(prefs.searchLaunches)
    var suggestUsed by mutableStateOf(prefs.suggestUsed); private set
    var sortByUsage by mutableStateOf(prefs.sortByUsage); private set
    private var noSuggest by mutableStateOf(prefs.noSuggest)
    var usageAccess by mutableStateOf(false); private set
    private var usage by mutableStateOf<Map<String, IntArray>>(emptyMap())
    private var hour by mutableStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
    private var usageLoadedAt = 0L
    var darkText by mutableStateOf(prefersDarkText(wallpaperManager.getWallpaperColors(WallpaperManager.FLAG_SYSTEM))); private set
    var listFont by mutableStateOf(prefs.listFont); private set
    var iconBadge by mutableStateOf(prefs.iconBadge); private set
    var inkOverride by mutableStateOf(prefs.ink); private set
    var themeName by mutableStateOf(prefs.themeName); private set
    var myThemes by mutableStateOf(prefs.myThemes); private set
    var appliedWallpaper by mutableStateOf(prefs.wallpaper); private set
    var appliedWallpaperFile by mutableStateOf(prefs.wallpaperFile); private set
    var bouquet by mutableStateOf(prefs.bouquet); private set
    var flowers by mutableStateOf(prefs.flowers); private set
    var themeHistory by mutableStateOf(prefs.themeHistory); private set
    var musicCloud by mutableStateOf(prefs.musicCloud); private set
    var musicBackground by mutableStateOf(prefs.musicBackground); private set
    var popupOnSwipe by mutableStateOf(prefs.appPopup); private set
    var smartCalc by mutableStateOf(prefs.smartCalc); private set
    var smartContacts by mutableStateOf(prefs.smartContacts); private set
    var smartActions by mutableStateOf(prefs.smartActions); private set
    var contactsAccess by mutableStateOf(false); private set
    var sleepOn by mutableStateOf(prefs.sleepOn); private set
    var sleepStart by mutableStateOf(prefs.sleepStart); private set
    var sleepEnd by mutableStateOf(prefs.sleepEnd); private set
    var sleepApps by mutableStateOf(prefs.sleepApps); private set
    var sleeping by mutableStateOf(false); private set
    var allowRotation by mutableStateOf(prefs.allowRotation); private set
    var wiltOn by mutableStateOf(prefs.wiltOn); private set
    var wiltMinutes by mutableStateOf(prefs.wiltMinutes); private set
    private var socialKeys by mutableStateOf(prefs.socialApps)
    private var socialRemoved by mutableStateOf(prefs.socialRemoved)
    var socialMillis by mutableStateOf(0L); private set
    var wiltDemo by mutableStateOf(0); private set
    var flowerClock by mutableStateOf(prefs.flowerClock); private set
    var dayDemo by mutableStateOf(0); private set
    var editingSocialApps by mutableStateOf(false)
    val largeScreen = app.resources.configuration.smallestScreenWidthDp >= LARGE_SCREEN_DP
    private val homeRotates get() = largeScreen || allowRotation
    var editingSleepApps by mutableStateOf(false)
    var appPopup by mutableStateOf<AppPopup?>(null); private set
    var homePresses by mutableStateOf(0); private set

    fun homePressed() {
        homePresses++
        goHome()
    }

    val inkColor: Color get() = inkOverride?.let { Color(it) } ?: if (darkText) Color.Black else Color.White
    val inkIsDark: Boolean get() = inkColor.luminance() < 0.5f

    var drawerOpen by mutableStateOf(false); private set
    var drawerFocusSearch by mutableStateOf(false); private set
    var editingFavorites by mutableStateOf(false)
    var pinnedLetter by mutableStateOf<String?>(null)
    var query by mutableStateOf("")

    var media by mutableStateOf<MediaInfo?>(null); private set
    var mediaDismissed by mutableStateOf(false); private set
    var mediaAccess by mutableStateOf(false); private set
    var event by mutableStateOf<EventInfo?>(null); private set

    val cloudShown: Boolean get() = musicCloud && media?.playing == true && !mediaDismissed

    private val asleep by derivedStateOf { if (sleeping) sleepApps.toSet() else emptySet() }

    private val named by derivedStateOf {
        allApps.map { a -> labels[a.key]?.let { a.copy(label = it) } ?: a }
            .sortedWith { x, y -> collator.compare(x.label, y.label) }
    }

    val drawerApps by derivedStateOf { named.filter { it.key !in hidden } }

    private val awakeApps by derivedStateOf { drawerApps.filter { it.key !in asleep } }

    val recentApps by derivedStateOf { awakeApps.sortedByDescending { it.installed }.take(3) }

    val suggestions by derivedStateOf {
        val frequent = searchLaunches.entries.sortedByDescending { it.value }
            .mapNotNull { byKey[it.key] }.filter { it.key !in hidden && it.key !in asleep }.take(3)
        frequent.map { it to "Fréquemment recherchée" } +
            recentApps.filter { it !in frequent }.take(2).map { it to "Récemment installée" }
    }

    val hiddenApps by derivedStateOf { named.filter { it.key in hidden } }

    private val homeApps = app.packageManager
        .queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
        .map { it.activityInfo.packageName }
        .toSet()

    private fun opens(app: AppEntry) = usage[app.component.packageName]?.sum() ?: 0

    private fun opensAround(app: AppEntry, hour: Int): Int {
        val byHour = usage[app.component.packageName] ?: return 0
        return byHour[(hour + 23) % 24] + byHour[hour] + byHour[(hour + 1) % 24]
    }

    val sections by derivedStateOf {
        val apps = if (sortByUsage) awakeApps.sortedByDescending(::opens) else awakeApps
        apps.groupBy { sectionOf(it.label) }.toSortedMap(compareBy { if (it == "#") "" else it })
    }

    private val byKey by derivedStateOf { named.associateBy { it.key } }

    val shownMusicApps by derivedStateOf { if (audioOutputConnected) musicApps.filter { it.key !in asleep } else emptyList() }

    /** Une seule appli, et seulement si tu l'ouvres surtout à cette heure-ci de la journée. */
    val homeSuggestion by derivedStateOf {
        if (!suggestUsed) return@derivedStateOf null
        val music = shownMusicApps.map { it.key }.toSet()
        awakeApps
            .filter { it.key !in favoriteKeys && it.key !in music && it.key !in noSuggest && it.component.packageName !in homeApps }
            .filter { opensAround(it, hour) >= CONTEXT_MIN_OPENS && opensAround(it, hour) >= opens(it) * CONTEXT_MIN_SHARE }
            .maxByOrNull { opensAround(it, hour) }
    }

    val homeFavorites by derivedStateOf {
        val music = shownMusicApps.map { it.key }.toSet()
        favoriteItems.filter { it !is AppItem || (it.app.key !in music && it.app.key !in asleep) }
    }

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
        named.filter { it.key !in asleep && normalize(it.label).contains(q) }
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
    private var watched: List<MediaController> = emptyList()
    private var callbacks: List<Pair<MediaController, SessionCallback>> = emptyList()

    /**
     * Un écouteur par session. Les lecteurs republient leur état toutes les quelques secondes rien que pour la position
     * (Tashu : toutes les 3 s) : on ne refait le choix de la session que si l'état change vraiment (lecture, pause…),
     * sans redemander la liste des sessions au système.
     */
    private inner class SessionCallback : MediaController.Callback() {
        var lastState = -1
        override fun onMetadataChanged(metadata: MediaMetadata?) = if (controller == null) pickController(watched) else updateMedia()
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            val code = state?.state ?: PlaybackState.STATE_NONE
            if (code == lastState) return
            lastState = code
            pickController(watched)
        }
        override fun onSessionDestroyed() = pickController(sessionManager.getActiveSessions(listenerComponent))
    }

    /** Pochette déjà réduite, gardée tant que le morceau ne change pas (la réduire coûte à chaque mise à jour). */
    private var artKey: String? = null
    private var artCache: ImageBitmap? = null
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
        if (prefs.fresh) {
            applyTheme(ReadyThemes.first { it.garden == BouquetStyle.JOUR })
            setHistory(emptyList())
        }
    }

    override fun onCleared() {
        launcherApps.unregisterCallback(appsCallback)
        wallpaperManager.removeOnColorsChangedListener(wallpaperListener)
        audioManager.unregisterAudioDeviceCallback(audioCallback)
        if (mediaAccess) sessionManager.removeOnActiveSessionsChangedListener(sessionsListener)
        callbacks.forEach { (c, cb) -> c.unregisterCallback(cb) }
    }

    fun onResume() {
        refreshUsage()
        refreshSocialTime()
        refreshMediaAccess()
        refreshEvent()
        refreshSleep()
        refreshContactsAccess()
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
                    mono = (info.getIcon(0) as? AdaptiveIconDrawable)?.monochrome?.takeIf { pack == null }?.let(::renderMono),
                    packIcon = packIcons["ComponentInfo{${info.componentName.flattenToString()}}"],
                    installed = info.firstInstallTime,
                )
            }
    }

    /** Recadre le dessin sur ses pixels visibles pour que toutes les icônes au trait aient la même taille. */
    private fun renderMono(layer: Drawable): ImageBitmap {
        val big = iconPx * 2
        val full = Bitmap.createBitmap(big, big, Bitmap.Config.ARGB_8888)
        layer.setBounds(0, 0, big, big)
        layer.draw(Canvas(full))
        val pixels = IntArray(big * big)
        full.getPixels(pixels, 0, big, 0, 0, big, big)
        var left = big; var top = big; var right = -1; var bottom = -1
        for (y in 0 until big) for (x in 0 until big) {
            if (pixels[y * big + x] ushr 24 > 24) {
                if (x < left) left = x
                if (x > right) right = x
                if (y < top) top = y
                if (y > bottom) bottom = y
            }
        }
        val out = Bitmap.createBitmap(iconPx, iconPx, Bitmap.Config.ARGB_8888)
        if (right < 0) return out.asImageBitmap()
        val side = (maxOf(right - left, bottom - top) / MONO_FILL).toInt()
        val cx = (left + right) / 2
        val cy = (top + bottom) / 2
        val src = android.graphics.Rect(cx - side / 2, cy - side / 2, cx + side / 2, cy + side / 2)
        Canvas(out).drawBitmap(full, src, android.graphics.Rect(0, 0, iconPx, iconPx), Paint(Paint.FILTER_BITMAP_FLAG))
        return out.asImageBitmap()
    }

    fun createBackup(): Backup {
        val now = Date()
        val name = "YooLauncherBackup-" + SimpleDateFormat("yyyy-MM-dd-HHmmss", Locale.ROOT).format(now) + ".json"
        val json = JSONObject()
            .put("format", BACKUP_FORMAT)
            .put("version", 1)
            .put("created", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.ROOT).format(now))
            .put("prefs", prefs.export())
        val resolver = getApplication<Application>().contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, name)
            put(MediaStore.Downloads.MIME_TYPE, "application/json")
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)!!
        resolver.openOutputStream(uri)!!.use { it.write(json.toString(2).toByteArray()) }
        return Backup(name, uri)
    }

    /** Lit un fichier choisi par l'utilisateur ; null s'il ne s'agit pas d'une sauvegarde Yoo Launcher. */
    fun readBackup(uri: Uri): PendingRestore? {
        val text = getApplication<Application>().contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
        return try {
            val json = JSONObject(text)
            if (json.optString("format") != BACKUP_FORMAT) return null
            val values = json.getJSONObject("prefs")
            fun lines(key: String) = values.optJSONObject(key)?.getString("value")?.split('\n')?.count { it.isNotEmpty() } ?: 0
            PendingRestore(
                prefs = values,
                created = json.getString("created"),
                favorites = lines("favorites"),
                folders = lines("folders"),
                renamed = lines("labels"),
                hidden = values.optJSONObject("hidden")?.getJSONArray("value")?.length() ?: 0,
            )
        } catch (e: JSONException) {
            null
        }
    }

    fun restore(backup: PendingRestore) {
        prefs.import(backup.prefs)
        favoriteKeys = prefs.favorites
        folders = prefs.folders
        hidden = prefs.hidden
        labels = prefs.labels
        iconStyle = prefs.iconStyle
        iconPack = prefs.iconPack
        clockStyle = prefs.clockStyle
        showEvent = prefs.showEvent
        showMedia = prefs.showMedia
        showBattery = prefs.showBattery
        mediaPlacement = prefs.mediaPlacement
        widgetOffset = prefs.widgetOffset
        clockSize = prefs.clockSize
        dateSize = prefs.dateSize
        eventSize = prefs.eventSize
        mediaSize = prefs.mediaSize
        artSize = prefs.artSize
        favoritesGap = prefs.favoritesGap
        favoriteIconSize = prefs.favoriteIconSize
        favoriteLabelSize = prefs.favoriteLabelSize
        searchLaunches = prefs.searchLaunches
        musicKeys = prefs.musicApps
        suggestUsed = prefs.suggestUsed
        sortByUsage = prefs.sortByUsage
        noSuggest = prefs.noSuggest
        listFont = prefs.listFont
        iconBadge = prefs.iconBadge
        inkOverride = prefs.ink
        themeName = prefs.themeName
        myThemes = prefs.myThemes
        appliedWallpaper = prefs.wallpaper
        appliedWallpaperFile = prefs.wallpaperFile
        bouquet = prefs.bouquet
        flowers = prefs.flowers
        themeHistory = prefs.themeHistory
        musicCloud = prefs.musicCloud
        musicBackground = prefs.musicBackground
        popupOnSwipe = prefs.appPopup
        smartCalc = prefs.smartCalc
        smartContacts = prefs.smartContacts
        smartActions = prefs.smartActions
        sleepOn = prefs.sleepOn
        sleepStart = prefs.sleepStart
        sleepEnd = prefs.sleepEnd
        sleepApps = prefs.sleepApps
        allowRotation = prefs.allowRotation
        wiltOn = prefs.wiltOn
        flowerClock = prefs.flowerClock
        wiltMinutes = prefs.wiltMinutes
        socialKeys = prefs.socialApps
        socialRemoved = prefs.socialRemoved
        refreshSocialTime()
        refreshSleep()
        reload()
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
        editingSleepApps = false
        editingSocialApps = false
        appPopup = null
        editingFavorites = false
        pinnedLetter = null
        finishMovingWidget()
    }

    fun launchFromSearch(app: AppEntry) {
        searchLaunches = searchLaunches + (app.key to (searchLaunches[app.key] ?: 0) + 1)
        prefs.searchLaunches = searchLaunches
        launch(app)
    }

    fun openUsage(app: AppEntry) {
        getApplication<Application>().startActivity(
            Intent(Settings.ACTION_APP_USAGE_SETTINGS)
                .putExtra(Intent.EXTRA_PACKAGE_NAME, app.component.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun updateMediaPlacement(v: MediaPlacement) { mediaPlacement = v; prefs.mediaPlacement = v }

    fun resizeClock(v: Float) { clockSize = v }
    fun resizeDate(v: Float) { dateSize = v }
    fun resizeEvent(v: Float) { eventSize = v }
    fun resizeMedia(v: Float) { mediaSize = v }
    fun resizeArt(v: Float) { artSize = v }
    fun moveFavorites(v: Float) { favoritesGap = v }

    fun resizeFavoriteIcons(v: Float) { favoriteIconSize = v }
    fun resizeFavoriteLabels(v: Float) { favoriteLabelSize = v }

    fun saveFavoriteSizes() {
        prefs.favoriteIconSize = favoriteIconSize
        prefs.favoriteLabelSize = favoriteLabelSize
    }

    fun saveWidgetSizes() {
        prefs.clockSize = clockSize
        prefs.dateSize = dateSize
        prefs.eventSize = eventSize
        prefs.mediaSize = mediaSize
        prefs.artSize = artSize
        prefs.favoritesGap = favoritesGap
    }

    fun resetWidgetSizes() {
        clockSize = 1f
        dateSize = 1f
        eventSize = 1f
        mediaSize = 1f
        artSize = 1f
        favoritesGap = DefaultFavoritesGap
        saveWidgetSizes()
    }

    fun startMovingWidget() { movingWidget = true }

    fun moveWidget(v: Float) { widgetOffset = v }

    fun finishMovingWidget() {
        if (!movingWidget) return
        movingWidget = false
        prefs.widgetOffset = widgetOffset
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

    /** Applis du dossier en cours de création, tant que son nom n'est pas validé ; null sinon. */
    var creatingFolder by mutableStateOf<List<String>?>(null)

    fun createFolder(name: String, apps: List<String>): String {
        val folder = Folder(FOLDER_PREFIX + UUID.randomUUID(), cleanFolderName(name).ifEmpty { "Dossier" }, apps, false)
        folders = folders + folder
        prefs.folders = folders
        toggleFavorite(folder.id)
        return folder.id
    }

    fun renameFolder(id: String, name: String) {
        val clean = cleanFolderName(name)
        if (clean.isNotEmpty()) updateFolder(id) { it.copy(name = clean) }
    }

    private fun cleanFolderName(name: String) = name.replace(Regex("[\\t\\n]"), " ").trim()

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

    fun reorderInFolder(id: String, visibleOrder: List<String>) = updateFolder(id) { it.copy(apps = reorderWithin(it.apps, visibleOrder)) }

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

    fun reorderMusic(visibleOrder: List<String>) {
        musicKeys = reorderWithin(musicKeys, visibleOrder)
        prefs.musicApps = musicKeys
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

    fun reorderFavorites(visibleOrder: List<String>) {
        favoriteKeys = reorderWithin(favoriteKeys, visibleOrder)
        prefs.favorites = favoriteKeys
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
    fun currentTheme() = Theme(themeName ?: "Mon thème", appliedWallpaper, clockStyle, listFont, iconStyle, iconBadge, inkOverride, appliedWallpaperFile, bouquet, flowers)

    /** Change les fleurs du jardin ; sans jardin, en allume un assorti à la couleur du texte. */
    fun pickFlowers(v: Flowers) {
        val garden = bouquet ?: if (inkIsDark) BouquetStyle.JOUR else BouquetStyle.NUIT
        if (v == flowers && garden == bouquet) return
        bouquet = garden; prefs.bouquet = garden
        flowers = v; prefs.flowers = v
        themeName = "Personnalisé"; prefs.themeName = themeName
    }

    fun applyTheme(t: Theme, name: String = t.name) {
        val now = currentTheme()
        if (now != t.copy(name = name) && now != themeHistory.firstOrNull()?.theme) {
            setHistory(listOf(ThemeSnapshot(now, System.currentTimeMillis())) + themeHistory)
        }
        updateClockStyle(t.clock)
        updateIconStyle(t.icons)
        listFont = t.font; prefs.listFont = t.font
        iconBadge = t.badge; prefs.iconBadge = t.badge
        inkOverride = t.ink; prefs.ink = t.ink
        themeName = name; prefs.themeName = name
        bouquet = t.garden; prefs.bouquet = t.garden
        flowers = t.flowers; prefs.flowers = t.flowers
        val wall = t.wallpaper
        val file = if (wall == null) t.wallFile ?: return else null
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                (if (file != null) FileInputStream(file) else getApplication<Application>().resources.openRawResource(wall!!.resFor(homeRotates))).use(::setHomeWallpaper)
            }
            val previousFile = appliedWallpaperFile
            appliedWallpaper = wall
            prefs.wallpaper = wall
            appliedWallpaperFile = file?.path
            prefs.wallpaperFile = file?.path
            dropUnusedFiles(listOf(previousFile))
        }
    }

    private fun setHomeWallpaper(stream: java.io.InputStream) {
        prefs.wallpaperId = wallpaperManager.setStream(stream, null, true, WallpaperManager.FLAG_SYSTEM)
    }

    fun updateAllowRotation(v: Boolean) {
        allowRotation = v
        prefs.allowRotation = v
        val wall = appliedWallpaper?.takeIf { it.rotating != null } ?: return
        // Only swap a wallpaper we set ourselves: one changed in Android since then stays.
        if (wallpaperManager.getWallpaperId(WallpaperManager.FLAG_SYSTEM) != prefs.wallpaperId) return
        viewModelScope.launch(Dispatchers.IO) {
            getApplication<Application>().resources.openRawResource(wall.resFor(homeRotates)).use(::setHomeWallpaper)
        }
    }

    fun saveMyTheme(name: String) {
        val replaced = myThemes.filter { it.name == name }
        myThemes = myThemes.filter { it.name != name } + currentTheme().copy(name = name)
        prefs.myThemes = myThemes
        dropUnusedFiles(replaced.map { it.wallpaperFile })
    }

    fun deleteMyTheme(name: String) {
        val removed = myThemes.filter { it.name == name }
        myThemes = myThemes.filter { it.name != name }
        prefs.myThemes = myThemes
        dropUnusedFiles(removed.map { it.wallpaperFile })
    }

    fun deleteHistory(until: Long) = setHistory(themeHistory.filter { it.until != until })

    fun attachHistoryImage(until: Long, uri: Uri) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) {
                val file = File(File(app.filesDir, "wallpapers").apply { mkdirs() }, "${UUID.randomUUID()}.jpg")
                app.contentResolver.openInputStream(uri)!!.use { input -> file.outputStream().use { input.copyTo(it) } }
                file.path
            }
            setHistory(themeHistory.map { if (it.until == until) it.copy(theme = it.theme.copy(wallpaperFile = path)) else it })
            dropUnusedFiles(listOf(path))
        }
    }

    private fun setHistory(list: List<ThemeSnapshot>) {
        val previous = themeHistory
        themeHistory = list.take(THEME_HISTORY_SIZE)
        prefs.themeHistory = themeHistory
        dropUnusedFiles(previous.map { it.theme.wallpaperFile })
    }

    private fun dropUnusedFiles(paths: List<String?>) {
        val used = (themeHistory.map { it.theme } + myThemes).mapNotNull { it.wallpaperFile }.toSet() + listOfNotNull(appliedWallpaperFile)
        val unused = paths.filterNotNull().filter { it !in used }.distinct()
        if (unused.isNotEmpty()) viewModelScope.launch(Dispatchers.IO) { unused.forEach { File(it).delete() } }
    }

    fun updateShowEvent(v: Boolean) { showEvent = v; prefs.showEvent = v; refreshEvent() }
    fun updateShowMedia(v: Boolean) { showMedia = v; prefs.showMedia = v }
    fun updateShowBattery(v: Boolean) { showBattery = v; prefs.showBattery = v }

    fun updateSuggestUsed(v: Boolean) { suggestUsed = v; prefs.suggestUsed = v }

    fun updateSortByUsage(v: Boolean) { sortByUsage = v; prefs.sortByUsage = v }

    fun stopSuggesting(app: AppEntry) {
        noSuggest = noSuggest + app.key
        prefs.noSuggest = noSuggest
    }

    fun isSuggested(app: AppEntry) = homeSuggestion?.key == app.key

    fun refreshUsage() {
        val app = getApplication<Application>()
        val appOps = app.getSystemService(AppOpsManager::class.java)
        usageAccess = appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), app.packageName) == AppOpsManager.MODE_ALLOWED
        if (!usageAccess) {
            usage = emptyMap()
            return
        }
        hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val now = System.currentTimeMillis()
        if (now - usageLoadedAt < USAGE_REFRESH_MS) return
        usageLoadedAt = now
        viewModelScope.launch { usage = withContext(Dispatchers.Default) { loadUsage(now) } }
    }

    /** Ouvertures de chaque appli par heure de la journée sur les 14 derniers jours, d'après les statistiques d'Android. */
    private fun loadUsage(now: Long): Map<String, IntArray> {
        val events = getApplication<Application>().getSystemService(UsageStatsManager::class.java)
            .queryEvents(now - USAGE_WINDOW_MS, now)
        val event = UsageEvents.Event()
        val calendar = Calendar.getInstance()
        val counts = HashMap<String, IntArray>()
        var last: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType != UsageEvents.Event.ACTIVITY_RESUMED) continue
            if (event.packageName != last) {
                calendar.timeInMillis = event.timeStamp
                counts.getOrPut(event.packageName) { IntArray(24) }[calendar.get(Calendar.HOUR_OF_DAY)]++
            }
            last = event.packageName
        }
        return counts
    }

    fun usageAccessIntent(): Intent =
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, Uri.parse("package:" + getApplication<Application>().packageName))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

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
        val listener = listenerComponent ?: return
        val app = getApplication<Application>()
        val granted = app.packageName in NotificationManagerCompat.getEnabledListenerPackages(app)
        if (granted == mediaAccess) return
        mediaAccess = granted
        if (granted) {
            sessionManager.addOnActiveSessionsChangedListener(sessionsListener, listener, mainHandler)
            pickController(sessionManager.getActiveSessions(listener))
        } else {
            sessionManager.removeOnActiveSessionsChangedListener(sessionsListener)
            pickController(emptyList())
        }
    }

    private fun pickController(sessions: List<MediaController>) {
        // On ne réinscrit les écouteurs que si la liste des sessions a changé.
        if (sessions.map { it.sessionToken } != watched.map { it.sessionToken }) {
            callbacks.forEach { (c, cb) -> c.unregisterCallback(cb) }
            callbacks = sessions.map { c ->
                c to SessionCallback().also { it.lastState = c.playbackState?.state ?: PlaybackState.STATE_NONE; c.registerCallback(it, mainHandler) }
            }
            watched = sessions
        }
        // Choix après l'inscription : un titre publié entre les deux serait sinon perdu, et le lecteur ne s'afficherait pas.
        val chosen = sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: sessions.firstOrNull { it.metadata != null }
        val switched = chosen?.sessionToken != controller?.sessionToken
        controller = chosen
        updateMedia(switched)
    }

    private fun updateMedia(switched: Boolean = false) {
        val c = controller
        val md = c?.metadata
        val wasPlaying = media?.playing == true
        // Même contenu = même objet MediaInfo (pochette réutilisée) : l'état Compose ne change pas, rien n'est redessiné.
        media = if (c == null || md == null) null else {
            val title = md.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
            val artist = md.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: md.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty()
            val raw = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: md.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: md.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            val key = "${c.sessionToken.hashCode()}|$title|$artist|${md.getString(MediaMetadata.METADATA_KEY_ALBUM)}|${raw?.width}x${raw?.height}"
            if (key != artKey) {
                artKey = key
                artCache = raw?.let { it.scale(256, 256 * it.height / it.width.coerceAtLeast(1)).asImageBitmap() }
            }
            // Une appli qui vient de s'ouvrir annonce parfois une session sans titre ni pochette : rien à afficher.
            if (title.isBlank() && artCache == null) null
            else MediaInfo(title = title, artist = artist, art = artCache, playing = c.playbackState?.state == PlaybackState.STATE_PLAYING)
        }
        if (media?.playing == true && (!wasPlaying || switched)) mediaDismissed = false
    }

    fun dismissMedia() { mediaDismissed = true }

    fun mediaPlayPause() {
        val c = controller!!
        if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause() else c.transportControls.play()
    }

    fun mediaNext() = controller!!.transportControls.skipToNext()

    fun mediaPrevious() = controller!!.transportControls.skipToPrevious()

    fun updateMusicCloud(v: Boolean) { musicCloud = v; prefs.musicCloud = v }
    fun updateMusicBackground(v: MusicBackground) { musicBackground = v; prefs.musicBackground = v }
    fun updatePopupOnSwipe(v: Boolean) { popupOnSwipe = v; prefs.appPopup = v }
    fun updateSmartCalc(v: Boolean) { smartCalc = v; prefs.smartCalc = v }
    fun updateSmartContacts(v: Boolean) { smartContacts = v; prefs.smartContacts = v }
    fun updateSmartActions(v: Boolean) { smartActions = v; prefs.smartActions = v }

    fun updateSleepOn(v: Boolean) { sleepOn = v; prefs.sleepOn = v; refreshSleep() }
    fun updateSleepStart(v: Int) { sleepStart = v; prefs.sleepStart = v; refreshSleep() }
    fun updateSleepEnd(v: Int) { sleepEnd = v; prefs.sleepEnd = v; refreshSleep() }

    fun toggleSleepApp(key: String) {
        sleepApps = if (key in sleepApps) sleepApps - key else sleepApps + key
        prefs.sleepApps = sleepApps
    }

    fun reorderSleepApps(visibleOrder: List<String>) {
        sleepApps = reorderWithin(sleepApps, visibleOrder)
        prefs.sleepApps = sleepApps
    }

    val socialApps by derivedStateOf {
        socialKeys.mapNotNull { byKey[it] } +
            named.filter { packageOf(it.key) in SOCIAL_PACKAGES && it.key !in socialRemoved && it.key !in socialKeys }
    }

    val wilt by derivedStateOf {
        val t = ((socialMillis / 60_000f - FRESH_MINUTES) / (wiltMinutes - FRESH_MINUTES)).coerceIn(0f, 1f)
        if (wiltOn) t * t * (3f - 2f * t) else 0f
    }

    fun updateWiltOn(v: Boolean) { wiltOn = v; prefs.wiltOn = v; refreshSocialTime() }
    fun updateWiltMinutes(v: Int) { wiltMinutes = v; prefs.wiltMinutes = v }
    fun playWiltDemo() { wiltDemo++ }
    fun updateFlowerClock(v: Boolean) { flowerClock = v; prefs.flowerClock = v }
    fun playDayDemo() { dayDemo++ }

    fun toggleSocialApp(key: String) {
        if (socialApps.any { it.key == key }) {
            socialKeys = socialKeys - key
            socialRemoved = socialRemoved + key
        } else {
            socialKeys = socialKeys + key
            socialRemoved = socialRemoved - key
        }
        prefs.socialApps = socialKeys
        prefs.socialRemoved = socialRemoved
        refreshSocialTime()
    }

    fun reorderSocialApps(visibleOrder: List<String>) {
        socialKeys = visibleOrder
        prefs.socialApps = visibleOrder
    }

    fun refreshSocialTime() {
        if (!wiltOn || !usageAccess) {
            socialMillis = 0L
            return
        }
        val packages = (socialKeys.map(::packageOf) + SOCIAL_PACKAGES.filter { p -> socialRemoved.none { packageOf(it) == p } }).toSet()
        viewModelScope.launch { socialMillis = withContext(Dispatchers.Default) { socialToday(packages, System.currentTimeMillis()) } }
    }

    /** Temps passé aujourd'hui au premier plan dans ces applis, depuis minuit. */
    private fun socialToday(packages: Set<String>, now: Long): Long {
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val events = getApplication<Application>().getSystemService(UsageStatsManager::class.java).queryEvents(start, now)
        val event = UsageEvents.Event()
        val resumed = HashMap<String, HashSet<String>>()
        val since = HashMap<String, Long>()
        val seen = HashSet<String>()
        var total = 0L
        fun closeAll(at: Long) {
            resumed.forEach { (p, classes) -> if (classes.isNotEmpty()) total += at - since.getValue(p) }
            resumed.clear()
        }
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val p = event.packageName
            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> if (p in packages) {
                    seen += p
                    val classes = resumed.getOrPut(p) { HashSet() }
                    if (classes.isEmpty()) since[p] = event.timeStamp
                    classes += event.className.orEmpty()
                }
                UsageEvents.Event.ACTIVITY_PAUSED, UsageEvents.Event.ACTIVITY_STOPPED -> if (p in packages) {
                    val classes = resumed[p]
                    when {
                        classes != null -> if (classes.remove(event.className.orEmpty()) && classes.isEmpty()) total += event.timeStamp - since.getValue(p)
                        seen.add(p) -> total += event.timeStamp - start
                    }
                }
                UsageEvents.Event.SCREEN_NON_INTERACTIVE, UsageEvents.Event.DEVICE_SHUTDOWN -> closeAll(event.timeStamp)
            }
        }
        closeAll(now)
        return total
    }

    fun refreshSleep() {
        val c = Calendar.getInstance()
        val now = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
        sleeping = sleepOn && when {
            sleepStart == sleepEnd -> false
            sleepStart < sleepEnd -> now in sleepStart until sleepEnd
            else -> now >= sleepStart || now < sleepEnd
        }
    }

    fun openAppPopup(app: AppEntry, anchor: Rect) {
        viewModelScope.launch {
            val shortcuts = withContext(Dispatchers.Default) { loadShortcuts(app) }
            appPopup = AppPopup(app, anchor, shortcuts, loadNotifications(app))
        }
    }

    fun closeAppPopup() { appPopup = null }

    private fun loadShortcuts(app: AppEntry): List<PopupShortcut> {
        if (!launcherApps.hasShortcutHostPermission()) return emptyList()
        val query = LauncherApps.ShortcutQuery()
            .setPackage(app.component.packageName)
            .setQueryFlags(
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
            )
        val dpi = getApplication<Application>().resources.displayMetrics.densityDpi
        return launcherApps.getShortcuts(query, app.user).orEmpty()
            .filter { it.isEnabled }
            .sortedWith(compareBy({ if (it.isDeclaredInManifest) 0 else if (it.isDynamic) 1 else 2 }, { it.rank }))
            .map { info ->
                PopupShortcut(
                    info,
                    (info.shortLabel ?: info.longLabel ?: "").toString(),
                    launcherApps.getShortcutIconDrawable(info, dpi)?.toBitmap(iconPx, iconPx)?.asImageBitmap(),
                )
            }
    }

    private fun loadNotifications(app: AppEntry): List<PopupNotification> =
        Flavor.listener?.activeNotifications.orEmpty()
            .filter {
                it.packageName == app.component.packageName && it.user == app.user && !it.isOngoing &&
                    it.notification.flags and Notification.FLAG_GROUP_SUMMARY == 0
            }
            .sortedByDescending { it.postTime }
            .mapNotNull { sbn ->
                val extras = sbn.notification.extras
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
                val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
                if (title.isBlank() && text.isBlank()) null
                else PopupNotification(sbn.key, title, text, sbn.notification.contentIntent, sbn.notification.flags and Notification.FLAG_AUTO_CANCEL != 0)
            }
            .take(3)

    fun openShortcut(shortcut: PopupShortcut) {
        appPopup = null
        launcherApps.startShortcut(shortcut.info, null, null)
    }

    fun openNotification(app: AppEntry, n: PopupNotification) {
        appPopup = null
        val pending = n.intent
        if (pending == null) {
            launch(app)
        } else {
            val options = ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
            try {
                pending.send(getApplication(), 0, null, null, null, null, options.toBundle())
            } catch (e: PendingIntent.CanceledException) {
                launch(app)
            }
        }
        if (n.autoCancel) Flavor.listener?.cancelNotification(n.key)
    }

    fun launchFromPopup(app: AppEntry) {
        appPopup = null
        launch(app)
    }

    fun refreshContactsAccess() {
        contactsAccess = getApplication<Application>().checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
    }

    val contactsAsked: Boolean get() = prefs.contactsAsked

    fun markContactsAsked() { prefs.contactsAsked = true }

    fun findContacts(text: String): List<ContactHit> {
        val q = normalize(text.trim())
        if (q.isEmpty()) return emptyList()
        val resolver = getApplication<Application>().contentResolver
        val uri = Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_FILTER_URI, Uri.encode(text.trim()))
        val projection = arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.LOOKUP_KEY, ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
        val found = resolver.query(uri, projection, null, null, ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)!!.use { c ->
            buildList {
                while (size < 5 && c.moveToNext()) {
                    val name = c.getString(2) ?: continue
                    if (normalize(name).contains(q)) add(Triple(c.getLong(0), c.getString(1), name))
                }
            }
        }
        return found.map { (id, lookup, name) ->
            val contactUri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, id)
            val photo = ContactsContract.Contacts.openContactPhotoInputStream(resolver, contactUri, false)
                ?.use { BitmapFactory.decodeStream(it) }
                ?.asImageBitmap()
            ContactHit(ContactsContract.Contacts.getLookupUri(id, lookup), name, photo)
        }
    }

    private fun start(intent: Intent) = getApplication<Application>().startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

    fun openContact(contact: ContactHit) = start(Intent(Intent.ACTION_VIEW, contact.uri))

    val storeApp get() = allApps.firstOrNull { it.component.packageName == "com.android.vending" }

    fun searchStore(query: String) = start(Intent(Intent.ACTION_VIEW, Uri.parse("market://search?c=apps&q=" + Uri.encode(query))))

    fun searchWeb(query: String) = start(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(query))))

    fun dial(number: String) = start(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)))

    fun sms(number: String) = start(Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", number, null)))

    fun startTimer(seconds: Int) = start(
        Intent(AlarmClock.ACTION_SET_TIMER)
            .putExtra(AlarmClock.EXTRA_LENGTH, seconds)
            .putExtra(AlarmClock.EXTRA_SKIP_UI, false)
    )

    fun setAlarm(hour: Int, minute: Int) = start(
        Intent(AlarmClock.ACTION_SET_ALARM)
            .putExtra(AlarmClock.EXTRA_HOUR, hour)
            .putExtra(AlarmClock.EXTRA_MINUTES, minute)
            .putExtra(AlarmClock.EXTRA_SKIP_UI, false)
    )

    fun copy(text: String) {
        val app = getApplication<Application>()
        app.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Résultat", text))
    }

    fun openMediaApp() {
        val c = controller!!
        val pending = c.sessionActivity
        if (pending != null) {
            val options = ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
            pending.send(getApplication(), 0, null, null, null, null, options.toBundle())
        } else {
            val launch = getApplication<Application>().packageManager.getLaunchIntentForPackage(c.packageName)!!
            getApplication<Application>().startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
