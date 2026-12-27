# tadoc — Generation of Taclet Documentation

A documentation generator for the [KeY theorem prover](https://key-project.org):
it parses KeY rule files (`.key`) and produces a static HTML reference of the
declared **sorts, functions, predicates, options, proof scripts and taclets**
together with their doc comments.

**Author: Alexander Weigl** under GPLv2+

## Features

- **Canonical pretty-printing.** Definitions are re-rendered from the parsed
  syntax tree — clause-per-line taclet layout (`\find`, `\replacewith`,
  `\heuristics`, …), normalized spacing, canonicalized Java program text inside
  modalities, and `<[sort]>` generic arguments displayed as `<sort>`.
- **Safe parenthesis pairing.** Matching parens are wrapped in
  `.paren-0`–`.paren-3` CSS classes (colored, light and dark scheme).
- **Cross references.** Sorts, functions, predicates, rulesets and grammar
  keywords are hyperlinked; every definition has an anchor permalink and a
  copy button.
- **Search.** Client-side search (`search.json` + `search.js`) over all symbols.
- **Recursive rule file discovery.** All `.key` files of the rules package —
  including subdirectories such as `sequence/`, `heap/`, `set/`, `float/` —
  are collected and documented.
- Self-contained static output: no JavaScript framework, no build step needed
  to serve it.

## Usage

Generate the documentation for the rule files shipped with `key.core` (the
default, used by the GitHub Pages deployment):

```sh
./gradlew generate      # writes to out/
```

Or run the CLI directly on your own rule files:

```sh
./gradlew run --args="-o out-dir myRules.key otherRules/" 
```

Options: `-o/--output FOLDER` selects the output directory (default `target`),
`--use-default-classpath` collects the `.key` files from `key.core`'s rules
package instead of the given inputs.

The generated pages are plain static HTML; point any web server at the output
folder or open `index.html` directly.

## Development

```sh
./gradlew test          # unit + generation tests
./gradlew generate      # full site generation into out/
```

The pretty printer lives in
[`src/main/kotlin/io/github/wadoon/tadoc/pp.kt`](src/main/kotlin/io/github/wadoon/tadoc/pp.kt)
and is covered by `PrettyPrinterTest` / `DeclRenderingTest` against real rule
files from `key.core` (see `src/test/resources/rules/`).

## Deployment

`main` is deployed to <https://wadoon.github.io/key-tacletdoc/> via the
`static.yml` GitHub Actions workflow, which runs `gradle generate` and publishes
the `out/` folder to GitHub Pages.
