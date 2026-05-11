This is a tiny language server for the LOGO language. It's most likely not fit for general use. Only goto definition, semantic highlighting, and hover are implemented, with some quirks.

## Building

Build with
```
gradlew shadowJar
```

on Linux/MacOS and

```
gradlew.bat shadowJar
```

on Windows.

## Running

I only tested this with LSP4ij, but any generic client should be capable of running the server. You'll need java installed on your computer. The command to run is

```
java -jar <path-to-repo>/build/libs/logo-lsp-1.0-SNAPSHOT-all.jar
```

You will also need to configure your client to use the server with appropriate file extensions/language IDs. The expected language ID is `logo`.

## Architecture (and a post-mortem)

This server is built on top of [the LSP4J library](https://github.com/eclipse/lsp4j), and attempts to match the linked implementation of LOGO closely. I built it with scalability in mind, though I imagine a proper implementation would have to start over with the lessons learned here.

I made the mistake of treating LOGO how I would any other language. As such, I was prepared to write a lexer, a parser, and an AST parser (with variables and procedures already indexed). Unfortunately, LOGO has runtime-dependent semantics, to the point where deciding whether a list is code or just data is not possible via static analysis. Coupled with poor documentation on the site, my former unawareness of why LOGO is considered a Lisp dialect, and time constraints (partially due to a busy semester), the project turned out rather messy.

As such, parentheses are treated like they would be in a non-lisp-like language, which surprisingly doesn't break parsing all that much (it would if I were to provide diagnostics). Single dots are parsed as 0.0, negation (unary `-`) is handled properly, though via a hack, all the parser does is recognize lists and arrays, and the AST lowering step could be considered the actual parser.

Whenever a document changes, it's parsed in full, immutable after that step is over. All requests related to the document are data reads.

Semantic tokens are implemented in a rather basic way, though with an easy path for improvement. Given more time, it would be entirely possible to add semantics to individual instructions. For example, the `label` instruction could easily treat lists given to it as strings, `make` could be interpreted as, for example, `val` would in Kotlin, and so on.

Definition requests are also more for demonstration, than functionality. I'm not conducting any ambitious static analysis, so no guess is made as to which mutation is the actually first one. As such, I made the decision to return a list of all mutations. Scoping is not respected, and `make`s and `to`s in lists that are pure data (never executed) are still interpreted as deinitions. Parameter declarations in procedures are recognized as variable mutations, not respecting scoping rules.

Hovering on primitives provides a short piece of documentation on them.

The pieces to provide diagnostics are there, expressions could report their types (with some accuracy), though special care would have to be taken to parse parenthesis-surrounded calls properly, possibly requiring a minor rewrite. At least partial scoping support would be possible via modifying the `Visitor` interface a little. The same way one could provide support for most other language features. Support for incremental parsing would require at least a partial rewrite, although support for incremental/partial semantic tokens reporting is probably entirely possible without fundamental changes.

`Main.kt` contains only the brief boilerplate for running the server defined in `Server.kt`. Within the `logo` package, `lex.kt` provides a lexer, `parse.kt` provides a parser, and `Program.kt` provides the AST parser – the final structure of a single file. `primitives.kt` contain the deifnitions of all LOGO primitives. `Document.kt` aggregates the results and and performs a few traversals of the parsed program to prepare for requests. `LogoError` provides the baseline for diagnostics.

A more representative example of how I approach writing compilers is at [Geo-AID](https://github.com/Geo-AID/Geo-AID).