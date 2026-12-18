package com.nguyenvanhuy.sorobanmath.games.flash;

import com.nguyenvanhuy.sorobanmath.sinhde.CheDo;
import com.nguyenvanhuy.sorobanmath.sinhde.Chuoi;
import com.nguyenvanhuy.sorobanmath.sinhde.KyNang;
import com.nguyenvanhuy.sorobanmath.sinhde.Operation;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// Ra câu Flash Anzan: dãy số để chớp lần lượt (âm = trừ) và đáp án. Dãy số lấy từ bộ sinh chuỗi theo kỹ năng
// (sinhde/Chuoi), nên tổng tạm không bao giờ âm và mỗi bậc chỉ dùng kỹ năng của bậc đó (FlashLevels.Kind).
// Thêm một lọc riêng cho kiểu chớp số: không để hai số liền nhau giống hệt (trông như màn hình đứng, không biết đã
// sang số mới chưa), cũng không để +X rồi −X ngay sau (hai nhịp chẳng luyện được gì).
// Java thuần (test JUnit ở app/src/test)
public final class FlashMaker {

    public static final int QUESTIONS = 10;
    public static final int PASS = 7;       // đúng từ chừng này câu là đỗ bậc (≥ 70 điểm như kiểm định Nhật)
    public static final int NEAR_PASS = 5;  // 5–6 câu: gần đạt

    // Giới hạn của chế độ Tự chọn
    public static final int MIN_DIGITS = 1, MAX_DIGITS = 4;
    public static final int MIN_TERMS = 2, MAX_TERMS = 30;
    public static final int MAX_CYCLE_MS = 3000;

    // Số lần tạo lại cả dãy để tránh số lặp; hết lượt thì nhận dãy cuối (hiếm, và vẫn đúng kỹ năng)
    private static final int TRIES = 300;

    public record Question(List<Long> numbers, long answer) {
        public Question {
            numbers = List.copyOf(numbers);
        }
    }

    private FlashMaker() {
    }

    public static Question forLevel(FlashLevels.Level level, Random random) {
        return switch (level.kind()) {
            case ADD_DIRECT -> make(KyNang.TRUC_TIEP, 1, level.terms(), false, CheDo.THUAN, random, 1);
            case ADD_SMALL -> make(KyNang.BAN_NHO, 1, level.terms(), false, CheDo.THUAN, random, 1);
            case MIX_SMALL -> make(KyNang.BAN_NHO, level.digits(), level.terms(), true, CheDo.THUAN, random, 1);
            case TENS -> make(KyNang.BAN_NHO, 1, level.terms(), true, CheDo.THUAN, random, 10);
            case CARRY -> make(carrySkill(random), level.digits(), level.terms(), false, CheDo.TICH_LUY, random, 1);
        };
    }

    // Tự chọn: luôn có nhớ (người lớn đã quen bàn tính), có trộn phép trừ hay không tuỳ chọn
    public static Question custom(int digits, int terms, boolean subtract, Random random) {
        return make(carrySkill(random), clamp(digits, MIN_DIGITS, MAX_DIGITS), clamp(terms, MIN_TERMS, MAX_TERMS),
                subtract, CheDo.TICH_LUY, random, 1);
    }

    // Câu nào cũng có ít nhất một bước bạn lớn hoặc kết hợp
    private static KyNang carrySkill(Random random) {
        return random.nextBoolean() ? KyNang.BAN_LON : KyNang.KET_HOP;
    }

    private static Question make(KyNang skill, int digits, int terms, boolean subtract, CheDo mode, Random random,
                                 long scale) {
        Chuoi chain = new Chuoi(terms, subtract, random, mode);
        Operation.CauHoi q = null;
        for (int i = 0; i < TRIES; i++) {
            q = chain.generateQuestion(skill.level(), digits, digits);
            if (!hasRepeat(q.soHang())) break;
        }
        List<Long> numbers = new ArrayList<>(q.soHang().size());
        for (long n : q.soHang()) numbers.add(n * scale);
        return new Question(numbers, q.dapAn() * scale);
    }

    // Hai số liền nhau giống hệt, hoặc +X rồi −X
    static boolean hasRepeat(List<Long> numbers) {
        for (int i = 1; i < numbers.size(); i++) {
            long a = numbers.get(i - 1), b = numbers.get(i);
            if (a == b || a == -b) return true;
        }
        return false;
    }

    // Tự chọn: tổng thời gian kẹp sao cho mỗi số từ MIN_CYCLE_MS đến MAX_CYCLE_MS
    public static int clampTotalMs(int totalMs, int terms) {
        return clamp(totalMs, terms * FlashLevels.MIN_CYCLE_MS, terms * MAX_CYCLE_MS);
    }

    // Kết quả ván theo thang kiểm định: 2 = đỗ, 1 = gần đạt, 0 = cần luyện thêm
    public static int verdict(int correct) {
        return correct >= PASS ? 2 : correct >= NEAR_PASS ? 1 : 0;
    }

    // Thời gian tắt số giữa hai lần chớp (để mắt tách được hai số, kể cả khi giống nhau): ~20% chu kỳ, 60–200 ms
    public static int blankMs(int cycleMs) {
        return clamp(cycleMs / 5, 60, 200);
    }

    static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
