package dev.cluvex.zedsecure.ui.account

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import dev.cluvex.zedsecure.data.account.PanelClient
import dev.cluvex.zedsecure.data.account.PanelOrderRow
import dev.cluvex.zedsecure.data.account.PanelSession
import dev.cluvex.zedsecure.data.account.absolutePanelUrl
import dev.cluvex.zedsecure.data.account.absolutePanelImageUrl
import dev.cluvex.zedsecure.data.config.ConfigRepository
import dev.cluvex.zedsecure.platform.AppInfo
import dev.cluvex.zedsecure.shared.resources.Res
import dev.cluvex.zedsecure.shared.resources.account_not_configured
import dev.cluvex.zedsecure.ui.platform.LocalPlatform
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/* ---------------------------------------------------------------- palette -- */

/**
 * The account, wallet and orders screens follow the Aero palette when the Aero
 * design is active. The theme sets this flag before the content draws.
 */
object AccountAero {
    var active: Boolean = false
}

private val BgTop get() = if (AccountAero.active) Color(0xFFF8F6FF) else Color(0xFF0B0716)
private val BgBottom get() = if (AccountAero.active) Color(0xFFEFEAFF) else Color(0xFF170D2C)
private val CardBg get() = if (AccountAero.active) Color.White else Color(0xFF171029)
private val CardBgSoft get() = if (AccountAero.active) Color(0xFFF3EEFF) else Color(0xFF201635)
private val Purple get() = if (AccountAero.active) Color(0xFF6A4BFF) else Color(0xFF5B2BB5)
private val PurpleSoft get() = if (AccountAero.active) Color(0xFF8B6CFF) else Color(0xFF7B3FE4)
private val Lime get() = if (AccountAero.active) Color(0xFF6A4BFF) else Color(0xFFC9F53D)
private val LimeDeep get() = if (AccountAero.active) Color(0xFF8B6CFF) else Color(0xFF9BD10F)
private val Ink get() = if (AccountAero.active) Color.White else Color(0xFF10130A)
private val TextMain get() = if (AccountAero.active) Color(0xFF1E1A2E) else Color(0xFFF3EFFF)
private val TextMuted get() = if (AccountAero.active) Color(0xFF8B85A3) else Color(0xFF9C93B8)
private val FieldBg get() = if (AccountAero.active) Color(0xFFF6F3FF) else Color(0xFF1E1633)
private val Danger get() = if (AccountAero.active) Color(0xFFE5484D) else Color(0xFFE9576A)
private val Good get() = if (AccountAero.active) Color(0xFF16A34A) else Color(0xFF2ECC71)
private val OnAccent get() = if (AccountAero.active) Color.White else TextMain
private val Divider get() = if (AccountAero.active) Color(0xFFE9E3FA) else Color(0xFF2A2043)
private val FieldBorder get() = if (AccountAero.active) Color(0xFFDDD5FA) else Color(0xFF33264F)
private val DisabledBg get() = if (AccountAero.active) Color(0xFFD9D1F5) else Color(0xFF3B4252)
private val DangerSoft get() = if (AccountAero.active) Color(0xFFFDE4E5) else Color(0xFF2A1526)
private val SelectedBg get() = if (AccountAero.active) Color(0xFFEDE7FF) else Color(0xFF232B18)
private val CardBorder get() = if (AccountAero.active) Color(0xFFE9E3FA) else Color(0xFF2C2145)
private val MutedDot get() = if (AccountAero.active) Color(0xFFD9D1F5) else Color(0xFF3A2F55)
private val DashedBorder get() = if (AccountAero.active) Color(0xFFB9A8F5) else Color(0xFF4C3B72)
private val LogoBg get() = if (AccountAero.active) Color(0xFFEDE7FF) else Color(0xFF1A1030)
private val GaugeTrack get() = if (AccountAero.active) Color(0xFFEDE7FF) else Color(0xFF2B2142)
private val LimeSoftBg get() = if (AccountAero.active) Color(0xFFEDE7FF) else Color(0xFF17240F)
private val Pending get() = if (AccountAero.active) Color(0xFFB4690E) else Color(0xFFFFB74D)

@Composable
fun AccountScreen(
    baseUrl: String,
    innerPadding: PaddingValues,
    repository: ConfigRepository,
    autoUpdate: Boolean,
    onAutoUpdateChange: (Boolean) -> Unit,
    onActiveChanged: () -> Unit = {},
    onLinkImported: () -> Unit = {},
    onLoggedIn: () -> Unit = {},
) {
    if (baseUrl.isBlank()) {
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(Res.string.account_not_configured),
                style = TextStyle(color = TextMuted, fontSize = 14.sp),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(32.dp),
            )
        }
        return
    }

    val platform = LocalPlatform.current
    val controller = rememberAccountController(repository, baseUrl, platform)
    val ui by controller.state.collectAsState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(controller) { controller.refresh() }

    var wasLogin by remember { mutableStateOf(false) }
    LaunchedEffect(ui.stage) {
        if (ui.stage == AccountStage.Login) wasLogin = true
        if (wasLogin && ui.stage == AccountStage.Account) {
            wasLogin = false
            onLoggedIn()
        }
    }

    // صفحهٔ اکانت هر ۶۰ ثانیه خودکار و بی‌صدا به‌روزرسانی می‌شود.
    LaunchedEffect(controller, ui.stage) {
        if (ui.stage == AccountStage.Account) {
            while (true) {
                kotlinx.coroutines.delay(60_000)
                controller.refresh(silent = true)
            }
        }
    }

    // A tap on an account notification opens the notices screen.
    val noticesTick by AccountNoticesOpen.requests.collectAsState()
    LaunchedEffect(noticesTick, ui.stage) {
        if (ui.stage == AccountStage.Account && AccountNoticesOpen.consume()) {
            controller.openNotifications()
        }
    }

    // پیشنهاد شارژ کیف پول: حداکثر یک بار در روز، وقتی داشبورد حساب باز است.
    LaunchedEffect(ui.stage) {
        if (ui.stage == AccountStage.Account) platform.notifyWalletPromoIfDue()
    }

    // A tap on the wallet top-up promotion notification opens the wallet.
    val walletTick by AccountWalletOpen.requests.collectAsState()
    LaunchedEffect(walletTick, ui.stage) {
        if (ui.stage == AccountStage.Account && AccountWalletOpen.consume()) {
            controller.openWallet()
        }
    }

    // در انتظار تأیید مدیر، وضعیت هر ۳۰ ثانیه خودکار بررسی می‌شود.
    LaunchedEffect(controller, ui.stage) {
        if (ui.stage == AccountStage.Pending) {
            while (true) {
                kotlinx.coroutines.delay(30_000)
                controller.checkApproval(
                    onImported = {
                        onActiveChanged()
                        onLinkImported()
                    },
                )
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Brush.verticalGradient(listOf(BgTop, BgBottom))),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ui.error?.let { MessageCard(text = it, accent = Danger) }
                ui.notice?.let { MessageCard(text = it, accent = Lime) }

                if (ui.stage == AccountStage.Account && platform.supportsAccountAlerts && !platform.hasAlertPermission()) {
                    DarkCard {
                        Text(
                            text = "اعلان‌ها خاموش است",
                            style = TextStyle(color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = "برای دیدن هشدار شارژ کیف پول، تأیید پرداخت و اتمام حجم وقتی برنامه بسته است، اعلان‌ها را روشن کنید.",
                            style = TextStyle(color = TextMuted, fontSize = 12.sp),
                        )
                        LimeButton(
                            text = "باز کردن تنظیمات اعلان‌ها",
                            enabled = true,
                            onClick = { platform.openAlertSettings() },
                        )
                    }
                }

                when (ui.stage) {
                    AccountStage.Loading -> LoadingBlock()

                    AccountStage.Login -> LoginBlock(
                        phone = ui.phone.ifBlank { repository.getExtra("account.savedPhone").orEmpty() },
                        busy = ui.busy,
                        otpSent = ui.otpSent,
                        otpMasked = ui.otpMasked,
                        smsWaiting = ui.smsWaiting,
                        smsSupported = platform.supportsSmsCode,
                        savedPhone = repository.getExtra("account.savedPhone").orEmpty(),
                        savedPassword = platform.decryptSecret(repository.getExtra("account.savedPassword").orEmpty()),
                        biometricAvailable = platform.supportsBiometric,
                        onLogin = controller::login,
                        onRequestOtp = controller::requestOtp,
                        onVerifyOtp = controller::verifyOtp,
                        onQuickLogin = controller::startSmsLogin,
                        onCancelOtp = controller::cancelOtp,
                        onForgotPassword = controller::openForgot,
                        onRegister = controller::openRegister,
                    )

                    AccountStage.Register -> RegisterBlock(
                        ui = ui,
                        onSubmit = controller::startRegister,
                        onVerify = controller::verifyRegisterOtp,
                        onCancelOtp = controller::cancelOtp,
                        onBack = controller::closeRegister,
                    )

                    AccountStage.Forgot -> ForgotBlock(
                        ui = ui,
                        onSubmit = controller::sendPasswordReset,
                        onBack = controller::closeForgot,
                    )

                    AccountStage.Account -> DashboardBlock(
                        ui = ui,
                        autoUpdate = autoUpdate,
                        onAutoUpdateChange = onAutoUpdateChange,
                        onRefresh = controller::refresh,
                        onLogout = controller::logout,
                        onOrder = controller::openOrder,
                        onUsage = controller::openUsage,
                        onWallet = controller::openWallet,
                        onOrders = controller::openOrders,
                        onRenew = controller::renewWithWallet,
                        onNotices = controller::openNotifications,
                    )

                    AccountStage.Order -> PackagesBlock(
                        ui = ui,
                        onPick = controller::pick,
                        onSubmit = controller::submitOrder,
                        onCancel = controller::closeOrder,
                    )

                    AccountStage.Usage -> UsageBlock(
                        ui = ui,
                        onPick = controller::pickUsagePlan,
                        onBuy = controller::buyUsagePackage,
                        onRefresh = controller::openUsage,
                        onBack = controller::closeUsage,
                    )

                    AccountStage.Pending -> PaymentBlock(
                        ui = ui,
                        onPick = {
                            scope.launch {
                                val picked = platform.pickFileBytes()
                                if (picked != null) controller.pickReceipt(picked.name, picked.bytes)
                            }
                        },
                        onClearPick = controller::clearReceipt,
                        onPay = controller::submitPayment,
                        onCheck = {
                            controller.checkApproval(
                                onImported = {
                                    onActiveChanged()
                                    onLinkImported()
                                },
                            )
                        },
                        onBack = controller::refresh,
                    )

                    AccountStage.Success -> SuccessBlock(
                        ui = ui,
                        onHome = controller::openDashboard,
                    )

                    AccountStage.Wallet -> WalletBlock(
                        ui = ui,
                        onTopUp = controller::openTopUp,
                        onUsage = controller::openUsage,
                        onOrders = controller::openOrders,
                        onRefresh = controller::openWallet,
                        onBack = controller::openDashboard,
                    )

                    AccountStage.TopUp -> TopUpBlock(
                        ui = ui,
                        onPick = {
                            scope.launch {
                                val picked = platform.pickFileBytes()
                                if (picked != null) controller.pickTopUpReceipt(picked.name, picked.bytes)
                            }
                        },
                        onClearPick = controller::clearTopUpReceipt,
                        onSubmit = controller::submitTopUp,
                        onBack = controller::backToWallet,
                    )

                    AccountStage.TopUpDone -> TopUpDoneBlock(
                        ui = ui,
                        onWallet = controller::backToWallet,
                    )

                    AccountStage.ReceiptError -> ReceiptErrorBlock(
                        ui = ui,
                        onPickAgain = controller::dismissReceiptError,
                        onBack = controller::dismissReceiptError,
                    )

                    AccountStage.Orders -> OrdersBlock(
                        ui = ui,
                        onPay = controller::payOrderFromWallet,
                        onRenew = controller::renewWithWallet,
                        onRefresh = controller::openOrders,
                        onBack = controller::openDashboard,
                    )

                    AccountStage.Notices -> NoticesBlock(
                        ui = ui,
                        onRefresh = controller::openNotifications,
                        onBack = controller::openDashboard,
                        onWallet = controller::openWallet,
                    )
                }

                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

/* ----------------------------------------------------------------- blocks -- */

@Composable
private fun LoadingBlock() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(color = Lime, modifier = Modifier.size(26.dp))
    }
}

@Composable
private fun LoginBlock(
    phone: String,
    busy: Boolean,
    otpSent: Boolean,
    otpMasked: String,
    smsWaiting: Boolean = false,
    smsSupported: Boolean = false,
    savedPhone: String = "",
    savedPassword: String = "",
    biometricAvailable: Boolean = false,
    onLogin: (String, String) -> Unit,
    onRequestOtp: (String) -> Unit,
    onVerifyOtp: (String) -> Unit,
    onQuickLogin: (String) -> Unit = {},
    onCancelOtp: () -> Unit,
    onForgotPassword: () -> Unit,
    onRegister: () -> Unit,
) {
    val platform = LocalPlatform.current
    var phoneText by rememberSaveable(phone) { mutableStateOf(phone) }
    var password by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    // SMS login is the default; password login is one tap away.
    var useOtp by rememberSaveable { mutableStateOf(true) }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AuthTopBar()

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "ورود",
                style = TextStyle(color = TextMain, fontSize = 28.sp, fontWeight = FontWeight.Bold),
            )
            Text(
                text = if (useOtp) {
                    "شماره موبایل خود را وارد کنید تا کد ورود پیامک شود."
                } else {
                    "برای ورود به حساب، شماره موبایل و رمز عبور خود را وارد کنید."
                },
                style = TextStyle(color = TextMuted, fontSize = 12.sp),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 10.dp),
            )
        }

        if (!useOtp) {
            AuthField(
                value = phoneText,
                onChange = { phoneText = it },
                placeholder = "شماره موبایل",
                icon = "📱",
                keyboardType = KeyboardType.Phone,
            )
            AuthField(
                value = password,
                onChange = { password = it },
                placeholder = "رمز عبور",
                icon = "🔒",
                keyboardType = KeyboardType.Password,
                password = true,
                shown = showPassword,
                onToggleShow = { showPassword = !showPassword },
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "فراموشی رمز عبور؟",
                    style = TextStyle(color = Lime, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.clickable { onForgotPassword() },
                )
            }
            AuthButton(text = "ورود", enabled = !busy) { onLogin(phoneText, password) }
            AuthSwitchLine(
                question = "حساب ندارید؟",
                action = "ثبت‌نام کنید",
                onClick = onRegister,
            )
            AuthDivider()
            if (smsSupported) {
                OutlinedAuthButton(text = "ورود خودکار با پیامک", enabled = !busy) {
                    useOtp = true
                    onQuickLogin(phoneText)
                }
            }
            Text(
                text = "ورود با کد پیامکی (دستی)",
                style = TextStyle(color = TextMuted, fontSize = 12.sp),
                modifier = Modifier.fillMaxWidth().clickable { useOtp = true }.padding(vertical = 4.dp),
                textAlign = TextAlign.Center,
            )
        } else {
            AuthField(
                value = phoneText,
                onChange = { phoneText = it },
                placeholder = "شماره موبایل",
                icon = "📱",
                keyboardType = KeyboardType.Phone,
            )
            if (!otpSent) {
                if (smsSupported) {
                    AuthButton(text = "ورود خودکار با پیامک", enabled = !busy) {
                        onQuickLogin(phoneText)
                    }
                    Text(
                        text = "دریافت کد پیامکی برای ورود دستی",
                        style = TextStyle(color = TextMuted, fontSize = 12.sp),
                        modifier = Modifier.fillMaxWidth().clickable { onRequestOtp(phoneText) }.padding(vertical = 4.dp),
                        textAlign = TextAlign.Center,
                    )
                } else {
                    AuthButton(text = "ارسال کد پیامکی", enabled = !busy) { onRequestOtp(phoneText) }
                }
            } else {
                Text(
                    text = "کد برای ${otpMasked.ifBlank { phoneText }} ارسال شد",
                    style = TextStyle(color = TextMuted, fontSize = 12.sp),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (smsWaiting) {
                    Text(
                        text = "در انتظار پیامک… کد به‌طور خودکار وارد می‌شود",
                        style = TextStyle(color = Lime, fontSize = 12.sp),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                AuthField(
                    value = code,
                    onChange = { input -> code = input.filter { it in '0'..'9' }.take(6) },
                    placeholder = "کد شش‌رقمی",
                    icon = "🔑",
                    keyboardType = KeyboardType.Number,
                )
                AuthButton(text = "تأیید و ورود", enabled = !busy) { onVerifyOtp(code) }
                Text(
                    text = "ارسال دوباره",
                    style = TextStyle(color = TextMuted, fontSize = 12.sp),
                    modifier = Modifier.fillMaxWidth().clickable { onCancelOtp() }.padding(vertical = 2.dp),
                    textAlign = TextAlign.Center,
                )
            }
            Text(
                text = "ورود با رمز عبور",
                style = TextStyle(color = Lime, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                modifier = Modifier.fillMaxWidth().clickable {
                    useOtp = false
                    onCancelOtp()
                }.padding(vertical = 4.dp),
                textAlign = TextAlign.Center,
            )
        }

        if (biometricAvailable && savedPhone.isNotBlank() && savedPassword.isNotBlank()) {
            OutlinedAuthButton(
                text = "ورود با اثر انگشت / چهره",
                enabled = !busy,
            ) {
                platform.authenticateBiometric(
                    title = "ورود به ZedSecure",
                    subtitle = "برای ورود به حساب خود تأیید کنید",
                ) { ok ->
                    if (ok) onLogin(savedPhone, savedPassword)
                }
            }
        }

        if (smsSupported) {
            Text(
                text = "در ورود خودکار، برنامه فقط پیامک کد ورود را می‌خواند و چیزی ذخیره نمی‌کند.",
                style = TextStyle(color = TextMuted, fontSize = 10.sp),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun RegisterBlock(
    ui: AccountUi,
    onSubmit: (String, String) -> Unit,
    onVerify: (String) -> Unit,
    onCancelOtp: () -> Unit,
    onBack: () -> Unit,
) {
    var name by rememberSaveable(ui.name) { mutableStateOf(ui.name) }
    var phone by rememberSaveable(ui.phone) { mutableStateOf(ui.phone) }
    var code by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AuthTopBar(onBack = onBack)

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "ساخت حساب",
                style = TextStyle(color = TextMain, fontSize = 28.sp, fontWeight = FontWeight.Bold),
            )
            Text(
                text = "حساب جدید بسازید؛ برای ثبت‌نام به لینک دعوت نیازی نیست.",
                style = TextStyle(color = TextMuted, fontSize = 12.sp),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 10.dp),
            )
        }

        if (!ui.otpSent) {
            AuthField(
                value = name,
                onChange = { name = it },
                placeholder = "نام و نام خانوادگی",
                icon = "👤",
            )
            AuthField(
                value = phone,
                onChange = { phone = it },
                placeholder = "شماره موبایل",
                icon = "📱",
                keyboardType = KeyboardType.Phone,
            )
            AuthButton(
                text = "ساخت حساب",
                enabled = !ui.busy && name.isNotBlank() && phone.isNotBlank(),
            ) { onSubmit(phone, name) }
            AuthSwitchLine(
                question = "قبلاً حساب دارید؟",
                action = "وارد شوید",
                onClick = onBack,
            )
            Text(
                text = "ثبت‌نام با تأیید شماره موبایل از راه پیامک انجام می‌شود.",
                style = TextStyle(color = TextMuted, fontSize = 10.sp),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        } else {
            Text(
                text = "کد برای ${ui.otpMasked.ifBlank { phone }} ارسال شد",
                style = TextStyle(color = TextMuted, fontSize = 12.sp),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            if (ui.smsWaiting) {
                Text(
                    text = "در انتظار پیامک… کد به‌طور خودکار وارد می‌شود",
                    style = TextStyle(color = Lime, fontSize = 12.sp),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            AuthField(
                value = code,
                onChange = { input -> code = input.filter { it in '0'..'9' }.take(6) },
                placeholder = "کد شش‌رقمی",
                icon = "🔑",
                keyboardType = KeyboardType.Number,
            )
            AuthButton(text = "تأیید و ساخت حساب", enabled = !ui.busy) { onVerify(code) }
            Text(
                text = "تغییر شماره یا ارسال دوباره",
                style = TextStyle(color = TextMuted, fontSize = 12.sp),
                modifier = Modifier.fillMaxWidth().clickable { onCancelOtp() }.padding(vertical = 2.dp),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ForgotBlock(
    ui: AccountUi,
    onSubmit: (String) -> Unit,
    onBack: () -> Unit,
) {
    var phone by rememberSaveable(ui.phone) { mutableStateOf(ui.phone) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AuthTopBar(onBack = onBack)

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "بازیابی رمز عبور",
                style = TextStyle(color = TextMain, fontSize = 28.sp, fontWeight = FontWeight.Bold),
            )
            Text(
                text = "شماره موبایل خود را وارد کنید تا لینک بازیابی رمز برایتان ارسال شود.",
                style = TextStyle(color = TextMuted, fontSize = 12.sp),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 10.dp),
            )
        }

        AuthField(
            value = phone,
            onChange = { phone = it },
            placeholder = "شماره موبایل",
            icon = "📱",
            keyboardType = KeyboardType.Phone,
        )
        AuthButton(text = "ادامه", enabled = !ui.busy && phone.isNotBlank()) { onSubmit(phone) }
        AuthSwitchLine(
            question = "رمزتان یادتان آمد؟",
            action = "وارد شوید",
            onClick = onBack,
        )
        Text(
            text = "لینک بازیابی فقط به شماره‌ای ارسال می‌شود که در حساب ثبت شده است.",
            style = TextStyle(color = TextMuted, fontSize = 10.sp),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
    }
}

/* --------------------------------------------------------------- auth kit -- */

@Composable
private fun AuthTopBar(onBack: (() -> Unit)? = null) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .background(CardBgSoft, CircleShape)
                .border(1.dp, FieldBorder, CircleShape)
                .then(if (onBack != null) Modifier.clickable { onBack() } else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            if (onBack != null) {
                Text(
                    text = "→",
                    style = TextStyle(color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.Bold),
                )
            } else {
                ZLogo(size = 24)
            }
        }
    }
}

@Composable
private fun AuthField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    icon: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    password: Boolean = false,
    shown: Boolean = false,
    onToggleShow: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(FieldBg, RoundedCornerShape(50))
            .border(1.dp, FieldBorder, RoundedCornerShape(50))
            .padding(horizontal = 18.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(text = icon, style = TextStyle(fontSize = 15.sp))
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = TextStyle(color = TextMuted, fontSize = 13.sp),
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(color = TextMain, fontSize = 14.sp),
                cursorBrush = SolidColor(Lime),
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                visualTransformation = if (password && !shown) PasswordVisualTransformation() else VisualTransformation.None,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (onToggleShow != null) {
            Text(
                text = if (shown) "پنهان" else "نمایش",
                style = TextStyle(color = Lime, fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                modifier = Modifier.clickable { onToggleShow() },
            )
        }
    }
}

@Composable
private fun AuthButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = if (enabled) Lime else DisabledBg,
                shape = RoundedCornerShape(50),
            )
            .clickable(enabled = enabled) { onClick() }
            .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = TextStyle(
                color = if (enabled) Ink else TextMuted,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

@Composable
private fun OutlinedAuthButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardBg, RoundedCornerShape(50))
            .border(1.dp, PurpleSoft, RoundedCornerShape(50))
            .clickable(enabled = enabled) { onClick() }
            .padding(vertical = 15.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = TextStyle(color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
        )
    }
}

@Composable
private fun AuthSwitchLine(question: String, action: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = question, style = TextStyle(color = TextMuted, fontSize = 12.sp))
        Spacer(Modifier.size(6.dp))
        Text(
            text = action,
            style = TextStyle(color = Lime, fontSize = 12.sp, fontWeight = FontWeight.Bold),
            modifier = Modifier.clickable { onClick() },
        )
    }
}

@Composable
private fun AuthDivider() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.weight(1f).height(1.dp).background(Divider))
        Text(text = "یا", style = TextStyle(color = TextMuted, fontSize = 11.sp))
        Box(Modifier.weight(1f).height(1.dp).background(Divider))
    }
}

@Composable
private fun DashboardBlock(
    ui: AccountUi,
    autoUpdate: Boolean,
    onAutoUpdateChange: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
    onOrder: () -> Unit,
    onUsage: () -> Unit,
    onWallet: () -> Unit,
    onOrders: () -> Unit,
    onRenew: () -> Unit,
    onNotices: () -> Unit,
) {
    var showDetails by rememberSaveable { mutableStateOf(false) }

    TopBar(
        title = "سلام ${ui.name.ifBlank { "کاربر" }}",
        busy = ui.busy,
        onRefresh = onRefresh,
        onLogout = onLogout,
    )

    val account = ui.account
    if (account == null) {
        DarkCard {
            Text(
                text = "وضعیت اکانت از پنل خوانده نشد",
                style = TextStyle(color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.Bold),
            )
            Text(
                text = "اتصال به پنل را بررسی کنید و دوباره به‌روزرسانی بزنید.",
                style = TextStyle(color = TextMuted, fontSize = 12.sp),
            )
            LimeButton(text = "به‌روزرسانی", enabled = !ui.busy, onClick = onRefresh)
        }
        return
    }

    if (!account.active) {
        StatusChip(active = false)
        DarkCard {
            Text(
                text = "اکانتی روی این شماره فعال نیست",
                style = TextStyle(color = TextMain, fontSize = 16.sp, fontWeight = FontWeight.Bold),
            )
            Text(
                text = if (account.ended) {
                    "زمان یا حجم اکانت قبلی تمام شده است. برای هر شماره فقط یک اکانت ساخته می‌شود؛ با بستهٔ مصرفی همین اکانت را با کیف پول دوباره فعال کنید."
                } else {
                    "سفارش جدید ثبت کنید؛ بعد از تأیید مدیر، لینک اتصال خودکار در برنامه ثبت می‌شود."
                },
                style = TextStyle(color = TextMuted, fontSize = 12.sp),
            )
            LimeButton(text = "بستهٔ مصرفی با کیف پول  ＋", enabled = !ui.busy, onClick = onUsage)
            PurpleButton(text = "ثبت سفارش جدید  🛒", enabled = !ui.busy, onClick = onOrder)
            PurpleButton(text = "بازخوانی وضعیت", enabled = !ui.busy, onClick = onRefresh)
        }
        WalletStrip(balanceIrial = ui.walletBalanceIrial, onWallet = onWallet, onOrders = onOrders)
        NoticesLink(unread = ui.notices.count { !it.read }, onClick = onNotices)
        BestPlanCard(ui)
        return
    }

    StatusChip(active = true)

    val remainingGb = (account.volumeGb - account.usedGb).coerceAtLeast(0.0)
    val usedPct = if (account.volumeGb <= 0.0) 0.0 else (account.usedGb / account.volumeGb * 100.0)

    Gauge(
        remainingGb = remainingGb,
        usedPct = usedPct,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StatCard(
            title = "زمان باقی مانده",
            value = if (account.noTimeLimit) "بدون محدودیت" else "${fa(account.daysLeft.toString())} روز",
            modifier = Modifier.weight(1f),
        )
        StatCard(
            title = "حجم مصرف شده",
            value = "${fa(num(account.usedGb))} GB",
            modifier = Modifier.weight(1f),
        )
    }

    PurpleButton(text = "بستهٔ مصرفی (فقط حجم)  ＋", enabled = !ui.busy, onClick = onUsage)

    val endedOrExhausted = account.ended || account.usedGb >= account.volumeGb ||
        (!account.noTimeLimit && account.daysLeft <= 0)
    if (endedOrExhausted) {
        PurpleButton(
            text = if (account.ended) "تمدید اشتراک (دورهٔ جدید)" else "تمدید حجم / زمان",
            enabled = !ui.busy,
            onClick = onOrder,
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { showDetails = !showDetails }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "مشاهده جزئیات",
            style = TextStyle(color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
        )
        Text(
            text = if (showDetails) "▴" else "▾",
            style = TextStyle(color = TextMuted, fontSize = 14.sp),
        )
    }

    WalletStrip(balanceIrial = ui.walletBalanceIrial, onWallet = onWallet, onOrders = onOrders)
    NoticesLink(unread = ui.notices.count { !it.read }, onClick = onNotices)

    if (ui.renewable && !ui.vpnOrderId.isNullOrBlank()) {
        PurpleButton(text = "تمدید با کیف پول  ↻", enabled = !ui.busy, onClick = onRenew)
    }

    if (showDetails) {
        DetailsCard(ui = ui, account = account)
        DarkCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Switch(
                    checked = autoUpdate,
                    onCheckedChange = onAutoUpdateChange,
                    colors = SwitchDefaults.colors(checkedThumbColor = Ink, checkedTrackColor = Lime),
                )
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text(
                        text = "به‌روزرسانی روزانه لینک",
                        style = TextStyle(color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        text = "هر ۲۴ ساعت یک‌بار لینک اشتراک تازه می‌شود",
                        style = TextStyle(color = TextMuted, fontSize = 11.sp),
                        textAlign = TextAlign.End,
                    )
                }
            }
        }
    }

    BestPlanCard(ui)
}

@Composable
private fun DetailsCard(ui: AccountUi, account: dev.cluvex.zedsecure.data.account.PanelAccount) {
    val link = ui.subscription?.takeIf { it.has && it.link.isNotBlank() }
    DarkCard {
        Text(
            text = "اطلاعات حساب",
            style = TextStyle(color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.Bold),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (account.ended) "غیرفعال" else "فعال",
                style = TextStyle(color = if (account.ended) Danger else Good, fontSize = 12.sp),
            )
            Text(text = "وضعیت", style = TextStyle(color = TextMuted, fontSize = 12.sp))
        }
        InfoRow("حجم باقی مانده", "${fa(num((account.volumeGb - account.usedGb).coerceAtLeast(0.0)))} GB")
        InfoRow("حجم مصرف شده", "${fa(num(account.usedGb))} GB از ${fa(num(account.volumeGb))} GB")
        InfoRow(
            "زمان باقی مانده",
            if (account.noTimeLimit) "بدون محدودیت"
            else "${fa(account.daysLeft.toString())} روز و ${fa(account.hoursLeft.toString())} ساعت",
        )
        InfoRow(
            "کیف پول",
            ui.walletBalanceIrial?.let { "${fa(grouped(it))} تومان" } ?: "—",
        )
        Text(
            text = if (link != null) {
                "لینک اشتراک در برنامه ثبت شد؛ گروه «انتخاب خودکار» این اکانت فعال است."
            } else {
                "لینک اتصال هنوز از پنل خوانده نشده؛ بعد از تأیید مدیر خودکار ثبت می‌شود."
            },
            style = TextStyle(color = TextMuted, fontSize = 11.sp),
        )
    }
}

@Composable
private fun BestPlanCard(ui: AccountUi) {
    val amount = ui.amountIrial
    if (amount != null) {
        DarkCard {
            Text(
                text = "اعتبار قابل پرداخت",
                style = TextStyle(color = TextMuted, fontSize = 12.sp),
            )
            Text(
                text = "${fa(grouped(amount))} تومان",
                style = TextStyle(color = TextMain, fontSize = 20.sp, fontWeight = FontWeight.Bold),
            )
        }
    }
}

@Composable
private fun PackagesBlock(
    ui: AccountUi,
    onPick: (Int?, Int?) -> Unit,
    onSubmit: () -> Unit,
    onCancel: () -> Unit,
) {
    val catalog = ui.catalog
    val volumes = catalog.volumes.ifEmpty { listOf(6, 10, 20) }
    val durations = catalog.durations.ifEmpty { listOf(30) }

    ScreenHeader(title = "انتخاب بستهٔ اشتراک", onBack = onCancel)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        volumes.forEach { volume ->
            durations.forEach { days ->
                val price = catalog.priceIrial(volume, days)
                val selected = ui.volumeGb == volume && ui.days == days
                PlanCard(
                    volumeGb = volume,
                    days = days,
                    priceIrial = price,
                    selected = selected,
                    onClick = { onPick(volume, days) },
                )
            }
        }
    }

    val amount = ui.volumeGb?.let { v -> ui.days?.let { d -> catalog.priceIrial(v, d) } } ?: ui.amountIrial
    DarkCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = amount?.let { "${fa(grouped(it))} تومان" } ?: "—",
                style = TextStyle(color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.Bold),
            )
            Text(
                text = "اعتبار قابل پرداخت:",
                style = TextStyle(color = TextMuted, fontSize = 12.sp),
            )
        }
        LimeButton(
            text = "ثبت سفارش  🛒",
            enabled = !ui.busy && ui.volumeGb != null && ui.days != null,
            onClick = onSubmit,
        )
        Text(
            text = "بعد از ثبت سفارش، پرداخت کارت به کارت و ارسال رسید همین‌جا داخل برنامه انجام می‌شود.",
            style = TextStyle(color = TextMuted, fontSize = 11.sp),
        )
    }
}

@Composable
private fun UsageBlock(
    ui: AccountUi,
    onPick: (String) -> Unit,
    onBuy: () -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
) {
    val plans = ui.catalog.plans
    val balance = ui.wallet?.balanceIrial ?: ui.walletBalanceIrial ?: 0L
    val picked = plans.firstOrNull { it.id == ui.usagePlanId }

    ScreenHeader(title = "بستهٔ مصرفی", onBack = onBack)

    DarkCard {
        Text(
            text = "فقط حجم مهم است",
            style = TextStyle(color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.Bold),
        )
        Text(
            text = "در این بسته زمان اکانت کمتر نمی‌شود. حجم بسته به اکانت اضافه می‌شود و مبلغ آن از موجودی کیف پول کم می‌شود. اگر زمان یا حجم اکانت تمام شده باشد، همین بسته آن را دوباره فعال می‌کند.",
            style = TextStyle(color = TextMuted, fontSize = 12.sp),
        )
    }

    if (plans.isEmpty()) {
        DarkCard {
            Text(
                text = "بسته‌ای برای خرید نیست",
                style = TextStyle(color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.Bold),
            )
            Text(
                text = "پنل هنوز بستهٔ مصرفی تعریف نکرده است. چند دقیقهٔ دیگر «بازخوانی» را بزنید یا با پشتیبانی تماس بگیرید.",
                style = TextStyle(color = TextMuted, fontSize = 12.sp),
            )
            LimeButton(text = "بازخوانی", enabled = !ui.busy, onClick = onRefresh)
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        plans.forEach { plan ->
            UsagePlanCard(
                volumeGb = plan.volumeGb,
                priceIrial = plan.priceIrial,
                pricePerGbIrial = plan.pricePerGbIrial,
                selected = plan.id == ui.usagePlanId,
                onClick = { onPick(plan.id) },
            )
        }
    }

    DarkCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = (picked?.priceIrial ?: 0L).let { "${fa(grouped(it / 10))} تومان" },
                style = TextStyle(color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.Bold),
            )
            Text(
                text = "مبلغ بسته:",
                style = TextStyle(color = TextMuted, fontSize = 12.sp),
            )
        }
        InfoRow("موجودی کیف پول", "${fa(grouped(balance / 10))} تومان")
        if (picked != null && balance >= picked.priceIrial) {
            InfoRow("موجودی بعد از خرید", "${fa(grouped((balance - picked.priceIrial) / 10))} تومان")
        }
        LimeButton(
            text = "خرید و افزودن حجم",
            enabled = !ui.busy && picked != null && balance >= (picked?.priceIrial ?: 0L),
            onClick = onBuy,
        )
        if (picked != null && balance < picked.priceIrial) {
            Text(
                text = "موجودی کیف پول برای این بسته کافی نیست؛ اول کیف پول را شارژ کنید.",
                style = TextStyle(color = Danger, fontSize = 11.sp),
            )
        }
        Text(
            text = "پرداخت فقط از موجودی کیف پول انجام می‌شود و اکانت بلافاصله به‌روز می‌شود. برای هر شماره یک اکانت دارید؛ اکانت تازه ساخته نمی‌شود.",
            style = TextStyle(color = TextMuted, fontSize = 11.sp),
        )
    }
}

@Composable
private fun UsagePlanCard(
    volumeGb: Int,
    priceIrial: Long,
    pricePerGbIrial: Long,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = if (selected) SelectedBg else CardBg,
                shape = RoundedCornerShape(20.dp),
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) Lime else CardBorder,
                shape = RoundedCornerShape(20.dp),
            )
            .clickable { onClick() }
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .background(
                    color = if (selected) Lime else Color.Transparent,
                    shape = CircleShape,
                )
                .border(1.5.dp, if (selected) Lime else TextMuted, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Text("✓", style = TextStyle(color = Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold))
            }
        }
        Column(
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "${fa(volumeGb.toString())} گیگابایت",
                style = TextStyle(color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.Bold),
            )
            Text(
                text = "هر گیگ ${fa(grouped(pricePerGbIrial / 10))} تومان · بدون محدودیت زمان",
                style = TextStyle(color = TextMuted, fontSize = 11.sp),
            )
            Text(
                text = "${fa(grouped(priceIrial / 10))} تومان",
                style = TextStyle(color = if (selected) Lime else TextMuted, fontSize = 12.sp),
            )
        }
        CylinderIcon()
    }
}

@Composable
private fun PlanCard(
    volumeGb: Int,
    days: Int,
    priceIrial: Long?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = if (selected) SelectedBg else CardBg,
                shape = RoundedCornerShape(20.dp),
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) Lime else CardBorder,
                shape = RoundedCornerShape(20.dp),
            )
            .clickable { onClick() }
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .background(
                    color = if (selected) Lime else Color.Transparent,
                    shape = CircleShape,
                )
                .border(1.5.dp, if (selected) Lime else TextMuted, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Text("✓", style = TextStyle(color = Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold))
            }
        }
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "${fa(volumeGb.toString())} گیگابایت",
                style = TextStyle(color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.Bold),
            )
            Text(
                text = "${fa(days.toString())} روزه",
                style = TextStyle(color = TextMuted, fontSize = 11.sp),
            )
            Text(
                text = priceIrial?.let { "${fa(grouped(it))} تومان" } ?: "قیمت از پنل خوانده می‌شود",
                style = TextStyle(color = if (selected) Lime else TextMuted, fontSize = 12.sp),
            )
        }
        CylinderIcon()
    }
}

@Composable
private fun PaymentBlock(
    ui: AccountUi,
    onPick: () -> Unit,
    onClearPick: () -> Unit,
    onPay: (String) -> Unit,
    onCheck: () -> Unit,
    onBack: () -> Unit,
) {
    var refCode by rememberSaveable { mutableStateOf("") }

    ScreenHeader(title = "پرداخت و ارسال رسید", onBack = onBack)

    if (!ui.paid) {
        DarkCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = ui.amountIrial?.let { "${fa(grouped(it))} تومان" } ?: "—",
                    style = TextStyle(color = TextMain, fontSize = 20.sp, fontWeight = FontWeight.Bold),
                )
                Text(
                    text = "مبلغ قابل پرداخت",
                    style = TextStyle(color = TextMuted, fontSize = 12.sp),
                )
            }
            ui.cardNumber?.takeIf { it.isNotBlank() }?.let {
                InfoRow("شمارهٔ کارت", fa(it))
            }
            Text(
                text = "لطفا رسید پرداخت خود را آپلود کنید",
                style = TextStyle(color = TextMuted, fontSize = 12.sp),
            )
        }

        DashedPicker(
            label = if (ui.receiptName == null) "انتخاب تصویر رسید" else "تغییر تصویر رسید",
            hint = ui.receiptName ?: "با عکس گرفتن از رسید پرداخت",
            onClick = onPick,
        )
        if (ui.receiptName != null) {
            Text(
                text = "حذف تصویر",
                style = TextStyle(color = Danger, fontSize = 11.sp),
                modifier = Modifier.clickable { onClearPick() },
            )
        }

        DarkField(
            value = refCode,
            onChange = { refCode = it },
            placeholder = "کد پیگیری / ۴ رقم آخر کارت",
            keyboardType = KeyboardType.Number,
        )

        if (ui.uploading) {
            UploadProgressCard()
        }

        LimeButton(
            text = if (ui.uploading) "در حال آپلود تصویر…" else "ثبت پرداخت و ارسال  ➤",
            enabled = !ui.busy && ui.receiptName != null && refCode.isNotBlank(),
            onClick = { onPay(refCode) },
        )
        Text(
            text = "پس از تأیید مدیر، اکانت شما به صورت خودکار فعال می‌شود.",
            style = TextStyle(color = TextMuted, fontSize = 11.sp),
        )
    }

    TrackingCard(ui = ui)

    LimeButton(text = "بررسی وضعیت تأیید", enabled = !ui.busy, onClick = onCheck)
    Text(
        text = "بازگشت به حساب من",
        style = TextStyle(color = TextMuted, fontSize = 12.sp),
        modifier = Modifier.fillMaxWidth().clickable { onBack() }.padding(vertical = 6.dp),
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun TrackingCard(ui: AccountUi) {
    DarkCard {
        Text(
            text = "پیگیری سفارش",
            style = TextStyle(color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.Bold),
        )
        if (ui.orderId.isNotBlank()) {
            InfoRow("شمارهٔ سفارش", fa(ui.orderId))
        }
        TimelineStep(title = "ثبت سفارش", done = true, last = false)
        TimelineStep(title = if (ui.paid) "پرداخت انجام شد" else "در انتظار پرداخت", done = ui.paid, last = false)
        TimelineStep(
            title = "در انتظار تأیید مدیر",
            done = false,
            active = ui.paid,
            last = false,
            hint = if (ui.paid) "لطفا منتظر بمانید…" else null,
        )
        TimelineStep(title = "حساب فعال می‌شود", done = false, last = true)
        Text(
            text = "پس از تأیید، اکانت شما به صورت خودکار فعال می‌شود.",
            style = TextStyle(color = TextMuted, fontSize = 11.sp),
        )
    }
}

@Composable
private fun TimelineStep(
    title: String,
    done: Boolean,
    last: Boolean,
    active: Boolean = false,
    hint: String? = null,
) {
    val dotColor = when {
        done -> Good
        active -> PurpleSoft
        else -> MutedDot
    }
    Row(
        modifier = Modifier.fillMaxWidth().height(if (hint != null) 46.dp else 34.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.Center,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier.size(16.dp).background(dotColor, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (done) {
                        Text("✓", style = TextStyle(color = Color.White, fontSize = 9.sp))
                    } else if (active) {
                        Box(Modifier.size(6.dp).background(Color.White, CircleShape))
                    }
                }
                Text(
                    text = title,
                    style = TextStyle(
                        color = if (done || active) TextMain else TextMuted,
                        fontSize = 13.sp,
                    ),
                )
            }
            if (hint != null) {
                Text(
                    text = hint,
                    style = TextStyle(color = TextMuted, fontSize = 11.sp),
                    modifier = Modifier.padding(start = 24.dp),
                )
            }
        }
    }
    if (!last) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Divider),
        )
    }
}

@Composable
private fun SuccessBlock(ui: AccountUi, onHome: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier.size(104.dp).background(Good, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text("✓", style = TextStyle(color = Color.White, fontSize = 52.sp, fontWeight = FontWeight.Bold))
        }
        Text(
            text = "حساب شما فعال شد!",
            style = TextStyle(color = TextMain, fontSize = 24.sp, fontWeight = FontWeight.Bold),
        )
        Text(
            text = "لینک اتصال به صورت خودکار به برنامه اضافه شد.",
            style = TextStyle(color = TextMuted, fontSize = 13.sp),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        LimeButton(text = "ورود به صفحه اصلی  ⌂", enabled = true, onClick = onHome)
    }
}

/* ------------------------------------------------------------------ atoms -- */

@Composable
private fun TopBar(
    title: String,
    busy: Boolean,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ZLogo(size = 30)
            Text(
                text = title,
                style = TextStyle(color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.Bold),
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (busy) {
                CircularProgressIndicator(color = Lime, modifier = Modifier.size(14.dp))
            }
            Text(
                text = "به‌روزرسانی",
                style = TextStyle(color = TextMuted, fontSize = 11.sp),
                modifier = Modifier.clickable { onRefresh() }.padding(horizontal = 4.dp, vertical = 6.dp),
            )
            Text(
                text = "خروج",
                style = TextStyle(color = Danger, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                modifier = Modifier
                    .clickable { onLogout() }
                    .background(DangerSoft, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun ScreenHeader(title: String, onBack: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        if (onBack != null) {
            Text(
                text = "بازگشت",
                style = TextStyle(color = TextMuted, fontSize = 12.sp),
                modifier = Modifier.clickable { onBack() },
            )
        } else {
            Spacer(Modifier.size(40.dp))
        }
        Text(
            text = title,
            style = TextStyle(color = TextMain, fontSize = 17.sp, fontWeight = FontWeight.Bold),
        )
        ZLogo(size = 26)
    }
}

@Composable
private fun StatusChip(active: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (active) Lime else DangerSoft, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (active) "✓  حساب شما فعال است" else "✕  حساب شما غیرفعال است",
            style = TextStyle(
                color = if (active) Ink else Danger,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

@Composable
private fun Gauge(remainingGb: Double, usedPct: Double) {
    val remainingFraction = (1.0 - usedPct / 100.0).coerceIn(0.0, 1.0).toFloat()
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(190.dp)) {
            val stroke = 16.dp.toPx()
            val inset = stroke / 2
            drawArc(
                color = GaugeTrack,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
                topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
            )
            if (remainingFraction > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(LimeDeep, Lime, Lime)),
                    startAngle = 135f,
                    sweepAngle = 270f * remainingFraction,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                    topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                    size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${fa(num(remainingGb))} GB",
                style = TextStyle(color = TextMain, fontSize = 32.sp, fontWeight = FontWeight.Bold),
            )
            Text(
                text = "حجم باقی مانده",
                style = TextStyle(color = TextMuted, fontSize = 12.sp),
            )
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(CardBg, RoundedCornerShape(18.dp))
            .border(1.dp, Divider, RoundedCornerShape(18.dp))
            .padding(vertical = 16.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = value,
            style = TextStyle(color = TextMain, fontSize = 20.sp, fontWeight = FontWeight.Bold),
        )
        Text(
            text = title,
            style = TextStyle(color = TextMuted, fontSize = 11.sp),
        )
    }
}

@Composable
private fun LimeButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = if (enabled) Lime else DisabledBg,
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(enabled = enabled) { onClick() }
            .padding(vertical = 15.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = TextStyle(
                color = if (enabled) Ink else TextMuted,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

@Composable
private fun PurpleButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = if (enabled) Purple else DisabledBg,
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(enabled = enabled) { onClick() }
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = TextStyle(color = OnAccent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
        )
    }
}

@Composable
private fun DarkField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    password: Boolean = false,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(FieldBg, RoundedCornerShape(14.dp))
            .border(1.dp, FieldBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 15.dp),
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = TextStyle(color = TextMuted, fontSize = 13.sp),
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(color = TextMain, fontSize = 14.sp),
            cursorBrush = SolidColor(Lime),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun DashedPicker(label: String, hint: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                drawRoundRect(
                    color = DashedBorder,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f)),
                    ),
                    cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                )
            }
            .clickable { onClick() }
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier.size(46.dp).background(Divider, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text("▣", style = TextStyle(color = Lime, fontSize = 20.sp))
        }
        Text(text = label, style = TextStyle(color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.SemiBold))
        Text(text = hint, style = TextStyle(color = TextMuted, fontSize = 11.sp), textAlign = TextAlign.Center)
    }
}

@Composable
private fun CylinderIcon() {
    Column(
        modifier = Modifier.size(34.dp).background(Divider, RoundedCornerShape(10.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("▤", style = TextStyle(color = PurpleSoft, fontSize = 16.sp))
    }
}

@Composable
private fun ZLogo(size: Int) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .background(LogoBg, RoundedCornerShape((size / 3).dp))
            .border(2.dp, PurpleSoft, RoundedCornerShape((size / 3).dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "Z",
            style = TextStyle(
                color = TextMain,
                fontSize = (size * 0.5).sp,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = value, style = TextStyle(color = TextMain, fontSize = 12.sp))
        Text(text = label, style = TextStyle(color = TextMuted, fontSize = 12.sp))
    }
}

@Composable
private fun MessageCard(text: String, accent: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardBgSoft, RoundedCornerShape(12.dp))
            .padding(12.dp),
    ) {
        Text(
            text = text,
            style = TextStyle(color = accent, fontSize = 12.sp),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Start,
        )
    }
}

@Composable
private fun DarkCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CardBg, RoundedCornerShape(20.dp))
            .border(1.dp, Divider, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

/* ----------------------------------------------------------------- wallet -- */

@Composable
private fun WalletStrip(balanceIrial: Long?, onWallet: () -> Unit, onOrders: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardBg, RoundedCornerShape(18.dp))
            .border(1.dp, Divider, RoundedCornerShape(18.dp))
            .clickable { onWallet() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "سفارش‌ها ←",
            style = TextStyle(color = TextMuted, fontSize = 12.sp),
            modifier = Modifier.clickable { onOrders() },
        )
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = balanceIrial?.let { "${fa(grouped(it / 10))} تومان" } ?: "—",
                style = TextStyle(color = TextMain, fontSize = 17.sp, fontWeight = FontWeight.Bold),
            )
            Text(
                text = "موجودی کیف پول · شارژ",
                style = TextStyle(color = Lime, fontSize = 11.sp),
            )
        }
    }
}

@Composable
private fun WalletBlock(
    ui: AccountUi,
    onTopUp: () -> Unit,
    onUsage: () -> Unit,
    onOrders: () -> Unit,
    showOrders: Boolean = true,
    onRefresh: () -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val wallet = ui.wallet
    ScreenHeader(title = "کیف پول", onBack = onBack)

    DarkCard {
        Text(
            text = "موجودی قابل استفاده",
            style = TextStyle(color = TextMuted, fontSize = 12.sp),
        )
        Text(
            text = "${fa(grouped(((wallet?.balanceIrial ?: ui.walletBalanceIrial ?: 0L) / 10)))} تومان",
            style = TextStyle(color = Lime, fontSize = 26.sp, fontWeight = FontWeight.Bold),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            WalletStat(
                title = "در انتظار تأیید",
                value = wallet?.pendingIrial ?: 0L,
                modifier = Modifier.weight(1f),
            )
            WalletStat(
                title = "مجموع خرید",
                value = wallet?.spentIrial ?: 0L,
                modifier = Modifier.weight(1f),
            )
        }
    }

    LimeButton(text = "شارژ کیف پول  +", enabled = !ui.busy, onClick = onTopUp)
    PurpleButton(text = "بستهٔ مصرفی (فقط حجم)  ＋", enabled = !ui.busy, onClick = onUsage)
    if (showOrders) {
        PurpleButton(text = "سفارش‌های من", enabled = !ui.busy, onClick = onOrders)
    }

    val topups = wallet?.topups.orEmpty()
    if (topups.isNotEmpty()) {
        DarkCard {
            Text(
                text = "درخواست‌های شارژ",
                style = TextStyle(color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.Bold),
            )
            topups.take(6).forEach { topup ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = topup.statusFa.ifBlank { topup.status },
                        style = TextStyle(
                            color = when (topup.status) {
                                "approved" -> Good
                                "pending" -> Pending
                                else -> Danger
                            },
                            fontSize = 11.sp,
                        ),
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${fa(grouped(topup.amountIrial / 10))} تومان",
                            style = TextStyle(color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                        )
                        Text(
                            text = fa(topup.createdAt.take(10)),
                            style = TextStyle(color = TextMuted, fontSize = 10.sp),
                        )
                    }
                }
                topup.rejectReason?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = "دلیل رد: $it",
                        style = TextStyle(color = Danger, fontSize = 10.sp),
                    )
                }
            }
        }
    }

    DarkCard {
        Text(
            text = "تراکنش‌های اخیر",
            style = TextStyle(color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.Bold),
        )
        val transactions = wallet?.transactions.orEmpty()
        if (transactions.isEmpty()) {
            Text(
                text = "هنوز تراکنشی ثبت نشده است.",
                style = TextStyle(color = TextMuted, fontSize = 12.sp),
            )
        }
        transactions.take(15).forEach { tx ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = (if (tx.amountIrial < 0) "−" else "+") + "${fa(grouped(kotlin.math.abs(tx.amountIrial) / 10))}",
                    style = TextStyle(
                        color = if (tx.amountIrial < 0) TextMain else Good,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = txLabel(tx.type),
                        style = TextStyle(color = TextMuted, fontSize = 11.sp),
                    )
                    Text(
                        text = fa(tx.createdAt.take(10)),
                        style = TextStyle(color = TextMuted, fontSize = 10.sp),
                    )
                }
            }
        }
    }

    Text(
        text = "به‌روزرسانی",
        style = TextStyle(color = TextMuted, fontSize = 12.sp),
        modifier = Modifier.fillMaxWidth().clickable { onRefresh() }.padding(vertical = 6.dp),
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun WalletStat(title: String, value: Long, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(CardBgSoft, RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = "${fa(grouped(value / 10))} تومان",
            style = TextStyle(color = TextMain, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
        )
        Text(text = title, style = TextStyle(color = TextMuted, fontSize = 10.sp))
    }
}

/* ---------------------------------------------------------------- top up --- */

@Composable
private fun TopUpBlock(
    ui: AccountUi,
    onPick: () -> Unit,
    onClearPick: () -> Unit,
    onSubmit: (String, Boolean) -> Unit,
    onBack: () -> Unit,
) {
    var amount by rememberSaveable { mutableStateOf("") }
    val platform = LocalPlatform.current

    ScreenHeader(title = "شارژ کیف پول", onBack = onBack)

    DarkCard {
        Text(
            text = "مبلغ شارژ به تومان",
            style = TextStyle(color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
        )
        AmountInput(
            value = if (amount.isBlank()) "" else fa(grouped(amount.toLongOrNull() ?: 0L)),
            onChange = { input -> amount = digitsOf(input).take(8) },
        )
        Text(
            text = "دست‌کم ۱٬۰۰۰ و حداکثر ۱۰٬۰۰۰٬۰۰۰ تومان در هر درخواست.",
            style = TextStyle(color = TextMuted, fontSize = 11.sp),
        )
    }

    DarkCard {
        Text(
            text = "کارت مقصد",
            style = TextStyle(color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
        )
        ui.cardNumber?.takeIf { it.isNotBlank() }?.let { card ->
            Text(
                text = "شمارهٔ کارت",
                style = TextStyle(color = TextMuted, fontSize = 11.sp),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = fa(card),
                    style = TextStyle(color = TextMain, fontSize = 20.sp, fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .background(SelectedBg, RoundedCornerShape(12.dp))
                        .border(1.dp, Lime, RoundedCornerShape(12.dp))
                        .clickable {
                            platform.copyToClipboard(card.filter { it in '0'..'9' })
                            platform.toast("شمارهٔ کارت کپی شد")
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "کپی",
                        style = TextStyle(color = Lime, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
        Text(
            text = "مبلغ را کارت به کارت کنید و تصویر رسید را همین‌جا ثبت کنید.",
            style = TextStyle(color = TextMuted, fontSize = 11.sp),
        )
    }

    DashedPicker(
        label = if (ui.topUpReceiptName == null) "انتخاب تصویر رسید" else "تغییر تصویر رسید",
        hint = ui.topUpReceiptName ?: "عکس رسید انتقال بانکی",
        onClick = onPick,
    )
    if (ui.topUpReceiptName != null) {
        Text(
            text = "حذف تصویر",
            style = TextStyle(color = Danger, fontSize = 11.sp),
            modifier = Modifier.clickable { onClearPick() },
        )
    }

    if (ui.uploading) {
        UploadProgressCard()
    }

    LimeButton(
        text = if (ui.uploading) "در حال آپلود تصویر…" else "ثبت درخواست شارژ  ➤",
        enabled = !ui.busy && amount.isNotBlank() && ui.topUpReceiptName != null,
        onClick = { onSubmit(amount, true) },
    )
    Text(
        text = "تا پایان آپلود، دکمهٔ ثبت غیرفعال است. موجودی شما فقط بعد از تأیید کارشناسان افزایش می‌یابد.",
        style = TextStyle(color = TextMuted, fontSize = 11.sp),
    )
}

@Composable
private fun AmountInput(value: String, onChange: (String) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(FieldBg, RoundedCornerShape(16.dp))
            .border(1.dp, FieldBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BasicTextField(
                value = TextFieldValue(value, TextRange(value.length)),
                onValueChange = { input -> onChange(input.text) },
                singleLine = true,
                textStyle = TextStyle(
                    color = TextMain,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                ),
                cursorBrush = SolidColor(Lime),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.Center) {
                        inner()
                        if (value.isEmpty()) {
                            Text(
                                text = "مبلغ دلخواه",
                                style = TextStyle(color = TextMuted, fontSize = 20.sp),
                            )
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun UploadProgressCard() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardBgSoft, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CircularProgressIndicator(color = Lime, modifier = Modifier.size(18.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "تصویر رسید در حال آپلود است",
                style = TextStyle(color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            )
            Text(
                text = "صفحه را نبندید؛ چند ثانیه طول می‌کشد",
                style = TextStyle(color = TextMuted, fontSize = 11.sp),
            )
        }
    }
}

@Composable
private fun TopUpDoneBlock(ui: AccountUi, onWallet: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 30.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier.size(96.dp).background(Good, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text("✓", style = TextStyle(color = Color.White, fontSize = 46.sp, fontWeight = FontWeight.Bold))
        }
        Text(
            text = "رسید با موفقیت ثبت شد",
            style = TextStyle(color = TextMain, fontSize = 22.sp, fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center,
        )
        Text(
            text = "درخواست شارژ شما ثبت شد و در انتظار تأیید کارشناسان است.",
            style = TextStyle(color = TextMuted, fontSize = 13.sp),
            textAlign = TextAlign.Center,
        )
        DarkCard {
            Text(
                text = "بعد از تأیید کارشناسان، مبلغ به کیف پول شما اضافه می‌شود.",
                style = TextStyle(color = TextMain, fontSize = 13.sp),
            )
            Text(
                text = "وضعیت درخواست را در همین صفحه، بخش «درخواست‌های شارژ» می‌بینید.",
                style = TextStyle(color = TextMuted, fontSize = 11.sp),
            )
            if (ui.topUpRef.isNotBlank()) {
                InfoRow("شناسهٔ درخواست", fa(ui.topUpRef.take(8)))
            }
        }
        LimeButton(text = "بازگشت به کیف پول  ⌂", enabled = true, onClick = onWallet)
    }
}

@Composable
private fun ReceiptErrorBlock(ui: AccountUi, onPickAgain: () -> Unit, onBack: () -> Unit) {
    ScreenHeader(title = "خطای رسید", onBack = onBack)

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier.size(84.dp).background(DangerSoft, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text("!", style = TextStyle(color = Danger, fontSize = 44.sp, fontWeight = FontWeight.Bold))
        }
        Text(
            text = "تصویر رسید ثبت نشد",
            style = TextStyle(color = TextMain, fontSize = 21.sp, fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center,
        )
        Text(
            text = "مشکل از فایل رسید ارسالی است، نه از پرداخت شما.",
            style = TextStyle(color = TextMuted, fontSize = 13.sp),
            textAlign = TextAlign.Center,
        )
        MessageCard(
            text = ui.receiptError ?: "این فایل رسید پذیرفته نشد",
            accent = Danger,
        )
        DarkCard {
            Text(
                text = "فرمت‌های مجاز",
                style = TextStyle(color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.Bold),
            )
            Text(
                text = "JPG، PNG، WEBP و HEIC — حداکثر ۸ مگابایت",
                style = TextStyle(color = TextMuted, fontSize = 12.sp),
            )
            Text(
                text = "فایل PDF، ویدیو یا عکس ناقص پذیرفته نمی‌شود. یک عکس واضح از رسید بگیرید.",
                style = TextStyle(color = TextMuted, fontSize = 11.sp),
            )
        }
        LimeButton(text = "انتخاب تصویر دیگر", enabled = !ui.busy, onClick = onPickAgain)
        Text(
            text = "بازگشت",
            style = TextStyle(color = TextMuted, fontSize = 12.sp),
            modifier = Modifier.fillMaxWidth().clickable { onBack() }.padding(vertical = 6.dp),
            textAlign = TextAlign.Center,
        )
    }
}

/* ---------------------------------------------------------------- orders --- */

@Composable
private fun OrdersBlock(
    ui: AccountUi,
    onPay: (String) -> Unit,
    onRenew: () -> Unit,
    onRefresh: () -> Unit,
    onBack: (() -> Unit)? = null,
) {
    ScreenHeader(title = "سفارش‌های من", onBack = onBack)

    if (ui.busy) LoadingBlock()

    if (!ui.busy && ui.orders.isEmpty()) {
        DarkCard {
            Text(
                text = "هنوز سفارشی ثبت نکرده‌اید",
                style = TextStyle(color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.Bold),
            )
            Text(
                text = "از صفحهٔ «حساب من» می‌توانید بستهٔ جدید بخرید یا اشتراک را تمدید کنید. سفارش‌های اکانت اپل در این بخش نمایش داده نمی‌شوند.",
                style = TextStyle(color = TextMuted, fontSize = 12.sp),
            )
        }
    }

    ui.orders.forEach { order -> OrderCard(order = order, busy = ui.busy, onPay = onPay, onRenew = onRenew) }

    Text(
        text = "این بخش فقط اکانت‌های اینترنت پرسرعت را نشان می‌دهد. سفارش‌های اکانت اپل نمایش داده نمی‌شوند.",
        style = TextStyle(color = TextMuted, fontSize = 11.sp),
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        textAlign = TextAlign.Center,
    )

    Text(
        text = "به‌روزرسانی",
        style = TextStyle(color = TextMuted, fontSize = 12.sp),
        modifier = Modifier.fillMaxWidth().clickable { onRefresh() }.padding(vertical = 6.dp),
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun OrderCard(
    order: PanelOrderRow,
    busy: Boolean,
    onPay: (String) -> Unit,
    onRenew: () -> Unit,
) {
    DarkCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = order.statusLabel.ifBlank { order.status },
                style = TextStyle(color = statusColor(order.status), fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
            )
            Text(
                text = "سفارش ${fa(order.no.ifBlank { order.id.take(8) })}",
                style = TextStyle(color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.Bold),
            )
        }
        InfoRow("مبلغ", "${fa(grouped(order.totalIrial / 10))} تومان")
        InfoRow("تاریخ", fa(order.createdAt.take(10)))
        if (order.status == "pending_payment") {
            LimeButton(text = "پرداخت از کیف پول", enabled = !busy, onClick = { onPay(order.id) })
        }
        if (order.renewable) {
            PurpleButton(text = "تمدید با کیف پول", enabled = !busy, onClick = onRenew)
        }
    }
}

/* ------------------------------------------------------------- notices ----- */

@Composable
private fun NoticesLink(unread: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (unread > 0) "$unread تازه" else "",
            style = TextStyle(color = Lime, fontSize = 11.sp, fontWeight = FontWeight.Bold),
        )
        Text(
            text = "اعلان‌ها  🔔",
            style = TextStyle(color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
        )
    }
}

@Composable
private fun NoticesBlock(
    ui: AccountUi,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    onWallet: () -> Unit,
) {
    val platform = LocalPlatform.current
    ScreenHeader(title = "اعلان‌ها", onBack = onBack)

    if (ui.busy) LoadingBlock()

    if (!ui.busy && ui.notices.isEmpty()) {
        DarkCard {
            Text(
                text = "اعلان تازه‌ای ندارید",
                style = TextStyle(color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.Bold),
            )
            Text(
                text = "خبرهای شارژ کیف پول، خرید، تمدید و فعال شدن اکانت اینجا نمایش داده می‌شوند.",
                style = TextStyle(color = TextMuted, fontSize = 12.sp),
            )
        }
    }

    ui.notices.forEach { notice ->
        val target = absolutePanelUrl(AppInfo.accountUrl, notice.link)
        val imageUrl = absolutePanelImageUrl(AppInfo.accountUrl, notice.image)
        val walletPromo = isWalletNotice(notice)
        DarkCard(
            modifier = when {
                walletPromo -> Modifier.clickable { onWallet() }
                target != null -> Modifier.clickable { platform.openUri(target) }
                else -> Modifier
            },
        ) {
            if (imageUrl != null) {
                val context = LocalPlatformContext.current
                AsyncImage(
                    model = ImageRequest.Builder(context).data(imageUrl).build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )
            }
            Text(
                text = notice.title,
                style = TextStyle(color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.Bold),
            )
            notice.body.takeIf { it.isNotBlank() }?.let {
                Text(text = it, style = TextStyle(color = TextMuted, fontSize = 12.sp))
            }
            NoticeCountdownChip(
                notice = notice,
                textColor = Lime,
                background = LimeSoftBg,
            )
            if (walletPromo) {
                LimeButton(text = "شارژ کیف پول  ←", enabled = true, onClick = onWallet)
            } else if (target != null) {
                Text(
                    text = "مشاهده  ←",
                    style = TextStyle(color = Lime, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                )
            }
            Text(
                text = fa(notice.createdAt.take(10)),
                style = TextStyle(color = TextMuted, fontSize = 10.sp),
            )
        }
    }

    Text(
        text = "به‌روزرسانی",
        style = TextStyle(color = TextMuted, fontSize = 12.sp),
        modifier = Modifier.fillMaxWidth().clickable { onRefresh() }.padding(vertical = 6.dp),
        textAlign = TextAlign.Center,
    )
}

/* ------------------------------------------------------------- tab pages -- */

/*
 * The wallet and orders tabs use the same panel session as the account tab,
 * so the customer never leaves the app for a top-up, a payment or a renewal.
 */

@Composable
private fun TabFrame(innerPadding: PaddingValues, content: @Composable ColumnScope.() -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Brush.verticalGradient(listOf(BgTop, BgBottom))),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                content()
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun SignInCard(text: String, onOpenAccount: () -> Unit) {
    DarkCard {
        Text(
            text = "برای دیدن این بخش وارد حساب شوید",
            style = TextStyle(color = TextMain, fontSize = 16.sp, fontWeight = FontWeight.Bold),
        )
        Text(text = text, style = TextStyle(color = TextMuted, fontSize = 12.sp))
        LimeButton(text = "ورود / ثبت‌نام  ←", enabled = true, onClick = onOpenAccount)
    }
}

@Composable
fun WalletTabScreen(
    baseUrl: String,
    repository: ConfigRepository,
    innerPadding: PaddingValues,
    onOpenAccount: () -> Unit,
) {
    val platform = LocalPlatform.current
    val controller = rememberAccountController(repository, baseUrl, platform)
    val ui by controller.state.collectAsState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(controller) { controller.refresh() }
    LaunchedEffect(controller, ui.stage) {
        if (ui.stage == AccountStage.Account) controller.openWallet()
    }

    TabFrame(innerPadding) {
        ui.error?.let { MessageCard(text = it, accent = Danger) }
        ui.notice?.let { MessageCard(text = it, accent = Lime) }

        when (ui.stage) {
            AccountStage.Login -> SignInCard(
                text = "موجودی و شارژ کارت‌به‌کارت فقط بعد از ورود نمایش داده می‌شود.",
                onOpenAccount = onOpenAccount,
            )

            AccountStage.Wallet -> WalletBlock(
                ui = ui,
                onTopUp = controller::openTopUp,
                onUsage = controller::openUsage,
                onOrders = {},
                showOrders = false,
                onRefresh = controller::openWallet,
            )

            AccountStage.Usage -> UsageBlock(
                ui = ui,
                onPick = controller::pickUsagePlan,
                onBuy = controller::buyUsagePackage,
                onRefresh = controller::openUsage,
                onBack = { controller.openWallet() },
            )

            AccountStage.TopUp -> TopUpBlock(
                ui = ui,
                onPick = {
                    scope.launch {
                        val picked = platform.pickFileBytes()
                        if (picked != null) controller.pickTopUpReceipt(picked.name, picked.bytes)
                    }
                },
                onClearPick = controller::clearTopUpReceipt,
                onSubmit = controller::submitTopUp,
                onBack = controller::backToWallet,
            )

            AccountStage.TopUpDone -> TopUpDoneBlock(
                ui = ui,
                onWallet = controller::backToWallet,
            )

            AccountStage.ReceiptError -> ReceiptErrorBlock(
                ui = ui,
                onPickAgain = controller::dismissReceiptError,
                onBack = controller::dismissReceiptError,
            )

            else -> LoadingBlock()
        }
    }
}

@Composable
fun OrdersTabScreen(
    baseUrl: String,
    repository: ConfigRepository,
    innerPadding: PaddingValues,
    onOpenAccount: () -> Unit,
) {
    val platform = LocalPlatform.current
    val controller = rememberAccountController(repository, baseUrl, platform)
    val ui by controller.state.collectAsState()

    LaunchedEffect(controller) { controller.refresh() }
    LaunchedEffect(controller, ui.stage) {
        if (ui.stage == AccountStage.Account) controller.openOrders()
    }

    TabFrame(innerPadding) {
        ui.error?.let { MessageCard(text = it, accent = Danger) }
        ui.notice?.let { MessageCard(text = it, accent = Lime) }

        when (ui.stage) {
            AccountStage.Login -> SignInCard(
                text = "سفارش‌ها و تمدید اشتراک فقط بعد از ورود نمایش داده می‌شود.",
                onOpenAccount = onOpenAccount,
            )

            AccountStage.Orders -> OrdersBlock(
                ui = ui,
                onPay = controller::payOrderFromWallet,
                onRenew = controller::renewWithWallet,
                onRefresh = controller::openOrders,
            )

            else -> LoadingBlock()
        }
    }
}

private fun statusColor(status: String): Color = when (status) {
    "delivered", "completed", "paid" -> Good
    "canceled", "failed", "refunded" -> Danger
    "pending_payment" -> Pending
    else -> PurpleSoft
}

private fun txLabel(type: String): String = when (type) {
    "topup" -> "شارژ کیف پول"
    "purchase" -> "خرید"
    "refund" -> "برگشت وجه"
    "adjust" -> "اصلاح موجودی"
    "gift" -> "هدیه"
    "payout" -> "برداشت"
    else -> type
}

private fun digitsOf(value: String): String = buildString {
    value.forEach { c ->
        when (c) {
            in '۰'..'۹' -> append('0' + (c - '۰'))
            in '٠'..'٩' -> append('0' + (c - '٠'))
            in '0'..'9' -> append(c)
        }
    }
}

private fun fa(value: String): String = buildString {
    value.forEach { c ->
        append(if (c in '0'..'9') '۰' + (c - '0') else c)
    }
}

private fun num(value: Double): String {
    val rounded = kotlin.math.round(value * 10.0) / 10.0
    return if (rounded % 1.0 == 0.0) rounded.toInt().toString() else rounded.toString()
}

private fun grouped(value: Long): String {
    val digits = value.toString()
    val out = StringBuilder()
    digits.reversed().forEachIndexed { index, c ->
        if (index > 0 && index % 3 == 0) out.append('٬')
        out.append(c)
    }
    return out.reverse().toString()
}
