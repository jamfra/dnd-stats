package com.dndstats.android.ui

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class Submission(val isSubmitting: Boolean, val saved: Boolean, val validationErrors: List<String>)

class FormController<S>(
    private val state: MutableStateFlow<S>,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
    private val withSubmission: S.(Submission) -> S,
) {
    private var previewJob: Job? = null

    fun <T> load(fetch: () -> T?, apply: S.(T?) -> S, then: (T?) -> Unit = {}) {
        scope.launch {
            val value = runCatching { withContext(ioDispatcher) { fetch() } }.getOrNull()
            state.update { it.apply(value) }
            then(value)
        }
    }

    fun <P> preview(compute: (S) -> P?, apply: S.(P?) -> S) {
        previewJob?.cancel()
        previewJob = scope.launch {
            val current = state.value
            val result = runCatching { withContext(ioDispatcher) { compute(current) } }.getOrNull()
            state.update { it.apply(result) }
        }
    }

    fun submit(action: () -> List<String>) {
        scope.launch {
            val started = Submission(isSubmitting = true, saved = false, validationErrors = emptyList())
            state.update { it.withSubmission(started) }
            val errors = runCatching { withContext(ioDispatcher) { action() } }.getOrElse { listOf(UNEXPECTED_ERROR) }
            val done = Submission(isSubmitting = false, saved = errors.isEmpty(), validationErrors = errors)
            state.update { it.withSubmission(done) }
        }
    }
}
