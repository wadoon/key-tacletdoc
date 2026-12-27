package io.github.wadoon.tadoc

import de.uka.ilkd.key.nparser.JavaKeYLexer
import kotlinx.html.*
import java.io.File
import org.antlr.v4.runtime.CharStreams

/** One `### <literal>` entry of the token reference. */
data class TokenEntry(
    val literal: String,
    val symbolic: String?,
    val body: String,
)

/** One `## <name>` category with its intro text and token entries. */
data class TokenCategory(
    val name: String,
    val intro: String,
    val entries: List<TokenEntry>,
)

/**
 * Parses the token reference document: `##` headings start categories,
 * `###` headings start token entries keyed by the token's literal spelling.
 * [resolve] maps a literal spelling to the lexer's symbolic name, or null.
 */
fun parseTokensDoc(
    md: String,
    resolve: (String) -> String?,
): List<TokenCategory> {
    val categories = mutableListOf<TokenCategory>()
    var categoryName: String? = null
    var intro = StringBuilder()
    var entryLiteral: String? = null
    var entryBody = StringBuilder()
    val entries = mutableListOf<TokenEntry>()

    fun flushEntry() {
        val lit = entryLiteral ?: return
        // a heading may name several tokens ("### \isReference, \isReferenceArray")
        for (single in lit.split(", ").map { it.trim() }.filter { it.isNotEmpty() }) {
            entries += TokenEntry(single, resolve(single), entryBody.toString().trim())
        }
        entryLiteral = null
        entryBody = StringBuilder()
    }

    fun flushCategory() {
        flushEntry()
        val name = categoryName ?: return
        categories += TokenCategory(name, intro.toString().trim(), entries.toList())
        categoryName = null
        intro = StringBuilder()
        entries.clear()
    }

    for (raw in md.lines()) {
        val line = raw.trimEnd()
        when {
            line.startsWith("### ") -> {
                flushEntry()
                entryLiteral = line.removePrefix("### ").trim()
            }

            line.startsWith("## ") -> {
                flushCategory()
                categoryName = line.removePrefix("## ").trim()
            }

            entryLiteral != null -> entryBody.appendLine(line)

            categoryName != null -> intro.appendLine(line)
        }
    }
    flushCategory()
    return categories
}

/** Maps a token literal spelling (e.g. `\find`, `<=`) to its symbolic name. */
fun literalToSymbolic(): (String) -> String? {
    val lexer = JavaKeYLexer(CharStreams.fromString(""))
    val map = HashMap<String, String>()
    for (t in 0..lexer.vocabulary.maxTokenType) {
        val symbolic = lexer.vocabulary.getSymbolicName(t) ?: continue
        val literal = lexer.vocabulary.getLiteralName(t)?.trim('\'') ?: symbolic
        map.putIfAbsent(literal, symbolic)
    }
    // tokens without a lexer literal name, keyed by their source spelling;
    // \modality's literal is registered on the unused MODAILITYGENERIC4 type
    map["\\modality"] = "MODALITY"
    map.putIfAbsent("\\forall", "FORALL")
    map.putIfAbsent("\\exists", "EXISTS")
    map.putIfAbsent("|", "OR")
    map.putIfAbsent("&", "AND")
    map.putIfAbsent("!", "NOT")
    map.putIfAbsent("->", "IMP")
    map.putIfAbsent("<->", "EQV")
    map.putIfAbsent("==>", "SEQARROW")
    map.putIfAbsent("!=", "NOT_EQUALS")
    map.putIfAbsent(">=", "GREATEREQUAL")
    map.putIfAbsent("<=", "LESSEQUAL")
    map.putIfAbsent("||", "PARALLEL")
    map.putIfAbsent("()", "EMPTYBRACKETS")
    map.putIfAbsent("<[", "OPENTYPEPARAMS")
    map.putIfAbsent("]>", "CLOSETYPEPARAMS")
    map.putIfAbsent("..", "DOTRANGE")
    map.putIfAbsent("'", "PRIMES")
    map.putIfAbsent("\\issubtype", "ISSUBTYPE")
    map.putIfAbsent("«", "LGUILLEMETS")
    map.putIfAbsent("»", "RGUILLEMETS")
    map.putIfAbsent("≼", "UTF_PRECEDES")
    map.putIfAbsent("∈", "UTF_IN")
    map.putIfAbsent("∅", "UTF_EMPTY")
    map.putIfAbsent("∪", "UTF_UNION")
    map.putIfAbsent("∩", "UTF_INTERSECT")
    map.putIfAbsent("⊆", "UTF_SUBSET_EQ")
    map.putIfAbsent("⊑", "UTF_SUBSEQ")
    map.putIfAbsent("∖", "UTF_SETMINUS")
    return { map[it] }
}

/** First sentence of a token entry body; prefers the **Semantics** paragraph. */
fun firstSentence(body: String?): String? {
    if (body == null) return null
    val text =
        body
            .replace(Regex("<[^>]+>"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    val semantics = text.substringAfter("**Semantics:**", text).trim()
    return Regex("[.!?](\\s|\$)").find(semantics)?.let { semantics.substring(0, it.range.first + 1).trim() } ?: semantics.take(120)
}

class TokenDocModule(
    val index: Index,
    val usageIndex: UsageIndex,
) {
    val categories: List<TokenCategory> =
        TokenDocModule::class.java.getResourceAsStream("/docs/tokens.md")!!.use {
            parseTokensDoc(it.readBytes().decodeToString(), literalToSymbolic())
        }

    fun addToIndex() {
        val titles =
            categories
                .flatMap { c -> c.entries }
                .filter { it.symbolic != null }
                .associateBy({ it.symbolic!! }, { it.body })
        index.removeAll { it is TokenSymbol }
        for (ref in referencedTokenSymbols()) {
            index += TokenSymbol(ref.symbolic, ref.type, firstSentence(titles[ref.symbolic]))
        }
    }

    fun page(target: File): TokensPage = TokensPage(target, index, categories)
}

/** Tokens that are lexer internals, not part of the .key language surface. */
val excludedTokens: Set<String> =
    setOf(
        "WS", "SL_COMMENT", "ML_COMMENT", "DOC_COMMENT", "COMMENT", "COMMENT_END",
        "modDiamond", "modGeneric", "modBox", "modBoxBox", "modString", "modChar",
        "modComment", "modLineComment", "docComment",
    ) +
        setOf("MODALITYD", "MODALITYB", "MODALITYBB", "MODALITYG") +
        setOf("MODAILITYGENERIC1", "MODAILITYGENERIC2", "MODAILITYGENERIC3", "MODAILITYGENERIC4",
            "MODAILITYGENERIC5", "MODAILITYGENERIC6", "MODAILITYGENERIC7") +
        setOf("MODALITYD_END", "MODALITYD_STRING", "MODALITYD_CHAR", "MODALITYD_LINE_COMMENT",
            "MODALITYG_END", "MODALITYB_END", "MODALITYBB_END") +
        setOf("ERROR_UKNOWN_ESCAPE", "ERROR_CHAR")

/** A token of the KeY lexer that the token reference documents. */
data class RefToken(
    val literal: String,
    val symbolic: String,
    val type: Int,
)

/** All tokens of the KeY lexer that the token reference documents. */
fun referencedTokenSymbols(): List<RefToken> {
    val lexer = JavaKeYLexer(CharStreams.fromString(""))
    val result = mutableListOf<RefToken>()
    for (t in 0..lexer.vocabulary.maxTokenType) {
        val symbolic = lexer.vocabulary.getSymbolicName(t) ?: continue
        if (symbolic in excludedTokens) continue
        val literal = lexer.vocabulary.getLiteralName(t)?.trim('\'') ?: symbolic
        result += RefToken(literal, symbolic, t)
    }
    return result
}

class TokensPage(
    target: File,
    index: Index,
    val categories: List<TokenCategory>,
) : DefaultPage(target, "KeY Token Reference", index) {
    private fun renderMarkdown(text: String): String = Markdown.render(text)

    override fun content(div: DIV) {
        div.apply {
            h1 { +"KeY Token Reference" }
            div("markdown") {
                unsafe { +renderMarkdown("This page describes every keyword and operator of the KeY input language.") }
            }

            for (category in categories) {
                div.section {
                    h2 { +category.name }
                    if (category.intro.isNotBlank()) {
                        div("markdown") { unsafe { +renderMarkdown(category.intro) } }
                    }
                    for (entry in category.entries) {
                        val symbolic = entry.symbolic
                        if (symbolic == null) {
                            if ("\\" in entry.literal) {
                                // prose headings ("Literals") and spellings without a
                                // lexer token ("#") are fine; a mistyped \keyword is not
                                Tadoc.errordpln("Token reference: no lexer literal for '${entry.literal}'")
                            }
                            div.section {
                                h3 { +entry.literal }
                                div("markdown") { unsafe { +renderMarkdown(entry.body) } }
                            }
                        } else {
                            div.section {
                                id = "Token-$symbolic"
                                h3 { +entry.literal }
                                div("markdown") { unsafe { +renderMarkdown(entry.body) } }
                            }
                        }
                    }
                }
            }

            // placeholders for every literal token without a hand-written entry
            val described = categories.flatMap { it.entries.map { e -> e.symbolic } }.toSet()
            val placeholders = referencedTokenSymbols().filter { it.symbolic !in described }
            if (placeholders.isNotEmpty()) {
                div.section {
                    h2 { +"Other tokens" }
                    for (ref in placeholders.sortedBy { it.symbolic }) {
                        val lit = ref.literal
                        val sym = ref.symbolic
                        div.section {
                            id = "Token-$sym"
                            h3 { +lit }
                            div("markdown") {
                                unsafe { +renderMarkdown("KeY grammar token `$sym`.") }
                            }
                        }
                    }
                }
            }
        }
    }

}
