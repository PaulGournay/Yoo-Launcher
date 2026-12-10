package com.perso.launcher

import android.service.notification.NotificationListenerService

object Flavor {
    val listenerClass: Class<out NotificationListenerService>? = MediaListener::class.java
    val updates = true
    val listener: NotificationListenerService? get() = MediaListener.instance
    const val apkPrefix = "YooLauncher-complet-"
}
