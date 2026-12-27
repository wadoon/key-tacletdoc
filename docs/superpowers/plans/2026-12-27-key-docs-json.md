# JSON-driven KeY Documentation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the reflection/JavaParser/local-checkout extraction of varcond and script-command documentation with the JSON files from KeY's weekly-build `varcond-script-docs` artifact, and add a `transformers.html` page.

**Architecture:** A `KeyDocs.kt` loader reads `varconds.json`, `script-commands.json`, `code-transformers.json` from a `--key-docs FOLDER` (default: bundled resources under `/key-docs/`). Three page modules render `varcond.html`, `scripts.html`, and the new `transformers.html` from that model; the GitHub Pages workflow downloads the latest weekly artifact and passes `--key-docs`.

**Tech Stack:** Kotlin, kotlinx-html, kotlinx-serialization-json (`Json.parseToJsonElement` only — no compiler plugin), clikt, JUnit 5.

**Spec:** `docs/superpowers/specs/2026-12-27-key-docs-json-design.md`

## Global Constraints

- Bundled JSON copy: `src/main/resources/key-docs/{varconds,script-commands,code-transformers}.json` (already added to the repo, 44 KB artifact #17983995222, weekly build #239 @ `73889e8`).
- Anchors: varconds `VARCOND-<NAME>` via `name.replace('\\','_').trim().uppercase()` (unchanged); script commands `SCRIPT_COMMAND-<name>` (unchanged); transformers `TRANSFORMER-<name without leading #>`.
- Tooltips = first sentence of the documentation, via existing `firstSentence(...)` in `TokensDoc.kt`.
- No local KeY checkout needed for generation.
- All work on `main`; user approves each push.
- TDD: every task starts with a RED test.

## Review Focus

- A missing or malformed JSON file in `--key-docs` → generation aborts with an error naming the file. Test: Task 1.
- A varcond signature with `negated: true` → the `\not<name>` variant is shown. Test: Task 2.
- A deprecated script command → visible deprecated badge; category grouping preserved. Test: Task 3.
- Transformer names in the JSON start with `#` → the `#` must not end up in the URL anchor. Test: Task 4.
- Unknown extra JSON fields in a future artifact → ignored, not a parse error. Test: Task 1.

---

### Task 1: JSON model + loader (`KeyDocs.kt`)

**Files:**
- Create: `src/main/kotlin/io/github/wadoon/tadoc/KeyDocs.kt`
- Create: `src/main/resources/key-docs/README.txt` (provenance: weekly build #239, artifact 17983995222, commit 73889e8)
- Modify: `build.gradle.kts` (add `implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")`)
- Test: `src/test/kotlin/io/github/wadoon/tadoc/KeyDocsTest.kt`

**Interfaces:**
- Produces:
  - `data class KeyParameter(val name: String, val type: String, val description: String, val kind: String?, val required: Boolean, val position: Int?, val varargs: Boolean)`
  - `data class KeySignature(val parameters: List<KeyParameter>, val documentation: String, val negated: Boolean)`
  - `data class KeyDocEntry(val name: String, val documentation: String, val signatures: List<KeySignature>, val category: String?, val deprecated: Boolean, val aliases: List<String>)`
  - `class KeyDocsSource(val folder: File? = null)` with `fun read(name: String): String` (from `folder` if non-null, else classpath resource `/key-docs/$name`; throws `IllegalStateException("key docs: cannot find $name in ...")` when missing)
  - `object KeyDocs` with `fun load(source: KeyDocsSource): KeyDocSet`; `data class KeyDocSet(val varconds: List<KeyDocEntry>, val scriptCommands: List<KeyDocEntry>, val transformers: List<KeyDocEntry>)`
  - `fun parseKeyDocs(json: String): List<KeyDocEntry>` (top-level; malformed JSON throws with message containing the parse error)

- [ ] **Step 1: Write the failing test** — `KeyDocsTest`: `parseKeyDocs` on inline JSON `[{"name":"\\x","documentation":"doc","signatures":[{"parameters":[{"name":"a","type":"VARIABLE","description":"d"}],"negated":true}],"extraField":42}]` yields one entry with name `\x`, one signature, parameter `a/VARIABLE/d`, `required == false`, `varargs == false`, `negated == true`, `deprecated == false`, `aliases` empty; unknown `extraField` ignored. `KeyDocs.load(KeyDocsSource())` returns 58 varconds, 37 script commands, 52 transformers (bundled). `KeyDocsSource(File("/nonexistent")).read("varconds.json")` throws `IllegalStateException` naming `varconds.json`.

- [ ] **Step 2: Run** `./gradlew cleanTest test --tests "io.github.wadoon.tadoc.KeyDocsTest"` → compile error (unresolved `parseKeyDocs`).

- [ ] **Step 3: Implement** `KeyDocs.kt` using `Json.parseToJsonElement` and manual field extraction with defaults; data classes as in Interfaces.

- [ ] **Step 4: Run** → PASS. Run full `./gradlew cleanTest test` → all green.

- [ ] **Step 5: Commit** `feat: load KeY docs JSON from weekly-build artifact (bundled copy)`.

---

### Task 2: `varcond.html` from JSON

**Files:**
- Rewrite: `src/main/kotlin/io/github/wadoon/tadoc/VarcondDocPage.kt`
- Modify: `src/main/kotlin/io/github/wadoon/tadoc/app.kt` (`VarcondDocModule(symbols, usageIndex, docs)` signature)
- Test: `src/test/kotlin/io/github/wadoon/tadoc/KeyDocsTest.kt` (add `VarcondJsonPageTest`)

**Interfaces:**
- Consumes: `KeyDocsSource`, `KeyDocs.load`, `KeyDocEntry`, `KeySignature`, `KeyParameter`, `firstSentence`.
- Produces:
  - `class VarcondDocModule(val index: Index, val usageIndex: UsageIndex, val entries: List<KeyDocEntry>)` with `fun page(target: File): VarcondDocPage`, `fun addToIndex()`
  - `fun keyVarcondAnchor(name: String): String = "VARCOND-" + name.replace('\\', '_').trim().uppercase()` (same anchor scheme as before)
  - `VarcondDocModule` gains secondary constructor `(index, usageIndex)` that loads bundled docs (so existing call sites/tests keep working).

- [ ] **Step 1: Write the failing test** — rendering a `VarcondDoc` page from bundled JSON: contains `id="VARCOND-_notFreeIn"`-style anchor matching `keyVarcondAnchor("\\notFreeIn")`; contains the documented description of `\notFreeIn`; contains `\not` variant when `negated`; shows parameter types (`VARIABLE`); first-sentence title on indexed symbol non-null.

- [ ] **Step 2: Run** `./gradlew cleanTest test --tests "io.github.wadoon.tadoc.VarcondJsonPageTest"` → FAIL.

- [ ] **Step 3: Implement** — delete reflection/JavaParser code (`getSourceCode`, `constructorJavadoc`, reflective helpers, builder scanning); `VarcondMeta` derives from `KeyDocEntry` (name, overloads = signatures, documentation); render signatures as `\name(param: TYPE, …)` with parameter description list and `\not…` line when `negated`.

- [ ] **Step 4: Run** → PASS; full suite green.

- [ ] **Step 5: Commit** `feat: varcond reference rendered from KeY weekly-build JSON`.

---

### Task 3: `scripts.html` from JSON

**Files:**
- Rewrite: `src/main/kotlin/io/github/wadoon/tadoc/scripts/ScriptDoc.kt`
- Modify: `src/main/kotlin/io/github/wadoon/tadoc/app.kt` (`ScriptDocModule` construction)
- Test: `src/test/kotlin/io/github/wadoon/tadoc/KeyDocsTest.kt` (add `ScriptJsonPageTest`)

**Interfaces:**
- Consumes: `KeyDocEntry`/`KeySignature`/`KeyParameter`.
- Produces: `class ScriptDocModule(val index: Index, val usageIndex: UsageIndex, val entries: List<KeyDocEntry>)` with `fun page(target: File)`, `fun addToIndex()`; secondary constructor `(index, usageIndex)` loads bundled docs. `addToIndex` adds `Symbol.scriptCommand(name, category)` for each command (unchanged symbol shape, so `SCRIPT_COMMAND-<name>` anchors and search entries stay stable). Macros section (`ServiceLoader` over `ProofMacro`) stays as is.

- [ ] **Step 1: Write the failing test** — page from bundled JSON contains `id="SCRIPT_COMMAND-auto"`-style anchor for a command, groups by category (`Control`, `Fundamental`, `Internal`, `JML` headings), marks deprecated commands (`@echo` has a deprecated badge), renders parameter name/type/description.

- [ ] **Step 2: Run** `./gradlew cleanTest test --tests "io.github.wadoon.tadoc.ScriptJsonPageTest"` → FAIL.

- [ ] **Step 3: Implement** — render commands from the JSON entries (sorted by name within category): synopsis from parameters (`name position: TYPE`, `[optional]`, `<varargs>` when `varargs`), documentation via `Markdown.markdown`, arguments list with descriptions, deprecated badge.

- [ ] **Step 4: Run** → PASS; full suite green.

- [ ] **Step 5: Commit** `feat: proof script reference rendered from KeY weekly-build JSON`.

---

### Task 4: `transformers.html` + wiring + `--key-docs`

**Files:**
- Create: `src/main/kotlin/io/github/wadoon/tadoc/TransformersPage.kt`
- Modify: `src/main/kotlin/io/github/wadoon/tadoc/gen.kt` (add `Symbol.codeTransformer`)
- Modify: `src/main/kotlin/io/github/wadoon/tadoc/pages.kt` (nav: "Code Transformers")
- Modify: `src/main/kotlin/io/github/wadoon/tadoc/app.kt` (`--key-docs` option, `KeyDocsSource`, `TransformersDocModule`, wiring, page generation)
- Test: `src/test/kotlin/io/github/wadoon/tadoc/KeyDocsTest.kt` (add `TransformersPageTest`, extend `GenerationTest`)

**Interfaces:**
- Produces:
  - `fun Symbol.Companion.codeTransformer(name: String, title: String? = null): Symbol` → `Symbol(name, "transformers.html", name.removePrefix("#"), Type.TRANSFORMER, title = title)` (anchor `TRANSFORMER-<name without #>`)
  - `class TransformersDocModule(val index: Index, val usageIndex: UsageIndex, val entries: List<KeyDocEntry>)` with `page(target: File)` and `addToIndex()`
  - clikt option `-k, --key-docs FOLDER` (`File`, nullable) on `GenDoc`; when null, `KeyDocsSource()` loads bundled resources.

- [ ] **Step 1: Write the failing tests** — `TransformersPageTest`: page contains `id="TRANSFORMER-addCast"` (no `#` in the anchor), displays `#addCast`, description and parameter docs. `GenerationTest`: `transformers.html` exists; sidebar links `transformers.html`; `search.json` contains `"page":"transformers.html"`; all `transformers.html#...` links resolve.

- [ ] **Step 2: Run** → FAIL.

- [ ] **Step 3: Implement** — page + symbol + module + wiring + nav; `GenDoc` loads `KeyDocsSource(keyDocsFolder)` once and passes the three lists to the modules; generates `transformers.html` next to the other reference pages.

- [ ] **Step 4: Run** → PASS; full suite green.

- [ ] **Step 5: Commit** `feat: code transformers reference page and --key-docs option`.

---

### Task 5: Workflow + end-to-end verification

**Files:**
- Modify: `.github/workflows/static.yml`

- [ ] **Step 1:** Replace `git clone --depth 1 https://github.com/keyproject/key key` with a step downloading the latest successful `varcond-script-docs` artifact from the `nightlydeploy.yml` workflow via `gh api` (`GH_TOKEN: ${{ secrets.GITHUB_TOKEN }}`), unzipped to `_key-docs/`; pass `--key-docs _key-docs` to `gradle generate` only if the folder exists (fallback to bundled copy).

- [ ] **Step 2:** Run `rm -rf out && ./gradlew generate` and verify: `out/varcond.html` has 58 `id="VARCOND-` anchors, `out/scripts.html` has 37 `SCRIPT_COMMAND-` anchors, `out/transformers.html` has 52 `TRANSFORMER-` anchors, no `no lexer literal`/dangling links; `grep -c "keyproject/key" .github/workflows/static.yml` = 0.

- [ ] **Step 3:** Update ledger `.superpowers/sdd/2026-12-27-key-docs-json/progress.md`; commit.
