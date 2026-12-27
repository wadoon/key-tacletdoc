# KeY Token Reference

This page describes every keyword and operator of the KeY input language
(`.key` files) that can appear in a documented definition: its syntactic
usage and its meaning.

## Taclet structure

Clauses of a taclet. A taclet is KeY's fundamental proof rule: it matches a
pattern in the sequent and replaces it by new goals.

### \find

**Syntax:** `taclet { … \find(termorseq) … }`

**Semantics:** The pattern the taclet matches in a sequent. A taclet is
applicable whenever the `\find` pattern (and all `\assumes` formulas and
variable conditions) can be matched against sequent parts.

### \replacewith

**Syntax:** `taclet { \find(…) \replacewith(term) }`

**Semantics:** The replacement term(s) that the matched pattern is rewritten
to. Each replacement spawns a new goal; without `\replacewith` the taclet
only adds assumptions or closes the goal.
