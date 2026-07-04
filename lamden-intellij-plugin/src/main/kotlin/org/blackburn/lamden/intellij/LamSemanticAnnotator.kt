package org.blackburn.lamden.intellij

import com.intellij.lang.annotation.AnnotationHolder
import com.intellij.lang.annotation.ExternalAnnotator
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiFile
import org.antlr.v4.runtime.Token
import org.antlr.v4.runtime.tree.TerminalNode
import org.blackburn.lamden.grammar.LamdenParser

/** One semantic finding: a range in the source text, a severity, and a human-readable message. */
data class LamIssue(val startOffset: Int, val endOffset: Int, val severity: HighlightSeverity, val message: String)

/**
 * Walks the ANTLR parse tree ([LamdenParser.FileContext]) to check the scope/alias rules the DSL
 * compiler (`DslCompiler.kt` in the main project) enforces at compile time — reserved alias names,
 * alias shadowing, unknown aliases, `parent()` outside any block, and `required`/`optional`/
 * `default` arity. This is a deliberately independent, simplified re-check over the ParseTree
 * (not a reuse of `DslCompiler`, which is wired into building `TransformRule`s and isn't meant to
 * run against a possibly-invalid, editor-in-progress file) — but it mirrors the same rules so the
 * editor and the runtime never disagree about what's a valid alias reference.
 *
 * Chained `flatMap` (`.a[*] flatMap .b[*] flatMap .c[*]`) needs no special-case check here: the
 * grammar's `blockSource` rule only allows a `flatMap`'s `outer`/`inner` to be a plain `blockHead`,
 * never another `blockSource`, so a second `flatMap` in the same header is already a plain ANTLR
 * syntax error — [LamAnnotator] reports it without any help from this class.
 */
object LamSemanticChecker {

    /**
     * Reserved alias names: the DSL's own scope-reference keywords (`root`, `parent`), boolean
     * literals, the built-in missing-value constructs (`required`/`optional`/`default`), and the
     * grammar's structural keywords (`from`/`as`/`flatMap`/`join`). The latter four can never
     * actually reach an alias position — the lexer tokenizes them as keywords, not `IDENT` — so
     * this is defensive/documentation-only for them, matching `DslCompiler.reservedAliasNames`'s
     * same defensive inclusion of `true`/`false`.
     */
    private val RESERVED_ALIAS_NAMES = setOf(
        "root", "parent", "true", "false", "required", "optional", "default", "from", "as", "flatMap", "join"
    )

    fun check(file: LamdenParser.FileContext): List<LamIssue> {
        val issues = mutableListOf<LamIssue>()
        checkStatements(file.statement(), mutableListOf(), hasParent = false, issues)
        return issues
    }

    private fun checkStatements(
        statements: List<LamdenParser.StatementContext>,
        knownAliases: MutableList<String>,
        hasParent: Boolean,
        issues: MutableList<LamIssue>
    ) {
        for (stmt in statements) {
            when (stmt) {
                is LamdenParser.AssignmentStmtContext -> checkAssignment(stmt.assignment(), knownAliases, hasParent, issues)
                is LamdenParser.CollBlockStmtContext -> checkCollBlock(stmt.collBlock(), knownAliases, hasParent, issues)
            }
        }
    }

    private fun checkAssignment(
        a: LamdenParser.AssignmentContext,
        knownAliases: List<String>,
        hasParent: Boolean,
        issues: MutableList<LamIssue>
    ) {
        checkTargetPath(a.targetPath(), knownAliases, issues)
        checkExpr(a.expr(), knownAliases, hasParent, issues)
    }

    private fun checkTargetPath(tp: LamdenParser.TargetPathContext, knownAliases: List<String>, issues: MutableList<LamIssue>) {
        for (step in tp.step()) {
            if (step is LamdenParser.FilteredStepContext) checkFilterExpr(step.filterExpr(), knownAliases, issues)
        }
    }

    /**
     * The target `blockHead`'s own filter (if any) and every source-side `blockHead`'s filter are
     * validated against the *ambient* alias scope — i.e. before this block's own alias(es) are
     * pushed — matching `DslCompiler.compileSimpleCollectionBlock`/`compileFlatMapCollectionBlock`:
     * a filter tests candidates before they get a scope of their own. The one exception, handled
     * explicitly below, is `flatMap`'s inner filter: the outer alias is already visible there.
     */
    private fun checkCollBlock(
        cb: LamdenParser.CollBlockContext,
        knownAliases: MutableList<String>,
        hasParent: Boolean,
        issues: MutableList<LamIssue>
    ) {
        checkBlockHeadFilter(cb.blockHead(), knownAliases, issues)

        when (val src = cb.blockSource()) {
            is LamdenParser.FlatMapBlockSourceContext -> {
                checkBlockHeadFilter(src.outer, knownAliases, issues)
                val outerAlias = src.outerAlias
                if (outerAlias != null) validateAliasDeclaration(outerAlias, knownAliases, issues)
                pushIfPresent(outerAlias, knownAliases)
                try {
                    checkBlockHeadFilter(src.inner, knownAliases, issues)
                    val innerAlias = src.innerAlias
                    if (innerAlias != null) validateAliasDeclaration(innerAlias, knownAliases, issues)
                    pushIfPresent(innerAlias, knownAliases)
                    try {
                        checkStatements(cb.statement(), knownAliases, hasParent = true, issues)
                    } finally {
                        popIfPresent(innerAlias, knownAliases)
                    }
                } finally {
                    popIfPresent(outerAlias, knownAliases)
                }
            }
            else -> {
                forEachBlockHead(src) { head -> checkBlockHeadFilter(head, knownAliases, issues) }

                val alias = cb.alias
                if (alias != null) validateAliasDeclaration(alias, knownAliases, issues)
                pushIfPresent(alias, knownAliases)
                try {
                    checkStatements(cb.statement(), knownAliases, hasParent = true, issues)
                } finally {
                    popIfPresent(alias, knownAliases)
                }
            }
        }
    }

    private fun forEachBlockHead(src: LamdenParser.BlockSourceContext, action: (LamdenParser.BlockHeadContext) -> Unit) {
        when (src) {
            is LamdenParser.SingleBlockSourceContext -> action(src.blockHead())
            is LamdenParser.JoinBlockSourceContext -> { action(src.left); action(src.right) }
            is LamdenParser.JoinKeyBlockSourceContext -> { action(src.left); action(src.right) }
            is LamdenParser.ConcatBlockSourceContext -> { forEachBlockHead(src.left, action); action(src.right) }
            is LamdenParser.FlatMapBlockSourceContext -> { action(src.outer); action(src.inner) }
        }
    }

    private fun pushIfPresent(alias: Token?, knownAliases: MutableList<String>) {
        if (alias != null) knownAliases.add(alias.text)
    }

    private fun popIfPresent(alias: Token?, knownAliases: MutableList<String>) {
        if (alias != null) knownAliases.removeAt(knownAliases.lastIndex)
    }

    private fun validateAliasDeclaration(aliasToken: Token, knownAliases: List<String>, issues: MutableList<LamIssue>) {
        val name = aliasToken.text
        when {
            name in RESERVED_ALIAS_NAMES ->
                issues += LamIssue(
                    range(aliasToken).startOffset, range(aliasToken).endOffset, HighlightSeverity.ERROR,
                    "Alias '$name' ist reserviert und darf nicht als Alias verwendet werden"
                )
            name in knownAliases ->
                issues += LamIssue(
                    range(aliasToken).startOffset, range(aliasToken).endOffset, HighlightSeverity.ERROR,
                    "Alias '$name' verdeckt einen bereits gebundenen Alias aus einem äußeren Block (Shadowing ist nicht erlaubt)"
                )
        }
    }

    private fun checkBlockHeadFilter(head: LamdenParser.BlockHeadContext, knownAliases: List<String>, issues: MutableList<LamIssue>) {
        if (head is LamdenParser.FilteredBlockHeadContext) checkFilterExpr(head.filterExpr(), knownAliases, issues)
    }

    private fun checkFilterExpr(f: LamdenParser.FilterExprContext, knownAliases: List<String>, issues: MutableList<LamIssue>) {
        if (f !is LamdenParser.PredicateFilterExprContext) return
        f.filterCallArgs()?.filterCallArg()?.forEach { arg ->
            if (arg is LamdenParser.AliasFilterArgContext) checkAliasReference(arg.alias, knownAliases, issues)
        }
    }

    /**
     * Recognizes and checks every place an alias can be *referenced* (as opposed to declared):
     * `alias.field` paths in ordinary expressions and `alias.field` predicate-filter arguments.
     * An identifier followed by `(` is always a [LamdenParser.FuncExprContext] (function call) at
     * the grammar level and never reaches this code as an [LamdenParser.AliasExprContext] — the
     * grammar itself keeps "looks like a function call" and "looks like an alias path" apart, so
     * there's no risk of misclassifying a function name (`concat`, `toMutability`, ...) as an
     * unknown alias.
     */
    private fun checkExpr(e: LamdenParser.ExprContext, knownAliases: List<String>, hasParent: Boolean, issues: MutableList<LamIssue>) {
        when (e) {
            is LamdenParser.ConcatExprContext -> {
                checkExpr(e.left, knownAliases, hasParent, issues)
                checkExpr(e.right, knownAliases, hasParent, issues)
            }
            is LamdenParser.JoinKeyExprContext -> {
                checkExpr(e.left, knownAliases, hasParent, issues)
                checkExpr(e.right, knownAliases, hasParent, issues)
            }
            is LamdenParser.JoinExprContext -> {
                checkExpr(e.left, knownAliases, hasParent, issues)
                checkExpr(e.right, knownAliases, hasParent, issues)
            }
            is LamdenParser.FuncExprContext -> {
                val args = e.argList()?.expr() ?: emptyList()
                checkArity(e.name, args.size, issues)
                args.forEach { checkExpr(it, knownAliases, hasParent, issues) }
            }
            is LamdenParser.RootExprContext -> Unit // root() is always valid
            is LamdenParser.ParentExprContext -> {
                if (!hasParent) {
                    val r = range(e.PARENT())
                    issues += LamIssue(
                        r.startOffset, r.endOffset, HighlightSeverity.WARNING,
                        "parent() ist hier nicht verfügbar: kein umschließender Collection-Scope"
                    )
                }
            }
            is LamdenParser.AliasExprContext -> checkAliasReference(e.alias, knownAliases, issues)
            is LamdenParser.PathExprContext -> Unit // plain `.field` path, nothing to check
            is LamdenParser.LitExprContext -> Unit
        }
    }

    private fun checkAliasReference(aliasToken: Token, knownAliases: List<String>, issues: MutableList<LamIssue>) {
        val name = aliasToken.text
        if (name !in knownAliases) {
            val r = range(aliasToken)
            issues += LamIssue(r.startOffset, r.endOffset, HighlightSeverity.ERROR, "Unbekannter Alias: '$name'")
        }
    }

    private fun checkArity(nameToken: Token, argCount: Int, issues: MutableList<LamIssue>) {
        val expected = when (nameToken.text) {
            "required", "optional" -> 1
            "default" -> 2
            else -> return
        }
        if (argCount != expected) {
            val plural = if (expected == 1) "Argument" else "Argumente"
            val r = range(nameToken)
            issues += LamIssue(
                r.startOffset, r.endOffset, HighlightSeverity.ERROR,
                "'${nameToken.text}(...)' erwartet genau $expected $plural, aber $argCount wurden übergeben"
            )
        }
    }

    private fun range(token: Token): TextRange = TextRange(token.startIndex, token.stopIndex + 1)
    private fun range(node: TerminalNode): TextRange = range(node.symbol)
}

/**
 * Wires [LamSemanticChecker] up as an [ExternalAnnotator], reusing [LamParserFacade] the same way
 * [LamAnnotator] does. Kept as a second annotator (rather than folded into [LamAnnotator]) so
 * syntax and semantic checks stay independently registrable/testable, per the task's separation
 * of "syntax check" and "semantic check" concerns.
 */
class LamSemanticAnnotator : ExternalAnnotator<String, List<LamIssue>>() {

    override fun collectInformation(file: PsiFile): String = file.text

    override fun doAnnotate(collectedInfo: String): List<LamIssue> {
        val result = LamParserFacade.parse(collectedInfo)
        return LamSemanticChecker.check(result.tree)
    }

    override fun apply(file: PsiFile, annotationResult: List<LamIssue>, holder: AnnotationHolder) {
        val length = file.textLength
        for (issue in annotationResult) {
            val range = TextRange(issue.startOffset.coerceIn(0, length), issue.endOffset.coerceIn(0, length))
            if (range.isEmpty) continue
            holder.newAnnotation(issue.severity, issue.message).range(range).create()
        }
    }
}
