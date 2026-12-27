# KeY Token Reference Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the external key-docs token links with an integrated, indexed token reference page (`tokens.html`) generated from a bundled Markdown file.

**Architecture:** `src/main/resources/docs/tokens.md` is the single source of truth (`##` = category, `###` = token entry keyed by literal spelling). A new `TokenDocModule` parses it, renders `tokens.html` (anchors `Token-<SYMBOLICNAME>`), guarantees every literal lexer token has an entry (auto-placeholders for undescribed ones), and attaches first-sentence tooltips to the token `Symbol`s. `TokenSymbol` is redirected from the external key-docs URL to `tokens.html`.

**Tech Stack:** Kotlin, kotlinx.html, flexmark (already used), JUnit 5.

**Spec:** `docs/superpowers/specs/2026-12-27-token-reference-design.md`

## Global Constraints

- Anchor scheme stays `Token-<SYMBOLICNAME>` (e.g. `Token-FIND`, `Token-LESSEQUAL`) — identical to the old external anchors.
- `TokenSymbol` display name stays the lexer **symbolic** name (`FIND`); tokens.md headings use the **literal** spelling (`\find`).
- No new dependencies.
- All work on `main`; user approves each push.
- TDD: every task starts with a RED test.

## Review Focus

- A token spelling in tokens.md that matches no lexer literal (typo) → must be reported via `Tadoc.errordpln` and the entry still rendered. Test: Task 1.
- A literal token missing from tokens.md → placeholder entry under "Other tokens", anchor still resolvable. Test: Task 2.
- Tokens excluded from the reference (WS, comments, error tokens, modality lexer-state internals) → must not appear as placeholders nor be linked. Test: Task 2.
- Two tokens whose literal spelling differs only by case/symbols (e.g. `{` vs `}`) → anchors stay unique via symbolic names. Test: Task 2.
- Undocumented token link (placeholder) → renders without `title` attribute. Test: Task 3.

---

### Task 1: Markdown model + parser (`TokenDocModule`)

**Files:**
- Create: `src/main/kotlin/io/github/wadoon/tadoc/TokensDoc.kt`
- Create: `src/main/resources/docs/tokens.md` (seed: `# KeY Token Reference`, one category `## Taclet structure` with intro, entries `### \find` and `### \replacewith` with Syntax/Semantics lines)
- Test: `src/test/kotlin/io/github/wadoon/tadoc/TokensDocTest.kt`

**Interfaces:**
- Produces: `data class TokenCategory(val name: String, val intro: String, val entries: List<TokenEntry>)`, `data class TokenEntry(val literal: String, val symbolic: String?, val body: String)`, `class TokenDocModule(val index: Index, val usageIndex: UsageIndex)` with `val categories: List<TokenCategory>` and `val describedLiterals: Set<String>`; parse via `parseTokensDoc(md: String, resolve: (String) -> String?): List<TokenCategory>` (top-level fun; `resolve` maps literal spelling → symbolic name or null).

- [ ] **Step 1: Write the failing test** — `parseTokensDoc` on a small inline doc: two categories, entry `\find` with symbolic `FIND`, unknown spelling `### \nosuchtoken` yields `symbolic == null`; bodies contain the entry text.

- [ ] **Step 2: Run** `./gradlew test --tests "io.github.wadoon.tadoc.TokensDocTest"` → compile error (unresolved `parseTokensDoc`).

- [ ] **Step 3: Implement** line-based parser: `##` starts category, `###` starts entry, other lines append to current section body; resolve literal via `JavaKeYLexer` vocabulary literal names (strip surrounding `'`); log unknown spellings via `Tadoc.errordpln`.

- [ ] **Step 4: Run** → PASS.

- [ ] **Step 5: Commit** `feat: token reference markdown model and parser`.

### Task 2: `TokensPage` rendering + placeholder completeness

**Files:**
- Modify: `src/main/kotlin/io/github/wadoon/tadoc/TokensDoc.kt` (add page)
- Test: `src/test/kotlin/io/github/wadoon/tadoc/TokensDocTest.kt`

**Interfaces:**
- Consumes: `TokenDocModule.categories`, `DefaultPage(target, title, index)` from `pages.kt`.
- Produces: `fun TokenDocModule.page(target: File): TokensPage`; `TokensPage.content(div: DIV)` renders category sections and every entry with `id = "Token-<SYMBOLICNAME>"` (described) or `id = "Token-<SYMBOLICNAME>"` placeholder (generated one-liner `` `<literal>` — KeY grammar token `<SYMBOLIC>`. ``) under final category "Other tokens". Exclusion set (top-level `val excludedTokens: Set<String>`): `WS, SL_COMMENT, ML_COMMENT, DOC_COMMENT, COMMENT, COMMENT_END, ERROR_UKNOWN_ESCAPE, ERROR_CHAR`, every name starting `ERROR_`, `MODALITY`, `MODAILITY`, `MODALITYB/D/BB/G`, names starting `MODALITY`+suffix (`_END`, `_STRING`, `_CHAR`, `_LINE_COMMENT`), `modDiamond, modGeneric, modBox, modBoxBox, modString, modChar, modComment, modLineComment, docComment`.
- Produces: `fun TokenDocModule.addToIndex()` — for now a no-op stub (real work in Task 3).

- [ ] **Step 1: Write the failing test** — render `tokens.html` to a temp dir via `TokenDocModule(index, HashMap()).page(file).manifest()` with the seed tokens.md; assert: `id="Token-FIND"` present; a placeholder anchor exists for an undescribed literal (e.g. `id="Token-LESSEQUAL"`) whose section text contains `KeY grammar token`; excluded tokens (`Token-WS`, `Token-SL_COMMENT`) absent.

- [ ] **Step 2: Run** → FAIL (no `TokensPage`).

- [ ] **Step 3: Implement** `TokensPage` (own flexmark `Parser`/`Renderer` instances for entry bodies; category order = document order; placeholders sorted by symbolic name).

- [ ] **Step 4: Run** → PASS.

- [ ] **Step 5: Commit** `feat: render tokens.html with placeholders for undescribed tokens`.

### Task 3: Redirect `TokenSymbol` + tooltips + wiring

**Files:**
- Modify: `src/main/kotlin/io/github/wadoon/tadoc/gen.kt` (`TokenSymbol`: `url = "tokens.html"`, add `val title: String? = null` param, `href` unchanged shape)
- Modify: `src/main/kotlin/io/github/wadoon/tadoc/TokensDoc.kt` (`addToIndex` real: replace each indexed `TokenSymbol` with one carrying `title` = first sentence of its entry body, computed like `VarcondMeta.title`)
- Modify: `src/main/kotlin/io/github/wadoon/tadoc/pages.kt` (static nav: add `a(classes = "pure-button", href = "tokens.html") { +"Token Reference" }` next to "Usage Index")
- Modify: `src/main/kotlin/io/github/wadoon/tadoc/app.kt` (`GenDoc`: `private val tokenDoc = TokenDocModule(symbols, usageIndex)`; in `run()`: `tokenDoc.addToIndex()` before page generation, `tokenDoc.page(File(outputFolder, "tokens.html")).manifest()` after `varcondDoc.page(...)`)
- Test: `src/test/kotlin/io/github/wadoon/tadoc/TokensDocTest.kt`, `src/test/kotlin/io/github/wadoon/tadoc/PrettyPrinterTest.kt`, `src/test/kotlin/io/github/wadoon/tadoc/GenerationTest.kt`

**Interfaces:**
- Consumes: Task 1 parser, Task 2 page.
- Produces: token links `tokens.html#Token-<NAME>` everywhere; `TokenSymbol.title` for described tokens.

- [ ] **Step 1: Write the failing tests** — (a) `DeclRenderingTest`: pretty output of `decls.key` contains `href="tokens.html#Token-FIND"` and does **not** contain `key-docs/user/language/key-grammar`; (b) `TokensDocTest`: after `addToIndex()`, the `TokenSymbol` for `FIND` has non-null `title` starting with "The pattern", and the `TokenSymbol` for an undescribed token (e.g. `LESSEQUAL`) has `title == null`; (c) `GenerationTest`: `tokens.html` exists in output and `map.html` contains the "Token Reference" nav button.

- [ ] **Step 2: Run** → FAIL.

- [ ] **Step 3: Implement** the four file changes above.

- [ ] **Step 4: Run** full suite `./gradlew cleanTest test` → PASS.

- [ ] **Step 5: Commit** `feat: link grammar tokens to the integrated token reference`.

### Task 4: Author the full `tokens.md`

**Files:**
- Modify: `src/main/resources/docs/tokens.md`

**Interfaces:**
- Consumes: Task 1 parser; literal→symbolic resolution.

- [ ] **Step 1: Enumerate** all non-excluded literal tokens of `JavaKeYLexer` (`javap` / test dump) and assign each to one category: File structure & includes; Declarations; Schema variables; Taclet structure & clauses; Variable conditions; Term operators — logic; Term operators — arithmetic & comparison; Updates; Modalities & program text; Options & choices; Rule sets; Literals & punctuation.

- [ ] **Step 2: Write** category intros and per-token entries: **Syntax** line (usage context, e.g. `` `taclet { … \find(termorseq) … }` ``) and **Semantics** paragraph. Keywords and operators get full sentences; punctuation entries get one precise sentence each (e.g. `;` terminates declarations/taclets). No token left without an entry (only then does "Other tokens" stay empty on the real vocabulary — keep the mechanism regardless).

- [ ] **Step 3: Verify** `./gradlew test --tests "io.github.wadoon.tadoc.TokensDocTest"` → PASS (completeness test from Task 2 now passes without placeholders for real tokens; assert in a follow-up check that `out/tokens.html` has no placeholder section content beyond the heading when rendered from the repo file — run `./gradlew generate` and grep `build`/`out/tokens.html` for "Other tokens" entries being empty).

- [ ] **Step 4: Commit** `docs: full token reference content for tokens.md`.

### Task 5: End-to-end verification

**Files:**
- none (verification only)

- [ ] **Step 1:** `./gradlew cleanTest test` → all suites green.
- [ ] **Step 2:** `./gradlew generate`; verify `out/tokens.html`: category TOC, `id="Token-FIND"` present, search index (`out/search.json`) contains token entries pointing at `tokens.html`, and `grep -c "key-docs/user/language/key-grammar" out/*.html` is 0.
- [ ] **Step 3:** Spot-check rendered page in browser (user reviews).
- [ ] **Step 4:** Update ledger `.superpowers/sdd/2026-12-27-token-reference/progress.md`; commit; ask user before push.
