package org.bayoumebytes.ledgerflow.features.colors.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.core.network.isDefiniteRejection
import org.bayoumebytes.ledgerflow.core.network.newIdempotencyKey
import org.bayoumebytes.ledgerflow.core.network.serverMessage
import org.bayoumebytes.ledgerflow.features.colors.data.ColorRepository
import org.bayoumebytes.ledgerflow.features.colors.data.dto.*

class ColorsViewModel(private val colors: ColorRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(ColorsListState())
    val state = mutableState.asStateFlow()
    private var listJob: Job? = null
    private var writeJob: Job? = null
    private var initialized = false
    private var key = newIdempotencyKey()
    private var lastSubmission: Any? = null

    fun ensureLoaded() { if (!initialized) load(1) }
    fun search(query: String) {
        if (query == state.value.query) return
        mutableState.update { it.copy(query = query) }
        load(1, debounce = true)
    }
    fun showArchived(include: Boolean) {
        if (include == state.value.includeArchived) return
        mutableState.update { it.copy(includeArchived = include) }
        load(1)
    }
    fun previous() { if (!state.value.loading && state.value.page > 1) load(state.value.page - 1) }
    fun next() {
        val current = state.value
        if (!current.loading && current.result?.pagination?.hasNextPage == true && current.page < 100_000) load(current.page + 1)
    }
    fun refresh() { load(state.value.page, keepRows = true) }

    fun closeForm() { mutableState.update { it.copy(formError = null, importResult = null) } }
    fun dismissNotice() { mutableState.update { it.copy(existing = null) } }

    fun create(code: String, name: String, hex: String, onDone: () -> Unit) {
        colorFormError(code, name, hex)?.let { error -> mutableState.update { it.copy(formError = error) }; return }
        val request = CreateColorRequest(code.trim(), name.trim(), hex.trim().ifEmpty { null })
        write(request, "Could not save color.") {
            val result = colors.createColor(request, key)
            mutableState.update { it.copy(existing = result.color.takeIf { !result.created }) }
            onDone()
        }
    }

    fun update(id: String, code: String, name: String, hex: String, onDone: () -> Unit) {
        colorFormError(code, name, hex)?.let { error -> mutableState.update { it.copy(formError = error) }; return }
        val request = UpdateColorRequest(code.trim(), name.trim(), hex.trim().ifEmpty { null })
        write(id to request, "Could not save color.") { colors.updateColor(id, request); onDone() }
    }

    fun archive(id: String, onDone: () -> Unit) = write(id, "Could not archive color.") { colors.archiveColor(id); onDone() }
    fun restore(id: String, onDone: () -> Unit) = write(id, "Could not restore color.") { colors.restoreColor(id); onDone() }

    fun import(text: String) {
        val parsed = parseColorImport(text)
        if (parsed == ColorImport.Invalid) {
            mutableState.update { it.copy(formError = "Paste JSON rows with code and name, or CSV with a code,name,hex header.") }
            return
        }
        write(parsed, "Could not import colors.") {
            val result = when (parsed) {
                is ColorImport.Rows -> colors.createColors(parsed.request, key)
                is ColorImport.Csv -> colors.importColors(parsed.request, key)
                ColorImport.Invalid -> return@write
            }
            mutableState.update { it.copy(importResult = result) }
        }
    }

    /** One write at a time. The key is kept only to retry the same submission after an uncertain answer. */
    private fun write(submission: Any, fallback: String, block: suspend () -> Unit) {
        if (state.value.saving) return
        if (submission != lastSubmission) { key = newIdempotencyKey(); lastSubmission = submission }
        mutableState.update { it.copy(saving = true, formError = null, existing = null, importResult = null) }
        writeJob = viewModelScope.launch {
            try {
                block()
                lastSubmission = null
                mutableState.update { it.copy(saving = false) }
                load(state.value.page, keepRows = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e.isDefiniteRejection()) lastSubmission = null
                mutableState.update { it.copy(saving = false, formError = e.serverMessage(fallback)) }
            }
        }
    }

    private fun load(page: Int, keepRows: Boolean = false, debounce: Boolean = false) {
        initialized = true
        listJob?.cancel()
        mutableState.update { it.copy(page = page, loading = true, result = it.result.takeIf { keepRows || debounce }, error = null) }
        listJob = viewModelScope.launch {
            if (debounce) delay(300)
            val query = state.value
            try {
                val result = colors.getColors(query.query, page, includeArchived = query.includeArchived)
                ensureActive()
                mutableState.update { it.copy(loading = false, result = result) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                mutableState.update { it.copy(loading = false, error = e.serverMessage("Could not load colors.")) }
            }
        }
    }

    fun clear() {
        listJob?.cancel(); writeJob?.cancel()
        initialized = false
        lastSubmission = null
        mutableState.value = ColorsListState()
    }
}
