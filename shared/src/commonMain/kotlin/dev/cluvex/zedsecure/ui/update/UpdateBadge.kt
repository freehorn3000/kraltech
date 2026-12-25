package dev.cluvex.zedsecure.ui.update

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.cluvex.zedsecure.data.update.UpdateInfo
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.collect

/**
 * Holds the newest release found by the background check. The home screen shows
 * the update icon only while a newer release exists. A tap on the icon asks for
 * the update dialog, which [UpdateBadgeHost] shows.
 */
object UpdateBadgeState {
    var available: UpdateInfo? by mutableStateOf(null)
        private set

    private val _openRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val openRequests: SharedFlow<Unit> = _openRequests

    fun publish(info: UpdateInfo?) {
        available = info
    }

    fun requestOpen() {
        _openRequests.tryEmit(Unit)
    }
}

@Composable
fun UpdateBadgeHost() {
    var shown by remember { mutableStateOf<UpdateInfo?>(null) }
    LaunchedEffect(Unit) {
        UpdateBadgeState.openRequests.collect {
            UpdateBadgeState.available?.let { shown = it }
        }
    }
    shown?.let { info ->
        UpdateDialog(info = info, onDismiss = { shown = null })
    }
}
