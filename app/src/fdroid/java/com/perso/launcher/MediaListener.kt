package com.perso.launcher

import android.service.notification.NotificationListenerService

class MediaListener : NotificationListenerService() {
    override fun onListenerConnected() {
        instance = this
    }

    override fun onListenerDisconnected() {
        instance = null
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object {
        var instance: MediaListener? = null
            private set
    }
}
