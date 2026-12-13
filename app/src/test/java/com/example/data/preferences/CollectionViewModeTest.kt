package com.example.data.preferences

import org.junit.Assert.assertEquals
import org.junit.Test

class CollectionViewModeTest {

    @Test
    fun toggled_switchesBetweenListAndGrid() {
        assertEquals(CollectionViewMode.GRID, CollectionViewMode.LIST.toggled())
        assertEquals(CollectionViewMode.LIST, CollectionViewMode.GRID.toggled())
    }

    @Test
    fun fromStorageKey_parsesValidAndFallsBackToList() {
        assertEquals(CollectionViewMode.LIST, CollectionViewMode.fromStorageKey("list"))
        assertEquals(CollectionViewMode.GRID, CollectionViewMode.fromStorageKey("grid"))
        assertEquals(CollectionViewMode.GRID, CollectionViewMode.fromStorageKey("GRID"))
        assertEquals(CollectionViewMode.LIST, CollectionViewMode.fromStorageKey(null))
        assertEquals(CollectionViewMode.LIST, CollectionViewMode.fromStorageKey("unknown"))
    }
}
