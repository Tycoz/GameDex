package com.example.util

import com.example.data.model.GameItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BarcodeLookupUtilTest {

    private val library = listOf(
        GameItem(
            id = "col_1",
            title = "Super Mario 64",
            platform = "Nintendo 64",
            barcode = "045496-870027",
            isWishlist = false
        ),
        GameItem(
            id = "wish_1",
            title = "Chrono Trigger",
            platform = "Super Nintendo",
            barcode = "5016553 818320",
            isWishlist = true
        ),
        GameItem(
            id = "col_2",
            title = "The Legend of Zelda: Breath of the Wild",
            platform = "Nintendo Switch",
            barcode = "0045496420147",
            isWishlist = false
        ),
        GameItem(
            id = "wish_2",
            title = "The Legend of Zelda: Breath of the Wild (Collector)",
            platform = "Nintendo Switch",
            barcode = "045496420147", // 12-digit UPC-A equivalent of 0045496420147
            isWishlist = true
        )
    )

    @Test
    fun normalize_stripsSpacesHyphensAndNonDigits() {
        assertEquals("045496870027", BarcodeLookupUtil.normalize("045496-870027"))
        assertEquals("5016553818320", BarcodeLookupUtil.normalize(" 5016 553-818320 "))
        assertEquals("12345678", BarcodeLookupUtil.normalize("EAN: 1234-5678"))
        assertEquals("", BarcodeLookupUtil.normalize("   ---  "))
    }

    @Test
    fun codesMatch_handlesUpcA12AndEan13LeadingZeroEquivalence() {
        assertTrue(BarcodeLookupUtil.codesMatch("045496870027", "0045496870027"))
        assertTrue(BarcodeLookupUtil.codesMatch("0045496-870027", "045496 870027"))
        assertFalse(BarcodeLookupUtil.codesMatch("5016553818320", "016553818320"))
        assertFalse(BarcodeLookupUtil.codesMatch("", ""))
    }

    @Test
    fun lookup_returnsFoundInCollection_evenWhenScannedAsEan13ForStoredUpcA() {
        val result = BarcodeLookupUtil.lookup("0045496870027", library)

        assertTrue(result is BarcodeLookupResult.FoundInCollection)
        val found = result as BarcodeLookupResult.FoundInCollection
        assertEquals("0045496870027", found.barcode)
        assertEquals(1, found.matches.size)
        assertEquals("col_1", found.matches.first().id)
    }

    @Test
    fun lookup_returnsFoundInWishlist_whenMatchedOnlyInWishlist() {
        val result = BarcodeLookupUtil.lookup("5016553-818320", library)

        assertTrue(result is BarcodeLookupResult.FoundInWishlist)
        val found = result as BarcodeLookupResult.FoundInWishlist
        assertEquals("5016553818320", found.barcode)
        assertEquals(1, found.matches.size)
        assertEquals("wish_1", found.matches.first().id)
    }

    @Test
    fun lookup_returnsFoundInBoth_whenMatchedInCollectionAndWishlistAcrossUpcAndEan() {
        val result = BarcodeLookupUtil.lookup("045496420147", library)

        assertTrue(result is BarcodeLookupResult.FoundInBoth)
        val found = result as BarcodeLookupResult.FoundInBoth
        assertEquals("045496420147", found.barcode)
        assertEquals(listOf("col_2"), found.collectionMatches.map { it.id })
        assertEquals(listOf("wish_2"), found.wishlistMatches.map { it.id })
    }

    @Test
    fun lookup_returnsNotFound_whenBarcodeIsAbsentOrBlank() {
        val missing = BarcodeLookupUtil.lookup("3307216091844", library)
        assertTrue(missing is BarcodeLookupResult.NotFound)
        assertEquals("3307216091844", missing.barcode)

        val blank = BarcodeLookupUtil.lookup("   ", library)
        assertTrue(blank is BarcodeLookupResult.NotFound)
        assertEquals("", blank.barcode)
    }
}
