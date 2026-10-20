package com.example.epeps_live.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

/**
 * The current date as a flow, shared by every screen so a new day is picked up everywhere at once.
 * The activity calls [refresh] whenever it comes to the foreground.
 */
object Today {
    private val state = MutableStateFlow(LocalDate.now())
    val flow: StateFlow<LocalDate> = state

    fun refresh() {
        state.value = LocalDate.now()
    }
}
