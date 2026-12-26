package dev.cluvex.zedsecure

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import android.util.Log
import java.io.File
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.svg.SvgDecoder
import dev.cluvex.zedsecure.core.XrayController
import dev.cluvex.zedsecure.core.platform.LocaleManager
import dev.cluvex.zedsecure.data.settings.SettingsRepository
import dev.cluvex.zedsecure.di.AppContainer

class ZedSecureApp : Application(), SingletonImageLoader.Factory {
    lateinit var container: AppContainer
        private set

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LocaleManager.wrap(base, SettingsRepository.readLanguageTag(base)))
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        LocaleManager.reassert(SettingsRepository.readLanguageTag(this))
    }

    override fun onCreate() {
        super.onCreate()
        installCrashLogger()
        dev.cluvex.zedsecure.core.PlatformHttpGuard.install()

        container = AppContainer(this)
        runCatching {
            dev.cluvex.zedsecure.core.PanelAlertScheduler.sync(
                this,
                !container.configRepository.getExtra("panel.cookie").isNullOrBlank(),
            )
        }

        XrayController.warmUp(this)
        runCatching {
            getSystemService(android.app.NotificationManager::class.java)
                ?.cancel(dev.cluvex.zedsecure.core.VpnNotifications.NOTIFICATION_ID)
        }
        runCatching { dev.cluvex.zedsecure.core.Ikev2Controller.reconcileAtLaunch(this) }
    }

    /** Writes the last startup crash to Logcat and to a file, so a blind crash can be reported. */
    private fun installCrashLogger() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                val text = buildString {
                    appendLine("Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                    appendLine("Device: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}, API ${android.os.Build.VERSION.SDK_INT}")
                    appendLine(Log.getStackTraceString(error))
                }
                Log.e("ZedSecure", text)
                val dir = getExternalFilesDir(null) ?: filesDir
                File(dir, "crash-last.txt").writeText(text)
            }
            previous?.uncaughtException(thread, error)
        }
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory())
                add(SvgDecoder.Factory())
            }
            .build()
}
