# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build & Test Commands

```bash
# Build the project (also generates ANTLR4 parser from grammar)
mvn compile

# Run all tests
mvn test

# Run a single test class
mvn test -Dtest=TestDsl

# Run a specific test method
mvn test -Dtest=TestDsl#myTestMethod

# Full build including test
mvn package
```

ANTLR4 sources are generated into `target/generated-sources/antlr4/` during `compile`. The grammar lives at `src/main/antlr4/org/blackburn/lamden/grammar/Lamden.g4`.

## Architecture

The project has two packages with distinct responsibilities:

### `org.blackburn.lamden` — Tree Model & Transformation

**Tree model** (`treemodel/`): Two node types form an untyped tree.
- `Node` — named node holding either a scalar `value` (leaf) or named child nodes. Never both.
- `NodeCollection` — ordered list of `Node` elements (repeating structures). Both extend `AbstractNode`.
- `CollectionMergeStrategy` — sealed class controlling how two `NodeCollection`s are merged: `Auto`, `ById`, `ByIndex`, `Concat`, `ByKey`.
- `TreeMerge` — implements `mergeWith` on both node types.
- `YamlParser` — converts a YAML string into a `Node` tree.

**Internal (Kotlin) DSL** (`transform/`): Builds `TransformRule` objects via `TransformBuilder`. The entry point is `Node.transform { }` (extension function at the bottom of `TransformEngine.kt`).
- `TransformRule` — target `PathExpr` + `RuleSource` + optional sub-rules.
- `RuleSource` — either `Single(path, transforms, nodeTransform)` or `Multi(paths, fn)`.
- `PathExpr` — sealed hierarchy: `EdgeStep`, `CollectionStep`, `CombinedStep`, `Chain`, `Literal`.
- `TransformEngine` — pure evaluation: walks rules against source, builds fresh result tree.

**External (LAM) DSL** (`dsl/`): Parses `.lam` scripts into an AST, compiles to `TransformRule`s, then hands off to `TransformEngine`.
- `Lamden.g4` → ANTLR4-generated `LamdenLexer` / `LamdenParser`.
- `AstBuilder` — visits the ANTLR parse tree, produces `AstStatement` / `AstExpr` / `AstStep`.
- `DslCompiler` — converts AST into `TransformRule`s. Flat assignments are grouped by shared collection prefix; block syntax compiles directly in order.
- `DslRunner` — extension `Node.transformFrom(script, registry)` wiring lexer → parser → AST → compile → evaluate.
- `FunctionRegistry` — holds named value functions (`register`, `registerMulti`) and predicate functions (`registerPredicate`). Built-ins: `uppercase`, `lowercase`, `trim`, `toString`, `toInt`, `toDouble`.

### `org.blackburn.towerbridge` — Code Generation (FreeMarker)

Bridges the Lamden tree model to FreeMarker templates for code generation.
- `NodeMapAdapter.kt` — `AbstractNode.toMap()` converts a tree to `Map<String, Any>` / `List<Any>` for FreeMarker.
- `RenderTemplate` — renders a FreeMarker template string against a data model map.
- `RenderTemplateToFile` — renders to a file.
- `LoadTemplate` — loads a `.ftl` template from resources.

### End-to-End Example

`DomainToCode.kt` shows the full pipeline:
1. YAML domain model → `YamlParser` → `Node` tree
2. `Node.transformFrom(lamScript, registry)` → transformed `Node` tree (code model)
3. `AbstractNode.toMap()` → FreeMarker data model
4. FreeMarker template → generated Kotlin source

The generated output lands in `src-gen/`.

## Key Invariants

- A `Node` is either a leaf (has `value`) or an inner node (has children). Setting `value` on a node with children, or calling `edge()`/`edges()` on a leaf, throws immediately.
- Transformations are always non-destructive: the source tree is never mutated; every result is a fresh tree.
- The external DSL uses whitelist semantics: only fields explicitly named in a rule appear in the output.
- Flat-assignment grouping in `DslCompiler.groupRules()` is order-independent within a group, but block-syntax rules preserve document order and append to the same target collection.
