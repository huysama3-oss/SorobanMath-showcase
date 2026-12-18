package com.nguyenvanhuy.sorobanmath.practice;

import java.io.Serializable;

public class HistoryItem implements Serializable {
    public String questionStr;
    public String userAnswer;
    public long correctAnswer;
    public boolean isCorrect;
    public double timeTaken;
    // Hết giờ trước khi kịp trả lời: trang kết quả chỉ hiện đáp án đúng (userAnswer rỗng)
    public boolean timedOut;
    // Chỉ dùng cho tính chuỗi: đề dạng xếp dọc, mỗi số một dòng
    public String verticalQuestion;

    public HistoryItem(String questionStr, String userAnswer, long correctAnswer, boolean isCorrect, double timeTaken) {
        this.questionStr = questionStr;
        this.userAnswer = userAnswer;
        this.correctAnswer = correctAnswer;
        this.isCorrect = isCorrect;
        this.timeTaken = timeTaken;
    }
}
