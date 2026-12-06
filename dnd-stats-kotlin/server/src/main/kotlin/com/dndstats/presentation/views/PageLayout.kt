package com.dndstats.presentation.views

import kotlinx.html.*

fun HTML.page(title: String, content: MAIN.() -> Unit) {
    head {
        meta(charset = "utf-8")
        meta(name = "viewport", content = "width=device-width, initial-scale=1")
        title { +"$title · dnd-stats" }
        link(rel = "stylesheet", href = "/static/styles.css")
    }
    body {
        main { content() }
    }
}
