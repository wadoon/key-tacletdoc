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

import de.uka.ilkd.key.nparser.JavaKeYParser
import de.uka.ilkd.key.nparser.JavaKeYParserBaseVisitor
import java.io.File
import java.util.concurrent.TimeUnit

fun execute(vararg args: String): String {
    // App.putln(args.joinToString(" "))
    val pb =
        ProcessBuilder(args.toList())
            .redirectErrorStream(true)
            .redirectOutput(ProcessBuilder.Redirect.PIPE)
    val p = pb.start()
    p.waitFor(1, TimeUnit.SECONDS)
    return p.inputStream.reader().readText()
}

val GIT_VERSION by lazy {
    execute("git", "describe", "--all")
}

class Indexer(
    val self: String,
    val index: Index,
) : JavaKeYParserBaseVisitor<Unit>() {
    override fun visitFile(ctx: JavaKeYParser.FileContext) {
        index += Symbol.file(self, ctx)
        super.visitFile(ctx)
    }

    override fun visitOne_sort_decl(ctx: JavaKeYParser.One_sort_declContext) {
        ctx.parametric_sort_decl()?.let { p ->
            index += Symbol.sort(self, p.simple_ident_dots().text, p)
            return
        }
        for (name in ctx.sortIds.simple_ident_dots_with_docs()) {
            index += Symbol.sort(self, name.text, name)
        }
    }

    override fun visitFunc_decl(ctx: JavaKeYParser.Func_declContext) {
        index += Symbol.function(self, ctx.func_name.text, ctx)
    }

    override fun visitTransform_decl(ctx: JavaKeYParser.Transform_declContext) {
        index += Symbol.transformer(self, ctx.trans_name.text, ctx)
    }

    override fun visitPred_decl(ctx: JavaKeYParser.Pred_declContext) {
        index += Symbol.predicate(self, ctx.pred_name.text, ctx)
    }

    override fun visitTaclet(ctx: JavaKeYParser.TacletContext) {
        index += Symbol.taclet(self, ctx.name.text, ctx)
    }

    override fun visitChoice(ctx: JavaKeYParser.ChoiceContext) {
        index += Symbol.choiceCategory(self, ctx.category.text)
        ctx.optionDecl().forEach { co ->
            index += Symbol.choiceOption(self, ctx.category.text, co.IDENT.text, co)
        }
    }

    override fun visitRuleset_decls(ctx: JavaKeYParser.Ruleset_declsContext) {
        ctx.id.forEach {
            index += Symbol.ruleset(it.text, self, it)
        }
    }

    override fun visitOne_contract(ctx: JavaKeYParser.One_contractContext) {
        index += Symbol.contract(ctx.contractName.text, self, ctx)
    }

    override fun visitOne_invariant(ctx: JavaKeYParser.One_invariantContext) {
        index += Symbol.invariant(ctx.invName.text, self, ctx)
    }

    override fun visitDatatype_decl(ctx: JavaKeYParser.Datatype_declContext) {
        index += Symbol.datatype(self, ctx.name.text, ctx)
        index += Symbol.sort(self, ctx.name.text, ctx)
    }

    override fun visitDatatype_constructor(ctx: JavaKeYParser.Datatype_constructorContext) {
        index += Symbol.function(self, ctx.name.text, ctx)
    }
}

/**
 * Represents a link to an entry.
 */
open class Symbol(
    val displayName: String,
    val url: String,
    val target: String = displayName,
    val type: Type,
    val ctx: Any? = null,
    /** Short description (e.g. first sentence) shown as link tooltip. */
    val title: String? = null,
) {
    open val anchor
        get() = "$type-$target"
    open val href
        get() = "$url#$anchor"

    enum class Type(
        val navigationTitle: String,
    ) {
        CATEGORY("Choice categories"),
        OPTION("Choice options"),
        SORT("Sorts"),
        PREDICATE("Predicates"),
        FUNCTION("Functions"),
        TRANSFORMER("Transformers"),
        META_CONSTRUCT("Meta-Constructs"),
        RULESET("Rulesets"),
        TACLET("Taclets"),
        CONTRACT("Contracts"),
        INVARIANT("Invariants"),
        FILE("Files"),
        TOKEN("Keyword"),
        EXTERNAL("ext"),
        DATATYPE("Datatypes"),
        VARCOND("Variable Conditions"),
        SCRIPT_COMMAND("Script Commands"),
    }

    companion object {
        fun choiceCategory(
            page: String,
            cat: String,
            ctx: Any? = null,
        ): Symbol = Symbol(cat, page, cat, Type.CATEGORY, ctx)

        fun choiceOption(
            page: String,
            cat: String,
            option: String,
            ctx: Any? = null,
        ): Symbol = Symbol("$cat:$option", page, "$cat-$option", Type.OPTION, ctx)

        fun taclet(
            page: String,
            text: String,
            ctx: Any? = null,
        ) = Symbol(text, page, text, Type.TACLET, ctx)

        fun predicate(
            page: String,
            text: String,
            ctx: Any? = null,
        ) = Symbol(text, page, text, Type.PREDICATE, ctx)

        fun function(
            page: String,
            text: String,
            ctx: Any? = null,
        ) = Symbol(text, page, text, Type.FUNCTION, ctx)

        fun sort(
            page: String,
            text: String,
            ctx: Any? = null,
        ) = Symbol(text, page, type = Type.SORT, ctx = ctx)

        fun transformer(
            page: String,
            text: String,
            ctx: Any? = null,
        ) = Symbol(text, page, text.removePrefix("#"), Type.TRANSFORMER, ctx)

        fun file(
            self: String,
            ctx: Any? = null,
        ) = Symbol(self.replace(".html", ""), self, "root", Type.FILE, ctx)

        fun ruleset(
            name: String,
            page: String,
            ctx: Any? = null,
        ) = Symbol(name, page, name, Type.RULESET, ctx)

        fun token(
            display: String,
            tokenType: Int,
        ) = TokenSymbol(display, tokenType)

        fun external(
            url: String,
            anchor: String = "",
            ctx: Any? = null,
        ) = object : Symbol("", url, "", Type.EXTERNAL, ctx) {
            override val anchor: String = anchor
            override val href = url
        }

        fun contract(
            name: String,
            self: String,
            ctx: Any? = null,
        ) = Symbol(name, self, name, Type.CONTRACT, ctx)

        fun invariant(
            name: String,
            self: String,
            ctx: Any? = null,
        ) = Symbol(name, self, name, Type.INVARIANT, ctx)

        fun datatype(
            name: String,
            self: String,
            ctx: JavaKeYParser.Datatype_declContext,
        ) = Symbol(name, self, name, Type.DATATYPE, ctx)

        fun varcond(
            name: String,
            target: String,
            title: String? = null,
        ) = Symbol(name, "varcond.html", target, Type.VARCOND, title = title)
        fun scriptCommand(name: String, category: String?) = Symbol(name, "scripts.html", name, Type.SCRIPT_COMMAND)
    }

    override fun toString(): String =
        "Symbol(displayName='$displayName', url='$url', target='$target', type=$type, ctx=$ctx, anchor='$anchor', href='$href')"
}

class TokenSymbol(
    display: String,
    val tokenType: Int,
    title: String? = null,
) : Symbol(display, "tokens.html", display, Type.TOKEN, title = title) {
    // The token reference page anchors each token as Token-<NAME>.
    override val anchor: String
        get() = "Token-$displayName"

    override val href: String
        get() = "$url#$anchor"
}

typealias Index = ArrayList<Symbol>
typealias Usages = MutableList<Symbol>
typealias UsageIndex = MutableMap<Symbol, Usages>

fun UsageIndex.add(
    used: Symbol,
    where: Symbol,
) = computeIfAbsent(used) { it -> ArrayList(1024) }.add(where)

internal fun jsonEscape(s: String): String =
    buildString(s.length) {
        for (c in s) {
            when {
                c == '\\' -> append("\\\\")
                c == '"' -> append("\\\"")
                c == '\n' -> append("\\n")
                c == '\r' -> append("\\r")
                c == '\t' -> append("\\t")
                c < ' ' -> append("\\u%04x".format(c.code))
                else -> append(c)
            }
        }
    }

internal fun searchJsonEntry(s: Symbol): String {
    val external = s is TokenSymbol || s.type == Symbol.Type.EXTERNAL
    // page + "#" + anchor reconstructs the original href for externals too
    val category = if (external) "" else s.url.substringBefore(".html")
    return """{"name":"${jsonEscape(s.displayName)}","type":"${s.type.name}",""" +
        """"page":"${jsonEscape(s.url)}","anchor":"${jsonEscape(s.anchor)}","category":"${jsonEscape(category)}"}"""
}

fun writeSearchIndex(
    outputFolder: File,
    index: Index,
) {
    File(outputFolder, "search.json").bufferedWriter().use { out ->
        out.write("[")
        index.forEachIndexed { i, s ->
            if (i > 0) out.write(",\n")
            out.write(searchJsonEntry(s))
        }
        out.write("]")
    }
}
