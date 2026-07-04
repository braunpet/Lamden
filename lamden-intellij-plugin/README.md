# Lamden IntelliJ Plugin

Provides editor support for `.lam` transformation files.

Features:
- file type registration
- syntax highlighting
- ANTLR-based syntax validation
- basic semantic checks for aliases, scopes, and built-in function arity

## Architecture

This plugin is deliberately built to **not duplicate the ANTLR grammar** (`Lamden.g4`) that lives
in the main Maven project (`src/main/antlr4/org/blackburn/lamden/grammar/Lamden.g4`):

- The main project is installed to the local Maven repository (`mvn install`), and this Gradle
  project depends on the resulting `org.lamden:lamden` artifact purely to reuse its
  ANTLR-generated `LamdenLexer`/`LamdenParser`/`LamdenBaseListener` classes (all of Lamden's other
  transitive dependencies — Kotlin stdlib, FreeMarker, kaml, kotlinx-serialization, commons-* — are
  excluded; the plugin never touches the transform/codegen runtime, only the grammar classes).
- **Highlighting** (`LamLexerAdapter`) adapts the real `LamdenLexer` to IntelliJ's `Lexer`
  contract. The one pragmatic addition is filling the "gaps" ANTLR's lexer leaves for `-> skip`
  tokens (`WS`, `LINE_COMMENT`) — IntelliJ requires full, contiguous token coverage of the file, so
  those gaps are re-scanned by a tiny, narrowly-scoped helper (only "is this a `#` comment or blank
  space"), not a second copy of the grammar.
- **Syntax checking** (`LamAnnotator`) fully parses the file text with the real
  `LamdenLexer`/`LamdenParser` on every check and reports every ANTLR syntax error as an editor
  annotation.
- **Semantic checking** (`LamSemanticAnnotator` / `LamSemanticChecker`) walks the resulting ANTLR
  parse tree to check the same alias/scope rules the DSL compiler (`DslCompiler.kt`) enforces at
  compile time: reserved alias names, alias shadowing, unknown aliases, `parent()` outside any
  block, and `required`/`optional`/`default` arity.
- PSI is intentionally minimal: `LamParserDefinition` produces one flat `LamFile` with every token
  as a direct leaf child. It exists only so the platform has something to attach the highlighter
  and annotators to — it is not used for the actual checks, which re-parse the file text directly.

## Run locally

From the repo root, first build and install the main Lamden artifact so this plugin can depend on
its ANTLR classes:

```bash
mvn install -DskipTests
```

Then, from `lamden-intellij-plugin/`, launch a sandboxed IntelliJ IDEA with the plugin installed:

```bash
./gradlew runIde
```

To run the plugin's test suite:

```bash
./gradlew test
```

Whenever `Lamden.g4` changes in the main project, re-run `mvn install` so this plugin picks up the
regenerated grammar classes.

## Limitations

- no path validation against YAML models yet
- no completion yet
- no navigation/refactoring yet
- PSI is a single flat leaf-token tree, not a typed syntax tree — no structural PSI-based features
  (find usages, rename, structure view) are available yet
