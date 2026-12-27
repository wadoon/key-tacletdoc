package io.github.wadoon.tadoc

import org.junit.jupiter.api.Test
import java.nio.file.Files

class GenDump {
    @Test
    fun dump() {
        val dir = Files.createTempDirectory("tadoc-gd").toFile()
        Tadoc.main(arrayOf("-o", dir.absolutePath, "src/test/resources/map.key"))
        val html = java.io.File(dir, "map.html").readText()
        java.nio.file.Files.writeString(java.nio.file.Path.of("build/gen-map.html"), html)
    }
}
