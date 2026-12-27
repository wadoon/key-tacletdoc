package io.github.wadoon.tadoc

import kotlinx.html.*
import java.io.File

/** Anchor of a variable condition section, e.g. `\notFreeIn` → `VARCOND-_NOTFREEIN`. */
fun keyVarcondAnchor(name: String): String = "VARCOND-" + name.replace('\\', '_').trim().uppercase()

data class VarcondMeta(
    val name: String,
    val signatures: List<KeySignature>,
    val documentation: String,
) {
    /** First sentence of [documentation]; used as link tooltip. */
    val title: String? = firstSentence(documentation)

    val safeTarget: String = name.replace('\\', '_').trim().uppercase()

    fun indexSymbol() = Symbol.varcond(name, safeTarget, title)
}

class VarcondDocModule(
    val index: Index,
    val usageIndex: UsageIndex,
    entries: List<KeyDocEntry>,
) {
    val varconds: List<VarcondMeta> =
        entries.map { VarcondMeta(it.name, it.signatures, it.documentation) }

    constructor(index: Index, usageIndex: UsageIndex) :
        this(index, usageIndex, KeyDocs.load(KeyDocsSource()).varconds)

    fun page(target: File) = VarcondDocPage(target, index, varconds)

    fun addToIndex() {
        varconds.forEach { index += it.indexSymbol() }
    }
}

class VarcondDocPage(
    target: File,
    index: Index,
    val varconds: List<VarcondMeta>,
) : DefaultPage(target, "Reference for Variable Conditions", index) {
    override fun content(div: DIV) {
        div.h1 { +"Variable Conditions" }
        varconds.forEach {
            div.section {
                id = keyVarcondAnchor(it.name)
                printVarcond(it)
            }
        }
    }

    fun SECTION.printVarcond(meta: VarcondMeta) {
        h2 { +meta.name }

        div("markdown") { unsafe { +Markdown.render(meta.documentation) } }
        div("signatures") {
            strong { +"Signatures" }
            ul {
                meta.signatures.forEach { sig ->
                    li {
                        val arguments = sig.parameters.joinToString(", ") { "${it.name}${it.type}".trim() }
                        div { code { +"${meta.name}($arguments)" } }
                        if (sig.negated) {
                            div { code { +"\\not${meta.name}($arguments)" } }
                        }
                        if (sig.parameters.any { it.description.isNotBlank() }) {
                            ul {
                                sig.parameters.filter { it.description.isNotBlank() }.forEach { p ->
                                    li {
                                        code { +"${p.name}: ${p.type}" }
                                        +" — ${p.description}"
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
