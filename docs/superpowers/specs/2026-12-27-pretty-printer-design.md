# Design: Canonical Pretty-Printing via kotlin-prettyprinting

Date: 2026-12-27
Status: Approved

## Goal

Make generated taclet/symbol definitions readable: canonical layout (clauses on
their own indented lines), normalized spacing, safe parenthesis pairing, and
dark-mode-safe colors — by using the already-declared
`io.github.wadoon:kotlin-prettyprinting:1.1.0` (Wadler/Pottier `Document`
algebra) instead of the hand-rolled string concatenator.

## Current defects (PrettyPrinterStr, pp.kt)

1. Whitespace chaos: source whitespace tokens are concatenated verbatim and
   `defaultResult() = " "` injects a space per token; layout is inherited from
   arbitrary `.key` file indentation.
2. No structure: `\find`, `\replacewith`, `\heuristics`, … flow into one long
   line.
3. Rainbow-paren stack (`LinkedList.pop`, pp.kt:629) underflows on some
   definitions (`NoSuchElementException`), producing raw-source placeholders;
   colors are inline `style="color:#…"` (unusable in dark mode).
4. A parallel `PrettyPrinterDoc` visitor (pp.kt:55) already builds
   `io.github.wadoon.pp.Document`s and an unused `pretty()` helper exists
   (pp.kt:39) — dead code.

## Approved output style (canonical reformat)

Source layout is ignored; layout is generated:

```
assignment {
  \find (
    \modality { #allmodal } { .. #loc = #se; .. } (post)
  )
  \replacewith (
    { #loc := #se } \modality { #allmodal } { .. .. } (post)
  )
  \heuristics (simplify_prog, simplify_prog_subset, ...);
}
```

Spacing rules: no space after `( { [` and `\`-clause keywords' following
paren; no space before `) } ] , ;`; one space after `, ;`; breakable spaces
between remaining tokens; `group`ed so overlong lines break at paren/brace
boundaries (render width 100).

## Design

### 1. Upgrade `PrettyPrinterDoc` (pp.kt)

- `pretty()` becomes the single rendering entry point:
  `Engine.pretty(doc, State(100, 0.9))`-style invocation (exact call kept
  compatible with the library's API).
- **Token spacing**: in `visitToken`, emit tokens via a small
  no-space-before/no-space-after classification (punctuation sets) joined by
  `breakableSpace`; everything inside a `group` so the engine decides
  space-vs-break.
- **Clause layout**: structural overrides on the taclet contexts
  (`TacletContext` exposes `ASSUMES()`, `FIND()`, `VARCOND()`, `SCHEMAVAR()`,
  `term()`, `seq()`, `termorseq()`, `goalspecs()` — verified against
  key.core-3.0.0). Each clause renders as
  `hardline + nest(INDENT=2, keyword + body)`; the taclet body is
  `group(braces(nest(INDENT, clauses)))`. Declarations (sorts, functions,
  predicates) keep token-stream printing with the new spacing rules.
- **Paren pairing**: underflow-proof stack (pop only when non-empty; unmatched
  closer renders as a plain token); opening paren renders
  `fancystring("<span class=\"paren-N\">(</span>", 1)` and the matching close
  uses the same N, cycling N over 4 classes. No inline styles.
- **Kept**: cross-reference links (`ref()`/`visitFuncpred_name`/`visitSortId`)
  and `schema-variable` spans as `fancystring`s.

### 1b. Pretty-print Java inside modalities (approved addition)

The KeY parser delivers modality bodies as one raw `PROGRAM` token (e.g.
`{.. #loc = #se; ..}` between `\modality{#allmodal}` and `\endmodality`) —
there is no Java AST. `visitToken` therefore canonicalizes the program text
itself when it sees `KeYLexer.PROGRAM`:

- minimal tokenization of the program text: schema variables (`#name`),
  wildcards (`..`, `...`), dotted identifiers, operators (`:=`, `=`, `==`,
  `!=`, `<`, `>`, `<=`, `>=`, `+`, `-`, `*`, `/`, `&&`, `||`, `!`), and
  punctuation (`( ) { } ; ,`);
- layout: one statement per line (split at `;` on brace depth 0), `{`
  increases indent by `INDENT`, `}` on its own line at the outer indent;
  spaces around binary operators and `:=`; no space before `; , )`;
- result: `hardline`-joined `fancystring` lines inside the modality block,
  so the Document engine keeps the block aligned with the taclet layout.

### 2. Switch the site to it (pages.kt)



`FileVisitor.printDefinition` uses `pretty(ctx, index, currentContext,
usageIndex)` instead of `PrettyPrinterStr`. The placeholder fallback for
printing failures stays (belt and braces).

### 3. Delete `PrettyPrinterStr`

Removed once the test suite passes — dead code after the switch.

### 4. CSS (style.css)

`.paren-0`–`.paren-3` color rules for light and dark schemes (four hues with
adequate contrast in both).

## Out of scope

Semantic taclet model (approach B), proof-script/varcond printers beyond what
the shared visitor already covers, changes to documentation content.

## Testing

New `PrettyPrinterTest` (JUnit): parse small `.key` snippets via
`ParsingFacade` into temp files; assert via `pretty()`:
- layout: output contains `\n  \\find(`-style clause lines; closing `}` on its
  own line;
- spacing: no `" ,"`/`" )"`/`"( "` sequences; no double spaces in flat text;
- safety: `mapForeach{true,true}`-style inputs and the previously-crashing
  constructs print without exception, with balanced `paren-` span counts;
- HTML integrity: emitted `fancystring` markup keeps
  `class="paren-N"`/`schema-variable`/links parseable (regex checks).
Existing suites stay green, including `GenerationTest.all in-page links
resolve to anchors` (with the printer fixed, the placeholder path should no
longer trigger for map.key).
