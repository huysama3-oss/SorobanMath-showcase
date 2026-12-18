package com.nguyenvanhuy.sorobanmath.question;

import com.nguyenvanhuy.sorobanmath.sinhde.BuocGay;
import com.nguyenvanhuy.sorobanmath.sinhde.Operation;

import java.util.List;

/**
 * Một câu hỏi đã sinh, kèm các dạng hiển thị app cần. Dấu nhân, chia viết " x ", " : " để
 * AppFormat.question đổi sang ký hiệu người dùng chọn; số trừ trong Tính chuỗi xếp dọc viết "−".
 */
public final class Question {

    private final int operator;
    private final int level;
    private final Operation.CauHoi cauHoi;

    Question(int operator, int level, Operation.CauHoi cauHoi) {
        this.operator = operator;
        this.level = level;
        this.cauHoi = cauHoi;
    }

    /** Số dư (chỉ phép chia có dư, ví dụ phiếu in); 0 với mọi câu khác. */
    public long remainder() {
        return cauHoi.soDu();
    }

    /**
     * Level của câu này: 1–4 (level đang chọn)
     * hoặc QuestionMaker.LEVEL_CUSTOM.
     */
    public int level() {
        return level;
    }

    /**
     * Thời gian mục tiêu của câu (mili giây), theo khối lượng thao tác: 2 giây đọc đề, cộng thêm
     * 1,5 giây mỗi bước gảy chính (cộng, trừ, chuỗi), 2,5 giây mỗi tích riêng (nhân),
     * 4 giây mỗi chữ số của thương (chia). Dùng để đánh giá tốc độ (LevelProgress).
     */
    public long targetTimeMs() {
        long ms = READ_MS;
        switch (operator) {
            case QuestionMaker.OP_MUL:
                return ms + MUL_STEP_MS * cauHoi.buocTinh().size();
            case QuestionMaker.OP_DIV:
                return ms + DIV_STEP_MS * cauHoi.buocTinh().size();
            default:
                for (BuocGay b : cauHoi.loiGiai()) if (!b.laNhoMuon()) ms += BEAD_STEP_MS;
                return ms;
        }
    }

    private static final long READ_MS = 2000;
    private static final long BEAD_STEP_MS = 1500;
    private static final long MUL_STEP_MS = 2500;
    private static final long DIV_STEP_MS = 4000;

    /** Phép tính của câu này (với Tổng hợp là phép đã được chọn ngẫu nhiên). */
    public int operator() {
        return operator;
    }

    /** Câu hỏi gốc của bộ sinh đề, có lời giải từng bước (StepTracker dùng để chẩn đoán bước sai, cập nhật hồ sơ điểm yếu). */
    public Operation.CauHoi cauHoi() {
        return cauHoi;
    }

    public long answer() {
        return cauHoi.dapAn();
    }

    public boolean isChain() {
        return operator == QuestionMaker.OP_CHAIN;
    }

    /**
     * Câu hỏi để hiện khi chơi, xếp dọc mỗi số một dòng (căn phải như tính trên giấy).
     * Tính chuỗi: số trừ có dấu "−" phía trước, số cộng không dấu.
     * Phép khác: từ số thứ hai luôn có dấu phía trước ("+", "−", "x", ":") để không nhầm phép,
     * ví dụ "12\n+34", "17\n−5".
     * Nhân, chia giữ đặt ngang một dòng: "42 x 3", "1160 : 29" (AppFormat.question đổi dấu đã chọn).
     */
    public String text() {
        if (operator == QuestionMaker.OP_MUL || operator == QuestionMaker.OP_DIV) {
            String inline = inlineText();
            return inline.substring(0, inline.length() - " =".length());
        }
        StringBuilder sb = new StringBuilder();
        List<Long> so = cauHoi.soHang();
        String[] signs = signs();
        for (int i = 0; i < so.size(); i++) {
            if (i > 0) {
                sb.append('\n');
                if (so.get(i) < 0) sb.append('−');
                else if (!isChain()) sb.append(signs[i]);
            }
            sb.append(Math.abs(so.get(i)));
        }
        return sb.toString();
    }

    /** Dạng một dòng không có dấu hỏi, để ghi lịch sử: "12 + 34 =", "35 + 12 - 7 =". */
    public String inlineText() {
        String[] numbers = numbers();
        String[] signs = signs();
        StringBuilder sb = new StringBuilder(numbers[0]);
        for (int i = 1; i < numbers.length; i++) sb.append(' ').append(signs[i]).append(' ').append(numbers[i]);
        return sb.append(" =").toString();
    }

    /** Các số trong câu theo thứ tự (không dấu), ví dụ ["35", "12", "7"]. */
    public String[] numbers() {
        List<Long> so = cauHoi.soHang();
        String[] out = new String[so.size()];
        for (int i = 0; i < out.length; i++) out[i] = Long.toString(Math.abs(so.get(i)));
        return out;
    }

    /** Dấu đứng trước mỗi số ("" với số đầu): "+", "-", "x", ":". */
    public String[] signs() {
        List<Long> so = cauHoi.soHang();
        String[] out = new String[so.size()];
        out[0] = "";
        for (int i = 1; i < out.length; i++) {
            switch (operator) {
                case QuestionMaker.OP_MUL: out[i] = "x"; break;
                case QuestionMaker.OP_DIV: out[i] = ":"; break;
                default: out[i] = so.get(i) < 0 ? "-" : "+"; break;
            }
        }
        return out;
    }
}
