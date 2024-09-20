package org.blackburn.lamden.language

import org.antlr.v4.runtime.CharStreams
import org.antlr.v4.runtime.CommonTokenStream
import org.antlr.v4.runtime.tree.ParseTreeWalker
import org.blackburn.lamden.grammar.LamdenLexer
import org.blackburn.lamden.grammar.LamdenParser
import org.blackburn.lamden.intermediate.TransformationRules

class MyLamdenParser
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
