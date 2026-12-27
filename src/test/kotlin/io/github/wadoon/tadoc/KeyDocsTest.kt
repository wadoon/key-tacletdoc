package io.github.wadoon.tadoc

import io.github.wadoon.tadoc.scripts.ScriptDocModule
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

    @Test
    fun `malformed json names the file in the error`() {
        val dir = java.nio.file.Files.createTempDirectory("keydocs-bad").toFile()
        File(dir, "varconds.json").writeText("{ this is not json")
        File(dir, "script-commands.json").writeText("[]")
        File(dir, "code-transformers.json").writeText("[]")
        val ex = assertThrows<IllegalStateException> { KeyDocs.load(KeyDocsSource(dir)) }
        assertTrue(ex.message!!.contains("varconds.json"), "error lacks file name: ${ex.message}")
    }
}

class VarcondJsonPageTest {
    private fun render(): String {
        val index = Index()
        val module = VarcondDocModule(index, HashMap())
        val f = java.nio.file.Files.createTempFile("varcond", ".html").toFile()
        module.page(f).manifest()
        return f.readText()
    }

    @Test
    fun `varconds render from bundled json`() {
        val html = render()
        assertTrue(html.contains("id=\"VARCOND-_NOTFREEIN\""), "missing notFreeIn anchor")
        assertTrue(html.contains("id=\"VARCOND-_APPLYUPDATEONRIGID\""))
        assertTrue(html.contains("Class contains a pair of SchemaVariables"))
        assertTrue(
            html.contains(
                "https://javadoc.io/doc/org.key-project/key.core/3.0.0/de/uka/ilkd/key/rule/conditions/ContainsAssignmentCondition.html#%3Cinit%3E(org.key_project.logic.op.sv.SchemaVariable,boolean)",
            ),
            "missing constructor Javadoc link for containsAssignment",
        )
    }

    @Test
    fun `negated signatures show the not variant`() {
        val html = render()
        val text = html.replace(Regex("<[^>]+>"), "")
        assertTrue(html.contains("\\not\\containsAssignment"), "negated variant missing")
        assertTrue(text.contains("\\containsAssignment(x: VARIABLE)"), "signature syntax broken")
        assertTrue(text.contains("\\not\\containsAssignment(x: VARIABLE)"), "negated signature syntax broken")
        assertFalse(html.contains("negated</code>"), "constructor pseudo-parameter rendered")
        assertTrue(
            html.contains("https://javadoc.io/doc/org.key-project/key.core/3.0.0/de/uka/ilkd/key/nparser/varexp/ArgumentType.html#VARIABLE"),
            "parameter type not linked to Javadoc",
        )
    }

    @Test
    fun `varcond symbols point to the page with a tooltip`() {
        val index = Index()
        VarcondDocModule(index, HashMap()).addToIndex()
        val s = index.first { it.displayName == "\\notFreeIn" }
        assertEquals("varcond.html", s.url)
        assertTrue(s.href.endsWith("#VARCOND-_NOTFREEIN"), s.href)
        assertTrue(s.title?.startsWith("Class contains a pair") == true, "title: ${s.title}")
    }
}

class ScriptJsonPageTest {
    private fun render(): String {
        val index = Index()
        val module = ScriptDocModule(index, HashMap())
        val f = java.nio.file.Files.createTempFile("scripts", ".html").toFile()
        module.page(f).manifest()
        return f.readText()
    }

    @Test
    fun `commands render grouped by category with anchors`() {
        val html = render()
        assertTrue(html.contains("id=\"SCRIPT_COMMAND-auto\""), "missing auto anchor")
        assertTrue(html.contains("id=\"SCRIPT_COMMAND-echo\""))
        for (cat in listOf("Control", "Fundamental", "Internal", "JML")) {
            assertTrue(html.contains(">${cat}<") || html.contains(cat), "missing category $cat")
        }
        assertTrue(html.contains("The message to be printed"), "parameter description missing")
        assertTrue(Regex("<code>echo message: String</code>").containsMatchIn(html), "synopsis missing")
        assertTrue(html.contains("AutoCommand invokes the automatic strategy"))
    }

    @Test
    fun `all script commands are rendered and indexed`() {
        val html = render()
        for (name in listOf("exit", "focus", "leave", "let", "javascript")) {
            assertTrue(html.contains("id=\"SCRIPT_COMMAND-$name\""), "missing section $name")
        }
        assertTrue(html.contains("[all]"), "flag argument not bracketed: synopsis")
        val section = html.substringAfter("id=\"SCRIPT_COMMAND-tryclose\"").substringBefore("</section>")
        assertTrue(section.contains("branch: String"), "positional before options: $section")
    }

    @Test
    fun `deprecated commands are marked`() {
        val html = render()
        val section = html.substringAfter("id=\"SCRIPT_COMMAND-axiom\"").substringBefore("</section>")
        assertTrue(section.contains("Deprecated", ignoreCase = true), "axiom lacks deprecated marker")
        val echo = html.substringAfter("id=\"SCRIPT_COMMAND-echo\"").substringBefore("</section>")
        assertFalse(echo.contains("Deprecated"), "echo is not deprecated")
    }

    @Test
    fun `command symbols are indexed`() {
        val index = Index()
        ScriptDocModule(index, HashMap()).addToIndex()
        val auto = index.first { it.displayName == "auto" }
        assertEquals("scripts.html", auto.url)
        assertTrue(auto.href.endsWith("SCRIPT_COMMAND-auto"), auto.href)
    }
}

class TransformersPageTest {
    private fun render(): String {
        val index = Index()
        val module = TransformersDocModule(index, HashMap())
        val f = java.nio.file.Files.createTempFile("transformers", ".html").toFile()
        module.page(f).manifest()
        return f.readText()
    }

    @Test
    fun `transformers render with hash-free anchors`() {
        val html = render()
        assertTrue(html.contains("id=\"TRANSFORMER-addCast\""), "missing addCast anchor")
        assertTrue(!html.contains("id=\"TRANSFORMER-#"), "hash leaked into anchor")
        assertTrue(html.contains("#addCast"))
        assertTrue(html.contains("casts the first sub-term"))
        val text = html.replace(Regex("<[^>]+>"), "")
        assertTrue(
            text.contains("#unwindLoop(loop: SchemaVariable, innerLabel: SchemaVariable, outerLabel: LoopStatement)"),
            "qualified parameter types not simplified",
        )
        assertTrue(
            html.contains("https://javadoc.io/doc/org.key-project/key.core/3.0.0/de/uka/ilkd/key/java/ast/statement/LoopStatement.html"),
            "parameter type not linked to Javadoc",
        )
    }

    @Test
    fun `all code transformers resolve a Javadoc class link`() {
        val entries = KeyDocs.load(KeyDocsSource()).transformers
        val missing = entries.filter { JavadocLinks.transformerUrl(it.name) == null }.map { it.name }
        assertTrue(missing.isEmpty(), "missing Javadoc links: $missing")
        assertTrue(
            render().contains(
                "https://javadoc.io/doc/org.key-project/key.core/3.0.0/de/uka/ilkd/key/rule/metaconstruct/UnwindLoop.html#%3Cinit%3E(org.key_project.logic.op.sv.SchemaVariable,org.key_project.logic.op.sv.SchemaVariable,de.uka.ilkd.key.java.ast.statement.LoopStatement)",
            ),
            "transformers page lacks constructor Javadoc link for #unwindLoop",
        )
    }

    @Test
    fun `transformer symbols link to the page`() {
        val index = Index()
        TransformersDocModule(index, HashMap()).addToIndex()
        val s = index.first { it.displayName == "#addCast" }
        assertEquals("transformers.html", s.url)
        assertTrue(s.href.endsWith("#TRANSFORMER-addCast"), s.href)
        assertTrue(s.title?.startsWith("Metaoperator") == true, "title: ${s.title}")
    }
}
