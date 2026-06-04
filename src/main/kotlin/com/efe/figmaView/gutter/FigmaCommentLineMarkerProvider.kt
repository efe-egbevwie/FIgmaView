package com.efe.figmaView.gutter

import com.efe.figmaView.model.FigmaLinkParserResult
import com.intellij.codeInsight.daemon.LineMarkerInfo
import com.intellij.codeInsight.daemon.GutterIconNavigationHandler
import com.intellij.codeInsight.daemon.LineMarkerProvider
import com.intellij.openapi.editor.markup.GutterIconRenderer
import com.intellij.openapi.util.IconLoader
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiComment
import com.intellij.psi.PsiElement
import com.intellij.util.FunctionUtil
import com.efe.figmaView.parser.FigmaLinkParser
import com.efe.figmaView.toolwindow.FigmaToolWindowHelper

/**
 * Provides a gutter icon next to any comment line that starts with a valid
 * Figma URL as defined by [FigmaLinkParser]. Clicking the icon opens a tool window
 * that loads the URL via JCEF.
 */
class FigmaCommentLineMarkerProvider : LineMarkerProvider {

    override fun getLineMarkerInfo(element: PsiElement): LineMarkerInfo<*>? {
        if (element !is PsiComment) return null

        val parsed: FigmaLinkParserResult = FigmaLinkParser.extractFigmaLinkFromComment(element.text) ?: return null


        val icon = IconLoader.getIcon("/icons/figmaToolWindow.svg", FigmaCommentLineMarkerProvider::class.java)
        val tooltip = FunctionUtil.constant<PsiElement, String?>("Open Figma link")

        val navHandler = GutterIconNavigationHandler<PsiElement> { _, _ ->
            val project = element.project
            FigmaToolWindowHelper.openUrl(project, parsed.rawUrl)
        }

        return LineMarkerInfo(
            element,
            TextRange(element.textRange.startOffset, element.textRange.startOffset),
            icon,
            tooltip,
            navHandler,
            GutterIconRenderer.Alignment.LEFT,
            { "Figma link" }
        )
    }
}
