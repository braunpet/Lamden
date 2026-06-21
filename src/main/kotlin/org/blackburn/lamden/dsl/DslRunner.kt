package org.blackburn.lamden.dsl

import org.antlr.v4.runtime.CharStreams
import org.antlr.v4.runtime.CommonTokenStream
import org.blackburn.lamden.grammar.LamdenLexer
import org.blackburn.lamden.grammar.LamdenParser
import org.blackburn.lamden.transform.TransformEngine
import org.blackburn.lamden.treemodel.Node
import java.io.File

fun Node.transformFrom(
    script: String,
    registry: FunctionRegistry = FunctionRegistry.withBuiltins()
): Node {
    val lexer   = LamdenLexer(CharStreams.fromString(script))
    val tokens  = CommonTokenStream(lexer)
    val parser  = LamdenParser(tokens)
    val tree    = parser.file()

    val assignments = AstBuilder().build(tree)
    val rules       = DslCompiler(registry).compile(assignments)

    return TransformEngine.evaluate(this, rules).also { it.name = this.name }
}

fun Node.transformFrom(
    file: File,
    registry: FunctionRegistry = FunctionRegistry.withBuiltins()
): Node = transformFrom(file.readText(), registry)
