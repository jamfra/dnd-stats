package com.dndstats.integration

import org.jsoup.Jsoup
import org.jsoup.nodes.Element

class SheetPage(html: String) {
    private val doc = Jsoup.parse(html)

    data class Ability(val score: String, val modifier: String, val save: String, val proficient: Boolean)

    data class Equipped(val name: String, val toHit: String, val damage: String, val damageType: String)

    data class WeaponRow(val name: String, val detail: String, val attack: String, val damage: String, val equipped: Boolean)

    val heading: String? get() = doc.selectFirst("h1")?.text()

    val subtitle: String? get() = doc.selectFirst(".subtitle")?.text()

    val text: String get() = doc.body().text()

    fun vital(stat: String): String? = doc.selectFirst(".vital[data-stat=$stat] .value")?.text()

    fun ability(key: String): Ability? = doc.selectFirst("tr[data-ability=$key]")?.let { row ->
        Ability(
            score = row.cell("score"),
            modifier = row.cell("mod"),
            save = row.cell("save"),
            proficient = row.selectFirst(".save .dot.on") != null,
        )
    }

    fun abilityOrder(): List<String> = doc.select("tr[data-ability]").map { it.attr("data-ability") }

    val equipped: Equipped? get() = doc.selectFirst(".equipped[data-weapon-id]")?.let { block ->
        Equipped(
            name = block.selectFirst("h3")!!.text(),
            toHit = block.cell("to-hit"),
            damage = block.cell("damage"),
            damageType = block.cell("damage-type"),
        )
    }

    fun weapon(id: String): WeaponRow? = doc.selectFirst("tr[data-weapon-id=$id]")?.let { row ->
        WeaponRow(
            name = row.selectFirst(".name")!!.text(),
            detail = row.cell("detail"),
            attack = row.cell("attack"),
            damage = row.cell("damage"),
            equipped = row.selectFirst(".equipped-marker") != null,
        )
    }

    fun formActions(): List<String> = doc.select("form").map { it.attr("action") }

    private fun Element.cell(cssClass: String): String = selectFirst(".$cssClass")?.text().orEmpty()
}
