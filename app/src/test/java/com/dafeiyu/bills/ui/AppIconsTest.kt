package com.dafeiyu.bills.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppIconsTest {
    @Test
    fun iconPackStorageKeysRoundTrip() {
        AppIconPack.entries.forEach { pack ->
            assertEquals(pack, AppIconPack.fromKey(pack.storageKey))
        }
    }

    @Test
    fun unknownIconKeyReturnsNullForSafeDefault() {
        assertNull(AppIconPack.fromKey("unknown-icon"))
        assertNull(AppIconPack.fromKey(null))
    }

    @Test
    fun builtInIconCatalogHasFifteenUniquePacks() {
        val packs = AppIconPack.entries
        assertEquals(15, packs.size)
        assertEquals(packs.size, packs.map { it.storageKey }.toSet().size)
        assertEquals(packs.size, packs.map { it.aliasName }.toSet().size)
        assertEquals(packs.size, packs.map { it.drawableRes }.toSet().size)
    }
}
