package com.datashare.smsrelay_2

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Process-wide singleton log. WorkManager runs in the same process as the UI,
 * so a plain object with StateFlow is all we need — no database, no IPC.
 */
object ActivityLog {

    private val _events = MutableStateFlow<List<String>>(emptyList())
    val events: StateFlow<List<String>> = _events.asStateFlow()

    fun add(event: String) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        _events.update { current ->
            (listOf("$time · $event") + current).take(50) // newest first, cap at 50
        }
    }
}
