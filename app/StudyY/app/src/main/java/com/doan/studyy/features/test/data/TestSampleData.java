package com.doan.studyy.features.test.data;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Dữ liệu mẫu tĩnh cho module Luyện đề. Chưa có API, nên mọi màn đọc từ đây.
 */
public final class TestSampleData {

    public static final class Question {
        public final String text;
        public final String[] options;
        public final int correct;

        Question(String text, int correct, String... options) {
            this.text = text;
            this.correct = correct;
            this.options = options;
        }
    }

    public static final class Exam {
        public final int id;
        public final String title;
        public final String subject;
        public final int questionCount;
        public final int minutes;
        /** Điểm (%) của lần làm gần nhất; -1 nếu chưa làm. */
        public int score;

        Exam(int id, String title, String subject, int questionCount, int minutes, int score) {
            this.id = id;
            this.title = title;
            this.subject = subject;
            this.questionCount = questionCount;
            this.minutes = minutes;
            this.score = score;
        }
    }

    private static final List<Question> BANK = Collections.unmodifiableList(Arrays.asList(
            new Question("Câu lệnh SQL nào dùng để lấy dữ liệu từ bảng?", 0,
                    "SELECT", "INSERT", "UPDATE", "DELETE"),
            new Question("Khóa chính (PRIMARY KEY) có đặc điểm nào?", 0,
                    "Duy nhất và không NULL", "Có thể trùng nhau", "Luôn là chuỗi", "Chỉ dùng cho khóa ngoại"),
            new Question("Giao thức nào truyền trang web có mã hóa?", 1,
                    "HTTP", "HTTPS", "FTP", "SMTP"),
            new Question("Địa chỉ IPv4 gồm bao nhiêu bit?", 1,
                    "16", "32", "64", "128"),
            new Question("Mệnh đề nào lọc kết quả sau khi GROUP BY?", 2,
                    "WHERE", "ORDER BY", "HAVING", "LIMIT"),
            new Question("Giao thức VoIP thường dùng để thiết lập cuộc gọi là?", 1,
                    "HTTP", "SIP", "DNS", "ARP"),
            new Question("Trong Java, từ khóa nào khai báo hằng số?", 1,
                    "static", "final", "volatile", "abstract"),
            new Question("Tầng nào của mô hình OSI xử lý định tuyến?", 2,
                    "Vật lý", "Liên kết dữ liệu", "Mạng", "Giao vận"),
            new Question("JOIN nào chỉ trả về dòng khớp ở cả hai bảng?", 2,
                    "LEFT JOIN", "RIGHT JOIN", "INNER JOIN", "FULL JOIN"),
            new Question("Cổng mặc định của HTTPS là?", 2,
                    "21", "80", "443", "3306")
    ));

    private static final List<Exam> EXAMS = Collections.unmodifiableList(Arrays.asList(
            new Exam(0, "Cơ sở dữ liệu SQL", "NT118", 10, 15, -1),
            new Exam(1, "Mạng máy tính cơ bản", "NT106", 8, 12, -1),
            new Exam(2, "Lập trình Java", "IT003", 6, 10, -1),
            new Exam(3, "Kiểm tra giữa kỳ", "NT118", 10, 20, -1),
            new Exam(4, "Đề ôn tập của tôi", "Tự tạo", 5, 8, -1),
            new Exam(5, "Bộ câu hỏi SQL nâng cao", "Tự tạo", 7, 10, -1),
            new Exam(6, "Cấu trúc dữ liệu", "IT004", 10, 15, 90),
            new Exam(7, "An toàn thông tin", "NT204", 8, 12, 75)
    ));

    private static int selected;

    private TestSampleData() {
    }

    /** Đề người dùng vừa chọn ở danh sách; màn chi tiết đọc lại giá trị này. */
    public static void select(int examId) {
        selected = examId;
    }

    @NonNull
    public static Exam selected() {
        return byId(selected);
    }

    @NonNull
    public static List<Exam> explore() {
        return EXAMS.subList(0, 4);
    }

    @NonNull
    public static List<Exam> mine() {
        return EXAMS.subList(4, 6);
    }

    @NonNull
    public static List<Exam> completed() {
        List<Exam> out = new ArrayList<>();
        for (Exam e : EXAMS) {
            if (e.score >= 0) {
                out.add(e);
            }
        }
        return out;
    }

    /** Lưu điểm lần làm gần nhất để đề xuất hiện ở tab "Đã làm". */
    public static void recordScore(int examId, int percent) {
        byId(examId).score = percent;
    }

    @NonNull
    public static Exam byId(int id) {
        for (Exam e : EXAMS) {
            if (e.id == id) {
                return e;
            }
        }
        return EXAMS.get(0);
    }

    @NonNull
    public static List<Question> questionsFor(@NonNull Exam exam) {
        int n = Math.min(exam.questionCount, BANK.size());
        return new ArrayList<>(BANK.subList(0, n));
    }
}
