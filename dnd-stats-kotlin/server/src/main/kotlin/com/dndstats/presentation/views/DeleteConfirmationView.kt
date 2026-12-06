package com.dndstats.presentation.views

import kotlinx.html.*
import kotlin.uuid.Uuid

fun HTML.deleteConfirmationPage(id: Uuid, name: String) {
    page("Delete $name") {
        div(classes = "confirm") {
            h1 { +"Delete character" }
            p { +"Delete $name? This cannot be undone." }
            div(classes = "actions") {
                form(action = "/character/$id/delete", method = FormMethod.post, classes = "inline") {
                    submitInput { value = "Delete" }
                }
                a(href = "/") { +"Cancel" }
            }
        }
    }
}
