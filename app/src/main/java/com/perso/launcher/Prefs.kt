package com.perso.launcher

import android.content.Context
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import androidx.core.content.edit
import java.io.File

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("launcher", Context.MODE_PRIVATE)
    val fresh = sp.all.isEmpty()

    var favorites: List<String>
        get() = sp.getString("favorites", "")!!.split('\n').filter { it.isNotEmpty() }
        set(v) = sp.edit { putString("favorites", v.joinToString("\n")) }

    var hidden: Set<String>
        get() = sp.getStringSet("hidden", emptySet())!!.toSet()
        set(v) = sp.edit { putStringSet("hidden", v) }

    var labels: Map<String, String>
        get() = sp.getString("labels", "")!!.split('\n').filter { it.isNotEmpty() }
            .associate { line -> line.split('\t', limit = 2).let { it[0] to it[1] } }
        set(v) = sp.edit { putString("labels", v.entries.joinToString("\n") { "${it.key}\t${it.value}" }) }

    var iconStyle: IconStyle
        get() = IconStyle.valueOf(sp.getString("iconStyle", IconStyle.MONO.name)!!)
        set(v) = sp.edit { putString("iconStyle", v.name) }

    var clockStyle: ClockStyle
        get() = ClockStyle.valueOf(sp.getString("clockStyle", ClockStyle.RELIEF.name)!!)
        set(v) = sp.edit { putString("clockStyle", v.name) }

    var showEvent: Boolean
        get() = sp.getBoolean("showEvent", true)
        set(v) = sp.edit { putBoolean("showEvent", v) }

    var showMedia: Boolean
        get() = sp.getBoolean("showMedia", true)
        set(v) = sp.edit { putBoolean("showMedia", v) }

    var showBattery: Boolean
        get() = sp.getBoolean("showBattery", true)
        set(v) = sp.edit { putBoolean("showBattery", v) }

    var iconPack: String?
        get() = sp.getString("iconPack", null)
        set(v) = sp.edit { putString("iconPack", v) }

    var folders: List<Folder>
        get() = sp.getString("folders", "")!!.split('\n').filter { it.isNotEmpty() }.map { line ->
            val parts = line.split('\t')
            Folder(parts[0], parts[1], parts[2].split(SEP).filter { it.isNotEmpty() }, parts[3] == "1", parts.getOrNull(4)?.ifEmpty { null })
        }
        set(v) = sp.edit {
            putString("folders", v.joinToString("\n") { "${it.id}\t${it.name}\t${it.apps.joinToString(SEP)}\t${if (it.inList) 1 else 0}\t${it.icon.orEmpty()}" })
        }

    var musicApps: List<String>
        get() = sp.getString("musicApps", "")!!.split('\n').filter { it.isNotEmpty() }
        set(v) = sp.edit { putString("musicApps", v.joinToString("\n")) }

    var mediaPlacement: MediaPlacement
        get() = MediaPlacement.valueOf(sp.getString("mediaPlacement", MediaPlacement.BELOW.name)!!)
        set(v) = sp.edit { putString("mediaPlacement", v.name) }

    var widgetOffset: Float
        get() = sp.getFloat("widgetOffset", 0f)
        set(v) = sp.edit { putFloat("widgetOffset", v) }

    var clockSize: Float
        get() = sp.getFloat("clockSize", 1f)
        set(v) = sp.edit { putFloat("clockSize", v) }

    var dateSize: Float
        get() = sp.getFloat("dateSize", 1f)
        set(v) = sp.edit { putFloat("dateSize", v) }

    var eventSize: Float
        get() = sp.getFloat("eventSize", 1f)
        set(v) = sp.edit { putFloat("eventSize", v) }

    var mediaSize: Float
        get() = sp.getFloat("mediaSize", 1f)
        set(v) = sp.edit { putFloat("mediaSize", v) }

    var artSize: Float
        get() = sp.getFloat("artSize", 1f)
        set(v) = sp.edit { putFloat("artSize", v) }

    var favoritesGap: Float
        get() = sp.getFloat("favoritesGap", DefaultFavoritesGap)
        set(v) = sp.edit { putFloat("favoritesGap", v) }

    var favoriteIconSize: Float
        get() = sp.getFloat("favoriteIconSize", 1f)
        set(v) = sp.edit { putFloat("favoriteIconSize", v) }

    var favoriteLabelSize: Float
        get() = sp.getFloat("favoriteLabelSize", 1f)
        set(v) = sp.edit { putFloat("favoriteLabelSize", v) }

    var searchLaunches: Map<String, Int>
        get() = sp.getString("searchLaunches", "")!!.split('\n').filter { it.isNotEmpty() }
            .associate { line -> line.split('\t').let { it[0] to it[1].toInt() } }
        set(v) = sp.edit { putString("searchLaunches", v.entries.joinToString("\n") { "${it.key}\t${it.value}" }) }

    var suggestUsed: Boolean
        get() = sp.getBoolean("suggestUsed", false)
        set(v) = sp.edit { putBoolean("suggestUsed", v) }

    var sortByUsage: Boolean
        get() = sp.getBoolean("sortByUsage", true)
        set(v) = sp.edit { putBoolean("sortByUsage", v) }

    var noSuggest: Set<String>
        get() = sp.getStringSet("noSuggest", emptySet())!!.toSet()
        set(v) = sp.edit { putStringSet("noSuggest", v) }

    var listFont: ListFont
        get() = ListFont.valueOf(sp.getString("listFont", ListFont.MANROPE.name)!!)
        set(v) = sp.edit { putString("listFont", v.name) }

    var iconBadge: Boolean
        get() = sp.getBoolean("iconBadge", false)
        set(v) = sp.edit { putBoolean("iconBadge", v) }

    var ink: Int?
        get() = sp.getString("ink", "")!!.ifEmpty { null }?.toLong(16)?.toInt()
        set(v) = sp.edit { putString("ink", v?.let { Integer.toHexString(it) }.orEmpty()) }

    var wallpaper: Wallpaper?
        get() = sp.getString("wallpaper", "")!!.ifEmpty { null }?.let(Wallpaper::valueOf)
        set(v) = sp.edit { putString("wallpaper", v?.name.orEmpty()) }

    var wallpaperFile: String?
        get() = sp.getString("wallpaperFile", null)
        set(v) = sp.edit { putString("wallpaperFile", v) }

    var bouquet: BouquetStyle?
        get() = sp.getString("bouquet", "")!!.ifEmpty { null }?.let(BouquetStyle::valueOf)
        set(v) = sp.edit { putString("bouquet", v?.name.orEmpty()) }

    var flowers: Flowers
        get() = Flowers.valueOf(sp.getString("flowers", Flowers.LYS.name)!!)
        set(v) = sp.edit { putString("flowers", v.name) }

    var themeName: String?
        get() = sp.getString("themeName", null)
        set(v) = sp.edit { putString("themeName", v) }

    var myThemes: List<Theme>
        get() = JSONArray(sp.getString("myThemes", "[]")).let { a -> (0 until a.length()).map { Theme.fromJson(a.getJSONObject(it)) } }
        set(v) = sp.edit { putString("myThemes", JSONArray(v.map { it.toJson() }).toString()) }

    var themeHistory: List<ThemeSnapshot>
        get() = JSONArray(sp.getString("themeHistory", "[]")).let { a -> (0 until a.length()).map { ThemeSnapshot.fromJson(a.getJSONObject(it)) } }
        set(v) = sp.edit { putString("themeHistory", JSONArray(v.map { it.toJson() }).toString()) }

    var musicCloud: Boolean
        get() = sp.getBoolean("musicCloud", true)
        set(v) = sp.edit { putBoolean("musicCloud", v) }

    var musicBackground: MusicBackground
        get() = MusicBackground.valueOf(sp.getString("musicBackground", MusicBackground.CLOUD.name)!!)
        set(v) = sp.edit { putString("musicBackground", v.name) }

    var appPopup: Boolean
        get() = sp.getBoolean("appPopup", true)
        set(v) = sp.edit { putBoolean("appPopup", v) }

    var smartCalc: Boolean
        get() = sp.getBoolean("smartCalc", true)
        set(v) = sp.edit { putBoolean("smartCalc", v) }

    var smartContacts: Boolean
        get() = sp.getBoolean("smartContacts", true)
        set(v) = sp.edit { putBoolean("smartContacts", v) }

    var smartActions: Boolean
        get() = sp.getBoolean("smartActions", true)
        set(v) = sp.edit { putBoolean("smartActions", v) }

    var contactsAsked: Boolean
        get() = sp.getBoolean("contactsAsked", false)
        set(v) = sp.edit { putBoolean("contactsAsked", v) }

    var sleepOn: Boolean
        get() = sp.getBoolean("sleepOn", false)
        set(v) = sp.edit { putBoolean("sleepOn", v) }

    var sleepStart: Int
        get() = sp.getInt("sleepStart", 23 * 60)
        set(v) = sp.edit { putInt("sleepStart", v) }

    var sleepEnd: Int
        get() = sp.getInt("sleepEnd", 7 * 60)
        set(v) = sp.edit { putInt("sleepEnd", v) }

    var sleepApps: List<String>
        get() = sp.getString("sleepApps", "")!!.split('\n').filter { it.isNotEmpty() }
        set(v) = sp.edit { putString("sleepApps", v.joinToString("\n")) }

    var wallpaperId: Int
        get() = sp.getInt("wallpaperId", 0)
        set(v) = sp.edit { putInt("wallpaperId", v) }

    var allowRotation: Boolean
        get() = sp.getBoolean("allowRotation", false)
        set(v) = sp.edit { putBoolean("allowRotation", v) }

    var flowerClock: Boolean
        get() = sp.getBoolean("flowerClock", false)
        set(v) = sp.edit { putBoolean("flowerClock", v) }

    var wiltOn: Boolean
        get() = sp.getBoolean("wiltOn", true)
        set(v) = sp.edit { putBoolean("wiltOn", v) }

    var wiltMinutes: Int
        get() = sp.getInt("wiltMinutes", 120)
        set(v) = sp.edit { putInt("wiltMinutes", v) }

    var socialApps: List<String>
        get() = sp.getString("socialApps", "")!!.split('\n').filter { it.isNotEmpty() }
        set(v) = sp.edit { putString("socialApps", v.joinToString("\n")) }

    var socialRemoved: List<String>
        get() = sp.getString("socialRemoved", "")!!.split('\n').filter { it.isNotEmpty() }
        set(v) = sp.edit { putString("socialRemoved", v.joinToString("\n")) }

    fun export(): JSONObject = JSONObject().apply {
        sp.all.filterKeys { it != "calendarAsked" && it != "contactsAsked" && it != "wallpaperId" }.forEach { (key, value) ->
            put(
                key,
                when (value) {
                    is String -> JSONObject().put("type", "string").put("value", value)
                    is Boolean -> JSONObject().put("type", "boolean").put("value", value)
                    is Float -> JSONObject().put("type", "float").put("value", value.toDouble())
                    is Int -> JSONObject().put("type", "int").put("value", value)
                    is Long -> JSONObject().put("type", "long").put("value", value)
                    is Set<*> -> JSONObject().put("type", "set").put("value", JSONArray(value.toList()))
                    else -> error("Type de réglage inconnu pour $key")
                },
            )
        }
    }

    fun import(values: JSONObject) {
        val asked = calendarAsked
        val askedContacts = contactsAsked
        sp.edit(commit = true) {
            clear()
            putBoolean("calendarAsked", asked)
            putBoolean("contactsAsked", askedContacts)
            values.keys().forEach { key ->
                val entry = values.getJSONObject(key)
                when (entry.getString("type")) {
                    "string" -> putString(key, entry.getString("value"))
                    "boolean" -> putBoolean(key, entry.getBoolean("value"))
                    "float" -> putFloat(key, entry.getDouble("value").toFloat())
                    "int" -> putInt(key, entry.getInt("value"))
                    "long" -> putLong(key, entry.getLong("value"))
                    "set" -> entry.getJSONArray("value").let { a -> putStringSet(key, (0 until a.length()).map(a::getString).toSet()) }
                    else -> throw JSONException("Type de réglage inconnu pour $key")
                }
            }
        }
    }

    var calendarAsked: Boolean
        get() = sp.getBoolean("calendarAsked", false)
        set(v) = sp.edit { putBoolean("calendarAsked", v) }
}

private const val SEP = ";"

const val DefaultFavoritesGap = 20f
const val MinFavoriteSize = 0.7f
const val MaxFavoriteSize = 2f

data class Folder(val id: String, val name: String, val apps: List<String>, val inList: Boolean, val icon: String? = null)

enum class IconStyle(val label: String) { MONO("Au trait"), COLOR("En couleur"), NONE("Aucune") }

enum class ClockStyle(val label: String, val font: Int? = null, val size: Int = 0) {
    RELIEF("Relief"),
    BOLD("Gras"),
    THIN("Fin"),
    CAVIAR("Quicksand", R.font.clock_quicksand_light, 83),
    CREATO("Creato", R.font.clock_creato_thin, 80),
    BUTLER("Bellefair", R.font.clock_bellefair, 85),
    BODONI("Bodoni", R.font.clock_libre_bodoni_bold, 65),
    GROTESK("Hanken", R.font.clock_hanken_grotesk, 74),
    COOLVETICA("Archivo", R.font.clock_archivo, 84),
    BEBAS("Bebas", R.font.bebas_neue, 100),
    DUNE("Dune", R.font.clock_dune_rise, 64),
    NEUROPOL("Neuropol", R.font.clock_neuropol, 56),
    NASA("Audiowide", R.font.clock_audiowide, 58),
    NK57("NK57", R.font.clock_nk57, 80),
    SONO("Sono", R.font.clock_sono_light, 64),
    DIGITAL("Digital", R.font.clock_dseg7, 60),
    LCD("LCD", R.font.clock_dseg14_italic, 64),
    MATRIX("Matrix", R.font.clock_doto, 63),
    FRESHMAN("Holtwood", R.font.clock_holtwood_one_sc, 73),
    MONOTON("Monoton", R.font.clock_monoton, 66),
    SILKSCREEN("Silkscreen", R.font.clock_silkscreen, 65),
    SAIRA_STENCIL("Saira Stencil One", R.font.clock_saira_stencil_one, 80),
    MAJOR_MONO("Major Mono Display", R.font.clock_major_mono_display, 57),
    CAVEAT("Caveat", R.font.clock_caveat, 94),
    MICHROMA("Michroma", R.font.clock_michroma, 52),
    POIRET("Poiret One", R.font.clock_poiret_one, 75),
    BUNGEE_OUTLINE("Bungee Outline", R.font.clock_bungee_outline, 70),
    VT323("VT323", R.font.clock_vt323, 104),
    SHRIKHAND("Shrikhand", R.font.clock_shrikhand, 71),
}

enum class ListFont(val label: String, val font: Int) {
    MANROPE("Manrope", R.font.manrope),
    GROTESK("Hanken", R.font.clock_hanken_grotesk),
    CAVIAR("Quicksand", R.font.clock_quicksand_light),
    BUTLER("Bellefair", R.font.clock_bellefair),
    CREATO("Creato", R.font.clock_creato_thin),
    SONO("Sono", R.font.clock_sono_light),
    COOLVETICA("Archivo", R.font.clock_archivo),
    NK57("NK57", R.font.clock_nk57),
}

enum class Wallpaper(val label: String, val res: Int, val rotating: Int? = null) {
    PAPIER("Papier", R.drawable.wall_papier, R.drawable.wall_papier_rotation),
    NUIT("Nuit", R.drawable.wall_nuit, R.drawable.wall_nuit_rotation),
    AUBE("Aube", R.drawable.wall_aube, R.drawable.wall_aube_rotation),
    SABLE("Sable", R.drawable.wall_sable, R.drawable.wall_sable_rotation),
    OCEAN("Océan", R.drawable.wall_ocean, R.drawable.wall_ocean_rotation),
    RETRO("Rétro", R.drawable.wall_retro, R.drawable.wall_retro_rotation),
    BLANC("Blanc", R.drawable.wall_blanc),
    NOIR("Noir", R.drawable.wall_noir),
    CREME("Crème", R.drawable.wall_creme),
}

/** Image carrée pour un accueil qui tourne : Android en montre le centre, en portrait comme en paysage. */
fun Wallpaper.resFor(rotates: Boolean): Int = rotating?.takeIf { rotates } ?: res

data class Theme(
    val name: String,
    val wallpaper: Wallpaper?,
    val clock: ClockStyle,
    val font: ListFont,
    val icons: IconStyle,
    val badge: Boolean,
    val ink: Int?,
    val wallpaperFile: String? = null,
    val garden: BouquetStyle? = null,
    val flowers: Flowers = Flowers.LYS,
) {
    val wallFile: File? get() = wallpaperFile?.let(::File)?.takeIf(File::exists)

    fun toJson(): JSONObject = JSONObject()
        .put("name", name)
        .put("wallpaper", wallpaper?.name.orEmpty())
        .put("clock", clock.name)
        .put("font", font.name)
        .put("icons", icons.name)
        .put("badge", badge)
        .put("ink", ink?.let { Integer.toHexString(it) }.orEmpty())
        .put("wallpaperFile", wallpaperFile.orEmpty())
        .put("garden", garden?.name.orEmpty())
        .put("flowers", flowers.name)

    companion object {
        fun fromJson(o: JSONObject) = Theme(
            name = o.getString("name"),
            wallpaper = o.getString("wallpaper").ifEmpty { null }?.let(Wallpaper::valueOf),
            clock = ClockStyle.valueOf(o.getString("clock")),
            font = ListFont.valueOf(o.getString("font")),
            icons = IconStyle.valueOf(o.getString("icons")),
            badge = o.getBoolean("badge"),
            ink = o.getString("ink").ifEmpty { null }?.toLong(16)?.toInt(),
            wallpaperFile = o.optString("wallpaperFile").ifEmpty { null },
            garden = o.optString("garden").ifEmpty { null }?.let(BouquetStyle::valueOf),
            flowers = Flowers.valueOf(o.optString("flowers", Flowers.LYS.name)),
        )
    }
}

data class ThemeSnapshot(val theme: Theme, val until: Long) {
    fun toJson(): JSONObject = JSONObject().put("theme", theme.toJson()).put("until", until)

    companion object {
        fun fromJson(o: JSONObject) = ThemeSnapshot(Theme.fromJson(o.getJSONObject("theme")), o.getLong("until"))
    }
}

val ReadyThemes = listOf(
    Theme("Papier", Wallpaper.PAPIER, ClockStyle.THIN, ListFont.MANROPE, IconStyle.MONO, false, 0xFF111111.toInt()),
    Theme("Nuit", Wallpaper.NUIT, ClockStyle.GROTESK, ListFont.GROTESK, IconStyle.MONO, false, 0xFFFFFFFF.toInt()),
    Theme("Aube", Wallpaper.AUBE, ClockStyle.BUTLER, ListFont.BUTLER, IconStyle.MONO, false, 0xFF4A2E26.toInt()),
    Theme("Sable", Wallpaper.SABLE, ClockStyle.BODONI, ListFont.CAVIAR, IconStyle.MONO, false, 0xFF2F2B28.toInt()),
    Theme("Océan", Wallpaper.OCEAN, ClockStyle.BEBAS, ListFont.MANROPE, IconStyle.MONO, true, 0xFFFFFFFF.toInt()),
    Theme("Rétro", Wallpaper.RETRO, ClockStyle.MATRIX, ListFont.NK57, IconStyle.MONO, false, 0xFF39FF6A.toInt()),
    Theme("Blanc", Wallpaper.BLANC, ClockStyle.THIN, ListFont.MANROPE, IconStyle.MONO, false, 0xFF000000.toInt()),
    Theme("Noir", Wallpaper.NOIR, ClockStyle.THIN, ListFont.MANROPE, IconStyle.MONO, false, 0xFFFFFFFF.toInt()),
    Theme("Jardin nuit", Wallpaper.NOIR, ClockStyle.BUTLER, ListFont.BUTLER, IconStyle.MONO, false, 0xFFFFFFFF.toInt(), garden = BouquetStyle.NUIT),
    Theme("Jardin jour", Wallpaper.BLANC, ClockStyle.BUTLER, ListFont.BUTLER, IconStyle.MONO, false, 0xFF1A1A1A.toInt(), garden = BouquetStyle.JOUR),
    Theme("Roses", Wallpaper.NOIR, ClockStyle.BODONI, ListFont.BUTLER, IconStyle.MONO, false, 0xFFFFFFFF.toInt(), garden = BouquetStyle.NUIT, flowers = Flowers.ROSES),
    Theme("Tournesols", Wallpaper.NOIR, ClockStyle.GROTESK, ListFont.GROTESK, IconStyle.MONO, false, 0xFFFFFFFF.toInt(), garden = BouquetStyle.NUIT, flowers = Flowers.TOURNESOLS),
    Theme("Coquelicots", Wallpaper.BLANC, ClockStyle.THIN, ListFont.MANROPE, IconStyle.MONO, false, 0xFF1A1A1A.toInt(), garden = BouquetStyle.JOUR, flowers = Flowers.COQUELICOTS),
    Theme("Tulipes", Wallpaper.BLANC, ClockStyle.BUTLER, ListFont.BUTLER, IconStyle.MONO, false, 0xFF1A1A1A.toInt(), garden = BouquetStyle.JOUR, flowers = Flowers.TULIPES),
    Theme("Marguerites", Wallpaper.NOIR, ClockStyle.CAVIAR, ListFont.CAVIAR, IconStyle.MONO, false, 0xFFFFFFFF.toInt(), garden = BouquetStyle.NUIT, flowers = Flowers.MARGUERITES),
    Theme("Dahlias", Wallpaper.NOIR, ClockStyle.BUTLER, ListFont.BUTLER, IconStyle.MONO, false, 0xFFFFFFFF.toInt(), garden = BouquetStyle.NUIT, flowers = Flowers.DAHLIAS),
    Theme("Jardin de curé", Wallpaper.NOIR, ClockStyle.BUTLER, ListFont.BUTLER, IconStyle.MONO, false, 0xFFFFFFFF.toInt(), garden = BouquetStyle.NUIT, flowers = Flowers.CURE),
    Theme("Jardin blanc", Wallpaper.NOIR, ClockStyle.THIN, ListFont.MANROPE, IconStyle.MONO, false, 0xFFFFFFFF.toInt(), garden = BouquetStyle.NUIT, flowers = Flowers.BLANC),
    Theme("Bord de champ", Wallpaper.BLANC, ClockStyle.BODONI, ListFont.CAVIAR, IconStyle.MONO, false, 0xFF1A1A1A.toInt(), garden = BouquetStyle.JOUR, flowers = Flowers.CHAMP),
    Theme("Muret fleuri", Wallpaper.NOIR, ClockStyle.BODONI, ListFont.BUTLER, IconStyle.MONO, false, 0xFFFFFFFF.toInt(), garden = BouquetStyle.NUIT, flowers = Flowers.MURET),
)

enum class MusicBackground(val label: String, val hint: String) {
    CLOUD("Nuage", "Nuage aux couleurs de la pochette"),
    FLOWING("Pochette animée", "Les couleurs de la pochette coulent et se mélangent, comme dans Tashu Player"),
}

enum class MediaPlacement(val label: String) { BELOW("En dessous"), BESIDE("À droite") }
