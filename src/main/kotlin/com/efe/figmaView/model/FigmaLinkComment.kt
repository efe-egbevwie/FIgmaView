package com.efe.figmaView.model

/**
 * A Figma link discovered inside a source-file comment.
 *
 * @param lineNumber  0-based line number in the document where the comment lives.
 * @param startOffset Character offset of the comment element in the document.
 * @param ref         Parsed Figma file key + node ID.
 * @param rawUrl      The original URL string as written in the comment.
 */
data class FigmaLinkComment(
    val lineNumber: Int,
    val startOffset: Int,
    val ref: FigmaRef,
    val rawUrl: String,
)
