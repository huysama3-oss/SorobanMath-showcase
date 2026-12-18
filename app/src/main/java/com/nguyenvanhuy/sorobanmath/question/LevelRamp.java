package com.nguyenvanhuy.sorobanmath.question;

// Tiến độ trong ván (0 = câu đầu, 1 = câu khó nhất), dùng cho Tùy chỉnh "Tất cả kỹ năng" khó dần
// (QuestionMaker). Level 1–4 không dùng tiến độ mà chia giai đoạn theo số câu đúng (LevelStages).
public final class LevelRamp {

    // Chế độ không giới hạn số câu (Thời gian, Chuỗi): tới câu này thì đạt mức khó nhất
    public static final int OPEN_ENDED_QUESTIONS = 20;

    private LevelRamp() {
    }

    // Tiến độ của câu thứ index (tính từ 0) trong total câu: 0 = câu đầu, 1 = câu cuối
    public static double progress(int index, int total) {
        if (total <= 1) return 1;
        return Math.min(1, index / (double) (total - 1));
    }
}
