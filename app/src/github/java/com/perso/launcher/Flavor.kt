package com.perso.launcher

import android.service.notification.NotificationListenerService

object Flavor {
    val listenerClass: Class<out NotificationListenerService>? = null
    val updates = true
    val listener: NotificationListenerService? = null
    const val apkPrefix = "YooLauncher-"
}
