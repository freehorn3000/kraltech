package dev.cluvex.zedsecure.ui.platform

import androidx.compose.runtime.staticCompositionLocalOf
import dev.cluvex.zedsecure.data.assets.GeoAssets
import dev.cluvex.zedsecure.data.update.Distribution
import dev.cluvex.zedsecure.data.update.GitHubReleases

/** Raised when the user must allow this app to install apps before the update can start. */
class InstallPermissionRequired : Exception("install permission required")

data class LiveStats(

    val cpuPercent: Float? = null,

    val coreCount: Int = 1,

    val memoryBytes: Long? = null,

    val threads: Int? = null,

    val tempC: Float? = null,

    val thermalHeadroom: Float? = null,

    val batteryPercent: Int? = null,
    val charging: Boolean = false,

    val currentMilliAmps: Int? = null,

    val thermalStatus: Int? = null,

    val processUptimeMs: Long? = null,
)

interface Platform {
    fun copyToClipboard(text: String)
    fun readClipboard(): String?
    fun shareText(text: String)
    fun openUri(url: String)

    val supportsBiometric: Boolean get() = false

    fun authenticateBiometric(title: String, subtitle: String, onResult: (Boolean) -> Unit) {
        onResult(false)
    }

    /** Protects a secret (such as a saved password) while it is stored on the device. */
    fun encryptSecret(value: String): String = value

    /** Restores a secret protected by [encryptSecret]. Returns an empty string on failure. */
    fun decryptSecret(value: String): String = value

    fun toast(message: String)

    fun shareFiles(files: List<Pair<String, ByteArray>>) {}

    fun saveFile(name: String, mime: String, bytes: ByteArray) {}

    fun liveStats(): LiveStats = LiveStats()

    val isComputer: Boolean get() = false

    fun cryptoAcceleration(): String = ""

    fun installedApps(): List<InstalledApp> = emptyList()

    fun appIcon(packageName: String): ByteArray? = null

    fun scanQrCode(onResult: (String?) -> Unit) { onResult(null) }

    fun scanQrFromImage(onResult: (String?) -> Unit) { onResult(null) }

    val supportsQrScan: Boolean get() = false

    val supportsSystemProxy: Boolean get() = false

    val supportsSniSpoof: Boolean get() = true

    val supportsTun: Boolean get() = true

    val choosesTunEngine: Boolean get() = true

    val isMac: Boolean get() = false

    val supportsNetworkTypeRules: Boolean get() = false

    val automaticRendering: AutomaticRendering? get() = null

    fun lanIpv4Addresses(): List<String> = emptyList()

    val supportsPerAppProxy: Boolean get() = false

    val adminAccess: AdminAccess? get() = null

    val supportsDynamicColor: Boolean get() = false

    val hasStatusNotification: Boolean get() = false

    val simCountry: String? get() = null

    val mobileNetworkCountry: String? get() = null

    val geoAssets: GeoAssets? get() = null

    suspend fun pickFileBytes(): FilePick? = null

    val droppedFiles: kotlinx.coroutines.flow.StateFlow<List<FilePick>> get() = noDrops

    fun takeDroppedFiles(): List<FilePick> = emptyList()

    suspend fun pickProgram(): String? = null

    val dnsScanner: dev.cluvex.zedsecure.scan.ScanBackend? get() = null

    val rootScanner: dev.cluvex.zedsecure.scan.ScanBackend? get() = null

    fun hasRoot(): Boolean = false

    val tunnelTester: dev.cluvex.zedsecure.scan.TunnelTester? get() = null

    val aetherTools: dev.cluvex.zedsecure.core.AetherTools? get() = null

    fun systemDnsServers(): List<String> = emptyList()

    fun otherVpnActive(): Boolean = false

    val networkLabel: String? get() = null

    val geoipFile: String? get() = null

    val isIgnoringBatteryOptimizations: Boolean get() = true

    val supportsBatteryOptimization: Boolean get() = false

    fun openBatteryOptimizationSettings() {}

    val distribution: Distribution get() = Distribution.GitHub

    val deviceAbis: List<String> get() = emptyList()

    fun canInstallUpdate(info: dev.cluvex.zedsecure.data.update.UpdateInfo): Boolean = false

    suspend fun installUpdate(info: dev.cluvex.zedsecure.data.update.UpdateInfo, progress: (Float) -> Unit): Result<Unit> =
        Result.failure(UnsupportedOperationException("updates install from the store on this platform"))

    /** Downloads the update file only, so it can be installed later. */
    suspend fun downloadUpdate(info: dev.cluvex.zedsecure.data.update.UpdateInfo, progress: (Float) -> Unit): Result<Unit> =
        installUpdate(info, progress)

    /** True when the update file of [info] is already downloaded and ready to install. */
    fun isUpdateDownloaded(info: dev.cluvex.zedsecure.data.update.UpdateInfo): Boolean = false

    /** Installs an update file that was downloaded earlier by [downloadUpdate]. */
    suspend fun installDownloadedUpdate(info: dev.cluvex.zedsecure.data.update.UpdateInfo): Result<Unit> =
        installUpdate(info) { }

    fun openStorePage() {
        openUri(
            if (distribution == Distribution.PlayStore) dev.cluvex.zedsecure.data.update.PlayStore.WEB_URL
            else GitHubReleases.PROJECT_URL,
        )
    }

    /** True when the platform can post account alerts as system notifications. */
    val supportsAccountAlerts: Boolean get() = false

    fun hasAlertPermission(): Boolean = true

    fun requestAlertPermission() {}

    fun openAlertSettings() {}

    fun notifyAccountAlert(id: String, title: String, body: String, imageUrl: String = "") {}

    /** Shows the wallet top-up promo notification at most once per day. */
    fun notifyWalletPromoIfDue() {}

    /** Starts or stops the periodic background check for account alerts. */
    fun syncBackgroundAlerts(enabled: Boolean) {}

    /** True when the platform can read the login code from an incoming SMS. */
    val supportsSmsCode: Boolean get() = false

    fun hasSmsCodePermission(): Boolean = false

    /** Asks for the SMS permission; [onResult] gets true when the app may read messages. */
    fun requestSmsCodePermission(onResult: (Boolean) -> Unit) { onResult(false) }

    /** Waits for an SMS with a six-digit login code; null when nothing arrives in time. */
    suspend fun awaitSmsCode(timeoutMs: Long = 90_000L): String? = null
}

enum class AutomaticRendering { Gpu, SoftwareWindows, SoftwareNvidiaWayland }

interface AdminAccess {
    val remembered: Boolean

    fun setRemembered(on: Boolean): Result<Unit>
}

data class FilePick(val name: String, val bytes: ByteArray)

private val noDrops = kotlinx.coroutines.flow.MutableStateFlow<List<FilePick>>(emptyList())

data class InstalledApp(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
    val iconPng: ByteArray? = null,
)

val LocalPlatform = staticCompositionLocalOf<Platform> {
    error("LocalPlatform not provided — wrap the UI in a Platform provider")
}
