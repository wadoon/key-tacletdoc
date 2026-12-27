package io.github.wadoon.tadoc

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class JavaHighlightTest {
    private fun renderFence(code: String, lang: String = "java"): String =
        Markdown.render("```$lang\n$code\n```")

    @Test
    fun `java fenced blocks get highlighted server-side`() {
        val html =
            renderFence(
                """
                // comment
                public class Foo extends Bar {
                    @Override
                    int x = 42 + 1;
                    String s = "hello";
                    char c = 'a';
                }
                """.trimIndent(),
            )
        assertTrue(html.contains("<span class=\"hl-keyword\">public</span>"), html)
        assertTrue(html.contains("<span class=\"hl-keyword\">class</span>"), html)
        assertTrue(html.contains("<span class=\"hl-type\">Foo</span>"), html)
        assertTrue(html.contains("<span class=\"hl-comment\">// comment</span>"), html)
        assertTrue(html.contains("<span class=\"hl-number\">42</span>"), html)
        assertTrue(html.contains("<span class=\"hl-string\">&quot;hello&quot;</span>") || html.contains("<span class=\"hl-string\">\"hello\"</span>"), html)
        assertTrue(html.contains("hl-annotation"), html)
    }

    @Test
    fun `java fence preserves escaping and generics`() {
        val html = renderFence("List<String> xs = new ArrayList<>();")
        val text = html.replace(Regex("<[^>]+>"), "").replace("&lt;", "<").replace("&gt;", ">")
        assertTrue(text.contains("List<String> xs = new ArrayList<>();"), html)
        assertFalse(html.contains("<String>"), "raw angle brackets leaked")
    }

    @Test
    fun `other languages and inline code stay untouched`() {
        val html = Markdown.render("```text\npublic class Foo {}\n```")
        assertFalse(html.contains("hl-keyword"), html)
        val inline = Markdown.render("use `public` here")
        assertFalse(inline.contains("hl-keyword"), inline)
        assertTrue(Markdown.render("```java\nint x = 1;\n```").contains("<pre><code class=\"language-java\">"))
    }
}
