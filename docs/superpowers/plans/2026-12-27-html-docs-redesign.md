# HTML Documentation Redesign Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Modernize the tadoc-generated HTML documentation (dark mode, card-grid indexes, symbol search, copy buttons, anchor permalinks) while keeping the self-contained no-framework generator.

**Architecture:** The generator (`pages.kt`) keeps producing static HTML; a new `search.json` + static `search.js` add client-side search and copy buttons; `style.css` is rewritten with design tokens and `prefers-color-scheme` dark mode. No CI changes.

**Tech Stack:** Kotlin/JVM (kotlinx.html, ANTLR KeY parser), vanilla JS, plain CSS, JUnit 5.

**Spec:** `docs/superpowers/specs/2026-12-27-html-docs-redesign-design.md`

## Global Constraints

- Anchor scheme is unchanged: `Symbol.anchor` stays `"$type-$target"` (gen.kt:112-114). Do not alter.
- CSS class names `.raw`, `.markdown`, `.symbol.*`, `.token.*` keep their names and meaning.
- No external JS/CSS dependencies; no inline `<script>` in generated pages — all behavior lives in `static/search.js`.
- `pure.min.css` and `grid-responsive-min.css` stay copied and their grid classes stay used.
- New source files get the existing GPL-2.0-or-later SPDX header (copy from pages.kt:1-18).
- JSON output is hand-serialized (no new Gradle dependency).

## Review Focus

1. **Symbol names with JSON-special characters** (e.g. `java.lang.Object::#$created`, or a `"` in a doc-derived name): `search.json` must escape them or the file becomes invalid JSON → pinned by `jsonEscape` unit test (Task 1).
2. **Search box on every page incl. `index.html`** (whose `navigation()` override renders nothing): box must still render because it lives in `commonHeader` → pinned by integration assertion on `index.html` (Task 3).
3. **Duplicate display names across pages** (e.g. sort `G` in several `.key` files): every search result must carry its `page`, so links never collide → pinned by search-entry test asserting `page` field (Task 1).
4. **Fetch failure / missing `search.json`** (e.g. opened via `file://`): the box hides itself instead of throwing → pinned by manual checklist step (Task 5).
5. **Dark-mode readability of `.raw` code blocks and token colors** (the spec's card/badge colors must not assume a light background) → pinned by manual checklist step (Task 5).

---

### Task 1: Emit `search.json` from the symbol index

**Files:**
- Modify: `src/main/kotlin/io/github/wadoon/tadoc/gen.kt`
- Modify: `src/main/kotlin/io/github/wadoon/tadoc/app.kt` (call site in `GenDoc.run()`, after `generateIndex()`)
- Test: `src/test/kotlin/io/github/wadoon/tadoc/SearchIndexTest.kt` (create; test dirs don't exist yet)

**Interfaces:**
- Consumes: `Index` (= `ArrayList<Symbol>`), `Symbol.displayName/.type/.url/.anchor/.href` (gen.kt:105-115), `TokenSymbol` (gen.kt:233-236).
- Produces: `fun writeSearchIndex(outputFolder: File, index: Index)` and `internal fun searchJsonEntry(s: Symbol): String` and `internal fun jsonEscape(s: String): String` in `gen.kt`. Entry shape: `{"name":"mapGet","type":"FUNCTION","page":"map.html","anchor":"FUNCTION-mapGet","category":"map"}` — for external symbols (`Symbol.href == url`, i.e. `TokenSymbol`/`external`): `{"name":…,"type":"TOKEN","page":"<full href>","anchor":"","category":""}`.

- [ ] **Step 1: Write the failing test**

```kotlin
package io.github.wadoon.tadoc

import de.uka.ilkd.key.nparser.ParsingFacade
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
import java.nio.file.Files
import java.nio.file.Path
import java.io.File
import kotlin.io.path.nameWithoutExtension

class SearchIndexTest {
    private fun indexedMap(): Index {
        val path = Path.of("src/test/resources/map.key")
        val ctx = ParsingFacade.getParseRuleContext(ParsingFacade.parseFile(path))
        val index = Index()
        ctx.accept(Indexer(path.nameWithoutExtension + ".html", index))
        return index
    }

    @Test
    fun `search index contains function and sort entries with page`() {
        val dir = Files.createTempDirectory("tadoc").toFile()
        writeSearchIndex(dir, indexedMap())
        val json = File(dir, "search.json").readText()
        assertTrue(json.contains("\"name\":\"mapGet\""))
        assertTrue(json.contains("\"type\":\"FUNCTION\""))
        assertTrue(json.contains("\"page\":\"map.html\""))
        assertTrue(json.contains("\"name\":\"Free\""))
        assertTrue(json.contains("\"type\":\"SORT\""))
    }

    @Test
    fun `json escapes quotes and backslashes`() {
        assertEquals("\"a\\\"b\\\\c\\n\"", jsonEscape("a\"b\\c\n"))
    }

    @Test
    fun `external token symbols use full href without anchor`() {
        val entry = searchJsonEntry(Symbol.token("FIND", 0))
        assertTrue(entry.contains("\"page\":\"https://key-project.org/docs/grammar/\""))
        assertTrue(entry.contains("\"anchor\":\"\""))
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew test --tests "io.github.wadoon.tadoc.SearchIndexTest"`
Expected: FAIL — unresolved reference `writeSearchIndex` / `jsonEscape` / `searchJsonEntry`.

- [ ] **Step 3: Implement in `gen.kt`**

Add: `internal fun jsonEscape(s: String): String` (escape `\` `"` `\n` `\r` `\t` and control chars < 0x20 as `\uXXXX`); `internal fun searchJsonEntry(s: Symbol): String` (external when `s.anchor`-less externals — detect via `s is TokenSymbol || s.type == Symbol.Type.EXTERNAL`: `page` = `s.href`, `anchor`/`category` empty; otherwise `page` = `s.url`, `anchor` = `s.anchor`, `category` = `s.url.substringBefore(".html")`); `fun writeSearchIndex(outputFolder: File, index: Index)` writing `search.json` as `[` + entries joined by `,\n` + `]` via `BufferedWriter`.

- [ ] **Step 4: Wire into `GenDoc.run()` (app.kt)**

After `generateIndex()` add `writeSearchIndex(outputFolder, symbols)`.

- [ ] **Step 5: Run test to verify it passes**

Run: `./gradlew test --tests "io.github.wadoon.tadoc.SearchIndexTest"`
Expected: PASS (3 tests).

- [ ] **Step 6: Commit**

```bash
git add src/main/kotlin/io/github/wadoon/tadoc/gen.kt src/main/kotlin/io/github/wadoon/tadoc/app.kt src/test/kotlin/io/github/wadoon/tadoc/SearchIndexTest.kt
git commit -m "feat: emit search.json symbol index"
```

---

### Task 2: Static `search.js` and asset copying

**Files:**
- Create: `src/main/resources/static/search.js`
- Modify: `src/main/kotlin/io/github/wadoon/tadoc/app.kt` (`copyStaticFiles()`)

**Interfaces:**
- Consumes: `search.json` next to the page (Task 1); DOM contract: `input#search`, `div#search-results`, optional `button.copy[data-copy]` whose sibling `code` holds the text.
- Produces: behaviors later tasks rely on — search filter over `search.json` entries; copy handler for `.raw` blocks; `/` focuses `#search`; `Esc` clears; `ArrowUp/Down`+`Enter` navigate; `window.matchMedia('(prefers-color-scheme: dark)')` is NOT used (CSS-only dark mode).

- [ ] **Step 1: Write `search.js`**

Deliverable is this exact file (GPL header comment first, IIFE, no globals beyond `window.__tadocSearch` for debugging):

```javascript
(() => {
  "use strict";
  let entries = null;
  let results = [], selected = -1;

  const box = document.getElementById("search");
  const out = document.getElementById("search-results");
  if (!box || !out) return;

  const badge = (t) => `<span class="symbol ${t.toLowerCase()}">${t}</span>`;
  const link = (e) =>
    `<a href="${e.page}${e.anchor ? "#" + e.anchor : ""}" class="search-hit">${badge(e.type)} ${esc(e.name)}</a>`;
  const esc = (s) => s.replace(/[&<>"']/g, (c) =>
    ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]));

  function render(q) {
    if (!entries) return;
    const ql = q.toLowerCase();
    results = ql
      ? entries.filter((e) => e.name.toLowerCase().includes(ql) ||
                           e.category.toLowerCase().includes(ql)).slice(0, 20)
      : [];
    selected = -1;
    out.innerHTML = results.map(link).join("");
  }

  function move(d) {
    if (!results.length) return;
    selected = (selected + d + results.length) % results.length;
    [...out.querySelectorAll("a")].forEach((a, i) =>
      a.classList.toggle("selected", i === selected));
  }

  fetch("search.json")
    .then((r) => (r.ok ? r.json() : Promise.reject(r.status)))
    .then((j) => { entries = j; })
    .catch(() => { box.style.display = "none"; out.style.display = "none"; });

  box.addEventListener("input", () => render(box.value));
  box.addEventListener("keydown", (ev) => {
    if (ev.key === "ArrowDown") { ev.preventDefault(); move(1); }
    else if (ev.key === "ArrowUp") { ev.preventDefault(); move(-1); }
    else if (ev.key === "Enter" && selected >= 0) { out.children[selected].click(); }
    else if (ev.key === "Escape") { box.value = ""; render(""); box.blur(); }
  });
  document.addEventListener("keydown", (ev) => {
    if (ev.key === "/" && document.activeElement !== box &&
        !["INPUT", "TEXTAREA"].includes(document.activeElement?.tagName)) {
      ev.preventDefault(); box.focus();
    }
  });

  // copy buttons on .raw definition blocks
  document.querySelectorAll("button.copy").forEach((btn) => {
    btn.addEventListener("click", () => {
      const code = btn.closest(".raw")?.querySelector("code");
      if (!code) return;
      navigator.clipboard.writeText(code.textContent).then(() => {
        btn.classList.add("copied");
        setTimeout(() => btn.classList.remove("copied"), 1200);
      });
    });
  });
})();
```

- [ ] **Step 2: Copy it to the output (`app.kt`)**

In `copyStaticFiles()` add `copyStaticFile("search.js")`.

- [ ] **Step 3: Verify the full pipeline copies it**

Run: `./gradlew test --tests "io.github.wadoon.tadoc.SearchIndexTest" && ./gradlew run --args="-o build/tadoc-test src/test/resources/map.key"`
Expected: tests PASS; `build/tadoc-test/search.js` and `build/tadoc-test/search.json` exist.

- [ ] **Step 4: Commit**

```bash
git add src/main/resources/static/search.js src/main/kotlin/io/github/wadoon/tadoc/app.kt
git commit -m "feat: add search.js with symbol search and copy buttons"
```

---

### Task 3: Sidebar — search box, collapsible nav, version line, typo fix

**Files:**
- Modify: `src/main/kotlin/io/github/wadoon/tadoc/pages.kt` (`commonHeader` :77-102, `UL.navigation()` :104-121, `visitTransform_decls` :363)
- Test: `src/test/kotlin/io/github/wadoon/tadoc/GenerationTest.kt` (create)

**Interfaces:**
- Consumes: `DefaultPage.commonHeader(body: DIV)` / `UL.navigation()` (pages.kt:77-121); `search.js` DOM contract from Task 2 (`input#search`, `div#search-results`).
- Produces: sidebar markup contract — `<input id="search" type="search" placeholder="Search ( / )">`, `<div id="search-results"></div>`, nav groups as `<details><summary>TITLE</summary><ul>…</ul></details>`; `<script src="search.js" defer></script>` in `head` (pages.kt `manifest()` :55-60).

- [ ] **Step 1: Write the failing integration test**

```kotlin
package io.github.wadoon.tadoc

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
import java.io.File
import java.nio.file.Files

class GenerationTest {
    private fun generate(): File {
        val dir = Files.createTempDirectory("tadoc-gen").toFile()
        io.github.wadoon.tadoc.Tadoc.main(arrayOf("-o", dir.absolutePath, "src/test/resources/map.key"))
        return dir
    }

    @Test
    fun `pages carry search box, results div and script`() {
        val html = File(generate(), "index.html").readText()
        assertTrue(html.contains("""id="search""""))
        assertTrue(html.contains("""id="search-results""""))
        assertTrue(html.contains("""src="search.js""""))
    }

    @Test
    fun `sidebar nav uses collapsible details groups`() {
        val html = File(generate(), "map.html").readText()
        assertTrue(html.contains("<details"))
        assertTrue(html.contains("<summary>"))
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew test --tests "io.github.wadoon.tadoc.GenerationTest"`
Expected: FAIL — no `id="search"`, no `<details`.

- [ ] **Step 3: Implement in `pages.kt`**

In `commonHeader`: before the "Overview" nav, emit the search input + results div; load `search.js` with `defer` in `manifest()`'s `head`. In `UL.navigation()`: one `<details>` per `Symbol.Type` group (summary = `c.key.navigationTitle`, content = existing sorted `<li><a>` list; `open` attribute when any entry's `href == self`). Version line becomes `+"built from $GIT_VERSION · ${java.time.LocalDate.now()}"`. In `visitTransform_decls`: `+"Transformers"`.

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew test --tests "io.github.wadoon.tadoc.GenerationTest" --tests "io.github.wadoon.tadoc.SearchIndexTest"`
Expected: PASS (all).

- [ ] **Step 5: Commit**

```bash
git add src/main/kotlin/io/github/wadoon/tadoc/pages.kt src/test/kotlin/io/github/wadoon/tadoc/GenerationTest.kt
git commit -m "feat: sidebar search box and collapsible navigation"
```

---

### Task 4: Anchor permalinks and copy buttons on definitions

**Files:**
- Modify: `src/main/kotlin/io/github/wadoon/tadoc/pages.kt` (`FileVisitor` heading emissions :341-497, `printDefinition` :499-535)
- Test: `src/test/kotlin/io/github/wadoon/tadoc/GenerationTest.kt` (extend)

**Interfaces:**
- Consumes: `Symbol.anchor` (unchanged scheme), `printDefinition(ctx)` (pages.kt:499).
- Produces: every symbol heading contains `<a class="anchor" href="#<anchor>">#</a>`; every `.raw` block contains `<button class="copy" type="button" title="Copy definition">⧉</button>` (wired by Task 2's JS).

- [ ] **Step 1: Extend the failing test**

Add to `GenerationTest`:

```kotlin
@Test
fun `definitions have anchor permalinks and copy buttons`() {
    val html = File(generate(), "map.html").readText()
    assertTrue(html.contains("""class="anchor""""))
    assertTrue(html.contains("""button class="copy""""))
    assertTrue(html.contains("""href="#SORT-Free""""))
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew test --tests "io.github.wadoon.tadoc.GenerationTest"`
Expected: new test FAILS, previous tests PASS.

- [ ] **Step 3: Implement in `pages.kt`**

Add `private fun H3.withAnchor(symbol: Symbol, name: String)` setting `id = symbol.anchor`, appending the name, then `a("#${symbol.anchor}", classes = "anchor") { +"#" }`; use it in `visitOne_sort_decl`, `visitTransform_decl`, `visitPred_decl`, `visitFunc_decl`, `visitTaclet` (replacing the current heading bodies; keep existing `id`/text). In `printDefinition`, emit the copy button as first child of `div("raw")`.

- [ ] **Step 4: Run all tests to verify they pass**

Run: `./gradlew test`
Expected: PASS (all tests in both classes).

- [ ] **Step 5: Commit**

```bash
git add src/main/kotlin/io/github/wadoon/tadoc/pages.kt src/test/kotlin/io/github/wadoon/tadoc/GenerationTest.kt
git commit -m "feat: anchor permalinks and copy buttons on definitions"
```

---

### Task 5: Stylesheet rewrite

**Files:**
- Rewrite: `src/main/resources/static/style.css`

**Interfaces:**
- Consumes: unchanged markup class names (`.raw`, `.markdown`, `.symbol.*`, `.token.*`, `.doc taclet`, sidebar classes) and new hooks from Tasks 2–4 (`#search`, `#search-results`, `.search-hit`, `.search-hit .selected`, `button.copy`, `.copy.copied`, `a.anchor`, `<details>`/`<summary>` in `.nav-list`).
- Produces: visual contract only — no markup changes.

- [ ] **Step 1: Rewrite `style.css`**

Structure (in this order): (1) `:root` tokens — `--bg: #fff; --fg: #222; --accent: #129fea; --sidebar-bg: #f5f6f7; --border: #ddd; --code-bg: #f6f8fa;` plus per-type colors (sort `#5aba59`, function `#129fea`, predicate `#8156a7`, transformer `#d65d0e`, choice `#646480`); (2) `@media (prefers-color-scheme: dark)` overriding tokens (`--bg: #1b1e23; --fg: #d6dadd; --sidebar-bg: #23272e; --border: #3a4048; --code-bg: #262b33;`) with `color-scheme: dark`; (3) base typography — `body { font: 16px/1.6 system-ui, sans-serif; background: var(--bg); color: var(--fg); }`, code in `ui-monospace, SFMono-Regular, Menlo, monospace`; (4) sidebar + `#search`/`#search-results` styles (results as dropdown card with `.selected` highlight, badge colors from tokens); (5) card grid — `.links { display: grid; grid-template-columns: repeat(auto-fill, minmax(220px, 1fr)); gap: .5em; }` with entries as list items; (6) `.raw` blocks using `var(--code-bg)`/`var(--border)`, `button.copy` floated right, `.copied { color: var(--accent); }`, `a.anchor` hidden until `:hover` on the heading; (7) keep the existing Pure-grid layout rules (fixed sidebar ≥48em, `.content` margins) with token-based colors replacing hard-coded grays.

- [ ] **Step 2: Generate and verify manually**

Run: `./gradlew run --args="-o build/tadoc-test src/test/resources/map.key"` then open `build/tadoc-test/index.html` in a browser.

Manual checklist (all must pass):
- Search: typing filters symbols, `/` focuses the box, Enter follows selection.
- Light/dark: toggle the OS theme — both schemes readable, especially `.raw` blocks and token colors.
- Index page: symbol regions render as card grids, not inline link walls.
- Copy button copies a taclet definition; shows `copied` state.
- `map.html#SORT-Free` deep link works; hovering a heading shows its `#` permalink.
- Narrow the window below 48em: sidebar stacks above content, no overflow.
- Open a page directly via `file://` (fetch fails): the search box hides itself, no console error breaks rendering.

- [ ] **Step 3: Run the full test suite**

Run: `./gradlew test`
Expected: PASS (CSS changes cannot break tests; this guards regressions from earlier tasks).

- [ ] **Step 4: Commit**

```bash
git add src/main/resources/static/style.css
git commit -m "feat: modern stylesheet with dark mode and card-grid indexes"
```
