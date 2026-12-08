package com.example.demo.service;



import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

/**
 * Bộ đọc tệp nhập câu hỏi trắc nghiệm (.csv, .tsv, .txt, .xlsx, .docx, .pdf) cho webadmin.
 * Dựa trên bộ đọc trong app Android, mở rộng thêm: đáp án viết tắt (ĐA:, Ans:), dấu ✓/✔ cuối đáp án,
 * dấu phân cách "A/" và dòng nối tiếp bắt đầu bằng "đáp án…".
 */
public final class AdminTestImportParser {

    // ==================== KHỞI TẠO BIẾN CLASS ====================

    public static final int MAX_FILE_BYTES = 10 * 1024 * 1024;
    private static final int MAX_XML_ENTRY_BYTES = 4 * 1024 * 1024;
    /** Tong dung luong giai nen cua moi muc trong tep zip (chong zip bomb) va so muc toi da. */
    private static final int MAX_ZIP_INFLATED_BYTES = 20 * 1024 * 1024;
    private static final int MAX_ZIP_ENTRIES = 200;
    /** Mot o/cau hoi dai hon muc nay thi khong noi them dong tiep theo. */
    private static final int MAX_FIELD_CHARS = 2000;
    /** Cot toi da khi doc xlsx (Excel toi da 16384; bang cau hoi chi dung 6) va so hang toi da. */
    private static final int MAX_XLSX_COLUMN = 63;
    private static final int MAX_XLSX_ROWS = 5000;
    private static final int MAX_PDF_PAGES = 100;
    private static final int MAX_XML_DEPTH = 200;

    private static final Pattern QUESTION_PREFIX_PATTERN =
            Pattern.compile("^(?:(?:câu|cau|question|q)\\s*\\d+\\s*[:.)\\-]?|\\d+\\s*[.)\\-])\\s*(.+)$",
                    Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern OPTION_LINE_PATTERN =
            Pattern.compile("^([*✓✔]?\\s*)?([A-Da-d])\\s*(?:[.):\\-]|/(?=\\s))\\s*(.+)$");
    private static final Pattern ANSWER_LINE_PATTERN =
            Pattern.compile("^(?:đáp án(?:\\s*đúng)?|dap an(?:\\s*dung)?|answer|key|correct|(?:đa|da|ans)(?=\\s*[:.\\-]))\\s*[:.\\-]?\\s*(.+)$",
                    Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern CELL_REF_PATTERN = Pattern.compile("^([A-Za-z]+)(\\d+)$");

    private AdminTestImportParser() {
    }

    /** Một câu hỏi đã đọc: tối đa 4 lựa chọn A-D và chữ cái đáp án đúng. */
    public static final class Item {
        private String questionTitle = "";
        private String choiceA = "";
        private String choiceB = "";
        private String choiceC = "";
        private String choiceD = "";
        private String correctAnswer = "";

        public String getQuestionTitle() { return questionTitle; }
        public void setQuestionTitle(String v) { questionTitle = v; }
        public String getChoiceA() { return choiceA; }
        public void setChoiceA(String v) { choiceA = v; }
        public String getChoiceB() { return choiceB; }
        public void setChoiceB(String v) { choiceB = v; }
        public String getChoiceC() { return choiceC; }
        public void setChoiceC(String v) { choiceC = v; }
        public String getChoiceD() { return choiceD; }
        public void setChoiceD(String v) { choiceD = v; }
        public String getCorrectAnswer() { return correctAnswer; }
        public void setCorrectAnswer(String v) { correctAnswer = v; }
    }

    public static final class ParseResult {
        private final List<Item> questions;
        private final int skippedRows;
        private final String format;

        public ParseResult(
                List<Item> questions,
                int skippedRows,
                String format
        ) {
            this.questions = Collections.unmodifiableList(new ArrayList<>(questions));
            this.skippedRows = Math.max(0, skippedRows);
            this.format = format;
        }

        public List<Item> getQuestions() {
            return questions;
        }

        public int getSkippedRows() {
            return skippedRows;
        }

        public String getFormat() {
            return format;
        }

        public boolean isEmpty() {
            return questions.isEmpty();
        }
    }

    // ==================== PHÂN TÍCH TỆP ĐẦU VÀO ====================

    public static ParseResult parse(InputStream inputStream, String fileName)
            throws IOException {
        byte[] bytes = readBytesLimited(inputStream, MAX_FILE_BYTES);
        return parse(bytes, fileName);
    }

    public static ParseResult parse(byte[] bytes, String fileName)
            throws IOException {
        String ext = extractExtension(fileName);
        if ("xlsx".equals(ext)) {
            return parseXlsx(bytes);
        }
        if ("docx".equals(ext)) {
            return parseDocx(bytes);
        }
        if ("pdf".equals(ext)) {
            return parsePdf(bytes);
        }
        String text = decodeUtf8(bytes);
        if ("csv".equals(ext) || "tsv".equals(ext)) {
            return parseCsvText(text);
        }
        // Với .txt hoặc tên tệp không rõ phần mở rộng: thử dạng bảng nếu có dấu phân tách rõ ràng,
        // nếu không thì dùng bộ phân tích văn bản trắc nghiệm.
        ParseResult csvAttempt = parseCsvText(text);
        if (!csvAttempt.isEmpty()) {
            return new ParseResult(csvAttempt.getQuestions(), csvAttempt.getSkippedRows(), "TXT_TABLE");
        }
        return parsePlainText(text, "TXT");
    }

    public static ParseResult parseCsvText(String rawText) {
        if (rawText == null || rawText.trim().isEmpty()) {
            return new ParseResult(Collections.emptyList(), 0, "CSV");
        }
        String text = stripBom(rawText);
        char delimiter = detectDelimiter(text);
        List<List<String>> rows = parseDelimitedRows(text, delimiter);
        return mapTabularRows(rows, "CSV");
    }

    public static ParseResult parsePlainText(String rawText) {
        return parsePlainText(rawText, "TEXT");
    }

    private static ParseResult parsePlainText(String rawText, String format) {
        if (rawText == null || rawText.trim().isEmpty()) {
            return new ParseResult(Collections.emptyList(), 0, format);
        }
        String text = stripBom(rawText).replace("\r\n", "\n").replace('\r', '\n');
        String[] lines = text.split("\n");

        List<Item> parsed = new ArrayList<>();
        int skipped = 0;

        String currentQuestion = null;
        String[] currentOptions = new String[4];
        String currentAnswer = "";
        int lastOptionIndex = -1;

        for (String rawLine : lines) {
            String line = rawLine == null ? "" : rawLine.trim();
            if (line.isEmpty()) {
                if (currentQuestion != null && hasAnyOption(currentOptions)) {
                    if (tryCommitBlock(currentQuestion, currentOptions, currentAnswer, parsed)) {
                        // committed
                    } else {
                        skipped++;
                    }
                    currentQuestion = null;
                    currentOptions = new String[4];
                    currentAnswer = "";
                    lastOptionIndex = -1;
                }
                continue;
            }

            Matcher answerMatcher = ANSWER_LINE_PATTERN.matcher(line);
            if (answerMatcher.matches() && currentQuestion != null) {
                String token = normalizeAnswerToken(answerMatcher.group(1), currentOptions);
                // "Đáp án dài…" không phải dòng đáp án: chỉ nhận khi đọc ra được A-D, còn lại là dòng nối tiếp
                if (!token.isEmpty()) {
                    currentAnswer = token;
                    lastOptionIndex = -1;
                    continue;
                }
            }

            Matcher optionMatcher = OPTION_LINE_PATTERN.matcher(line);
            if (optionMatcher.matches()) {
                String marker = optionMatcher.group(1);
                String letter = optionMatcher.group(2).toUpperCase(Locale.ROOT);
                String optText = optionMatcher.group(3).trim();
                int idx = letter.charAt(0) - 'A';
                if (idx >= 0 && idx < 4) {
                    if (optText.toLowerCase(Locale.ROOT).endsWith("(đúng)") || optText.endsWith("*")
                            || optText.endsWith("✓") || optText.endsWith("✔")) {
                        currentAnswer = letter;
                        optText = optText.replaceAll("(?i)\\(đúng\\)$|[*✓✔]$", "").trim();
                    } else if (marker != null && !marker.trim().isEmpty()) {
                        currentAnswer = letter;
                    }
                    currentOptions[idx] = optText;
                    lastOptionIndex = idx;
                    continue;
                }
            }

            Matcher questionMatcher = QUESTION_PREFIX_PATTERN.matcher(line);
            if (questionMatcher.matches()) {
                if (currentQuestion != null) {
                    if (!tryCommitBlock(currentQuestion, currentOptions, currentAnswer, parsed)) {
                        skipped++;
                    }
                    currentOptions = new String[4];
                    currentAnswer = "";
                }
                currentQuestion = questionMatcher.group(1).trim();
                lastOptionIndex = -1;
                continue;
            }

            if (currentQuestion == null) {
                currentQuestion = line;
                lastOptionIndex = -1;
            } else if (lastOptionIndex >= 0 && lastOptionIndex < 4) {
                if (currentOptions[lastOptionIndex].length() < MAX_FIELD_CHARS) {
                    currentOptions[lastOptionIndex] = (currentOptions[lastOptionIndex] + " " + line).trim();
                }
            } else if (!hasAnyOption(currentOptions)) {
                if (currentQuestion.length() < MAX_FIELD_CHARS) {
                    currentQuestion = (currentQuestion + " " + line).trim();
                }
            }
        }

        if (currentQuestion != null) {
            if (!tryCommitBlock(currentQuestion, currentOptions, currentAnswer, parsed)) {
                skipped++;
            }
        }

        return new ParseResult(parsed, skipped, format);
    }

    // ==================== PHÂN TÍCH XLSX / DOCX / PDF ====================

    private static ParseResult parseXlsx(byte[] bytes) throws IOException {
        List<String> sharedStrings = new ArrayList<>();
        byte[] sheetBytes = null;

        boolean sawShared = false;
        int[] budget = {MAX_ZIP_INFLATED_BYTES};
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            int entries = 0;
            while ((entry = zis.getNextEntry()) != null) {
                if (++entries > MAX_ZIP_ENTRIES) {
                    throw new IOException("Tệp nén có quá nhiều mục");
                }
                if (entry.isDirectory()) {
                    continue;
                }
                String name = entry.getName();
                String lower = name.toLowerCase(Locale.ROOT);
                if ("xl/sharedstrings.xml".equals(lower) && !sawShared) {
                    sawShared = true;
                    sharedStrings = parseSharedStrings(readEntry(zis, budget));
                } else if (sheetBytes == null
                        && lower.startsWith("xl/worksheets/sheet") && lower.endsWith(".xml")) {
                    sheetBytes = readEntry(zis, budget);
                } else {
                    drainEntry(zis, budget);
                }
            }
        }

        if (sheetBytes == null) {
            return new ParseResult(Collections.emptyList(), 0, "XLSX");
        }
        List<List<String>> rows = parseXlsxSheet(sheetBytes, sharedStrings);
        return mapTabularRows(rows, "XLSX");
    }

    private static ParseResult parseDocx(byte[] bytes) throws IOException {
        byte[] docXml = null;
        int[] budget = {MAX_ZIP_INFLATED_BYTES};
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            int entries = 0;
            while ((entry = zis.getNextEntry()) != null) {
                if (++entries > MAX_ZIP_ENTRIES) {
                    throw new IOException("Tệp nén có quá nhiều mục");
                }
                if (!entry.isDirectory() && "word/document.xml".equalsIgnoreCase(entry.getName())) {
                    docXml = readEntry(zis, budget);
                    break;
                }
                drainEntry(zis, budget);
            }
        }
        if (docXml == null) {
            return new ParseResult(Collections.emptyList(), 0, "DOCX");
        }

        try {
            Document doc = parseXml(docXml);
            // Nếu có bảng câu hỏi trong DOCX, ưu tiên đọc theo hàng bảng trước.
            List<List<String>> tableRows = extractDocxTableRows(doc);
            if (!tableRows.isEmpty()) {
                ParseResult tableResult = mapTabularRows(tableRows, "DOCX_TABLE");
                if (!tableResult.isEmpty()) {
                    return tableResult;
                }
            }
            String text = extractDocxParagraphText(doc);
            return parsePlainText(text, "DOCX");
        } catch (Exception e) {
            throw new IOException("Không đọc được cấu trúc tệp DOCX", e);
        }
    }

    private static ParseResult parsePdf(byte[] bytes) throws IOException {
        try (PDDocument document = Loader.loadPDF(bytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setEndPage(MAX_PDF_PAGES);
            String text = stripper.getText(document);
            ParseResult textResult = parsePlainText(text, "PDF");
            if (!textResult.isEmpty()) {
                return textResult;
            }
            ParseResult tableAttempt = parseCsvText(text);
            if (!tableAttempt.isEmpty()) {
                return new ParseResult(tableAttempt.getQuestions(), tableAttempt.getSkippedRows(), "PDF_TABLE");
            }
            return textResult;
        } catch (Exception e) {
            throw new IOException("Không đọc được nội dung tệp PDF", e);
        }
    }

    // ==================== BỘ PHÂN TÍCH BẢNG & XML NỘI BỘ ====================

    private static ParseResult mapTabularRows(List<List<String>> rows, String format) {
        List<Item> result = new ArrayList<>();
        int skipped = 0;

        for (int r = 0; r < rows.size(); r++) {
            List<String> cols = rows.get(r);
            if (isRowCompletelyEmpty(cols)) {
                continue;
            }
            if (r == 0 && isHeaderRow(cols)) {
                continue;
            }

            if (cols.size() < 4) {
                skipped++;
                continue;
            }

            String question = safeTrim(cols.get(0));
            String choiceA;
            String choiceB;
            String choiceC = "";
            String choiceD = "";
            String rawAnswer;

            if (cols.size() >= 6) {
                choiceA = safeTrim(cols.get(1));
                choiceB = safeTrim(cols.get(2));
                choiceC = safeTrim(cols.get(3));
                choiceD = safeTrim(cols.get(4));
                rawAnswer = safeTrim(cols.get(5));
            } else if (cols.size() == 5) {
                choiceA = safeTrim(cols.get(1));
                choiceB = safeTrim(cols.get(2));
                choiceC = safeTrim(cols.get(3));
                rawAnswer = safeTrim(cols.get(4));
            } else {
                choiceA = safeTrim(cols.get(1));
                choiceB = safeTrim(cols.get(2));
                rawAnswer = safeTrim(cols.get(3));
            }

            String[] opts = new String[]{choiceA, choiceB, choiceC, choiceD};
            String normalizedAnswer = normalizeAnswerToken(rawAnswer, opts);
            if (!tryCommitBlock(question, opts, normalizedAnswer, result)) {
                skipped++;
            }
        }

        return new ParseResult(result, skipped, format);
    }

    private static boolean tryCommitBlock(
            String question,
            String[] opts,
            String answer,
            List<Item> target
    ) {
        String q = safeTrim(question);
        String optA = safeTrim(opts[0]);
        String optB = safeTrim(opts[1]);
        String optC = safeTrim(opts[2]);
        String optD = safeTrim(opts[3]);
        String ans = safeTrim(answer).toUpperCase(Locale.ROOT);

        if (q.isEmpty() || optA.isEmpty() || optB.isEmpty()) {
            return false;
        }
        int correctIdx = letterToIndex(ans);
        int validOptionCount = 2 + (!optC.isEmpty() ? 1 : 0) + (!optD.isEmpty() ? 1 : 0);
        if (correctIdx < 0 || correctIdx >= validOptionCount) {
            return false;
        }
        // Không cho phép đáp án D có dữ liệu khi C trống
        if (optC.isEmpty() && !optD.isEmpty()) {
            return false;
        }

        Item item = new Item();
        item.setQuestionTitle(q);
        item.setChoiceA(optA);
        item.setChoiceB(optB);
        item.setChoiceC(optC);
        item.setChoiceD(optD);
        item.setCorrectAnswer(ans);
        target.add(item);
        return true;
    }

    private static String normalizeAnswerToken(String raw, String[] opts) {
        String token = safeTrim(raw);
        if (token.isEmpty()) {
            return "";
        }
        String upper = token.toUpperCase(Locale.ROOT);
        if ("A".equals(upper) || "B".equals(upper) || "C".equals(upper) || "D".equals(upper)) {
            return upper;
        }
        if ("1".equals(upper)) return "A";
        if ("2".equals(upper)) return "B";
        if ("3".equals(upper)) return "C";
        if ("4".equals(upper)) return "D";

        Matcher leadingLetter = Pattern.compile("^(?:đáp án|dap an|option)?\\s*([A-D])(?:[.):\\s].*)?$",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(token);
        if (leadingLetter.matches()) {
            return leadingLetter.group(1).toUpperCase(Locale.ROOT);
        }

        for (int i = 0; i < opts.length; i++) {
            if (opts[i] != null && !opts[i].trim().isEmpty()
                    && opts[i].trim().equalsIgnoreCase(token)) {
                return String.valueOf((char) ('A' + i));
            }
        }
        return "";
    }

    private static boolean isHeaderRow(List<String> cols) {
        String c0 = cols.isEmpty() ? "" : safeTrim(cols.get(0)).toLowerCase(Locale.ROOT);
        String cLast = cols.isEmpty() ? "" : safeTrim(cols.get(cols.size() - 1)).toLowerCase(Locale.ROOT);
        if (c0.contains("câu hỏi") || c0.contains("cau hoi") || c0.contains("question")
                || c0.equals("stt") || c0.contains("nội dung") || c0.contains("noi dung")) {
            return true;
        }
        return cLast.contains("đáp án") || cLast.contains("dap an")
                || cLast.equals("answer") || cLast.equals("correct") || cLast.equals("key");
    }

    private static boolean isRowCompletelyEmpty(List<String> cols) {
        for (String col : cols) {
            if (col != null && !col.trim().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static boolean hasAnyOption(String[] opts) {
        for (String opt : opts) {
            if (opt != null && !opt.trim().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public static int letterToIndex(String letter) {
        String s = safeTrim(letter).toUpperCase(Locale.ROOT);
        if ("A".equals(s)) return 0;
        if ("B".equals(s)) return 1;
        if ("C".equals(s)) return 2;
        if ("D".equals(s)) return 3;
        return -1;
    }

    private static char detectDelimiter(String text) {
        String firstNonEmpty = "";
        for (String line : text.split("\n")) {
            if (!line.trim().isEmpty()) {
                firstNonEmpty = line;
                break;
            }
        }
        int commas = countOutsideQuotes(firstNonEmpty, ',');
        int semicolons = countOutsideQuotes(firstNonEmpty, ';');
        int tabs = countOutsideQuotes(firstNonEmpty, '\t');
        if (tabs >= commas && tabs >= semicolons && tabs > 0) return '\t';
        if (semicolons > commas) return ';';
        return ',';
    }

    private static int countOutsideQuotes(String line, char target) {
        boolean inQuotes = false;
        int count = 0;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (!inQuotes && c == target) {
                count++;
            }
        }
        return count;
    }

    private static List<List<String>> parseDelimitedRows(String text, char delimiter) {
        List<List<String>> rows = new ArrayList<>();
        List<String> currentRow = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean inQuotes = false;

        int len = text.length();
        for (int i = 0; i < len; i++) {
            char c = text.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < len && text.charAt(i + 1) == '"') {
                        cell.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    cell.append(c);
                }
            } else {
                if (c == '"') {
                    inQuotes = true;
                } else if (c == delimiter) {
                    currentRow.add(cell.toString());
                    cell.setLength(0);
                } else if (c == '\r') {
                    if (i + 1 < len && text.charAt(i + 1) == '\n') {
                        i++;
                    }
                    currentRow.add(cell.toString());
                    cell.setLength(0);
                    rows.add(currentRow);
                    currentRow = new ArrayList<>();
                } else if (c == '\n') {
                    currentRow.add(cell.toString());
                    cell.setLength(0);
                    rows.add(currentRow);
                    currentRow = new ArrayList<>();
                } else {
                    cell.append(c);
                }
            }
        }
        if (cell.length() > 0 || !currentRow.isEmpty()) {
            currentRow.add(cell.toString());
            rows.add(currentRow);
        }
        return rows;
    }

    private static List<String> parseSharedStrings(byte[] xmlBytes) {
        List<String> strings = new ArrayList<>();
        try {
            Document doc = parseXml(xmlBytes);
            NodeList siNodes = doc.getElementsByTagName("*");
            for (int i = 0; i < siNodes.getLength(); i++) {
                Node node = siNodes.item(i);
                if ("si".equals(localName(node))) {
                    strings.add(collectTextTags(node));
                }
            }
        } catch (Exception ignored) {
            return strings;
        }
        return strings;
    }

    private static List<List<String>> parseXlsxSheet(
            byte[] sheetBytes,
            List<String> sharedStrings
    ) throws IOException {
        List<List<String>> rows = new ArrayList<>();
        try {
            Document doc = parseXml(sheetBytes);
            NodeList allNodes = doc.getElementsByTagName("*");
            for (int i = 0; i < allNodes.getLength(); i++) {
                Node rowNode = allNodes.item(i);
                if (!"row".equals(localName(rowNode))) {
                    continue;
                }
                if (rows.size() >= MAX_XLSX_ROWS) {
                    break;
                }
                Map<Integer, String> colMap = new HashMap<>();
                int maxCol = -1;
                int sequentialCol = 0;
                NodeList children = rowNode.getChildNodes();
                for (int j = 0; j < children.getLength(); j++) {
                    Node cellNode = children.item(j);
                    if (!"c".equals(localName(cellNode))) {
                        continue;
                    }
                    Element cellEl = (Element) cellNode;
                    String ref = cellEl.getAttribute("r");
                    int colIndex = ref != null && !ref.isEmpty()
                            ? columnIndexFromRef(ref)
                            : sequentialCol;
                    sequentialCol = colIndex + 1;
                    if (colIndex > MAX_XLSX_COLUMN) {
                        continue;
                    }
                    if (colIndex > maxCol) {
                        maxCol = colIndex;
                    }
                    String type = cellEl.getAttribute("t");
                    String value = extractXlsxCellValue(cellEl, type, sharedStrings);
                    colMap.put(colIndex, value);
                }
                if (maxCol >= 0) {
                    List<String> row = new ArrayList<>(maxCol + 1);
                    for (int c = 0; c <= maxCol; c++) {
                        String val = colMap.get(c);
                        row.add(val != null ? val : "");
                    }
                    rows.add(row);
                }
            }
        } catch (Exception e) {
            throw new IOException("Không đọc được bảng tính XLSX", e);
        }
        return rows;
    }

    private static String extractXlsxCellValue(
            Element cellEl,
            String type,
            List<String> sharedStrings
    ) {
        if ("inlineStr".equals(type)) {
            return collectTextTags(cellEl);
        }
        String rawV = null;
        NodeList children = cellEl.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            if ("v".equals(localName(child))) {
                rawV = child.getTextContent();
                break;
            }
        }
        if (rawV == null) {
            return "";
        }
        if ("s".equals(type)) {
            try {
                int idx = Integer.parseInt(rawV.trim());
                if (idx >= 0 && idx < sharedStrings.size()) {
                    return sharedStrings.get(idx);
                }
            } catch (NumberFormatException ignored) {
                return "";
            }
            return "";
        }
        return rawV;
    }

    private static int columnIndexFromRef(String ref) {
        Matcher m = CELL_REF_PATTERN.matcher(ref.trim());
        if (!m.matches()) {
            return 0;
        }
        String letters = m.group(1).toUpperCase(Locale.ROOT);
        if (letters.length() > 3) {
            return Integer.MAX_VALUE - 1;
        }
        int col = 0;
        for (int i = 0; i < letters.length(); i++) {
            col = col * 26 + (letters.charAt(i) - 'A' + 1);
        }
        return Math.max(0, col - 1);
    }

    private static List<List<String>> extractDocxTableRows(Document doc) {
        List<List<String>> rows = new ArrayList<>();
        NodeList nodes = doc.getElementsByTagName("*");
        for (int i = 0; i < nodes.getLength(); i++) {
            Node tr = nodes.item(i);
            if (!"tr".equals(localName(tr))) {
                continue;
            }
            List<String> rowCells = new ArrayList<>();
            NodeList trChildren = tr.getChildNodes();
            for (int j = 0; j < trChildren.getLength(); j++) {
                Node tc = trChildren.item(j);
                if ("tc".equals(localName(tc))) {
                    rowCells.add(collectTextTags(tc).trim());
                }
            }
            if (!rowCells.isEmpty()) {
                rows.add(rowCells);
            }
        }
        return rows;
    }

    private static String extractDocxParagraphText(Document doc) {
        StringBuilder sb = new StringBuilder();
        NodeList nodes = doc.getElementsByTagName("*");
        for (int i = 0; i < nodes.getLength(); i++) {
            Node node = nodes.item(i);
            if ("p".equals(localName(node))) {
                String line = collectTextTags(node).trim();
                if (!line.isEmpty()) {
                    if (sb.length() > 0) {
                        sb.append('\n');
                    }
                    sb.append(line);
                } else if (sb.length() > 0 && sb.charAt(sb.length() - 1) != '\n') {
                    sb.append('\n');
                }
            }
        }
        return sb.toString();
    }

    private static String collectTextTags(Node root) {
        StringBuilder sb = new StringBuilder();
        collectTextTagsRecursive(root, sb, 0);
        return sb.toString();
    }

    private static void collectTextTagsRecursive(Node node, StringBuilder sb, int depth) {
        if (depth > MAX_XML_DEPTH) {
            return;
        }
        String local = localName(node);
        if ("t".equals(local)) {
            String text = node.getTextContent();
            if (text != null) {
                sb.append(text);
            }
            return;
        }
        if ("br".equals(local) || "cr".equals(local)) {
            sb.append('\n');
            return;
        }
        if ("tab".equals(local)) {
            sb.append(' ');
            return;
        }
        NodeList children = node.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            collectTextTagsRecursive(children.item(i), sb, depth + 1);
        }
    }

    private static Document parseXml(byte[] xmlBytes) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        // Khong co DOCTYPE/thuc the ngoai: neu parser khong ho tro thi loi chu khong am tham bo qua
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature(javax.xml.XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        DocumentBuilder builder = factory.newDocumentBuilder();
        return builder.parse(new ByteArrayInputStream(xmlBytes));
    }

    private static String localName(Node node) {
        String local = node.getLocalName();
        if (local != null) {
            return local;
        }
        String name = node.getNodeName();
        int colon = name.indexOf(':');
        return colon >= 0 ? name.substring(colon + 1) : name;
    }

    /** Doc het mot muc zip, tru vao ngan sach giai nen chung cua ca tep. */
    private static byte[] readEntry(InputStream in, int[] budget) throws IOException {
        byte[] data = readBytesLimited(in, Math.min(MAX_XML_ENTRY_BYTES, budget[0]));
        budget[0] -= data.length;
        return data;
    }

    /** Bo qua mot muc zip nhung van tinh vao ngan sach giai nen. */
    private static void drainEntry(InputStream in, int[] budget) throws IOException {
        byte[] buffer = new byte[8192];
        int read;
        while ((read = in.read(buffer)) != -1) {
            budget[0] -= read;
            if (budget[0] < 0) {
                throw new IOException("Tệp nén giải nén ra quá lớn");
            }
        }
    }

    private static byte[] readBytesLimited(InputStream in, int maxBytes) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int read;
        while ((read = in.read(buffer)) != -1) {
            if (out.size() + read > maxBytes) {
                throw new IOException("Tệp vượt quá dung lượng cho phép");
            }
            out.write(buffer, 0, read);
        }
        return out.toByteArray();
    }

    private static String decodeUtf8(byte[] bytes) {
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static String stripBom(String s) {
        if (!s.isEmpty() && s.charAt(0) == '\uFEFF') {
            return s.substring(1);
        }
        return s;
    }

    private static String extractExtension(String fileName) {
        if (fileName == null) {
            return "";
        }
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot + 1).trim().toLowerCase(Locale.ROOT);
    }

    private static String safeTrim(String s) {
        return s == null ? "" : s.trim();
    }
}
