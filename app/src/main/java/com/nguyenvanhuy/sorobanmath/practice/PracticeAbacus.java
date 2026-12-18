package com.nguyenvanhuy.sorobanmath.practice;

import com.nguyenvanhuy.sorobanmath.question.QuestionMaker;
import com.nguyenvanhuy.sorobanmath.question.QuestionSetup;

// Số cột của bàn tính màn luyện tập theo phép tính của từng câu.
// Cộng, trừ, tính chuỗi: 6 cột cho hạt to dễ gảy (Tùy chỉnh nhiều chữ số thì nới thêm, tối đa 9).
// Nhân, chia: 9 cột, số đề bên trái và kết quả bên phải (chia 5 chữ số ÷ 2 chữ số: 5 + 4 = 9 cột).
// 9 cột là nhiều nhất còn vừa điện thoại 360dp với cột rộng tối thiểu 40dp (AbacusView.getMaxColumns).
public final class PracticeAbacus {

    public static final int COLUMNS = 6;
    public static final int MAX_COLUMNS = 9;

    private PracticeAbacus() {
    }

    // Số cột cho câu thuộc phép op với cấp độ đang chọn
    static int columnsFor(int op, QuestionSetup setup) {
        if (op == QuestionMaker.OP_MUL || op == QuestionMaker.OP_DIV) return MAX_COLUMNS;
        if (setup.level() != QuestionMaker.LEVEL_CUSTOM) return COLUMNS;
        int[] d = QuestionMaker.digitsFor(op, setup.digit1(), setup.digit2());
        return Math.max(COLUMNS, Math.min(MAX_COLUMNS, neededColumns(op, d[0], d[1])));
    }

    // Số cột cần để đặt đề và kết quả (đã đưa về cặp chữ số hợp lệ của phép op)
    static int neededColumns(int op, int digit1, int digit2) {
        switch (op) {
            case QuestionMaker.OP_ADD:
                return Math.max(digit1, digit2) + 1;      // tổng có thể dài thêm 1 chữ số
            case QuestionMaker.OP_SUB:
                return digit1;                            // hiệu không dài hơn số bị trừ
            case QuestionMaker.OP_CHAIN:
                return digit1 + 1;                        // tối đa 10 số cùng digit1 chữ số
            // Gảy như phần Hướng dẫn. Nhân: số bị nhân không đổi nên chỉ gảy tích.
            // Chia: số bị chia bên trái, thương ở các cột bên phải, không chồng lên nhau
            case QuestionMaker.OP_MUL:
                return digit1 + digit2;                   // tích tối đa digit1 + digit2 chữ số
            case QuestionMaker.OP_DIV:
                return digit1 + digit1 - digit2 + 1;      // số bị chia + thương (tối đa digit1 − digit2 + 1 chữ số)
            default:
                return 0;
        }
    }

    // Tùy chỉnh: số chữ số đã chọn có đặt vừa bàn tính không. Tổng hợp (op = OP_ALL): mọi phép đang bật đều phải vừa
    static boolean fits(int op, int mixedOps, int digit1, int digit2) {
        if (op == QuestionMaker.OP_ALL) {
            for (int o : QuestionMaker.MIXABLE_OPS) {
                if ((mixedOps & QuestionMaker.bit(o)) != 0 && !fits(o, 0, digit1, digit2)) return false;
            }
            return true;
        }
        int[] d = QuestionMaker.digitsFor(op, digit1, digit2);
        return neededColumns(op, d[0], d[1]) <= MAX_COLUMNS;
    }
}
