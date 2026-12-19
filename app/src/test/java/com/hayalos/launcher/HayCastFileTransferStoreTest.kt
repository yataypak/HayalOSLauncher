package com.hayalos.launcher

import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import org.junit.Assert.*
import org.junit.Test

class HayCastFileTransferStoreTest {
    private fun digest(bytes: ByteArray) = MessageDigest.getInstance("SHA-256")
        .digest(bytes).joinToString("") { "%02x".format(it.toInt() and 0xff) }

    private fun withStore(block: (File, HayCastFileTransferStore) -> Unit) {
        val root = Files.createTempDirectory("haycast-test").toFile()
        try { block(root, HayCastFileTransferStore(root)) }
        finally { root.deleteRecursively() }
    }

    @Test fun verifiesBytesBeforePublishing() = withStore { _, store ->
        val bytes = byteArrayOf(1, 2, 3, 4)
        val transfer = store.begin("video.mp4", "video/mp4", bytes.size.toLong(), digest(bytes))
        store.append(transfer.id, 0, bytes)
        assertArrayEquals(bytes, store.complete(transfer.id).readBytes())
        assertTrue(store.activeTransfers().isEmpty())
    }

    @Test fun refusesDifferentContentWithSameNameAndLength() = withStore { _, store ->
        val a = byteArrayOf(1, 2, 3, 4)
        val b = byteArrayOf(4, 3, 2, 1)
        val t = store.begin("clip.mp4", "video/mp4", 4L, digest(a))
        store.append(t.id, 0, a.copyOfRange(0, 2))
        assertNull(store.findResumable("clip.mp4", 4L, "video/mp4", digest(b)))
        assertNull(store.findResumable("clip.mp4", 4L, "video/mp4"))
        assertEquals(t.id, store.findResumable("clip.mp4", 4L, "video/mp4", digest(a))?.id)
    }

    @Test fun wrongDigestDoesNotPublishAFile() = withStore { _, store ->
        val transfer = store.begin("video.mp4", "video/mp4", 3L, digest(byteArrayOf(1, 2, 3)))
        store.append(transfer.id, 0, byteArrayOf(9, 8, 7))
        assertThrows(IllegalArgumentException::class.java) { store.complete(transfer.id) }
        assertTrue(store.completedFiles().isEmpty())
        assertTrue(store.activeTransfers().isEmpty())
    }

    @Test fun restoresVerifiedPartialFileAfterRestart() = withStore { root, store ->
        val bytes = byteArrayOf(1, 2, 3, 4)
        val transfer = store.begin("clip.mp4", "video/mp4", 4L, digest(bytes))
        store.append(transfer.id, 0, bytes.copyOfRange(0, 2))
        val restored = HayCastFileTransferStore(root)
        val resumed = restored.findResumable("clip.mp4", 4L, "video/mp4", digest(bytes))
        assertEquals(2L, resumed?.receivedBytes)
        restored.append(transfer.id, 2, bytes.copyOfRange(2, 4))
        assertArrayEquals(bytes, restored.complete(transfer.id).readBytes())
    }

    @Test fun exactResumeRejectsMismatchedMetadata() = withStore { _, store ->
        val t = store.begin("clip.mp4", "video/mp4", 4L)
        store.append(t.id, 0, byteArrayOf(1, 2))
        assertEquals(2L, store.resumeById(t.id, "clip.mp4", "video/mp4", 4L, "")?.receivedBytes)
        assertNull(store.resumeById(t.id, "other.mp4", "video/mp4", 4L, ""))
        assertNull(store.resumeById(t.id, "clip.mp4", "video/mp4", 5L, ""))
        assertNull(store.resumeById(t.id, "clip.mp4", "application/octet-stream", 4L, ""))
    }
}
