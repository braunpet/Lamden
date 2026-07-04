package org.blackburn.lamden.intellij

import com.intellij.lang.annotation.AnnotationHolder
import com.intellij.lang.annotation.ExternalAnnotator
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiFile

/**
 * Full-file ANTLR syntax validation for `.lam` files.
 *
 * Implemented as an [ExternalAnnotator] rather than a plain [com.intellij.lang.annotation.Annotator]:
 * this check always wants the *whole* file text parsed once with the real grammar, which is
 * exactly what [ExternalAnnotator] is for — [doAnnotate] runs off the UI thread, so a full
 * re-parse on every keystroke never blocks typing (files this DSL targets are small, so this is
 * simple and fast enough without further caching).
 */
class LamAnnotator : ExternalAnnotator<String, LamParseResult>() {

    override fun collectInformation(file: PsiFile): String = file.text

    override fun doAnnotate(collectedInfo: String): LamParseResult = LamParserFacade.parse(collectedInfo)

    override fun apply(file: PsiFile, annotationResult: LamParseResult, holder: AnnotationHolder) {
        val length = file.textLength
        for (error in annotationResult.errors) {
            val range = TextRange(
                error.startOffset.coerceIn(0, length),
                error.endOffset.coerceIn(0, length)
            )
            if (range.isEmpty) continue
            holder.newAnnotation(HighlightSeverity.ERROR, error.message).range(range).create()
        }
    }
}
