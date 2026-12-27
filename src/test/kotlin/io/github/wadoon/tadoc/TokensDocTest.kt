package io.github.wadoon.tadoc

import org.junit.jupiter.api.Assertions.assertEquals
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
