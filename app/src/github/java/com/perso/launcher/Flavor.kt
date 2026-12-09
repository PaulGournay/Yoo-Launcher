package com.perso.launcher

import android.service.notification.NotificationListenerService
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewModelScope

object Flavor {
    val listenerClass: Class<out NotificationListenerService>? = null
    val updates = true
    val listener: NotificationListenerService? = null
}

@Composable
fun UpdateRow(vm: LauncherViewModel) {
    val context = LocalContext.current
    val state = Updater.state
    val installed = remember { Updater.installedVersion(context) }
    val subtitle = when (state) {
        UpdateState.Idle -> "Version $installed"
        UpdateState.Checking -> "Recherche…"
        UpdateState.UpToDate -> "Tu as la dernière version ($installed)"
        is UpdateState.Available -> "Version ${state.version} disponible"
        is UpdateState.NeedsPermission -> "Autorise Yoo à installer des applis, puis reviens appuyer sur Installer"
        is UpdateState.Downloading -> "Téléchargement de la ${state.version} : ${percent(state.progress)}"
        UpdateState.Installing -> "Installation…"
        is UpdateState.Failed -> state.message
    }
    val busy = state is UpdateState.Checking || state is UpdateState.Downloading || state is UpdateState.Installing
    SettingRow(
        "Chercher une mise à jour",
        subtitle,
        icon = { drawReset(it) },
        trailing = when (state) {
            is UpdateState.Available -> ({ TextButton(onClick = { Updater.install(context, vm.viewModelScope, state.version, state.apkUrl) }) { Text("Installer") } })
            is UpdateState.NeedsPermission -> ({ TextButton(onClick = { Updater.install(context, vm.viewModelScope, state.version, state.apkUrl) }) { Text("Installer") } })
            else -> null
        },
        below = (state as? UpdateState.Downloading)?.let { d -> { LinearProgressIndicator(progress = { d.progress }, modifier = Modifier.fillMaxWidth()) } },
        onClick = if (busy) null else ({ Updater.check(context, vm.viewModelScope) }),
    )
}
