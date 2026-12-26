package dev.cluvex.zedsecure.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.cluvex.zedsecure.data.account.PanelNotice
import dev.cluvex.zedsecure.platform.currentTimeMillis
import dev.cluvex.zedsecure.platform.localOffsetMillis
import dev.cluvex.zedsecure.shared.resources.Res
import dev.cluvex.zedsecure.shared.resources.notice_time_left
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/**
 * Client-side countdown for promo notices. The panel does not send an expiry
 * time, so the end is taken from an optional expiry field, or from text like
 * «تا ۲۳ ساعت و ۵۰ دقیقه اعتبار دارد» / «تا ۱ روز اعتبار دارد» counted from
 * the publish time.
 */
internal fun noticeEndsAt(notice: PanelNotice): Long? {
    parsePanelDate(notice.expiresAt)?.let { return it }
    val text = normalizeDigits(notice.title + " " + notice.body)
    val duration = durationFromText(text) ?: return null
    val start = parsePanelDate(notice.createdAt) ?: return null
    return start + duration
}

internal fun isWalletNotice(notice: PanelNotice): Boolean {
    if (notice.link.contains("wallet", ignoreCase = true)) return true
    val text = normalizeDigits(notice.title + " " + notice.body)
    return Regex("""شارژ\s*(کن|کنی|کنید)""").containsMatchIn(text) && text.contains("تومان")
}

private fun durationFromText(text: String): Long? {
    val idx = text.indexOf("تا")
    if (idx < 0) return null
    val tail = text.substring(idx + 2).take(48)
    var total = 0L
    var found = false
    Regex("""(\d+)\s*(روز|ساعت|دقیقه)""").findAll(tail).forEach { match ->
        val n = match.groupValues[1].toLongOrNull() ?: return@forEach
        val unit = when (match.groupValues[2]) {
            "روز" -> 86_400_000L
            "ساعت" -> 3_600_000L
            else -> 60_000L
        }
        if (n in 1..3650) {
            total += n * unit
            found = true
        }
    }
    return if (found && total > 0L) total else null
}

internal fun formatNoticeRemaining(ms: Long): String {
    val mins = ((ms + 59_999L) / 60_000L).coerceAtLeast(1L)
    val days = mins / 1440L
    val hours = (mins % 1440L) / 60L
    val minutes = mins % 60L
    val parts = mutableListOf<String>()
    if (days > 0L) parts += faDigits("$days") + " روز"
    if (hours > 0L) parts += faDigits("$hours") + " ساعت"
    if (minutes > 0L && days == 0L) parts += faDigits("$minutes") + " دقیقه"
    return parts.joinToString(" و ")
}

@Composable
internal fun NoticeCountdownChip(
    notice: PanelNotice,
    textColor: Color,
    background: Color,
    modifier: Modifier = Modifier,
) {
    val ends = remember(notice.id, notice.expiresAt, notice.createdAt, notice.title, notice.body) {
        noticeEndsAt(notice)
    }
    if (ends == null) return
    var now by remember(ends) { mutableLongStateOf(currentTimeMillis()) }
    LaunchedEffect(ends) {
        while (now < ends) {
            delay(1_000)
            now = currentTimeMillis()
        }
    }
    val left = ends - now
    if (left <= 0L) return
    Text(
        text = "⏳ " + stringResource(Res.string.notice_time_left, formatNoticeRemaining(left)),
        color = textColor,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier
            .background(background, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

internal fun faDigits(value: String): String = buildString {
    value.forEach { c -> append(if (c in '0'..'9') '۰' + (c - '0') else c) }
}

private fun normalizeDigits(value: String): String = buildString {
    value.forEach { c ->
        append(
            when (c) {
                in '۰'..'۹' -> '0' + (c - '۰')
                in '٠'..'٩' -> '0' + (c - '٠')
                else -> c
            },
        )
    }
}

/** Parses the panel's date strings (Egyptian/ISO/epoch seconds or millis) to epoch millis. */
internal fun parsePanelDate(raw: String): Long? {
    val s = raw.trim()
    if (s.isEmpty()) return null
    s.toLongOrNull()?.let { return if (it > 100_000_000_000L) it else it * 1000L }
    val match = Regex(
        """^(\d{4})-(\d{2})-(\d{2})[T ](\d{2}):(\d{2})(?::(\d{2}))?(?:\.\d+)?\s*(Z|[+-]\d{2}:?\d{2})?$""",
    ).matchEntire(s) ?: return null
    val year = match.groupValues[1].toIntOrNull() ?: return null
    val month = match.groupValues[2].toIntOrNull() ?: return null
    val day = match.groupValues[3].toIntOrNull() ?: return null
    val hour = match.groupValues[4].toIntOrNull() ?: return null
    val minute = match.groupValues[5].toIntOrNull() ?: return null
    val second = match.groupValues[6].toIntOrNull() ?: 0
    val utc = daysFromCivil(year, month, day) * 86_400_000L +
        hour * 3_600_000L + minute * 60_000L + second * 1_000L
    val zone = match.groupValues[7]
    return when {
        zone.isEmpty() -> utc - localOffsetMillis(currentTimeMillis())
        zone.equals("Z", ignoreCase = true) -> utc
        else -> {
            val sign = if (zone.startsWith("-")) -1L else 1L
            val digits = zone.drop(1).replace(":", "")
            val offHours = digits.take(2).toLongOrNull() ?: 0L
            val offMinutes = digits.drop(2).take(2).toLongOrNull() ?: 0L
            utc - sign * (offHours * 3_600_000L + offMinutes * 60_000L)
        }
    }
}

private fun daysFromCivil(year0: Int, month: Int, day: Int): Long {
    val y = if (month <= 2) year0 - 1 else year0
    val era = (if (y >= 0) y else y - 399) / 400
    val yoe = y - era * 400
    val doy = (153 * (if (month > 2) month - 3 else month + 9) + 2) / 5 + day - 1
    val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
    return era * 146_097L + doe - 719_468L
}
