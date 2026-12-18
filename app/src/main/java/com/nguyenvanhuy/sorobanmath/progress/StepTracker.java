package com.nguyenvanhuy.sorobanmath.progress;

import com.nguyenvanhuy.sorobanmath.question.Question;
import com.nguyenvanhuy.sorobanmath.question.QuestionMaker;
import com.nguyenvanhuy.sorobanmath.sinhde.Bay;
import com.nguyenvanhuy.sorobanmath.sinhde.BuocGay;
import com.nguyenvanhuy.sorobanmath.sinhde.BuocTinh;
import com.nguyenvanhuy.sorobanmath.sinhde.DiemLuyen;
import com.nguyenvanhuy.sorobanmath.sinhde.HoSoHocSinh;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Chẩn đoán học sinh sai ở bước nào, từ những gì em gảy trên bàn tính trong app (cộng, trừ, Tính chuỗi,
 * nhân: cộng dồn tích riêng).
 *
 * Từ lời giải của bộ sinh đề, mỗi câu có một dãy "mốc": số bàn tính phải hiện sau khi đặt số đầu,
 * rồi sau mỗi bước gảy chính (đã gồm nhớ/mượn của bước đó). Ví dụ 96 + 54: 96 → 146 (hàng chục +5)
 * → 150 (hàng đơn vị +4). Mỗi lần một cột gảy xong, observe() nhận số đang hiện; mốc được tính là
 * "đã đạt" khi số đó khớp mốc kế tiếp (mọi trạng thái thừa ở giữa như +10 rồi −6 của bạn lớn đều
 * được bỏ qua). Câu sai thì bước sai là bước ngay sau mốc cuối cùng em đạt được.
 *
 * Em đặt hàng đơn vị ở cột nào cũng được: lúc đặt số đầu, số cột lệch (số 0 đuôi) được ghi nhớ
 * và dùng cho cả câu. Em không gảy (đặt số đầu rồi không gảy tiếp, hoặc trả lời bằng bàn phím)
 * thì không chẩn đoán được.
 */
public final class StepTracker {

    public enum Result {
        /** Không đủ dữ liệu (không dùng bàn tính, hoặc nhân chia): không biết sai ở đâu. */
        NOT_TRACKED,
        /** Mọi bước trên bàn tính đều đúng, sai lúc ghi đáp số. */
        ALL_STEPS_OK,
        /** Sai ở bước failedStep(). */
        FAILED_STEP
    }

    /** Mốc thứ i (dạng chữ số, không có số 0 đầu); mốc 0 là số đầu tiên. */
    private final List<String> checkpoints = new ArrayList<>();
    /** Chỉ số trong loiGiai của bước chính dẫn tới mốc i (mốc 0: −1). */
    private final List<Integer> stepOfCheckpoint = new ArrayList<>();
    private final List<BuocGay> loiGiai;

    private int reached = -1;
    private String zeros = null;      // số 0 đuôi do em đặt hàng đơn vị lệch sang trái, biết sau khi đặt số đầu
    private boolean movedAfterStart;  // đã gảy gì sau khi đặt xong số đầu

    public StepTracker(Question question) {
        this.loiGiai = question.cauHoi().loiGiai();
        if (loiGiai.isEmpty()) return; // chia: không có bước gảy
        // Cộng, trừ, chuỗi: bắt đầu bằng đặt số đầu (mốc 0). Nhân: bàn tính trống, cộng dồn tích riêng,
        // nên mốc 0 là số sau bước gảy đầu tiên (cột lệch biết được từ đó)
        boolean fromEmpty = question.operator() == QuestionMaker.OP_MUL;
        BigInteger value = fromEmpty ? BigInteger.ZERO : BigInteger.valueOf(question.cauHoi().soHang().get(0));
        if (!fromEmpty) {
            checkpoints.add(value.toString());
            stepOfCheckpoint.add(-1);
        }
        for (int i = 0; i < loiGiai.size(); i++) {
            BuocGay b = loiGiai.get(i);
            if (b.laNhoMuon()) continue; // phần nhớ/mượn đã nằm trong giá trị ±d·10^cột của bước chính
            BigInteger delta = BigInteger.valueOf(b.chuSo()).multiply(BigInteger.TEN.pow(b.cot()));
            value = b.laTru() ? value.subtract(delta) : value.add(delta);
            checkpoints.add(value.toString());
            stepOfCheckpoint.add(i);
        }
    }

    /**
     * Số đang hiện trên bàn tính, đọc từ trái sang phải (có thể có số 0 đầu, ví dụ "000096";
     * toàn số 0 hoặc rỗng là bàn tính trống).
     */
    public void observe(String board) {
        if (checkpoints.isEmpty()) return;
        String v = board.replaceFirst("^0+", "");
        if (v.isEmpty()) v = "0";
        if (zeros == null) {
            // Chưa đặt xong số đầu: tìm cách khớp mốc 0, ghi nhớ số 0 đuôi
            String first = checkpoints.get(0);
            if (v.startsWith(first) && v.substring(first.length()).matches("0*")) {
                zeros = v.substring(first.length());
                reached = 0;
            }
            return;
        }
        movedAfterStart = true;
        // Chỉ so với mốc kế tiếp, không cho đi tắt qua mốc: số nhỏ (chuỗi 1 chữ số) hay trùng nhau,
        // đi tắt thì sau khi gảy sai rất dễ "khớp nhầm" một mốc phía sau. Soroban gảy từ trái sang
        // phải theo thứ tự, nên học sinh gảy đúng luôn đi qua đủ các mốc
        if (reached + 1 < checkpoints.size() && matches(v, checkpoints.get(reached + 1))) reached++;
    }

    private boolean matches(String v, String checkpoint) {
        if (checkpoint.equals("0")) return v.equals("0");
        return v.equals(checkpoint + zeros);
    }

    public Result result() {
        if (checkpoints.isEmpty() || reached < 0 || !movedAfterStart) return Result.NOT_TRACKED;
        return reached == checkpoints.size() - 1 ? Result.ALL_STEPS_OK : Result.FAILED_STEP;
    }

    /** Chỉ số trong loiGiai của bước sai (khi result() là FAILED_STEP), ngược lại −1. */
    public int failedStep() {
        return result() == Result.FAILED_STEP ? stepOfCheckpoint.get(reached + 1) : -1;
    }

    /**
     * Phần lỗi của từng điểm luyện để ghi vào hồ sơ (HoSoHocSinh.ghiNhanTrongSo):
     *  - câu đúng, hoặc mọi bước trên bàn tính đều đúng (chỉ ghi nhầm đáp số): mọi điểm 0;
     *  - biết bước sai: các bước trước đó 0, bước sai 1, các bước sau không ghi (em chưa làm tới);
     *  - không biết: chia 1 lỗi theo độ yếu (HoSoHocSinh.chiaLoiTheoDoYeu).
     */
    public static Map<DiemLuyen, Double> blame(Question question, boolean correct, StepTracker tracker,
                                               HoSoHocSinh hoSo) {
        Map<DiemLuyen, Double> phanLoi = new LinkedHashMap<>();
        Result result = tracker == null ? Result.NOT_TRACKED : tracker.result();
        if (correct || result == Result.ALL_STEPS_OK) {
            for (DiemLuyen d : HoSoHocSinh.cacDiem(question.cauHoi())) phanLoi.put(d, 0.0);
            return phanLoi;
        }
        if (result == Result.NOT_TRACKED) return hoSo.chiaLoiTheoDoYeu(question.cauHoi());

        List<BuocGay> steps = question.cauHoi().loiGiai();
        boolean mul = question.operator() == QuestionMaker.OP_MUL;
        int failed = tracker.failedStep();
        for (int i = 0; i < failed; i++) {
            BuocGay b = steps.get(i);
            if (b.laNhoMuon()) continue;
            phanLoi.put(ban(b), 0.0);
            if (mul) for (Bay bay : bayOf(question, b)) phanLoi.put(bay, 0.0);
        }
        BuocGay sai = steps.get(failed);
        if (mul) {
            // Nhân: số trên bàn tính sai ở tích riêng này, nhưng không biết do gảy (bạn) hay do nhân nhầm
            // (bẫy của tích riêng): chia đôi lỗi
            Set<Bay> bays = bayOf(question, sai);
            phanLoi.put(ban(sai), bays.isEmpty() ? 1.0 : 0.5);
            for (Bay bay : bays) phanLoi.put(bay, 0.5 / bays.size());
        } else {
            phanLoi.put(ban(sai), 1.0);
        }
        return phanLoi;
    }

    /** Phép nhân: bẫy của tích riêng chứa bước gảy b (tích riêng thứ viTriSoHang − 1, xem PhepNhan.congDon). */
    private static Set<Bay> bayOf(Question question, BuocGay b) {
        List<BuocTinh> tichRieng = question.cauHoi().buocTinh();
        int k = b.viTriSoHang() - 1;
        return k >= 0 && k < tichRieng.size() ? tichRieng.get(k).cacBay() : Set.of();
    }

    private static HoSoHocSinh.Ban ban(BuocGay b) {
        return new HoSoHocSinh.Ban(b.laTru(), b.kyNang(), b.chuSo());
    }
}
