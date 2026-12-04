package com.dndstats.presentation.views

import kotlinx.html.*

internal fun FlowContent.errorList(errors: List<String>) {
    if (errors.isEmpty()) return
    div(classes = "errors") {
        errors.forEach { error -> p(classes = "error") { +error } }
    }
}

internal fun FlowContent.fieldLabel(key: String, label: String) = label {
    htmlFor = key
    +"$label: "
}

internal fun FlowContent.textField(key: String, label: String, current: String, maxChars: Int) = div {
    fieldLabel(key, label)
    textInput(name = key) {
        id = key
        value = current
        maxLength = "$maxChars"
    }
}

internal fun FlowContent.numberField(key: String, label: String, current: String, range: IntRange) = div {
    fieldLabel(key, label)
    numberInput(name = key) {
        id = key
        min = "${range.first}"
        max = "${range.last}"
        if (current.isNotEmpty()) value = current
    }
}

internal fun FlowContent.selectField(key: String, label: String, options: List<String>, current: String, placeholder: String? = null) =
    div {
        fieldLabel(key, label)
        selectInput(key, options, current, placeholder)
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
