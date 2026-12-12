package com.example

import com.example.domain.model.ReadingMode
import com.example.domain.model.SeriesType
import com.example.util.ArchiveExtractor
import com.example.util.NaturalSort
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun naturalSort_ordersNumericFilenamesCorrectly() {
        val unsorted = listOf("10.jpg", "2.jpg", "1.jpg", "20.png", "3.webp", "ch1_p12.jpg", "ch1_p2.jpg")
        val sorted = unsorted.sortedWith(NaturalSort.comparator)
        assertEquals(
            listOf("1.jpg", "2.jpg", "3.webp", "10.jpg", "20.png", "ch1_p2.jpg", "ch1_p12.jpg"),
            sorted
        )
    }

    @Test
    fun archiveExtractor_filtersValidImagesAndSkipsMacOsMetadata() {
        assertTrue(ArchiveExtractor.isImageFileName("chapter01/002.jpg"))
        assertTrue(ArchiveExtractor.isImageFileName("page_10.PNG"))
        assertTrue(ArchiveExtractor.isImageFileName("strip_01.webp"))
        assertFalse(ArchiveExtractor.isImageFileName("__MACOSX/._001.jpg"))
        assertFalse(ArchiveExtractor.isImageFileName(".DS_Store"))
        assertFalse(ArchiveExtractor.isImageFileName("notes.txt"))
    }

    @Test
    fun seriesType_autoSelectsDefaultReadingMode() {
        assertEquals(ReadingMode.MANGA_RTL, SeriesType.MANGA.defaultReadingMode())
        assertEquals(ReadingMode.WEBTOON_VERTICAL, SeriesType.MANHWA.defaultReadingMode())
    }

    @Test
    fun cloudImporter_normalizesShareLinks() {
        assertEquals(
            "https://drive.google.com/uc?export=download&id=ABC123",
            com.example.util.CloudImporter.normalizeCloudUrl("https://drive.google.com/file/d/ABC123/view?usp=sharing")
        )
        assertEquals(
            "https://www.dropbox.com/s/xyz/ch1.cbz?dl=1",
            com.example.util.CloudImporter.normalizeCloudUrl("https://www.dropbox.com/s/xyz/ch1.cbz?dl=0")
        )
        assertEquals(
            "https://raw.githubusercontent.com/user/repo/main/ch1.cbz",
            com.example.util.CloudImporter.normalizeCloudUrl("https://github.com/user/repo/blob/main/ch1.cbz")
        )
    }
}
