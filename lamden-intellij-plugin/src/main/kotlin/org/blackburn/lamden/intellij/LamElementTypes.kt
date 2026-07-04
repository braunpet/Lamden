package org.blackburn.lamden.intellij

import com.intellij.psi.tree.IElementType
import com.intellij.psi.tree.IFileElementType
import org.blackburn.lamden.grammar.LamdenLexer

/** A leaf token type for the Lamden language. */
class LamTokenType(debugName: String) : IElementType(debugName, LamLanguage) {
    override fun toString(): String = "LamTokenType.${super.toString()}"
}

/**
 * Element types used by the Lamden plugin.
 *
 * Real tokens are derived directly from [LamdenLexer]'s vocabulary — one [LamTokenType] per ANTLR
 * token name (`ASSIGN`, `FROM`, `IDENT`, ...) — instead of hand-declaring a parallel enum. This is
 * the crux of "don't duplicate the grammar": if `Lamden.g4` gains or renames a token, this mapping
 * follows automatically without touching plugin code.
 *
 * [LINE_COMMENT] and [WHITESPACE] are synthesized here because the grammar's `LINE_COMMENT` and
 * `WS` lexer rules use `-> skip`, so ANTLR's lexer never emits them as tokens at all (see
 * [LamLexerAdapter] for how the gaps they leave are filled back in for IntelliJ's editor, which
 * requires contiguous token coverage of the whole file).
 */
object LamElementTypes {
    val FILE = IFileElementType(LamLanguage)

    /** A single opaque node wrapping the whole (flat) token sequence — see [LamParserFacade]. */
    val CONTENT = LamTokenType("LAM_CONTENT")

    val LINE_COMMENT = LamTokenType("LINE_COMMENT")
    val WHITESPACE = LamTokenType("WHITESPACE")
    val BAD_CHARACTER = LamTokenType("BAD_CHARACTER")

    private val byAntlrType = HashMap<Int, LamTokenType>()

    /** Returns (creating and caching on first use) the [LamTokenType] for an ANTLR token type. */
    fun fromAntlr(antlrTokenType: Int): LamTokenType = byAntlrType.getOrPut(antlrTokenType) {
        val name = LamdenLexer.VOCABULARY.getSymbolicName(antlrTokenType) ?: "TOKEN_$antlrTokenType"
        LamTokenType(name)
    }

    /**
     * `required`, `optional`, `default` are ordinary `IDENT` tokens in the grammar — the DSL
     * compiler recognizes them by name while building the AST, not via dedicated lexer tokens
     * (see `AstBuilder.buildFuncOrGuard` in the main project). For highlighting purposes they
     * should still read as keywords, so [LamLexerAdapter] remaps `IDENT` tokens with this text to
     * a distinct type instead of the generic identifier one.
     */
    val SOFT_KEYWORDS = setOf("required", "optional", "default")
    val SOFT_KEYWORD = LamTokenType("SOFT_KEYWORD")
}
