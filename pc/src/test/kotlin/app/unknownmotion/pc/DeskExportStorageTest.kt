package app.unknownmotion.pc

import app.unknownmotion.export.ExportDebug
import app.unknownmotion.export.ExportError
import app.unknownmotion.export.MediaStoreExport
import app.unknownmotion.export.StorageFullException
import app.unknownmotion.export.storageFailure
import app.unknownmotion.i18n.AppText
import java.io.File
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DeskExportStorageTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun aFullExportReportsTheConfiguredVolumeAndOutputSize() {
        val originalRoot = System.getProperty("am.exports")
        val originalFree = ExportDebug.fakeFreeBytes
        val root = tmp.newFolder("Export volume")
        try {
            System.setProperty("am.exports", root.path)
            ExportDebug.fakeFreeBytes = 6L shl 20
            val store = MediaStoreExport(android.content.Desk.context)
            val mime = "video/mp4"
            val failure = runCatching { store.open(null, "test.mp4", mime) }.exceptionOrNull() as StorageFullException
            assertTrue(failure.message.contains("computer"))
            val space = requireNotNull(failure.space)
            assertEquals(root.resolve(app.unknownmotion.desk.DeskOs.videosFolder).resolve("UnknownMotion").path, space.location)
            assertEquals(6L shl 20, space.availableBytes)
            val body = AppText.get(space.details(80L shl 20))
            assertEquals(listOf(space.location, "Available space · 6MB", "Estimated file size · 80MB"), body.lines())
            assertEquals(emptyList<File>(), root.walk().filter { it.isFile }.toList())
        } finally {
            ExportDebug.fakeFreeBytes = originalFree
            if (originalRoot == null) System.clearProperty("am.exports") else System.setProperty("am.exports", originalRoot)
        }
    }

    @Test fun unrelatedWriteErrorsKeepTheirOriginalReason() {
        assertNull(storageFailure(IOException("Permission denied")) { error("No storage lookup needed") })
    }

    private fun withFolders(exports: File, home: File, block: () -> Unit) {
        val saved = listOf("am.exports", "user.home").associateWith { System.getProperty(it) }
        try {
            System.setProperty("am.exports", exports.path)
            System.setProperty("user.home", home.path)
            block()
        } finally {
            saved.forEach { (key, value) -> if (value == null) System.clearProperty(key) else System.setProperty(key, value) }
        }
    }

    @Test fun aBrokenDefaultFolderFallsBackToTheHomeFolderThenDownloads() {
        val root = tmp.newFolder("OneDrive", "מסמכים 🎬", "Medal")
        val home = tmp.newFolder("בית 🏠")
        val videos = app.unknownmotion.desk.DeskOs.videosFolder
        withFolders(root, home) {
            val store = MediaStoreExport(android.content.Desk.context)
            root.resolve(videos).writeText("blocks folder creation")

            store.save(null, "test.mp4", "video/mp4") { it.write(42) }
            val inHome = home.resolve(videos).resolve("UnknownMotion")
            assertEquals(listOf(42.toByte()), inHome.resolve("test.mp4").readBytes().toList())
            assertEquals(app.unknownmotion.platform.homeShort(inHome.path), store.location("Movies/UnknownMotion"))

            assertTrue(home.resolve(videos).deleteRecursively())
            home.resolve(videos).writeText("blocks it too")
            store.save(null, "test.mp4", "video/mp4") { it.write(43) }
            val inDownloads = home.resolve("Downloads").resolve("UnknownMotion")
            assertEquals(listOf(43.toByte()), inDownloads.resolve("test.mp4").readBytes().toList())
            assertEquals(app.unknownmotion.platform.homeShort(inDownloads.path), store.location("Movies/UnknownMotion"))
            assertEquals(emptyList<File>(), root.walk().filter { it.isFile && it.name.endsWith(".part") }.toList())
        }
    }

    @Test fun aFolderErrorSaysWhyTheDefaultFolderCannotBeUsed() {
        val root = tmp.newFolder("Vídeos redirecionados")
        val home = tmp.newFile("home is a file")
        val folder = root.resolve(app.unknownmotion.desk.DeskOs.videosFolder).resolve("UnknownMotion")
        withFolders(root, home) {
            folder.parentFile.mkdirs()
            folder.writeText("blocks folder creation")
            val failure = runCatching { MediaStoreExport(android.content.Desk.context).open(null, "test.mp4", "video/mp4") }.exceptionOrNull() as ExportError
            assertEquals(listOf("Cannot create the export folder ${folder.path} or write to it.", "${folder.path} is not a folder."), failure.message.lines())
        }
    }

    @Test fun failedFolderExportPreservesExistingFile() {
        val dir = tmp.newFolder("folder-export")
        val target = dir.resolve("existing.mp4").apply { writeText("keep me") }
        val store = app.unknownmotion.export.FolderExport(dir)
        val opened = store.open(null, "existing.mp4", "video/mp4")
        opened.discard()
        assertEquals("keep me", target.readText())
        val err = runCatching {
            store.save(null, "existing.mp4", "video/mp4") {
                it.write(byteArrayOf(1, 2, 3))
                throw IOException("boom")
            }
        }.exceptionOrNull()
        assertTrue(err is IOException)
        assertEquals("keep me", target.readText())
        store.save(null, "existing.mp4", "video/mp4") { it.write("replaced".toByteArray()) }
        assertEquals("replaced", target.readText())
    }
}
