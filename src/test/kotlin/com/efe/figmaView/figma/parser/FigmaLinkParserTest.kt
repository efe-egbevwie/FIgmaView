package com.efe.figmaView.figma.parser

import com.efe.figmaView.model.FigmaRef
import com.efe.figmaView.parser.FigmaLinkParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FigmaLinkParserTest {

    // -------------------------------------------------------------------------
    // Happy-path: all accepted URL prefix forms
    // -------------------------------------------------------------------------

    @Test
    fun `parses https www figma com design URL in line comment`() {
        val result = FigmaLinkParser.extractFigmaLinkFromComment(
            "// https://www.figma.com/design/AbCdEf123/My-File?node-id=4-12"
        )
        assertEquals(FigmaRef(fileKey = "AbCdEf123", nodeId = "4:12"), result?.ref)
        assertEquals("https://www.figma.com/design/AbCdEf123/My-File?node-id=4-12", result?.rawUrl)
    }

    @Test
    fun `parses https figma com design URL in line comment`() {
        val result = FigmaLinkParser.extractFigmaLinkFromComment(
            "// https://figma.com/design/AbCdEf123/My-File?node-id=4-12"
        )
        assertEquals(FigmaRef(fileKey = "AbCdEf123", nodeId = "4:12"), result?.ref)
    }

    @Test
    fun `parses bare figma com URL in line comment`() {
        val result = FigmaLinkParser.extractFigmaLinkFromComment(
            "// figma.com/design/AbCdEf123/My-File?node-id=4-12"
        )
        assertEquals(FigmaRef(fileKey = "AbCdEf123", nodeId = "4:12"), result?.ref)
    }

    @Test
    fun `parses figma com with file path segment`() {
        val result = FigmaLinkParser.extractFigmaLinkFromComment(
            "// https://www.figma.com/file/AbCdEf123/My-File?node-id=4-12"
        )
        assertEquals(FigmaRef(fileKey = "AbCdEf123", nodeId = "4:12"), result?.ref)
    }

    @Test
    fun `parses URL in block comment`() {
        val result = FigmaLinkParser.extractFigmaLinkFromComment(
            "/* https://www.figma.com/design/AbCdEf123/My-File?node-id=4-12 */"
        )
        assertEquals(FigmaRef(fileKey = "AbCdEf123", nodeId = "4:12"), result?.ref)
    }

    @Test
    fun `parses URL in KDoc comment`() {
        val result = FigmaLinkParser.extractFigmaLinkFromComment(
            "/** https://www.figma.com/design/AbCdEf123/My-File?node-id=4-12 */"
        )
        assertEquals(FigmaRef(fileKey = "AbCdEf123", nodeId = "4:12"), result?.ref)
    }

    @Test
    fun `normalises hyphen node-id to colon form`() {
        val result = FigmaLinkParser.extractFigmaLinkFromComment(
            "// https://www.figma.com/design/KEY/F?node-id=123-456"
        )
        assertEquals("123:456", result?.ref?.nodeId)
    }

    // -------------------------------------------------------------------------
    // Negative cases: URL must lead the comment
    // -------------------------------------------------------------------------

    @Test
    fun `returns null when URL appears mid-comment, not at start`() {
        val result = FigmaLinkParser.extractFigmaLinkFromComment(
            "// See the design at https://www.figma.com/design/KEY/F?node-id=4-12"
        )
        assertNull(result)
    }

    @Test
    fun `returns null for plain line comment with no Figma URL`() {
        assertNull(FigmaLinkParser.extractFigmaLinkFromComment("// TODO: fix this"))
    }

    @Test
    fun `returns null for empty comment`() {
        assertNull(FigmaLinkParser.extractFigmaLinkFromComment("//"))
    }

    @Test
    fun `returns null for Figma URL missing node-id parameter`() {
        assertNull(
            FigmaLinkParser.extractFigmaLinkFromComment(
                "// https://www.figma.com/design/AbCdEf123/My-File"
            )
        )
    }
}
