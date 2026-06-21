package org.blackburn.lamden.dsl

import org.blackburn.lamden.dsl.ast.*
import org.blackburn.lamden.grammar.LamdenParser

internal class AstBuilder {

    fun build(ctx: LamdenParser.FileContext): List<AstAssignment> =
        ctx.assignment().map { buildAssignment(it) }

    private fun buildAssignment(ctx: LamdenParser.AssignmentContext): AstAssignment {
        val target = ctx.targetPath().step().map { buildStep(it) }
        val source = buildExpr(ctx.expr())
        return AstAssignment(target, source)
    }

    private fun buildStep(ctx: LamdenParser.StepContext): AstStep = when (ctx) {
        is LamdenParser.CollStepContext     -> AstStep.Collection(ctx.IDENT().text, null)
        is LamdenParser.FilteredStepContext -> AstStep.Collection(ctx.IDENT().text, buildFilter(ctx.filterExpr()))
        is LamdenParser.EdgeStepContext     -> AstStep.Edge(ctx.IDENT().text)
        else                                -> error("Unbekannter Step-Typ: ${ctx::class.simpleName}")
    }

    private fun buildFilter(ctx: LamdenParser.FilterExprContext): AstFilterExpr {
        val field = ctx.IDENT().text
        val op    = ctx.compOp().text
        val value = parseScalar(ctx.scalar())
        return AstFilterExpr(field, op, value)
    }

    private fun buildExpr(ctx: LamdenParser.ExprContext): AstExpr = when (ctx) {
        is LamdenParser.ConcatExprContext  ->
            AstExpr.Concat(buildExpr(ctx.left), buildExpr(ctx.right))
        is LamdenParser.JoinKeyExprContext ->
            AstExpr.Join(buildExpr(ctx.left), buildExpr(ctx.right), ctx.key.text)
        is LamdenParser.JoinExprContext    ->
            AstExpr.Join(buildExpr(ctx.left), buildExpr(ctx.right), null)
        is LamdenParser.FuncExprContext    -> {
            val args = ctx.argList()?.expr()?.map { buildExpr(it) } ?: emptyList()
            AstExpr.FuncCall(ctx.name.text, args)
        }
        is LamdenParser.PathExprContext    ->
            AstExpr.Path(ctx.step().map { buildStep(it) })
        is LamdenParser.LitExprContext     ->
            AstExpr.Literal(parseLiteral(ctx.literal()))
        else -> error("Unbekannter Expr-Typ: ${ctx::class.simpleName}")
    }

    private fun parseLiteral(ctx: LamdenParser.LiteralContext): Any = when {
        ctx.STRING() != null -> ctx.STRING().text.removeSurrounding("\"")
        ctx.NUMBER() != null -> parseNumber(ctx.NUMBER().text)
        ctx.BOOL()   != null -> ctx.BOOL().text == "true"
        else -> error("Unbekanntes Literal")
    }

    private fun parseScalar(ctx: LamdenParser.ScalarContext): Any = when {
        ctx.STRING() != null -> ctx.STRING().text.removeSurrounding("\"")
        ctx.NUMBER() != null -> parseNumber(ctx.NUMBER().text)
        ctx.BOOL()   != null -> ctx.BOOL().text == "true"
        else -> error("Unbekannter Scalar")
    }

    private fun parseNumber(text: String): Any =
        if (text.contains('.')) text.toDouble() else text.toInt()
}
