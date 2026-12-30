package com.app.compras.feature

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Runs a write that outlives the screen and reports on the main thread whether it was saved. */
internal fun ViewModel.write(result: (Boolean) -> Unit,action: suspend () -> Unit) {
    viewModelScope.launch {
        val saved = try { action(); true }
        catch (error: CancellationException) { throw error }
        catch (_: Exception) { false }
        result(saved)
    }
}
