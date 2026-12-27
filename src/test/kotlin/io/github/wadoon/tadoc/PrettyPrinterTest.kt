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
package io.github.wadoon.tadoc

import de.uka.ilkd.key.nparser.JavaKeYLexer
import de.uka.ilkd.key.nparser.ParsingFacade
import org.antlr.v4.runtime.CharStreams
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.file.Path

class PrettyPrinterTest {
    private fun prettyFile(
        name: String,
        printReferences: Boolean = false,
    ): String {
        val f = Path.of("src/test/resources/rules/$name")
        val index = Index()
        val lexer = JavaKeYLexer(CharStreams.fromString(""))
        (0..lexer.vocabulary.maxTokenType)
            .filter { lexer.vocabulary.getLiteralName(it) != null }
            .forEach { t -> lexer.vocabulary.getSymbolicName(t)?.let { n -> index += Symbol.token(n, t) } }
        val ctx = ParsingFacade.getParseRuleContext(ParsingFacade.parseFile(f))
        ctx.accept(Indexer(f.fileName.toString().replace(".key", ".html"), index))
        val current = index.firstOrNull { it.type == Symbol.Type.TACLET } ?: index.first()
        return pretty(ctx, index, current, HashMap(), printReferences)
    }

    @Test
    fun `clause layout - find on own indented line`() {
        val flat = prettyFile("javaRules.key").replace(Regex("<[^>]+>"), "")
        assertTrue(flat.contains(Regex("\\n\\s+\\\\find")), "no indented \\find clause")
        assertTrue(flat.contains(Regex("\\n\\s+\\\\replacewith")), "no indented \\replacewith clause")
        assertTrue(flat.contains(Regex("\\n\\s+\\\\heuristics")), "no indented \\heuristics clause")
    }

    @Test
    fun `no space before closers and commas`() {
        val out = prettyFile("javaRules.key")
        val flat = out.replace(Regex("<[^>]+>"), "")
        assertFalse(Regex("\\S \\)").containsMatchIn(flat), flat.lines().filter { Regex("\\S \\)").containsMatchIn(it) }.take(3).toString())
        assertFalse(Regex("\\S ,").containsMatchIn(flat), flat.lines().filter { Regex("\\S ,").containsMatchIn(it) }.take(3).toString())
        assertFalse(Regex("\\( \\S").containsMatchIn(flat), flat.lines().filter { Regex("\\( \\S").containsMatchIn(it) }.take(3).toString())
    }

    @Test
    fun `whole javaRules file prints without exception`() {
        // this file contains the constructs that crashed PrettyPrinterStr
        val out = prettyFile("javaRules.key")
        assertTrue(out.contains("assignment"))
    }

    @Test
    fun `schema variables keep their span`() {
        val out = prettyFile("javaRules.key")
        assertTrue(out.contains("class=\"token schema-variable\""), out)
    }

    @Test
    fun `paren spans are balanced and classed`() {
        val out = prettyFile("javaRules.key")
        val opens = Regex("class=\"paren-\\d\"").findAll(out).count()
        assertTrue(opens > 0, "no paren spans emitted")
        assertFalse(out.contains("style=\"color:"), "inline colors must go")
    }

    @Test
    fun `java in modality - statements on separate lines`() {
        val out = prettyFile("javaRules.key")
        // single statement plus ellipsis stays inline: {.. #loc = #se; ...}
        assertTrue(out.contains("#loc = #se; ..."), out)
        // multi-statement program renders statement per line:
        // {.. #typeof(#nse) #v0=#nse; return #v0; ...}
        assertTrue(Regex("\n\\s*return #v0;").containsMatchIn(out), out)
    }

    @Test
    fun `multi-line modality puts open and close on their own lines`() {
        val out = prettyFile("javaRules.key").replace(Regex("<[^>]+>"), "")
        val expected =
            listOf(
                "    \\replacewith(",
                "      \\modality{#allmodal}{..",
                "        #typeof(#nse) #v0 = #nse;",
                "        return #v0; ...}",
                "      \\endmodality(post)",
                "    )",
            ).joinToString("\n")
        assertTrue(out.contains(expected), out.lines().filter { it.contains("modality") }.take(8).toString())
    }

    @Test
    fun `modifiers align with the other taclet clauses`() {
        val lines = prettyFile("javaRules.key").replace(Regex("<[^>]+>"), "").lines()
        val heur = lines.indexOfFirst { it.contains("\\heuristics(simplify_prog)") }
        val disp = lines.indexOfFirst { it.contains("\\displayname") }
        assertTrue(heur >= 0 && disp > heur, "clauses missing")
        val heurIndent = lines[heur].takeWhile { it == ' ' }.length
        val dispIndent = lines[disp].takeWhile { it == ' ' }.length
        assertTrue(heurIndent == dispIndent, "displayname indent $dispIndent != heuristics indent $heurIndent")
        assertTrue(heurIndent < 6, "over-indented modifiers: $heurIndent")
    }
}

class PrettyPrinterDumpFile {
    @Test
    fun dump() {
        val t = PrettyPrinterTest()
        val f = Path.of("src/test/resources/rules/javaRules.key")
        val index = Index()
        val lexer = JavaKeYLexer(CharStreams.fromString(""))
        (0..lexer.vocabulary.maxTokenType)
            .filter { lexer.vocabulary.getLiteralName(it) != null }
            .forEach { tt -> lexer.vocabulary.getSymbolicName(tt)?.let { n -> index += Symbol.token(n, tt) } }
        val ctx = ParsingFacade.getParseRuleContext(ParsingFacade.parseFile(f))
        ctx.accept(Indexer("javaRules.html", index))
        val current = index.firstOrNull { it.type == Symbol.Type.TACLET } ?: index.first()
        java.nio.file.Files.writeString(
            Path.of("build/pp-file-out.html"),
            pretty(ctx, index, current, HashMap(), false),
        )
    }
}

class DeclRenderingTest {
    private fun prettyDeclFile(name: String): String {
        val f = Path.of("src/test/resources/rules/$name")
        val index = Index()
        VarcondDocModule(index, HashMap()).addToIndex()
        val lexer = JavaKeYLexer(CharStreams.fromString(""))
        (0..lexer.vocabulary.maxTokenType)
            .filter { lexer.vocabulary.getLiteralName(it) != null }
            .forEach { t -> lexer.vocabulary.getSymbolicName(t)?.let { n -> index += Symbol.token(n, t) } }
        val ctx = ParsingFacade.getParseRuleContext(ParsingFacade.parseFile(f))
        ctx.accept(Indexer("decls.html", index))
        val current = index.firstOrNull { it.type == Symbol.Type.SORT } ?: index.first()
        return pretty(ctx, index, current, HashMap(), true)
            .replace(Regex("<[^>]+>"), "")
            .replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
    }

    @Test
    fun `sort decl renders the sort name`() {
        val out = prettyDeclFile("decls.key")
        assertTrue(out.contains(Regex("""\n\s*Map;""")), "sort decl broken: [$out]")
        assertFalse(out.contains("&it;"), "Entities.it leak")
    }

    @Test
    fun `parametric sort decl renders type parameters`() {
        val out = prettyDeclFile("decls.key")
        assertTrue(out.contains(Regex("""\n\s*\\generic T;""")), "generic modifier lost: [$out]")
        assertTrue(out.contains(Regex("""\n\s*Set<T>;""")), "parametric sort broken: [$out]")
    }

    @Test
    fun `varcond names link to the varcond reference with a description title`() {
        val f = Path.of("src/test/resources/rules/decls.key")
        val index = Index()
        VarcondDocModule(index, HashMap()).addToIndex()
        val lexer = JavaKeYLexer(CharStreams.fromString(""))
        (0..lexer.vocabulary.maxTokenType)
            .filter { lexer.vocabulary.getLiteralName(it) != null }
            .forEach { t -> lexer.vocabulary.getSymbolicName(t)?.let { n -> index += Symbol.token(n, t) } }
        val ctx = ParsingFacade.getParseRuleContext(ParsingFacade.parseFile(f))
        ctx.accept(Indexer("decls.html", index))
        val out = pretty(ctx, index, index.first(), HashMap(), true)
        assertTrue(
            out.contains("varcond.html#VARCOND-_DIFFERENT"),
            "varcond name not linked: [$out]",
        )
        assertTrue(
            out.contains(Regex("href=\"varcond.html#VARCOND-_ISCONSTANT\"[^>]*title=\"[^\"]+\"")),
            "varcond name not linked with description title: [$out]",
        )
        assertFalse(out.contains("#Token-ISCONSTANT"), "varcond name points to the generic token page")
        assertFalse(out.contains("#Token-DIFFERENT"), "varcond name points to the generic token page")
    }

    @Test
    fun `grammar token links point to the integrated token reference`() {
        val f = Path.of("src/test/resources/rules/decls.key")
        val index = Index()
        val lexer = JavaKeYLexer(CharStreams.fromString(""))
        (0..lexer.vocabulary.maxTokenType)
            .filter { lexer.vocabulary.getLiteralName(it) != null }
            .forEach { t -> lexer.vocabulary.getSymbolicName(t)?.let { n -> index += Symbol.token(n, t) } }
        TokenDocModule(index, HashMap()).addToIndex()
        val ctx = ParsingFacade.getParseRuleContext(ParsingFacade.parseFile(f))
        ctx.accept(Indexer("decls.html", index))
        val out = pretty(ctx, index, index.first(), HashMap(), true)
        assertTrue(out.contains("tokens.html#Token-"), "token links not internal: [$out]")
        assertFalse(out.contains("key-docs/user/language/key-grammar"), "external token link remains")
        assertTrue(
            out.contains(Regex("href=\"tokens.html#Token-FIND\" title=\"[^\"]+\"")),
            "token link without description title: [$out]",
        )
    }

    @Test
    fun `identifiers link to their defining entity, not the token page`() {
        val f = Path.of("src/test/resources/rules/decls.key")
        val index = Index()
        val lexer = JavaKeYLexer(CharStreams.fromString(""))
        (0..lexer.vocabulary.maxTokenType)
            .filter { lexer.vocabulary.getLiteralName(it) != null }
            .forEach { t -> lexer.vocabulary.getSymbolicName(t)?.let { n -> index += Symbol.token(n, t) } }
        TokenDocModule(index, HashMap()).addToIndex()
        val ctx = ParsingFacade.getParseRuleContext(ParsingFacade.parseFile(f))
        ctx.accept(Indexer("decls.html", index))
        val out = pretty(ctx, index, index.first(), HashMap(), true)
        assertFalse(out.contains("#Token-IDENT"), "identifiers still link to the generic token page: [$out]")
        assertTrue(
            out.contains(Regex("href=\"decls.html#TACLET-getOfSeq2Map\"[^>]*>getOfSeq2Map<")),
            "taclet name does not link to its defining entity: [$out]",
        )
        assertTrue(
            out.contains(Regex("href=\"decls.html#FUNCTION-mapGet\"[^>]*>mapGet<")),
            "function name does not link to its defining entity: [$out]",
        )
    }

    @Test
    fun `generic function parameters render as angle brackets`() {
        val out = prettyDeclFile("decls.key")
        assertTrue(out.contains(Regex("""\n\s*T ident<T>\(T\);""")), "generic func decl broken: [$out]")
    }

    @Test
    fun `func decl has spaces between type, name and args`() {
        val out = prettyDeclFile("decls.key")
        assertTrue(out.contains("any mapGet(Map, any);"), "func decl broken: [$out]")
    }

    @Test
    fun `generic sort args render as angle brackets without spaces`() {
        val out = prettyDeclFile("decls.key")
        assertTrue(out.contains("instance<Map>(x)"), "formal sort args broken: [$out]")
        assertTrue(out.contains("cast<Map>(x)"), "formal sort args broken: [$out]")
        assertFalse(out.contains("<[Map]"), "raw <[ ]> leaked")
    }

    @Test
    fun `if-then-else clauses are on separate indented lines`() {
        val out = prettyDeclFile("decls.key")
        assertTrue(out.contains(Regex("""\n\s+\\then\(""")), "then not on own line: [$out]")
        assertTrue(out.contains(Regex("""\n\s+\\else\(""")), "else not on own line: [$out]")
    }
}
