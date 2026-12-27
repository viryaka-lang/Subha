package com.subha.app

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import com.subha.app.data.AppTheme
import com.subha.app.ui.SubhaApp

class MainActivity : ComponentActivity() {
    private val vm: SubhaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        applySystemBars(vm.settings.theme.resolve(systemDark) == AppTheme.Light)
        if (savedInstanceState == null) vm.handleLaunchUri(intent?.data)

        setContent {
            val light = vm.settings.theme.resolve(isSystemInDarkTheme()) == AppTheme.Light
            LaunchedEffect(light) { applySystemBars(light) }
            SubhaApp(vm)
        }
    }

    private fun applySystemBars(light: Boolean) {
        val style = if (light) {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        } else {
            SystemBarStyle.dark(Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        vm.handleLaunchUri(intent.data)
    }

    override fun onResume() {
        super.onResume()
        vm.onResume()
    }

    override fun onStop() {
        super.onStop()
        // The microphone is only ever open while the app is on screen.
        if (!isChangingConfigurations) vm.onLeave()
    }

    /** Optional: volume up counts, volume down undoes (counter tab / focus mode only). */
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (vm.settings.volumeKeys && (vm.tab == Tab.Counter || vm.focusMode)) {
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    if (event.repeatCount == 0) vm.increment()
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    vm.undo()
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }
}
