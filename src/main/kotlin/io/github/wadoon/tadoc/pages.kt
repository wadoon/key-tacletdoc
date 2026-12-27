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
import io.github.wadoon.tadoc.Markdown.markdown
import kotlinx.html.*
import kotlinx.html.stream.appendHTML
import org.antlr.v4.runtime.ParserRuleContext
import org.antlr.v4.runtime.Token
import org.commonmark.ext.autolink.AutolinkExtension
import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.ext.ins.InsExtension
import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
import java.io.File
import java.nio.file.Path
import java.util.*
import kotlin.io.path.name
import kotlin.io.path.nameWithoutExtension

abstract class DefaultPage(
    val target: File,
    val pageTitle: String,
    val index: Index,
) : GenDocStep {
    var brandTitle: String = "KeY Logic Documentation"
    var tagLine: String = "Defined symbols in the KeY System"
    val self = target.name

    override fun prepare() {
    }

    override fun manifest() {
        target.bufferedWriter().use {
            it.appendHTML(true).html {
                head {
                    title(pageTitle)
                    styleLink("pure.min.css")
                    styleLink("grid-responsive-min.css")
                    styleLink("style.css?v=${staticVersion("style.css")}")
                    script(src = "search.js?v=${staticVersion("search.js")}") { defer = true }
                }
                body {
                    div("pure-g") {
                        id = "layout"
                        commonHeader(this)
                        div("content pure-u-1 pure-u-md-3-4") {
                            content(this)
                        }
                    }
                }
            }
        }
    }

    abstract fun content(div: DIV)

    open fun commonHeader(body: DIV) =
        body.div("sidebar pure-u-1 pure-u-md-1-4") {
            div("header") {
                h1("brand-title") { +brandTitle }
                h2("brand-tagline") { +tagLine }

                span { +"built from $GIT_VERSION · ${java.time.LocalDate.now()}" }

                input(type = InputType.search, name = "search") {
                    id = "search"
                    placeholder = "Search ( / )"
                    attributes["autocomplete"] = "off"
                    attributes["aria-label"] = "Search symbols"
                    attributes["role"] = "combobox"
                    attributes["aria-expanded"] = "false"
                    attributes["aria-controls"] = "search-results"
                }
                div {
                    id = "search-results"
                    attributes["role"] = "listbox"
                    attributes["aria-label"] = "Search results"
                }

                nav("nav") {
                    ul("nav-list") {
                        li("nav-item") {
                            a(classes = "pure-button", href = "index.html") { +"Startpage" }
                            a(classes = "pure-button", href = "tokens.html") { +"Token Reference" }
                            a(classes = "pure-button", href = "transformers.html") { +"Code Transformers" }
                            a(classes = "pure-button", href = "meta-constructs.html") { +"Meta-Constructs" }
                            a(classes = "pure-button", href = "usage.html") { +"Usage Index" }
                            a(classes = "pure-button", href = "https://key-project.org/docs/") { +"KeY Docs" }
                            a(classes = "pure-button", href = "https://javadoc.io/doc/org.key-project/key.core") { +"Javadoc" }
                        }
                    }
                }

                h3 { +"Overview" }
                nav("nav") {
                    ul("nav-list") {
                        navigation()
                    }
                }
            }
        }

    /** Static pages of the generator, always listed in the sidebar. */
    private val generatorPages =
        listOf(
            "index.html" to "Startpage",
            "tokens.html" to "Token Reference",
            "transformers.html" to "Code Transformers",
            "meta-constructs.html" to "Meta-Constructs",
            "varcond.html" to "Variable Conditions",
            "scripts.html" to "Proof Scripts",
            "usage.html" to "Usage Index",
        )

    open fun UL.navigation() {
        details {
            summary { +"Pages" }
            ul(classes = "sidebar-nav-pages") {
                generatorPages.forEach { (href, name) ->
                    li { a(href) { +name } }
                }
                index
                    .filter { it.type == Symbol.Type.FILE }
                    .sortedBy { it.displayName }
                    .forEach { f ->
                        li { a(f.href) { +f.displayName } }
                    }
            }
        }
        val cat =
            index
                .asSequence()
                .filter { it.url == self }
                .filter { it.type != Symbol.Type.FILE && it.type != Symbol.Type.EXTERNAL }
                .groupBy { it.type }
        cat.forEach { c ->
            details {
                if (c.value.any { it.href == self || it.url == self }) {
                    open = true
                }
                summary { +c.key.navigationTitle }
                ul {
                    c.value.sortedBy { it.displayName }.forEach {
                        li { a(it.href) { +it.displayName } }
                    }
                }
            }
        }
    }

}

class IndexPage(
    target: File,
    index: Index,
) : DefaultPage(target, "Index Page", index) {
    override fun content(div: DIV) {
        div.div {
            h1 { +"Index page" }
            Symbol.Type.entries.forEach {
                region(it)
            }
        }
    }

    fun DIV.region(title: Symbol.Type) {
        val types = index.filter { it.type == title }
        div("region") {
            h2 {
                id = title.name
                +title.navigationTitle
            }
            if (types.isNotEmpty()) {
                div("links") {
                    types.sortedBy { it.displayName }.forEach {
                        a(it.href, classes = it.javaClass.simpleName) { +it.displayName }
                        +" "
                    }
                }
            } else {
                div("no-entries") { +"No entry in this category" }
            }
        }
    }
}

class UsageIndexFile(
    target: File,
    index: Index,
    val usageIndex: UsageIndex,
) : DefaultPage(target, "Usage", index) {
    val usedItems =
        usageIndex.entries
            .groupBy { (a, _) -> a.type }
            .toList()
            .sortedBy { (a, _) -> a }

    override fun content(div: DIV) {
        div.div {
            h1 { +"Usage Index" }
            for ((category, usedSymbols) in usedItems) {
                region(category, usedSymbols)
            }
        }
    }

    private fun DIV.region(
        category: Symbol.Type,
        usedSymbols: List<MutableMap.MutableEntry<Symbol, MutableList<Symbol>>>,
    ) {
        h2("") {
            id = category.name
            +category.navigationTitle
        }
        section {
            usedSymbols
                .sortedBy { (a, _) -> a.displayName }
                .forEach { (used, where) ->
                    h3 {
                        a(href = used.href) {
                            id = used.anchor
                            +(used.displayName)
                        }
                    }
                    where
                        .sortedBy { it.displayName }
                        .distinctBy { it.href }
                        .forEach {
                            ul {
                                li {
                                    a(href = it.href, classes = "symbol ${it.type.name.lowercase()}") {
                                        +(it.displayName + " (${it.type}) ")
                                    }
                                }
                            }
                        }
                }
        }
    }

    override fun UL.navigation() {
        usedItems.forEach { (type, seq) ->
            li {
                a("#${type.name}") { +type.navigationTitle }
                ul {
                    seq
                        .sortedBy { (a, _) -> a.displayName }
                        .forEach { (used, _) ->
                            li { a(href = "#${used.anchor}", classes = used.type.name) { +(used.displayName) } }
                        }
                }
            }
        }
    }
}

/** Maps a rule file that is shipped inside the key.core resources to its
 * location on the main branch of the KeY GitHub repository; returns `null`
 * for sources that do not live in the KeY resources tree. */
/** Content hash of a bundled static asset, used as cache-busting version
 * parameter so browsers refetch changed assets after a redeployment. */
fun staticVersion(name: String): String =
    staticVersions.computeIfAbsent(name) { n ->
        val bytes =
            DocumentationFile::class.java.getResourceAsStream("/static/$n")?.use { it.readBytes() }
                ?: ByteArray(0)
        val digest = java.security.MessageDigest.getInstance("MD5").digest(bytes)
        digest.take(4).joinToString("") { "%02x".format(it) }
    }

private val staticVersions = HashMap<String, String>()

/** Removes the common leading indentation of all continuation lines, so that
 * doc comments written with deep indentation do not turn into markdown code
 * blocks. Blank lines and the first line are left untouched. */
fun dedentDoc(text: String): String {
    val lines = text.lines()
    val indent =
        lines
            .drop(1)
            .filter { it.isNotBlank() }
            .minOfOrNull { it.length - it.trimStart(' ').length } ?: 0
    if (indent == 0) return text
    return lines
        .mapIndexed { i, line ->
            when {
                i == 0 -> line
                line.isBlank() -> ""
                else -> line.drop(indent)
            }
        }.joinToString("\n")
}

fun keySourceLink(
    sourceName: String,
    line: Int,
): String? {
    val normalized = sourceName.removePrefix("/")
    return if (normalized.startsWith("de/uka/ilkd/key/")) {
        "https://github.com/KeYProject/key/blob/main/key.core/src/main/resources/$normalized#L$line"
    } else {
        null
    }
}

class DocumentationFile(
    target: File,
    val keyFile: Path,
    val ctx: JavaKeYParser.FileContext,
    index: Index,
    val usageIndex: UsageIndex,
) : DefaultPage(target, "${keyFile.nameWithoutExtension} -- Documentation", index) {
    override fun content(div: DIV) {
        div.h1 { +keyFile.name }

        ctx.DOC_COMMENT().forEach {
            div.markdown(it.symbol)
        }

        // small { +file.relativeTo(File(".").absoluteFile).toString() }
        ctx.accept(FileVisitor(self, div, index, usageIndex))
    }
}

class FileVisitor(
    val self: String,
    val tagConsumer: DIV,
    val index: Index,
    val usageIndex: UsageIndex,
) : JavaKeYParserBaseVisitor<Unit>() {
    private lateinit var symbol: Symbol
    override fun visitFile(ctx: JavaKeYParser.FileContext) {
        symbol = index.lookup(ctx)!!
        tagConsumer.div { id = symbol.anchor }
        super.visitFile(ctx)
    }

    override fun visitProblem(ctx: JavaKeYParser.ProblemContext?) {
        super.visitProblem(ctx)
    }

    override fun visitOne_include_statement(ctx: JavaKeYParser.One_include_statementContext) {
        tagConsumer.div { +"Requires: ${ctx.text}" }
        super.visitOne_include_statement(ctx)
    }

    override fun visitOne_include(ctx: JavaKeYParser.One_includeContext) {
        tagConsumer.div("include") { +"requires ${ctx.text}" }
    }

    override fun visitOptions_choice(ctx: JavaKeYParser.Options_choiceContext?) {
        super.visitOptions_choice(ctx)
    }

    override fun visitActivated_choice(ctx: JavaKeYParser.Activated_choiceContext?) {
        super.visitActivated_choice(ctx)
    }

    override fun visitOption_decls(ctx: JavaKeYParser.Option_declsContext?) {
        super.visitOption_decls(ctx)
    }

    override fun visitChoice(ctx: JavaKeYParser.ChoiceContext) {
        val catsym = index.lookup(ctx)
        tagConsumer.div("doc category") {
            h3 {
                id = catsym?.anchor ?: ""
                +ctx.category.text
            }

            ctx.maindoc.forEach { markdown(it) }

            printDefinition(ctx)

            ctx.optionDecl().forEachIndexed { i, co ->
                val optsym = index.lookup(co)
                div("doc option") {
                    h4 {
                        id = optsym?.anchor ?: ""
                        +co.IDENT.text
                    }
                    markdown(co.DOC_COMMENT)
                }
            }
        }
    }

    override fun visitSort_decls(ctx: JavaKeYParser.Sort_declsContext?) {
        tagConsumer.h2 {
            id = "sorts"
            +"Sorts"
        }
        super.visitSort_decls(ctx)
    }

    override fun visitOne_sort_decl(ctx: JavaKeYParser.One_sort_declContext) {
        for (s in ctx.sortIds.simple_ident_dots_with_docs()) {
            symbol = index.lookup(s)!!
            tagConsumer.div("doc sort") {
                h3("sort") {
                    withAnchor(symbol, s.text)
                }
                printDefinition(ctx)
            }
        }
    }

    private fun H3.withAnchor(symbol: Symbol, name: String) {
        id = symbol.anchor
        +name
        a("#${symbol.anchor}", classes = "anchor") { +"#" }
    }

    override fun visitTransform_decl(ctx: JavaKeYParser.Transform_declContext) {
        symbol = index.lookup(ctx)!!
        tagConsumer.div("doc transformer") {
            h3("transformer") {
                withAnchor(symbol, ctx.trans_name.text)
            }
            printDefinition(ctx)
        }
    }

    override fun visitTransform_decls(ctx: JavaKeYParser.Transform_declsContext?) {
        tagConsumer.h2 { +"Transformers" }
        super.visitTransform_decls(ctx)
    }

    override fun visitPred_decls(ctx: JavaKeYParser.Pred_declsContext?) {
        tagConsumer.h2 { +"Predicates" }
        super.visitPred_decls(ctx)
    }

    override fun visitPred_decl(ctx: JavaKeYParser.Pred_declContext) {
        symbol = index.lookup(ctx)!!
        tagConsumer.div("doc predicate") {
            h3("sort") {
                withAnchor(symbol, ctx.pred_name.text)
            }
            printDefinition(ctx)
        }
    }

    override fun visitFunc_decls(ctx: JavaKeYParser.Func_declsContext?) {
        tagConsumer.h2 { +"Functions" }
        super.visitFunc_decls(ctx)
    }

    override fun visitFunc_decl(ctx: JavaKeYParser.Func_declContext) {
        val symbol = index.lookup(ctx)
        tagConsumer.div("doc function") {
            h3 {
                id = symbol?.anchor ?: ""
                +ctx.func_name.text
                if (symbol != null) {
                    a("#${symbol.anchor}", classes = "anchor") { +"#" }
                }
            }
            markdown(ctx.DOC_COMMENT()?.symbol)
            printDefinition(ctx)
        }
    }

    override fun visitDatatype_decls(ctx: JavaKeYParser.Datatype_declsContext) {
        tagConsumer.h2 { +"Datatypes" }
        ctx.datatype_decl().forEach { visitDatatype_decl(it) }
    }

    override fun visitDatatype_decl(ctx: JavaKeYParser.Datatype_declContext) {
        val dtSymbol = index.lookup(ctx)
        tagConsumer.div("doc datatype") {
            h3 {
                id = dtSymbol?.anchor ?: ""
                +ctx.name.text
            }
            markdown(ctx.DOC_COMMENT()?.symbol)

            div {
                span { +"type ${ctx.name.text} = " }
                ul {
                    ctx.datatype_constructor().forEach { constr ->
                        li {
                            val args =
                                constr.argSort
                                    .zip(constr.argName)
                                    .joinToString(", ") { (a, b) -> "${a.text} ${b.text}" }
                            +"${constr.name}($args)"
                        }
                    }
                }
            }
        }
    }

    override fun visitRulesOrAxioms(ctx: JavaKeYParser.RulesOrAxiomsContext) {
        tagConsumer.h2 { +"Taclets" }

        tagConsumer.div {
            if (ctx.choices?.option_expr().isNullOrEmpty()) {
                +"No choice condition specified"
            } else {
                +"Enabled under choices: "
                ctx.choices?.option_expr()?.forEach {
                    it.accept(
                        object : JavaKeYParserBaseVisitor<Void?>() {
                            override fun visitOption_expr_or(ctx: JavaKeYParser.Option_expr_orContext): Void? {
                                ctx.option_expr(0).accept(this)
                                +" | "
                                ctx.option_expr(1).accept(this)
                                return null
                            }

                            override fun visitOption_expr_paren(ctx: JavaKeYParser.Option_expr_parenContext): Void? {
                                +"("
                                ctx.option_expr().accept(this)
                                +")"
                                return null
                            }

                            override fun visitOption_expr_prop(ctx: JavaKeYParser.Option_expr_propContext): Void? {
                                val target =
                                    index
                                        .findChoice(
                                            ctx.option().cat.text,
                                            ctx.option().value.text,
                                        )?.href ?: ""
                                a(target, classes = "symbol choice") { +it.text }
                                return null
                            }

                            override fun visitOption_expr_not(ctx: JavaKeYParser.Option_expr_notContext): Void? {
                                +"!"
                                ctx.option_expr().accept(this)
                                return null
                            }

                            override fun visitOption_expr_and(ctx: JavaKeYParser.Option_expr_andContext): Void? {
                                ctx.option_expr(0).accept(this)
                                +" | "
                                ctx.option_expr(1).accept(this)
                                return null
                            }
                        },
                    )
                }
            }
            +(ctx.doc?.text ?: "")
            ctx.taclet().forEach { visitTaclet(it) }
        }
    }

    override fun visitTaclet(ctx: JavaKeYParser.TacletContext) {
        symbol = index.lookup(ctx)!!
        tagConsumer.div("doc taclet") {
            h3("taclet") {
                withAnchor(symbol, ctx.name.text)
            }
            printDefinition(ctx)
        }
    }

    private fun DIV.printDefinition(ctx: ParserRuleContext) {
        // A pretty-printing failure must not abort the page and drop the
        // symbol's heading/anchor: degrade to a placeholder instead.
        val printed =
            try {
                pretty(ctx, index, symbol, usageIndex, printReferences = true)
            } catch (e: Exception) {
                Tadoc.errordpln("Could not pretty-print definition: ${e.javaClass.simpleName}: ${e.message}")
                null
            }
        div("raw") {
            button(classes = "copy") {
                type = ButtonType.button
                title = "Copy definition"
                +"⧉"
            }
            code {
                if (printed != null) {
                    unsafe { +printed }
                } else {
                    +"(pretty-printing failed; raw source:)\n"
                    +ctx.text
                }
            }
            small {
                val source = ctx.getStart().tokenSource
                val link = keySourceLink(source.sourceName, ctx.start.line)
                +"defined in: "
                if (link != null) {
                    a(href = link) { +"${File(source.sourceName).name} Line: ${ctx.start.line}" }
                } else {
                    +"${File(source.sourceName).name} Line: ${ctx.start.line}"
                }
                +" Offset :${ctx.start.charPositionInLine}"
            }
            /*div {
                val file = ctx.start.tokenSource.sourceName
                val lineStart = ctx.start.line
                val lineStop = ctx.stop.line
                val infos = GitBlameService.getLastAuthorsWithDates(file, lineStart, lineStop)
                val last5Changes =
                        infos.sortedByDescending { it.timestamp }.distinctBy { it.author }.take(5)
                last5Changes.forEach {
                    span {
                        a(href = "https://git.key-project.org/key/key/-/commit/${it.gitCommit}") {
                            +(it.author + " on " + it.timestamp)
                        }
                    }
                }
            }*/
            /*div("git last-update") {
                val file = ctx.start.tokenSource.sourceName
                val lineStart = ctx.start.line
                val lineStop = ctx.stop.line
                val it = GitBlameService.lastUpdated(file, lineStart, lineStop)
                span {
                    a(href = "https://git.key-project.org/key/key/-/commit/${it.gitCommit}") {
                        +(it.author + " on " + it.timestamp)
                    }
                }
            }*/
        }
    }
}

private fun Index.findChoice(
    text: String?,
    text1: String?,
): Symbol? {
    val t = "$text:$text1"
    return asSequence().find {
        it.type == Symbol.Type.OPTION && it.displayName == t
    }
}

object Markdown {
    private val extensions =
        arrayListOf(
            TablesExtension.create(),
            AutolinkExtension.create(),
            InsExtension.create(),
            StrikethroughExtension.create(),
        )

    private val parser =
        Parser
            .builder()
            .extensions(extensions)
            .build()

    private val renderer =
        HtmlRenderer
            .builder()
            .extensions(extensions)
            .build()

    fun DIV.markdown(doc: Token?) {
        if (doc == null) return
        div("markdown") {
            val regex = "^\\s{0,${doc.charPositionInLine}}".toRegex()
            val text =
                doc.text
                    .trim('/', '!', '*')
                    .replace(regex, "")
                    .replaceAll(replacements)
                    .let(::dedentDoc)
            unsafe { +highlighted(text) }
        }
    }

    private fun highlighted(text: String): String =
        JavaHighlight.highlightPreBlocks(JavaHighlight.highlightJavaBlocks(renderer.render(parser.parse(text))))

    fun String.renderMarkdown(): String = highlighted(this)

    fun render(text: String): String = highlighted(text)

    fun HTMLTag.markdown(text: String) {
        unsafe { +highlighted(text) }
    }

    val replacements =
        listOf(
            "@choiceDefaultOption" to "This is the default option.",
            "@choiceUnsound" to """**This option is unsound**""",
            "@choiceIncomplete" to """**This option is incomplete**""",
        )
}

private fun String.replaceAll(replacements: List<Pair<String, String>>): String =
    replacements.fold(this) { acc, pair -> acc.replace(pair.first, pair.second) }

private fun Index.lookup(s: Any): Symbol? = this.find { it.ctx == s }
