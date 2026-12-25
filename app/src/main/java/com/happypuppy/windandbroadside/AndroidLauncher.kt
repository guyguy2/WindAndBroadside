package com.happypuppy.windandbroadside

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.badlogic.gdx.backends.android.AndroidApplication
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration
import com.happypuppy.windandbroadside.sim.SafeAreaInsetsSource
import com.happypuppy.windandbroadside.sim.SafeAreaPixelInsets
import com.happypuppy.windandbroadside.ui.AppBuildInfo

class AndroidLauncher : AndroidApplication() {
    @Volatile
    private var firstFrameRendered: Boolean = false

    @Volatile
    private var cachedSystemReducedMotion: Boolean = false

    @Volatile
    private var safeInsetLeftPx: Int = 0

    @Volatile
    private var safeInsetRightPx: Int = 0

    @Volatile
    private var safeInsetTopPx: Int = 0

    @Volatile
    private var safeInsetBottomPx: Int = 0

    private val safeAreaInsetsSource = SafeAreaInsetsSource { out: SafeAreaPixelInsets ->
        out.set(safeInsetLeftPx, safeInsetRightPx, safeInsetTopPx, safeInsetBottomPx)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        val splashStartMs = SystemClock.uptimeMillis()
        splashScreen.setKeepOnScreenCondition {
            !firstFrameRendered && (SystemClock.uptimeMillis() - splashStartMs) < SPLASH_MAX_HOLD_MS
        }
        super.onCreate(savedInstanceState)
        refreshSystemReducedMotion()
        configureEdgeToEdgeSystemBars()
        val config = AndroidApplicationConfiguration().apply {
            useAccelerometer = false
            useCompass = false
            useImmersiveMode = true
        }
        initialize(
            WindBroadsideGdxGame(
                buildInfo = readBuildInfo(),
                safeAreaInsetsSource = safeAreaInsetsSource,
                onRateApp = { openPlayStore() },
                onOpenPrivacy = { openPrivacyPolicy() },
                onFirstFrameRendered = { firstFrameRendered = true },
            ),
            config,
        )
        installWindowInsetsListener()
    }

    private fun installWindowInsetsListener() {
        val decor = window?.decorView ?: return
        decor.setOnApplyWindowInsetsListener { view, insets ->
            updateSafeInsets(insets)
            view.onApplyWindowInsets(insets)
        }
        decor.rootWindowInsets?.let { updateSafeInsets(it) }
        decor.requestApplyInsets()
    }

    private fun updateSafeInsets(insets: WindowInsets) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val cutout = insets.getInsets(WindowInsets.Type.displayCutout())
            val gestures = insets.getInsets(WindowInsets.Type.mandatorySystemGestures())
            safeInsetLeftPx = maxOf(cutout.left, 0)
            safeInsetRightPx = maxOf(cutout.right, 0)
            safeInsetTopPx = maxOf(cutout.top, 0)
            safeInsetBottomPx = maxOf(cutout.bottom, gestures.bottom)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val cutout = insets.displayCutout
            safeInsetLeftPx = cutout?.safeInsetLeft ?: 0
            safeInsetRightPx = cutout?.safeInsetRight ?: 0
            safeInsetTopPx = cutout?.safeInsetTop ?: 0
            safeInsetBottomPx = cutout?.safeInsetBottom ?: 0
        }
    }

    override fun onResume() {
        super.onResume()
        refreshSystemReducedMotion()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            refreshSystemReducedMotion()
            configureEdgeToEdgeSystemBars()
        }
    }

    private fun configureEdgeToEdgeSystemBars() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.apply {
                setSystemBarsAppearance(
                    0,
                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                        WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
                )
                systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                )
        }
    }

    private fun openPlayStore() {
        runOnUiThread {
            val marketIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("market://details?id=$packageName"),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                startActivity(marketIntent)
            } catch (_: ActivityNotFoundException) {
                openBrowserUrl("https://play.google.com/store/apps/details?id=$packageName")
            }
        }
    }

    private fun openPrivacyPolicy() {
        runOnUiThread {
            if (isFinishing || isDestroyed) return@runOnUiThread
            openBrowserUrl("https://guyguy2.github.io/WindAndBroadside/privacy.html")
        }
    }

    private fun openBrowserUrl(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            // No browser installed on device; ignore safely.
        }
    }

    private fun readBuildInfo(): AppBuildInfo {
        val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0)
        }
        val vName = pkgInfo.versionName ?: "1.0.0"
        val vCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            pkgInfo.versionCode.toLong()
        }
        return AppBuildInfo(
            versionName = vName,
            versionCode = vCode,
            systemReducedMotion = cachedSystemReducedMotion,
            systemReducedMotionProvider = { cachedSystemReducedMotion },
        )
    }

    private fun refreshSystemReducedMotion() {
        cachedSystemReducedMotion = readSystemReducedMotion()
    }

    private fun readSystemReducedMotion(): Boolean {
        val animScale = try {
            Settings.Global.getFloat(
                contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1.0f,
            )
        } catch (_: Exception) {
            1.0f
        }
        return animScale == 0f
    }

    companion object {
        private const val SPLASH_MAX_HOLD_MS = 1_200L
    }
}
