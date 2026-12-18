package com.nguyenvanhuy.sorobanmath.question;

/**
 * Cài đặt để sinh câu hỏi (dùng chung cho Luyện tập và In phiếu).
 *
 * @param operator phép tính: QuestionMaker.OP_ALL (Tổng hợp), OP_ADD, OP_SUB, OP_MUL, OP_DIV, OP_CHAIN
 * @param level    1–4 (kỹ năng, số chữ số theo bảng của QuestionMaker) hoặc LEVEL_CUSTOM
 * @param digit1   Tùy chỉnh: số chữ số người dùng chọn (dùng chung mọi phép, QuestionMaker.digitsFor đưa về cặp hợp lệ)
 * @param digit2   như digit1, cho số thứ hai
 * @param skill    Tùy chỉnh: kỹ năng (level của bộ sinh, từ 1) hoặc QuestionMaker.SKILL_ALL. Tổng hợp luôn trộn mọi kỹ năng
 * @param mixedOps Tổng hợp: các phép được trộn, mỗi phép một bit (1 << OP_ADD ...), xem QuestionMaker.ALL_MIXED_OPS
 * @param chainLength Tùy chỉnh Tính chuỗi: số số hạng của một câu (QuestionMaker.MIN_CHAIN_LENGTH–MAX_CHAIN_LENGTH);
 *                    level 1–4 luôn dùng QuestionMaker.CHAIN_LENGTH
 */
public record QuestionSetup(int operator, int level, int digit1, int digit2, int skill, int mixedOps, int chainLength) {

    /** Tính chuỗi dài mặc định (CHAIN_LENGTH số). */
    public QuestionSetup(int operator, int level, int digit1, int digit2, int skill, int mixedOps) {
        this(operator, level, digit1, digit2, skill, mixedOps, QuestionMaker.CHAIN_LENGTH);
    }

    /** Cài đặt level 1–4 (không cần số chữ số, kỹ năng), Tổng hợp đủ 4 phép. */
    public static QuestionSetup ofLevel(int operator, int level) {
        return new QuestionSetup(operator, level, 1, 1, QuestionMaker.SKILL_ALL, QuestionMaker.ALL_MIXED_OPS);
    }
}
