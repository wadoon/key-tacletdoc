package io.github.wadoon.tadoc

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MetaConstructsPageTest {
    private fun render(): String {
        val index = Index()
        val module = MetaConstructsDocModule(index, HashMap())
        val f = java.nio.file.Files.createTempFile("meta-constructs", ".html").toFile()
        module.page(f).manifest()
        return f.readText()
    }

    @Test
    fun `term-level meta-constructs render with hash-free anchors`() {
        val html = render()
        for (name in listOf("add", "sub", "mul", "div", "pow", "eq", "ShiftLeft")) {
            assertTrue(html.contains("id=\"META_CONSTRUCT-$name\""), "missing META_CONSTRUCT-$name")
        }
        assertTrue(!html.contains("id=\"META_CONSTRUCT-#"), "hash leaked into anchor")
        assertTrue(html.contains("Metaoperator for adding two integer literals"), "documentation missing")
        assertTrue(
            html.contains("https://javadoc.io/doc/org.key-project/key.core/3.0.0/de/uka/ilkd/key/rule/metaconstruct/arith/MetaAdd.html"),
            "missing Javadoc link for #add",
        )
        assertFalse(html.contains("id=\"META_CONSTRUCT-createObject\""), "program transformer on term page")
    }

    @Test
    fun `all term-level meta-constructs are covered`() {
        val index = Index()
        val module = MetaConstructsDocModule(index, HashMap())
        assertEquals(17, module.entries.size)
        module.addToIndex()
        val add = index.first { it.displayName == "#add" }
        assertEquals("meta-constructs.html", add.url)
        assertTrue(add.href.endsWith("#META_CONSTRUCT-add"), add.href)
        assertTrue(add.title?.startsWith("Metaoperator") == true, "title: ${add.title}")
    }
}
