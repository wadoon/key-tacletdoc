package io.github.wadoon.tadoc

/** Generation-time syntax highlighting for Java fenced code blocks in Markdown. */
object JavaHighlight {
    private val keywords =
        setOf(
            "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", "class", "const",
            "continue", "default", "do", "double", "else", "enum", "extends", "final", "finally", "float",
            "for", "goto", "if", "implements", "import", "instanceof", "int", "interface", "long", "native",
            "new", "package", "private", "protected", "public", "return", "short", "static", "strictfp",
            "super", "switch", "synchronized", "this", "throw", "throws", "transient", "try", "void",
            "volatile", "while", "var", "record", "sealed", "permits", "yield", "true", "false", "null",
        )

    private val fence =
        Regex("""<pre><code class="language-java">(.*?)</code></pre>""", RegexOption.DOT_MATCHES_ALL)

    private val operatorChars = "+-*/%=<>!&|^~?:.".toSet()

    fun highlightJavaBlocks(html: String): String =
        fence.replace(html) { m ->
            "<pre><code class=\"language-java\">" + highlight(unescape(m.groupValues[1])) + "</code></pre>"
        }

    private val rawPre = Regex("""<pre>(?!<code)(.*?)</pre>""", RegexOption.DOT_MATCHES_ALL)

    /** Raw HTML `<pre>` blocks from KeY Javadoc carry markdown inline-code backticks
     * around `{@code ...}`; drop lone backtick lines and highlight the block. */
    fun highlightPreBlocks(html: String): String =
        rawPre.replace(html) { m ->
            val src =
                unescape(m.groupValues[1])
                    .lines()
                    .filterNot { it.trim() == "`" }
                    .joinToString("\n")
                    .trim('\n')
            "<pre><code class=\"language-java\">" + highlight(src) + "</code></pre>"
        }

    private fun unescape(s: String): String =
        s.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
            .replace("&#39;", "'").replace("&#x27;", "'").replace("&amp;", "&")

    private fun esc(s: String): String =
        s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    private fun span(cls: String, text: String): String = "<span class=\"$cls\">${esc(text)}</span>"

    fun highlight(src: String): String {
        val out = StringBuilder(src.length + 64)
        var i = 0
        val n = src.length
        while (i < n) {
            val c = src[i]
            when {
                c == '/' && i + 1 < n && src[i + 1] == '/' -> {
                    var j = i
                    while (j < n && src[j] != '\n') j++
                    out.append(span("hl-comment", src.substring(i, j)))
                    i = j
                }
                c == '/' && i + 1 < n && src[i + 1] == '*' -> {
                    val end = src.indexOf("*/", i + 2)
                    val j = if (end < 0) n else end + 2
                    out.append(span("hl-comment", src.substring(i, j)))
                    i = j
                }
                c == '"' && src.startsWith("\"\"\"", i) -> {
                    val end = src.indexOf("\"\"\"", i + 3)
                    val j = if (end < 0) n else end + 3
                    out.append(span("hl-string", src.substring(i, j)))
                    i = j
                }
                c == '"' || c == '\'' -> {
                    var j = i + 1
                    while (j < n && src[j] != c) {
                        if (src[j] == '\\') j++
                        j++
                    }
                    if (j < n) j++
                    out.append(span("hl-string", src.substring(i, j)))
                    i = j
                }
                c == '@' && i + 1 < n && (src[i + 1].isLetter() || src[i + 1] == '_') -> {
                    var j = i + 1
                    while (j < n && (src[j].isLetterOrDigit() || src[j] == '_' || src[j] == '.')) j++
                    out.append(span("hl-annotation", src.substring(i, j)))
                    i = j
                }
                c.isDigit() || (c == '.' && i + 1 < n && src[i + 1].isDigit()) -> {
                    var j = i
                    while (j < n && (src[j].isLetterOrDigit() || src[j] == '_' || src[j] == '.')) j++
                    out.append(span("hl-number", src.substring(i, j)))
                    i = j
                }
                c.isLetter() || c == '_' || c == '$' -> {
                    var j = i
                    while (j < n && (src[j].isLetterOrDigit() || src[j] == '_' || src[j] == '$')) j++
                    val word = src.substring(i, j)
                    when {
                        word in keywords -> out.append(span("hl-keyword", word))
                        word[0].isUpperCase() -> out.append(span("hl-type", word))
                        else -> out.append(esc(word))
                    }
                    i = j
                }
                c in operatorChars -> {
                    var j = i
                    while (j < n && src[j] in operatorChars) j++
                    out.append(span("hl-operator", src.substring(i, j)))
                    i = j
                }
                else -> {
                    out.append(esc(c.toString()))
                    i++
                }
            }
        }
        return out.toString()
    }
}
