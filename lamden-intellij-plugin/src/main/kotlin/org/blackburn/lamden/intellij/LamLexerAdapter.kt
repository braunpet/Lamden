package org.blackburn.lamden.intellij

import com.intellij.lexer.LexerBase
import com.intellij.psi.tree.IElementType
import org.antlr.v4.runtime.CharStreams
import org.antlr.v4.runtime.Token
import org.blackburn.lamden.grammar.LamdenLexer

/**
 * Adapts the ANTLR-generated [LamdenLexer] (built from the single source-of-truth grammar,
 * `Lamden.g4` in the main project) to IntelliJ's [com.intellij.lexer.Lexer] contract, so editor
 * highlighting reuses the exact same tokenization the DSL compiler uses — no second lexer/grammar
 * is hand-written.
 *
 * One wrinkle: `Lamden.g4`'s `LINE_COMMENT` and `WS` rules both use `-> skip`, so ANTLR's lexer
 * never emits tokens for them at all (not even on a hidden channel) — they simply vanish from the
 * token stream. IntelliJ, however, requires a lexer's tokens to cover the *entire* buffer with no
 * gaps. This adapter re-tokenizes the whole range in one pass at [start], and fills every gap
 * between two real ANTLR tokens with a synthesized [LamElementTypes.LINE_COMMENT] or
 * [LamElementTypes.WHITESPACE] token — a small, deliberately narrow bit of hand-written lexing
 * (only "is this a `#` comment or blank space"), not a duplicate of the DSL grammar itself.
 *
 * Files this size never warrant incremental re-lexing, so [getState] is always `0` and each
 * [start] call simply re-tokenizes its range from scratch.
 */
class LamLexerAdapter : LexerBase() {

    private data class Tok(val type: IElementType, val start: Int, val end: Int)

    private lateinit var buffer: CharSequence
    private var bufferEndOffset = 0
    private var tokens: List<Tok> = emptyList()
    private var index = 0

    override fun start(buffer: CharSequence, startOffset: Int, endOffset: Int, initialState: Int) {
        this.buffer = buffer
        this.bufferEndOffset = endOffset
        this.tokens = tokenize(buffer, startOffset, endOffset)
        this.index = 0
    }

    override fun getState(): Int = 0

    override fun getTokenType(): IElementType? = tokens.getOrNull(index)?.type

    override fun getTokenStart(): Int = tokens.getOrNull(index)?.start ?: bufferEndOffset

    override fun getTokenEnd(): Int = tokens.getOrNull(index)?.end ?: bufferEndOffset

    override fun advance() {
        if (index < tokens.size) index++
    }

    override fun getBufferSequence(): CharSequence = buffer

    override fun getBufferEnd(): Int = bufferEndOffset

    companion object {
        private fun tokenize(buffer: CharSequence, startOffset: Int, endOffset: Int): List<Tok> {
            val text = buffer.subSequence(startOffset, endOffset).toString()
            if (text.isEmpty()) return emptyList()

            val result = ArrayList<Tok>()
            var cursor = 0 // relative to `text`

            fun emitGap(gapStart: Int, gapEnd: Int) {
                var i = gapStart
                while (i < gapEnd) {
                    val c = text[i]
                    when {
                        c == '#' -> {
                            var j = i + 1
                            while (j < gapEnd && text[j] != '\n' && text[j] != '\r') j++
                            result += Tok(LamElementTypes.LINE_COMMENT, startOffset + i, startOffset + j)
                            i = j
                        }
                        c == ' ' || c == '\t' -> {
                            var j = i + 1
                            while (j < gapEnd && (text[j] == ' ' || text[j] == '\t')) j++
                            result += Tok(LamElementTypes.WHITESPACE, startOffset + i, startOffset + j)
                            i = j
                        }
                        else -> {
                            // Only WS/comments are ever skipped by the grammar, so this shouldn't
                            // normally happen — but stay contiguous rather than leaving a gap.
                            result += Tok(LamElementTypes.BAD_CHARACTER, startOffset + i, startOffset + i + 1)
                            i += 1
                        }
                    }
                }
            }

            val lexer = LamdenLexer(CharStreams.fromString(text))
            lexer.removeErrorListeners() // syntax errors are surfaced separately by LamAnnotator

            while (true) {
                val t = lexer.nextToken()
                if (t.type == Token.EOF) break
                if (t.startIndex > cursor) emitGap(cursor, t.startIndex)

                val elementType = if (t.type == LamdenLexer.IDENT && t.text in LamElementTypes.SOFT_KEYWORDS) {
                    LamElementTypes.SOFT_KEYWORD
                } else {
                    LamElementTypes.fromAntlr(t.type)
                }
                result += Tok(elementType, startOffset + t.startIndex, startOffset + t.stopIndex + 1)
                cursor = t.stopIndex + 1
            }
            if (cursor < text.length) emitGap(cursor, text.length)

            return result
        }
    }
}
