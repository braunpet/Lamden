package org.blackburn.lamden.intellij

import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.openapi.editor.colors.TextAttributesKey
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import java.io.File

/**
 * End-to-end tests exercising the real registered pipeline (file type, highlighter, both
 * [com.intellij.lang.annotation.ExternalAnnotator]s) exactly as IntelliJ would run it on an open
 * editor — via [myFixture]'s [com.intellij.testFramework.fixtures.CodeInsightTestFixture.doHighlighting],
 * rather than re-testing [LamSemanticChecker] logic directly.
 */
class LamPluginTest : BasePlatformTestCase() {

    // --- 1. File type ---

    fun testFileIsRecognizedAsLamdenFile() {
        val file = myFixture.configureByText("test.lam", ".x = 1")
        assertEquals(LamFileType, file.fileType)
        assertEquals(LamLanguage, file.language)
    }

    // --- 2. Highlighting smoke test ---

    fun testHighlightingRecognizesTheMainTokenCategories() {
        myFixture.configureByText(
            "test.lam",
            """
            .packageName = required(root().packageName)

            .declarations[*] from .businessObjects[*] as bo {
                .name = required(bo.name)
                .kind = "DATA_CLASS"
            }
            """.trimIndent()
        )

        // Must not throw for any token in the file, and must classify at least these categories.
        val highlighter = LamSyntaxHighlighter()
        val lexer = highlighter.highlightingLexer
        lexer.start(myFixture.editor.document.text)
        val seen = mutableSetOf<TextAttributesKey>()
        while (lexer.tokenType != null) {
            highlighter.getTokenHighlights(lexer.tokenType).forEach { seen += it }
            lexer.advance()
        }
        assertTrue("expected a KEYWORD token (e.g. 'from')", LamHighlightingColors.KEYWORD in seen)
        assertTrue("expected a STRING token", LamHighlightingColors.STRING in seen)
        assertTrue("expected an IDENTIFIER token", LamHighlightingColors.IDENTIFIER in seen)
    }

    // --- 3. Valid script: no errors ---

    fun testValidScriptHasNoErrors() {
        myFixture.configureByText(
            "test.lam",
            """
            .declarations[*] from .businessObjects[*] as bo {
                .name = required(bo.name)
                .kind = "DATA_CLASS"

                .constructorParams[*] from .attributes[*] as attr {
                    .name = required(attr.name)
                    .owner = parent().name
                }
            }
            """.trimIndent()
        )
        val errors = myFixture.doHighlighting(HighlightSeverity.ERROR)
        assertTrue("expected no errors but found: ${errors.map { it.description }}", errors.isEmpty())
    }

    // --- 4. Syntax error: missing closing brace ---

    fun testMissingClosingBraceIsSyntaxError() {
        myFixture.configureByText(
            "test.lam",
            """
            .declarations[*] from .businessObjects[*] as bo {
                .name = required(bo.name)
            """.trimIndent()
        )
        val errors = myFixture.doHighlighting(HighlightSeverity.ERROR)
        assertFalse("expected a syntax error for the missing '}'", errors.isEmpty())
    }

    fun testIncompleteFunctionCallIsSyntaxError() {
        myFixture.configureByText("test.lam", ".x = required(")
        val errors = myFixture.doHighlighting(HighlightSeverity.ERROR)
        assertFalse(errors.isEmpty())
    }

    // --- 5. Reserved alias ---

    fun testReservedAliasIsError() {
        myFixture.configureByText(
            "test.lam",
            """
            .items[*] from .items[*] as root {
                .x = .name
            }
            """.trimIndent()
        )
        val errors = myFixture.doHighlighting(HighlightSeverity.ERROR)
        assertFalse(errors.isEmpty())
    }

    fun testReservedAliasParentIsError() {
        myFixture.configureByText(
            "test.lam",
            """
            .items[*] from .items[*] as parent {
                .x = .name
            }
            """.trimIndent()
        )
        val errors = myFixture.doHighlighting(HighlightSeverity.ERROR)
        assertFalse(errors.isEmpty())
    }

    // --- 6. Alias shadowing ---

    fun testAliasShadowingIsError() {
        myFixture.configureByText(
            "test.lam",
            """
            .a[*] from .a[*] as x {
                .b[*] from .b[*] as x {
                    .name = x.name
                }
            }
            """.trimIndent()
        )
        val errors = myFixture.doHighlighting(HighlightSeverity.ERROR)
        assertFalse(errors.isEmpty())
    }

    // --- 7. Unknown alias ---

    fun testUnknownAliasIsError() {
        myFixture.configureByText("test.lam", ".x = unknownAlias.name")
        val errors = myFixture.doHighlighting(HighlightSeverity.ERROR)
        assertFalse(errors.isEmpty())
    }

    fun testFunctionCallIsNeverMisreadAsUnknownAlias() {
        myFixture.configureByText("test.lam", ".x = concat(.a, .b)")
        val errors = myFixture.doHighlighting(HighlightSeverity.ERROR)
        assertTrue("a function call must not be flagged as an unknown alias", errors.isEmpty())
    }

    // --- 8. parent() outside a block ---

    fun testParentOutsideBlockIsFlagged() {
        myFixture.configureByText("test.lam", ".x = parent().name")
        val all = myFixture.doHighlighting()
        assertTrue(
            "expected an error or warning for top-level parent()",
            all.any { it.severity == HighlightSeverity.ERROR || it.severity == HighlightSeverity.WARNING }
        )
    }

    fun testParentInsideBlockIsAllowed() {
        myFixture.configureByText(
            "test.lam",
            """
            .items[*] from .items[*] {
                .owner = parent().name
            }
            """.trimIndent()
        )
        val errors = myFixture.doHighlighting(HighlightSeverity.ERROR)
        assertTrue(errors.isEmpty())
    }

    // --- 9. Built-in arity errors ---

    fun testBuiltinArityErrors() {
        myFixture.configureByText(
            "test.lam",
            """
            .x = required()
            .y = default(.a)
            """.trimIndent()
        )
        val errors = myFixture.doHighlighting(HighlightSeverity.ERROR)
        assertFalse(errors.isEmpty())
    }

    // --- Manual example file (examples/hochschule.lam) stays valid ---

    fun testExampleFileHasNoErrors() {
        val exampleFile = File("examples/hochschule.lam")
        assertTrue("examples/hochschule.lam not found at ${exampleFile.absolutePath}", exampleFile.exists())
        myFixture.configureByText("hochschule.lam", exampleFile.readText())
        val errors = myFixture.doHighlighting(HighlightSeverity.ERROR)
        assertTrue("expected no errors but found: ${errors.map { it.description }}", errors.isEmpty())
    }

    fun testChainedFlatMapIsRejectedAsSyntaxError() {
        // The grammar only allows a single flatMap step per block header (outer/inner are plain
        // blockHead, never another blockSource), so this is already a plain ANTLR syntax error.
        myFixture.configureByText(
            "test.lam",
            """
            .x[*] from .a[*] as a flatMap .b[*] as b flatMap .c[*] as c {
                .value = c.value
            }
            """.trimIndent()
        )
        val errors = myFixture.doHighlighting(HighlightSeverity.ERROR)
        assertFalse(errors.isEmpty())
    }
}
