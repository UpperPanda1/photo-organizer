package org.rafee_m.photo.feature.dedup.results

import kotlin.test.Test
import kotlin.test.assertEquals

class StorageFolderTest {
    @Test
    fun aFolderIsShownFromItsStorageRoot() {
        assertEquals("WhatsApp/Media/Sent", storageFolder("/storage/emulated/0/WhatsApp/Media/Sent"))
        assertEquals("DCIM/Camera", storageFolder("/storage/emulated/10/DCIM/Camera"))
        assertEquals("Download", storageFolder("/storage/emulated/0/Download"))
        assertEquals("DCIM", storageFolder("/storage/1A2B-3C4D/DCIM")) // a memory card
    }

    @Test
    fun aFolderOutsideKnownStorageStaysWhole() {
        assertEquals("/sd/Download", storageFolder("/sd/Download"))
        assertEquals("/storage/emulated/0", storageFolder("/storage/emulated/0")) // the root itself
    }
}
