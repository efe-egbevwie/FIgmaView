package com.efe.figmaView.scanner

import com.intellij.psi.PsiComment
import com.intellij.psi.PsiDocumentManager
import com.intellij.psi.PsiFile
import com.intellij.psi.util.PsiTreeUtil
import com.efe.figmaView.model.FigmaLinkComment
import com.efe.figmaView.parser.FigmaLinkParser

/**
 * Returns all Figma comment links found in [file], in document order.
 * Returns an empty list if the document is not available or no links are found.
 */
fun scanForFigmaLinks(file: PsiFile): List<FigmaLinkComment> {
    val document = PsiDocumentManager.getInstance(file.project)
        .getDocument(file) ?: return emptyList()

    return PsiTreeUtil.findChildrenOfType(file, PsiComment::class.java)
        .mapNotNull { comment ->
            val parsed = FigmaLinkParser.extractFigmaLinkFromComment(comment.text)
                ?: return@mapNotNull null

            FigmaLinkComment(
                lineNumber = document.getLineNumber(comment.textOffset),
                startOffset = comment.textOffset,
                ref = parsed.ref,
                rawUrl = parsed.rawUrl,
            )
        }
}

