package dev.cluvex.zedsecure.ui.account

import dev.cluvex.zedsecure.data.account.PanelAccount
import dev.cluvex.zedsecure.data.account.PanelCatalog
import dev.cluvex.zedsecure.data.account.PanelClient
import dev.cluvex.zedsecure.data.account.PanelException
import dev.cluvex.zedsecure.data.account.PanelNotice
import dev.cluvex.zedsecure.data.account.PanelOrderRow
import dev.cluvex.zedsecure.data.account.PanelSession
import dev.cluvex.zedsecure.data.account.PanelSubscription
import dev.cluvex.zedsecure.data.account.PanelWallet
import dev.cluvex.zedsecure.data.config.ConfigRepository
import dev.cluvex.zedsecure.ui.platform.Platform
import dev.cluvex.zedsecure.domain.config.AutoSelectIds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class AccountStage {
    Loading, Login, Register, Forgot, Account, Order, Usage, Pending, Success, Wallet, TopUp, TopUpDone, ReceiptError, Orders, Notices,
}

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
    val wallet: PanelWallet? = null,
    val orders: List<PanelOrderRow> = emptyList(),
    val notices: List<PanelNotice> = emptyList(),
    val inviteToken: String? = null,
    val invitePhone: String = "",
    val otpSent: Boolean = false,
    val otpMasked: String = "",
    /** True while the app listens to the SMS that carries the login code. */
    val smsWaiting: Boolean = false,
    val topUpReceiptName: String? = null,
    val topUpReceiptBytes: ByteArray? = null,
    val topUpRef: String = "",
    /** True while the receipt image is on its way to the panel. */
    val uploading: Boolean = false,
    /** Why the picked receipt file was refused; shown on its own screen. */
    val receiptError: String? = null,
    val receiptBack: AccountStage = AccountStage.TopUp,
    val vpnOrderId: String? = null,
    val renewable: Boolean = false,
    /** The volume package the customer picked on the «بستهٔ مصرفی» screen. */
    val usagePlanId: String? = null,
)

/**
 * Drives the native "Account" tab. Everything a customer needs — the live account,
 * the wallet, card transfer top-ups, orders and renewal — happens here against the
 * panel API; no step sends the customer to the website.
 */
class AccountController(
    private val repository: ConfigRepository,
    private val client: PanelClient,
    private val session: PanelSession,
    private val platform: Platform,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _state = MutableStateFlow(AccountUi())
    val state: StateFlow<AccountUi> = _state.asStateFlow()

    /** The running wait for an SMS login code, cancelled on logout or manual verify. */
    private var smsWaitJob: Job? = null

    private fun update(block: (AccountUi) -> AccountUi) {
        _state.value = block(_state.value)
    }

    /**
     * Reloads the account from the panel. With [silent] the current screen stays
     * visible, so the automatic refresh does not flash the loading spinner.
     */
    fun refresh(silent: Boolean = false, greet: Boolean = false) {
        if (!session.signedIn) {
            _state.value = AccountUi(stage = AccountStage.Login, phone = session.phone.orEmpty())
            return
        }
        if (silent) {
            update { it.copy(error = null) }
        } else {
            update { it.copy(stage = AccountStage.Loading, busy = true, error = null) }
        }
        scope.launch {
            try {
                val me = client.me() ?: run {
                    session.clear()
                    _state.value = AccountUi(stage = AccountStage.Login)
                    return@launch
                }
                val account = runCatching { client.account() }.getOrNull()
                val subscription = runCatching { client.subscription() }.getOrNull()
                val order = runCatching { client.vpnOrder() }.getOrNull()
                val notices = runCatching { client.notifications() }.getOrNull() ?: _state.value.notices
                val imported = subscription?.takeIf { it.has && it.link.isNotBlank() }?.let { sub ->
                    runCatching { importLink(sub.link) }.getOrNull()
                }
                val greeting = if (greet) {
                    when {
                        account == null || !account.hasAccount ->
                            "اکانت فعال ندارید؛ برای خرید اکانت از بخش «بستهٔ مصرفی» استفاده کنید"
                        account.ended -> "اکانت شما تمام شده است؛ با کیف پول شارژ کنید تا دوباره فعال شود"
                        else -> "اکانت فعال است؛ لینک اتصال خودکار آماده شد"
                    }
                } else {
                    _state.value.notice
                }
                _state.value = AccountUi(
                    stage = AccountStage.Account,
                    phone = session.phone.orEmpty(),
                    name = me.name?.takeIf { it.isNotBlank() } ?: session.phone.orEmpty(),
                    account = account,
                    subscription = subscription,
                    importedName = imported ?: _state.value.importedName,
                    walletBalanceIrial = account?.walletBalanceIrial,
                    vpnOrderId = order?.first,
                    renewable = order?.second ?: false,
                    notices = notices,
                    // A message set right before a refresh (for example the result of a
                    // volume purchase) must survive the reload.
                    notice = greeting,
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
                saveCredentials(digits, password)
                _state.value = AccountUi(stage = AccountStage.Loading)
                refresh()
            } catch (e: PanelException) {
                update { it.copy(busy = false, error = e.message) }
            } catch (e: Throwable) {
                update { it.copy(busy = false, error = e.message ?: "اتصال به پنل برقرار نشد") }
            }
        }
    }

    /* ------------------------------------------------------------- otp login -- */

    fun requestOtp(phone: String) {
        val digits = phone.filter { it in '0'..'9' }
        if (digits.length < 10) {
            update { it.copy(error = "شماره باید با ۰۹ شروع شود و ۱۱ رقم باشد") }
            return
        }
        update { it.copy(busy = true, error = null, phone = digits) }
        scope.launch {
            try {
                val masked = client.requestOtp(digits)
                update {
                    it.copy(
                        busy = false,
                        otpSent = true,
                        otpMasked = masked.ifBlank { it.phone },
                        notice = "کد شش‌رقمی به شمارهٔ شما ارسال شد",
                    )
                }
            } catch (e: Throwable) {
                update { it.copy(busy = false, error = e.message ?: "ارسال کد انجام نشد") }
            }
        }
    }

    /**
     * Quick login with SMS: the app asks the panel for a code, reads the SMS that
     * carries it, verifies it and opens the account. When the phone has no active
     * account, the account screen says so after sign-in.
     */
    fun startSmsLogin(phone: String) {
        val digits = phone.filter { it in '0'..'9' }
        if (digits.length < 10) {
            update { it.copy(error = "شماره باید با ۰۹ شروع شود و ۱۱ رقم باشد") }
            return
        }
        if (!platform.supportsSmsCode) {
            requestOtp(digits)
            return
        }
        if (!platform.hasSmsCodePermission()) {
            platform.requestSmsCodePermission { granted ->
                if (granted) {
                    launchSmsLogin(digits)
                } else {
                    update {
                        it.copy(
                            error = "برای ورود خودکار، اجازهٔ خواندن پیامک لازم است؛ می‌توانید کد را دستی وارد کنید",
                        )
                    }
                }
            }
            return
        }
        launchSmsLogin(digits)
    }

    private fun launchSmsLogin(digits: String) {
        smsWaitJob?.cancel()
        smsWaitJob = scope.launch { beginSmsLogin(digits) }
    }

    private suspend fun beginSmsLogin(digits: String) {
        update {
            it.copy(
                busy = true,
                error = null,
                notice = null,
                phone = digits,
                otpSent = false,
                otpMasked = "",
                smsWaiting = false,
            )
        }
        val masked = try {
            client.requestOtp(digits)
        } catch (e: Throwable) {
            update { it.copy(busy = false, error = e.message ?: "ارسال کد انجام نشد") }
            return
        }
        update {
            it.copy(
                busy = false,
                otpSent = true,
                otpMasked = masked.ifBlank { digits },
                smsWaiting = true,
                notice = "کد به شمارهٔ شما پیامک شد؛ به‌طور خودکار وارد می‌شویم",
            )
        }
        val code = platform.awaitSmsCode(90_000L)
        if (code == null) {
            update {
                it.copy(
                    smsWaiting = false,
                    notice = "پیامک کد نرسید یا دیر شد؛ کد را دستی وارد کنید یا دوباره تلاش کنید",
                )
            }
            return
        }
        update { it.copy(smsWaiting = false, busy = true) }
        confirmOtp(digits, code)
    }

    fun verifyOtp(code: String) {
        val digits = code.filter { it in '0'..'9' }
        if (digits.length != 6) {
            update { it.copy(error = "کد شش‌رقمی را کامل وارد کنید") }
            return
        }
        val phone = _state.value.phone
        smsWaitJob?.cancel()
        smsWaitJob = null
        update { it.copy(busy = true, error = null, smsWaiting = false) }
        scope.launch { confirmOtp(phone, digits) }
    }

    private suspend fun confirmOtp(phone: String, code: String) {
        try {
            client.verifyOtp(phone, code)
            rememberPhone(phone)
            _state.value = AccountUi(
                stage = AccountStage.Loading,
                phone = phone,
                notice = "خوش آمدید",
            )
            refresh(greet = true)
        } catch (e: Throwable) {
            update { it.copy(busy = false, stage = AccountStage.Login, error = e.message ?: "تأیید کد انجام نشد") }
        }
    }

    fun cancelOtp() {
        smsWaitJob?.cancel()
        smsWaitJob = null
        update { it.copy(otpSent = false, otpMasked = "", smsWaiting = false, error = null, notice = null) }
    }

    /* ------------------------------------------------------------- register -- */

    /** Opens the in-app sign-up form. No invitation link is needed. */
    fun openRegister() {
        smsWaitJob?.cancel()
        smsWaitJob = null
        update {
            it.copy(
                stage = AccountStage.Register,
                busy = false,
                error = null,
                notice = null,
                phone = session.phone.orEmpty(),
                name = "",
                otpSent = false,
                otpMasked = "",
                smsWaiting = false,
            )
        }
    }

    fun closeRegister() {
        smsWaitJob?.cancel()
        smsWaitJob = null
        update {
            it.copy(
                stage = AccountStage.Login,
                error = null,
                notice = null,
                otpSent = false,
                otpMasked = "",
                smsWaiting = false,
            )
        }
    }

    /** Starts self sign-up: sends an SMS code, then the panel creates the account on verify. */
    fun startRegister(phone: String, name: String) {
        val digits = phone.filter { it in '0'..'9' }
        if (name.trim().length < 3) {
            update { it.copy(error = "نام و نام خانوادگی را کامل وارد کنید") }
            return
        }
        if (digits.length < 10) {
            update { it.copy(error = "شماره باید با ۰۹ شروع شود و ۱۱ رقم باشد") }
            return
        }
        smsWaitJob?.cancel()
        update {
            it.copy(
                busy = true,
                error = null,
                notice = null,
                phone = digits,
                name = name.trim(),
                otpSent = false,
                otpMasked = "",
                smsWaiting = false,
            )
        }
        scope.launch {
            val masked = try {
                client.requestOtp(digits)
            } catch (e: Throwable) {
                update { it.copy(busy = false, error = e.message ?: "ارسال کد انجام نشد") }
                return@launch
            }
            update {
                it.copy(
                    busy = false,
                    otpSent = true,
                    otpMasked = masked.ifBlank { digits },
                    notice = "کد شش‌رقمی به شمارهٔ شما ارسال شد",
                )
            }
            if (!platform.supportsSmsCode) return@launch
            if (platform.hasSmsCodePermission()) {
                launchRegisterSms(digits, name.trim())
            } else {
                platform.requestSmsCodePermission { granted ->
                    if (granted) launchRegisterSms(digits, name.trim())
                }
            }
        }
    }

    private fun launchRegisterSms(digits: String, name: String) {
        smsWaitJob?.cancel()
        smsWaitJob = scope.launch {
            update { it.copy(smsWaiting = true) }
            val code = platform.awaitSmsCode(90_000L)
            if (code == null) {
                update {
                    it.copy(
                        smsWaiting = false,
                        notice = "پیامک کد نرسید یا دیر شد؛ کد را دستی وارد کنید",
                    )
                }
                return@launch
            }
            update { it.copy(smsWaiting = false, busy = true) }
            confirmRegisterOtp(digits, name, code)
        }
    }

    fun verifyRegisterOtp(code: String) {
        val digits = code.filter { it in '0'..'9' }
        if (digits.length != 6) {
            update { it.copy(error = "کد شش‌رقمی را کامل وارد کنید") }
            return
        }
        val current = _state.value
        smsWaitJob?.cancel()
        smsWaitJob = null
        update { it.copy(busy = true, error = null, smsWaiting = false) }
        scope.launch { confirmRegisterOtp(current.phone, current.name, digits) }
    }

    private suspend fun confirmRegisterOtp(phone: String, name: String, code: String) {
        try {
            client.verifyOtp(phone, code, name)
            rememberPhone(phone)
            _state.value = AccountUi(
                stage = AccountStage.Loading,
                phone = phone,
                name = name,
                notice = "حساب شما ساخته شد؛ خوش آمدید",
            )
            refresh(greet = true)
        } catch (e: Throwable) {
            update {
                it.copy(
                    busy = false,
                    stage = AccountStage.Register,
                    error = e.message ?: "ثبت‌نام انجام نشد",
                )
            }
        }
    }

    /* --------------------------------------------------------------- forgot -- */

    fun openForgot() {
        smsWaitJob?.cancel()
        smsWaitJob = null
        update {
            it.copy(
                stage = AccountStage.Forgot,
                busy = false,
                error = null,
                notice = null,
                otpSent = false,
                smsWaiting = false,
            )
        }
    }

    fun closeForgot() = update {
        it.copy(stage = AccountStage.Login, error = null, notice = null, busy = false)
    }

    fun sendPasswordReset(phone: String) {
        val digits = phone.filter { it in '0'..'9' }
        if (digits.length < 10) {
            update { it.copy(error = "شماره باید با ۰۹ شروع شود و ۱۱ رقم باشد") }
            return
        }
        update { it.copy(busy = true, error = null, notice = null, phone = digits) }
        scope.launch {
            try {
                client.forgotPassword(digits)
                update {
                    it.copy(
                        busy = false,
                        notice = "اگر حسابی با این شماره باشد، لینک بازیابی رمز برایتان ارسال می‌شود",
                    )
                }
            } catch (e: Throwable) {
                update { it.copy(busy = false, error = e.message ?: "ارسال لینک بازیابی انجام نشد") }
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

    /* -------------------------------------------------------------- usage ---- */

    /**
     * Opens the «بستهٔ مصرفی» screen: the panel's volume packages, paid from the
     * wallet. Only the volume matters here; the account's end date does not change.
     */
    fun openUsage() {
        update { it.copy(stage = AccountStage.Usage, busy = true, error = null, notice = null) }
        scope.launch {
            val catalog = runCatching { client.catalog() }.getOrNull()
            val wallet = runCatching { client.wallet() }.getOrNull()
            update {
                val plans = (catalog ?: it.catalog).plans
                val picked = it.usagePlanId?.takeIf { id -> plans.any { plan -> plan.id == id } }
                    ?: plans.firstOrNull { plan -> plan.volumeGb >= (it.account?.volumeGb ?: 0.0).toInt() }?.id
                    ?: plans.firstOrNull()?.id
                it.copy(
                    stage = AccountStage.Usage,
                    busy = false,
                    catalog = catalog ?: it.catalog,
                    wallet = wallet ?: it.wallet,
                    walletBalanceIrial = wallet?.balanceIrial ?: it.walletBalanceIrial,
                    usagePlanId = picked,
                    error = if (plans.isEmpty()) "پنل هنوز بستهٔ مصرفی ندارد؛ چند دقیقهٔ دیگر دوباره تلاش کنید" else null,
                )
            }
        }
    }

    fun pickUsagePlan(planId: String) = update { it.copy(usagePlanId = planId) }

    fun closeUsage() {
        update { it.copy(stage = AccountStage.Account, usagePlanId = null, error = null) }
        refresh()
    }

    /**
     * Buys the picked volume package from the wallet balance.
     *
     * The panel makes one account per phone, so the package always goes on the
     * customer's order: a live account gets more volume (the end date stays), and an
     * ended account is charged with the new volume, which makes it work again.
     * Only a customer without any order gets a new one; it is paid from the wallet
     * when the balance is enough, else by card transfer.
     */
    fun buyUsagePackage() {
        val current = _state.value
        val plan = current.catalog.plans.firstOrNull { it.id == current.usagePlanId }
        if (plan == null) {
            update { it.copy(error = "یک بسته انتخاب کنید") }
            return
        }
        val balance = current.wallet?.balanceIrial ?: current.walletBalanceIrial ?: 0L
        if (balance < plan.priceIrial) {
            update { it.copy(error = "موجودی کیف پول برای این بسته کافی نیست؛ اول کیف پول را شارژ کنید") }
            return
        }
        update { it.copy(busy = true, error = null, notice = null) }
        scope.launch {
            val account = current.account
            val vpnOrderId = current.vpnOrderId
            try {
                if (!vpnOrderId.isNullOrBlank()) {
                    val volumeOrderId = client.addVolume(vpnOrderId, plan.id)
                    client.payWithWallet(volumeOrderId)
                    val wallet = runCatching { client.wallet() }.getOrNull()
                    val charged = account == null || account.ended
                    _state.value = _state.value.copy(
                        stage = AccountStage.Account,
                        busy = false,
                        usagePlanId = null,
                        wallet = wallet ?: _state.value.wallet,
                        walletBalanceIrial = wallet?.balanceIrial ?: _state.value.walletBalanceIrial,
                        notice = if (charged) {
                            "اکانت ${plan.volumeGb} گیگی با کیف پول خریداری شد و جای اکانت تمام‌شده را گرفت؛ لینک اتصال خودکار به‌روز می‌شود"
                        } else {
                            "${plan.volumeGb} گیگابایت به اکانت اضافه شد و مبلغ از کیف پول کسر شد؛ پایان زمان اکانت تغییری نکرد"
                        },
                    )
                    refresh()
                } else {
                    val order = client.createVariantOrder(plan.id, session.phone.orEmpty())
                    val paid = runCatching { client.payWithWallet(order.id) }.getOrNull()
                    if (paid != null) {
                        val wallet = runCatching { client.wallet() }.getOrNull()
                        _state.value = _state.value.copy(
                            stage = AccountStage.Account,
                            busy = false,
                            usagePlanId = null,
                            orderId = order.id,
                            paid = true,
                            wallet = wallet ?: _state.value.wallet,
                            walletBalanceIrial = wallet?.balanceIrial ?: _state.value.walletBalanceIrial,
                            notice = "اکانت ${plan.volumeGb} گیگی با کیف پول خریداری شد؛ لینک اتصال خودکار ثبت می‌شود",
                        )
                        refresh()
                    } else {
                        val detail = runCatching { client.order(order.id) }.getOrNull()
                        _state.value = _state.value.copy(
                            stage = AccountStage.Pending,
                            busy = false,
                            usagePlanId = null,
                            orderId = order.id,
                            cardNumber = order.cardNumber ?: _state.value.catalog.cardNumber,
                            amountIrial = detail?.amountIrial ?: order.amountIrial ?: plan.priceIrial,
                            paid = false,
                            receiptName = null,
                            receiptBytes = null,
                            notice = "سفارش بستهٔ ${plan.volumeGb} گیگی ثبت شد؛ پرداخت از کیف پول انجام نشد، رسید را همین‌جا بفرستید",
                        )
                    }
                }
            } catch (e: Throwable) {
                update { it.copy(busy = false, error = e.message ?: "خرید بستهٔ مصرفی انجام نشد") }
            }
        }
    }

    fun pickReceipt(name: String, bytes: ByteArray) {
        val check = inspectReceipt(name, bytes)
        if (check.problem != null) {
            update {
                it.copy(
                    stage = AccountStage.ReceiptError,
                    receiptError = check.problem,
                    receiptBack = AccountStage.Pending,
                    busy = false,
                    uploading = false,
                    error = null,
                )
            }
            return
        }
        update { it.copy(receiptName = check.fileName, receiptBytes = bytes, error = null) }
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
        update { it.copy(busy = true, uploading = true, error = null) }
        scope.launch {
            val name = current.receiptName.orEmpty()
            val upload = runCatching {
                client.uploadReceipt(
                    fileName = name.ifBlank { "receipt.jpg" },
                    mime = mimeOf(name),
                    bytes = bytes,
                )
            }
            val fileId = upload.getOrNull()
            if (fileId == null) {
                val reason = upload.exceptionOrNull()?.message ?: "ارسال تصویر انجام نشد"
                update {
                    it.copy(
                        busy = false,
                        uploading = false,
                        stage = AccountStage.ReceiptError,
                        receiptError = "تصویر رسید پذیرفته نشد: $reason",
                        receiptBack = AccountStage.Pending,
                    )
                }
                return@launch
            }
            try {
                client.payOrderCard(current.orderId, code, fileId)
                _state.value = _state.value.copy(
                    busy = false,
                    uploading = false,
                    paid = true,
                    receiptName = null,
                    receiptBytes = null,
                    notice = "رسید با موفقیت ثبت شد؛ منتظر تأیید کارشناسان باشید",
                )
            } catch (e: Throwable) {
                update { it.copy(busy = false, uploading = false, error = e.message ?: "ارسال رسید انجام نشد") }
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

    /** A receipt that passed the format check, with a file name the panel accepts. */
    private data class ReceiptCheck(val fileName: String, val problem: String?)

    /**
     * Checks the picked file before anything goes to the panel. The type comes from the
     * bytes, not from the file name: the Android picker often returns a name with no
     * extension. A file that is not a real image gets its own error screen.
     */
    private fun inspectReceipt(name: String, bytes: ByteArray): ReceiptCheck {
        if (bytes.isEmpty()) return ReceiptCheck(name, "فایل انتخاب‌شده خالی است؛ یک عکس واضح از رسید بگیرید")
        if (bytes.size > MAX_RECEIPT_BYTES) {
            return ReceiptCheck(name, "حجم تصویر رسید بیشتر از ۸ مگابایت است؛ عکس کوچک‌تری انتخاب کنید")
        }
        val ext = imageExtension(bytes)
        if (ext != null) return ReceiptCheck("receipt.$ext", null)

        val guessed = name.substringAfterLast('.', "").lowercase()
        val problem = if (guessed in ALLOWED_RECEIPT_EXT) {
            "فایل با پسوند «$guessed» تصویر سالم نیست یا ناقص دانلود شده؛ یک عکس تازه از رسید بگیرید"
        } else {
            "فرمت «${guessed.ifBlank { "نامشخص" }}» مجاز نیست. فقط JPG، PNG، WEBP یا HEIC بفرستید"
        }
        return ReceiptCheck(name, problem)
    }

    /** Reads the image type from the first bytes; null when the file is not an image. */
    private fun imageExtension(bytes: ByteArray): String? {
        fun at(index: Int, vararg text: String): Boolean {
            val raw = text.joinToString("")
            if (bytes.size < index + raw.length) return false
            return raw.indices.all { bytes[index + it].toInt().toChar() == raw[it] }
        }
        return when {
            bytes.size >= 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte() -> "jpg"
            at(0, "\u0089PNG") -> "png"
            at(0, "RIFF") && at(8, "WEBP") -> "webp"
            at(4, "ftyp") && HEIC_BRANDS.any { at(8, it) } -> "heic"
            else -> null
        }
    }

    /* --------------------------------------------------------------- wallet --- */

    fun openWallet() {
        update { it.copy(stage = AccountStage.Wallet, busy = true, error = null, notice = null) }
        scope.launch { loadWallet() }
    }

    private suspend fun loadWallet() {
        try {
            val wallet = client.wallet()
            _state.value = _state.value.copy(
                busy = false,
                wallet = wallet,
                walletBalanceIrial = wallet.balanceIrial,
            )
        } catch (e: Throwable) {
            update { it.copy(busy = false, error = e.message ?: "کیف پول خوانده نشد") }
        }
    }

    fun openTopUp() {
        update {
            it.copy(
                stage = AccountStage.TopUp,
                busy = true,
                error = null,
                notice = null,
                topUpReceiptName = null,
                topUpReceiptBytes = null,
            )
        }
        scope.launch {
            val catalog = runCatching { client.catalog() }.getOrNull()
            update {
                it.copy(
                    stage = AccountStage.TopUp,
                    busy = false,
                    catalog = catalog ?: it.catalog,
                    cardNumber = catalog?.cardNumber ?: it.cardNumber,
                )
            }
        }
    }

    fun pickTopUpReceipt(name: String, bytes: ByteArray) {
        val check = inspectReceipt(name, bytes)
        if (check.problem != null) {
            update {
                it.copy(
                    stage = AccountStage.ReceiptError,
                    receiptError = check.problem,
                    receiptBack = AccountStage.TopUp,
                    busy = false,
                    uploading = false,
                    error = null,
                )
            }
            return
        }
        update { it.copy(topUpReceiptName = check.fileName, topUpReceiptBytes = bytes, error = null) }
    }

    /** Leaves the receipt-error screen and goes back to the form that asked for it. */
    fun dismissReceiptError() {
        update { it.copy(stage = it.receiptBack, receiptError = null, busy = false, uploading = false) }
    }

    fun clearTopUpReceipt() = update { it.copy(topUpReceiptName = null, topUpReceiptBytes = null) }

    /**
     * Registers a card-transfer top-up. The panel keeps it "pending" until an operator
     * approves the real bank transfer, so the balance never grows from a receipt alone.
     */
    fun submitTopUp(amountTomanText: String, refCode: String, withReceipt: Boolean) {
        val amount = amountTomanText.filter { it in '0'..'9' }.toLongOrNull()
        if (amount == null || amount < 1_000) {
            update { it.copy(error = "مبلغ شارژ باید دست‌کم ۱٬۰۰۰ تومان باشد") }
            return
        }
        if (amount > 10_000_000) {
            update { it.copy(error = "حداکثر مبلغ هر شارژ ۱۰٬۰۰۰٬۰۰۰ تومان است") }
            return
        }
        val code = refCode.trim()
        if (code.length < 4) {
            update { it.copy(error = "شماره پیگیری انتقال را کامل وارد کنید") }
            return
        }
        val current = _state.value
        val bytes = current.topUpReceiptBytes
        if (withReceipt && bytes == null) {
            update { it.copy(error = "تصویر رسید انتقال را انتخاب کنید") }
            return
        }
        update { it.copy(busy = true, uploading = true, error = null) }
        scope.launch {
            val name = current.topUpReceiptName.orEmpty()
            val upload = bytes?.let { data ->
                runCatching {
                    client.uploadReceipt(
                        fileName = name.ifBlank { "receipt.jpg" },
                        mime = mimeOf(name),
                        bytes = data,
                    )
                }
            }
            val fileId = upload?.getOrNull()
            if (bytes != null && fileId == null) {
                val reason = upload?.exceptionOrNull()?.message ?: "ارسال تصویر انجام نشد"
                update {
                    it.copy(
                        busy = false,
                        uploading = false,
                        stage = AccountStage.ReceiptError,
                        receiptError = "تصویر رسید پذیرفته نشد: $reason",
                        receiptBack = AccountStage.TopUp,
                    )
                }
                return@launch
            }
            try {
                val topup = client.createTopup(amount, code, fileId)
                _state.value = _state.value.copy(
                    busy = false,
                    uploading = false,
                    stage = AccountStage.TopUpDone,
                    topUpReceiptName = null,
                    topUpReceiptBytes = null,
                    topUpRef = topup.id,
                    error = null,
                    notice = null,
                )
                loadWallet()
            } catch (e: Throwable) {
                update { it.copy(busy = false, uploading = false, error = e.message ?: "ثبت درخواست شارژ انجام نشد") }
            }
        }
    }

    fun backToWallet() {
        update { it.copy(stage = AccountStage.Wallet, error = null) }
        scope.launch { loadWallet() }
    }

    /* --------------------------------------------------------------- orders --- */

    fun openOrders() {
        update { it.copy(stage = AccountStage.Orders, busy = true, error = null, notice = null) }
        scope.launch {
            try {
                val orders = client.orders()
                _state.value = _state.value.copy(stage = AccountStage.Orders, busy = false, orders = orders)
            } catch (e: Throwable) {
                update { it.copy(busy = false, error = e.message ?: "سفارش‌ها خوانده نشد") }
            }
        }
    }

    /** Pays an order that is still waiting for money, straight from the wallet. */
    fun payOrderFromWallet(orderId: String) {
        update { it.copy(busy = true, error = null) }
        scope.launch {
            try {
                client.payWithWallet(orderId)
                _state.value = _state.value.copy(
                    busy = false,
                    notice = "پرداخت از کیف پول انجام شد؛ اکانت در حال ساخت است",
                )
                val orders = runCatching { client.orders() }.getOrNull()
                if (orders != null) update { it.copy(orders = orders) }
                runCatching { client.wallet() }.getOrNull()?.let { w ->
                    update { it.copy(wallet = w, walletBalanceIrial = w.balanceIrial) }
                }
            } catch (e: Throwable) {
                update { it.copy(busy = false, error = e.message ?: "پرداخت از کیف پول انجام نشد") }
            }
        }
    }

    /** Renews the live account with the wallet. The panel keeps the money safe on failure. */
    fun renewWithWallet() {
        val orderId = _state.value.vpnOrderId
        if (orderId.isNullOrBlank()) {
            update { it.copy(error = "سفارش اکانت پیدا نشد؛ صفحه را به‌روزرسانی کنید") }
            return
        }
        update { it.copy(busy = true, error = null) }
        scope.launch {
            try {
                val amount = client.renewWithWallet(orderId)
                val text = amount?.let { "تمدید انجام شد؛ ${it / 10} تومان از کیف پول کسر شد" }
                    ?: "تمدید انجام شد"
                _state.value = _state.value.copy(busy = false, notice = text)
                refresh()
            } catch (e: Throwable) {
                update { it.copy(busy = false, error = e.message ?: "تمدید انجام نشد") }
            }
        }
    }

    fun openNotifications() {
        update { it.copy(stage = AccountStage.Notices, busy = true, error = null, notice = null) }
        scope.launch {
            try {
                val items = client.notifications()
                _state.value = _state.value.copy(stage = AccountStage.Notices, busy = false, notices = items)
                if (items.any { !it.read }) {
                    client.markNotificationsRead()
                    _state.value = _state.value.copy(notices = items.map { it.copy(read = true) })
                }
            } catch (e: Throwable) {
                update { it.copy(busy = false, error = e.message ?: "اعلان‌ها خوانده نشد") }
            }
        }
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
        smsWaitJob?.cancel()
        smsWaitJob = null
        // Remove the VPN links the account imported into the app so the next
        // user (or a re-login) does not inherit them.
        repository.subscriptions.value
            .filter { it.name == ACCOUNT_NAME }
            .map { it.id }
            .forEach { repository.removeSubscription(it, alsoRemoveServers = true) }
        // Drop any password that was saved on this phone for biometric login.
        repository.putExtra("account.savedPhone", null)
        repository.putExtra("account.savedPassword", null)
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

    private fun rememberPhone(phone: String) {
        if (phone.isNotBlank()) repository.putExtra("account.savedPhone", phone)
    }

    private fun saveCredentials(phone: String, password: String) {
        repository.putExtra("account.savedPhone", phone)
        repository.putExtra("account.savedPassword", platform.encryptSecret(password))
    }

    private companion object {
        const val ACCOUNT_NAME = "ایلاین"
        const val MAX_RECEIPT_BYTES = 8 * 1024 * 1024
        val ALLOWED_RECEIPT_EXT = setOf("jpg", "jpeg", "png", "webp", "heic", "heif")
        val HEIC_BRANDS = setOf("heic", "heix", "heim", "heis", "hevc", "mif1", "msf1")
    }
}
