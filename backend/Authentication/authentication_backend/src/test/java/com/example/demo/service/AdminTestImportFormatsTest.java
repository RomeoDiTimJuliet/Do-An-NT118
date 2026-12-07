package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

/** Các kiểu viết đề thường gặp trong tệp .txt/.docx/.pdf. */
class AdminTestImportFormatsTest {

    private static AdminTestImportParser.ParseResult txt(String s) throws Exception {
        return AdminTestImportParser.parse(s.getBytes(StandardCharsets.UTF_8), "q.txt");
    }

    @Test
    void userSample() throws Exception {
        var r = txt("Câu 1: Mặt Trời mọc đằng nào?\n*A. Đông\nB. Tây \nC. Nam\nD. Bắc\n\n"
                + "2. Con mèo kêu sao?\n\n*a) Meo\nb) Gâu\nc) Chíp\nd) Grừ\n");
        assertEquals(2, r.getQuestions().size());
        assertEquals(0, r.getSkippedRows());
        assertEquals("Mặt Trời mọc đằng nào?", r.getQuestions().get(0).getQuestionTitle());
        assertEquals("A", r.getQuestions().get(0).getCorrectAnswer());
        assertEquals("Tây", r.getQuestions().get(0).getChoiceB());
        assertEquals("Con mèo kêu sao?", r.getQuestions().get(1).getQuestionTitle());
        assertEquals("A", r.getQuestions().get(1).getCorrectAnswer());
        assertEquals("Grừ", r.getQuestions().get(1).getChoiceD());
    }

    @Test
    void answerLineAfterOptions() throws Exception {
        var r = txt("Câu 1. 1+1 bằng mấy?\nA. 1\nB. 2\nC. 3\nD. 4\nĐáp án: B\n\n"
                + "Câu 2. 2+2 bằng mấy?\nA) 3\nB) 4\nC) 5\nD) 6\nĐáp án đúng: B\n");
        assertEquals(2, r.getQuestions().size());
        assertEquals("B", r.getQuestions().get(0).getCorrectAnswer());
        assertEquals("B", r.getQuestions().get(1).getCorrectAnswer());
    }

    @Test
    void answerAbbreviationsAndLowercase() throws Exception {
        var r = txt("Câu 1: Thủ đô Pháp?\nA. Paris\nB. Rome\nC. Bonn\nD. Oslo\nĐA: A\n\n"
                + "Câu 2: Thủ đô Ý?\nA. Paris\nB. Rome\nC. Bonn\nD. Oslo\nANS: B\n\n"
                + "Câu 3: Thủ đô Đức?\nA. Paris\nB. Rome\nC. Berlin\nD. Oslo\nđáp án c\n");
        assertEquals(3, r.getQuestions().size());
        assertEquals("A", r.getQuestions().get(0).getCorrectAnswer());
        assertEquals("B", r.getQuestions().get(1).getCorrectAnswer());
        assertEquals("C", r.getQuestions().get(2).getCorrectAnswer());
    }

    @Test
    void markersAtEndOfOption() throws Exception {
        var r = txt("1) Số nguyên tố nhỏ nhất?\nA. 0\nB. 1\nC. 2 (đúng)\nD. 3\n\n"
                + "2) Thủ đô Việt Nam?\nA. Hà Nội *\nB. Huế\nC. Đà Nẵng\nD. Cần Thơ\n");
        assertEquals(2, r.getQuestions().size());
        assertEquals("C", r.getQuestions().get(0).getCorrectAnswer());
        assertEquals("2", r.getQuestions().get(0).getChoiceC());
        assertEquals("A", r.getQuestions().get(1).getCorrectAnswer());
        assertEquals("Hà Nội", r.getQuestions().get(1).getChoiceA());
    }

    @Test
    void noBlankLinesBetweenQuestions() throws Exception {
        var r = txt("Câu 1: Màu trời?\nA. Xanh\n*B. Đỏ\nC. Vàng\nD. Tím\n"
                + "Câu 2: Màu cỏ?\n*A. Xanh\nB. Đỏ\nC. Vàng\nD. Tím\n"
                + "Câu 3: Màu máu?\nA. Xanh\nB. Đỏ\nĐáp án: B\n");
        assertEquals(3, r.getQuestions().size());
        assertEquals("B", r.getQuestions().get(0).getCorrectAnswer());
        assertEquals("A", r.getQuestions().get(1).getCorrectAnswer());
        assertEquals("Đỏ", r.getQuestions().get(2).getChoiceB());
    }

    @Test
    void twoOrThreeOptionsAndWrappedLines() throws Exception {
        var r = txt("Câu 1: Đúng hay sai: trái đất phẳng?\n*A. Sai\nB. Đúng\n\n"
                + "Câu 2: Câu hỏi rất dài\nvà xuống dòng giữa chừng?\nA. Một\nđáp án dài\nB. Hai\n*C. Ba\n");
        assertEquals(2, r.getQuestions().size());
        assertEquals("A", r.getQuestions().get(0).getCorrectAnswer());
        assertEquals("Câu hỏi rất dài và xuống dòng giữa chừng?", r.getQuestions().get(1).getQuestionTitle());
        assertEquals("Một đáp án dài", r.getQuestions().get(1).getChoiceA());
        assertEquals("C", r.getQuestions().get(1).getCorrectAnswer());
    }

    @Test
    void bulletsAndAlternateSeparators() throws Exception {
        var r = txt("Question 1: Capital of Japan?\nA/ Osaka\nB/ Tokyo ✓\nC/ Kyoto\nD/ Nara\n\n"
                + "Q2. Largest planet?\nA - Mars\nB - Jupiter\nC - Venus\nD - Earth\nAnswer: B\n");
        assertEquals(2, r.getQuestions().size());
        assertEquals("B", r.getQuestions().get(0).getCorrectAnswer());
        assertEquals("Tokyo", r.getQuestions().get(0).getChoiceB());
        assertEquals("B", r.getQuestions().get(1).getCorrectAnswer());
    }

    @Test
    void windowsLineEndingsAndBom() throws Exception {
        var r = txt("﻿Câu 1: A hay B?\r\n*A. Một\r\nB. Hai\r\n\r\nCâu 2: C hay D?\r\nA. Ba\r\n*B. Bốn\r\n");
        assertEquals(2, r.getQuestions().size());
    }
}
