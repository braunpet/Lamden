package org.blackburn.lamden.dsl

import org.blackburn.lamden.dsl.ast.*
import org.blackburn.lamden.grammar.LamdenParser

internal class AstBuilder {

    fun build(ctx: LamdenParser.FileContext): List<AstStatement> =
        ctx.statement().map { buildStatement(it) }

    private fun buildStatement(ctx: LamdenParser.StatementContext): AstStatement = when (ctx) {
        is LamdenParser.AssignmentStmtContext -> buildAssignment(ctx.assignment())
        is LamdenParser.CollBlockStmtContext  -> buildCollBlock(ctx.collBlock())
        else -> error("Unbekannter Statement-Typ: ${ctx::class.simpleName}")
    }

    private fun buildAssignment(ctx: LamdenParser.AssignmentContext): AstStatement.Assignment {
        val target = ctx.targetPath().step().map { buildStep(it) }
        val source = buildExpr(ctx.expr())
        return AstStatement.Assignment(target, source)
    }

    private fun buildCollBlock(ctx: LamdenParser.CollBlockContext): AstStatement.CollectionBlock {
        val target = buildBlockHead(ctx.blockHead())
        val base   = buildBlockSource(ctx.blockSource(), ctx.alias?.text)
        val groupBy = ctx.groupByClause()?.let { gb ->
            AstGroupBy(buildExpr(gb.keyExpr), gb.groupAlias.text)
        }
        val sortBy = ctx.sortByClause()?.sortKey()?.map { sk ->
            val direction = when (sk.direction?.text) {
                "desc" -> AstSortDirection.DESC
                else   -> AstSortDirection.ASC
            }
            AstSortKey(buildExpr(sk.expr()), direction)
        } ?: emptyList()
        val body = ctx.statement().map { buildStatement(it) }
        return AstStatement.CollectionBlock(target, AstSourcePipeline(base, groupBy, sortBy), body)
    }

    /**
     * [trailingAlias] ist der optionale `as alias` direkt vor der öffnenden Blockklammer; er
     * gehört zur einfachen (ggf. konkatenierten/gejointen) Source. Ein `flatMap` bringt seine
     * beiden Aliase dagegen schon eingebettet mit ([LamdenParser.FlatMapBlockSourceContext]),
     * [trailingAlias] ist für ihn irrelevant.
     */
    private fun buildBlockSource(ctx: LamdenParser.BlockSourceContext, trailingAlias: String?): AstBlockSource =
        if (ctx is LamdenParser.FlatMapBlockSourceContext) {
            AstBlockSource.FlatMap(
                outer      = buildBlockHead(ctx.outer),
                outerAlias = ctx.outerAlias?.text,
                inner      = buildBlockHead(ctx.inner),
                innerAlias = ctx.innerAlias?.text
            )
        } else {
            AstBlockSource.Simple(buildBlockSourceExpr(ctx), trailingAlias)
        }

    private fun buildBlockSourceExpr(ctx: LamdenParser.BlockSourceContext): AstExpr = when (ctx) {
        is LamdenParser.SingleBlockSourceContext ->
            AstExpr.Path(listOf(buildBlockHead(ctx.blockHead())))
        is LamdenParser.JoinKeyBlockSourceContext ->
            AstExpr.Join(
                AstExpr.Path(listOf(buildBlockHead(ctx.left))),
                AstExpr.Path(listOf(buildBlockHead(ctx.right))),
                ctx.key.text
            )
        is LamdenParser.JoinBlockSourceContext ->
            AstExpr.Join(
                AstExpr.Path(listOf(buildBlockHead(ctx.left))),
                AstExpr.Path(listOf(buildBlockHead(ctx.right))),
                null
            )
        is LamdenParser.ConcatBlockSourceContext ->
            AstExpr.Concat(
                buildBlockSourceExpr(ctx.left),
                AstExpr.Path(listOf(buildBlockHead(ctx.right)))
            )
        else -> error("Unbekannter BlockSource-Typ: ${ctx::class.simpleName}")
    }

    private fun buildBlockHead(ctx: LamdenParser.BlockHeadContext): AstStep.Collection = when (ctx) {
        is LamdenParser.PlainBlockHeadContext    -> AstStep.Collection(ctx.IDENT().text, null)
        is LamdenParser.FilteredBlockHeadContext -> AstStep.Collection(ctx.IDENT().text, buildFilter(ctx.filterExpr()))
        else -> error("Unbekannter BlockHead-Typ: ${ctx::class.simpleName}")
    }

    private fun buildStep(ctx: LamdenParser.StepContext): AstStep = when (ctx) {
        is LamdenParser.CollStepContext     -> AstStep.Collection(ctx.IDENT().text, null)
        is LamdenParser.FilteredStepContext -> AstStep.Collection(ctx.IDENT().text, buildFilter(ctx.filterExpr()))
        is LamdenParser.EdgeStepContext     -> AstStep.Edge(ctx.IDENT().text)
        else                                -> error("Unbekannter Step-Typ: ${ctx::class.simpleName}")
    }

    private fun buildFilter(ctx: LamdenParser.FilterExprContext): AstFilterExpr = when (ctx) {
        is LamdenParser.CompareFilterExprContext   ->
            AstFilterExpr.Compare(ctx.IDENT().text, ctx.compOp().text, parseScalar(ctx.scalar()))
        is LamdenParser.ExistsFilterExprContext    ->
            AstFilterExpr.Exists(ctx.IDENT().text, negated = false)
        is LamdenParser.NotExistsFilterExprContext ->
            AstFilterExpr.Exists(ctx.IDENT().text, negated = true)
        is LamdenParser.PredicateFilterExprContext -> {
            val args = ctx.filterCallArgs()?.filterCallArg()?.map { arg ->
                when (arg) {
                    is LamdenParser.PathFilterArgContext   ->
                        AstFilterArg.Path(arg.IDENT().map { it.text })
                    is LamdenParser.RootFilterArgContext   ->
                        AstFilterArg.RootPath(arg.IDENT().map { it.text })
                    is LamdenParser.ParentFilterArgContext ->
                        AstFilterArg.ParentPath(arg.IDENT().map { it.text })
                    is LamdenParser.AliasFilterArgContext  ->
                        AstFilterArg.AliasPath(arg.alias.text, arg.IDENT().drop(1).map { it.text })
                    is LamdenParser.ScalarFilterArgContext ->
                        AstFilterArg.Scalar(parseScalar(arg.scalar()))
                    else -> error("Unbekannter FilterCallArg-Typ: ${arg::class.simpleName}")
                }
            } ?: emptyList()
            AstFilterExpr.Predicate(ctx.IDENT().text, args)
        }
        else -> error("Unbekannter FilterExpr-Typ: ${ctx::class.simpleName}")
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
            buildFuncOrGuard(ctx.name.text, args)
        }
        is LamdenParser.RootExprContext    ->
            AstExpr.Path(ctx.step().map { buildStep(it) }, AstPathRoot.Root)
        is LamdenParser.ParentExprContext  ->
            AstExpr.Path(ctx.step().map { buildStep(it) }, AstPathRoot.Parent)
        is LamdenParser.AliasExprContext   ->
            AstExpr.Path(ctx.step().map { buildStep(it) }, AstPathRoot.Alias(ctx.alias.text))
        is LamdenParser.PathExprContext    ->
            AstExpr.Path(ctx.step().map { buildStep(it) })
        is LamdenParser.LitExprContext     ->
            AstExpr.Literal(parseLiteral(ctx.literal()))
        else -> error("Unbekannter Expr-Typ: ${ctx::class.simpleName}")
    }

    /**
     * `required`/`optional`/`default` are built-in missing-value constructs, not registrable
     * user functions (see [org.blackburn.lamden.dsl.ast.AstExpr.Required]): they need to observe
     * whether an argument resolved at all, which a normal function only sees as `null`. They are
     * recognized here by name — the grammar parses them as ordinary [LamdenParser.FuncExprContext]
     * — and their arity is validated immediately since the grammar itself allows any arg count.
     */
    private fun buildFuncOrGuard(name: String, args: List<AstExpr>): AstExpr = when (name) {
        "required" -> {
            if (args.size != 1) error("required(...) erwartet genau 1 Argument, aber ${args.size} wurden übergeben")
            AstExpr.Required(args[0])
        }
        "optional" -> {
            if (args.size != 1) error("optional(...) erwartet genau 1 Argument, aber ${args.size} wurden übergeben")
            AstExpr.Optional(args[0])
        }
        "default" -> {
            if (args.size != 2) error("default(...) erwartet genau 2 Argumente, aber ${args.size} wurden übergeben")
            AstExpr.Default(args[0], args[1])
        }
        else -> AstExpr.FuncCall(name, args)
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
