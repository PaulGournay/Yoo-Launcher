package com.perso.launcher

import android.service.notification.NotificationListenerService
import androidx.compose.runtime.Composable

object Flavor {
    val listenerClass: Class<out NotificationListenerService>? = MediaListener::class.java
    val updates = false
    val listener: NotificationListenerService? get() = MediaListener.instance
}

@Composable
fun UpdateRow(vm: LauncherViewModel) {}
