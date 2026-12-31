package com.app.compras

import com.app.compras.feature.scan.removeStaleTicketPhotos
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class TicketPhotosTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun abandonedPhotosAreRemovedButTheOneInUseAndNewOnesStay() {
        val abandoned = folder.newFile("foto-1.jpg").apply { setLastModified(1_000) }
        val inUse = folder.newFile("foto-2.jpg").apply { setLastModified(1_000) }
        val justCreated = folder.newFile("foto-3.jpg").apply { setLastModified(9_000) }
        removeStaleTicketPhotos(folder.root,inUse.absolutePath,5_000)
        assertFalse(abandoned.exists())
        assertTrue(inUse.exists())
        assertTrue(justCreated.exists())
    }

    @Test fun aMissingFolderIsIgnored() {
        removeStaleTicketPhotos(folder.root.resolve("no-existe"),"",5_000)
    }
}
