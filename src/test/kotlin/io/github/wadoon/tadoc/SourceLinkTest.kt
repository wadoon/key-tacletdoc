package io.github.wadoon.tadoc

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class SourceLinkTest {
    @Test
    fun `rule files inside the key resources map to github blob links`() {
        assertEquals(
            "https://github.com/KeYProject/key/blob/main/key.core/src/main/resources/de/uka/ilkd/key/proof/rules/sequence/seq.key#L17",
            keySourceLink("/de/uka/ilkd/key/proof/rules/sequence/seq.key", 17),
        )
        assertEquals(
            "https://github.com/KeYProject/key/blob/main/key.core/src/main/resources/de/uka/ilkd/key/proof/rules/map.key#L291",
            keySourceLink("de/uka/ilkd/key/proof/rules/map.key", 291),
        )
    }

    @Test
    fun `foreign source files are not linked`() {
        assertNull(keySourceLink("src/test/resources/rules/map.key", 13))
        assertNull(keySourceLink("", 1))
    }
}
