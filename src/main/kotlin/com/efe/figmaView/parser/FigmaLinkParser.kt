package com.efe.figmaView.parser

import com.efe.figmaView.model.FigmaLinkParserResult
import com.efe.figmaView.model.FigmaRef

object FigmaLinkParser {
    private val FIGMA_COMMENT_REGEX = Regex(
        """^((?:https?://(?:www\.)?)?figma\.com/(?:file|design)/([\w-]+)/[^?#\s]*\?node-id=([\w-]+))"""
    )


    fun extractFigmaLinkFromComment(commentText: String): FigmaLinkParserResult? {
        val content = removeCommentPrefix(commentText).trimStart()
        val match = FIGMA_COMMENT_REGEX.find(content) ?: return null
        val fileKey = match.groupValues[2]
        val nodeId = match.groupValues[3].replace("-", ":")
        return FigmaLinkParserResult(
            ref = FigmaRef(fileKey = fileKey, nodeId = nodeId),
            rawUrl = match.groupValues[1],
        )
    }

    private fun removeCommentPrefix(text: String): String = when {
        text.startsWith("/**") -> text.removePrefix("/**").removeSuffix("*/")
        text.startsWith("/*") -> text.removePrefix("/*").removeSuffix("*/")
        text.startsWith("//") -> text.removePrefix("//")
        else -> text
    }
}
