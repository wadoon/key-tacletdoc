/* key-tools are extension for the KeY theorem prover.
 * Copyright (C) 2021  Alexander Weigl
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * For the complete terms of the GNU General Public License, please see this URL:
 * http://www.gnu.org/licenses/gpl-2.0.html
 *
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package io.github.wadoon.tadoc.scripts

import de.uka.ilkd.key.macros.ProofMacro
import io.github.wadoon.tadoc.DefaultPage
import io.github.wadoon.tadoc.Index
import io.github.wadoon.tadoc.KeyDocEntry
import io.github.wadoon.tadoc.KeyDocs
import io.github.wadoon.tadoc.KeyDocsSource
import io.github.wadoon.tadoc.KeySignature
import io.github.wadoon.tadoc.Markdown
import io.github.wadoon.tadoc.Symbol
import io.github.wadoon.tadoc.UsageIndex
import io.github.wadoon.tadoc.inlineMarkdown
import io.github.wadoon.tadoc.parameterLabel
import kotlinx.html.*
import java.io.File
import java.util.*

class ScriptDocModule(
    val index: Index,
    val usageIndex: UsageIndex,
    val commands: List<KeyDocEntry>,
) {
    constructor(index: Index, usageIndex: UsageIndex) :
        this(index, usageIndex, KeyDocs.load(KeyDocsSource()).scriptCommands)

    fun page(target: File) = ScriptDoc(target, index, commands)

    fun addToIndex() {
        commands.forEach {
            index += Symbol.scriptCommand(it.name, it.category)
        }
    }
}

class ScriptDoc(
    target: File,
    index: Index,
    val commands: List<KeyDocEntry>,
) : DefaultPage(target, "Reference for Proof Scripts", index) {
    override fun content(div: DIV) {
        div.writePreamble()
        div.writeCommands()
        div.writeMacros()
    }

    private fun DIV.writePreamble() {
        h1 { +"Reference for Proof Scripts" }
        p { +"*Generated on ${Date()}" }

        style {
            unsafe {
                +
                    """
                    .synopsis { background: lightgray; }
                    .deprecated { color: #a00; font-weight: bold; }
                    """.trimIndent()
            }
        }
    }

    private fun DIV.writeMacros() {
        val macros =
            ServiceLoader
                .load(ProofMacro::class.java)
                .filterNotNull()
                .filter { it.scriptCommandName != null }
                .toMutableSet()
                .sortedBy { it.scriptCommandName }
        section {
            h2 { +"Macros" }
            for (t in macros) {
                div {
                    h3("name macro") { +t.scriptCommandName }
                    p {
                        +"Original name ${t.name} in ${t.category}"
                    }
                    div("doc") { unsafe { +t.description } }
                }
            }
        }
    }

    private fun SECTION.helpForCommand(c: KeyDocEntry) {
        h3 { +c.name }
        if (c.deprecated) {
            p("deprecated") { +"Deprecated — this command may be removed soon." }
        }
        div {
            for (sig in c.signatures) {
                div("synopsis") { code { +synopsis(c.name, sig) } }
                if (sig.documentation.isNotBlank()) {
                    div("markdown") { unsafe { +Markdown.render(sig.documentation) } }
                }
            }
            if (c.documentation.isNotBlank()) {
                div {
                    details {
                        summary { +"Documentation" }
                        div("doc") { unsafe { +Markdown.render(c.documentation) } }
                    }
                }
            }

            val params = c.signatures.flatMap { it.parameters }.distinctBy { it.name to it.type }
            if (params.isNotEmpty()) {
                p {
                    h4 { +"Arguments:" }
                    ul {
                        for (a in params) {
                            li {
                                div {
                                    code { +"${a.name} : ${a.type}" }
                                    if (a.required) {
                                        +" ("
                                        b { +"required" }
                                        +")"
                                    }
                                    if (a.varargs) {
                                        +" (varargs)"
                                    }
                                }
                                if (a.description.isBlank()) {
                                    div { +" not available" }
                                } else {
                                    div { unsafe { +inlineMarkdown(a.description) } }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun synopsis(
        name: String,
        sig: KeySignature,
    ): String {
        val positional =
            sig.parameters
                .filter { it.kind == "positional" }
                .sortedBy { it.position ?: Int.MAX_VALUE }
        val flags = sig.parameters.filter { it.kind == "flag" }
        val options = sig.parameters.filter { it.kind != "positional" && it.kind != "flag" }
        val parts =
            (positional + flags + options).map { a ->
                when {
                    a.kind == "flag" -> "[${a.name}]"
                    a.required -> parameterLabel(a)
                    else -> "[${parameterLabel(a)}]"
                }
            }
        return if (parts.isEmpty()) name else "$name ${parts.joinToString(" ")}"
    }

    private fun DIV.writeCommands() {
        val byCategory =
            commands
                .groupBy { it.category ?: "Other" }
                .toSortedMap()
        div {
            h2 { +"Commands" }
            for ((category, cmds) in byCategory) {
                h3 { +category }
                for (t in cmds.sortedBy { it.name }) {
                    section {
                        id = "SCRIPT_COMMAND-${t.name}"
                        helpForCommand(t)
                    }
                }
            }
        }
    }

}
