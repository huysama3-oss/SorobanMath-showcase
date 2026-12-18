package com.nguyenvanhuy.sorobanmath.question;

import com.nguyenvanhuy.sorobanmath.sinhde.CheDo;
import com.nguyenvanhuy.sorobanmath.sinhde.Chuoi;
import com.nguyenvanhuy.sorobanmath.sinhde.DiemLuyen;
import com.nguyenvanhuy.sorobanmath.sinhde.HoSoHocSinh;
import com.nguyenvanhuy.sorobanmath.sinhde.KyNang;
import com.nguyenvanhuy.sorobanmath.sinhde.MatDo;
import com.nguyenvanhuy.sorobanmath.sinhde.Operation;
import com.nguyenvanhuy.sorobanmath.sinhde.PhepChia;
import com.nguyenvanhuy.sorobanmath.sinhde.PhepCong;
import com.nguyenvanhuy.sorobanmath.sinhde.PhepNhan;
import com.nguyenvanhuy.sorobanmath.sinhde.PhepTru;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Sinh câu hỏi cho app bằng bộ sinh đề theo kỹ năng soroban (package sinhde).
 *
 * Level 1–4 của cộng, trừ, Tính chuỗi: theo giai đoạn (LevelStages). Số câu đã làm đúng trong ván
 * quyết định số chữ số và kỹ năng của từng cột; các cột kỹ năng cũ đã là phần ôn tập nên không lẫn
 * thêm câu ôn hay câu level khác.
 *
 * Level 1–4 của phép chia: cũng theo giai đoạn (LevelStages.division), xếp loại câu không phụ thuộc
 * cách nhẩm thương (PhepChia.LoaiCau), nên không cần hỏi em nhẩm theo cách nào.
 *
 * Level 1–4 của phép nhân: theo giai đoạn (LevelStages.multiplication, PhepNhan.LoaiCau).
 *
 * Tùy chỉnh (level 5): người dùng chọn số chữ số và kỹ năng. "Tất cả kỹ năng" thì mỗi câu chọn
 * một kỹ năng hợp lệ; cộng trừ dùng MatDo.HOA_TRON để trộn kỹ năng ngay trong câu. Ở cộng, trừ,
 * chuỗi, câu khó dần theo tiến độ: đầu ván chủ yếu kỹ năng thấp, về sau kỹ năng cao nhiều hơn,
 * và từ giữa ván cộng trừ chuyển sang MatDo.CUNG_CO (ít nhất nửa số cột dùng kỹ năng của câu).
 *
 * Tổng hợp: mỗi câu chọn ngẫu nhiên một phép trong các phép người dùng bật (mixedOps).
 *
 * Không phụ thuộc Android, nên test được trên JVM (QuestionMakerTest).
 */
public final class QuestionMaker {

    public static final int OP_ALL = 0;
    public static final int OP_ADD = 1;
    public static final int OP_SUB = 2;
    public static final int OP_MUL = 3;
    public static final int OP_DIV = 4;
    public static final int OP_CHAIN = 5;

    public static final int LEVEL_CUSTOM = 5;
    public static final int SKILL_ALL = 0;
    public static final int ALL_MIXED_OPS = bit(OP_ADD) | bit(OP_SUB) | bit(OP_MUL) | bit(OP_DIV);
    /** Các phép có thể bật trong Tổng hợp, theo thứ tự hiển thị. */
    public static final int[] MIXABLE_OPS = {OP_ADD, OP_SUB, OP_MUL, OP_DIV};

    /** Số số hạng của một câu Tính chuỗi (level 1–4, và mặc định của Tùy chỉnh). */
    public static final int CHAIN_LENGTH = 5;
    /** Tùy chỉnh Tính chuỗi: chọn được từ MIN_CHAIN_LENGTH đến MAX_CHAIN_LENGTH số. */
    public static final int MIN_CHAIN_LENGTH = 3;
    public static final int MAX_CHAIN_LENGTH = 10;

    // Tùy chỉnh phép chia: số bị chia 2–7 chữ số, số chia ít chữ số hơn số bị chia
    public static final int MIN_DIVIDEND_DIGITS = 2;
    public static final int MAX_DIVIDEND_DIGITS = 7;
    public static final int MAX_DIVISOR_DIGITS = 6;

    /** Tùy chỉnh "Tất cả kỹ năng", cộng trừ: từ tiến độ này dùng MatDo.CUNG_CO (nhiều cột kỹ năng của câu hơn). */
    private static final double CUSTOM_DENSE_FROM = 0.5;

    /** Số kỹ năng chọn được trong Tùy chỉnh (phép chia: 4 level, có dư hay không là tùy chọn riêng). */
    private static final int[] SKILL_COUNT = {0, 4, 4, 3, 4, 4};

    /** Chỉ dùng để kiểm tra cấu hình (không sinh câu nên không cần Random riêng). */
    private static final Operation[] VALIDATORS = generators(new Random(), MatDo.CUNG_CO, false);

    private final Random random;
    private final Operation[] levelGenerators;
    private final Operation[] mixedGenerators;
    // Bộ sinh Tính chuỗi Tùy chỉnh theo số số hạng (khác CHAIN_LENGTH), tạo khi cần
    private final Map<Integer, Chuoi> chainGenerators = new HashMap<>();

    /** Phép chia không có dư. */
    public QuestionMaker(Random random) {
        this(random, false);
    }

    /** divisionRemainder: phép chia có dư (chỉ phiếu in; trong app chỉ nhập được thương). */
    public QuestionMaker(Random random, boolean divisionRemainder) {
        this.random = random;
        this.levelGenerators = generators(random, MatDo.CUNG_CO, divisionRemainder);
        this.mixedGenerators = generators(random, MatDo.HOA_TRON, divisionRemainder);
    }

    private static Operation[] generators(Random random, MatDo matDo, boolean divisionRemainder) {
        return new Operation[]{
                null,
                new PhepCong(random, CheDo.THUAN, matDo),
                new PhepTru(random, CheDo.THUAN, matDo),
                new PhepNhan(random),
                // Cách nhẩm ở đây không dùng: app sinh câu chia bằng generateTheoLoai (cả hai cách)
                new PhepChia(random, PhepChia.CachUocThuong.CHU_SO_DAU, divisionRemainder),
                new Chuoi(CHAIN_LENGTH, true, random, CheDo.THUAN),
        };
    }

    /**
     * Sinh một câu.
     * progress: tiến độ trong ván (0 = câu đầu, 1 = câu khó nhất), xem LevelRamp: chỉ dùng cho
     *           độ khó tăng dần của Tùy chỉnh "Tất cả kỹ năng".
     * correct:  số câu em đã làm đúng trong ván, chọn giai đoạn level 1–4 của mọi phép
     *           (LevelStages). Phiếu in, game không đếm câu đúng thì truyền số thứ tự câu.
     */
    public Question next(QuestionSetup setup, double progress, int correct) {
        return next(setup, progress, correct, Set.of());
    }

    /**
     * Như next(setup, progress, correct), và cứ khoảng một nửa số câu thì dựng quanh các điểm em hay sai
     * (weakPoints, lấy từ hồ sơ học sinh): câu cố chứa một điểm trong đó nếu hợp với level, giai đoạn
     * đang chọn. Cộng, trừ, chuỗi: bộ sinh đề tự đặt "bạn" yếu vào câu. Nhân, chia: chọn trong vài câu
     * cùng level, giai đoạn một câu có điểm yếu (weakPick). Nửa còn lại ngẫu nhiên để bài vẫn đa dạng.
     */
    public Question next(QuestionSetup setup, double progress, int correct, Set<? extends DiemLuyen> weakPoints) {
        int op = setup.operator() == OP_ALL ? pickMixedOp(setup.mixedOps()) : setup.operator();
        Set<? extends DiemLuyen> uuTien = !weakPoints.isEmpty() && random.nextBoolean() ? weakPoints : Set.of();
        if (setup.level() == LEVEL_CUSTOM) {
            int[] d = digitsFor(op, setup.digit1(), setup.digit2());
            int skill = setup.operator() == OP_ALL ? SKILL_ALL : setup.skill();
            Operation chain = op == OP_CHAIN ? chainGenerator(setup.chainLength()) : null;
            if (skill != SKILL_ALL && skillValid(op, skill, setup.digit1(), setup.digit2())) {
                if (op == OP_DIV) {
                    PhepChia.LoaiCau loai = PhepChia.loaiTheoLevel(skill);
                    return question(op, LEVEL_CUSTOM, weakPick(uuTien, () -> division().generateTheoLoai(loai, d[0], d[1])));
                }
                if (op == OP_MUL) {
                    return question(op, LEVEL_CUSTOM, weakPick(uuTien, () -> levelGenerators[OP_MUL].generateQuestion(skill, d[0], d[1])));
                }
                Operation gen = chain != null ? chain : levelGenerators[op];
                return question(op, LEVEL_CUSTOM, gen.generateQuestion(skill, d[0], d[1], uuTien));
            }
            List<Integer> valid = validSkills(op, setup.digit1(), setup.digit2());
            if (op == OP_DIV) {
                PhepChia.LoaiCau loai = PhepChia.loaiTheoLevel(valid.get(random.nextInt(valid.size())));
                return question(op, LEVEL_CUSTOM, weakPick(uuTien, () -> division().generateTheoLoai(loai, d[0], d[1])));
            }
            if (!isStaged(op)) {
                int level = valid.get(random.nextInt(valid.size()));
                return question(op, LEVEL_CUSTOM, weakPick(uuTien, () -> mixedGenerators[op].generateQuestion(level, d[0], d[1])));
            }
            // Cộng, trừ, chuỗi: khó dần theo tiến độ
            int level = valid.get(rampedIndex(valid.size(), progress));
            Operation gen = chain != null ? chain
                    : progress < CUSTOM_DENSE_FROM ? mixedGenerators[op] : levelGenerators[op];
            return question(op, LEVEL_CUSTOM, gen.generateQuestion(level, d[0], d[1], uuTien));
        }
        if (isStaged(op)) {
            KyNang[] cot = LevelStages.columns(setup.level(), correct, op == OP_SUB, op == OP_CHAIN, random);
            Operation.CauHoi cauHoi = op == OP_ADD ? ((PhepCong) levelGenerators[OP_ADD]).generateTheoCot(cot, uuTien)
                    : op == OP_SUB ? ((PhepTru) levelGenerators[OP_SUB]).generateTheoCot(cot, uuTien)
                    : ((Chuoi) levelGenerators[OP_CHAIN]).generateTheoCot(cot, uuTien);
            return question(op, setup.level(), cauHoi);
        }
        if (op == OP_DIV) {
            LevelStages.DivisionStage stage = LevelStages.division(setup.level(), correct);
            return question(op, setup.level(), weakPick(uuTien,
                    () -> division().generateTheoLoai(stage.type(), stage.dividendDigits(), stage.divisorDigits())));
        }
        LevelStages.MultiplicationStage stage = LevelStages.multiplication(setup.level(), correct);
        PhepNhan nhan = (PhepNhan) levelGenerators[OP_MUL];
        return question(op, setup.level(), weakPick(uuTien,
                () -> nhan.generateTheoLoai(stage.type(), stage.digits1(), stage.digits2())));
    }

    /** Nhân, chia nhắm điểm yếu: số câu thử (cùng level, giai đoạn) để tìm một câu có điểm yếu. */
    static final int WEAK_CANDIDATES = 20;

    /**
     * Sinh câu bằng gen; có điểm yếu (uuTien) thì thử tối đa WEAK_CANDIDATES câu, lấy câu đầu tiên chứa
     * một điểm yếu (bẫy nhân chia, hay "bạn" khi cộng dồn tích riêng). Level, giai đoạn không đổi nên câu
     * vẫn đúng lộ trình; điểm yếu không thể có ở giai đoạn này (ví dụ số 0 khi giai đoạn không có 0)
     * thì không tìm được, dùng câu đầu tiên.
     */
    private Operation.CauHoi weakPick(Set<? extends DiemLuyen> uuTien, java.util.function.Supplier<Operation.CauHoi> gen) {
        Operation.CauHoi first = gen.get();
        if (uuTien.isEmpty() || hasAny(first, uuTien)) return first;
        for (int i = 1; i < WEAK_CANDIDATES; i++) {
            Operation.CauHoi c = gen.get();
            if (hasAny(c, uuTien)) return c;
        }
        return first;
    }

    private static boolean hasAny(Operation.CauHoi cauHoi, Set<? extends DiemLuyen> points) {
        for (DiemLuyen d : HoSoHocSinh.cacDiem(cauHoi)) if (points.contains(d)) return true;
        return false;
    }

    /** Số lần sinh lại để tránh câu vừa ra, đáp án đã ra (cấp độ ít tổ hợp thì đành chấp nhận trùng). */
    public static final int MAX_FRESH_ATTEMPTS = 50;
    /** Số đáp án gần nhất cần tránh: đủ cả một ván thường (10–20 câu). */
    public static final int RECENT_ANSWERS = 20;

    /**
     * Như next(...), nhưng không ra lại câu previousInline (dạng inlineText của câu vừa ra) và cố tránh
     * đáp án trong recentAnswers. Hết MAX_FRESH_ATTEMPTS lần thì lấy câu đầu tiên khác câu vừa ra (chấp
     * nhận trùng đáp án) cho cấp độ ít tổ hợp. Lưu đáp án mới bằng remember.
     */
    public Question nextFresh(QuestionSetup setup, double progress, int correct, Set<? extends DiemLuyen> weakPoints,
                              String previousInline, java.util.Collection<Long> recentAnswers) {
        Question fallback = null, candidate = null;
        for (int attempts = 0; attempts < MAX_FRESH_ATTEMPTS; attempts++) {
            candidate = next(setup, progress, correct, weakPoints);
            if (candidate.inlineText().equals(previousInline)) continue;
            if (!recentAnswers.contains(candidate.answer())) return candidate;
            if (fallback == null) fallback = candidate;
        }
        return fallback != null ? fallback : candidate;
    }

    /**
     * Câu cho phiếu in: ưu tiên câu chưa có trong phiếu và đáp án chưa có trong phiếu; không được thì
     * câu chưa có (chấp nhận trùng đáp án); cấu hình quá ít câu thì đành lặp. Tự ghi câu, đáp án vào
     * usedQuestions, usedAnswers (đáp án tính cả số dư: "12 dư 3" khác "12").
     */
    public Question nextForSheet(QuestionSetup setup, double progress, int index,
                                 Set<String> usedQuestions, Set<String> usedAnswers) {
        Question newQuestion = null, candidate = null;
        for (int attempts = 0; attempts < MAX_FRESH_ATTEMPTS; attempts++) {
            candidate = next(setup, progress, index);
            if (usedQuestions.contains(candidate.inlineText())) continue;
            if (!usedAnswers.contains(answerKey(candidate))) {
                newQuestion = candidate;
                break;
            }
            if (newQuestion == null) newQuestion = candidate;
        }
        Question q = newQuestion != null ? newQuestion : candidate;
        usedQuestions.add(q.inlineText());
        usedAnswers.add(answerKey(q));
        return q;
    }

    private static String answerKey(Question q) {
        return q.answer() + ":" + q.remainder();
    }

    /** Ghi đáp án vừa ra, chỉ giữ RECENT_ANSWERS đáp án gần nhất. */
    public static void remember(java.util.Deque<Long> recentAnswers, long answer) {
        recentAnswers.addLast(answer);
        while (recentAnswers.size() > RECENT_ANSWERS) recentAnswers.removeFirst();
    }

    private PhepChia division() {
        return (PhepChia) levelGenerators[OP_DIV];
    }

    /** Cộng, trừ, chuỗi: level 1–4 theo giai đoạn (LevelStages), Tùy chỉnh khó dần theo tiến độ. */
    static boolean isStaged(int op) {
        return op == OP_ADD || op == OP_SUB || op == OP_CHAIN;
    }

    /**
     * Chọn một trong n kỹ năng (xếp từ dễ đến khó) theo tiến độ: kỹ năng gần mức progress × (n − 1)
     * hay gặp nhất, xa hơn thì thưa dần. Đầu ván chủ yếu kỹ năng dễ nhất, cuối ván chủ yếu khó nhất.
     */
    private int rampedIndex(int n, double progress) {
        double center = Math.max(0, Math.min(1, progress)) * (n - 1);
        double[] weights = new double[n];
        double total = 0;
        for (int i = 0; i < n; i++) {
            double w = 1 / (1 + Math.abs(i - center));
            weights[i] = w * w;
            total += weights[i];
        }
        double r = random.nextDouble() * total;
        for (int i = 0; i < n; i++) {
            r -= weights[i];
            if (r < 0) return i;
        }
        return n - 1;
    }

    private Operation chainGenerator(int length) {
        int n = chainLength(length);
        if (n == CHAIN_LENGTH) return levelGenerators[OP_CHAIN];
        return chainGenerators.computeIfAbsent(n, k -> new Chuoi(k, true, random, CheDo.THUAN));
    }

    /** Số số hạng Tính chuỗi Tùy chỉnh, đưa về khoảng chọn được. */
    public static int chainLength(int length) {
        return Math.max(MIN_CHAIN_LENGTH, Math.min(MAX_CHAIN_LENGTH, length));
    }

    private Question question(int op, int level, Operation.CauHoi cauHoi) {
        return new Question(op, level, cauHoi);
    }

    private int pickMixedOp(int mixedOps) {
        List<Integer> ops = new ArrayList<>();
        for (int op : MIXABLE_OPS) if ((mixedOps & bit(op)) != 0) ops.add(op);
        if (ops.isEmpty()) for (int op : MIXABLE_OPS) ops.add(op);
        return ops.get(random.nextInt(ops.size()));
    }

    public static int bit(int op) {
        return 1 << op;
    }

    /**
     * Số chữ số Tùy chỉnh thực sự dùng cho phép op. Người dùng chọn chung một cặp cho mọi phép
     * (Tổng hợp), nên phải đưa về cặp hợp lệ: trừ thì số trừ không dài hơn số bị trừ, chia thì
     * số chia ngắn hơn số bị chia, Tính chuỗi mọi số cùng digit1 chữ số.
     */
    public static int[] digitsFor(int op, int digit1, int digit2) {
        switch (op) {
            case OP_SUB:
                return new int[]{Math.max(digit1, digit2), Math.min(digit1, digit2)};
            case OP_DIV:
                return new int[]{dividendDigits(digit1), divisorDigits(digit1, digit2)};
            case OP_CHAIN:
                return new int[]{digit1, digit1};
            default:
                return new int[]{digit1, digit2};
        }
    }

    /**
     * Số chữ số Tùy chỉnh để hiện và lưu kết quả (LocalScores): đã đưa về cặp hợp lệ của phép đang chọn;
     * Tổng hợp giữ nguyên lựa chọn của người dùng (mỗi phép tự đưa về cặp hợp lệ khi sinh câu).
     */
    public static int[] customDigits(QuestionSetup setup) {
        return setup.operator() == OP_ALL ? new int[]{setup.digit1(), setup.digit2()}
                : digitsFor(setup.operator(), setup.digit1(), setup.digit2());
    }

    public static int dividendDigits(int digit1) {
        return Math.max(MIN_DIVIDEND_DIGITS, Math.min(MAX_DIVIDEND_DIGITS, digit1));
    }

    public static int divisorDigits(int digit1, int digit2) {
        return Math.max(1, Math.min(Math.min(MAX_DIVISOR_DIGITS, dividendDigits(digit1) - 1), digit2));
    }

    /** Số kỹ năng chọn được trong Tùy chỉnh của phép op (0 với Tổng hợp: luôn trộn mọi kỹ năng). */
    public static int skillCount(int op) {
        return op >= 0 && op < SKILL_COUNT.length ? SKILL_COUNT[op] : 0;
    }

    /** Kỹ năng skill (từ 1) có dùng được với số chữ số Tùy chỉnh này không. */
    public static boolean skillValid(int op, int skill, int digit1, int digit2) {
        if (skill < 1 || skill > skillCount(op)) return false;
        int[] d = digitsFor(op, digit1, digit2);
        return VALIDATORS[op].hopLe(skill, d[0], d[1]);
    }

    /** Các kỹ năng dùng được với số chữ số Tùy chỉnh này (luôn có ít nhất kỹ năng 1). */
    public static List<Integer> validSkills(int op, int digit1, int digit2) {
        List<Integer> ds = new ArrayList<>();
        for (int s = 1; s <= skillCount(op); s++) if (skillValid(op, s, digit1, digit2)) ds.add(s);
        if (ds.isEmpty()) throw new IllegalStateException("Không có kỹ năng nào cho phép " + op + ", " + digit1 + "/" + digit2);
        return ds;
    }
}
