package io.github.wadoon.tadoc

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.io.File

class KeyDocsTest {
    @Test
    fun `parseKeyDocs reads entries and ignores unknown fields`() {
        val json = """
            [{"name":"\\x","documentation":"doc","signatures":[{"parameters":[{"name":"a","type":"VARIABLE","description":"d"}],"negated":true}],"extraField":42}]
        """.trimIndent()
        val entries = parseKeyDocs(json)
        assertEquals(1, entries.size)
        val e = entries.single()
        assertEquals("\\x", e.name)
        assertEquals("doc", e.documentation)
        assertFalse(e.deprecated)
        assertTrue(e.aliases.isEmpty())
        val sig = e.signatures.single()
        assertTrue(sig.negated)
        val p = sig.parameters.single()
        assertEquals("a", p.name)
        assertEquals("VARIABLE", p.type)
        assertEquals("d", p.description)
        assertFalse(p.required)
        assertFalse(p.varargs)
    }

    @Test
    fun `bundled docs load all three reference files`() {
        val docs = KeyDocs.load(KeyDocsSource())
        assertEquals(58, docs.varconds.size)
        assertEquals(37, docs.scriptCommands.size)
        assertEquals(52, docs.transformers.size)
    }

    @Test
    fun `missing file names the file in the error`() {
        val ex = assertThrows<IllegalStateException> {
            KeyDocsSource(File("/nonexistent-key-docs")).read("varconds.json")
        }
        assertTrue(ex.message!!.contains("varconds.json"))
    }
}
