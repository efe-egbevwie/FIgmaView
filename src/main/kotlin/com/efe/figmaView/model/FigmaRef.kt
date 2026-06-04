package com.efe.figmaView.model

/**
 * Stable reference to a specific frame in a Figma file.
 *
 * [fileKey] survives file renames and workspace moves; only changes on duplication.
 * [nodeId] is stored in colon-separated form (e.g. "4:12") and survives canvas moves,
 * renames, and reparenting within the same file.
 */
data class FigmaRef(val fileKey: String, val nodeId: String) {

    /** Deep-link that opens the frame in the Figma editor (node-id uses hyphen form). */
    fun toDeepLink(): String =
        "https://www.figma.com/design/$fileKey/file?node-id=${nodeId.replace(":", "-")}"

    /** REST API URL for fetching node metadata. */
    fun toApiUrl(): String =
        "https://api.figma.com/v1/files/$fileKey/nodes?ids=$nodeId"
}
