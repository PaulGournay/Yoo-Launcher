package com.perso.launcher

import android.content.Context
import androidx.core.content.edit

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("launcher", Context.MODE_PRIVATE)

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

    var calendarAsked: Boolean
        get() = sp.getBoolean("calendarAsked", false)
        set(v) = sp.edit { putBoolean("calendarAsked", v) }
}

private const val SEP = ";"

data class Folder(val id: String, val name: String, val apps: List<String>, val inList: Boolean, val icon: String? = null)

enum class IconStyle(val label: String) { MONO("Au trait"), COLOR("En couleur"), NONE("Aucune") }

enum class ClockStyle(val label: String) { RELIEF("Relief"), BOLD("Gras"), THIN("Fin") }
