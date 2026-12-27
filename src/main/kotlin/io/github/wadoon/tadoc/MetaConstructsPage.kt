package io.github.wadoon.tadoc

import kotlinx.html.*
import java.io.File

/**
 * Names of the term-level meta-constructs: the `#name(args)` commands that construct
 * terms (KeY's `de.uka.ilkd.key.rule.metaconstruct.arith` term transformers).
 */
val termMetaConstructNames: Set<String> =
    setOf(
        "#add", "#sub", "#mul", "#div", "#pow",
        "#eq", "#geq", "#greater", "#leq", "#less",
        "#BinaryAnd", "#BinaryOr", "#BinaryXOr", "#ShiftLeft", "#ShiftRight",
        "#divideMonomials", "#divideLCRMonomials",
    )

/** Anchor of a meta-construct section, e.g. `#add` → `META_CONSTRUCT-add`. */
fun keyMetaConstructAnchor(name: String): String = "META_CONSTRUCT-" + name.removePrefix("#")

class MetaConstructsDocModule(
    val index: Index,
    val usageIndex: UsageIndex,
    val entries: List<KeyDocEntry>,
) {
    constructor(index: Index, usageIndex: UsageIndex) :
        this(
            index,
            usageIndex,
            KeyDocs.load(KeyDocsSource()).transformers.filter { it.name in termMetaConstructNames },
        )

    fun page(target: File) = MetaConstructsPage(target, index, entries)

    fun addToIndex() {
        entries.forEach { e ->
            index +=
                Symbol(
                    e.name,
                    "meta-constructs.html",
                    e.name.removePrefix("#"),
                    Symbol.Type.META_CONSTRUCT,
                    title = firstSentence(e.documentation),
                )
        }
    }
}

class MetaConstructsPage(
    target: File,
    index: Index,
    val entries: List<KeyDocEntry>,
) : DefaultPage(target, "Reference for Meta-Constructs", index) {
    override fun content(div: DIV) {
        div.apply {
            h1 { +"Meta-Constructs" }
            div("markdown") {
                unsafe {
                    +Markdown.render(
                        """
                        Meta-constructs are KeY's fixed `#name(args)` commands. They are written like
                        function applications in terms (for example `#add(Z(iz), Z(jz))`) and are
                        evaluated during rule application rather than being ordinary function symbols.

                        This page documents the term-level meta-constructs whose arguments and results
                        are terms. Program-level meta-constructs (code transformers) are listed on the
                        [code transformers page](transformers.html).
                        """.trimIndent(),
                    )
                }
            }
            for (e in entries.sortedBy { it.name }) {
                div.section {
                    id = keyMetaConstructAnchor(e.name)
                    h2 { +e.name }
                    val javadoc = JavadocLinks.metaConstructs[e.name]?.let(JavadocLinks::urlForClass)
                    if (e.signatures.isNotEmpty()) {
                        val arity = e.signatures.maxOf { it.parameters.size }
                        div {
                            if (arity > 0) {
                                code { +"${e.name}(${List(arity) { "term" }.joinToString(", ")})" }
                            } else {
                                code { +"${e.name}(…)" }
                            }
                            if (javadoc != null) {
                                +" "
                                a(href = javadoc, classes = "javadoc", target = "_blank") { +"Javadoc" }
                            }
                        }
                    }
                    if (e.documentation.isNotBlank()) {
                        div("markdown") { unsafe { +Markdown.render(e.documentation) } }
                    }
                    for (sig in e.signatures) {
                        if (sig.documentation.isNotBlank()) {
                            div("markdown") { unsafe { +Markdown.render(sig.documentation) } }
                        }
                        for (p in sig.parameters.filter { it.type.isNotBlank() && it.description.isNotBlank() }) {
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
