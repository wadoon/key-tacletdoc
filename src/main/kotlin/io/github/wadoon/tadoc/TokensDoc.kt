package io.github.wadoon.tadoc

import de.uka.ilkd.key.nparser.JavaKeYLexer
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
        entries += TokenEntry(lit, resolve(lit), entryBody.toString().trim())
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
        val literal = lexer.vocabulary.getLiteralName(t)?.trim('\'') ?: continue
        val symbolic = lexer.vocabulary.getSymbolicName(t) ?: continue
        map.putIfAbsent(literal, symbolic)
    }
    return { map[it] }
}

class TokenDocModule(
    val index: Index,
    val usageIndex: UsageIndex,
) {
    val categories: List<TokenCategory> =
        TokenDocModule::class.java.getResourceAsStream("/docs/tokens.md")!!.use {
            parseTokensDoc(it.readBytes().decodeToString(), literalToSymbolic())
        }

    val describedLiterals: Set<String> = categories.flatMapTo(HashSet()) { c -> c.entries.map { it.literal } }

    fun addToIndex() {
        // wired in Task 3
    }
}
