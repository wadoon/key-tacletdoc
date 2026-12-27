# Canonical Pretty-Printing Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Render taclet/symbol definitions with canonical layout and normalized spacing using the already-declared `io.github.wadoon:kotlin-prettyprinting` library (`PrettyPrinterDoc`), replacing the string concatenator `PrettyPrinterStr`.

**Architecture:** Finish the existing, half-complete `PrettyPrinterDoc` visitor (pp.kt:55): token spacing rules, safe paren pairing with CSS classes, structural clause visitors (`replacewith`/`add`/`addrules`, nested clause bodies); switch `pages.kt` to the existing `pretty()` entry point; delete `PrettyPrinterStr`.

**Tech Stack:** Kotlin, io.github.wadoon:kotlin-prettyprinting 1.1.0 (`Document`, `group`, `nest`, `hardline`, `breakableSpace`, `fancystring`, `Engine.prettyQ`), ANTLR KeY parser, JUnit 5.

**Spec:** `docs/superpowers/specs/2026-12-27-pretty-printer-design.md`

## Global Constraints

- `INDENT` becomes 2 (spec: 2-space nesting; currently `const val INDENT = 4`, pp.kt:37).
- Render width 100, ribbon 0.9: `pretty()` renders with `State(100, 0.9)`.
- Paren colors are CSS classes `.paren-0`…`.paren-3` — no inline `style="color:…"`.
- Cross-reference links (`ref()`, `visitSortId`, `visitRuleset`) and `schema-variable` spans keep working.
- `pages.kt` placeholder fallback on print failure stays.
- No new dependencies.

## Review Focus

1. **Previously-crashing constructs** (`mapForeach{true,true}`, unbalanced closers): must print without exception — pinned by PrettyPrinterTest (Task 2).
2. **HTML in `fancystring` must not inflate width accounting**: visible length argument must be the plain-text length — pinned by asserting no line in rendered output exceeds width 100 of flat text (Task 2/4).
3. **Duplicate clause emission**: TacletContext exposes `INSEQUENTSTATE()` twice in the current visitTaclet concatenation (pp.kt:418 and :438) — deduplicated output pinned by test asserting exactly one occurrence (Task 3).
4. **Links inside definitions survive re-layout**: `GenerationTest.all in-page links resolve to anchors` and a href-presence assertion (Task 4).
5. **Schema variables keep their span** (`class="schema-variable"` present in rendered `#loc`) (Task 2).

---

### Task 1: Test harness for `pretty()` (RED)

**Files:**
- Create: `src/test/kotlin/io/github/wadoon/tadoc/PrettyPrinterTest.kt`

**Interfaces:**
- Consumes: `pretty(ctx, index, currentContext, usageIndex)` (pp.kt:39); `ParsingFacade.parseFile`.
- Produces: helper `fun prettySource(src: String, printReferences: Boolean = false): String` — writes `src` to a temp `.key` file, parses, returns `pretty(ctx, index, symbol, usageIndex)` with a minimal index (token symbols via the same loop as `Tadoc`).

- [ ] **Step 1: Write failing tests**

```kotlin
class PrettyPrinterTest {
    @Test fun `clause layout - find on own indented line`() {
        val out = prettySource("""\\rules { t1 { \\find(a = b); \\heuristics(simplify_int); } }""")
        assertTrue(out.contains(Regex("""\n  \\find""")))
        assertTrue(out.contains(Regex("""\n  \\heuristics""")))
    }
    @Test fun `replacewith clause renders`() {
        val out = prettySource("""\\rules { t1 { \\find(i = j); \\replacewith(k = l); \\heuristics(simplify_int); } }""")
        assertTrue(out.contains("\\replacewith"))
        assertTrue(out.contains("k = l"))
    }
    @Test fun `no space before closers and commas, none after openers`() {
        val out = prettySource("""\\rules { t1 { \\find(f(a, b)); \\heuristics(simplify_int); } }""")
        assertFalse(out.contains(" )")); assertFalse(out.contains(" ,")); assertFalse(out.contains("( "))
    }
    @Test fun `braced boolean literal pair does not crash`() {
        val out = prettySource("""\\functions { Free g{true,true}(boolean); }""")
        assertTrue(out.contains("g"))
    }
    @Test fun `schema variables keep their span`() {
        val out = prettySource("""\\rules { t1 { \\find(#se1 = #se2); \\heuristics(simplify_int); } }""")
        assertTrue(out.contains("""class="schema-variable""""))
    }
}
```

(Adjust snippet grammar to what `ParsingFacade` accepts — `\rules` blocks with a full taclet incl. `\heuristics` are known-good from map.key; iterate on parse errors until RED is about assertions, not syntax.)

- [ ] **Step 2: Run to verify RED** — `./gradlew test --tests "io.github.wadoon.tadoc.PrettyPrinterTest"`; expected: failures on layout/spacing assertions (not compile errors).

### Task 2: Token spacing + safe parens in `PrettyPrinterDoc`

**Files:**
- Modify: `src/main/kotlin/io/github/wadoon/tadoc/pp.kt` (`visitToken`:95-114, `openParenthesis`:125, `closeParenthesis`:138)

**Interfaces:**
- Produces: `visitToken` returns `Document`s joined by the caller via spacing-aware `separate`/`cat`; paren spans `fancystring("<span class=\"paren-N\">(</span>", 1)`; `closeParenthesis` pops only when `parenthesisIds.isNotEmpty()`, else plain token.
- Token classification helper: `private fun spacingBefore(t: Token): Boolean` (false for `) } ] , ; .`), `spacingAfter(t: Token): Boolean` (false for `( { [ .`); caller joins `breakableSpace` where both sides allow.

- [ ] **Step 1: Implement** classification + safe pop + CSS-class spans (fancystring with visible length = plain token text length).
- [ ] **Step 2: Run Task 1 tests** — spacing and no-crash tests pass; layout tests may still fail (Task 3).
- [ ] **Step 3: Commit** `feat(pp): safe parens and canonical token spacing in doc printer`.

### Task 3: Structural clauses — `replacewith`/`add`/`addrules`, dedup, nest

**Files:**
- Modify: `src/main/kotlin/io/github/wadoon/tadoc/pp.kt` (`visitTaclet`:388-459, `visitReplacewith`, `visitAdd`, `visitAddrules`, `INDENT`)

**Interfaces:**
- Produces: `visitReplacewith(ctx) = docOf(ctx.REPLACEWITH()) + parens(nest(INDENT, indent(accept(ctx.seq/term))))` (match actual accessors by inspection, mirroring `visitTaclet`'s find clause); clause bodies in `visitTaclet` wrapped `nest(INDENT, …)`; the duplicated `INSEQUENTSTATE` block (pp.kt:438-446) removed; `INDENT = 2`.

- [ ] **Step 1: Implement** structural visitors + dedup + INDENT=2.
- [ ] **Step 2: Run all PrettyPrinterTest tests to GREEN.**
- [ ] **Step 3: Commit** `feat(pp): structural clause layout for taclet modifiers`.

### Task 3b: Pretty-print Java inside modalities (`PROGRAM` tokens)

**Files:**
- Modify: `src/main/kotlin/io/github/wadoon/tadoc/pp.kt` (`visitToken`, new private helpers)
- Test: extend `PrettyPrinterTest`

**Interfaces:**
- Produces: `visitToken` on `KeYLexer.PROGRAM` returns the canonicalized block
  via `private fun prettyProgram(text: String): Document` — statement-per-line,
  brace-depth indent of `INDENT`, operator spacing per spec §1b; lines joined
  with `hardline`.

- [ ] **Step 1: RED tests** — a taclet with `\modality{#allmodal}{.. #loc = #se; #x = #y; ..}\endmodality` renders each assignment on its own line at increasing indent, keeps `..` wildcards and schema-variable spans.
- [ ] **Step 2: Implement `prettyProgram`** (tokenize → lines → documents).
- [ ] **Step 3: GREEN + commit** `feat(pp): canonical layout for Java in modalities`.

### Task 4: Wire the site to `pretty()` and delete `PrettyPrinterStr`



**Files:**
- Modify: `src/main/kotlin/io/github/wadoon/tadoc/pages.kt` (`printDefinition`), `src/main/kotlin/io/github/wadoon/tadoc/pp.kt` (delete lines ~536-end, remove now-unused imports)
- Test: extend `GenerationTest`

**Interfaces:**
- Consumes: `pretty(ctx, index, currentContext, usageIndex)` with `printReferences=true` semantics (move the flag into `pretty()`'s signature: `fun pretty(ctx, index, currentContext, usageIndex, printReferences: Boolean = true)`).

- [ ] **Step 1: RED test** — `GenerationTest`: `map.html` contains `class="paren-` and still contains `href="ruleSetsDeclarations.html#RULESET-` inside definitions; `all in-page links resolve to anchors` stays green.
- [ ] **Step 2: Switch `printDefinition`** to `pretty(...)`; delete `PrettyPrinterStr` and dead imports; run full suite GREEN.
- [ ] **Step 3: Commit** `feat: render definitions with kotlin-prettyprinting`.

### Task 5: CSS paren classes + full-generation verification

**Files:**
- Modify: `src/main/resources/static/style.css`

- [ ] **Step 1: Add** `.paren-0`–`.paren-3` colors (light: `#458588, #b16286, #cc241d, #d65d0e`; dark: lighter variants `#7fb3bc, #cf8fc4, #e5717c, #e89a63`) with hover/contrast sanity.
- [ ] **Step 2:** `./gradlew generate`; verify `out/javaRules.html#TACLET-assignment` block renders with indented clauses, no inline color styles, and `grep -c 'style="color'` is 0; `./gradlew test` green.
- [ ] **Step 3: Commit** `feat: paren color classes for pretty-printed definitions`.
