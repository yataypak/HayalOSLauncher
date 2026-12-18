package com.hayalos.launcher

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.UUID
import java.util.Properties
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HayCastFileTransferStoreTest {

    private fun temporaryRoot(): File {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        return File(context.cacheDir, "haycast-transfer-test-${UUID.randomUUID()}").apply { mkdirs() }
    }

    @Test
    fun resumesInterruptedTransferFromPersistedOffset() {
        val root = temporaryRoot()
        try {
            val firstStore = HayCastFileTransferStore(root)
            val transfer = firstStore.begin("film.mp4", "video/mp4", 6)
            val afterFirstChunk = firstStore.append(transfer.id, 0, byteArrayOf(1, 2, 3))
            assertEquals(3L, afterFirstChunk.receivedBytes)

            val restartedStore = HayCastFileTransferStore(root)
            assertEquals(3L, restartedStore.resumeOffset(transfer.id))
            assertEquals(transfer.id, restartedStore.findResumable("film.mp4", 6)?.id)
            assertEquals(null, restartedStore.findResumable("film.mp4", 7))
            val completed = restartedStore.append(transfer.id, 3, byteArrayOf(4, 5, 6))
            assertTrue(completed.isComplete)

            val file = restartedStore.complete(transfer.id)
            assertTrue(file.isFile)
            assertEquals(6L, file.length())
            assertTrue(file.parentFile == File(root, "received"))
            assertTrue(restartedStore.activeTransfers().isEmpty())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun canResumeWhenPauseHappensAfterLastChunkBeforeCompletion() {
        val root = temporaryRoot()
        try {
            val firstStore = HayCastFileTransferStore(root)
            val transfer = firstStore.begin("last-chunk.mp4", "video/mp4", 3)
            firstStore.append(transfer.id, 0, byteArrayOf(1, 2, 3))

            // The browser may pause after the final chunk but before /complete.
            val restartedStore = HayCastFileTransferStore(root)
            val resumable = restartedStore.findResumable("last-chunk.mp4", 3)
            assertEquals(transfer.id, resumable?.id)
            assertEquals(3L, restartedStore.resumeOffset(transfer.id))

            val completed = restartedStore.complete(transfer.id)
            assertTrue(completed.isFile)
            assertEquals(3L, completed.length())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun completedMediaCanBeListedAndDeletedBySafeDisplayName() {
        val root = temporaryRoot()
        try {
            val store = HayCastFileTransferStore(root)
            val transfer = store.begin("holiday.mp4", "video/mp4", 3)
            store.append(transfer.id, 0, byteArrayOf(7, 8, 9))
            val completed = store.complete(transfer.id)
            assertTrue(completed.isFile)
            assertEquals(1, store.completedFiles().size)
            assertTrue(store.deleteCompletedFile("holiday.mp4"))
            assertTrue(store.completedFiles().isEmpty())
            assertFalse(store.deleteCompletedFile("holiday.mp4"))
        } finally {
            root.deleteRecursively()
        }
    }


    @Test
    fun completedMediaCanBeDeletedByOpaqueTransferIdOnly() {
        val root = temporaryRoot()
        try {
            val store = HayCastFileTransferStore(root)
            val transfer = store.begin("private-name.mp4", "video/mp4", 2)
            store.append(transfer.id, 0, byteArrayOf(4, 5))
            val completed = store.complete(transfer.id)

            assertTrue(completed.isFile)
            assertTrue(store.deleteCompletedFileById(transfer.id))
            assertFalse(completed.exists())
            assertFalse(store.deleteCompletedFileById(transfer.id))
            assertFalse(store.deleteCompletedFileById("../" + transfer.id))
            assertFalse(store.deleteCompletedFileById("not-an-id"))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun reservesStorageForIncompleteTransfersAndEnforcesActiveLimit() {
        val storageRoot = temporaryRoot()
        try {
            val store = HayCastFileTransferStore(storageRoot, maxFileBytes = 10, maxStoredBytes = 5)
            store.begin("first.mp4", "video/mp4", 3)
            try {
                // The first file has not uploaded any bytes yet, but its full
                // remaining size must already be reserved.
                store.begin("second.mp4", "video/mp4", 3)
                fail("Pending transfers must reserve their remaining storage")
            } catch (_: IllegalArgumentException) {
                // Expected.
            }
        } finally {
            storageRoot.deleteRecursively()
        }

        val activeRoot = temporaryRoot()
        try {
            val store = HayCastFileTransferStore(activeRoot, maxFileBytes = 10, maxStoredBytes = 100)
            repeat(HayCastFileTransferStore.MAX_ACTIVE_TRANSFERS) { index ->
                store.begin("clip-$index.mp4", "video/mp4", 1)
            }
            try {
                store.begin("one-too-many.mp4", "video/mp4", 1)
                fail("The active transfer limit must be enforced")
            } catch (_: IllegalArgumentException) {
                // Expected.
            }
        } finally {
            activeRoot.deleteRecursively()
        }
    }


    @Test
    fun restoreRejectsTransfersThatExceedCurrentStorageLimit() {
        val root = temporaryRoot()
        try {
            val original = HayCastFileTransferStore(root, maxFileBytes = 10, maxStoredBytes = 10)
            original.begin("first.mp4", "video/mp4", 3)
            original.begin("second.mp4", "video/mp4", 3)

            // Simulate a stricter storage limit after an app restart.
            val restored = HayCastFileTransferStore(root, maxFileBytes = 10, maxStoredBytes = 5)
            assertEquals(1, restored.activeTransfers().size)
            assertTrue(restored.activeTransfers().single().fileName in setOf("first.mp4", "second.mp4"))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun orphanedPartialFilesDoNotCauseValidTransfersToFailRestoreQuota() {
        val root = temporaryRoot()
        try {
            val original = HayCastFileTransferStore(root, maxFileBytes = 10, maxStoredBytes = 10)
            val valid = original.begin("valid.mp4", "video/mp4", 3)
            val orphanId = "abcdef0123456789abcdef0123456789"
            val orphan = File(root, "$orphanId.part")
            orphan.writeBytes(ByteArray(8) { 1 })

            // The orphan has no metadata and must not consume the restored
            // transfer's reserved quota before orphan cleanup runs.
            val restored = HayCastFileTransferStore(root, maxFileBytes = 10, maxStoredBytes = 5)

            assertEquals(1, restored.activeTransfers().size)
            assertEquals(valid.id, restored.activeTransfers().single().id)
            assertFalse(orphan.exists())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun removesInterruptedTransferWithMalformedMetadata() {
        val root = temporaryRoot()
        try {
            val id = "0123456789abcdef0123456789abcdef"
            val part = File(root, "$id.part")
            part.writeBytes(byteArrayOf(1, 2, 3))
            val metadata = File(root, "$id.meta")
            Properties().apply {
                setProperty("id", id)
                setProperty("fileName", "broken.mp4")
                setProperty("mimeType", "video/mp4")
                setProperty("totalBytes", "not-a-number")
                setProperty("receivedBytes", "3")
                // Missing createdAt also makes the metadata invalid.
            }.let { properties -> metadata.outputStream().use { output -> properties.store(output, "malformed test metadata") } }

            val restored = HayCastFileTransferStore(root)

            assertTrue(restored.activeTransfers().isEmpty())
            assertFalse(part.exists())
            assertFalse(metadata.exists())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun removesOrphanedPartialFilesWithoutMetadata() {
        val root = temporaryRoot()
        try {
            val id = "abcdef0123456789abcdef0123456789"
            val orphan = File(root, "$id.part")
            orphan.writeBytes(byteArrayOf(1, 2, 3))

            val restored = HayCastFileTransferStore(root)

            assertTrue(restored.activeTransfers().isEmpty())
            assertFalse(orphan.exists())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun rejectsPathTraversalAndUnsupportedFileTypes() {
        val root = temporaryRoot()
        try {
            val store = HayCastFileTransferStore(root)
            val transfer = store.begin("../../özel video.mp4", "video/mp4", 1)
            assertEquals("özel video.mp4", transfer.fileName)
            assertTrue(store.cancel(transfer.id))

            try {
                store.begin("payload.apk", "application/vnd.android.package-archive", 12)
                fail("Executable/package uploads must be rejected")
            } catch (_: IllegalArgumentException) {
                // Expected.
            }
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun rejectsWrongOffsetsAndIncompleteCompletion() {
        val root = temporaryRoot()
        try {
            val store = HayCastFileTransferStore(root)
            val transfer = store.begin("clip.webm", "video/webm", 4)
            try {
                store.append(transfer.id, 1, byteArrayOf(1, 2))
                fail("Out-of-order chunks must be rejected")
            } catch (_: IllegalArgumentException) {
                // Expected.
            }
            store.append(transfer.id, 0, byteArrayOf(1, 2))
            try {
                store.complete(transfer.id)
                fail("Incomplete files must not be published")
            } catch (_: IllegalArgumentException) {
                // Expected.
            }
            assertEquals(2L, store.resumeOffset(transfer.id))
            assertTrue(store.cancel(transfer.id))
            assertFalse(store.cancel(transfer.id))
        } finally {
            root.deleteRecursively()
        }
    }
    @Test
    fun rollsBackChunkWhenMetadataPersistenceFailsAndAllowsRetry() {
        val root = temporaryRoot()
        try {
            val store = HayCastFileTransferStore(root)
            val transfer = store.begin("rollback.mp4", "video/mp4", 4)
            val metadata = File(root, "${transfer.id}.meta")

            // Make metadata persistence fail after the chunk has been written.
            assertTrue(metadata.delete())
            assertTrue(metadata.mkdir())
            try {
                store.append(transfer.id, 0, byteArrayOf(1, 2))
                fail("A metadata write failure must fail the append")
            } catch (_: Exception) {
                // Expected.
            }

            val part = File(root, "${transfer.id}.part")
            assertEquals(0L, part.length())
            assertEquals(0L, store.resumeOffset(transfer.id))
            assertEquals(0L, store.activeTransfers().single().receivedBytes)

            assertTrue(metadata.delete())
            val retried = store.append(transfer.id, 0, byteArrayOf(1, 2, 3, 4))
            assertTrue(retried.isComplete)
            assertEquals(4L, store.complete(transfer.id).length())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun normalizesMimeParametersForResumableTransferMatching() {
        val root = temporaryRoot()
        try {
            val store = HayCastFileTransferStore(root)
            val original = store.begin("clip.mp4", " Video/MP4 ; codecs=avc1 ", 4)
            assertEquals("video/mp4", original.mimeType)
            assertEquals(original.id, store.findResumable("clip.mp4", 4, "video/mp4")?.id)
            assertEquals(original.id, store.findResumable("clip.mp4", 4, "VIDEO/MP4; codecs=avc1")?.id)
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun doesNotResumeTransferWhenMimeTypeChanges() {
        val root = temporaryRoot()
        try {
            val store = HayCastFileTransferStore(root)
            val original = store.begin("shared-name.mp4", "video/mp4", 6)
            store.append(original.id, 0, byteArrayOf(1, 2, 3))

            assertEquals(null, store.findResumable("shared-name.mp4", 6, "audio/mp4"))
            assertEquals(original.id, store.findResumable("shared-name.mp4", 6, "video/mp4")?.id)
            assertEquals(original.id, store.findResumable("shared-name.mp4", 6)?.id)
        } finally {
            root.deleteRecursively()
        }
    }

}
