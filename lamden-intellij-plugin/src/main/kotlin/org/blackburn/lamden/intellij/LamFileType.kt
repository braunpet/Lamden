package org.blackburn.lamden.intellij

import com.intellij.openapi.fileTypes.LanguageFileType
import javax.swing.Icon

object LamFileType : LanguageFileType(LamLanguage) {
    override fun getName(): String = "Lamden"
    override fun getDescription(): String = "Lamden transformation script"
    override fun getDefaultExtension(): String = "lam"
    override fun getIcon(): Icon = LamIcons.FILE
}
