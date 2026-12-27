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

/** `name: TYPE`, or just `TYPE` when the parameter has no name; qualified types are shortened. */
fun parameterLabel(p: KeyParameter): String {
    val simple = p.type.substringAfterLast('.')
    val type = if (p.varargs) "$simple..." else simple
    return if (p.name.isBlank()) type else "${p.name}: $type"
}

/** Like [parameterLabel] but links the type to its Javadoc page when available (HTML). */
fun parameterLabelHtml(p: KeyParameter): String {
    val simple = htmlEscapeAttr(p.type.substringAfterLast('.').replace('$', '.'))
    val typeUrl = JavadocLinks.typeUrl(p.type)
    val typeHtml =
        if (typeUrl != null) {
            "<a class=\"javadoc-type\" href=\"$typeUrl\" target=\"_blank\">$simple</a>"
        } else {
            simple
        }
    val label = if (p.varargs) "$typeHtml..." else typeHtml
    return if (p.name.isBlank()) label else "${htmlEscapeAttr(p.name)}: $label"
}

private fun htmlEscapeAttr(s: String): String =
    s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

/** Renders a short markdown snippet (parameter description) without its wrapping paragraph. */
fun inlineMarkdown(text: String): String =
    Markdown.render(text.trim()).trim().removePrefix("<p>").removeSuffix("</p>")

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
                        val params = sig.parameters.filter { it.type.isNotBlank() }
                        val arguments = params.joinToString(", ") { parameterLabelHtml(it) }
                        val javadoc = JavadocLinks.varconds[meta.name]?.let(JavadocLinks::urlForClass)
                        div {
                            code { unsafe { +"${meta.name}($arguments)" } }
                            if (javadoc != null) {
                                +" "
                                a(href = javadoc, classes = "javadoc", target = "_blank") { +"Javadoc" }
                            }
                        }
                        if (sig.negated) {
                            div { code { unsafe { +"\\not${meta.name}($arguments)" } } }
                        }
                        if (sig.documentation.isNotBlank()) {
                            div("markdown") { unsafe { +Markdown.render(sig.documentation) } }
                        }
                        if (params.any { it.description.isNotBlank() }) {
                            ul {
                                params.filter { it.description.isNotBlank() }.forEach { p ->
                                    li {
                                        code { unsafe { +parameterLabelHtml(p) } }
                                        +" — "
                                        unsafe { +inlineMarkdown(p.description) }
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
