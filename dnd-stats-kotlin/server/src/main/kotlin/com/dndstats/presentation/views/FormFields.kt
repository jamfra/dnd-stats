package com.dndstats.presentation.views

import kotlinx.html.*

internal fun FlowContent.errorList(errors: List<String>) {
    if (errors.isEmpty()) return
    div(classes = "errors") {
        attributes["role"] = "alert"
        errors.forEach { error -> p(classes = "error") { +error } }
    }
}

internal fun FlowContent.fieldLabel(key: String, label: String) = label {
    htmlFor = key
    +label
}

internal fun FlowContent.preview(key: String, text: String?, classes: String = "hint") {
    if (text == null) return
    p(classes = classes) {
        attributes["data-preview"] = key
        +text
    }
}

internal fun FlowContent.textField(key: String, label: String, current: String, maxChars: Int) = div(classes = "field") {
    fieldLabel(key, label)
    textInput(name = key) {
        id = key
        value = current
        maxLength = "$maxChars"
    }
}

internal fun FlowContent.numberField(
    key: String,
    label: String,
    current: String,
    range: IntRange,
    step: Int? = null,
    extra: DIV.() -> Unit = {},
) = div(classes = "field") {
    fieldLabel(key, label)
    numberInput(name = key) {
        id = key
        min = "${range.first}"
        max = "${range.last}"
        if (step != null) this.step = "$step"
        if (current.isNotEmpty()) value = current
    }
    extra()
}

internal fun FlowContent.selectField(
    key: String,
    label: String,
    options: List<String>,
    current: String,
    placeholder: String? = null,
    extra: DIV.() -> Unit = {},
) = div(classes = "field") {
    fieldLabel(key, label)
    selectInput(key, options, current, placeholder)
    extra()
}

internal fun FlowContent.selectInput(key: String, options: List<String>, current: String, placeholder: String? = null) = select {
    id = key
    name = key
    if (placeholder != null) {
        option {
            value = ""
            +placeholder
        }
    }
    options.forEach { option ->
        option {
            value = option
            selected = option.equals(current, ignoreCase = true)
            +option
        }
    }
}

internal fun FlowContent.segmentedField(key: String, label: String, options: List<Pair<String, String>>, current: String) =
    fieldSet(classes = "field") {
        legend { +label }
        div(classes = "segmented") {
            options.forEach { (value, text) ->
                val optionId = "$key-$value"
                radioInput(name = key) {
                    id = optionId
                    this.value = value
                    checked = value.equals(current, ignoreCase = true)
                }
                label {
                    htmlFor = optionId
                    +text
                }
            }
        }
    }
