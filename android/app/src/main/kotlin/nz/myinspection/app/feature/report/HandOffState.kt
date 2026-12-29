package nz.myinspection.app.feature.report

import androidx.compose.runtime.*

/** RED: runs each hand-off at once. */
class HandOffState {
    var isAgreed by mutableStateOf(false)
    var isBusy by mutableStateOf(false); private set
    var message by mutableStateOf<String?>(null); private set
    fun reset() {}
    suspend fun run(handOff: suspend () -> String?) { message = handOff() }
}

suspend fun <L : Any> handOffInFront(isInFront: () -> Boolean, onRefused: () -> Unit, link: suspend () -> L?, start: (L) -> Boolean): String? = handOff(link, start)
