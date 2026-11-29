package com.salahview.tv.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.salahview.tv.system.HomeAppToggle
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    /** Clock / time-zone changes: rebuild time-zone dependent state immediately. */
    private val timeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = vm.onClockChanged()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // Always-on display: keep the panel awake while SalahView is in front.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        HomeAppToggle.apply(this, vm.settingsRepo.current.kiosk.offerAsHomeApp)

        setContent { SalahViewRoot(vm, onExit = { finish() }) }

        // Window brightness where the platform honours it (many TV boxes ignore it; the
        // dashboard additionally applies a dimming layer, so both paths are covered).
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(vm.effectiveSettings, vm.frame) { s, f ->
                    val night = f?.state?.isNight == true
                    s.display.brightness * if (night) s.night.brightness else 1f
                }.distinctUntilChanged().collect { b ->
                    window.attributes = window.attributes.apply {
                        screenBrightness = if (b >= 0.999f) WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE else b.coerceIn(0.05f, 1f)
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
        }
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(timeReceiver, filter, RECEIVER_NOT_EXPORTED) else registerReceiver(timeReceiver, filter)
        vm.onClockChanged() // recalculate from the current clock after any sleep/resume
        vm.admin.refreshAddress()
    }

    override fun onStop() {
        runCatching { unregisterReceiver(timeReceiver) }
        vm.settingsRepo.flush()
        super.onStop()
    }
}
