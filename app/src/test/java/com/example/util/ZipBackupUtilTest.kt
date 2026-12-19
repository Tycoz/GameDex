package com.example.util

import com.example.data.model.GameItem
import com.example.data.model.HardwareCategory
import com.example.data.model.HardwareItem
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ZipBackupUtilTest {

    @Test
    fun buildSafeImageFileName_normalizesAccentsSpecialCharsAndEnsuresUniqueness() {
        val used = mutableSetOf<String>()

        val first = ZipBackupExportUtil.buildSafeImageFileName(
            platform = "Nintendo 3DS",
            title = "Pokémon Émeraude : Édition Spéciale!",
            uniqueSeed = "abc12345",
            usedNames = used,
            extension = "jpeg"
        )
        assertEquals("Nintendo_3DS_Pokemon_Emeraude_Edition_Speciale_abc123.jpg", first)
        assertTrue(first.all { it.isLetterOrDigit() || it == '_' || it == '.' })

        // Same platform, title, and seed (homonym collision) must receive a unique suffix
        val second = ZipBackupExportUtil.buildSafeImageFileName(
            platform = "Nintendo 3DS",
            title = "Pokémon Émeraude : Édition Spéciale!",
            uniqueSeed = "abc12345",
            usedNames = used,
            extension = "jpg"
        )
        assertNotEquals(first.lowercase(), second.lowercase())
        assertTrue(second.endsWith("_2.jpg"))

        // Unsupported/suspicious extension falls back safely to jpg
        val third = ZipBackupExportUtil.buildSafeImageFileName(
            platform = "PS2",
            title = "Shadow of the Colossus",
            uniqueSeed = "id99",
            usedNames = used,
            extension = "../exe"
        )
        assertTrue(third.endsWith(".jpg"))
        assertFalse(third.contains(".."))
    }

    @Test
    fun roundTripExportAndRestore_preservesGamesCoversAndHardwareInMemory() = runBlocking {
        val zeldaBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0x10, 0x20, 0x30)
        val marioBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A)
        val pspBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0x42, 0x43)

        val games = listOf(
            GameItem(
                id = "g1",
                title = "The Legend of Zelda: Ocarina of Time",
                platform = "Nintendo 64",
                releaseYear = 1998,
                purchasePrice = 45.0,
                estimatedValue = 120.5,
                coverUrl = "file:///data/user/0/com.example/files/game_covers/zelda.jpg",
                notes = "Complet avec notice"
            ),
            GameItem(
                id = "g2",
                title = "Super Mario Sunshine",
                platform = "GameCube",
                releaseYear = 2002,
                purchasePrice = 30.0,
                estimatedValue = 55.0,
                coverUrl = "https://example.com/mario.png"
            ),
            GameItem(
                id = "g3",
                title = "Metroid Prime",
                platform = "GameCube",
                releaseYear = 2002,
                coverUrl = "" // Missing cover -> skipped gracefully
            )
        )

        val hardware = listOf(
            HardwareItem(
                id = "hw1",
                name = "Sony PSP-1004",
                category = HardwareCategory.CONSOLE.name,
                platform = "PSP",
                variant = "Piano Black",
                hasBox = true,
                serialNumber = "AB123456",
                purchasePrice = 60.0,
                estimatedValue = 110.0,
                photoUri = "file:///data/user/0/com.example/files/game_covers/psp.jpg"
            )
        )

        val progressEvents = mutableListOf<Triple<Int, Int, String>>()
        val zipOutBuffer = ByteArrayOutputStream()

        val exportSummary = ZipBackupExportUtil.writeBackupZipToStream(
            outputStream = zipOutBuffer,
            games = games,
            delimiter = ';',
            hardwareItems = hardware,
            resolveGameCover = { game ->
                when (game.id) {
                    "g1" -> ZipImagePayload("jpg") { dest -> dest.write(zeldaBytes); true }
                    "g2" -> ZipImagePayload("png") { dest -> dest.write(marioBytes); true }
                    else -> null
                }
            },
            resolveHardwarePhoto = { hw ->
                if (hw.id == "hw1") ZipImagePayload("jpg") { dest -> dest.write(pspBytes); true } else null
            },
            onProgress = { current, total, label ->
                progressEvents.add(Triple(current, total, label))
            }
        )

        assertEquals(3, exportSummary.exportedGames)
        assertEquals(2, exportSummary.exportedCovers)
        assertEquals(1, exportSummary.skippedCovers)
        assertEquals(1, exportSummary.exportedHardware)
        assertEquals(1, exportSummary.exportedHardwarePhotos)
        assertEquals(4, progressEvents.size)

        val zipBytes = zipOutBuffer.toByteArray()
        assertTrue(zipBytes.isNotEmpty())

        // Inspect archive
        val inspection = ZipBackupImportUtil.inspectBackupStream(
            inputStream = ByteArrayInputStream(zipBytes),
            fileName = "GameDex_Backup_2026-12-19.zip",
            existingGames = emptyList()
        )
        assertTrue("Expected valid inspection, got error: ${inspection.errorMessage}", inspection.isValid)
        assertEquals(3, inspection.games.size)
        assertEquals(2, inspection.availableCoverEntries.size)
        assertEquals(1, inspection.hardwareItems.size)
        assertEquals(1, inspection.availableHardwareEntries.size)

        // Restore into clean collection
        val savedImages = mutableMapOf<String, ByteArray>()
        var saveCounter = 0
        val prepared = ZipBackupImportUtil.restoreFromStream(
            inputStream = ByteArrayInputStream(zipBytes),
            inspection = inspection,
            existingGames = emptyList(),
            duplicateMode = ZipRestoreDuplicateMode.MERGE_MISSING_COVERS,
            saveImageBytes = { bytes, title, ext ->
                saveCounter++
                val fakeUri = "file:///internal/game_covers/restored_${saveCounter}_${title.take(6)}.$ext"
                savedImages[fakeUri] = bytes.copyOf()
                fakeUri
            }
        )

        assertEquals(3, prepared.newGamesToCreate.size)
        assertEquals(0, prepared.existingGamesToUpdate.size)
        assertEquals(2, prepared.restoredCoversCount)
        assertEquals(1, prepared.newHardwareToCreate.size)
        assertEquals(1, prepared.restoredHardwarePhotosCount)

        val restoredZelda = prepared.newGamesToCreate.first { it.title.contains("Zelda") }
        assertTrue(restoredZelda.coverUrl.startsWith("file:///internal/game_covers/"))
        assertArrayEquals(zeldaBytes, savedImages[restoredZelda.coverUrl])

        val restoredMario = prepared.newGamesToCreate.first { it.title.contains("Mario") }
        assertArrayEquals(marioBytes, savedImages[restoredMario.coverUrl])

        val restoredMetroid = prepared.newGamesToCreate.first { it.title.contains("Metroid") }
        assertEquals("", restoredMetroid.coverUrl)

        val restoredPsp = prepared.newHardwareToCreate.first()
        assertEquals("Sony PSP-1004", restoredPsp.name)
        assertEquals("AB123456", restoredPsp.serialNumber)
        assertArrayEquals(pspBytes, savedImages[restoredPsp.photoUri])
    }

    @Test
    fun zipSlipProtection_rejectsTraversalAbsoluteAndMaliciousEntries() {
        val maliciousPaths = listOf(
            "../evil.jpg",
            "covers/../../evil.jpg",
            "/etc/passwd",
            "..\\evil.jpg",
            "covers\\..\\..\\evil.jpg",
            "C:\\Windows\\evil.jpg",
            "covers/./evil.jpg",
            "covers/evil\u0000.jpg"
        )

        for (badPath in maliciousPaths) {
            try {
                ZipBackupImportUtil.validateAndNormalizeZipEntryPath(badPath)
                fail("Expected ZipSlipSecurityException for path: $badPath")
            } catch (_: ZipSlipSecurityException) {
                // Expected
            }
        }

        // Valid relative paths pass cleanly
        assertEquals(
            "covers/Nintendo_64_Zelda_g1.jpg",
            ZipBackupImportUtil.validateAndNormalizeZipEntryPath("covers/Nintendo_64_Zelda_g1.jpg")
        )
        assertEquals(
            "collection.csv",
            ZipBackupImportUtil.validateAndNormalizeZipEntryPath("collection.csv")
        )

        // Malicious ZIP archive is rejected during inspection
        val maliciousZip = ByteArrayOutputStream().apply {
            ZipOutputStream(this).use { zipOut ->
                zipOut.putNextEntry(ZipEntry("collection.csv"))
                zipOut.write("Titre,Plateforme\r\nZelda,Switch\r\n".toByteArray(Charsets.UTF_8))
                zipOut.closeEntry()

                zipOut.putNextEntry(ZipEntry("../evil.jpg"))
                zipOut.write(byteArrayOf(1, 2, 3))
                zipOut.closeEntry()
            }
        }.toByteArray()

        val inspection = ZipBackupImportUtil.inspectBackupStream(
            inputStream = ByteArrayInputStream(maliciousZip),
            fileName = "malicious.zip"
        )
        assertFalse(inspection.isValid)
        assertNotNull(inspection.errorMessage)
        assertTrue(
            "Expected security rejection message, got: ${inspection.errorMessage}",
            inspection.errorMessage!!.contains("sécurité", ignoreCase = true) ||
                inspection.errorMessage!!.contains("Zip Slip", ignoreCase = true)
        )
    }

    @Test
    fun duplicateHandling_mergeMissingCoversRepairsBrokenCoversWithoutDuplicating() = runBlocking {
        val coverA = byteArrayOf(10, 20, 30)
        val coverB = byteArrayOf(40, 50, 60)
        val coverC = byteArrayOf(70, 80, 90)

        val backupGames = listOf(
            GameItem(id = "b1", title = "Chrono Trigger", platform = "Super Nintendo", coverUrl = "file:///old/a.jpg"),
            GameItem(id = "b2", title = "Pokémon Émeraude", platform = "Game Boy Advance", coverUrl = "file:///old/b.jpg"),
            GameItem(id = "b3", title = "EarthBound", platform = "Super Nintendo", coverUrl = "file:///old/c.jpg")
        )

        val zipBytes = ByteArrayOutputStream().apply {
            ZipBackupExportUtil.writeBackupZipToStream(
                outputStream = this,
                games = backupGames,
                delimiter = ',',
                resolveGameCover = { g ->
                    when (g.id) {
                        "b1" -> ZipImagePayload("jpg") { it.write(coverA); true }
                        "b2" -> ZipImagePayload("jpg") { it.write(coverB); true }
                        "b3" -> ZipImagePayload("jpg") { it.write(coverC); true }
                        else -> null
                    }
                }
            )
        }.toByteArray()

        // Existing collection already has:
        // - Chrono Trigger (SNES) with a BROKEN/missing local cover -> should be repaired!
        // - Pokemon Emeraude (GBA, without accents) with an already VALID cover -> should NOT be duplicated or overwritten!
        val existingGames = listOf(
            GameItem(
                id = "firestore_1",
                title = "chrono trigger",
                platform = "Super Nintendo",
                coverUrl = "file:///missing/broken.jpg"
            ),
            GameItem(
                id = "firestore_2",
                title = "Pokemon Emeraude",
                platform = "Game Boy Advance",
                coverUrl = "file:///valid/existing.jpg"
            )
        )

        val validChecker: (String) -> Boolean = { url -> url == "file:///valid/existing.jpg" }

        val inspection = ZipBackupImportUtil.inspectBackupStream(
            inputStream = ByteArrayInputStream(zipBytes),
            fileName = "backup.zip",
            existingGames = existingGames,
            isExistingCoverValid = validChecker
        )
        assertTrue(inspection.isValid)
        assertEquals(2, inspection.matchedExistingCount)
        assertEquals(1, inspection.missingCoverMatchesCount)

        // Mode 1: MERGE_MISSING_COVERS
        val savedInMerge = mutableMapOf<String, ByteArray>()
        var idx = 0
        val mergeResult = ZipBackupImportUtil.restoreFromStream(
            inputStream = ByteArrayInputStream(zipBytes),
            inspection = inspection,
            existingGames = existingGames,
            duplicateMode = ZipRestoreDuplicateMode.MERGE_MISSING_COVERS,
            isExistingCoverValid = validChecker,
            saveImageBytes = { bytes, _, ext ->
                idx++
                val uri = "file:///restored/merge_$idx.$ext"
                savedInMerge[uri] = bytes.copyOf()
                uri
            }
        )

        // Only EarthBound is newly created; Chrono Trigger's broken cover is repaired; Pokemon Emeraude is untouched
        assertEquals(1, mergeResult.newGamesToCreate.size)
        assertEquals("EarthBound", mergeResult.newGamesToCreate.first().title)
        assertEquals(1, mergeResult.existingGamesToUpdate.size)
        assertEquals("firestore_1", mergeResult.existingGamesToUpdate.first().id)
        assertArrayEquals(coverA, savedInMerge[mergeResult.existingGamesToUpdate.first().coverUrl])
        assertEquals(2, mergeResult.restoredCoversCount) // EarthBound + Chrono Trigger repair
        assertEquals(2, savedInMerge.size) // Unused Pokemon Emeraude image was NOT extracted!

        // Mode 2: IMPORT_ALL_AS_NEW
        val savedInAll = mutableMapOf<String, ByteArray>()
        var idx2 = 0
        val allNewResult = ZipBackupImportUtil.restoreFromStream(
            inputStream = ByteArrayInputStream(zipBytes),
            inspection = inspection,
            existingGames = existingGames,
            duplicateMode = ZipRestoreDuplicateMode.IMPORT_ALL_AS_NEW,
            isExistingCoverValid = validChecker,
            saveImageBytes = { bytes, _, ext ->
                idx2++
                val uri = "file:///restored/all_$idx2.$ext"
                savedInAll[uri] = bytes.copyOf()
                uri
            }
        )

        assertEquals(3, allNewResult.newGamesToCreate.size)
        assertEquals(0, allNewResult.existingGamesToUpdate.size)
        assertEquals(3, allNewResult.restoredCoversCount)
        assertEquals(3, savedInAll.size)
    }
}
