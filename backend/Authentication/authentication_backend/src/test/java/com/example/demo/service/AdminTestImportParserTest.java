package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

class AdminTestImportParserTest {

    private static AdminTestImportParser.ParseResult parse(String name, String text) throws Exception {
        return AdminTestImportParser.parse(text.getBytes(StandardCharsets.UTF_8), name);
    }

    @Test
    void csvWithHeaderAndAnswerLetter() throws Exception {
        var r = parse("q.csv", "Câu hỏi,A,B,C,D,Đáp án\n1+1=?,1,2,3,4,B\n"
                + "Thủ đô VN?,Huế,Hà Nội,Đà Nẵng,,B\n,,,,,\n");
        assertEquals(2, r.getQuestions().size());
        var q = r.getQuestions().get(0);
        assertEquals("1+1=?", q.getQuestionTitle());
        assertEquals("B", q.getCorrectAnswer());
        assertEquals("4", q.getChoiceD());
        assertEquals("", r.getQuestions().get(1).getChoiceD());
    }

    @Test
    void csvAnswerCanBeTheOptionTextOrNumber() throws Exception {
        var r = parse("q.csv", "Question,A,B,Answer\nCâu 1,đỏ,xanh,xanh\nCâu 2,đỏ,xanh,1\n");
        assertEquals("B", r.getQuestions().get(0).getCorrectAnswer());
        assertEquals("A", r.getQuestions().get(1).getCorrectAnswer());
    }

    @Test
    void invalidRowsAreSkippedNotFatal() throws Exception {
        var r = parse("q.csv", "Question,A,B,Answer\nOK,1,2,A\nThiếu đáp án,1,2,\nĐáp án sai,1,2,Z\n");
        assertEquals(1, r.getQuestions().size());
        assertEquals(2, r.getSkippedRows());
    }

    @Test
    void plainTextBlocksWithMarkers() throws Exception {
        var r = parse("q.txt", "Câu 1: Thủ đô của Việt Nam là gì?\nA. Huế\n*B. Hà Nội\nC. Cần Thơ\n\n"
                + "Câu 2: 2+2=?\nA. 3\nB. 4 (đúng)\nĐáp án: B\n");
        assertEquals(2, r.getQuestions().size());
        assertEquals("B", r.getQuestions().get(0).getCorrectAnswer());
        assertEquals("Hà Nội", r.getQuestions().get(0).getChoiceB());
        assertEquals("4", r.getQuestions().get(1).getChoiceB());
    }

    @Test
    void xlsxWithSharedStrings() throws Exception {
        byte[] xlsx = zip(
                "xl/sharedStrings.xml", "<sst xmlns=\"x\"><si><t>Câu hỏi</t></si><si><t>A</t></si><si><t>B</t></si>"
                        + "<si><t>Đáp án</t></si><si><t>Mặt trời mọc ở hướng nào?</t></si><si><t>Đông</t></si>"
                        + "<si><t>Tây</t></si></sst>",
                "xl/worksheets/sheet1.xml", "<worksheet xmlns=\"x\"><sheetData>"
                        + "<row r=\"1\"><c r=\"A1\" t=\"s\"><v>0</v></c><c r=\"B1\" t=\"s\"><v>1</v></c>"
                        + "<c r=\"C1\" t=\"s\"><v>2</v></c><c r=\"D1\" t=\"s\"><v>3</v></c></row>"
                        + "<row r=\"2\"><c r=\"A2\" t=\"s\"><v>4</v></c><c r=\"B2\" t=\"s\"><v>5</v></c>"
                        + "<c r=\"C2\" t=\"s\"><v>6</v></c><c r=\"D2\" t=\"inlineStr\"><is><t>A</t></is></c></row>"
                        + "</sheetData></worksheet>");
        var r = AdminTestImportParser.parse(xlsx, "q.xlsx");
        assertEquals(1, r.getQuestions().size());
        assertEquals("Đông", r.getQuestions().get(0).getChoiceA());
        assertEquals("A", r.getQuestions().get(0).getCorrectAnswer());
    }

    @Test
    void xlsxHugeColumnReferenceDoesNotExhaustMemory() throws Exception {
        byte[] xlsx = zip(
                "xl/worksheets/sheet1.xml", "<worksheet xmlns=\"x\"><sheetData>"
                        + "<row r=\"1\"><c r=\"AAAAAA1\" t=\"inlineStr\"><is><t>x</t></is></c>"
                        + "<c r=\"A1\" t=\"inlineStr\"><is><t>hi</t></is></c></row></sheetData></worksheet>");
        var r = AdminTestImportParser.parse(xlsx, "q.xlsx");
        assertEquals(0, r.getQuestions().size());
    }

    @Test
    void zipWithTooManyEntriesIsRejected() throws Exception {
        String[] parts = new String[2 * 250];
        for (int i = 0; i < 250; i++) {
            parts[2 * i] = "junk/" + i + ".txt";
            parts[2 * i + 1] = "x";
        }
        byte[] xlsx = zip(parts);
        org.junit.jupiter.api.Assertions.assertThrows(java.io.IOException.class,
                () -> AdminTestImportParser.parse(xlsx, "q.xlsx"));
    }

    @Test
    void docxWithDoctypeIsRejected() throws Exception {
        byte[] docx = zip("word/document.xml",
                "<!DOCTYPE d [<!ENTITY e SYSTEM \"file:///etc/passwd\">]><d>&e;</d>");
        org.junit.jupiter.api.Assertions.assertThrows(java.io.IOException.class,
                () -> AdminTestImportParser.parse(docx, "q.docx"));
    }

    @Test
    void docxParagraphs() throws Exception {
        String w = "xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"";
        byte[] docx = zip("word/document.xml", "<w:document " + w + "><w:body>"
                + p("Câu 1: 2+3=?") + p("A. 4") + p("B. 5") + p("Đáp án: B") + "</w:body></w:document>");
        var r = AdminTestImportParser.parse(docx, "q.docx");
        assertEquals(1, r.getQuestions().size());
        assertEquals("B", r.getQuestions().get(0).getCorrectAnswer());
    }

    @Test
    void pdfText() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.setLeading(16f);
                cs.newLineAtOffset(50, 700);
                for (String line : new String[]{"Question 1: Capital of France?", "A. Paris", "B. Rome", "Answer: A"}) {
                    cs.showText(line);
                    cs.newLine();
                }
                cs.endText();
            }
            doc.save(out);
        }
        var r = AdminTestImportParser.parse(out.toByteArray(), "q.pdf");
        assertEquals(1, r.getQuestions().size(), r.getFormat());
        assertEquals("Paris", r.getQuestions().get(0).getChoiceA());
        assertEquals("A", r.getQuestions().get(0).getCorrectAnswer());
    }

    @Test
    void emptyAndGarbageGiveNothing() throws Exception {
        assertTrue(parse("q.csv", "").isEmpty());
        assertTrue(parse("q.txt", "xin chào\nkhông có câu hỏi").isEmpty());
        assertFalse(parse("q.txt", "Câu 1: a?\nA. x\nB. y\nĐáp án: A").isEmpty());
    }

    @Test
    void xmlExternalEntitiesAreNotResolved() throws Exception {
        byte[] docx = zip("word/document.xml",
                "<?xml version=\"1.0\"?><!DOCTYPE d [<!ENTITY x SYSTEM \"file:///etc/passwd\">]>"
                        + "<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">"
                        + "<w:body>" + p("&x;") + "</w:body></w:document>");
        try {
            var r = AdminTestImportParser.parse(docx, "q.docx");
            assertTrue(r.isEmpty());
        } catch (java.io.IOException expected) {
            // DOCTYPE bi tu choi: cung la ket qua dung
        }
    }

    private static String p(String text) {
        return "<w:p><w:r><w:t>" + text + "</w:t></w:r></w:p>";
    }

    private static byte[] zip(String... namesAndContents) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            for (int i = 0; i < namesAndContents.length; i += 2) {
                zip.putNextEntry(new ZipEntry(namesAndContents[i]));
                zip.write(namesAndContents[i + 1].getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return out.toByteArray();
    }
}
