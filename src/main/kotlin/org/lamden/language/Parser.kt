package org.lamden.language

import org.antlr.v4.runtime.CharStreams
import org.antlr.v4.runtime.CommonTokenStream
import org.antlr.v4.runtime.tree.ParseTreeWalker
import org.lamden.grammar.LamdenLexer
import org.lamden.grammar.LamdenParser
import org.lamden.intermediate.TransformationRules

class Parser
{
    fun parse(src: String): TransformationRules
    {
        var inputStream = CharStreams.fromString(src)
        var lexer = LamdenLexer(inputStream)
        var tokenStream = CommonTokenStream(lexer)
        var parser = LamdenParser(tokenStream)

        var fileContext = parser.file()
        var visitor = MyLamdenVisitor()
        ParseTreeWalker.DEFAULT.walk(visitor, fileContext)

        return visitor.transformationRules
    }
}
