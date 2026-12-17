package com.yaseenlibrary.print

import com.yaseenlibrary.print.domain.models.PageOrientation
import com.yaseenlibrary.print.domain.models.PaperUnit
import com.yaseenlibrary.print.domain.models.StandardPaperSizes
import com.yaseenlibrary.print.printing.attributes.MediaSizeMapper
import com.yaseenlibrary.print.printing.attributes.PageRangeParser
import org.junit.Assert.*
import org.junit.Test

class PaperSizeAndRangeTest {

    @Test
    fun a5PortraitAndLandscapeDimensionsAreExact() {
        val a5 = StandardPaperSizes.A5
        assertEquals(148f, a5.effectiveWidthMm(PageOrientation.PORTRAIT), 0.01f)
        assertEquals(210f, a5.effectiveHeightMm(PageOrientation.PORTRAIT), 0.01f)
        assertEquals(210f, a5.effectiveWidthMm(PageOrientation.LANDSCAPE), 0.01f)
        assertEquals(148f, a5.effectiveHeightMm(PageOrientation.LANDSCAPE), 0.01f)
        assertEquals("iso_a5_148x210mm", MediaSizeMapper.toIppMediaKeyword(a5))
    }

    @Test
    fun customPaperValidationRejectsOutOfBounds() {
        assertTrue(StandardPaperSizes.validateCustomDimensions(148f, 210f, PaperUnit.MM))
        assertTrue(StandardPaperSizes.validateCustomDimensions(8.5f, 11f, PaperUnit.INCH))
        assertFalse(StandardPaperSizes.validateCustomDimensions(10f, 10f, PaperUnit.MM))
        assertFalse(StandardPaperSizes.validateCustomDimensions(0f, 200f, PaperUnit.MM))
    }

    @Test
    fun pageRangeParserHandlesRangesAndLists() {
        assertEquals(listOf(0, 1, 2, 3, 4), PageRangeParser.parse("All", 5))
        assertEquals(listOf(0, 1, 2, 4), PageRangeParser.parse("1-3, 5", 6))
        assertEquals(listOf(2, 3, 4), PageRangeParser.parse("5-3", 6))
    }
}
