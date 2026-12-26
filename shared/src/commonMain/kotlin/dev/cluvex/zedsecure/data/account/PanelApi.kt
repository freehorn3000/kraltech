package dev.cluvex.zedsecure.data.account

import dev.cluvex.zedsecure.platform.AppInfo
import dev.cluvex.zedsecure.platform.HttpTextResponse
import dev.cluvex.zedsecure.platform.httpJson
import dev.cluvex.zedsecure.platform.httpPostBinary
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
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

    /** Panel notice ids that were already shown as a pop-up or a notification. */
    var seenNoticeIds: Set<String>
        get() = get(KEY_SEEN_NOTICES)
            ?.split(',')
            ?.filter { it.isNotBlank() }
            ?.toSet()
            .orEmpty()
        set(value) {
            put(KEY_SEEN_NOTICES, value.toList().takeLast(MAX_SEEN_NOTICES).joinToString(",").ifEmpty { null })
        }

    fun markNoticeSeen(id: String) {
        if (id.isBlank() || id in seenNoticeIds) return
        seenNoticeIds = seenNoticeIds + id
    }

    /** The last volume warning (for example `low:30`), so each warning is shown once. */
    var volumeAlertKey: String?
        get() = get(KEY_VOLUME_ALERT)?.takeIf { it.isNotBlank() }
        set(value) = put(KEY_VOLUME_ALERT, value)

    fun clear() {
        put(KEY_COOKIE, null)
        put(KEY_PHONE, null)
        put(KEY_SEEN_NOTICES, null)
        put(KEY_VOLUME_ALERT, null)
    }

    private companion object {
        const val KEY_COOKIE = "panel.cookie"
        const val KEY_PHONE = "panel.phone"
        const val KEY_SEEN_NOTICES = "panel.seenNotices"
        const val KEY_VOLUME_ALERT = "panel.volumeAlert"
        const val MAX_SEEN_NOTICES = 200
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
    val walletBalanceIrial: Long? = null,
    /** True when the panel sets no end date: only the volume matters. */
    val noTimeLimit: Boolean = false,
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
    val cardNumber: String?,
    private val prices: Map<String, Long>,
    /** The panel's own volume packages; the price only depends on the volume. */
    val plans: List<PanelPlan> = emptyList(),
) {
    fun priceIrial(volumeGb: Int, days: Int): Long? = prices["$volumeGb:$days"]

    companion object {
        val EMPTY = PanelCatalog(emptyList(), emptyList(), null, emptyMap())
    }
}

/** One volume package of the panel; `days` is null for a package without a time limit. */
data class PanelPlan(
    val id: String,
    val title: String,
    val volumeGb: Int,
    val days: Int?,
    val priceIrial: Long,
) {
    val pricePerGbIrial: Long get() = if (volumeGb > 0) priceIrial / volumeGb else 0L
}

data class PanelTx(
    val id: String,
    val type: String,
    val amountIrial: Long,
    val balanceAfterIrial: Long,
    val description: String,
    val createdAt: String,
)

data class PanelTopup(
    val id: String,
    val amountIrial: Long,
    val status: String,
    val statusFa: String,
    val refCode: String,
    val rejectReason: String?,
    val createdAt: String,
)

data class PanelWallet(
    val balanceIrial: Long,
    val transactions: List<PanelTx>,
    val topups: List<PanelTopup>,
) {
    val pendingIrial: Long get() = topups.filter { it.status == "pending" }.sumOf { it.amountIrial }
    val approvedIrial: Long get() = topups.filter { it.status == "approved" }.sumOf { it.amountIrial }
    val spentIrial: Long get() = transactions.filter { it.amountIrial < 0 }.sumOf { -it.amountIrial }
}

/** One row of `GET /api/orders` (the list the panel shows under «سفارش‌ها»). */
/** One row of `GET /api/orders` (the list the panel shows under «سفارش‌ها»). */
data class PanelOrderRow(
    val id: String,
    val no: String,
    val kind: String,
    val status: String,
    val statusLabel: String,
    val totalIrial: Long,
    val createdAt: String,
    val renewable: Boolean,
)

/** What `POST /api/invite/lookup` tells the app about one invitation link. */
data class PanelInvite(
    val phone: String,
    val name: String,
    val expiresAt: String,
)

/** One row of `GET /api/notifications`, read by the bell inside the account tab. */
data class PanelNotice(
    val id: String,
    val title: String,
    val body: String,
    val link: String,
    val image: String,
    val read: Boolean,
    val createdAt: String,
    val expiresAt: String = "",
)

/**
 * Turns a panel notice link into a full address the phone browser can open.
 * Accepts site pages ("#/products" or "/wallet") and full http(s) links; anything
 * else (javascript:, intent:, other schemes) is rejected and returns null.
 */
fun absolutePanelUrl(baseUrl: String, link: String): String? {
    val raw = link.trim()
    if (raw.isEmpty()) return null
    val base = baseUrl.trim().trimEnd('/')
    return when {
        raw.startsWith("https://", ignoreCase = true) || raw.startsWith("http://", ignoreCase = true) ->
            raw.takeIf { it.none(Char::isWhitespace) }
        base.isEmpty() -> null
        raw.startsWith("#/") -> base + "/" + raw
        raw.startsWith("/") && !raw.startsWith("//") -> base + "/" + raw.trimStart('/')
        else -> null
    }
}

/**
 * Same as [absolutePanelUrl], but also accepts plain relative paths such as
 * `uploads/notice.jpg` that the panel sometimes returns for notice images.
 */
fun absolutePanelImageUrl(baseUrl: String, image: String): String? {
    val raw = image.trim().trim('"', '\'')
    if (raw.isEmpty()) return null
    absolutePanelUrl(baseUrl, raw)?.let { return it }
    if (raw.contains("://") || raw.startsWith("//") || raw.startsWith("#")) return null
    val base = baseUrl.trim().trimEnd('/')
    if (base.isEmpty() || raw.any(Char::isWhitespace)) return null
    return base + "/" + raw.trimStart('/')
}

private fun imageOf(item: JsonObject): String {
    (item["image"] as? JsonObject)?.let { nested ->
        nested.str("url", "path", "src", "link")?.let { return it }
    }
    return item.str("image", "image_url", "imageUrl", "image_path", "imagePath", "photo").orEmpty()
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

    private fun panelOrigin(): String = baseUrl.trimEnd('/')

    /**
     * Same headers the panel's own frontend sends. The server rejects JSON
     * calls without `x-requested-with` and treats a POST from no readable
     * origin as a cross-site request, so the origin/referer pair is set too.
     */
    private fun panelHeaders(json: Boolean, withOrigin: Boolean = true): Map<String, String> = buildMap {
        put("Accept", "application/json")
        put("Accept-Language", "fa-IR,fa;q=0.9,en;q=0.8")
        put("x-requested-with", "iline")
        put("User-Agent", AppInfo.userAgent)
        if (withOrigin) {
            put("Origin", panelOrigin())
            put("Referer", panelOrigin() + "/")
        }
        session.cookie?.takeIf { it.isNotBlank() }?.let { put("Cookie", it) }
        if (json) put("Content-Type", "application/json")
        csrfToken()?.let { put("x-csrf-token", it) }
    }

    private fun failure(response: HttpTextResponse, root: JsonObject?): PanelException {
        val error = root?.obj("error")
        val code = error?.str("code").orEmpty()
        val message = error?.str("message", "detail")
            ?: when {
                response.code == 429 -> "پنل فعلاً درخواست‌های زیاد را محدود کرده است؛ چند دقیقه بعد دوباره تلاش کنید"
                response.code == 403 -> "پنل این درخواست را نپذیرفت؛ یک بار دیگر تلاش کنید"
                else -> "HTTP ${response.code}"
            }
        val text = if (code == "security_challenge") {
            "پنل موقتاً بررسی امنیتی می‌خواهد (درخواست‌های تکراری)؛ چند دقیقه صبر کنید و دوباره وارد شوید"
        } else message
        return PanelException(text, response.code)
    }

    private suspend fun send(
        method: String,
        path: String,
        body: String?,
        withOrigin: Boolean,
    ): Pair<HttpTextResponse, JsonObject?> {
        val response = httpJson(
            method = method,
            url = url(path),
            headers = panelHeaders(json = body != null, withOrigin = withOrigin),
            body = body,
        )
        session.cookie = mergeCookies(session.cookie, response.headers["set-cookie"])
        val root = runCatching { json.parseToJsonElement(response.body) }.getOrNull() as? JsonObject
        return response to root
    }

    private suspend fun call(
        method: String,
        path: String,
        body: String? = null,
    ): JsonObject {
        var (response, root) = send(method, path, body, withOrigin = true)
        if (response.code == 403) {
            // Native clients sometimes cannot control Origin/Referer; the panel
            // accepts a request that carries neither, so retry once without them.
            val retry = send(method, path, body, withOrigin = false)
            response = retry.first
            root = retry.second
        }
        if (response.code !in 200..299 || root?.bool("ok") == false) {
            throw failure(response, root)
        }
        val data = root?.get("data")
        return (data as? JsonObject) ?: root ?: throw PanelException("پاسخ نامعتبر از پنل", response.code)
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
            return PanelAccount(false, 0.0, 0.0, 0.0, 0, 0, ended = true, live = false, walletBalanceIrial = body.num("wallet_balance", "walletBalance", "balance", "wallet")?.toLong())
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
            walletBalanceIrial = body.num("wallet_balance", "walletBalance", "balance", "wallet")?.toLong(),
            noTimeLimit = body["days_left"] is JsonNull || (body.bool("unlimited_days") ?: false),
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
        val plans = ((root["products"] as? JsonArray).orEmpty())
            .mapNotNull { it as? JsonObject }
            .filter { (it.str("kind") ?: "").lowercase() == "vpn" }
            .flatMap { product -> (product["variants"] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject } }
            .filter { it.bool("is_active") != false }
            .mapNotNull { variant ->
                val gb = variant.num("gb")?.toInt() ?: return@mapNotNull null
                val price = variant.num("price_rial", "priceRial", "price")?.toLong() ?: return@mapNotNull null
                val id = variant.str("id").orEmpty()
                if (gb <= 0 || price <= 0L || id.isBlank()) return@mapNotNull null
                PanelPlan(
                    id = id,
                    title = variant.str("title").orEmpty(),
                    volumeGb = gb,
                    days = variant.num("duration_days")?.toInt()?.takeIf { it > 0 },
                    priceIrial = price,
                )
            }
            .distinctBy { it.volumeGb }
            .sortedBy { it.volumeGb }
        return PanelCatalog(
            volumes = volumes.distinct().sorted(),
            durations = durations.distinct().sorted(),
            cardNumber = root.obj("settings")?.obj("payments")
                ?.str("cardNumber", "card_number", "card")
                ?.filter { it.isDigit() || it == ' ' || it == '-' },
            prices = prices,
            plans = plans,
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

    /** Reads one order to learn its payable amount and status. */
    suspend fun order(orderId: String): PanelOrder {
        val root = call("GET", "/api/orders/$orderId")
        val order = root.obj("order") ?: root
        return PanelOrder(
            id = order.str("id") ?: orderId,
            cardNumber = null,
            amountIrial = order.num("total_rial", "total", "amount", "price")?.toLong(),
        )
    }

    /**
     * Uploads a transfer receipt image and returns the panel's file id.
     * The panel takes the raw bytes (not multipart) with the file name in a header.
     */
    suspend fun uploadReceipt(
        fileName: String,
        @Suppress("UNUSED_PARAMETER") mime: String,
        bytes: ByteArray,
    ): String {
        fun buildHeaders(withOrigin: Boolean): Map<String, String> = buildMap {
            put("Accept", "application/json")
            put("x-requested-with", "iline")
            put("User-Agent", AppInfo.userAgent)
            if (withOrigin) {
                put("Origin", panelOrigin())
                put("Referer", panelOrigin() + "/")
            }
            put("x-file-name", encodeFileName(fileName.ifBlank { "receipt.jpg" }))
            put("x-file-purpose", "receipt")
            session.cookie?.takeIf { it.isNotBlank() }?.let { put("Cookie", it) }
            csrfToken()?.let { put("x-csrf-token", it) }
        }
        var response = httpPostBinary(
            url = url("/api/files"),
            headers = buildHeaders(withOrigin = true),
            contentType = "application/octet-stream",
            body = bytes,
        )
        if (response.code == 403) {
            response = httpPostBinary(
                url = url("/api/files"),
                headers = buildHeaders(withOrigin = false),
                contentType = "application/octet-stream",
                body = bytes,
            )
        }
        session.cookie = mergeCookies(session.cookie, response.headers["set-cookie"])
        val root = runCatching { json.parseToJsonElement(response.body) }.getOrNull() as? JsonObject
        if (response.code !in 200..299 || root?.bool("ok") == false) throw failure(response, root)
        val data = (root?.get("data") as? JsonObject) ?: root
        val fileId = data?.str("id", "fileId", "file_id")
            ?: data?.obj("file")?.str("id")
            ?: (data?.get("files") as? JsonArray)?.firstOrNull()?.let { (it as? JsonObject)?.str("id") }
        return fileId?.takeIf { it.isNotBlank() } ?: throw PanelException("شناسهٔ فایل از پنل برنگشت")
    }

    /** Percent-encodes a file name the way `encodeURIComponent` does on the panel. */
    private fun encodeFileName(name: String): String {
        val digits = "0123456789ABCDEF"
        return buildString {
            for (ch in name) {
                val plain = ch in 'a'..'z' || ch in 'A'..'Z' || ch in '0'..'9' ||
                    ch == '-' || ch == '_' || ch == '.' || ch == '~'
                if (plain) {
                    append(ch)
                } else {
                    ch.toString().encodeToByteArray().forEach { b ->
                        append('%')
                        append(digits[(b.toInt() shr 4) and 0x0F])
                        append(digits[b.toInt() and 0x0F])
                    }
                }
            }
        }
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

    /* ------------------------------------------------------------- register -- */

    /** The phone is masked by the panel; the customer only confirms it. */
    suspend fun inviteLookup(token: String): PanelInvite {
        val root = call(
            method = "POST",
            path = "/api/invite/lookup",
            body = buildJsonObject { put("token", token) }.toString(),
        )
        return PanelInvite(
            phone = root.str("phone").orEmpty(),
            name = root.str("name").orEmpty(),
            expiresAt = root.str("expiresAt").orEmpty(),
        )
    }

    /**
     * Finishes the sign-up with the six-digit code the operator sent with the link.
     * The panel opens the session in the same answer, so the app lands signed in.
     */
    suspend fun inviteComplete(token: String, code: String, name: String, password: String): PanelUser {
        call(
            method = "POST",
            path = "/api/invite/complete",
            body = buildJsonObject {
                put("token", token)
                put("code", code)
                put("name", name)
                put("password", password)
                put("acknowledgePhone", true)
            }.toString(),
        )
        val user = me() ?: throw PanelException("حساب ساخته شد ولی ورود انجام نشد؛ دوباره وارد شوید")
        user.phone.takeIf { it.isNotBlank() }?.let { session.phone = it.filter { c -> c in '0'..'9' } }
        return user
    }

    /** Sends a one-time code to the phone; the panel may create the account on verify. */
    suspend fun requestOtp(phone: String): String {
        warmUp()
        val digits = phone.filter { it in '0'..'9' }
        val root = call(
            method = "POST",
            path = "/api/auth/otp/request",
            body = buildJsonObject { put("phone", digits) }.toString(),
        )
        return root.str("phone", "maskedPhone", "masked").orEmpty()
    }

    /** Asks the panel to send a password reset link to the phone. */
    suspend fun forgotPassword(phone: String) {
        warmUp()
        val digits = phone.filter { it in '0'..'9' }
        call(
            method = "POST",
            path = "/api/auth/password/forgot",
            body = buildJsonObject { put("phone", digits) }.toString(),
        )
    }

    /** Verifies the code and opens the session (creates the account if it is new). */
    suspend fun verifyOtp(phone: String, code: String, name: String? = null): PanelUser {
        warmUp()
        val digits = phone.filter { it in '0'..'9' }
        call(
            method = "POST",
            path = "/api/auth/otp/verify",
            body = buildJsonObject {
                put("phone", digits)
                put("code", code.filter { it in '0'..'9' })
                if (!name.isNullOrBlank()) put("name", name.trim())
            }.toString(),
        )
        val user = me() ?: throw PanelException("حساب ساخته شد ولی ورود انجام نشد؛ دوباره وارد شوید")
        user.phone.takeIf { it.isNotBlank() }?.let { session.phone = it.filter { c -> c in '0'..'9' } }
        return user
    }

    /* ---------------------------------------------------------------- wallet -- */

    suspend fun wallet(): PanelWallet {
        val root = call("GET", "/api/wallet")
        return PanelWallet(
            balanceIrial = root.num("balance")?.toLong() ?: 0L,
            transactions = (root["transactions"] as? JsonArray).orEmpty()
                .mapNotNull { (it as? JsonObject)?.let(::txOf) },
            topups = (root["topups"] as? JsonArray).orEmpty()
                .mapNotNull { (it as? JsonObject)?.let(::topupOf) },
        )
    }

    /** The amount goes to the panel in Toman; the panel turns it into Rial. */
    suspend fun createTopup(amountToman: Long, refCode: String, fileId: String?): PanelTopup {
        val root = call(
            method = "POST",
            path = "/api/wallet/topups",
            body = buildJsonObject {
                put("amount", amountToman)
                put("refCode", refCode.trim())
                if (!fileId.isNullOrBlank()) put("fileId", fileId)
            }.toString(),
        )
        return topupOf(root)
    }

    /** Pays a pending order from the wallet; the panel answers with the new status. */
    suspend fun payWithWallet(orderId: String): String {
        val root = call("POST", "/api/orders/$orderId/pay/wallet", body = "{}")
        return root.str("status").orEmpty()
    }

    /** Renews the account in one step from the wallet. Returns the charged amount. */
    suspend fun renewWithWallet(orderId: String): Long? {
        val root = call("POST", "/api/orders/$orderId/renew/wallet", body = "{}")
        return root.num("amount_rial")?.toLong()
    }

    /**
     * Adds one volume package to the live account. The panel creates a new order
     * that still needs a payment; the caller pays it next.
     */
    suspend fun addVolume(orderId: String, variantId: String): String {
        val root = call(
            method = "POST",
            path = "/api/orders/$orderId/add-volume",
            body = buildJsonObject { put("variantId", variantId) }.toString(),
        )
        return root.obj("order")?.str("id")
            ?: root.str("order_id", "id")
            ?: throw PanelException("شناسهٔ سفارش افزایش حجم از پنل برنگشت")
    }

    /** Buys one volume package for a phone that has no account yet. */
    suspend fun createVariantOrder(variantId: String, phone: String): PanelOrder {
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
                                put("variantId", variantId)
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

    /**
     * The list under «سفارش‌های من». Only fast-internet (`vpn`) orders are kept:
     * the Apple ID orders belong to the panel website and are not shown in the app.
     */
    suspend fun orders(limit: Int = 20): List<PanelOrderRow> {
        val root = call("GET", "/api/orders?limit=$limit")
        return (root["items"] as? JsonArray).orEmpty().mapNotNull { element ->
            val item = element as? JsonObject ?: return@mapNotNull null
            PanelOrderRow(
                id = item.str("id").orEmpty(),
                no = item.str("no").orEmpty(),
                kind = item.str("kind").orEmpty(),
                status = item.str("status").orEmpty(),
                statusLabel = item.str("status_label").orEmpty(),
                totalIrial = item.num("total_rial")?.toLong() ?: 0L,
                createdAt = item.str("created_at").orEmpty(),
                renewable = item.bool("renewable") ?: false,
            )
        }.filter { it.kind.lowercase() == "vpn" }
    }

    suspend fun notifications(): List<PanelNotice> {
        val root = call("GET", "/api/notifications")
        return (root["items"] as? JsonArray).orEmpty().mapNotNull { element ->
            val item = element as? JsonObject ?: return@mapNotNull null
            PanelNotice(
                id = item.str("id").orEmpty(),
                title = item.str("title").orEmpty(),
                body = item.str("body").orEmpty(),
                link = item.str("link").orEmpty(),
                image = imageOf(item),
                read = item.str("read_at") != null,
                createdAt = item.str("created_at").orEmpty(),
                expiresAt = item.str("expires_at", "expiresAt", "valid_until", "validUntil", "ends_at", "endsAt", "expire_at", "expireAt", "expires").orEmpty(),
            )
        }
    }

    suspend fun markNotificationsRead() {
        runCatching { call("POST", "/api/notifications/read", body = "{}") }
    }

    /** The VPN order id and whether the panel offers a renewal for it. */
    suspend fun vpnOrder(): Pair<String?, Boolean> {
        val root = call("GET", "/api/vpn/account")
        return root.obj("order")?.str("id") to (root.bool("renewable") ?: false)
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

private fun txOf(o: JsonObject) = PanelTx(
    id = o.str("id").orEmpty(),
    type = o.str("type").orEmpty(),
    amountIrial = o.num("amount_rial")?.toLong() ?: 0L,
    balanceAfterIrial = o.num("balance_after_rial")?.toLong() ?: 0L,
    description = o.str("description").orEmpty(),
    createdAt = o.str("created_at").orEmpty(),
)

private fun topupOf(o: JsonObject) = PanelTopup(
    id = o.str("id").orEmpty(),
    amountIrial = o.num("amount_rial")?.toLong() ?: 0L,
    status = o.str("status").orEmpty(),
    statusFa = o.str("status_fa").orEmpty(),
    refCode = o.str("ref_code").orEmpty(),
    rejectReason = o.str("reject_reason"),
    createdAt = o.str("created_at").orEmpty(),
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
