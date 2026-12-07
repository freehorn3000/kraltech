package dev.cluvex.zedsecure.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.cluvex.zedsecure.data.account.PanelClient
import dev.cluvex.zedsecure.data.account.PanelSession
import dev.cluvex.zedsecure.data.config.ConfigRepository
import dev.cluvex.zedsecure.shared.resources.Res
import dev.cluvex.zedsecure.shared.resources.account_not_configured
import dev.cluvex.zedsecure.ui.platform.LocalPlatform
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun AccountScreen(
    baseUrl: String,
    innerPadding: PaddingValues,
    repository: ConfigRepository,
    autoUpdate: Boolean,
    onAutoUpdateChange: (Boolean) -> Unit,
    onActiveChanged: () -> Unit = {},
    onLinkImported: () -> Unit = {},
) {
    if (baseUrl.isBlank()) {
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(Res.string.account_not_configured),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(32.dp),
            )
        }
        return
    }

    val session = remember(repository) {
        PanelSession(
            get = { key -> repository.getExtra(key) },
            put = { key, value -> repository.putExtra(key, value) },
        )
    }
    val client = remember(baseUrl, session) { PanelClient(baseUrl, session) }
    val controller = remember(repository, client) { AccountController(repository, client, session) }
    val ui by controller.state.collectAsState()
    val platform = LocalPlatform.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(controller) { controller.refresh() }

    // صفحهٔ اکانت هر ۶۰ ثانیه خودکار به‌روزرسانی می‌شود.
    LaunchedEffect(controller, ui.stage) {
        if (ui.stage == AccountStage.Account) {
            while (true) {
                kotlinx.coroutines.delay(60_000)
                controller.refresh()
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AccountHeader(
                signedIn = ui.stage != AccountStage.Login,
                name = ui.name,
                busy = ui.busy,
                onRefresh = controller::refresh,
                onLogout = controller::logout,
            )

            ui.error?.let { MessageCard(text = it, accent = MaterialTheme.colorScheme.error) }
            ui.notice?.let { MessageCard(text = it, accent = MaterialTheme.colorScheme.primary) }

            when (ui.stage) {
                AccountStage.Loading -> LoadingBlock()

                AccountStage.Login -> LoginBlock(
                    phone = ui.phone,
                    busy = ui.busy,
                    onLogin = controller::login,
                )

                AccountStage.Account -> AccountBlock(
                    ui = ui,
                    autoUpdate = autoUpdate,
                    onAutoUpdateChange = onAutoUpdateChange,
                    onRefresh = controller::refresh,
                    onOrder = controller::openOrder,
                    onConnect = onActiveChanged,
                    onChargeWallet = { platform.openUri(dev.cluvex.zedsecure.platform.AppInfo.accountUrl) },
                )

                AccountStage.Order -> OrderBlock(
                    ui = ui,
                    onPick = controller::pick,
                    onSubmit = controller::submitOrder,
                    onCancel = controller::closeOrder,
                )

                AccountStage.Pending -> PendingBlock(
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
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun AccountHeader(
    signedIn: Boolean,
    name: String,
    busy: Boolean,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        if (signedIn) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onLogout,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) { Text("خروج") }
                OutlinedButton(onClick = onRefresh) { Text("به‌روزرسانی") }
            }
        }
        Text(
            text = if (signedIn) "سلام ${name.ifBlank { "کاربر" }}" else "حساب من",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
    }
    if (busy) {
        Box(Modifier.fillMaxWidth()) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp).align(Alignment.CenterEnd))
        }
    }
}

@Composable
private fun LoadingBlock() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun LoginBlock(
    phone: String,
    busy: Boolean,
    onLogin: (String, String) -> Unit,
) {
    var phoneText by rememberSaveable(phone) { mutableStateOf(phone) }
    var password by rememberSaveable { mutableStateOf("") }

    Card {
        Text(
            text = "ورود به حساب",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Start,
        )
        Text(
            text = "با همان شماره و رمزی که در سایت آی‌لاین ثبت‌نام کرده‌اید وارد شوید.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Start,
        )
        OutlinedTextField(
            value = phoneText,
            onValueChange = { phoneText = it },
            label = { Text("شماره تلفن") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("رمز عبور") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = { onLogin(phoneText, password) },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("ورود") }
        Text(
            text = "رمز روی گوشی ذخیره نمی‌شود؛ فقط نشست ورود نگه داشته می‌شود.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Start,
        )
    }
}

@Composable
private fun AccountBlock(
    ui: AccountUi,
    autoUpdate: Boolean,
    onAutoUpdateChange: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onOrder: () -> Unit,
    onConnect: () -> Unit,
    onChargeWallet: () -> Unit = {},
) {
    val account = ui.account
    if (account == null) {
        Card {
            Text(
                text = "وضعیت اکانت از پنل خوانده نشد",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "اتصال به پنل را بررسی کنید و دوباره به‌روزرسانی بزنید.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onRefresh, modifier = Modifier.fillMaxWidth()) {
                Text("به‌روزرسانی")
            }
        }
        return
    }

    if (!account.active) {
        Card {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "غیرفعال",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                Text(
                    text = fa(ui.phone),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "اکانتی روی این شماره فعال نیست",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = if (account.ended) {
                    "حجم یا زمان اکانت قبلی تمام شده است. با ثبت سفارش جدید، بعد از تأیید مدیر اکانت تازه ساخته و لینکش خودکار در برنامه ثبت می‌شود."
                } else {
                    "سفارش جدید ثبت کنید؛ بعد از تأیید مدیر، لینک اتصال خودکار در برنامه ثبت می‌شود."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onOrder, modifier = Modifier.fillMaxWidth()) {
                Text("سفارش اکانت جدید")
            }
            OutlinedButton(onClick = onRefresh, modifier = Modifier.fillMaxWidth()) {
                Text("بازخوانی وضعیت")
            }
        }
        DailyUpdateCard(autoUpdate, onAutoUpdateChange)
        return
    }

    val totalGb = account.volumeGb
    val usedGb = account.usedGb
    val percent = account.usedPct.coerceIn(0.0, 100.0)

    Card {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "اکانت پرسرعت",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = if (account.ended) "منقضی" else "فعال",
                style = MaterialTheme.typography.labelMedium,
                color = if (account.ended) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
        }
        Text(
            text = "${fa(num(totalGb))} گیگابایت، ${fa(account.daysLeft.toString())} روز",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .background(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(4.dp),
                ),
            contentAlignment = Alignment.CenterEnd,
        ) {
            val fill = (percent / 100.0).coerceIn(0.0, 1.0).toFloat()
            if (fill > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fill)
                        .height(8.dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp)),
                )
            }
        }
        KeyValue("مصرف‌شده", "${fa(num(usedGb))} از ${fa(num(totalGb))} گیگابایت")
        KeyValue("زمان باقی‌مانده", "${fa(account.daysLeft.toString())} روز و ${fa(account.hoursLeft.toString())} ساعت")
    }

    val link = ui.subscription?.takeIf { it.has && it.link.isNotBlank() }
    Card {
        if (link != null) {
            Text(
                text = "لینک اشتراک در برنامه ثبت شد",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "گروه «انتخاب خودکار» این اکانت فعال است؛ برنامه خودش سرور سالم را انتخاب می‌کند.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                text = "لینک اتصال هنوز از پنل خوانده نشده",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "اگر اکانت تازه ایجاد شده، چند دقیقه بعد از تأیید مدیر خودکار ثبت می‌شود.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    val accountEndedOrExhausted = account.ended || account.usedGb >= account.volumeGb || account.daysLeft <= 0
    if (accountEndedOrExhausted) {
        Button(onClick = onOrder, modifier = Modifier.fillMaxWidth()) {
            Text(if (account.ended) "تمدید اکانت (دورهٔ جدید)" else "تمدید حجم / زمان")
        }
    }

    Card {
        Text(
            text = "کیف پول — طرح مصرفی",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        val balance = ui.walletBalanceIrial
        KeyValue(
            "موجودی",
            if (balance != null) "${fa(grouped(balance))} تومان" else "—",
        )
        Text(
            text = "در این طرح هر چه مصرف کنید، از کیف پول کم می‌شود. شارژ کیف پول از پنل سایت انجام می‌شود.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onClick = onChargeWallet, modifier = Modifier.fillMaxWidth()) {
            Text("شارژ کیف پول")
        }
    }
}

@Composable
private fun DailyUpdateCard(autoUpdate: Boolean, onAutoUpdateChange: (Boolean) -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Switch(checked = autoUpdate, onCheckedChange = onAutoUpdateChange)
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text(
                    text = "به‌روزرسانی روزانه لینک",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "هر ۲۴ ساعت یک‌بار لینک اشتراک تازه می‌شود",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                )
            }
        }
    }
}

@Composable
private fun OrderBlock(
    ui: AccountUi,
    onPick: (Int?, Int?) -> Unit,
    onSubmit: () -> Unit,
    onCancel: () -> Unit,
) {
    val catalog = ui.catalog
    Card {
        Text(
            text = "سفارش اکانت جدید",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "حجم و مدت دلخواه را انتخاب کنید. سفارش همین‌جا ثبت می‌شود و در پنل هم دیده می‌شود.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text("حجم", style = MaterialTheme.typography.labelMedium)
        ChoiceRow(
            options = catalog.volumes.ifEmpty { listOf(30, 50, 100) },
            selected = ui.volumeGb,
            label = { "${fa(it.toString())} گیگ" },
            onPick = { onPick(it, null) },
        )

        Text("مدت", style = MaterialTheme.typography.labelMedium)
        ChoiceRow(
            options = catalog.durations.ifEmpty { listOf(30, 60, 90) },
            selected = ui.days,
            label = { "${fa(it.toString())} روز" },
            onPick = { onPick(null, it) },
        )

        val price = ui.volumeGb?.let { gb -> ui.days?.let { d -> catalog.priceIrial(gb, d) } }
        if (price != null) {
            KeyValue("مبلغ قابل پرداخت", "${fa(grouped(price))} تومان")
        } else {
            Text(
                text = "قیمت از کاتالوگ سایت خوانده می‌شود.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Text(
            text = "بعد از ثبت سفارش، پرداخت (کارت به کارت + رسید) و تأیید مدیر در پنل انجام می‌شود؛ لینک اتصال پس از تأیید خودکار در برنامه ثبت می‌شود.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Button(
            onClick = onSubmit,
            enabled = !ui.busy && ui.volumeGb != null && ui.days != null,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("ثبت سفارش") }
        TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text("لغو") }
    }
}

@Composable
private fun PendingBlock(
    ui: AccountUi,
    onPick: () -> Unit,
    onClearPick: () -> Unit,
    onPay: (String) -> Unit,
    onCheck: () -> Unit,
    onBack: () -> Unit,
) {
    var refCode by rememberSaveable { mutableStateOf("") }

    Card {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (ui.paid) "در انتظار تأیید" else "در انتظار پرداخت",
                style = MaterialTheme.typography.labelMedium,
                color = if (ui.paid) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
            )
            if (ui.orderId.isNotBlank()) {
                Text(
                    text = "شمارهٔ سفارش: ${fa(ui.orderId)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            text = if (ui.paid) "رسید شما ثبت شد" else "پرداخت سفارش",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )

        ui.amountIrial?.let {
            KeyValue("مبلغ قابل پرداخت", "${fa(grouped(it))} تومان")
        }
        ui.cardNumber?.takeIf { it.isNotBlank() }?.let {
            KeyValue("شمارهٔ کارت", fa(it))
        }
        Text(
            text = if (ui.paid) {
                "بعد از تأیید مدیر، اکانت ساخته می‌شود و لینک اتصالش خودکار در برنامه ثبت می‌شود."
            } else {
                "مبلغ را کارت به کارت کنید و سپس تصویر رسید و کد پیگیری را همین‌جا ثبت کنید؛ دیگر نیازی به رفتن به سایت نیست."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (!ui.paid) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant),
            )
            OutlinedButton(onClick = onPick, enabled = !ui.busy, modifier = Modifier.fillMaxWidth()) {
                Text(if (ui.receiptName == null) "انتخاب تصویر رسید از گوشی" else "تغییر تصویر رسید")
            }
            ui.receiptName?.let { name ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onClearPick) { Text("حذف") }
                    Text(
                        text = "$name · ${fa(kb(ui.receiptBytes?.size ?: 0))} کیلوبایت",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            OutlinedTextField(
                value = refCode,
                onValueChange = { refCode = it },
                label = { Text("کد پیگیری / ۴ رقم آخر کارت") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { onPay(refCode) },
                enabled = !ui.busy && ui.receiptName != null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("ارسال رسید برای تأیید") }
        }

        Button(
            onClick = onCheck,
            enabled = !ui.busy,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("بررسی وضعیت تأیید") }
        TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("بازگشت به حساب من")
        }
    }
}

private fun kb(bytes: Int): String = (bytes / 1024).toString()

@Composable
private fun ChoiceRow(
    options: List<Int>,
    selected: Int?,
    label: (Int) -> String,
    onPick: (Int) -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        maxItemsInEachRow = 3,
    ) {
        options.forEach { option ->
            if (option == selected) {
                Button(onClick = { onPick(option) }, modifier = Modifier.weight(1f)) {
                    Text(label(option), style = MaterialTheme.typography.labelLarge)
                }
            } else {
                OutlinedButton(onClick = { onPick(option) }, modifier = Modifier.weight(1f)) {
                    Text(label(option), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun KeyValue(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MessageCard(text: String, accent: androidx.compose.ui.graphics.Color) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = accent,
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            textAlign = TextAlign.Start,
        )
    }
}

@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) { content() }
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
