package com.doan.studyy.features.test.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.body.BulkQuestionsBody;
import com.doan.studyy.features.test.data.model.TestEnterManual;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.text.PDFTextStripper;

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
 * Bộ phân tích tệp nhập câu hỏi trắc nghiệm (.csv, .txt, .xlsx, .docx, .pdf)
 * sử dụng thư viện chuẩn Java/Android và PDFBox đã cấu hình trong dự án.
 */
public final class TestQuestionImportParser {

    // ==================== KHỞI TẠO BIẾN CLASS ====================

    public static final int MAX_FILE_BYTES = 10 * 1024 * 1024;
    private static final int MAX_XML_ENTRY_BYTES = 8 * 1024 * 1024;

    private static final Pattern QUESTION_PREFIX_PATTERN =
            Pattern.compile("^(?:(?:câu|cau|question|q)\\s*\\d+\\s*[:.)\\-]?|\\d+\\s*[.)\\-])\\s*(.+)$",
                    Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern OPTION_LINE_PATTERN =
            Pattern.compile("^([*✓✔]?\\s*)?([A-Da-d])\\s*[.):\\-]\\s*(.+)$");
    private static final Pattern ANSWER_LINE_PATTERN =
            Pattern.compile("^(?:đáp án(?:\\s*đúng)?|dap an(?:\\s*dung)?|answer|key|correct)\\s*[:.\\-]?\\s*(.+)$",
                    Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern CELL_REF_PATTERN = Pattern.compile("^([A-Za-z]+)(\\d+)$");

    private TestQuestionImportParser() {
    }

    public static final class ParseResult {
        @NonNull
        private final List<TestEnterManual> questions;
        private final int skippedRows;
        @NonNull
        private final String format;

        public ParseResult(
                @NonNull List<TestEnterManual> questions,
                int skippedRows,
                @NonNull String format
        ) {
            this.questions = Collections.unmodifiableList(new ArrayList<>(questions));
            this.skippedRows = Math.max(0, skippedRows);
            this.format = format;
        }

        @NonNull
        public List<TestEnterManual> getQuestions() {
            return questions;
        }

        public int getSkippedRows() {
            return skippedRows;
        }

        @NonNull
        public String getFormat() {
            return format;
        }

        public boolean isEmpty() {
            return questions.isEmpty();
        }
    }

    // ==================== PHÂN TÍCH TỆP ĐẦU VÀO ====================

    @NonNull
    public static ParseResult parse(@NonNull InputStream inputStream, @Nullable String fileName)
            throws IOException {
        byte[] bytes = readBytesLimited(inputStream, MAX_FILE_BYTES);
        return parse(bytes, fileName);
    }

    @NonNull
    public static ParseResult parse(@NonNull byte[] bytes, @Nullable String fileName)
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

    @NonNull
    public static ParseResult parseCsvText(@Nullable String rawText) {
        if (rawText == null || rawText.trim().isEmpty()) {
            return new ParseResult(Collections.emptyList(), 0, "CSV");
        }
        String text = stripBom(rawText);
        char delimiter = detectDelimiter(text);
        List<List<String>> rows = parseDelimitedRows(text, delimiter);
        return mapTabularRows(rows, "CSV");
    }

    @NonNull
    public static ParseResult parsePlainText(@Nullable String rawText) {
        return parsePlainText(rawText, "TEXT");
    }

    @NonNull
    private static ParseResult parsePlainText(@Nullable String rawText, @NonNull String format) {
        if (rawText == null || rawText.trim().isEmpty()) {
            return new ParseResult(Collections.emptyList(), 0, format);
        }
        String text = stripBom(rawText).replace("\r\n", "\n").replace('\r', '\n');
        String[] lines = text.split("\n");

        List<TestEnterManual> parsed = new ArrayList<>();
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
                currentAnswer = normalizeAnswerToken(answerMatcher.group(1), currentOptions);
                lastOptionIndex = -1;
                continue;
            }

            Matcher optionMatcher = OPTION_LINE_PATTERN.matcher(line);
            if (optionMatcher.matches()) {
                String marker = optionMatcher.group(1);
                String letter = optionMatcher.group(2).toUpperCase(Locale.ROOT);
                String optText = optionMatcher.group(3).trim();
                int idx = letter.charAt(0) - 'A';
                if (idx >= 0 && idx < 4) {
                    if (optText.endsWith("(đúng)") || optText.endsWith("(Đúng)") || optText.endsWith("*")) {
                        currentAnswer = letter;
                        optText = optText.replaceAll("(?i)\\(đúng\\)$|\\*$", "").trim();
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
                currentOptions[lastOptionIndex] = (currentOptions[lastOptionIndex] + " " + line).trim();
            } else if (!hasAnyOption(currentOptions)) {
                currentQuestion = (currentQuestion + " " + line).trim();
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

    @NonNull
    private static ParseResult parseXlsx(@NonNull byte[] bytes) throws IOException {
        List<String> sharedStrings = new ArrayList<>();
        byte[] sheetBytes = null;

        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    continue;
                }
                String name = entry.getName();
                if ("xl/sharedStrings.xml".equalsIgnoreCase(name)) {
                    byte[] xml = readBytesLimited(zis, MAX_XML_ENTRY_BYTES);
                    sharedStrings = parseSharedStrings(xml);
                } else if (sheetBytes == null
                        && name.toLowerCase(Locale.ROOT).startsWith("xl/worksheets/sheet")
                        && name.toLowerCase(Locale.ROOT).endsWith(".xml")) {
                    sheetBytes = readBytesLimited(zis, MAX_XML_ENTRY_BYTES);
                } else if ("xl/worksheets/sheet1.xml".equalsIgnoreCase(name)) {
                    sheetBytes = readBytesLimited(zis, MAX_XML_ENTRY_BYTES);
                }
            }
        }

        if (sheetBytes == null) {
            return new ParseResult(Collections.emptyList(), 0, "XLSX");
        }
        List<List<String>> rows = parseXlsxSheet(sheetBytes, sharedStrings);
        return mapTabularRows(rows, "XLSX");
    }

    @NonNull
    private static ParseResult parseDocx(@NonNull byte[] bytes) throws IOException {
        byte[] docXml = null;
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (!entry.isDirectory() && "word/document.xml".equalsIgnoreCase(entry.getName())) {
                    docXml = readBytesLimited(zis, MAX_XML_ENTRY_BYTES);
                    break;
                }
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

    @NonNull
    private static ParseResult parsePdf(@NonNull byte[] bytes) throws IOException {
        try (PDDocument document = PDDocument.load(new ByteArrayInputStream(bytes))) {
            PDFTextStripper stripper = new PDFTextStripper();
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
        } catch (Throwable t) {
            throw new IOException("Không đọc được nội dung tệp PDF", t);
        }
    }

    // ==================== CHUYỂN ĐỔI SANG MODEL & BODY ====================

    @NonNull
    public static BulkQuestionsBody toBulkQuestionsBody(@NonNull List<TestEnterManual> items) {
        BulkQuestionsBody body = new BulkQuestionsBody();
        for (TestEnterManual item : items) {
            if (item == null) {
                continue;
            }
            String title = safeTrim(item.getQuestionTitle());
            if (title.isEmpty()) {
                continue;
            }
            List<String> options = new ArrayList<>(4);
            String optA = safeTrim(item.getChoiceA());
            String optB = safeTrim(item.getChoiceB());
            String optC = safeTrim(item.getChoiceC());
            String optD = safeTrim(item.getChoiceD());

            if (!optA.isEmpty()) options.add(optA);
            if (!optB.isEmpty()) options.add(optB);
            if (!optC.isEmpty()) options.add(optC);
            if (!optD.isEmpty()) options.add(optD);

            int correctIndex = letterToIndex(item.getCorrectAnswer());
            if (options.size() >= 2 && correctIndex >= 0 && correctIndex < options.size()) {
                body.add(title, options, correctIndex);
            }
        }
        return body;
    }

    @NonNull
    public static String formatPreview(@NonNull List<TestEnterManual> questions) {
        if (questions.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        int limit = Math.min(questions.size(), 20);
        for (int i = 0; i < limit; i++) {
            TestEnterManual q = questions.get(i);
            if (i > 0) {
                sb.append("\n\n");
            }
            sb.append("Câu ").append(i + 1).append(": ").append(safeTrim(q.getQuestionTitle()));
            if (!safeTrim(q.getChoiceA()).isEmpty()) sb.append("\nA. ").append(safeTrim(q.getChoiceA()));
            if (!safeTrim(q.getChoiceB()).isEmpty()) sb.append("\nB. ").append(safeTrim(q.getChoiceB()));
            if (!safeTrim(q.getChoiceC()).isEmpty()) sb.append("\nC. ").append(safeTrim(q.getChoiceC()));
            if (!safeTrim(q.getChoiceD()).isEmpty()) sb.append("\nD. ").append(safeTrim(q.getChoiceD()));
            if (!safeTrim(q.getCorrectAnswer()).isEmpty()) {
                sb.append("\nĐáp án đúng: ").append(safeTrim(q.getCorrectAnswer()));
            }
        }
        if (questions.size() > limit) {
            sb.append("\n\n... và ").append(questions.size() - limit).append(" câu hỏi khác");
        }
        return sb.toString();
    }

    // ==================== BỘ PHÂN TÍCH BẢNG & XML NỘI BỘ ====================

    @NonNull
    private static ParseResult mapTabularRows(@NonNull List<List<String>> rows, @NonNull String format) {
        List<TestEnterManual> result = new ArrayList<>();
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
            @Nullable String question,
            @NonNull String[] opts,
            @Nullable String answer,
            @NonNull List<TestEnterManual> target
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

        TestEnterManual item = new TestEnterManual();
        item.setQuestionTitle(q);
        item.setChoiceA(optA);
        item.setChoiceB(optB);
        item.setChoiceC(optC);
        item.setChoiceD(optD);
        item.setCorrectAnswer(ans);
        target.add(item);
        return true;
    }

    @NonNull
    private static String normalizeAnswerToken(@Nullable String raw, @NonNull String[] opts) {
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

    private static boolean isHeaderRow(@NonNull List<String> cols) {
        String c0 = cols.isEmpty() ? "" : safeTrim(cols.get(0)).toLowerCase(Locale.ROOT);
        String cLast = cols.isEmpty() ? "" : safeTrim(cols.get(cols.size() - 1)).toLowerCase(Locale.ROOT);
        if (c0.contains("câu hỏi") || c0.contains("cau hoi") || c0.contains("question")
                || c0.equals("stt") || c0.contains("nội dung") || c0.contains("noi dung")) {
            return true;
        }
        return cLast.contains("đáp án") || cLast.contains("dap an")
                || cLast.equals("answer") || cLast.equals("correct") || cLast.equals("key");
    }

    private static boolean isRowCompletelyEmpty(@NonNull List<String> cols) {
        for (String col : cols) {
            if (col != null && !col.trim().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static boolean hasAnyOption(@NonNull String[] opts) {
        for (String opt : opts) {
            if (opt != null && !opt.trim().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public static int letterToIndex(@Nullable String letter) {
        String s = safeTrim(letter).toUpperCase(Locale.ROOT);
        if ("A".equals(s)) return 0;
        if ("B".equals(s)) return 1;
        if ("C".equals(s)) return 2;
        if ("D".equals(s)) return 3;
        return -1;
    }

    private static char detectDelimiter(@NonNull String text) {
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

    private static int countOutsideQuotes(@NonNull String line, char target) {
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

    @NonNull
    private static List<List<String>> parseDelimitedRows(@NonNull String text, char delimiter) {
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

    @NonNull
    private static List<String> parseSharedStrings(@NonNull byte[] xmlBytes) {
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

    @NonNull
    private static List<List<String>> parseXlsxSheet(
            @NonNull byte[] sheetBytes,
            @NonNull List<String> sharedStrings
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

    @NonNull
    private static String extractXlsxCellValue(
            @NonNull Element cellEl,
            @Nullable String type,
            @NonNull List<String> sharedStrings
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

    private static int columnIndexFromRef(@NonNull String ref) {
        Matcher m = CELL_REF_PATTERN.matcher(ref.trim());
        if (!m.matches()) {
            return 0;
        }
        String letters = m.group(1).toUpperCase(Locale.ROOT);
        int col = 0;
        for (int i = 0; i < letters.length(); i++) {
            col = col * 26 + (letters.charAt(i) - 'A' + 1);
        }
        return Math.max(0, col - 1);
    }

    @NonNull
    private static List<List<String>> extractDocxTableRows(@NonNull Document doc) {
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

    @NonNull
    private static String extractDocxParagraphText(@NonNull Document doc) {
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

    @NonNull
    private static String collectTextTags(@NonNull Node root) {
        StringBuilder sb = new StringBuilder();
        collectTextTagsRecursive(root, sb);
        return sb.toString();
    }

    private static void collectTextTagsRecursive(@NonNull Node node, @NonNull StringBuilder sb) {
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
            collectTextTagsRecursive(children.item(i), sb);
        }
    }

    @NonNull
    private static Document parseXml(@NonNull byte[] xmlBytes) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        try {
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        } catch (Throwable ignored) {
        }
        DocumentBuilder builder = factory.newDocumentBuilder();
        return builder.parse(new ByteArrayInputStream(xmlBytes));
    }

    @NonNull
    private static String localName(@NonNull Node node) {
        String local = node.getLocalName();
        if (local != null) {
            return local;
        }
        String name = node.getNodeName();
        int colon = name.indexOf(':');
        return colon >= 0 ? name.substring(colon + 1) : name;
    }

    @NonNull
    private static byte[] readBytesLimited(@NonNull InputStream in, int maxBytes) throws IOException {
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

    @NonNull
    private static String decodeUtf8(@NonNull byte[] bytes) {
        return new String(bytes, StandardCharsets.UTF_8);
    }

    @NonNull
    private static String stripBom(@NonNull String s) {
        if (!s.isEmpty() && s.charAt(0) == '\uFEFF') {
            return s.substring(1);
        }
        return s;
    }

    @NonNull
    private static String extractExtension(@Nullable String fileName) {
        if (fileName == null) {
            return "";
        }
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot + 1).trim().toLowerCase(Locale.ROOT);
    }

    @NonNull
    private static String safeTrim(@Nullable String s) {
        return s == null ? "" : s.trim();
    }
}
