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

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path
import java.util.jar.JarEntry
import java.util.jar.JarOutputStream

class RuleFileCollectionTest {
    private fun jarWith(entries: List<String>): Path {
        val jar = Files.createTempFile("rules", ".jar")
        JarOutputStream(Files.newOutputStream(jar)).use { out ->
            entries.forEach { name ->
                out.putNextEntry(JarEntry(name))
                out.write("\\sorts { S; }\n".toByteArray())
                out.closeEntry()
            }
        }
        return jar
    }

    @Test
    fun `key files in subdirectories of the rules package are collected`() {
        val jar =
            jarWith(
                listOf(
                    "de/uka/ilkd/key/proof/rules/map.key",
                    "de/uka/ilkd/key/proof/rules/sequence/seq.key",
                    "de/uka/ilkd/key/proof/rules/heap/heap.key",
                    "de/uka/ilkd/key/proof/rules/notakey.txt",
                ),
            )
        val collected = collectAll(jar, "de/uka/ilkd/key/proof/rules")
        val names = collected.map { it.toString() }
        assertTrue(names.any { it.endsWith("map.key") }, "missing top-level rule file: $names")
        assertTrue(names.any { it.endsWith("sequence/seq.key") }, "missing nested rule file: $names")
        assertTrue(names.any { it.endsWith("heap/heap.key") }, "missing nested rule file: $names")
        assertEquals(3, collected.toList().size, "non-.key entries must be skipped: $names")
    }
}
