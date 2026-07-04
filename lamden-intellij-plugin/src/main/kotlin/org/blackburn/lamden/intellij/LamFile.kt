package org.blackburn.lamden.intellij

import com.intellij.extapi.psi.PsiFileBase
import com.intellij.openapi.fileTypes.FileType
import com.intellij.psi.FileViewProvider

class LamFile(viewProvider: FileViewProvider) : PsiFileBase(viewProvider, LamLanguage) {
    override fun getFileType(): FileType = LamFileType
    override fun toString(): String = "Lamden File"
}
