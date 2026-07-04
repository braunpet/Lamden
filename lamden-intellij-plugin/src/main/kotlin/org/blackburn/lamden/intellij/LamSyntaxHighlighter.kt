package org.blackburn.lamden.intellij

import com.intellij.lexer.Lexer
import com.intellij.openapi.editor.DefaultLanguageHighlighterColors
import com.intellij.openapi.editor.HighlighterColors
import com.intellij.openapi.editor.colors.TextAttributesKey
import com.intellij.openapi.fileTypes.SyntaxHighlighterBase
import com.intellij.psi.tree.IElementType
import org.blackburn.lamden.grammar.LamdenLexer

object LamHighlightingColors {
    val KEYWORD = TextAttributesKey.createTextAttributesKey("LAM_KEYWORD", DefaultLanguageHighlighterColors.KEYWORD)
    val STRING = TextAttributesKey.createTextAttributesKey("LAM_STRING", DefaultLanguageHighlighterColors.STRING)
    val NUMBER = TextAttributesKey.createTextAttributesKey("LAM_NUMBER", DefaultLanguageHighlighterColors.NUMBER)
    val COMMENT = TextAttributesKey.createTextAttributesKey("LAM_LINE_COMMENT", DefaultLanguageHighlighterColors.LINE_COMMENT)
    val IDENTIFIER = TextAttributesKey.createTextAttributesKey("LAM_IDENTIFIER", DefaultLanguageHighlighterColors.IDENTIFIER)
    val OPERATOR = TextAttributesKey.createTextAttributesKey("LAM_OPERATOR", DefaultLanguageHighlighterColors.OPERATION_SIGN)
    val BRACES = TextAttributesKey.createTextAttributesKey("LAM_BRACES", DefaultLanguageHighlighterColors.BRACES)
    val PARENTHESES = TextAttributesKey.createTextAttributesKey("LAM_PARENTHESES", DefaultLanguageHighlighterColors.PARENTHESES)
    val BRACKETS = TextAttributesKey.createTextAttributesKey("LAM_BRACKETS", DefaultLanguageHighlighterColors.BRACKETS)
    val DOT = TextAttributesKey.createTextAttributesKey("LAM_DOT", DefaultLanguageHighlighterColors.DOT)
    val COMMA = TextAttributesKey.createTextAttributesKey("LAM_COMMA", DefaultLanguageHighlighterColors.COMMA)
    val BAD_CHARACTER = TextAttributesKey.createTextAttributesKey("LAM_BAD_CHARACTER", HighlighterColors.BAD_CHARACTER)
}

/**
 * Maps [LamElementTypes] (derived from [LamdenLexer]'s own token vocabulary — see
 * [LamElementTypes.fromAntlr]) to editor colors. The token *sets* below are the only place that
 * needs updating if the grammar's keyword/operator tokens change; no lexer logic is duplicated.
 */
class LamSyntaxHighlighter : SyntaxHighlighterBase() {

    override fun getHighlightingLexer(): Lexer = LamLexerAdapter()

    override fun getTokenHighlights(tokenType: IElementType?): Array<TextAttributesKey> {
        val key = when (tokenType) {
            null -> return emptyArray()
            LamElementTypes.SOFT_KEYWORD -> LamHighlightingColors.KEYWORD
            LamElementTypes.LINE_COMMENT -> LamHighlightingColors.COMMENT
            LamElementTypes.BAD_CHARACTER -> LamHighlightingColors.BAD_CHARACTER
            in KEYWORD_TYPES -> LamHighlightingColors.KEYWORD
            in STRING_TYPES -> LamHighlightingColors.STRING
            in NUMBER_TYPES -> LamHighlightingColors.NUMBER
            in IDENTIFIER_TYPES -> LamHighlightingColors.IDENTIFIER
            in OPERATOR_TYPES -> LamHighlightingColors.OPERATOR
            in BRACE_TYPES -> LamHighlightingColors.BRACES
            in PAREN_TYPES -> LamHighlightingColors.PARENTHESES
            in BRACKET_TYPES -> LamHighlightingColors.BRACKETS
            in DOT_TYPES -> LamHighlightingColors.DOT
            in COMMA_TYPES -> LamHighlightingColors.COMMA
            else -> return emptyArray()
        }
        return arrayOf(key)
    }

    companion object {
        private fun types(vararg antlrTypes: Int) = antlrTypes.map { LamElementTypes.fromAntlr(it) }.toSet()

        private val KEYWORD_TYPES = types(
            LamdenLexer.JOIN, LamdenLexer.FROM, LamdenLexer.AS,
            LamdenLexer.ROOT, LamdenLexer.PARENT, LamdenLexer.FLATMAP, LamdenLexer.BOOL
        )
        private val STRING_TYPES = types(LamdenLexer.STRING)
        private val NUMBER_TYPES = types(LamdenLexer.NUMBER)
        private val IDENTIFIER_TYPES = types(LamdenLexer.IDENT)
        private val OPERATOR_TYPES = types(
            LamdenLexer.ASSIGN, LamdenLexer.PLUS, LamdenLexer.EQ, LamdenLexer.NEQ,
            LamdenLexer.LTE, LamdenLexer.GTE, LamdenLexer.LT, LamdenLexer.GT,
            LamdenLexer.QMARK, LamdenLexer.BANG, LamdenLexer.STAR
        )
        private val BRACE_TYPES = types(LamdenLexer.LBRACE, LamdenLexer.RBRACE)
        private val PAREN_TYPES = types(LamdenLexer.LPAREN, LamdenLexer.RPAREN)
        private val BRACKET_TYPES = types(LamdenLexer.LBRACK, LamdenLexer.RBRACK)
        private val DOT_TYPES = types(LamdenLexer.DOT)
        private val COMMA_TYPES = types(LamdenLexer.COMMA)
    }
}
