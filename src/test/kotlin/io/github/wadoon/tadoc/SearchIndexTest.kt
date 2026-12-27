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

import de.uka.ilkd.key.nparser.ParsingFacade
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.nameWithoutExtension

class SearchIndexTest {
    private fun indexedMap(): Index {
        val path = Path.of("src/test/resources/map.key")
        val ctx = ParsingFacade.getParseRuleContext(ParsingFacade.parseFile(path))
        val index = Index()
        ctx.accept(Indexer(path.nameWithoutExtension + ".html", index))
        return index
    }

    @Test
    fun `search index contains function and sort entries with page`() {
        val dir = Files.createTempDirectory("tadoc").toFile()
        writeSearchIndex(dir, indexedMap())
        val json = File(dir, "search.json").readText()
        assertTrue(json.contains("\"name\":\"mapGet\""))
        assertTrue(json.contains("\"type\":\"FUNCTION\""))
        assertTrue(json.contains("\"page\":\"map.html\""))
        assertTrue(json.contains("\"name\":\"Free\""))
        assertTrue(json.contains("\"type\":\"SORT\""))
    }

    @Test
    fun `json escapes quotes and backslashes`() {
        assertEquals("a\\\"b\\\\c\\n", jsonEscape("a\"b\\c\n"))
    }

    @Test
    fun `external token symbols use full href without anchor`() {
        val entry = searchJsonEntry(Symbol.token("FIND", 0))
        assertTrue(entry.contains("\"page\":\"https://keyproject.github.io/key-docs/user/language/key-grammar/\""))
        assertTrue(entry.contains("\"anchor\":\"Token-FIND\""))
    }
}
