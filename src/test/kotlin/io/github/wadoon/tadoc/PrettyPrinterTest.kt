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
import java.nio.file.Files
import kotlin.io.path.writeText

class PrettyPrinterTest {
    private fun prettySource(src: String): String {
        val f = Files.createTempFile("tadoc-pp", ".key")
        f.writeText(src)
        val index = Index()
        val lexer = JavaKeYLexer(CharStreams.fromString(""))
        (0..lexer.vocabulary.maxTokenType)
            .filter { lexer.vocabulary.getLiteralName(it) != null }
            .forEach { t -> lexer.vocabulary.getSymbolicName(t)?.let { n -> index += Symbol.token(n, t) } }
        val ctx = ParsingFacade.getParseRuleContext(ParsingFacade.parseFile(f))
        ctx.accept(Indexer("test.html", index))
        val current = index.first { it.type == Symbol.Type.TACLET }
        return pretty(ctx, index, current, HashMap())
    }

    @Test
    fun `clause layout - find on own indented line`() {
        val out = prettySource("""\rules { t1 { \find(a = b); \heuristics(simplify_int); } }""")
        assertTrue(out.contains(Regex("""\n\s+\\find""")), "find clause line: $out")
        assertTrue(out.contains(Regex("""\n\s+\\heuristics""")), "heuristics clause line: $out")
    }

    @Test
    fun `replacewith clause renders`() {
        val out = prettySource("""\rules { t1 { \find(i = j); \replacewith(k = l); \heuristics(simplify_int); } }""")
        assertTrue(out.contains("\\replacewith"))
        assertTrue(out.contains("k = l"))
    }

    @Test
    fun `no space before closers and commas`() {
        val out = prettySource("""\rules { t1 { \find(f(a, b)); \heuristics(simplify_int); } }""")
        assertFalse(out.contains(" )"), out)
        assertFalse(out.contains(" ,"), out)
        assertFalse(out.contains("( "), out)
    }

    @Test
    fun `braced boolean literal pair does not crash`() {
        val out = prettySource("""\functions { Free g{true,true}(boolean); }""")
        assertTrue(out.contains("g"))
    }

    @Test
    fun `schema variables keep their span`() {
        val out = prettySource("""\rules { t1 { \find(#se1 = #se2); \heuristics(simplify_int); } }""")
        assertTrue(out.contains("""class="schema-variable""""), out)
    }

    @Test
    fun `java in modality - one statement per line`() {
        val out =
            prettySource(
                """\rules { t1 { \find(\modality{#allmodal}{.. #loc = #se; #x = #y; ..} (true));
                    | \heuristics(simplify_int); } }""".trimMargin(),
            )
        assertTrue(out.contains("#loc := #se;"), out)
        assertTrue(out.contains("#x = #y;"), out)
        assertFalse(out.contains("; #x"), out)
    }
}
