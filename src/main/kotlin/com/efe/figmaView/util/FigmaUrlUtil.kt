package com.efe.figmaView.util

import java.net.URLDecoder

val figmaUrlRegex = Regex(
    """^https?://(?:www\.)?figma\.com/(?:file|design)/([\w-]+)(/\S*)?$"""
)
fun urlIsFigmaDesignFileUrl(url: String) = figmaUrlRegex.matches(url)

fun urlIsFigmaPopup(url: String) = url.startsWith("https://www.figma.com/files") || url.startsWith("https://figma.com/files")

fun isFigmaSite(url: String) = url.startsWith("https://www.figma.com", ignoreCase = true)
        || url.startsWith("https://figma.com", ignoreCase = true)

fun extractFigmaFileName(url: String): String? {
    val slug = url
        .substringAfter("/design/", "")
        .ifEmpty { url.substringAfter("/file/", "") }
        .substringAfter("/")
        .substringBefore("?")
        .substringBefore("#")
        .trim()
    if (slug.isEmpty()) return null
    return URLDecoder.decode(slug, "UTF-8")
        .replace(Regex("-{2,}"), "-")
        .trim('-')
        .takeIf { it.isNotEmpty() }
}