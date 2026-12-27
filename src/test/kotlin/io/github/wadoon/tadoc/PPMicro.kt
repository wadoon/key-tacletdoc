package io.github.wadoon.tadoc

import io.github.wadoon.pp.*
import org.junit.jupiter.api.Test

class PPMicro {
    @Test
    fun semantics() {
        val sp = breakableSpace
        val g = group(string("aaa") + sp + string("bbb") + sp + string("ccc"))
        println("A=[" + Engine.pretty(g, 100, 0.9) + "]")
        val long = group(string("x".repeat(95)) + sp + string("yyy"))
        println("B=[" + Engine.pretty(long, 100, 0.9) + "]")
        val n = nest(2, group(string("ddd") + sp + string("eee")))
        println("C=[" + Engine.pretty(string("ab") + hardline + n, 100, 0.9) + "]")
        val sw = java.io.StringWriter()
        Engine.prettyQ(g, StatefulPrintWriter(sw, State(100, 0.9)), 0, false)
        println("D=[$sw]")
        val sw2 = java.io.StringWriter()
        Engine.prettyQ(g, StatefulPrintWriter(sw2, State(100, 0.9)), 0, true)
        println("E=[$sw2]")
        val fs = group(fancystring("<span class=\"token '\\find'\">\\find</span>", 5) + sp + string("yyy"))
        println("F=[" + Engine.pretty(fs, 100, 0.9) + "]")
        val fs2 = group(fancystring("<span>aaa</span>", 3) + sp + string("bbb"))
        println("G=[" + Engine.pretty(fs2, 100, 0.9) + "]")
        val fs3 = group(fancystring("<span>aaa</span>", 3) + sp + string("bbb"))
        println("H=[" + Engine.pretty(fs3, 100, 0.9) + "]")
        val lp = lparen
        val rp = rparen
        val hs = group(string("simplify_prog") + comma + breakableSpace + string("simplify_prog_subset"))
        val heur = string("\\heuristics") + lp + hs + rp
        println("I=[" + Engine.pretty(string("    ") + nest(4, heur), 100, 0.9) + "]")
        val hs2 = group(string("simplify_prog") + comma + breakableSpace + string("simplify_prog_subset"))
        println("J=[" + Engine.pretty(string("    ") + nest(4, string("\\heuristics") + lp + hs2 + rp), 100, 0.9) + "]")
    }
}
