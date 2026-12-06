package dev.cluvex.zedsecure.data.account

import dev.cluvex.zedsecure.platform.AppInfo
import dev.cluvex.zedsecure.platform.httpJson
import dev.cluvex.zedsecure.platform.httpPostBinary
import dev.cluvex.zedsecure.platform.newId
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

/**
 * Thin client for the iLine panel that backs the "Account" tab.
 *
 * The panel authenticates with cookies: a `GET` on any API path sets `il_csrf`,
 * `POST /api/auth/password` sets the session cookie pair. Every request sends the
 * whole jar back, which is why the jar lives in [PanelSession].
 */
class PanelException(message: String, val code: Int = 0) : Exception(message)

/** Cookie jar kept in the app's key-value store, one panel session per install. */
class PanelSession(
    private val get: (String) -> String?,
    private val put: (String, String?) -> Unit,
) {
    var cookie: String?
        get() = get(KEY_COOKIE)
        set(value) = put(KEY_COOKIE, value)

    var phone: String?
        get() = get(KEY_PHONE)
        set(value) = put(KEY_PHONE, value)

    val signedIn: Boolean get() = !cookie.isNullOrBlank()

    fun clear() {
        put(KEY_COOKIE, null)
        put(KEY_PHONE, null)
    }

    private companion object {
        const val KEY_COOKIE = "panel.cookie"
        const val KEY_PHONE = "panel.phone"
    }
}

data class PanelUser(val phone: String, val name: String?)

data class PanelAccount(
    val hasAccount: Boolean,
    val volumeGb: Double,
    val usedGb: Double,
    val usedPct: Double,
    val daysLeft: Int,
    val hoursLeft: Int,
    val ended: Boolean,
    val live: Boolean,
) {
    val active: Boolean get() = hasAccount && !ended
}

data class PanelSubscription(val has: Boolean, val kind: String, val link: String)

data class PanelOrder(
    val id: String,
    val cardNumber: String?,
    val amountIrial: Long?,
)

data class PanelCatalog(
    val volumes: List<Int>,
    val durations: List<Int>,
    private val prices: Map<String, Long>,
) {
    fun priceIrial(volumeGb: Int, days: Int): Long? = prices["$volumeGb:$days"]

    companion object {
        val EMPTY = PanelCatalog(emptyList(), emptyList(), emptyMap())
    }
}

class PanelClient(
    private val baseUrl: String,
    private val session: PanelSession,
) {
    private val json = Json { ignoreUnknownKeys = true }

    private fun url(path: String): String = baseUrl.trimEnd('/') + path

    private fun csrfToken(): String? = session.cookie
        ?.split(';')
        ?.map { it.trim() }
        ?.firstOrNull { it.startsWith("il_csrf=") }
        ?.substringAfter('=')
        ?.takeIf { it.isNotBlank() }

    private suspend fun call(
        method: String,
        path: String,
        body: String? = null,
    ): JsonObject {
        val headers = buildMap {
            put("Accept", "application/json")
            put("x-requested-with", "iline")
            put("User-Agent", AppInfo.userAgent)
            session.cookie?.takeIf { it.isNotBlank() }?.let { put("Cookie", it) }
            if (body != null) put("Content-Type", "application/json")
            csrfToken()?.let { put("x-csrf-token", it) }
        }
        val response = httpJson(method = method, url = url(path), headers = headers, body = body)
        session.cookie = mergeCookies(session.cookie, response.headers["set-cookie"])
        val payload = runCatching { json.parseToJsonElement(response.body) }.getOrNull()
        val root = payload as? JsonObject
        if (response.code !in 200..299) {
            val message = root?.obj("error")?.str("message", "code")
                ?: "HTTP ${response.code}"
            throw PanelException(message, response.code)
        }
        return root ?: throw PanelException("پاسخ نامعتبر از پنل", response.code)
    }

    /** Sets the CSRF cookie on a fresh jar; harmless when a session already exists. */
    suspend fun warmUp() {
        runCatching { call("GET", "/api/auth/methods") }
    }

    suspend fun login(phone: String, password: String): PanelUser {
        warmUp()
        val digits = phone.filter { it in '0'..'9' }
        call(
            method = "POST",
            path = "/api/auth/password",
            body = buildJsonObject {
                put("phone", digits)
                put("password", password)
            }.toString(),
        )
        val user = me() ?: throw PanelException("شماره یا رمز درست نیست")
        session.phone = digits
        return user
    }

    suspend fun me(): PanelUser? {
        val root = call("GET", "/api/auth/me")
        val user = root.obj("user") ?: return null
        return PanelUser(
            phone = user.str("phone", "mobile").orEmpty(),
            name = user.str("name", "full_name"),
        )
    }

    suspend fun account(): PanelAccount? {
        val root = call("GET", "/api/vpn/account/live")
        val body = root.obj("account") ?: root
        if (body.bool("hasAccount") == false) {
            return PanelAccount(false, 0.0, 0.0, 0.0, 0, 0, ended = true, live = false)
        }
        val has = body.bool("hasAccount") ?: (body.num("volume_gb") != null)
        if (!has) return null
        return PanelAccount(
            hasAccount = true,
            volumeGb = body.num("volume_gb") ?: 0.0,
            usedGb = body.num("used_gb") ?: 0.0,
            usedPct = body.num("used_pct") ?: 0.0,
            daysLeft = (body.num("days_left") ?: 0.0).toInt(),
            hoursLeft = (body.num("hours_left") ?: 0.0).toInt(),
            ended = body.bool("ended") ?: false,
            live = body.bool("live") ?: false,
        )
    }

    suspend fun subscription(): PanelSubscription {
        val root = call("GET", "/api/vpn/subscription")
        val body = root.obj("subscription") ?: root
        return PanelSubscription(
            has = body.bool("has") ?: false,
            kind = body.str("kind").orEmpty(),
            link = body.str("link").orEmpty(),
        )
    }

    suspend fun catalog(): PanelCatalog {
        val root = runCatching { call("GET", "/api/catalog") }.getOrNull() ?: return PanelCatalog.EMPTY
        val settings = root.obj("settings")?.obj("vpn")
        val volumes = settings?.arrayOfInts("volumes").orEmpty()
            .ifEmpty { collectInts(root, "gb") }
        val durations = settings?.arrayOfInts("durations").orEmpty()
            .ifEmpty { collectInts(root, "duration_days") }

        val prices = mutableMapOf<String, Long>()
        collectObjects(root).forEach { item ->
            val gb = item.num("gb", "volumeGb", "volume_gb")?.toInt() ?: return@forEach
            val days = item.num("duration_days", "durationDays", "days")?.toInt() ?: return@forEach
            val price = item.num("price_rial", "priceRial", "price")?.toLong() ?: return@forEach
            prices.getOrPut("$gb:$days") { price }
        }
        return PanelCatalog(
            volumes = volumes.distinct().sorted(),
            durations = durations.distinct().sorted(),
            prices = prices,
        )
    }

    suspend fun createOrder(volumeGb: Int, durationDays: Int, phone: String): PanelOrder {
        val root = call(
            method = "POST",
            path = "/api/orders",
            body = buildJsonObject {
                put("kind", "vpn")
                put("phone", phone.filter { it in '0'..'9' })
                put(
                    "items",
                    JsonArray(
                        listOf(
                            buildJsonObject {
                                put(
                                    "custom",
                                    buildJsonObject {
                                        put("volumeGb", volumeGb)
                                        put("durationDays", durationDays)
                                    },
                                )
                                put("qty", 1)
                            },
                        ),
                    ),
                )
            }.toString(),
        )
        val order = root.obj("order") ?: root
        val payment = order.obj("payment") ?: order.obj("pay")
        return PanelOrder(
            id = order.str("id", "order_id", "code").orEmpty(),
            cardNumber = order.str("card_number", "cardNumber", "card")
                ?: payment?.str("card_number", "cardNumber", "card"),
            amountIrial = order.num("amount", "price", "payable_amount", "total")?.toLong()
                ?: payment?.num("amount", "price")?.toLong(),
        )
    }

    /** Uploads a transfer receipt image and returns the panel's file id. */
    suspend fun uploadReceipt(fileName: String, mime: String, bytes: ByteArray): String {
        val boundary = "----ZedSecure" + newId()
        val safeName = fileName.ifBlank { "receipt.jpg" }.replace("\"", "")
        val head = buildString {
            append("--").append(boundary).append("\r\n")
            append("Content-Disposition: form-data; name=\"file\"; filename=\"").append(safeName).append("\"\r\n")
            append("Content-Type: ").append(mime).append("\r\n\r\n")
        }
        val tail = "\r\n--$boundary--\r\n"
        val body = head.encodeToByteArray() + bytes + tail.encodeToByteArray()

        val headers = buildMap {
            put("Accept", "application/json")
            put("x-requested-with", "iline")
            put("User-Agent", AppInfo.userAgent)
            session.cookie?.takeIf { it.isNotBlank() }?.let { put("Cookie", it) }
            csrfToken()?.let { put("x-csrf-token", it) }
        }
        val response = httpPostBinary(
            url = url("/api/files"),
            headers = headers,
            contentType = "multipart/form-data; boundary=$boundary",
            body = body,
        )
        session.cookie = mergeCookies(session.cookie, response.headers["set-cookie"])
        val root = runCatching { json.parseToJsonElement(response.body) }.getOrNull() as? JsonObject
        if (response.code !in 200..299) {
            val message = root?.obj("error")?.str("message", "code") ?: "HTTP ${response.code}"
            throw PanelException(message, response.code)
        }
        val fileId = root?.obj("file")?.str("id")
            ?: root?.str("id", "fileId", "file_id")
            ?: (root?.get("files") as? JsonArray)?.firstOrNull()?.let { (it as? JsonObject)?.str("id") }
        return fileId?.takeIf { it.isNotBlank() } ?: throw PanelException("شناسهٔ فایل از پنل برنگشت")
    }

    /** Records the card-transfer reference code and the uploaded receipt on the order. */
    suspend fun payOrderCard(orderId: String, refCode: String, fileId: String) {
        call(
            method = "POST",
            path = "/api/orders/$orderId/pay/card",
            body = buildJsonObject {
                put("refCode", refCode)
                put("fileId", fileId)
            }.toString(),
        )
    }

    /** `POST /api/auth/logout` exists on the panel but is best-effort. */
    suspend fun logout() {
        runCatching { call("POST", "/api/auth/logout", body = "{}") }
        session.clear()
    }
}

private fun mergeCookies(jar: String?, setCookie: String?): String? {
    if (setCookie.isNullOrBlank()) return jar
    val merged = linkedMapOf<String, String>()
    fun absorb(raw: String) {
        raw.split(',', ';').forEach { part ->
            val pair = part.trim()
            val name = pair.substringBefore('=', "").trim()
            val value = pair.substringAfter('=', "").trim()
            if (name.isEmpty() || value.isEmpty()) return@forEach
            if (name.lowercase() in COOKIE_ATTRIBUTES) return@forEach
            merged[name] = value
        }
    }
    jar?.let(::absorb)
    absorb(setCookie)
    return merged.entries.joinToString("; ") { "${it.key}=${it.value}" }.takeIf { it.isNotBlank() }
}

private val COOKIE_ATTRIBUTES = setOf(
    "expires", "path", "domain", "httponly", "secure", "samesite", "max-age", "version", "comment",
)

private fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject

private fun JsonObject.str(vararg keys: String): String? = keys.firstNotNullOfOrNull { key ->
    (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() && it != "null" }
}

private fun JsonObject.num(vararg keys: String): Double? = keys.firstNotNullOfOrNull { key ->
    (this[key] as? JsonPrimitive)?.contentOrNull?.toDoubleOrNull()
}

private fun JsonObject.bool(vararg keys: String): Boolean? = keys.firstNotNullOfOrNull { key ->
    when (val raw = (this[key] as? JsonPrimitive)?.contentOrNull) {
        "true", "1" -> true
        "false", "0" -> false
        else -> null
    }
}

private fun JsonObject.arrayOfInts(key: String): List<Int> = (this[key] as? JsonArray)
    ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.toDoubleOrNull()?.toInt() }
    ?: emptyList()

private fun collectObjects(element: JsonElement): List<JsonObject> {
    val out = mutableListOf<JsonObject>()
    fun walk(node: JsonElement) {
        when (node) {
            is JsonObject -> {
                out += node
                node.values.forEach(::walk)
            }
            is JsonArray -> node.forEach(::walk)
            else -> Unit
        }
    }
    walk(element)
    return out
}

private fun collectInts(root: JsonObject, key: String): List<Int> = collectObjects(root)
    .mapNotNull { it.num(key)?.toInt() }
    .distinct()
    .sorted()
