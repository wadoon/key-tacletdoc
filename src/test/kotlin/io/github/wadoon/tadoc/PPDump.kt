package io.github.wadoon.tadoc

import de.uka.ilkd.key.nparser.JavaKeYLexer
import de.uka.ilkd.key.nparser.ParsingFacade
import io.github.wadoon.pp.Engine
import io.github.wadoon.pp.State
import io.github.wadoon.pp.StatefulPrintWriter
import org.antlr.v4.runtime.CharStreams
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path

class PPDump {
    @Test
    fun dump() {
        val f = Path.of("src/test/resources/rules/javaRules.key")
        val index = Index()
        val lexer = JavaKeYLexer(CharStreams.fromString(""))
        (0..lexer.vocabulary.maxTokenType)
            .filter { lexer.vocabulary.getLiteralName(it) != null }
            .forEach { t -> lexer.vocabulary.getSymbolicName(t)?.let { n -> index += Symbol.token(n, t) } }
        val ctx = ParsingFacade.getParseRuleContext(ParsingFacade.parseFile(f))
        ctx.accept(Indexer("javaRules.html", index))
        val sym = index.first { it.type == Symbol.Type.TACLET && it.displayName == "assignment" }
        val taclet = sym.ctx as de.uka.ilkd.key.nparser.JavaKeYParser.TacletContext
        val ppd = PrettyPrinterDoc(index, sym, true, true, HashMap())
        val o = (sym.ctx as de.uka.ilkd.key.nparser.JavaKeYParser.TacletContext)
        val rw = o.goalspecs().goalspecwithoption(0).goalspec().rwObj
        fun flatAt(d: io.github.wadoon.pp.Document, w: Int): Boolean {
            val sw = java.io.StringWriter()
            Engine.prettyQ(d, StatefulPrintWriter(sw, State(w, 0.9)), 0, false)
            return !sw.toString().contains('\n')
        }
        val term = rw.o.accept(ppd)
        println("term flat@100=" + flatAt(term, 100) + " flat@400=" + flatAt(term, 400))
        println("term len=" + term.toString().length)
        val out = pretty(ctx, index, index.first(), HashMap(), true)
        Files.writeString(Path.of("build/pp-out.html"), out)
    }
}

class PPDump2 {
    @Test
    fun dumpFind() {
        val f = Path.of("src/test/resources/rules/javaRules.key")
        val index = Index()
        val lexer = JavaKeYLexer(CharStreams.fromString(""))
        (0..lexer.vocabulary.maxTokenType)
            .filter { lexer.vocabulary.getLiteralName(it) != null }
            .forEach { t -> lexer.vocabulary.getSymbolicName(t)?.let { n -> index += Symbol.token(n, t) } }
        val ctx = ParsingFacade.getParseRuleContext(ParsingFacade.parseFile(f))
        ctx.accept(Indexer("javaRules.html", index))
        val sym = index.first { it.type == Symbol.Type.TACLET && it.displayName == "assignment" }
        val taclet = sym.ctx as de.uka.ilkd.key.nparser.JavaKeYParser.TacletContext
        val out = pretty(taclet, index, sym, HashMap(), true)
        println("OUT>>>")
        println(out.replace(Regex("<[^>]+>"), ""))
        println("<<<")
    }
}
