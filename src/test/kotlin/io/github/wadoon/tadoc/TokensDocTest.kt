package io.github.wadoon.tadoc

import de.uka.ilkd.key.nparser.JavaKeYLexer
import io.github.wadoon.tadoc.Symbol
import io.github.wadoon.tadoc.Index
import io.github.wadoon.tadoc.TokenSymbol
import io.github.wadoon.tadoc.TokenDocModule
import org.antlr.v4.runtime.CharStreams
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TokensDocTest {
    private val sampleMd =
        """
        # KeY Token Reference

        ## Taclet structure
        Clauses of a taclet.

        ### \find
        **Syntax:** `taclet { … \find(termorseq) … }`
        **Semantics:** The pattern the taclet matches.

        ### \nosuchtoken
        An unknown spelling.

        ## Terms
        Operators on terms.

        ### <=
        Comparison.
        """.trimIndent()

    private fun parse() =
        parseTokensDoc(sampleMd) { literal -> if (literal == "\\find") "FIND" else null }

    @Test
    fun `categories appear in document order`() {
        assertEquals(listOf("Taclet structure", "Terms"), parse().map { it.name })
    }

    @Test
    fun `entries resolve literal spellings to symbolic names`() {
        val cats = parse()
        val find = cats[0].entries.first { it.literal == "\\find" }
        assertEquals("FIND", find.symbolic)
        assertTrue(find.body.contains("Semantics"))
        assertTrue(cats[0].intro.contains("Clauses of a taclet"))
    }

    @Test
    fun `unknown spellings keep a null symbolic name`() {
        val unknown = parse()[0].entries.first { it.literal == "\\nosuchtoken" }
        assertNull(unknown.symbolic)
    }

    @Test
    fun `operator literals resolve the same way`() {
        val leq = parse()[1].entries.first { it.literal == "<=" }
        assertNull(leq.symbolic)
    }
}

class TokenIndexTest {
    @Test
    fun `described tokens get a title, placeholders do not`() {
        val index = Index()
        val lexer = JavaKeYLexer(CharStreams.fromString(""))
        (0..lexer.vocabulary.maxTokenType)
            .filter { lexer.vocabulary.getLiteralName(it) != null }
            .forEach { t -> lexer.vocabulary.getSymbolicName(t)?.let { n -> index += Symbol.token(n, t) } }
        val module = TokenDocModule(index, HashMap())
        module.addToIndex()
        val find = index.filterIsInstance<TokenSymbol>().first { it.displayName == "FIND" }
        assertEquals("tokens.html", find.url)
        assertTrue(find.href.endsWith("Token-FIND"))
        assertTrue(find.title?.startsWith("The pattern") == true, "title: ${find.title}")
        val leq = index.filterIsInstance<TokenSymbol>().firstOrNull { it.displayName == "LESSEQUAL" }
        assertTrue(leq == null || leq.title == null)
    }
}

class TokenAliasTest {
    @Test
    fun `spellings without lexer literals resolve through aliases`() {
        val resolve = literalToSymbolic()
        assertEquals("FORALL", resolve("\\forall"))
        assertEquals("MODALITY", resolve("\\modality"))
        assertEquals("OR", resolve("|"))
        assertEquals("AND", resolve("&"))
        assertEquals("NOT", resolve("!"))
        assertEquals("IMP", resolve("->"))
        assertEquals("EQV", resolve("<->"))
        assertEquals("SEQARROW", resolve("==>"))
        assertEquals("NOT_EQUALS", resolve("!="))
        assertEquals("LESSEQUAL", resolve("<="))
        assertEquals("GREATEREQUAL", resolve(">="))
        assertEquals("PARALLEL", resolve("||"))
        assertEquals("EMPTYBRACKETS", resolve("()"))
        assertEquals("OPENTYPEPARAMS", resolve("<["))
        assertEquals("CLOSETYPEPARAMS", resolve("]>"))
        assertEquals("DOTRANGE", resolve(".."))
        assertEquals("PRIMES", resolve("'"))
    }
}

class TokensPageTest {
    private fun renderedPage(md: String = sampleMd): String {
        val index = Index()
        val cats = parseTokensDoc(md, literalToSymbolic())
        val f = java.nio.file.Files.createTempFile("tokens", ".html").toFile()
        TokensPage(f, index, cats).manifest()
        return f.readText()
    }

    @Test
    fun `real reference describes every referenced token`() {
        val html = renderedPage(TokenDocModule(Index(), HashMap()).let { parseTokensDoc(
            TokenDocModule::class.java.getResourceAsStream("/docs/tokens.md")!!.use { it.readBytes().decodeToString() },
            literalToSymbolic()) })
        for ((_, sym) in referencedTokenSymbols()) {
            assertTrue(html.contains("id=\"Token-$sym\""), "missing anchor Token-$sym")
        }
        assertFalse(html.contains("Other tokens"), "every token should be described")
    }

    @Test
    fun `described tokens get their anchor and rendered body`() {
        val html = renderedPage()
        assertTrue(html.contains("id=\"Token-FIND\""))
        assertTrue(html.contains("The pattern the taclet matches"))
    }

    @Test
    fun `undescribed tokens get placeholder entries`() {
        val html = renderedPage()
        assertTrue(html.contains("id=\"Token-LESSEQUAL\""))
        assertTrue(html.contains("KeY grammar token"))
    }

    @Test
    fun `excluded tokens are not rendered`() {
        val html = renderedPage()
        assertFalse(html.contains("id=\"Token-WS\""))
        assertFalse(html.contains("id=\"Token-SL_COMMENT\""))
    }
}
