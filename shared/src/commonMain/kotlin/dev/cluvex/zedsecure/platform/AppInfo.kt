package dev.cluvex.zedsecure.platform

import kotlin.concurrent.Volatile
import kotlin.random.Random

object AppInfo {
    @Volatile
    var versionName: String = "3.2.1"

    /**
     * Brand/panel page shown by the "Account" tab. Blank keeps the tab in its
     * "not configured" state instead of pointing at someone else's panel.
     */
    @Volatile
    var accountUrl: String = "https://id.kraltech.ir"

    val userAgent: String get() = "ZedSecure/$versionName"
}

/**
 * The invite token from a tapped link. Android hands it to the app before the
 * account tab exists, so it waits here until the tab reads it.
 */
object PendingInvite {
    @Volatile
    var token: String? = null
}

object DeviceIdentity {
    @Volatile
    var id: String = ""
}

internal fun newId(): String = buildString {
    val hex = "0123456789abcdef"
    repeat(32) { append(hex[Random.nextInt(16)]) }
}
