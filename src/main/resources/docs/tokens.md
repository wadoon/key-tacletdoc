# KeY Token Reference

This page describes every keyword and operator of the KeY input language
(`.key` files) that can appear in a documented definition: its syntactic
usage and its meaning.

## File structure & includes

A `.key` file is a sequence of declarations, optionally preceded by a problem
statement, and possibly mixed with proof scripts and lemma declarations.

### \include

**Syntax:** `\include <file>;` at the top of a file.

**Semantics:** Loads the declarations of another rule file. The included
file's sorts, functions, predicates and taclets become available in the
including file; documentation links refer to the page of the file that
declares a symbol.

### \includeLDTs

**Syntax:** `\includeLDTs;`

**Semantics:** Includes the built-in LDT (logical data type) rule files,
which define the sorts and operations for integers, naturals, rationals,
strings and similar base theories.

### \programSource

**Syntax:** `\programSource [<file>];`

**Semantics:** Adds Java source files or classpath entries to the repository
of programs against which program assertions in modalities are parsed.

### \classpath, \bootclasspath

**Syntax:** `\classpath "<path>";` / `\bootclasspath "<path>";`

**Semantics:** Extends the Java classpath (or boot classpath) used to resolve
types of programs occurring in the file.

### \noDefaultClasses

**Syntax:** `\noDefaultClasses;`

**Semantics:** Disables the automatic inclusion of default Java classes
(e.g. `java.lang.Object`) into the type system.

### \javaSource

**Syntax:** `\javaSource "<folder>";`

**Semantics:** Sets the root folder of the Java source code that the
verification problem refers to.

### \chooseContract, \contracts, \invariants

**Syntax:** `\chooseContract [<name>];`, `\contracts;`, `\invariants;`

**Semantics:** Declare or select operation contracts and class invariants
that the proof obligation is built from. `\chooseContract` selects a specific
contract for the proof.

### \problem

**Syntax:** `\problem (sequent);`

**Semantics:** Declares the proof obligation: the sequent to be proven.
The problem's formulas make up the initial goal.

### \proofObligation

**Syntax:** `\proofObligation <name>;`

**Semantics:** Names a predefined proof obligation scenario instead of an
inline `\problem` sequent.

### \proof, \proofScript

**Syntax:** `\proof { … }` / `\proofScript { … }`

**Semantics:** Embeds a proof or a proof script (a sequence of tactics such
as `auto`) into the rule file. Mostly used for regression testing.

### \lemma

**Syntax:** `\lemma <name> { <formula> };`

**Semantics:** Declares a lemma: a formula that is proven once and can be
used as an assumption in other proofs.

### \profile

**Syntax:** `\profile "<name>";`

**Semantics:** Selects the prover profile, which controls which taclets and
strategies are active by default.

## Options & choices

### \settings

**Syntax:** `\settings { <key> = <value>; … }`

**Semantics:** Sets prover settings (e.g. strategy options) at file level.

### \optionsDecl, \withOptions

**Syntax:** `\optionsDecl { <category>:<option>; … }` /
`\withOptions(<category>:<option>, …)`

**Semantics:** `\optionsDecl` declares the choice categories and their
options (documented on the index page). `\withOptions` restricts a taclet or
declaration to be available only under the given choices, e.g.
`\rules((programRules: Java)) { … }`.

## Declarations

Declaration blocks introduce the sorts, functions, predicates and related
entities used by taclets and problems.

### \sorts

**Syntax:** `\sorts { <Sort>; … }`

**Semantics:** Declares one or more sorts (types of terms). Sort names are
referenced by functions, predicates and schema variables.

### \generic, \abstract, \proxy

**Syntax:** `\generic <Sort>;` / `\abstract <Sort>;` / `\proxy <Sort>;`

**Semantics:** Declares a sort with a special role: `generic` sorts can be
instantiated with other sorts (`<[T]>`), `abstract` sorts have no direct
elements and serve as upper bounds, `proxy` sorts represent Java types in
the sort hierarchy.

### \extends

**Syntax:** `<Sort> \extends <Sort>;` (inside `\sorts`)

**Semantics:** Declares an inclusion between sorts: every element of the
first sort is also an element of the second.

### \oneof

**Syntax:** `<Sort> \oneof { <id>, … };`

**Semantics:** Declares a sort whose domain consists exactly of the given
enumerated values.

### \alias

**Syntax:** `\alias <Sort> = <Sort>;`

**Semantics:** Introduces a sort as an abbreviation (alias) for another sort.

### \functions

**Syntax:** `\functions { [<sort>] <name>([<arg sorts>]); … }`

**Semantics:** Declares function symbols with their result and argument
sorts. Functions with no arguments are constants; the `\unique` modifier
declares that a constant is distinct from all others.

### \unique

**Syntax:** `\unique <sort> <name>;` (inside `\functions`)

**Semantics:** Declares a constant as unique: it is distinct from every other
unique constant and from default values.

### \free

**Syntax:** `\free <sort> <name>;` (inside `\functions` or `\predicates`)

**Semantics:** Declares a function or predicate as *free*: it may be added
to the antecedent without further side conditions.

### \predicates

**Syntax:** `\predicates { <name>([<arg sorts>]); … }`

**Semantics:** Declares predicate symbols, which form atomic formulas.

### \datatypes

**Syntax:** `\datatypes { <name> = <constructor>(<args>) | … ; }`

**Semantics:** Declares an algebraic data type with its constructors; the
generator automatically creates the usual axioms and destructors.

### \transformers

**Syntax:** `\transformers { \transform <name>(<args>) \target(<term>); … }`

**Semantics:** Declares transformers: term syntax that is translated to a
target term before proof search.

### \programVariables

**Syntax:** `\programVariables { <JavaType> <name>; … }`

**Semantics:** Declares program variables that occur in Java blocks of
modalities.

## Schema variables

Schema variables (written `#name`) are the placeholders of taclets; they are
instantiated when a taclet is matched.

### \schemaVariables

**Syntax:** `\schemaVariables { <decl>; … }`

**Semantics:** Declares the schema variables used by the taclets of the file.
Each declaration names a schema variable together with its kind and sort.

### \schemaVar

**Syntax:** `\schemaVar \term <Sort> <name>;` (inside a taclet)

**Semantics:** Declares a taclet-local schema variable, visible only inside
that taclet.

### \term

**Syntax:** `\term <Sort> <name>;` (in a schema variable declaration)

**Semantics:** Declares a schema variable that matches terms of the given
sort.

### \formula

**Syntax:** `\formula <name>;`

**Semantics:** Declares a schema variable that matches formulas.

### \program

**Syntax:** `\program <Sort|Name> <name>;`

**Semantics:** Declares a schema variable that matches a piece of Java
program text (a statement, expression or type, depending on the declared
name).

### \update

**Syntax:** `\update <name>;`

**Semantics:** Declares a schema variable that matches an update.

### \modalOperator

**Syntax:** `\modalOperator {<op>, …} <name>;`

**Semantics:** Declares a schema variable that matches modal operators such
as `<>` (diamond) or `[]` (box); the listed operators restrict what can be
matched.

### \variable

**Syntax:** `\variable <name>;`

**Semantics:** Declares a schema variable that matches bound logical
variables of quantifiers.

### \skolemTerm, \skolemFormula

**Syntax:** `\skolemTerm <Sort> <name>;` / `\skolemFormula <name>;`

**Semantics:** Declares schema variables that match Skolem terms or Skolem
formulas introduced during instantiation (used by rules that introduce fresh
constants).

## Taclet structure & clauses

A taclet is a proof rule. Inside `\rules { <name> { <clauses> }; }` (or the
choice-restricted variant) the clauses below describe matching and rewriting.

### \rules, \axioms

**Syntax:** `\rules { <taclet>; … }` / `\axioms { <taclet>; … }`

**Semantics:** Declares taclets. Taclets in `\axioms` are also active without
being heuristics; `\rules` may carry choice restrictions
(`\rules((<choice>)) { … }`).

### \assumes

**Syntax:** `taclet { \assumes(formulas) \find(…) … }`

**Semantics:** Additional formulas that must be matchable (as antecedent
assumptions) besides the `\find` pattern.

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

### \add

**Syntax:** `taclet { \find(…) \add(formula); }`

**Semantics:** Adds the given formula to the antecedent (or sequent) of the
goal instead of rewriting the find pattern.

### \addrules

**Syntax:** `taclet { \find(…) \addrules(<taclet>, …); }`

**Semantics:** Makes the given taclets locally available in the resulting
goals (e.g. induction rules that add their induction axioms).

### \addprogvars

**Syntax:** `taclet { … \addprogvars(<pv>, …); }`

**Semantics:** Declares additional program variables that the taclet's
replacement may introduce into program blocks.

### \heuristics

**Syntax:** `taclet { … \heuristics(<ruleset>, …) }`

**Semantics:** Assigns the taclet to one or more rule sets (heuristics) such
as `simplify_expand` or `alpha`; the strategy activates taclets of a rule set
in the given ordering.

### \heuristicsDecl

**Syntax:** `\heuristicsDecl { <name>, …; }`

**Semantics:** Declares the rule set names used by `\heuristics` in this
file.

### \closegoal

**Syntax:** `taclet { \find(…) \closegoal; }`

**Semantics:** The matched goal is closed (proven) when the taclet applies.

### \sameUpdateLevel, \ignoreUpdateLevel

**Syntax:** clause flags after `\find`, e.g. `\sameUpdateLevel;`

**Semantics:** Control where updates may occur when matching: `\sameUpdateLevel`
requires the find pattern to match below the same update, `\ignoreUpdateLevel`
allows matching in the update-free part of the sequent.

### \inSequentState

**Syntax:** `\inSequentState;`

**Semantics:** The taclet's find pattern may match anywhere in the sequent,
not only in the top-level goal formula.

### \antecedentPolarity, \succedentPolarity

**Syntax:** `\antecedentPolarity;` / `\succedentPolarity;`

**Semantics:** Restrict matching to the antecedent or the succedent of the
sequent, and require the matched subformula to occur in positive or negative
polarity respectively.

### \noninteractive

**Syntax:** `\noninteractive;`

**Semantics:** The taclet is applied automatically only; it is never offered
as an interactive suggestion.

### \displayname, \helptext

**Syntax:** `\displayname "<text>";` / `\helptext "<text>";`

**Semantics:** Provide a human-readable name and help text for the taclet,
shown in the GUI.

### \trigger

**Syntax:** `\trigger(<term>);`

**Semantics:** Declares a trigger term for the taclet; the automatic
strategy prefers the taclet when the trigger occurs in the goal.

### \avoid

**Syntax:** `\avoid;`

**Semantics:** Marks the taclet to be avoided by the automatic strategy
unless nothing else applies.

## Variable conditions

Variable conditions constrain the instantiation of schema variables. They
occur in `\varcond(…)` and are documented in detail on the
[varcond reference](varcond.html) page.

### \varcond

**Syntax:** `taclet { \varcond(<condition>, …) … }`

**Semantics:** Lists variable conditions that must hold for the taclet to be
applicable. Each condition constrains how schema variables may be
instantiated.

### \notFreeIn

**Syntax:** `\notFreeIn(<var>, <term>, …)`

**Semantics:** The logical variable must not occur free in the given terms;
used when a rule binds a variable that must be fresh.

### \different

**Syntax:** `\different(<term>, <term>)`

**Semantics:** The two instantiations must be syntactically different.

### \new

**Syntax:** `\new(<type>, <name>)`

**Semantics:** Instantiates a name schema variable with a fresh (unused)
name of the given type.

### \newTypeOf

**Syntax:** `\newTypeOf(<var>, <type>)`

**Semantics:** Instantiates a type schema variable with a fresh type derived
from the given term's type.

### \typeof

**Syntax:** `\typeof(<var>, <type>)`

**Semantics:** Binds the type schema variable to the type of the given term.

### \hasSort

**Syntax:** `\hasSort(<term>, <sort>)`

**Semantics:** Requires the given term to have the given sort.

### \elemSort, \hasElementarySort

**Syntax:** `\elemSort(<sort>, <sort>)` / `\hasElementarySort(<term>)`

**Semantics:** Relate a sort to its elementary (built-in) base sort, or
require a term's sort to be elementary.

### \isReference, \isReferenceArray, \isAbstractOrInterface, \isFinal, \isEnumType, \isInductVar

**Syntax:** unary type conditions, e.g. `\isReference(<type>)`

**Semantics:** Classify a Java type: reference type, array type, abstract
class or interface, final type, enumeration type.

### \isConstant, \enumConstant

**Syntax:** `\isConstant(<term>)` / `\isEnumConst(<term>)`

**Semantics:** The instantiation is a constant (literal) expression or an
enumeration constant.

### \isLocalVariable, \isStaticField, \isModelField, \isThisReference

**Syntax:** unary program conditions, e.g. `\isLocalVariable(<pv>)`

**Semantics:** Classify a program variable or reference: local variable,
static field, model field, or a `this` reference.

### \isObserver, \staticMethodReference, \mayExpandMethod

**Syntax:** `\isObserver(<method>, <term>)`, `\staticMethodReference(<method>)`,
`\mayExpandMethod(<method>)`

**Semantics:** Classify methods: observer methods (whose result depends only
on the heap state), static method references, and methods whose body may be
inlined.

### \isInStrictFp

**Syntax:** `\isInStrictFp(<program block>)`

**Semantics:** The program occurs inside a `strictfp` context, so
floating-point arithmetic follows strict semantics.

### \isArray, \isArrayLength

**Syntax:** `\isArray(<type>)` / `\isArrayLength(<term>)`

**Semantics:** The type is an array type; the term is an array length
expression.

### \final, \static

**Syntax:** `\final(<pv>)` / `\static(<pv>)`

**Semantics:** The program variable denotes a final or a static field.

### \containsAssignment

**Syntax:** `\containsAssignment(<program block>)`

**Semantics:** The program block contains at least one assignment.

### \freeLabelIn, \hasLabel, \isLabeled, \hasSubFormulas

**Syntax:** label conditions, e.g. `\hasLabel(<term>, <label>)`

**Semantics:** Inspect term labels: whether a term carries a specific label,
has any label of a kind, or a label is free in a term.

### \dependingOn, \disjointModuloNull, \metaDisjoint, \differentFields

**Syntax:** heap/locset conditions, e.g. `\dependingOn(<term>, <heap>, <object>)`

**Semantics:** Reason about heap dependencies: whether a term's value
depends on a location, and whether location sets are disjoint (modulo null
references).

### \equalUnique

**Syntax:** `\equalUnique(<term>, <term>, <sort>)`

**Semantics:** The two terms are equal and consist of unique constants, so
the equality may be used for rewriting.

### \same, \sameObserver

**Syntax:** `\same(<a>, <b>)` / `\sameObserver(<a>, <b>)`

**Semantics:** The two schema variables must be instantiated identically
(`\sameObserver` for observer method terms, taking the heap into account).

### \strict

**Syntax:** `\strict(<term>)`

**Semantics:** Requires a strict (non-underspecified) instantiation for the
schema variable.

### \newDependingOn

**Syntax:** `\newDependingOn(<var>, <term>)`

**Semantics:** The fresh variable may only depend on the given term; used
for object creation conditions.

### \newLocalVars

**Syntax:** `\newLocalVars(<pv>, …)`

**Semantics:** Introduces fresh local program variables for the loop scope
rule.

### \newLabel

**Syntax:** `\newLabel(<label>)`

**Semantics:** Instantiates a term label that does not clash with existing
labels.

### \storeTermIn, \storeStmtIn

**Syntax:** `\storeTermIn(<term>, <var>)` / `\storeStmtIn(<stmt>, <var>)`

**Semantics:** Binds a schema variable to the given term or statement during
instantiation.

### \hasInvariant, \getInvariant, \getFreeInvariant, \getVariant

**Syntax:** loop conditions, e.g. `\hasInvariant(<loop>)`

**Semantics:** Reason about loops: whether a loop carries an invariant,
extract the invariant (or free invariant) or the loop variant into schema
variables.

### \fieldType, \containerType, \inType, \issubtype, \instantiateGeneric

**Syntax:** type-binding conditions, e.g. `\fieldType(<field>, <type>)`

**Semantics:** Bind type schema variables to the declared type of a field,
the container element type, or the type an expression is used as.

### \applyUpdateOnRigid

**Syntax:** `\applyUpdateOnRigid(<update>, <term>)`

**Semantics:** Applies an update to a rigid term, used by update
simplification rules.

### \dropEffectlessElementaries, \dropEffectlessStores

**Syntax:** `\dropEffectlessElementaries(<update>, …)` etc.

**Semantics:** Remove update parts that have no effect on the sequent
elementaries or stores.

### \simplifyIfThenElseUpdate

**Syntax:** `\simplifyIfThenElseUpdate(<update>, …)`

**Semantics:** Simplifies updates whose expressions contain if-then-else
statements.

### \modifiability

**Syntax:** `\modifiable(<locset>, …)`

**Semantics:** Declares the modifiable location set used by
modifiable-clause reasoning.

## Term operators — logic

### \forall

**Syntax:** `\forall <sort> <var>; <formula>` (or `\forall <var>; <formula>`)

**Semantics:** Universal quantification: the formula holds for every
instantiation of the bound variable.

### \exists

**Syntax:** `\exists <sort> <var>; <formula>`

**Semantics:** Existential quantification: the formula holds for at least
one instantiation of the bound variable.

### \if, \then, \else

**Syntax:** `\if(<cond>) \then(<t1>) \else(<t2>)`

**Semantics:** Conditional term: evaluates to `t1` if `cond` holds, else to
`t2`. `\ifEx` is the partial variant: if the condition is not decidable the
term is undefined.

### \ifEx

**Syntax:** `\ifEx(<cond>) \then(<t1>) \else(<t2>)`

**Semantics:** As `\if`, but the branches may be partial terms; the result is
undefined when the taken branch is undefined.

### \subst

**Syntax:** `{ \subst <var>; <replacement> } <term>` — used in `\replacewith`
as `{\subst uSub; uSub1} t2`

**Semantics:** Substitution: replaces all free occurrences of the bound
variable in the term. In taclets it rewrites the parts of a matched pattern
that were not replaced.

### |

**Syntax:** `<f1> | <f2>`

**Semantics:** Logical disjunction.

### &

**Syntax:** `<f1> & <f2>`

**Semantics:** Logical conjunction.

### !

**Syntax:** `! <f>`

**Semantics:** Logical negation.

### ->

**Syntax:** `<f1> -> <f2>`

**Semantics:** Logical implication.

### <->

**Syntax:** `<f1> <-> <f2>`

**Semantics:** Logical equivalence (biimplication).

### =

**Syntax:** `<t1> = <t2>`

**Semantics:** Equality of terms.

### !=

**Syntax:** `<t1> != <t2>`

**Semantics:** Inequality of terms (also the Java "not equal" operator in
program text).

### true, false

**Syntax:** `true` / `false` as atomic formulas.

**Semantics:** The truth constants.

### ≼, ∈, ∅, ∪, ∩, ⊆, ⊑, ∖

**Syntax:** Unicode operators on location sets, e.g. `o ∈ <locset>`

**Semantics:** The set operators of location sets: precedes (may be
dereferenced before), membership, empty set, union, intersection, subset,
subsequence prefix, and set difference.

## Term operators — arithmetic & comparison

### +

**Syntax:** `<t1> + <t2>`

**Semantics:** Addition (integer, rational or string concatenation depending
on the sort).

### -

**Syntax:** `<t1> - <t2>` or `- <t>`

**Semantics:** Subtraction or unary negation.

### *

**Syntax:** `<t1> * <t2>`

**Semantics:** Multiplication.

### /

**Syntax:** `<t1> / <t2>`

**Semantics:** Division; on integers the result is underspecified for
non-exact division (rules like `div_nonNeg` refine it).

### %

**Syntax:** `<t1> % <t2>`

**Semantics:** Remainder (modulo); underspecified, refined by rules.

### ^

**Syntax:** `<t1> ^ <t2>`

**Semantics:** Exponentiation.

### ~

**Syntax:** `~ <t>`

**Semantics:** Bitwise complement (Java semantics in program text).

### <, <=, >, >=

**Syntax:** `<t1> < <t2>` etc.

**Semantics:** Arithmetic comparisons; on integers they are translated to
`<`/`≤` on the integer sort with the usual rules.

### .., «, »

**Syntax:** `<a>..<b>` and observer terms like `a.<b>@<heap>` (guillemets)

**Semantics:** `..` denotes an index range (e.g. in sequence or array
context); guillemets enclose observer-method terms such as
`arr[i].<length>@heap`.

### '

**Syntax:** `<term>'`

**Semantics:** The prime marks a term-labeled or instantiated variant of a
term (used by schema instantiation machinery).

## Updates

### ||

**Syntax:** `<u1> || <u2>`

**Semantics:** Parallel update: applies both updates simultaneously; conflicts
are resolved by the later assignment winning.

## Modalities & program text

### \termlabel

**Syntax:** `\termlabel(<label>)(<term>)` in transformer/term label declarations.

**Semantics:** Attaches or declares a term label: metadata attached to terms
that taclets and variable conditions can inspect.

### \modifiable

**Syntax:** `\modifiable(<locset>)` (in modifiable clause declarations)

**Semantics:** Declares the set of locations that a construct may modify;
used by the modifiable-clause machinery.

### \variables

**Syntax:** `\variables <sort> <name>, …;` (inside `\schemaVariables`)

**Semantics:** Declares schema variables that match bound variables of
quantifiers (like `\variable`, for a list).

### \not

**Syntax:** `\not<condition>(<args>)`, e.g. `\not\freeLabelIn(a, b)`

**Semantics:** Negates the variable condition that follows: the taclet only
applies when the negated condition does **not** hold (only supported for
conditions with negation support).

### ==>

**Syntax:** `<antecedent> ==> <succedent>` (in `\problem`)

**Semantics:** The sequent arrow: separates antecedent (assumptions) from
succedent (goal formulas).

### \modality

**Syntax:** `\modality{<ops>}{<program>} \end-modality(<post>)`, spelled
`\modality` and closed with `\end-modality`, `\>` or `\]`

**Semantics:** Embeds a Java program block in a term: the diamond/box modal
operator states that the postcondition holds after (some / every) terminating
execution of the program. The operator set (`#allmodal`, `#diamond`, `#box`,
…) restricts which modalities the schema variable matches.

## Literals & punctuation

### Literals

**Syntax:** `42`, `1.5`, `0x1F`, `0b101`, `'a'`, `"text"`

**Semantics:** Numeric and textual literals appear in terms and program
text.

### INT_LITERAL, BIN_LITERAL, HEX_LITERAL

**Syntax:** `42`, `0b101`, `0x1F`

**Semantics:** Integer literal tokens in decimal, binary or hexadecimal
notation.

### FLOAT_LITERAL, DOUBLE_LITERAL, REAL_LITERAL

**Syntax:** `1.5f`, `1.5`, `1.5e10`

**Semantics:** Floating point literals; `REAL_LITERAL` is the exact rational
representation used by the real arithmetic theory.

### CHAR_LITERAL, STRING_LITERAL, QUOTED_STRING_LITERAL

**Syntax:** `'a'`, `"text"`, `"quoted"`

**Semantics:** Character and string literals in program text and settings;
`QUOTED_STRING_LITERAL` is the backtick-quoted form used in settings values.

### IDENT

**Syntax:** `mapGet`, `s`, `x`

**Semantics:** An identifier: names of sorts, functions, predicates, taclets,
rule sets, program variables and schema variables (the latter prefixed with
`#`).

### MATCH_IDENT

**Syntax:** proof script syntax `match <ident>`

**Semantics:** Identifier token of the proof script `match` construct.

### (

**Syntax:** `(<term>)` — opening parenthesis.

**Semantics:** Opens a group, an argument list or a quantifier body.

### )

**Syntax:** grouping: `(<term>)`, argument lists: `f(a, b)`

**Semantics:** Parentheses group terms and enclose argument lists; the empty
pair `()` is the argument list of a nullary function or the unit of
quantifier bodies.

### {

**Syntax:** opens declaration blocks, taclet bodies and substitutions.

**Semantics:** Opening brace.

### }

**Syntax:** blocks: `\sorts { … }`, substitution `{ \subst x; t } term`,
taclet bodies `name { … }`

**Semantics:** Braces open and close declaration blocks, taclet bodies and
substitutions.

### [

**Syntax:** `a[i]` in program text.

**Semantics:** Opening square bracket (array access in Java program text).

### ]

**Syntax:** array access `a[i]` in program text; type brackets in `<[T]>`

**Semantics:** Square brackets occur in Java program text (array access) and
together with `<` `>` as type parameter brackets of generic instantiations.

### <[

**Syntax:** `cast<[int]>(x)` — opening type-parameter bracket.

**Semantics:** Together with `]>` it instantiates a generic operator or sort with a sort.

### ]>

**Syntax:** `cast<[int]>(x)`, `Set<[T]>`

**Semantics:** Type parameter brackets: `<[T]>` instantiates a generic
operator or sort with the sort `T`. KeY displays them as `<T>`.

### ;

**Syntax:** terminates declarations and taclets: `Map;`, `… };`

**Semantics:** The semicolon terminates sorts, functions, predicates,
includes, taclets and settings entries.

### ,

**Syntax:** argument and list separator: `f(a, b)`

**Semantics:** Separates items in argument lists, declaration lists and
variable conditions.

### .

**Syntax:** `a.b`, `a[i].<length>@heap`

**Semantics:** Field access and observer-term syntax in terms; package
separators in Java names (`a::b` uses `::` for full names).

### ()

**Syntax:** `f()` — empty argument list.

**Semantics:** The empty pair of parentheses is the argument list of a
nullary function or the empty quantifier/update body.

### :

**Syntax:** `label: <term>` and settings entries

**Semantics:** The colon separates labels from terms and keys from values.

### ::

**Syntax:** `int::select`, `\sort::<name>`

**Semantics:** Separates the sort (or receiver type) from the operator or
method name in fully qualified references.

### :=

**Syntax:** `<var> := <value>;` (in updates and Java program text)

**Semantics:** Assignment: in updates it binds a program variable to a value;
in program text it is the Java assignment operator.

### @

**Syntax:** `a.<length>@heap`

**Semantics:** Qualifies an observer term with the heap (or other context)
its value is taken in.

### #

**Syntax:** `#se`, `#allmodal`

**Semantics:** Prefix of every schema variable; the rest of the name is its
declaration name.
