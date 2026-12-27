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
}
