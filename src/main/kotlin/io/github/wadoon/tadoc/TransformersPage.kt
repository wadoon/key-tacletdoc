package io.github.wadoon.tadoc

import kotlinx.html.*
import java.io.File

/** Anchor of a code transformer section, e.g. `#addCast` → `TRANSFORMER-addCast`. */
fun keyTransformerAnchor(name: String): String = "TRANSFORMER-" + name.removePrefix("#")

class TransformersDocModule(
    val index: Index,
    val usageIndex: UsageIndex,
    val entries: List<KeyDocEntry>,
) {
    constructor(index: Index, usageIndex: UsageIndex) :
        this(index, usageIndex, KeyDocs.load(KeyDocsSource()).transformers)

    fun page(target: File) = TransformersPage(target, index, entries)

    fun addToIndex() {
        entries.forEach { e ->
            index +=
                Symbol(
                    e.name,
                    "transformers.html",
                    e.name.removePrefix("#"),
                    Symbol.Type.TRANSFORMER,
                    title = firstSentence(e.documentation),
                )
        }
    }
}

class TransformersPage(
    target: File,
    index: Index,
    val entries: List<KeyDocEntry>,
) : DefaultPage(target, "Reference for Code Transformers", index) {
    override fun content(div: DIV) {
        div.apply {
            h1 { +"Code Transformers" }
            div("markdown") {
                unsafe {
                    +Markdown.render(
                        "Code transformers (meta-constructs) are invoked with `#name(args)` in terms and programs of taclets; they are evaluated when a rule is applied.",
                    )
                }
            }
        for (e in entries.sortedBy { it.name }) {
            div.section {
                id = keyTransformerAnchor(e.name)
                h2 { +e.name }
                if (e.documentation.isNotBlank()) {
                    div("markdown") { unsafe { +Markdown.render(e.documentation) } }
                }
                if (e.aliases.isNotEmpty()) {
                    p { +"Aliases: "; code { +e.aliases.joinToString(", ") } }
                }
                if (e.signatures.isNotEmpty()) {
                    div("signatures") {
                        strong { +"Signatures" }
                        ul {
                            for (sig in e.signatures) {
                                li {
                                    val params = sig.parameters.filter { it.type.isNotBlank() }
                                    val args = params.joinToString(", ") { parameterLabelHtml(it) }
                                    val javadoc = JavadocLinks.transformerSignatureUrl(e.name, sig)
                                    div {
                                        code { unsafe { +"${e.name}($args)" } }
                                        if (javadoc != null) {
                                            +" "
                                            a(href = javadoc, classes = "javadoc", target = "_blank") { +"Javadoc" }
                                        }
                                    }
                                    if (sig.documentation.isNotBlank()) {
                                        div("markdown") { unsafe { +Markdown.render(sig.documentation) } }
                                    }
                                    for (p in params.filter { it.description.isNotBlank() }) {
                                        div {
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
    }
}
