package com.alnoor.bookapp.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveLayoutTest {

    @Test
    fun compactNarrowPhone_staysUncramped() {
        val spec = computeAdaptiveLayout(widthDp = 340f, heightDp = 740f)
        assertEquals(ScreenSizeClass.COMPACT, spec.sizeClass)
        assertEquals(3, spec.bookGridColumns)
        assertTrue(spec.dockWidth <= 308.dp)
        assertTrue(spec.drawerWidth <= 290.dp)
        assertFalse(spec.useTwoPaneLayout)
    }

    @Test
    fun standardPhone_preservesReferenceProportions() {
        val spec = computeAdaptiveLayout(widthDp = 412f, heightDp = 915f)
        assertEquals(ScreenSizeClass.COMPACT, spec.sizeClass)
        assertEquals(3, spec.bookGridColumns)
        assertEquals(108.dp, spec.shelfCoverWidth)
        assertEquals(Dp.Infinity, spec.maxReaderProseWidth)
        assertEquals(Dp.Unspecified, spec.sheetMaxWidth)
    }

    @Test
    fun foldableAndSmallTablet_scalesColumnsAndConstrainsReadingMeasure() {
        val spec = computeAdaptiveLayout(widthDp = 700f, heightDp = 820f)
        assertEquals(ScreenSizeClass.MEDIUM, spec.sizeClass)
        assertEquals(4, spec.bookGridColumns)
        assertEquals(660.dp, spec.maxReaderProseWidth)
        assertEquals(520.dp, spec.maxFloatingCapsuleWidth)
        assertEquals(560.dp, spec.sheetMaxWidth)
        assertFalse(spec.useTwoPaneLayout)
    }

    @Test
    fun largeTablet_enablesTwoPaneAndSixColumnGrid() {
        val spec = computeAdaptiveLayout(widthDp = 1200f, heightDp = 800f)
        assertEquals(ScreenSizeClass.EXPANDED, spec.sizeClass)
        assertEquals(6, spec.bookGridColumns)
        assertEquals(720.dp, spec.maxReaderProseWidth)
        assertEquals(560.dp, spec.maxFloatingCapsuleWidth)
        assertEquals(620.dp, spec.sheetMaxWidth)
        assertTrue(spec.useTwoPaneLayout)
    }
}
