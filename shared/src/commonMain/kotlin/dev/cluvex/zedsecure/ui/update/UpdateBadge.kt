package dev.cluvex.zedsecure.ui.update

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect

/**
 * Holds the newest release found by the background check. The home screen shows
 * the update icon only while a newer release exists. A tap on the icon asks for
 * the update dialog, which [UpdateBadgeHost] shows.
 */
object UpdateBadgeState {
    private val _available = MutableStateFlow<UpdateInfo?>(null)
    val available: StateFlow<UpdateInfo?> = _available

    private val _openRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val openRequests: SharedFlow<Unit> = _openRequests

    fun publish(info: UpdateInfo?) {
        _available.value = info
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
            UpdateBadgeState.available.value?.let { shown = it }
        }
    }
    shown?.let { info ->
        UpdateDialog(info = info, onDismiss = { shown = null })
    }
}
