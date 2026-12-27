# Design: HTML Documentation Redesign for key-tacletdoc

Date: 2026-12-27
Status: Approved

## Goal

Make the generated user documentation (https://wadoon.github.io/key-tacletdoc/)
visually modern and practically usable — search, dark mode, copyable
definitions, stable anchors — while keeping the project's core property:
**tadoc generates self-contained static HTML with no external framework.**

Rejected alternatives (recorded for context): MkDocs Material / VitePress /
Docusaurus (framework re-platform — rejected: we want direct control over the
generated HTML), Pagefind (optional future search upgrade, see §6).

## Current problems

1. Index pages are unstructured link walls (hundreds of inline links).
2. Blog-template CSS (Pure CSS layout) looks dated; no dark mode.
3. No search across ~2000+ symbols.
4. Taclet/symbol definitions are plain monospace blocks: no copy button, no
   permalink anchors.
5. Bugs: `rgb(240, 2200, 200)` is an invalid color (style.css:251);
   "Transfomers" typo (pages.kt:363); noisy version line
   "Generated from version: heads/main on …".

## Scope

In scope:
- `src/main/resources/static/style.css` — full rewrite.
- `src/main/resources/static/search.js` — new file.
- `src/main/kotlin/io/github/wadoon/tadoc/pages.kt` — sidebar structure,
  search box, anchors, copy buttons, typo fix, version line.
- `src/main/kotlin/io/github/wadoon/tadoc/gen.kt` — emit `search.json`.
- `src/main/kotlin/io/github/wadoon/tadoc/app.kt` — copy `search.js` to output.
- Generator test on `src/test/resources/map.key`.

Out of scope: `pp.kt` pretty-printing quality (known bugs listed in README),
git-blame blocks (remain commented out), CI pipeline (no changes needed),
`pure.min.css` / `grid-responsive-min.css` (stay for grid utilities).

## Design

### 1. Stylesheet (`style.css` rewrite)

- **Design tokens** as CSS custom properties on `:root` and
  `[data-theme="dark"]`-independent dark values via
  `@media (prefers-color-scheme: dark)`: `--bg`, `--fg`, `--accent`
  (KeY blue), `--sidebar-bg`, `--border`, `--code-bg`, plus one accent color
  per `Symbol.Type` (reusing the existing green/blue/purple/orange coding).
- **Typography**: system sans-serif stack for prose, monospace stack for
  formulas; base font 16px, line-height 1.6. Drop Georgia serif.
- **Index pages**: each symbol-type region becomes a card grid
  (`display: grid; grid-template-columns: repeat(auto-fill, minmax(220px, 1fr))`);
  each card lists its symbols as a compact list with a colored type badge.
- **Sidebar**: stays `position: fixed` on desktop, stacks on mobile (existing
  Pure grid classes remain); visually modernized (flat, subtle border, no
  uppercase-everything).
- Fix the invalid color and keep `.raw`, `.markdown`, `.symbol.*`,
  `.token.*` class names unchanged so existing output styles keep applying.

### 2. Sidebar & navigation (`pages.kt`)

- `commonHeader` gains, above the nav:
  - a **search box** (`<input id="search" type="search" placeholder="Search symbols ( / )">`)
    plus a results `<div id="search-results">`;
  - collapsible nav sections: each `Symbol.Type` group in `UL.navigation()`
    becomes a `<details>` element (`<summary>` = type title) with the symbol
    list inside. `<details open>` for the type(s) present on the current page.
- Version line compacted to `built from <version> · <date>` (no raw
  `heads/main` and no `java.util.Date` default formatting; use ISO date).
- Typo fix: "Transfomers" → "Transformers".

### 3. Search

- `gen.kt` adds a `SearchIndexStep` (`GenDocStep`) run in `GenDoc.run()` after
  indexing: writes `search.json` into the output folder. Schema:
  ```json
  [
    {"name": "store", "type": "FUNCTION", "page": "heap.html",
     "anchor": "FUNCTION-store", "category": "heap"}
  ]
  ```
  Fields: `name` = `displayName`, `type` = `Symbol.Type.name`, `page` +
  `anchor` derived from `Symbol.href` (split at `#`), `category` = page name
  (file the symbol is defined in) or empty for virtual pages. The existing
  `TokenSymbol` entries (grammar keywords, external links) are included with
  their external `href` and no anchor.
- `search.js` (vanilla, no dependencies, loaded deferred from every page):
  - fetches `search.json` once, caches in memory;
  - filter-as-you-type (case-insensitive substring on `name`, then `category`);
  - renders top 20 results as links (`page#anchor`), grouped visually by type
    using the type badge colors;
  - keyboard: `/` focuses the box (unless a text input is focused), `Esc`
    clears/blurs, `ArrowUp/Down` + `Enter` navigate results;
  - degrades silently: if `fetch` fails, the box hides itself.

### 4. Definitions (`pages.kt` FileVisitor)

- Each `h3`/`h4` symbol heading inside `FileVisitor` gets an **anchor
  permalink**: an `<a class="anchor" href="#<symbol.anchor>">#</a>` appended
  inside the heading, shown on hover via CSS (`visibility: hidden` → `visible`
  on `h3:hover`).
- Each `.raw` definition block gets a **copy button**: `<button class="copy"
  data-target>⧉</button>` positioned top-right; `search.js` (or a tiny inline
  block at the end of `search.js`) attaches a click handler that copies the
  `textContent` of the sibling `code` element via `navigator.clipboard`, with
  a brief "copied" state on the button. No inline `<script>` in generated
  pages; all behavior lives in the static `search.js`.
- The existing `small` "defined in: …" line is kept but styled as metadata.

### 5. Static asset copying (`app.kt`)

- `copyStaticFiles()` adds `search.js` (and keeps the three existing files).

### 6. Optional future upgrade

Pagefind (build-time full-text indexer over the generated HTML) can later
replace/augment the hand-rolled search with ranked full-text search over doc
comments. It requires a Node step in CI; deliberately deferred.

## Testing

- New generator test (JUnit, existing `src/test/resources/map.key` fixture):
  run indexing + search-index emission into a temp dir; assert
  `search.json` exists, is valid JSON, contains the fixture's taclet with
  correct `page`/`anchor`, and that emitted page HTML contains the search box,
  `details`-based nav, and anchor permalinks.
- Existing tests keep passing.
- Manual verification checklist before push:
  `gradle generate` → open `out/index.html`: search works (`/` shortcut),
  light/dark both readable (OS setting flip), index cards render, copy button
  copies a taclet definition, anchor permalinks produce working deep links,
  mobile layout (narrow window) stacks sidebar.

## Risks / notes

- `pure.min.css` grid classes are kept, so the fixed-sidebar layout continues
  to work during the CSS rewrite.
- `search.json` size: ~2000 symbols × ~100 bytes ≈ 200 KB — acceptable for a
  single fetch; gzip served by GitHub Pages reduces it further.
- Anchor scheme (`$type-$target`) is unchanged, so pre-existing external deep
  links into the site remain valid.
