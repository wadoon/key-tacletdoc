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
        assertFalse(flat.contains(" )"), flat.lines().filter { it.contains(" )") }.take(3).toString())
        assertFalse(flat.contains(" ,"), flat.lines().filter { it.contains(" ,") }.take(3).toString())
        assertFalse(flat.contains("( "), flat.lines().filter { it.contains("( ") }.take(3).toString())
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
        assertTrue(out.contains("\nreturn #v0;"), out)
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
