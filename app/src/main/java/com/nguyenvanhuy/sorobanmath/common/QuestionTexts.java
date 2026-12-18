package com.nguyenvanhuy.sorobanmath.common;

import android.content.res.Resources;

import com.nguyenvanhuy.sorobanmath.R;
import com.nguyenvanhuy.sorobanmath.question.QuestionMaker;
import com.nguyenvanhuy.sorobanmath.sinhde.Bay;
import com.nguyenvanhuy.sorobanmath.sinhde.DiemLuyen;
import com.nguyenvanhuy.sorobanmath.sinhde.HoSoHocSinh;

// Chữ hiển thị cho cài đặt sinh câu hỏi (QuestionMaker), dùng chung cho màn chọn cấp độ, biểu đồ,
// kết quả và phiếu in: tên phép (kèm các phép của Tổng hợp), tên kỹ năng, mô tả level 1–4.
public final class QuestionTexts {

    private static final String[] OP_SIGNS = {"", "+", "−", "×", "÷"};
    private static final int[] MUL_LEVEL_DESC = {R.string.skill_mul_1, R.string.skill_mul_2, R.string.level_mul_3, R.string.skill_mul_3};
    private static final int[] DIV_LEVEL_DESC = {R.string.skill_div_1, R.string.skill_div_2, R.string.level_div_3, R.string.level_div_4};

    private QuestionTexts() {
    }

    // Tên phép toán; Tổng hợp không đủ 4 phép thì kèm các phép đã bật: "Tổng hợp (+ −)"
    public static String operatorText(Resources res, int op, int mixedOps) {
        String name = res.getStringArray(R.array.operator_names)[op];
        if (op != QuestionMaker.OP_ALL || mixedOps == QuestionMaker.ALL_MIXED_OPS) return name;
        StringBuilder signs = new StringBuilder();
        for (int o : QuestionMaker.MIXABLE_OPS) {
            if ((mixedOps & QuestionMaker.bit(o)) == 0) continue;
            if (signs.length() > 0) signs.append(' ');
            signs.append(OP_SIGNS[o]);
        }
        return name + " (" + signs + ")";
    }

    // Tên kỹ năng (level của bộ sinh đề, từ 1) của phép op: "Bạn nhỏ", "Có tích riêng 06"…
    public static String skillName(Resources res, int op, int skill) {
        if (skill == QuestionMaker.SKILL_ALL) return res.getString(R.string.skill_all);
        int array = op == QuestionMaker.OP_MUL ? R.array.skill_names_mul
                : op == QuestionMaker.OP_DIV ? R.array.skill_names_div
                : R.array.skill_names_abacus;
        return res.getStringArray(array)[skill - 1];
    }

    // Tên một điểm luyện của hồ sơ học sinh: "Bạn lớn +7", "Sửa thương: bớt"
    public static String pointName(Resources res, DiemLuyen point) {
        if (point instanceof HoSoHocSinh.Ban) {
            HoSoHocSinh.Ban ban = (HoSoHocSinh.Ban) point;
            return res.getStringArray(R.array.skill_names_abacus)[ban.kyNang().ordinal()]
                    + " " + (ban.laTru() ? "−" : "+") + ban.chuSo();
        }
        if (point instanceof Bay) {
            String[] names = res.getStringArray(R.array.trap_names);
            int i = ((Bay) point).ordinal();
            return i < names.length ? names[i] : point.ten();
        }
        return point.ten();
    }

    // Mô tả level 1–4 của phép op: "Bạn nhỏ", "Có tích riêng 06", "Phải sửa thương" (số chữ số đổi theo
    // giai đoạn, xem LevelStages, nên chỉ ghi kỹ năng); null với Tổng hợp (mỗi câu một phép) và Tùy chỉnh
    public static String levelDescription(Resources res, int op, int level) {
        if (op == QuestionMaker.OP_ALL || level < 1 || level > 4) return null;
        switch (op) {
            case QuestionMaker.OP_MUL:
                return res.getString(MUL_LEVEL_DESC[level - 1]);
            case QuestionMaker.OP_DIV:
                return res.getString(DIV_LEVEL_DESC[level - 1]);
            default:
                return skillName(res, op, level);
        }
    }
}
