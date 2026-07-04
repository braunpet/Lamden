package org.blackburn.lamden.dsl

import org.antlr.v4.runtime.BaseErrorListener
import org.antlr.v4.runtime.CharStreams
import org.antlr.v4.runtime.CommonTokenStream
import org.antlr.v4.runtime.RecognitionException
import org.antlr.v4.runtime.Recognizer
import org.blackburn.lamden.grammar.LamdenLexer
import org.blackburn.lamden.grammar.LamdenParser
import org.blackburn.lamden.transform.TransformEngine
import org.blackburn.lamden.treemodel.Node
import java.io.File

/** Lässt Syntaxfehler sofort als Exception auffliegen, statt sie nur auf der Konsole zu protokollieren. */
private object ThrowingErrorListener : BaseErrorListener() {
    override fun syntaxError(
        recognizer: Recognizer<*, *>?,
        offendingSymbol: Any?,
        line: Int,
        charPositionInLine: Int,
        msg: String?,
        e: RecognitionException?
    ) {
        error("Syntaxfehler in Zeile $line:$charPositionInLine — $msg")
    }
}

fun Node.transformFrom(
    script: String,
    registry: FunctionRegistry = FunctionRegistry.withBuiltins()
): Node {
    val lexer = LamdenLexer(CharStreams.fromString(script))
    lexer.removeErrorListeners()
    lexer.addErrorListener(ThrowingErrorListener)

    val tokens = CommonTokenStream(lexer)
    val parser = LamdenParser(tokens)
    parser.removeErrorListeners()
    parser.addErrorListener(ThrowingErrorListener)

    val tree = parser.file()

    val statements = AstBuilder().build(tree)
    val rules      = DslCompiler(registry).compile(statements)

    return TransformEngine.evaluate(this, rules).also { it.name = this.name }
}

fun Node.transformFrom(
    file: File,
    registry: FunctionRegistry = FunctionRegistry.withBuiltins()
): Node = transformFrom(file.readText(), registry)
