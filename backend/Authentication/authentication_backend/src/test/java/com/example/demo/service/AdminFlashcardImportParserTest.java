package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.example.demo.dto.admin.ContentDtos.CardInput;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

class AdminFlashcardImportParserTest {

    private static List<CardInput> parse(String name, String text) {
        return AdminFlashcardImportParser.parse(name, text.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void fourPartLineWithImages() {
        List<CardInput> cards = parse("a.txt",
                "cat|https://x.test/cat.png|con mèo|https://x.test/meo.jpg\n"
                        + "dog||con chó|\n"
                        + "bird|https://x.test/b.webp|chim|\n");
        assertEquals(3, cards.size());
        assertEquals("cat", cards.get(0).term());
        assertEquals("https://x.test/cat.png", cards.get(0).frontImage());
        assertEquals("con mèo", cards.get(0).definition());
        assertEquals("https://x.test/meo.jpg", cards.get(0).backImage());
        assertNull(cards.get(1).frontImage());
        assertNull(cards.get(1).backImage());
        assertEquals("https://x.test/b.webp", cards.get(2).frontImage());
        assertNull(cards.get(2).backImage());
    }

    @Test
    void emptyImageShorthand() {
        List<CardInput> cards = parse("a.txt", "front||back|");
        assertEquals(1, cards.size());
        assertNull(cards.get(0).frontImage());
        assertNull(cards.get(0).backImage());
    }

    @Test
    void twoPartPipeLineAndOldDashFormatStillWork() {
        List<CardInput> cards = parse("a.md", "hello|xin chào\n1) book - sách\n- pen - bút\n# ghi chú\n\n");
        assertEquals(3, cards.size());
        assertEquals("hello", cards.get(0).term());
        assertEquals("xin chào", cards.get(0).definition());
        assertEquals("sách", cards.get(1).definition());
        assertEquals("pen", cards.get(2).term());
    }

    @Test
    void badPipeLinesReportTheLineNumber() {
        IllegalArgumentException three = assertThrows(IllegalArgumentException.class,
                () -> parse("a.txt", "ok|đúng\na|b|c"));
        assertEquals(true, three.getMessage().startsWith("Dòng 2"), three.getMessage());
        IllegalArgumentException notUrl = assertThrows(IllegalArgumentException.class,
                () -> parse("a.txt", "a|cat.png|b|"));
        assertEquals(true, notUrl.getMessage().contains("http"), notUrl.getMessage());
        assertThrows(IllegalArgumentException.class, () -> parse("a.txt", "|https://x.test/a.png|b|"));
        assertThrows(IllegalArgumentException.class, () -> parse("a.txt", "a||  |"));
    }

    @Test
    void csvWithFourColumnsIsFrontImageBackImage() {
        List<CardInput> cards = parse("a.csv",
                "term,front_image,definition,back_image\n"
                        + "cat,https://x.test/c.png,mèo,\n"
                        + "dog,,chó,https://x.test/d.png\n");
        assertEquals(2, cards.size());
        assertEquals("https://x.test/c.png", cards.get(0).frontImage());
        assertNull(cards.get(0).backImage());
        assertEquals("https://x.test/d.png", cards.get(1).backImage());
    }

    @Test
    void plainTwoColumnCsvIsUnchanged() {
        List<CardInput> cards = parse("a.csv", "term,definition\ncat,mèo\ndog,chó\n");
        assertEquals(2, cards.size());
        assertNull(cards.get(0).frontImage());
    }

    @Test
    void limitsAndUnsupportedExtension() {
        StringBuilder many = new StringBuilder();
        for (int i = 0; i < 501; i++) {
            many.append("t").append(i).append("|d").append(i).append('\n');
        }
        assertThrows(IllegalArgumentException.class, () -> parse("a.txt", many.toString()));
        assertThrows(IllegalArgumentException.class, () -> parse("a.pdf", "x|y"));
        assertThrows(IllegalArgumentException.class, () -> parse("a.txt", ""));
    }
}
