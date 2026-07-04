package org.blackburn.lamden.intellij

import com.intellij.extapi.psi.ASTWrapperPsiElement
import com.intellij.lang.ASTNode
import com.intellij.lang.ParserDefinition
import com.intellij.lang.PsiParser
import com.intellij.lexer.Lexer
import com.intellij.openapi.project.Project
import com.intellij.psi.FileViewProvider
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.tree.IFileElementType
import com.intellij.psi.tree.TokenSet
import org.antlr.v4.runtime.BaseErrorListener
import org.antlr.v4.runtime.CharStreams
import org.antlr.v4.runtime.CommonTokenStream
import org.antlr.v4.runtime.RecognitionException
import org.antlr.v4.runtime.Recognizer
import org.antlr.v4.runtime.Token
import org.blackburn.lamden.grammar.LamdenLexer
import org.blackburn.lamden.grammar.LamdenParser

/** One ANTLR syntax error, with an offset range already resolved against the parsed text. */
data class LamSyntaxError(
    val message: String,
    val line: Int,
    val charPositionInLine: Int,
    val startOffset: Int,
    val endOffset: Int
)

/** The full ANTLR parse tree plus every syntax error collected while producing it. */
data class LamParseResult(
    val tree: LamdenParser.FileContext,
    val errors: List<LamSyntaxError>
)

/**
 * Parses `.lam` source text with the real, generated ANTLR grammar (`Lamden.g4` in the main
 * project) — the single source of truth for both the DSL runtime and this plugin. [LamAnnotator]
 * and [LamSemanticAnnotator] both call [parse] instead of re-implementing any part of the
 * grammar; they only interpret the resulting [LamdenParser.FileContext] / error list.
 */
object LamParserFacade {

    fun parse(text: String): LamParseResult {
        val errors = mutableListOf<LamSyntaxError>()
        val listener = object : BaseErrorListener() {
            override fun syntaxError(
                recognizer: Recognizer<*, *>?,
                offendingSymbol: Any?,
                line: Int,
                charPositionInLine: Int,
                msg: String?,
                e: RecognitionException?
            ) {
                val (start, end) = resolveRange(text, offendingSymbol as? Token, line, charPositionInLine)
                errors += LamSyntaxError(msg ?: "Syntax error", line, charPositionInLine, start, end)
            }
        }

        val lexer = LamdenLexer(CharStreams.fromString(text))
        lexer.removeErrorListeners()
        lexer.addErrorListener(listener)

        val tokens = CommonTokenStream(lexer)
        val parser = LamdenParser(tokens)
        parser.removeErrorListeners()
        parser.addErrorListener(listener)

        val tree = parser.file()
        return LamParseResult(tree, errors)
    }

    /**
     * Resolves the best available [TextRange][com.intellij.openapi.util.TextRange]-like (start,
     * end) pair for a syntax error. Parser errors always carry an offending [Token], whose
     * `startIndex`/`stopIndex` are plain character offsets into the same text IntelliJ shows in
     * the editor, so those are used directly. Lexer errors carry no token, only `line`/`column`,
     * so the offset is derived by walking the text; a missing/EOF token collapses to a
     * zero-length range at the end of input, which is widened by one character (the last real
     * character before EOF) so the editor always has something visible to underline.
     */
    private fun resolveRange(text: String, token: Token?, line: Int, col: Int): Pair<Int, Int> {
        val (start, end) = if (token != null) {
            token.startIndex.coerceIn(0, text.length) to (token.stopIndex + 1).coerceIn(0, text.length)
        } else {
            val s = offsetOfLineColumn(text, line, col)
            s to (s + 1).coerceAtMost(text.length)
        }
        return if (end > start) start to end else (start - 1).coerceAtLeast(0) to start.coerceAtLeast(1).coerceAtMost(text.length)
    }

    private fun offsetOfLineColumn(text: String, line: Int, col: Int): Int {
        var currentLine = 1
        var idx = 0
        while (currentLine < line && idx < text.length) {
            if (text[idx] == '\n') currentLine++
            idx++
        }
        return (idx + col).coerceIn(0, text.length)
    }
}

/**
 * Minimal [ParserDefinition] producing a flat, single-level PSI tree: one [LamFile] with every
 * token as a direct leaf child. This tree is *not* what drives syntax or semantic checking — both
 * re-parse the file text directly with [LamParserFacade] — it exists only so the platform has a
 * [com.intellij.psi.PsiFile] to attach [LamSyntaxHighlighter] and the annotators to. A full typed
 * PSI tree (à la Grammar-Kit) is explicitly out of scope for this MVP.
 */
class LamParserDefinition : ParserDefinition {
    override fun createLexer(project: Project): Lexer = LamLexerAdapter()

    override fun createParser(project: Project): PsiParser = PsiParser { root, builder ->
        val rootMarker = builder.mark()
        while (!builder.eof()) {
            builder.advanceLexer()
        }
        rootMarker.done(root)
        builder.treeBuilt
    }

    override fun getFileNodeType(): IFileElementType = LamElementTypes.FILE

    override fun getWhitespaceTokens(): TokenSet = TokenSet.create(LamElementTypes.WHITESPACE)

    override fun getCommentTokens(): TokenSet = TokenSet.create(LamElementTypes.LINE_COMMENT)

    override fun getStringLiteralElements(): TokenSet = TokenSet.create(LamElementTypes.fromAntlr(LamdenLexer.STRING))

    override fun createElement(node: ASTNode): PsiElement = ASTWrapperPsiElement(node)

    override fun createFile(viewProvider: FileViewProvider): PsiFile = LamFile(viewProvider)
}
