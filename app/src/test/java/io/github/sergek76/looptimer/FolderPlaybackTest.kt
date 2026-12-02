package io.github.sergek76.looptimer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderPlaybackTest {

    private fun t(name: String) = FolderTrack("id:$name", name)
    private val folder = "content://tree/music"

    @Test
    fun naturalOrder_numbersAsNumbers() {
        assertTrue(naturalNameOrder.compare("2.mp3", "10.mp3") < 0)
        assertTrue(naturalNameOrder.compare("10.mp3", "2.mp3") > 0)
    }

    @Test
    fun naturalOrder_ignoresCase() {
        assertEquals(0, naturalNameOrder.compare("a.mp3", "A.mp3"))
    }

    @Test
    fun sortTracks_naturalAndStable() {
        val sorted = sortTracks(listOf(t("10.mp3"), t("2.mp3"), t("1.mp3"), t("B.mp3"), t("a.mp3")))
        assertEquals(listOf("1.mp3", "2.mp3", "10.mp3", "a.mp3", "B.mp3"), sorted.map { it.name })
    }

    @Test
    fun sortTracks_equalNamesByDocumentId() {
        val sorted = sortTracks(listOf(FolderTrack("z", "a.mp3"), FolderTrack("b", "A.mp3")))
        assertEquals(listOf("b", "z"), sorted.map { it.documentId })
    }

    private val sorted = sortTracks(listOf(t("1.mp3"), t("2.mp3"), t("10.mp3")))

    @Test
    fun resumePoint_noSave() {
        assertEquals(0 to 0L, resumePoint(sorted, folder, null))
    }

    @Test
    fun resumePoint_otherFolder() {
        val saved = FolderPosition("content://tree/other", "2.mp3", 5_000L)
        assertEquals(0 to 0L, resumePoint(sorted, folder, saved))
    }

    @Test
    fun resumePoint_existingFile() {
        val saved = FolderPosition(folder, "2.mp3", 5_000L)
        assertEquals(1 to 5_000L, resumePoint(sorted, folder, saved))
    }

    @Test
    fun resumePoint_removedFile_takesNext() {
        val saved = FolderPosition(folder, "3.mp3", 5_000L)
        assertEquals(2 to 0L, resumePoint(sorted, folder, saved))
    }

    @Test
    fun resumePoint_removedLastFile_takesFirst() {
        val saved = FolderPosition(folder, "99.mp3", 5_000L)
        assertEquals(0 to 0L, resumePoint(sorted, folder, saved))
    }

    @Test
    fun resumePoint_emptyList() {
        assertNull(resumePoint(emptyList(), folder, null))
    }

    @Test
    fun nextIndex_wrapsAndHandlesEmpty() {
        assertEquals(1, nextIndex(0, 3))
        assertEquals(0, nextIndex(2, 3))
        assertEquals(0, nextIndex(5, 0))
    }

    @Test
    fun isAudioFile_byMimeOrExtension() {
        assertTrue(isAudioFile("x.MP3", null))
        assertTrue(isAudioFile("x.m4b", "application/octet-stream"))
        assertTrue(isAudioFile("noext", "audio/mpeg"))
        assertFalse(isAudioFile("x.txt", "text/plain"))
        assertFalse(isAudioFile("noext", null))
    }

    @Test
    fun rewindPoint_cases() {
        assertEquals(3 to 15_000L, rewindPoint(3, 45_000L, 30_000L, 100_000L))
        assertEquals(3 to 0L, rewindPoint(3, 30_000L, 30_000L, 100_000L))
        assertEquals(2 to 80_000L, rewindPoint(3, 10_000L, 30_000L, 100_000L))
        assertEquals(2 to 0L, rewindPoint(3, 10_000L, 30_000L, 5_000L))
        assertEquals(0 to 0L, rewindPoint(0, 10_000L, 30_000L, 100_000L))
        assertEquals(3 to 0L, rewindPoint(3, 10_000L, 30_000L, null))
    }

    @Test
    fun displayTitle_tagUsedWhenPresent() {
        assertEquals("Глава 1", walkTrackTitle(tagTitle = "Глава 1", fileName = "01.mp3", useTag = true))
    }

    @Test
    fun displayTitle_blankTagFallsBackToFileName() {
        assertEquals("01 Начало", walkTrackTitle(tagTitle = "  ", fileName = "01 Начало.mp3", useTag = true))
        assertEquals("01 Начало", walkTrackTitle(tagTitle = null, fileName = "01 Начало.mp3", useTag = true))
    }

    @Test
    fun displayTitle_fileNameModeIgnoresTag() {
        assertEquals("01 Начало", walkTrackTitle(tagTitle = "Глава 1", fileName = "01 Начало.mp3", useTag = false))
    }

    @Test
    fun displayTitle_nameWithoutExtensionKeptAsIs() {
        assertEquals("README", walkTrackTitle(tagTitle = null, fileName = "README", useTag = false))
        assertEquals("a.b", walkTrackTitle(tagTitle = null, fileName = "a.b.mp3", useTag = false))
    }

    @Test
    fun trackCounter_isOneBased() {
        assertEquals("3/12", trackCounter(index = 2, count = 12))
    }
}
