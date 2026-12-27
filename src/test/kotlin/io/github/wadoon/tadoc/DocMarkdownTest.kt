package io.github.wadoon.tadoc

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File
import java.nio.file.Files

class DocMarkdownTest {
    private fun generateSeq(): String {
        val dir = Files.createTempDirectory("tadoc-doc").toFile()
        Tadoc.main(arrayOf("-o", dir.absolutePath, "src/test/resources/rules/sequence/seq.key"))
        return File(dir, "seq.html").readText()
    }

    @Test
    fun `indented doc comment lines render as paragraphs, not code blocks`() {
        val html = generateSeq()
        val i = html.indexOf("id=\"FUNCTION-seqDef\"")
        val section = html.substring(i, minOf(html.length, i + 3000))
        assertTrue(
            section.contains("<p>This function binds an integer variable"),
            "doc comment lost: [${
                section.substringAfter("markdown").take(200)
            }]",
        )
        assertFalse(
            section.contains("<code>    The sequence"),
            "indented continuation lines became a code block",
        )
    }

    @Test
    fun `dedent strips the common indentation of continuation lines`() {
        assertEquals(
            "first\nsecond\nthird",
            dedentDoc("first\n    second\n    third"),
        )
        assertEquals(
            "a\n\nb",
            dedentDoc("a\n\n  b"),
        )
        assertEquals("no change", dedentDoc("no change"))
    }
}
