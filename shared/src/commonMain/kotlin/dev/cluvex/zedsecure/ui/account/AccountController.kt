package dev.cluvex.zedsecure.ui.account

import dev.cluvex.zedsecure.data.account.PanelAccount
import dev.cluvex.zedsecure.data.account.PanelCatalog
import dev.cluvex.zedsecure.data.account.PanelClient
import dev.cluvex.zedsecure.data.account.PanelException
import dev.cluvex.zedsecure.data.account.PanelSession
import dev.cluvex.zedsecure.data.account.PanelSubscription
import dev.cluvex.zedsecure.data.config.ConfigRepository
import dev.cluvex.zedsecure.domain.config.AutoSelectIds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class AccountStage { Loading, Login, Account, Order, Pending, Success }

data class AccountUi(
    val stage: AccountStage = AccountStage.Loading,
    val busy: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
    val phone: String = "",
    val name: String = "",
    val account: PanelAccount? = null,
    val walletBalanceIrial: Long? = null,
    val subscription: PanelSubscription? = null,
    val catalog: PanelCatalog = PanelCatalog.EMPTY,
    val volumeGb: Int? = null,
    val days: Int? = null,
    val orderId: String = "",
    val importedName: String? = null,
    val cardNumber: String? = null,
    val amountIrial: Long? = null,
    val receiptName: String? = null,
    val receiptBytes: ByteArray? = null,
    val paid: Boolean = false,
)

/**
 * Drives the native "Account" tab: sign in with the panel credentials, show the
 * live account, order a new one, then pull the subscription link the panel
 * publishes once the operator approves the order.
 */
class AccountController(
    private val repository: ConfigRepository,
    private val client: PanelClient,
    private val session: PanelSession,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _state = MutableStateFlow(AccountUi())
    val state: StateFlow<AccountUi> = _state.asStateFlow()

    private fun update(block: (AccountUi) -> AccountUi) {
        _state.value = block(_state.value)
    }

    fun refresh() {
        if (!session.signedIn) {
            _state.value = AccountUi(stage = AccountStage.Login, phone = session.phone.orEmpty())
            return
        }
        update { it.copy(stage = AccountStage.Loading, busy = true, error = null) }
        scope.launch {
            try {
                val me = client.me() ?: run {
                    session.clear()
                    _state.value = AccountUi(stage = AccountStage.Login)
                    return@launch
                }
                val account = runCatching { client.account() }.getOrNull()
                val subscription = runCatching { client.subscription() }.getOrNull()
                val imported = subscription?.takeIf { it.has && it.link.isNotBlank() }?.let { sub ->
                    runCatching { importLink(sub.link) }.getOrNull()
                }
                _state.value = AccountUi(
                    stage = AccountStage.Account,
                    phone = session.phone.orEmpty(),
                    name = me.name?.takeIf { it.isNotBlank() } ?: session.phone.orEmpty(),
                    account = account,
                    subscription = subscription,
                    importedName = imported ?: _state.value.importedName,
                    walletBalanceIrial = account?.walletBalanceIrial,
                )
            } catch (e: PanelException) {
                if (e.code == 401) {
                    session.clear()
                    _state.value = AccountUi(stage = AccountStage.Login, error = "نشست منقضی شد؛ دوباره وارد شوید")
                } else {
                    update { it.copy(busy = false, stage = AccountStage.Account, error = e.message) }
                }
            } catch (e: Throwable) {
                update { it.copy(busy = false, stage = AccountStage.Account, error = e.message ?: "خطای شبکه") }
            }
        }
    }

    fun login(phone: String, password: String) {
        val digits = phone.filter { it in '0'..'9' }
        if (digits.length < 10) {
            update { it.copy(error = "شماره باید با ۰۹ شروع شود و ۱۱ رقم باشد") }
            return
        }
        if (password.isBlank()) {
            update { it.copy(error = "رمز عبور را وارد کنید") }
            return
        }
        update { it.copy(busy = true, error = null) }
        scope.launch {
            try {
                client.login(digits, password)
                _state.value = AccountUi(stage = AccountStage.Loading)
                refresh()
            } catch (e: PanelException) {
                update { it.copy(busy = false, error = e.message) }
            } catch (e: Throwable) {
                update { it.copy(busy = false, error = e.message ?: "اتصال به پنل برقرار نشد") }
            }
        }
    }

    fun openOrder() {
        update { it.copy(stage = AccountStage.Order, busy = true, error = null) }
        scope.launch {
            val catalog = runCatching { client.catalog() }.getOrDefault(PanelCatalog.EMPTY)
            update {
                it.copy(
                    stage = AccountStage.Order,
                    busy = false,
                    catalog = catalog,
                    volumeGb = it.volumeGb ?: catalog.volumes.firstOrNull(),
                    days = it.days ?: catalog.durations.firstOrNull(),
                )
            }
        }
    }

    fun closeOrder() {
        update { it.copy(stage = AccountStage.Account, error = null) }
    }

    fun pick(volumeGb: Int? = null, days: Int? = null) {
        update { it.copy(volumeGb = volumeGb ?: it.volumeGb, days = days ?: it.days) }
    }

    fun submitOrder() {
        val volume = _state.value.volumeGb ?: return
        val days = _state.value.days ?: return
        update { it.copy(busy = true, error = null) }
        scope.launch {
            try {
                val order = client.createOrder(volume, days, session.phone.orEmpty())
                val detail = runCatching { client.order(order.id) }.getOrNull()
                _state.value = _state.value.copy(
                    stage = AccountStage.Pending,
                    busy = false,
                    orderId = order.id,
                    cardNumber = order.cardNumber ?: _state.value.catalog.cardNumber,
                    amountIrial = detail?.amountIrial
                        ?: order.amountIrial
                        ?: _state.value.catalog.priceIrial(volume, days),
                    notice = "سفارش ثبت شد؛ مبلغ را کارت به کارت کنید و رسید را همین‌جا بفرستید",
                )
            } catch (e: Throwable) {
                update { it.copy(busy = false, error = e.message ?: "ثبت سفارش انجام نشد") }
            }
        }
    }

    fun pickReceipt(name: String, bytes: ByteArray) {
        if (bytes.isEmpty()) {
            update { it.copy(error = "تصویر انتخاب‌شده خالی است") }
            return
        }
        update { it.copy(receiptName = name, receiptBytes = bytes, error = null) }
    }

    fun clearReceipt() = update { it.copy(receiptName = null, receiptBytes = null) }

    /** Uploads the receipt to the panel, then records it with the card reference code. */
    fun submitPayment(refCode: String) {
        val current = _state.value
        val bytes = current.receiptBytes
        if (bytes == null) {
            update { it.copy(error = "ابتدا تصویر رسید انتقال را انتخاب کنید") }
            return
        }
        if (current.orderId.isBlank()) {
            update { it.copy(error = "سفارشی برای پرداخت پیدا نشد؛ دوباره سفارش را ثبت کنید") }
            return
        }
        val code = refCode.filter { it in '0'..'9' }.ifBlank {
            refCode.trim()
        }
        if (code.isBlank()) {
            update { it.copy(error = "کد پیگیری یا ۴ رقم آخر کارت را وارد کنید") }
            return
        }
        update { it.copy(busy = true, error = null) }
        scope.launch {
            try {
                val name = current.receiptName.orEmpty()
                val fileId = client.uploadReceipt(
                    fileName = name.ifBlank { "receipt.jpg" },
                    mime = mimeOf(name),
                    bytes = bytes,
                )
                client.payOrderCard(current.orderId, code, fileId)
                _state.value = _state.value.copy(
                    busy = false,
                    paid = true,
                    receiptName = null,
                    receiptBytes = null,
                    notice = "رسید ثبت شد؛ بعد از تأیید مدیر اکانت ساخته می‌شود",
                )
            } catch (e: Throwable) {
                update { it.copy(busy = false, error = e.message ?: "ارسال رسید انجام نشد") }
            }
        }
    }

    private fun mimeOf(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "png" -> "image/png"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "heic", "heif" -> "image/heic"
        else -> "image/jpeg"
    }

    /** Polls the panel; when the operator approved, the link is imported and Auto is on. */
    fun checkApproval(onImported: () -> Unit = {}) {
        update { it.copy(busy = true, error = null) }
        scope.launch {
            try {
                val subscription = client.subscription()
                if (subscription.has && subscription.link.isNotBlank()) {
                    val name = importLink(subscription.link)
                    val account = runCatching { client.account() }.getOrNull()
                    _state.value = _state.value.copy(
                        stage = AccountStage.Success,
                        busy = false,
                        account = account,
                        subscription = subscription,
                        importedName = name,
                        notice = null,
                    )
                    onImported()
                } else {
                    update { it.copy(busy = false, notice = "هنوز تأیید نشده؛ چند دقیقهٔ دیگر دوباره بررسی کنید") }
                }
            } catch (e: Throwable) {
                update { it.copy(busy = false, error = e.message ?: "بررسی وضعیت انجام نشد") }
            }
        }
    }

    /** Closes the activation screen and returns to the live account. */
    fun openDashboard() {
        update { it.copy(stage = AccountStage.Account) }
        refresh()
    }

    fun logout() {
        val current = _state.value.phone
        scope.launch { runCatching { client.logout() } }
        session.clear()
        _state.value = AccountUi(stage = AccountStage.Login, phone = current)
    }

    fun dismissError() = update { it.copy(error = null) }

    fun dismissNotice() = update { it.copy(notice = null) }

    private suspend fun importLink(link: String): String {
        val existing = repository.subscriptions.value.firstOrNull { it.url.equals(link, ignoreCase = true) }
        val subscription = existing ?: run {
            repository.importSubscriptionUrl(link, name = ACCOUNT_NAME)
            repository.subscriptions.value.firstOrNull { it.url.equals(link, ignoreCase = true) }
        }
        if (subscription != null) {
            repository.setActive(AutoSelectIds.of(subscription.id))
        }
        return subscription?.name?.takeIf { it.isNotBlank() } ?: ACCOUNT_NAME
    }

    private companion object {
        const val ACCOUNT_NAME = "ایلاین"
    }
}
