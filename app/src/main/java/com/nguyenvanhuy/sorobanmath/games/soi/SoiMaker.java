package com.nguyenvanhuy.sorobanmath.games.soi;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

// Ra câu cho mini game Soi Bàn Tính (Java thuần, test ở app/src/test): số theo số cột của ván, 3 đáp án nhiễu
// bắt chước lỗi đọc hạt thật của người mới, mỗi đáp án nhiễu ghi lại kiểu lỗi để giải thích khi chọn sai và
// đếm "Cần soi kỹ" ở màn kết quả. Cả 4 lựa chọn luôn cùng số chữ số (bàn tính cùng số cột, không đoán bằng mắt được).
final class SoiMaker {

    static final int KIND_READ = 0; // nhìn bàn tính → chọn số
    static final int KIND_FIND = 1; // nhìn số → chọn bàn tính

    // Kiểu lỗi mà một đáp án nhiễu bắt chước
    static final int MISTAKE_COUNT = 0; // đếm số hạt thay vì tính giá trị (hạt trên tính là 1): 37 → 33
    static final int MISTAKE_UPPER = 1; // quên hoặc thừa hạt trên ở một cột (±5): 37 → 32
    static final int MISTAKE_IDLE = 2;  // đọc các hạt nằm xa thanh ngang (mỗi cột thành 9 − số): 37 → 62
    static final int MISTAKE_ONE = 3;   // lệch 1 hạt dưới ở một cột: 37 → 38
    static final int MISTAKE_OTHER = 4; // số gần đó, không theo lỗi nào (khi các lỗi trên không đủ 3 đáp án)
    static final int MISTAKES = 5;
    static final int NO_MISTAKE = -1;   // đáp án đúng

    static final int CHOICES = 4;
    static final int QUESTIONS = 10;    // câu một ván
    private static final int MIXED_MAX_RUN = 3; // ván Trộn: không quá chừng ấy câu cùng loại liền nhau

    static final class Question {
        final int kind;
        final int value;
        final int[] choices = new int[CHOICES];
        final int[] mistakes = new int[CHOICES]; // kiểu lỗi của từng lựa chọn, NO_MISTAKE ở đáp án đúng
        int answer;                               // vị trí đáp án đúng trong choices

        Question(int kind, int value) {
            this.kind = kind;
            this.value = value;
        }
    }

    private final Random random;
    private final int columns;
    private final Set<Integer> used = new HashSet<>(); // số đã ra trong ván
    private int last = -1;                              // số của câu trước

    SoiMaker(Random random, int columns) {
        this.random = random;
        this.columns = columns;
    }

    // Số nhỏ nhất / lớn nhất của ván: 1 cột 1–9, 2 cột 10–99, 3 cột 100–999, 4 cột 1000–9999
    static int min(int columns) {
        return columns == 1 ? 1 : pow10(columns - 1);
    }

    static int max(int columns) {
        return pow10(columns) - 1;
    }

    Question next(int kind) {
        int value = nextValue();
        Question q = new Question(kind, value);
        List<int[]> picked = pickDistractors(value);
        picked.add(random.nextInt(picked.size() + 1), new int[]{value, NO_MISTAKE});
        for (int i = 0; i < CHOICES; i++) {
            q.choices[i] = picked.get(i)[0];
            q.mistakes[i] = picked.get(i)[1];
            if (q.mistakes[i] == NO_MISTAKE) q.answer = i;
        }
        return q;
    }

    // Số mới, không lặp trong ván. Từ 3 cột: 1/3 số có chữ số 0 ở giữa (305) vì cột trống hay đọc sai;
    // 2 cột: 1/5 số tròn chục (40). 1 cột chỉ có 9 số mà ván 10 câu: dùng hết mới quay vòng, không lặp số
    // ngay câu trước
    int nextValue() {
        int lo = min(columns), hi = max(columns);
        if (used.size() >= hi - lo + 1) {
            used.clear();
            used.add(last);
        }
        for (int attempt = 0; attempt < 200; attempt++) {
            int value = lo + random.nextInt(hi - lo + 1);
            if (columns >= 3 && random.nextInt(3) == 0) value = withMiddleZero(value);
            else if (columns == 2 && random.nextInt(5) == 0) value = value / 10 * 10;
            if (used.add(value)) return last = value;
        }
        for (int value = lo; value <= hi; value++) {
            if (used.add(value)) return last = value;
        }
        return last;
    }

    private int withMiddleZero(int value) {
        int[] d = digits(value, columns);
        d[1 + random.nextInt(columns - 2)] = 0;
        return number(d);
    }

    // 3 đáp án nhiễu: mỗi kiểu lỗi lấy một đáp án trước (kiểu lỗi theo thứ tự ngẫu nhiên) cho đủ đa dạng,
    // còn thiếu thì lấy thêm từ các kiểu đã dùng, cuối cùng mới tới số ngẫu nhiên gần đó
    private List<int[]> pickDistractors(int value) {
        List<List<int[]>> byMistake = new ArrayList<>();
        for (int m = 0; m < MISTAKE_OTHER; m++) byMistake.add(new ArrayList<>());
        for (int[] c : candidates(value, columns)) byMistake.get(c[1]).add(c);
        for (List<int[]> list : byMistake) Collections.shuffle(list, random);
        Collections.shuffle(byMistake, random);

        List<int[]> picked = new ArrayList<>();
        Set<Integer> taken = new HashSet<>();
        taken.add(value);
        for (int round = 0; picked.size() < CHOICES - 1; round++) {
            boolean any = false;
            for (List<int[]> list : byMistake) {
                if (round >= list.size() || picked.size() == CHOICES - 1) continue;
                any = true;
                int[] c = list.get(round);
                if (taken.add(c[0])) picked.add(c);
            }
            if (!any) break;
        }
        int lo = min(columns), hi = max(columns);
        for (int spread = 10; picked.size() < CHOICES - 1; spread *= 2) {
            int from = Math.max(lo, value - spread), to = Math.min(hi, value + spread);
            int n = from + random.nextInt(to - from + 1);
            if (taken.add(n)) picked.add(new int[]{n, MISTAKE_OTHER});
        }
        return picked;
    }

    // Mọi đáp án nhiễu theo lỗi đọc hạt, mỗi phần tử {số, kiểu lỗi}; chỉ giữ số khác value và đủ số chữ số của ván
    static List<int[]> candidates(int value, int columns) {
        List<int[]> out = new ArrayList<>();
        int[] d = digits(value, columns);

        int[] counted = new int[columns], idle = new int[columns];
        for (int c = 0; c < columns; c++) {
            counted[c] = (d[c] >= 5 ? 1 : 0) + d[c] % 5;
            idle[c] = 9 - d[c];
        }
        add(out, number(counted), MISTAKE_COUNT, value, columns);
        add(out, number(idle), MISTAKE_IDLE, value, columns);

        for (int c = 0; c < columns; c++) {
            int[] upper = d.clone();
            upper[c] = d[c] >= 5 ? d[c] - 5 : d[c] + 5;
            add(out, number(upper), MISTAKE_UPPER, value, columns);
            int lower = d[c] % 5;
            if (lower < 4) {
                int[] more = d.clone();
                more[c] = d[c] + 1;
                add(out, number(more), MISTAKE_ONE, value, columns);
            }
            if (lower > 0) {
                int[] less = d.clone();
                less[c] = d[c] - 1;
                add(out, number(less), MISTAKE_ONE, value, columns);
            }
        }
        return out;
    }

    private static void add(List<int[]> out, int n, int mistake, int value, int columns) {
        if (n == value || n < min(columns) || n > max(columns)) return;
        for (int[] c : out) {
            if (c[0] == n) return;
        }
        out.add(new int[]{n, mistake});
    }

    // Ván Trộn: 5 câu đọc + 5 câu tìm xếp ngẫu nhiên, không quá MIXED_MAX_RUN câu cùng loại liền nhau
    static int[] mixedKinds(Random random, int total) {
        List<Integer> kinds = new ArrayList<>();
        for (int i = 0; i < total; i++) kinds.add(i < total / 2 ? KIND_READ : KIND_FIND);
        do {
            Collections.shuffle(kinds, random);
        } while (longestRun(kinds) > MIXED_MAX_RUN);
        int[] out = new int[total];
        for (int i = 0; i < total; i++) out[i] = kinds.get(i);
        return out;
    }

    private static int longestRun(List<Integer> kinds) {
        int best = 0, run = 0;
        for (int i = 0; i < kinds.size(); i++) {
            run = i > 0 && kinds.get(i).equals(kinds.get(i - 1)) ? run + 1 : 1;
            best = Math.max(best, run);
        }
        return best;
    }

    // Sao cuối ván: đúng hết 3 sao, sai 1–2 câu 2 sao, đúng từ một nửa 1 sao
    static int stars(int correct, int total) {
        if (correct >= total) return 3;
        if (correct >= total - 2) return 2;
        return correct * 2 >= total ? 1 : 0;
    }

    // Chữ số của value trên bàn tính columns cột, cột trái trước
    static int[] digits(int value, int columns) {
        int[] d = new int[columns];
        for (int c = columns - 1; c >= 0; c--) {
            d[c] = value % 10;
            value /= 10;
        }
        return d;
    }

    private static int number(int[] d) {
        int n = 0;
        for (int digit : d) n = n * 10 + digit;
        return n;
    }

    private static int pow10(int n) {
        int p = 1;
        for (int i = 0; i < n; i++) p *= 10;
        return p;
    }
}
