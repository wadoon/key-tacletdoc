# Design: KeY Token Reference (`tokens.html`)

Date: 2026-12-27
Status: approved (user "go")

## Problem

Every grammar keyword linked in the generated definitions points to
`https://keyproject.github.io/key-docs/user/language/key-grammar/#Token-<NAME>`,
which contains no per-token explanation ("pathetic"). Users following e.g. the
`\find` link land on a bare token list.

## Goal

A first-class, integrated token reference:

1. An overview of all linked tokens.
2. Tokens clustered into use categories.
3. Syntactic usage + semantic meaning for every token/category.
4. All token links point to this page; it is indexed (search + tooltips).

## Decisions (from user)

- Scope: **all meaningful tokens** of the `JavaKeYLexer` vocabulary (~150),
  clustered into categories; lexer-only internals (WS, comments, error tokens)
  excluded.
- Descriptions: **fully written** for every token and category (drafted by the
  agent, reviewed by the user on the rendered page).
- Authoring: **one structured Markdown file** (`##` = category, `###` = token
  entry), bundled with the generator.
- Fallback: **always internal** — tokens without a hand-written entry get an
  auto-generated placeholder entry so every token anchor exists.

## Architecture

### Data source: `src/main/resources/docs/tokens.md`

Structured Markdown, bundled as resource:

```markdown
# KeY Token Reference

## Taclet structure
Category intro…

### \find
**Syntax:** `taclet { … \find(termorseq) … }`
**Semantics:** …
```

- `##` heading = category (order defines page order).
- `###` heading = token entry; heading text is the token's **literal spelling**
  as it appears in `.key` files (`\find`, `<=`, `{`, `modality`).
- Category intros and entries are free-form Markdown, rendered as-is.

Categories (draft): File structure & includes; Declarations; Schema variables;
Taclet structure & clauses; Variable conditions; Term operators — logic;
Term operators — arithmetic & comparison; Updates; Modalities & program text;
Options & choices; Rule sets; Literals & punctuation; Other tokens
(auto-generated).

Anchor scheme: `Token-<LITERALNAME>` (same `<NAME>` as the current external
key-docs links, e.g. `Token-FIND`, `Token-LESSEQUAL`) so existing deep links
keep working.

### Generation: `TokenDocModule`

New module following the `ScriptDocModule` pattern
(`src/main/kotlin/io/github/wadoon/tadoc/tokens/TokensPage.kt` or alongside
`VarcondDocPage.kt`):

1. **Parse** `tokens.md`: split on headings; map token spelling →
   (category, markdown body). Token spelling is resolved to vocabulary entries
   via `JavaKeYLexer.vocabulary` literal names (backslash keywords, operator
   spellings).
2. **Render** `tokens.html` via the existing `DefaultPage` infrastructure:
   TOC of categories; per category the intro paragraph and the token entries
   (rendered with the existing flexmark renderer); each entry gets
   `id="Token-<NAME>"`.
3. **Index**: for every lexer token, add/update its `Symbol.token(...)` so
   `url = "tokens.html"`, `target = "Token-<NAME>"`, `title` = first sentence
   of the description (reuses the `Symbol.title` tooltip mechanism from the
   varcond work). Described tokens keep their hand-written text; placeholder
   tokens get `title = null` and a generated one-liner entry:
   `` `<literal>` — KeY grammar token `<SYMBOLICNAME>`. `` under
   "Other tokens".
4. Wired into `GenDoc.run()` next to `scriptDoc`/`varcondDoc`:
   `tokenDoc.addToIndex()` + `tokenDoc.page(File(outputFolder, "tokens.html")).manifest()`.

### Link change: `gen.kt`

`Symbol.token(name, tokenType)` changes its target from the external key-docs
URL to `tokens.html` + `Token-<NAME>`. The printer (`pp.kt`) already renders
`Symbol.href` links for token symbols — no printer change needed.

### Navigation

`tokens.html` is listed in the sidebar navigation (like `varcond.html`,
`scripts.html`) and appears in `search.json` through the normal index.

## Error handling

- Token spellings in the Markdown that do not resolve to a lexer literal:
  warning via `Tadoc.errordpln`, entry still rendered (grouped under a
  "Misc" spot in its category) so typos are visible.
- Missing `tokens.md` resource: generation fails fast (assert), since the
  resource is bundled.

## Testing

1. **Completeness**: iterate all literal token types of `JavaKeYLexer`;
   render `tokens.html`; assert every `Token-<NAME>` anchor exists (this
   exercises the placeholder path).
2. **Links**: `PrettyPrinterTest`/`DeclRenderingTest` assert definitions link
   to `tokens.html#Token-…` and no longer to
   `keyproject.github.io/key-docs/user/language/key-grammar/`.
3. **Page**: `GenerationTest` — `tokens.html` exists, contains categories,
   sidebar links to it, `search.json` contains token entries.
4. **Tooltips**: a described token's `Symbol.title` equals its first sentence.

## Out of scope

- Java lexer tokens inside modalities (documented separately if needed).
- Migrating the varcond names (already point to `varcond.html`).
