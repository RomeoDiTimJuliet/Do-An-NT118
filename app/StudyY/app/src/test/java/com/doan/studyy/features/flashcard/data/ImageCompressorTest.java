package com.doan.studyy.features.flashcard.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ImageCompressorTest {

    @Test
    public void smallImagesAreNotSubsampled() {
        assertEquals(1, ImageCompressor.sampleSize(1000, 800, 1280));
        assertEquals(1, ImageCompressor.sampleSize(1280, 1280, 1280));
    }

    @Test
    public void largeImagesKeepLongestSideAtLeastMax() {
        assertEquals(2, ImageCompressor.sampleSize(4000, 3000, 1280));
        assertEquals(4, ImageCompressor.sampleSize(5120, 100, 1280));
        assertEquals(8, ImageCompressor.sampleSize(12000, 9000, 1280));

        for (int longest : new int[]{1300, 2559, 2560, 4000, 9999, 12000}) {
            int size = ImageCompressor.sampleSize(longest, 10, 1280);
            assertTrue(longest / size >= 1280 || size == 1);
        }
    }

    @Test
    public void targetStaysBelowServerLimit() {
        assertTrue(ImageCompressor.MAX_BYTES < 1024 * 1024);
    }
}
