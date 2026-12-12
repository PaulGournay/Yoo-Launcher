package com.perso.launcher

import android.app.WallpaperManager
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val vm: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        // Créer le ViewModel ici : son init écrit des états Compose, interdit dans le snapshot en lecture seule de snapshotFlow.
        val vm = vm
        lifecycleScope.launch {
            snapshotFlow { vm.largeScreen || vm.allowRotation }.collect { rotates ->
                requestedOrientation = if (rotates) ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED else ActivityInfo.SCREEN_ORIENTATION_NOSENSOR
                centerWallpaper(rotates)
            }
        }
        setContent { LauncherScreen(vm) }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (vm.largeScreen || vm.allowRotation) centerWallpaper(true)
    }

    /** Sans décalage demandé, Android montre le bord gauche d'un fond plus large que l'écran : on vise le centre de l'image carrée. */
    private fun centerWallpaper(rotates: Boolean) {
        val token = window.decorView.windowToken ?: return
        val wallpapers = WallpaperManager.getInstance(this)
        if (rotates) wallpapers.setWallpaperOffsets(token, 0.5f, 0.5f) else wallpapers.clearWallpaperOffsets(token)
    }

    override fun onResume() {
        super.onResume()
        vm.onResume()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        vm.homePressed()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) vm.goHome()
        // Une autre appli passe devant pendant un toucher : l'UP peut ne jamais arriver jusqu'à nous.
        vm.touching = false
    }
}
