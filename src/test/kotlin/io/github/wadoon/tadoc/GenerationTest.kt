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

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File
import java.nio.file.Files

class GenerationTest {
    private fun generate(): File {
        val dir = Files.createTempDirectory("tadoc-gen").toFile()
        Tadoc.main(arrayOf("-o", dir.absolutePath, "src/test/resources/map.key"))
        return dir
    }

    @Test
    fun `pages carry search box, results div and script`() {
        val html = File(generate(), "index.html").readText()
        assertTrue(html.contains("""id="search""""))
        assertTrue(html.contains("""id="search-results""""))
        assertTrue(html.contains("""src="search.js?v="""))
    }

    @Test
    fun `search widget is labelled and exposes listbox semantics`() {
        val html = File(generate(), "index.html").readText()
        assertTrue(html.contains("""aria-label="Search symbols""""))
        assertTrue(html.contains("""role="combobox""""))
        assertTrue(html.contains("""role="listbox""""))
    }

    @Test
    fun `sidebar nav uses collapsible details groups`() {
        val html = File(generate(), "map.html").readText()
        assertTrue(html.contains("<details"))
        assertTrue(html.contains("<summary>"))
    }

    @Test
    fun `definitions have anchor permalinks and copy buttons`() {
        val html = File(generate(), "map.html").readText()
        assertTrue(html.contains("""class="anchor""""))
        assertTrue(html.contains("""button class="copy""""))
        assertTrue(html.contains("""href="#SORT-Free""""))
    }

    @Test
    fun `definition blocks preserve indentation`() {
        val css = File("src/main/resources/static/style.css").readText()
        assertTrue(css.contains("white-space: pre-wrap"), "definition blocks collapse indentation")
    }

    @Test
    fun `definitions are rendered by the doc printer`() {
        val html = File(generate(), "map.html").readText()
        assertTrue(
            html.contains("""class="paren-"""),
            "definitions lack pretty-printer paren spans",
        )
    }

    @Test
    fun `grammar token links target the integrated token reference`() {
        val html = File(generate(), "map.html").readText()
        assertTrue(html.contains("tokens.html#Token-"))
        assertTrue(!html.contains("key-docs/user/language/key-grammar"))
    }

    @Test
    fun `static assets are cache-busted`() {
        val html = File(generate(), "map.html").readText()
        assertTrue(html.contains(Regex("style\\.css\\?v=[0-9a-f]{8}")), "style.css not cache-busted")
        assertTrue(html.contains(Regex("search\\.js\\?v=[0-9a-f]{8}")), "search.js not cache-busted")
    }

    @Test
    fun `token reference page is generated and linked`() {
        val dir = generate()
        val tokens = File(dir, "tokens.html").readText()
        assertTrue(tokens.contains("id=\"Token-FIND\""))
        val html = File(dir, "map.html").readText()
        assertTrue(html.contains("tokens.html"), "nav missing token reference link")
    }

    @Test
    fun `every page lists all generated pages in the sidebar`() {
        val dir = generate()
        for (page in listOf("index.html", "map.html")) {
            val html = File(dir, page).readText()
            assertTrue(html.contains("sidebar-nav-pages"), "$page lacks the page list")
            assertTrue(html.contains("href=\"tokens.html\""), "$page does not link tokens.html in sidebar")
            assertTrue(html.contains("href=\"varcond.html\""), "$page does not link varcond.html in sidebar")
            assertTrue(html.contains("href=\"map.html#FILE-"), "$page does not link map.html in sidebar")
        }
    }

    @Test
    fun `token links resolve to anchors on the token page`() {
        val dir = generate()
        val tokens = File(dir, "tokens.html").readText()
        val ids =
            Regex("id=\"(Token-[^\"]+)\"").findAll(tokens).map { it.groupValues[1] }.toSet()
        for (page in dir.listFiles { f -> f.name.endsWith(".html") }!!) {
            for (m in Regex("href=\"tokens.html#(Token-[A-Za-z0-9_]+)\"").findAll(page.readText())) {
                assertTrue(m.groupValues[1] in ids, "${page.name} links dangling anchor ${m.groupValues[1]}")
            }
        }
    }

    @Test
    fun `search index contains token entries`() {
        val dir = generate()
        val search = File(dir, "search.json").readText()
        assertTrue(search.contains("\"page\":\"tokens.html\""))
        assertTrue(search.contains("\"anchor\":\"Token-FORALL\""), "alias-only token not indexed")
    }

    @Test
    fun `transformers page is generated and linked`() {
        val dir = generate()
        val page = File(dir, "transformers.html")
        assertTrue(page.isFile, "transformers.html not generated")
        assertTrue(page.readText().contains("id=\"TRANSFORMER-addCast\""))
        val search = File(dir, "search.json").readText()
        assertTrue(search.contains("\"page\":\"transformers.html\""))
        assertTrue(File(dir, "index.html").readText().contains("href=\"transformers.html\""))
    }

    @Test
    fun `meta-constructs page is generated and linked`() {
        val dir = generate()
        val page = File(dir, "meta-constructs.html")
        assertTrue(page.isFile, "meta-constructs.html not generated")
        val html = page.readText()
        assertTrue(html.contains("id=\"META_CONSTRUCT-add\""))
        assertTrue(html.contains("id=\"META_CONSTRUCT-sub\""))
        assertTrue(!html.contains("id=\"META_CONSTRUCT-#"))
        val search = File(dir, "search.json").readText()
        assertTrue(search.contains("\"page\":\"meta-constructs.html\""))
        assertTrue(File(dir, "index.html").readText().contains("href=\"meta-constructs.html\""))
    }

    @Test
    fun `documentation blocks get the orange bar from the stylesheet`() {
        val dir = generate()
        val css = File(dir, "style.css").readText()
        assertTrue(Regex("\\.doc\\s*\\{[^}]*border-left[^}]*orange").containsMatchIn(css), "style.css lacks .doc orange bar")
    }

    @Test
    fun `content width is bounded`() {
        val dir = generate()
        val css = File(dir, "style.css").readText()
        assertTrue(Regex("\\.content\\s*\\{[^}]*max-width").containsMatchIn(css), "style.css lacks .content max-width")
    }

    @Test
    fun `reference page links resolve to anchors`() {
        val dir = generate()
        val anchors = HashMap<String, Set<String>>()
        for (page in listOf("varcond.html", "scripts.html", "transformers.html", "meta-constructs.html")) {
            anchors[page] =
                Regex("id=\"([^\"]+)\"").findAll(File(dir, page).readText()).map { it.groupValues[1] }.toSet()
        }
        for (file in dir.listFiles { f -> f.name.endsWith(".html") }!!) {
            val html = file.readText()
            for (m in Regex("href=\"(varcond|scripts|transformers|meta-constructs)\\.html#([^\"]+)\"").findAll(html)) {
                val page = "${m.groupValues[1]}.html"
                assertTrue(m.groupValues[2] in anchors[page]!!, "${file.name} links dangling $page#${m.groupValues[2]}")
            }
        }
    }

    @Test
    fun `links in pretty-printed code are not underlined`() {
        val dir = generate()
        val css = File(dir, "style.css").readText()
        assertTrue(Regex("\\.raw code a\\.token\\s*\\{[^}]*text-decoration:\\s*none").containsMatchIn(css), "token links underlined")
        assertTrue(Regex("\\.raw code a:hover[^{]*\\{[^}]*text-decoration:\\s*none").containsMatchIn(css), "hover underlines token links")
    }

    @Test
    fun `keywords and names have distinct colours`() {
        val dir = generate()
        val css = File(dir, "style.css").readText()
        assertTrue(css.contains(".raw code .keyword a.token"), "keyword colour rule missing")
        assertTrue(css.contains("--color-keyword"), "keyword colour token missing")
        assertTrue(css.contains(".symbol.sort"), "sort colour rule missing")
        val html = File(dir, "map.html").readText()
        assertTrue(html.contains("class=\"symbol sort\""), "symbol classes not lowercase for CSS")
        assertTrue(html.contains("keyword"), "keyword tokens not classed")
    }

    @Test
    fun `sidebar links to the KeY Javadoc`() {
        val html = File(generate(), "index.html").readText()
        assertTrue(html.contains("href=\"https://javadoc.io/doc/org.key-project/key.core\""))
        assertTrue(html.contains(">Javadoc<"))
    }

    @Test
    fun `pages have no footer`() {
        val html = File(generate(), "map.html").readText()
        assertFalse(html.contains("class=\"footer\""))
        assertFalse(html.contains("writing-documentation"))
    }

    @Test
    fun `all in-page links resolve to anchors`() {
        val html = File(generate(), "map.html").readText()
        val ids = Regex("""id="([^"]+)"""").findAll(html).map { it.groupValues[1] }.toSet()
        val dangling =
            Regex("""href="map\.html#([^"]+)"""").findAll(html)
                .map { it.groupValues[1] }
                .filterNot(ids::contains)
                .toList()
        assertTrue(dangling.isEmpty(), "dangling anchors: $dangling")
    }
}
